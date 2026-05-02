package com.hotel.booking.config;

import com.hotel.booking.entity.Booking;
import com.hotel.booking.entity.User;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.booking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataLoader implements CommandLineRunner
{
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final BookingRepository bookingRepository;

    @Override
    public void run(String... args) throws Exception
    {
        log.info("=== Loading data ===");
        
        // Create admin user (Ilya)
        User admin = new User();
        admin.setUsername("Ilya");
        admin.setPassword(passwordEncoder.encode("1ly@123"));
        admin.setRole(User.Role.ADMIN);
        userRepository.save(admin);
        
        // Create test users
        User user1 = createUser("Pavel", "qwerty123", User.Role.USER);
        User user2 = createUser("Maria", "qwerty456", User.Role.USER);
        User user3 = createUser("Alexa", "qwerty789", User.Role.USER);
        
        log.info("Created users: Pavel, Maria, Alexa, Ilya");

        // Create sample bookings
        createBooking(user1, 1L, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3), Booking.BookingStatus.CONFIRMED);
        createBooking(user1, 2L, LocalDate.now().plusDays(5), LocalDate.now().plusDays(7), Booking.BookingStatus.PENDING);
        createBooking(user2, 3L, LocalDate.now().plusDays(2), LocalDate.now().plusDays(4), Booking.BookingStatus.CONFIRMED);
        createBooking(user3, 1L, LocalDate.now().plusDays(10), LocalDate.now().plusDays(12), Booking.BookingStatus.CANCELLED);
    
        log.info("Created sample bookings for testing");

        log.info("=== success ===");
    }
    
    private User createUser(String username, String password, User.Role role)
    {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);

        return userRepository.save(user);
    }
    
    private void createBooking(User user, Long roomId, LocalDate startDate, LocalDate endDate, Booking.BookingStatus status)
    {
        Booking booking = new Booking();
        booking.setUser(user);
        booking.setRoomId(roomId);
        booking.setStartDate(startDate);
        booking.setEndDate(endDate);
        booking.setStatus(status);
        booking.setCreatedAt(LocalDateTime.now());

        bookingRepository.save(booking);
    }
}
