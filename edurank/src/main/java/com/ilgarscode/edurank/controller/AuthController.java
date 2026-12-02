package com.ilgarscode.edurank.controller;

import com.ilgarscode.edurank.dto.login.LoginRequestDto;
import com.ilgarscode.edurank.dto.login.LoginResponseDto;
import com.ilgarscode.edurank.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponseDto login(
            @Valid @RequestBody LoginRequestDto request
    ) {
        return authService.login(request);
    }
}
