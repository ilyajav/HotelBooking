package com.hotel.hotel.service;

import com.hotel.hotel.dto.ConfirmAvailabilityRequest;
import com.hotel.hotel.dto.HotelDto;
import com.hotel.hotel.dto.RoomDto;
import com.hotel.hotel.entity.Hotel;
import com.hotel.hotel.entity.Room;
import com.hotel.hotel.mapper.HotelMapper;
import com.hotel.hotel.repository.HotelRepository;
import com.hotel.hotel.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class HotelService
{    
    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final HotelMapper hotelMapper;
    
    public List<HotelDto> getAllHotels()
    {
        List<Hotel> hotels = hotelRepository.findAll();

        return hotels
                .stream()
                .map(hotelMapper::toDto)
                .toList();
    }
    
    public HotelDto createHotel(HotelDto hotelDto)
    {
        Hotel hotel = new Hotel();
        hotel.setName(hotelDto.getName());
        hotel.setAddress(hotelDto.getAddress());
        hotel = hotelRepository.save(hotel);

        return hotelMapper.toDto(hotel);
    }
    
    public RoomDto createRoom(RoomDto roomDto)
    {
        Hotel hotel = hotelRepository.
                        findById(roomDto.getHotelId())
                        .orElseThrow(() -> new RuntimeException("Hotel not found"));
        
        Room room = new Room();
        room.setHotel(hotel);
        room.setNumber(roomDto.getNumber());
        room.setAvailable(roomDto.getAvailable());
        room.setTimesBooked(roomDto.getTimesBooked() != null ?
                                roomDto.getTimesBooked() :0);
        
        room = roomRepository.save(room);

        return hotelMapper.toRoomDto(room);
    }
    
    public List<RoomDto> getAvailableRooms(LocalDate startDate, LocalDate endDate)
    {
        List<Room> rooms = roomRepository.findAvailableRooms(startDate, endDate);

        return hotelMapper.toRoomDtoList(rooms);
    }
    
    public List<RoomDto> getRecommendedRooms(LocalDate startDate, LocalDate endDate)
    {
        List<Room> rooms = roomRepository.findRecommendedRooms(startDate, endDate);

        return hotelMapper.toRoomDtoList(rooms);
    }
    
    @Transactional
    public boolean confirmAvailability(Long roomId, ConfirmAvailabilityRequest request)
    {
        log.info("Confirming availability for room {} with booking {}", roomId, request.getBookingId());

        Optional<Room> roomOpt = roomRepository.findById(roomId);
        if (roomOpt.isEmpty()) {
            log.warn("Room {} not found", roomId);
            return false;
        }

        Room room = roomOpt.get();
        if (!room.getAvailable()) {
            log.warn("Room {} is not available", roomId);
            return false;
        }

        List<Room> availableRooms = roomRepository.findAvailableRooms(request.getStartDate(), request.getEndDate());
        boolean isAvailable = availableRooms.stream().anyMatch(r -> r.getId().equals(roomId));
        if (!isAvailable) {
            log.warn("Room {} is not available for dates {} to {}", roomId, request.getStartDate(), request.getEndDate());
            return false;
        }
        
        room.setTempBookingId(request.getBookingId());
        room.setTempBookingStart(request.getStartDate());
        room.setTempBookingEnd(request.getEndDate());
        roomRepository.save(room);
        
        log.info("Temporary booking set for room {} with booking {}", roomId, request.getBookingId());
        return true;
    }
    
    @Transactional
    public void releaseRoom(String bookingId)
    {
        log.info("Releasing room for booking {}", bookingId);

        Room room = roomRepository.findByTempBookingId(bookingId);
        if (room != null)
        {
            room.setTempBookingId(null);
            room.setTempBookingStart(null);
            room.setTempBookingEnd(null);
            roomRepository.save(room);
            log.info("Room released for booking {}", bookingId);
        }
        else
        {
            log.warn("No temporary booking found for {}", bookingId);
        }
    }
    
    @Transactional
    public void confirmBooking(String bookingId)
    {
        log.info("Confirming booking {}", bookingId);
        
        Room room = roomRepository.findByTempBookingId(bookingId);
        if (room != null)
        {
            room.setTimesBooked(room.getTimesBooked() + 1);
            room.setTempBookingId(null);
            room.setTempBookingStart(null);
            room.setTempBookingEnd(null);
            roomRepository.save(room);

            log.info("Booking {} confirmed and timesBooked incremented", bookingId);
        }
        else
        {
            log.warn("No temporary booking found for {}", bookingId);
        }
    }
}
