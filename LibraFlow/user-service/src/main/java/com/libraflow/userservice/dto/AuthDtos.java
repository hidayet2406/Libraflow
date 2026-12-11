package com.libraflow.userservice.dto;

import com.libraflow.userservice.entity.UserAccount;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() { }

    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String password) { }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 1, max = 72) String password) { }

    public record UserResponse(UUID id, String fullName, String email, String role, Instant createdAt) {
        public static UserResponse from(UserAccount user) {
            return new UserResponse(user.getId(), user.getFullName(), user.getEmail(),
                    user.getRole().name(), user.getCreatedAt());
        }
    }

    public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) { }
}
