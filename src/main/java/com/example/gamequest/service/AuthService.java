package com.example.gamequest.service;

import com.example.gamequest.dto.AuthDtos.*;
import com.example.gamequest.entity.*;
import com.example.gamequest.repository.AppUserRepository;
import com.example.gamequest.security.JwtTokens;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import static org.springframework.http.HttpStatus.*;

@Service
public class AuthService {
    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    private final JwtTokens tokens;

    public AuthService(AppUserRepository users, PasswordEncoder passwords, JwtTokens tokens) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    @Transactional
    public Account signup(Credentials request) {
        checkPasswordLength(request.password());
        String username = request.username().strip();
        if (users.existsByUsername(username)) {
            throw new ResponseStatusException(CONFLICT, "username already exists");
        }
        var user = new AppUser();
        user.setUsername(username);
        user.setRole(Role.USER);
        user.setPasswordHash(passwords.encode(request.password()));
        try {
            return Account.from(users.saveAndFlush(user));
        } catch (DataIntegrityViolationException duplicate) {
            throw new ResponseStatusException(CONFLICT, "username already exists", duplicate);
        }
    }

    public Token login(Credentials request) {
        checkPasswordLength(request.password());
        var user = users.findByUsername(request.username().strip())
                .filter(u -> passwords.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "invalid username or password"));
        return new Token(tokens.issue(user.getId()));
    }

    private void checkPasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(BAD_REQUEST, "password must be at most 72 bytes");
        }
    }
}
