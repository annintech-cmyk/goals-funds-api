package com.annintech.goalsfunds.service;

import com.annintech.goalsfunds.dto.UserRequest;
import com.annintech.goalsfunds.dto.UserResponse;
import com.annintech.goalsfunds.entity.User;
import com.annintech.goalsfunds.exception.ResourceNotFoundException;
import com.annintech.goalsfunds.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void registerCreatesNewUser() {
        when(userRepository.findByEmail("ann@example.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenReturn(new User(1L, "ann@example.com", "Ann"));

        UserResponse result = userService.register(new UserRequest("ann@example.com", "Ann"));

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.message()).isEqualTo("User registered");
    }

    @Test
    void registerReturnsExistingUserWithoutSaving() {
        when(userRepository.findByEmail("ann@example.com"))
                .thenReturn(Optional.of(new User(1L, "ann@example.com", "Ann")));

        UserResponse result = userService.register(new UserRequest("ann@example.com", "Ann"));

        assertThat(result.message()).isEqualTo("User already registered");
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginSucceedsWhenEmailAndNameMatch() {
        when(userRepository.findByEmail("ann@example.com"))
                .thenReturn(Optional.of(new User(1L, "ann@example.com", "Ann")));

        assertThat(userService.login(new UserRequest("ann@example.com", "ann")).message())
                .isEqualTo("Login successful");
    }

    @Test
    void loginFailsWhenNameDoesNotMatch() {
        when(userRepository.findByEmail("ann@example.com"))
                .thenReturn(Optional.of(new User(1L, "ann@example.com", "Ann")));

        assertThatThrownBy(() -> userService.login(new UserRequest("ann@example.com", "Bob")))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
