package com.hotel.booking.service;

import com.hotel.booking.dto.BookingDto;
import com.hotel.booking.dto.CreateBookingRequest;
import com.hotel.booking.dto.RoomDto;
import com.hotel.booking.entity.Booking;
import com.hotel.booking.entity.User;
import com.hotel.booking.mapper.BookingMapper;
import com.hotel.booking.repository.BookingRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService
{    
    private final BookingRepository bookingRepository;
    private final HotelServiceClient hotelServiceClient;
    private final BookingMapper bookingMapper;
    
    @Transactional
    public BookingDto createBooking(CreateBookingRequest request, String username)
    {
        log.info("Creating booking for user {} with request {}", username, request);

        // генерим уникальный id
        String requestId = UUID.randomUUID().toString();

        // возможно, реквест уже был обработан
        Optional<Booking> existingBooking = bookingRepository.findByRequestId(requestId);
        if (existingBooking.isPresent())
        {
            log.info("Request {} already processed, returning existing booking", requestId);
            return bookingMapper.toDto(existingBooking.get());
        }

        // Созадём пользователя из бронирования (упрощено)
        User user = new User();
        user.setUsername(username);

        // выбираем комнату
        Long roomId = selectRoom(request);
        if (roomId == null)
        {
            throw new RuntimeException("No available rooms found");
        }

        // Создаём бронирование со статусом "закрепленный" (PENDING)
        Booking booking = new Booking();
        booking.setUser(user);
        booking.setRoomId(roomId);
        booking.setStartDate(request.getStartDate());
        booking.setEndDate(request.getEndDate());
        booking.setStatus(Booking.BookingStatus.PENDING);
        booking.setRequestId(requestId);

        booking = bookingRepository.save(booking);
        log.info("Booking {} created in PENDING status", booking.getId());

        // Подтверждаем доступность с сервисом Hotel-service используя Resilience4j
        try
        {
            boolean available = confirmAvailabilityWithResilience(roomId, requestId, 
                                                                  request.getStartDate(),
                                                                  request.getEndDate());
            if (available)
            {
                // Если комната доступна, то подтверждаем бронь 
                booking.setStatus(Booking.BookingStatus.CONFIRMED);
                booking = bookingRepository.save(booking);
                confirmBookingWithResilience(requestId);
                log.info("Booking {} confirmed successfully", booking.getId());
            }
            else
            {
                // Иначе, отмена =( 
                booking.setStatus(Booking.BookingStatus.CANCELLED);
                booking = bookingRepository.save(booking);
                log.warn("Booking {} cancelled - room not available", booking.getId());
            }
        }
        catch (Exception e)
        {
            // Любое исключение будет генерить отмену бронирования.
            booking.setStatus(Booking.BookingStatus.CANCELLED);
            booking = bookingRepository.save(booking);
            releaseRoomWithResilience(roomId, requestId);

            log.error("Booking {} cancelled due to error: {}", booking.getId(), e.getMessage());

            throw new RuntimeException("Failed to confirm booking", e);
        }
        // в случае успеха, возвращаем объект, описывающий бронирование.
        return bookingMapper.toDto(booking);
    }
    
    private Long selectRoom(CreateBookingRequest request)
    {
        List<RoomDto> rooms;
        
        if (request.isAutoSelect())
        {
            rooms = hotelServiceClient.getRecommendedRooms(request.getStartDate(), request.getEndDate());
        }
        else
        {
            rooms = hotelServiceClient.getAvailableRooms(request.getStartDate(), request.getEndDate());
            if (request.getRoomId() != null)
            {
                rooms = rooms
                        .stream()
                        .filter(room -> room.getId().equals(request.getRoomId()))
                        .toList();
            }
        }
        
        return rooms.isEmpty() ?
                null :
                rooms.get(0).getId();
    }
    
    public List<BookingDto> getUserBookings(String username)
    {
        // упрощённо достаём информацию о бронировании для пользователя
        List<Booking> bookings = bookingRepository.findAll();
        return bookingMapper.toBookingDtoList(bookings);
    }
    
    public BookingDto getBooking(Long id, String username)
    {
        Booking booking = bookingRepository.findById(id).orElseThrow(() -> new RuntimeException("Booking not found"));
        // TODO: проверить, что бронирование принадлежит пользователю.        
        return bookingMapper.toDto(booking);
    }
    
    @Transactional
    public void cancelBooking(Long id, String username)
    {
        log.info("Cancelling booking {} for user {}", id, username);
        
        Booking booking = bookingRepository.findById(id).orElseThrow(() -> new RuntimeException("Booking not found"));
        
        if (booking.getStatus() == Booking.BookingStatus.CANCELLED)
        {
            log.warn("Booking {} is already cancelled", id);
            return;
        }
        
        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);
        
        // Release room if it was confirmed
        if (booking.getStatus() == Booking.BookingStatus.CONFIRMED)
        {
            hotelServiceClient.releaseRoom(booking.getRoomId(), booking.getRequestId());
        }
        
        log.info("Booking {} cancelled successfully", id);
        return;
    }
    
    // защищённые методы Resilience4j для паттерна "Saga"
    @CircuitBreaker(name = "hotel-service", fallbackMethod = "confirmAvailabilityFallback")
    @Retry(name = "hotel-service")
    @TimeLimiter(name = "hotel-service")
    private boolean confirmAvailabilityWithResilience(Long roomId, String requestId, 
                                                      LocalDate startDate, LocalDate endDate)
    {
        return hotelServiceClient.confirmAvailability(roomId, 
                                                      new com.hotel.booking.dto.ConfirmAvailabilityRequest(requestId, startDate, endDate));
    }
    
    @CircuitBreaker(name = "hotel-service", fallbackMethod = "confirmBookingFallback")
    @Retry(name = "hotel-service")
    @TimeLimiter(name = "hotel-service")
    private void confirmBookingWithResilience(String requestId)
    {
        hotelServiceClient.confirmBooking(requestId);
    }
    
    @CircuitBreaker(name = "hotel-service", fallbackMethod = "releaseRoomFallback")
    @Retry(name = "hotel-service")
    @TimeLimiter(name = "hotel-service")
    private void releaseRoomWithResilience(Long roomId, String requestId)
    {
        hotelServiceClient.releaseRoom(roomId, requestId);
    }
    
    private boolean confirmAvailabilityFallback(Long roomId, String requestId, 
                                               LocalDate startDate, LocalDate endDate, Exception ex)
    {
        log.error("Hotel service unavailable, falling back to deny availability for room {}", roomId, ex);
        // Когда hotel-service лежит, отклоняем запросы на доступность здесь.
        return false;
    }
    
    private void confirmBookingFallback(String requestId, Exception ex)
    {
        log.error("Hotel service unavailable, cannot confirm booking {}", requestId, ex);
    }
    
    private void releaseRoomFallback(Long roomId, String requestId, Exception ex)
    {
        log.error("Hotel service unavailable, cannot release room {} for booking {}", roomId, requestId, ex);
    }
}
