package com.example.gamequest.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.example.gamequest.dto.AuthDtos.*;
import com.example.gamequest.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Accounts")
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @Operation(summary = "A1 · Create a player account")
    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public Account signup(@Valid @RequestBody Credentials request) {
        return auth.signup(request);
    }

    @Operation(summary = "A2 · Log in and issue a token")
    @PostMapping("/login")
    public Token login(@Valid @RequestBody Credentials request) {
        return auth.login(request);
    }
}
