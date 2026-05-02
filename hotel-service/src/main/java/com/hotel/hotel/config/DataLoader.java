package com.hotel.hotel.config;

import com.hotel.hotel.entity.Hotel;
import com.hotel.hotel.entity.Room;
import com.hotel.hotel.repository.HotelRepository;
import com.hotel.hotel.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataLoader implements CommandLineRunner
{

    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;

    @Override
    public void run(String... args) throws Exception
    {
        log.info("=== Loading data ===");
        
        // Create hotels
        Hotel Radisson = createHotel("Radisson Blu Olympiyskiy Hotel", "Moscow, st. Samarskaya, house 1.");
        Hotel Brosko = createHotel("Brosko Hotel", "Moscow, st. New Arbat, house 21, build 2.");
        Hotel Delta = createHotel("Delta Ismailovo", "Moscow, Ismailovo highway, house 71");
        
        // Create rooms for Grand Radisson Blu Olympiyskiy Hotel
        createRooms(Radisson, 10, 1, 4);
        
        // Create rooms for Brosko Hotel
        createRooms(Brosko, 15, 1, 6);
        
        // Create rooms for Delta Ismailovo
        createRooms(Delta, 20, 1, 7);
        
        log.info("=== success ===");
    }
    
    private Hotel createHotel(String name, String address)
    {
        Hotel hotel = new Hotel();
        hotel.setName(name);
        hotel.setAddress(address);
        return hotelRepository.save(hotel);
    }
    
    private void createRooms(Hotel hotel, int roomCount, int startFloor, int endFloor)
    {
        int roomsPerFloor = roomCount / (endFloor - startFloor + 1);
        
        for (int floor = startFloor; floor <= endFloor; floor++)
        {
            for (int rNum = 1; rNum <= roomsPerFloor; rNum++)
            {
                Room room = new Room();
                room.setHotel(hotel);
                room.setNumber(String.format("%d%02d", floor, rNum));
                room.setAvailable(true);
                room.setTimesBooked(0);

                roomRepository.save(room);
            }
        }
    }
}
