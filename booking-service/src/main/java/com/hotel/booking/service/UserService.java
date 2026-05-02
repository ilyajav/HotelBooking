package com.hotel.booking.service;

import com.hotel.booking.dto.AuthResponse;
import com.hotel.booking.dto.LoginRequest;
import com.hotel.booking.dto.RegisterRequest;
import com.hotel.booking.dto.UserDto;
import com.hotel.booking.entity.User;
import com.hotel.booking.mapper.BookingMapper;
import com.hotel.booking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService
{    
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final BookingMapper bookingMapper;
    
    @Transactional
    public AuthResponse register(RegisterRequest request)
    {
        log.info("Registering user: {}", request.getUsername());
        
        if (userRepository.existsByUsername(request.getUsername()))
        {
            throw new RuntimeException("Username already exists");
        }
        
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(User.Role.USER);
        
        user = userRepository.save(user);
        
        String token = jwtService.generateToken(user.getUsername(), user.getRole().name());
        
        log.info("User {} registered successfully", request.getUsername());

        return new AuthResponse(token, user.getUsername(), user.getRole().name());
    }
    
    public AuthResponse login(LoginRequest request)
    {
        log.info("Login attempt for user: {}", request.getUsername());
        
        User user = userRepository.findByUsername(request.getUsername()).orElseThrow(() -> new RuntimeException("Invalid credentials"));
        
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword()))
        {
            throw new RuntimeException("Invalid credentials");
        }
        
        String token = jwtService.generateToken(user.getUsername(), user.getRole().name());
        
        log.info("User {} logged in successfully", request.getUsername());

        return new AuthResponse(token, user.getUsername(), user.getRole().name());
    }
    
    public List<UserDto> getAllUsers()
    {
        List<User> users = userRepository.findAll();
        return users.stream().map(bookingMapper::toDto).toList();
    }
    
    @Transactional
    public UserDto createUser(UserDto userDto)
    {
        log.info("Creating user: {}", userDto.getUsername());
        
        if (userRepository.existsByUsername(userDto.getUsername()))
        {
            throw new RuntimeException("Username already exists");
        }
        
        User user = new User();
        user.setUsername(userDto.getUsername());
        user.setPassword(passwordEncoder.encode(userDto.getPassword()));
        user.setRole(User.Role.USER);
        user = userRepository.save(user);
        
        log.info("User {} created successfully", userDto.getUsername());
        return bookingMapper.toDto(user);
    }
    
    @Transactional
    public UserDto updateUser(Long id, UserDto userDto)
    {
        log.info("Updating user: {}", id);
        
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));
        
        user.setUsername(userDto.getUsername());
        if (userDto.getPassword() != null && !userDto.getPassword().isEmpty())
        {
            user.setPassword(passwordEncoder.encode(userDto.getPassword()));
        }
        user.setRole(userDto.getRole());
        
        user = userRepository.save(user);
        
        log.info("User {} updated successfully", id);
        return bookingMapper.toDto(user);
    }
    
    @Transactional
    public void deleteUser(Long id)
    {
        log.info("Deleting user: {}", id);
        
        if (!userRepository.existsById(id))
        {
            throw new RuntimeException("User not found");
        }
        
        userRepository.deleteById(id);
        
        log.info("User {} deleted successfully", id);
    }
    
    public User findByUsername(String username)
    {
        return userRepository.findByUsername(username).orElseThrow(() -> new RuntimeException("User not found"));
    }
}
