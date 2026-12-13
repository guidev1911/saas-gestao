package com.saasgestao.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(max = 150) String companyName,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Email @Size(max = 180) String email,
            // BCrypt só considera os primeiros 72 bytes
            @NotBlank @Size(min = 8, max = 72) String password) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {}

    public record AuthResponse(String token, String type, long expiresInMs) {}
}
