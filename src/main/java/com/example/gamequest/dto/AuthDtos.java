package com.example.gamequest.dto;

import com.example.gamequest.entity.AppUser;
import com.example.gamequest.entity.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record Credentials(@NotBlank @Size(max = 255) String username,
                              @NotBlank @Size(max = 72) String password) {}

    public record Account(Long id, String username, Role role) {
        public static Account from(AppUser user) {
            return new Account(user.getId(), user.getUsername(), user.getRole());
        }
    }

    public record Token(String token) {}
}
