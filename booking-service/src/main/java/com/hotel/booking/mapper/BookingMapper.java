package com.hotel.booking.mapper;

import com.hotel.booking.dto.BookingDto;
import com.hotel.booking.dto.UserDto;
import com.hotel.booking.entity.Booking;
import com.hotel.booking.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class BookingMapper
{
    public BookingDto toDto(Booking booking)
    {
        if (booking == null)
        {
            return null;
        }
        
        BookingDto dto = new BookingDto();
        dto.setId(booking.getId());
        dto.setUserId(booking.getUser().getId());
        dto.setRoomId(booking.getRoomId());
        dto.setStartDate(booking.getStartDate());
        dto.setEndDate(booking.getEndDate());
        dto.setStatus(booking.getStatus());
        dto.setCreatedAt(booking.getCreatedAt());
    
        return dto;
    }
    
    public UserDto toDto(User user)
    {
        if (user == null)
        {
            return null;
        }
        
        UserDto dto = new UserDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setRole(user.getRole());

        return dto;
    }
    
    public List<BookingDto> toBookingDtoList(List<Booking> bookings)
    {
        if (bookings == null)
        {
            return null;
        }

        return bookings
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }
}
