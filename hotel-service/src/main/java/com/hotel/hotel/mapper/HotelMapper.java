package com.hotel.hotel.mapper;

import com.hotel.hotel.dto.HotelDto;
import com.hotel.hotel.dto.RoomDto;
import com.hotel.hotel.entity.Hotel;
import com.hotel.hotel.entity.Room;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class HotelMapper
{    
    public HotelDto toDto(Hotel hotel)
    {
        if (hotel == null)
        {
            return null;
        }
        
        HotelDto dto = new HotelDto();
        dto.setId(hotel.getId());
        dto.setName(hotel.getName());
        dto.setAddress(hotel.getAddress());

        return dto;
    }
    
    public RoomDto toRoomDto(Room room)
    {
        if (room == null)
        {
            return null;
        }
        
        RoomDto dto = new RoomDto();
        dto.setId(room.getId());
        dto.setHotelId(room.getHotel().getId());
        dto.setNumber(room.getNumber());
        dto.setAvailable(room.getAvailable());
        dto.setTimesBooked(room.getTimesBooked());

        return dto;
    }
    
    public List<RoomDto> toRoomDtoList(List<Room> rooms)
    {
        if (rooms == null)
        {
            return null;
        }

        return rooms
                .stream()
                .map(this::toRoomDto)
                .collect(Collectors.toList());
    }
}
