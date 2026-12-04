package com.annintech.goalsfunds.dto;

import com.annintech.goalsfunds.entity.User;

public record UserResponse(Long id, String email, String name, String message) {

    public static UserResponse from(User user, String message) {
        return new UserResponse(user.getId(), user.getEmail(), user.getName(), message);
    }
}
