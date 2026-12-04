package com.annintech.goalsfunds.service;

import com.annintech.goalsfunds.dto.UserRequest;
import com.annintech.goalsfunds.dto.UserResponse;
import com.annintech.goalsfunds.entity.User;
import com.annintech.goalsfunds.exception.ResourceNotFoundException;
import com.annintech.goalsfunds.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Very simple "login": a user is identified by email + name only.
 * NOTE: no password. AuthController turns a successful login into a JWT (see security/).
 * For learning only: a real app would also check a password (hashed with BCrypt).
 */
@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Creates the user, or returns the existing one if the email is already registered. */
    @Transactional
    public UserResponse register(UserRequest request) {
        return userRepository.findByEmail(request.email())
                .map(existing -> UserResponse.from(existing, "User already registered"))
                .orElseGet(() -> {
                    User saved = userRepository.save(new User(null, request.email(), request.name()));
                    return UserResponse.from(saved, "User registered");
                });
    }

    /** Succeeds when a user with this email exists and the name matches. */
    @Transactional(readOnly = true)
    public UserResponse login(UserRequest request) {
        User user = userRepository.findByEmail(request.email())
                .filter(u -> u.getName().equalsIgnoreCase(request.name()))
                .orElseThrow(() -> new ResourceNotFoundException("No user with that email and name"));
        return UserResponse.from(user, "Login successful");
    }
}
