package com.panalsuite.userservice.dto;

import com.panalsuite.userservice.model.Role;
import com.panalsuite.userservice.model.User;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        Role role,
        String team
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getTeam()
        );
    }
}