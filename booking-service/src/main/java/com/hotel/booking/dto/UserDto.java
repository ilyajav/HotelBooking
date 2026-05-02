package com.hotel.booking.dto;

import com.hotel.booking.entity.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDto
{
    private Long id;
    private String username;
    private String password;
    private User.Role role;
}
