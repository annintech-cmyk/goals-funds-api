package com.annintech.goalsfunds.dto;

/** Returned by /api/auth/login: the user plus the JWT to send on every other request. */
public record LoginResponse(Long id, String email, String name, String message,
                            String token, String tokenType, long expiresIn) {

    public static LoginResponse of(UserResponse user, String token, long expiresIn) {
        return new LoginResponse(user.id(), user.email(), user.name(), user.message(),
                token, "Bearer", expiresIn);
    }
}
