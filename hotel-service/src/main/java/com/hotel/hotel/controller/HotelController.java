package com.hotel.hotel.controller;

import com.hotel.hotel.dto.ConfirmAvailabilityRequest;
import com.hotel.hotel.dto.HotelDto;
import com.hotel.hotel.dto.RoomDto;
import com.hotel.hotel.service.HotelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/hotels")
@RequiredArgsConstructor
@Tag(name = "Hotel Management Service", description = "Hotels and their rooms management operations")
public class HotelController
{
    private final HotelService hotelService;
    
    @GetMapping
    @Operation(summary = "Get all hotels", description = "Retrieve list of all hotels")
    public ResponseEntity<List<HotelDto>> getAllHotels()
    {
        return ResponseEntity.ok(hotelService.getAllHotels());
    }
    
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create hotel", description = "Create a new hotel (Admin only)")
    public ResponseEntity<HotelDto> createHotel(@RequestBody HotelDto hotelDto)
    {
        return ResponseEntity.ok(hotelService.createHotel(hotelDto));
    }
    
    @PostMapping("/rooms")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create room", description = "Create a new room in a hotel (Admin only)")
    public ResponseEntity<RoomDto> createRoom(@RequestBody RoomDto roomDto)
    {
        return ResponseEntity.ok(hotelService.createRoom(roomDto));
    }
    
    @GetMapping("/rooms")
    @Operation(summary = "Get available rooms", description = "Get all available rooms for given dates")
    public ResponseEntity<List<RoomDto>> getAvailableRooms(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate)
    {
        return ResponseEntity.ok(hotelService.getAvailableRooms(startDate, endDate));
    }
    
    @GetMapping("/rooms/recommend")
    @Operation(summary = "Get recommended rooms", description = "Get recommended rooms sorted by booking frequency")
    public ResponseEntity<List<RoomDto>> getRecommendedRooms(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate)
    {
        return ResponseEntity.ok(hotelService.getRecommendedRooms(startDate, endDate));
    }
    
    @PostMapping("/rooms/{id}/confirm-availability")
    @Operation(summary = "Confirm room availability", description = "Confirm room availability for booking (Internal)")
    public ResponseEntity<Boolean> confirmAvailability(
            @PathVariable Long id,
            @RequestBody ConfirmAvailabilityRequest request)
    {
        boolean available = hotelService.confirmAvailability(id, request);
        return ResponseEntity.ok(available);
    }
    
    @PostMapping("/rooms/{id}/release")
    @Operation(summary = "Release room", description = "Release temporary room booking (Internal)")
    public ResponseEntity<Void> releaseRoom(
            @PathVariable Long id,
            @RequestParam String bookingId)
    {
        hotelService.releaseRoom(bookingId);
        return ResponseEntity.ok().build();
    }
    
    @PostMapping("/rooms/confirm-booking")
    @Operation(summary = "Confirm booking", description = "Confirm booking and increment times booked (Internal)")
    public ResponseEntity<Void> confirmBooking(@RequestParam String bookingId)
    {
        hotelService.confirmBooking(bookingId);
        return ResponseEntity.ok().build();
    }
}
