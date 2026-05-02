package com.hotel.booking.controller;

import com.hotel.booking.dto.*;
import com.hotel.booking.service.BookingService;
import com.hotel.booking.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@Tag(name = "Booking Management", description = "Booking and user management operations")
public class BookingController
{    
    private final BookingService bookingService;
    private final UserService userService;
    
    /* ======================= USER endpoints ======================= */

    @PostMapping("/user/register")
    @Operation(summary = "Register user", description = "Register a new user and get JWT token")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request)
    {
        return ResponseEntity.ok(userService.register(request));
    }
    
    @PostMapping("/user/auth")
    @Operation(summary = "Authenticate user", description = "Authenticate user and get JWT token")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request)
    {
        return ResponseEntity.ok(userService.login(request));
    }
    
    @PostMapping("/booking")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Create booking", description = "Create a new booking")
    public ResponseEntity<BookingDto> createBooking(@Valid @RequestBody CreateBookingRequest request,
                                                    @RequestHeader("X-User-Name") String username)
    {
        return ResponseEntity.ok(bookingService.createBooking(request, username));
    }
    
    @GetMapping("/bookings")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Get user bookings", description = "Get booking history for current user")
    public ResponseEntity<List<BookingDto>> getUserBookings(@RequestHeader("X-User-Name") String username)
    {
        return ResponseEntity.ok(bookingService.getUserBookings(username));
    }
    
    @GetMapping("/booking/{id}")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Get booking", description = "Get booking by ID")
    public ResponseEntity<BookingDto> getBooking(@PathVariable Long id, @RequestHeader("X-User-Name") String username)
    {
        return ResponseEntity.ok(bookingService.getBooking(id, username));
    }
    
    @DeleteMapping("/booking/{id}")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Cancel booking", description = "Cancel a booking")
    public ResponseEntity<Void> cancelBooking(@PathVariable Long id, @RequestHeader("X-User-Name") String username)
    {
        bookingService.cancelBooking(id, username);
        return ResponseEntity.ok().build();
    }
    
    /* ======================= ADMIN endpoints ======================= */
    
    @GetMapping("/user")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all users", description = "Get list of all users (Admin only)")
    public ResponseEntity<List<UserDto>> getAllUsers()
    {
        return ResponseEntity.ok(userService.getAllUsers());
    }
    
    @PostMapping("/user")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create user", description = "Create a new user (Admin only)")
    public ResponseEntity<UserDto> createUser(@Valid @RequestBody UserDto userDto)
    {
        return ResponseEntity.ok(userService.createUser(userDto));
    }
    
    @PatchMapping("/user")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update user", description = "Update user information (Admin only)")
    public ResponseEntity<UserDto> updateUser(@Valid @RequestBody UserDto userDto)
    {
        return ResponseEntity.ok(userService.updateUser(userDto.getId(), userDto));
    }
    
    @DeleteMapping("/user")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete user", description = "Delete a user (Admin only)")
    public ResponseEntity<Void> deleteUser(@RequestParam Long id)
    {
        userService.deleteUser(id);
        return ResponseEntity.ok().build();
    }
}
