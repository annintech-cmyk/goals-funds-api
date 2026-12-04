package com.annintech.goalsfunds.controller;

import com.annintech.goalsfunds.dto.LoginResponse;
import com.annintech.goalsfunds.dto.UserRequest;
import com.annintech.goalsfunds.dto.UserResponse;
import com.annintech.goalsfunds.security.TokenService;
import com.annintech.goalsfunds.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * POST /api/auth/register  {"email":"ann@example.com","name":"Ann"}
 * POST /api/auth/login     {"email":"ann@example.com","name":"Ann"}  returns a JWT in "token"
 *
 * Both are public (see SecurityConfig). Send the token on every other request:
 *   Authorization: Bearer <token>
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final TokenService tokenService;

    public AuthController(UserService userService, TokenService tokenService) {
        this.userService = userService;
        this.tokenService = tokenService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody UserRequest request) {
        return userService.register(request);
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody UserRequest request) {
        UserResponse user = userService.login(request);
        String token = tokenService.issueToken(user.email(), user.name());
        return LoginResponse.of(user, token, tokenService.getExpirySeconds());
    }
}
