package com.example.gamequest.controller;

import com.example.gamequest.dto.AuthDtos.*;
import com.example.gamequest.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public Account signup(@Valid @RequestBody Credentials request) {
        return auth.signup(request);
    }

    @PostMapping("/login")
    public Token login(@Valid @RequestBody Credentials request) {
        return auth.login(request);
    }
}
