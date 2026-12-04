package com.annintech.goalsfunds.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Body for /api/auth/register and /api/auth/login. */
public record UserRequest(
        @NotBlank @Email String email,
        @NotBlank String name) {
}
