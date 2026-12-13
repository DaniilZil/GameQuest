package com.example.gamequest.dto;

import com.example.gamequest.entity.AppUser;
import com.example.gamequest.entity.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record Credentials(@NotBlank(message = "username is required")
                              @Size(max = 255, message = "username must be at most 255 characters") String username,
                              @NotBlank(message = "password is required")
                              @Size(max = 72, message = "password must be at most 72 characters") String password) {}

    public record Account(Long id, String username, Role role) {
        public static Account from(AppUser user) {
            return new Account(user.getId(), user.getUsername(), user.getRole());
        }
    }

    public record Token(String token, Account account) {}
}
