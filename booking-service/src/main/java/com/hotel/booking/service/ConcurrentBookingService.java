package com.hotel.booking.service;

import com.hotel.booking.dto.BookingDto;
import com.hotel.booking.dto.CreateBookingRequest;
import com.hotel.booking.entity.Booking;
import com.hotel.booking.entity.User;
import com.hotel.booking.mapper.BookingMapper;
import com.hotel.booking.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConcurrentBookingService
{    
    private final BookingRepository bookingRepository;
    private final HotelServiceClient hotelServiceClient;
    private final BookingMapper bookingMapper;
    
    // In-memory locks for room-level synchronization
    private final ConcurrentHashMap<Long, ReentrantLock> roomLocks = new ConcurrentHashMap<>();
    
    @Transactional(isolation = Isolation.READ_COMMITTED)
    @Retryable(value = {OptimisticLockingFailureException.class}, maxAttempts = 3, backoff = @Backoff(delay = 100))
    public BookingDto createBookingWithConcurrencyControl(CreateBookingRequest request, String username)
    {
        log.info("Creating booking for user {} with concurrency control", username);

        // генерируем уникальный идентификатор
        String requestId = UUID.randomUUID().toString();

        // проверяем на существующий запрос
        if (bookingRepository.findByRequestId(requestId).isPresent())
        {
            log.info("Request {} already processed", requestId);
            return bookingMapper.toDto(bookingRepository.findByRequestId(requestId).get());
        }

        // выбираем подходящую комнату, используя блокировку на время выбора
        Long roomId = selectRoomWithLock(request);
        if (roomId == null)
        {
            throw new RuntimeException("No available rooms found");
        }
        
        // создаем бронирование со статусом "PENDING"
        Booking booking = createPendingBooking(request, username, requestId, roomId);
        
        // Подтверждаем доступность комнаты в настоящий момент
        try
        {
            boolean available = confirmAvailabilityWithLock(roomId, requestId,
                                                            request.getStartDate(),
                                                            request.getEndDate());
            if (available)
            {
                // данная комната свободна, можем забронировать её.
                confirmBooking(booking, requestId);
                log.info("Booking {} confirmed successfully", booking.getId());
            }
            else
            {
                // отмена бронирования
                cancelBooking(booking);
                log.warn("Booking {} cancelled - room not available", booking.getId());
            }
        }
        catch (Exception e)
        {
            // любое исключение провоцирует отмену бронирования
            cancelBooking(booking);
            releaseRoomWithLock(roomId, requestId);
            log.error("Booking {} cancelled due to error: {}", booking.getId(), e.getMessage());
            // распростарняем ошибку
            throw new RuntimeException("Failed to confirm booking", e);
        }

        // возвращаем информацию о бронировании.
        return bookingMapper.toDto(booking);
    }
    
    private Long selectRoomWithLock(CreateBookingRequest request)
    {
        List<com.hotel.booking.dto.RoomDto> rooms;

        if (request.isAutoSelect())
        {
            rooms = hotelServiceClient.getRecommendedRooms(request.getStartDate(), request.getEndDate());
        }
        else
        {
            rooms = hotelServiceClient.getAvailableRooms(request.getStartDate(), request.getEndDate());
            if (request.getRoomId() != null)
            {
                rooms = rooms.stream().filter(room -> room.getId().equals(request.getRoomId())).toList();
            }
        }

        return rooms.isEmpty() ? null : rooms.get(0).getId();
    }
    
    private Booking createPendingBooking(CreateBookingRequest request, String username, String requestId, Long roomId)
    {
        User user = new User();
        user.setUsername(username);

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setRoomId(roomId);
        booking.setStartDate(request.getStartDate());
        booking.setEndDate(request.getEndDate());
        booking.setStatus(Booking.BookingStatus.PENDING);
        booking.setRequestId(requestId);

        return bookingRepository.save(booking);
    }
    
    private boolean confirmAvailabilityWithLock(Long roomId, String requestId, LocalDate startDate, LocalDate endDate)
    {
        // Создаём блокировку на комнату
        ReentrantLock roomLock = roomLocks.computeIfAbsent(roomId, k -> new ReentrantLock());

        try
        {
            // захватываем блокировку
            if (roomLock.tryLock())
            {
                try
                {
                    // проверка на пересекающиеся бронирования на одну и ту же комнату
                    List<Booking> overlappingBookings = bookingRepository.findOverlappingBookings(roomId, startDate, endDate);
                    
                    if (!overlappingBookings.isEmpty())
                    {
                        log.warn("Room {} has overlapping bookings", roomId);
                        return false;
                    }
                    // пересечений нет, можно подтверждаем доступность по датам.
                    return hotelServiceClient.confirmAvailability(roomId,
                                                                  new com.hotel.booking.dto.ConfirmAvailabilityRequest(requestId, startDate, endDate));
                }
                finally
                {
                    roomLock.unlock();
                }
            }
            else
            {
                log.warn("Could not acquire lock for room {}, booking may conflict", roomId);
                return false;
            }
        }
        catch (Exception e)
        {
            log.error("Error confirming availability for room {}", roomId, e);
            return false;
        }
    }
    
    private void confirmBooking(Booking booking, String requestId)
    {
        // подтверждаем бронирование
        booking.setStatus(Booking.BookingStatus.CONFIRMED);
        bookingRepository.save(booking);
        hotelServiceClient.confirmBooking(requestId);
    }
    
    private void cancelBooking(Booking booking)
    {
        // отмена бронирования
        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);
    }
    
    private void releaseRoomWithLock(Long roomId, String requestId)
    {
        // освобождение блокировки на комнату, вызывается только в случае исключения
        // в методе подтверждения доступности комнаты в датах, проверящий перекрытие бронирований.
        ReentrantLock roomLock = roomLocks.get(roomId);
        if (roomLock != null && roomLock.isHeldByCurrentThread())
        {
            try
            {
                hotelServiceClient.releaseRoom(roomId, requestId);
            }
            catch (Exception e)
            {
                log.error("Error releasing room {}", roomId, e);
            }
        }
    }
}
