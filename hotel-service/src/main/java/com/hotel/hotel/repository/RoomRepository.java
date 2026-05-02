package com.hotel.hotel.repository;

import com.hotel.hotel.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long>
{
    List<Room> findByHotelIdAndAvailableTrue(Long hotelId);
    
    @Query("SELECT r FROM Room r WHERE r.available = true")
    List<Room> findAvailableRooms(@Param("startDate") LocalDate startDate, 
                                  @Param("endDate") LocalDate endDate);
    
    @Query("SELECT r FROM Room r WHERE r.available = true ORDER BY r.timesBooked ASC, r.id ASC")
    List<Room> findRecommendedRooms(@Param("startDate") LocalDate startDate, 
                                    @Param("endDate") LocalDate endDate);
    
    @Query("SELECT r FROM Room r WHERE r.tempBookingId = :bookingId")
    Room findByTempBookingId(@Param("bookingId") String bookingId);
}
