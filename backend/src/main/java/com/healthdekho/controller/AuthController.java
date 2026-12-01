package com.healthdekho.controller;

import com.healthdekho.dto.auth.AuthResponse;
import com.healthdekho.dto.auth.CustomerProfileDto;
import com.healthdekho.dto.auth.LoginRequest;
import com.healthdekho.dto.auth.RegisterRequest;
import com.healthdekho.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @GetMapping("/me")
    public ResponseEntity<CustomerProfileDto> currentProfile() {
        return ResponseEntity.ok(authService.getCurrentProfile());
    }
}
