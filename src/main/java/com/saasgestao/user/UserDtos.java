package com.saasgestao.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class UserDtos {

    private UserDtos() {}

    public record CreateUserRequest(
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Email @Size(max = 180) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotEmpty Set<RoleName> roles) {}

    public record UpdateRolesRequest(@NotEmpty Set<RoleName> roles) {}

    public record UpdateStatusRequest(@NotNull Boolean enabled) {}

    public record UserResponse(UUID id, String name, String email, boolean enabled,
                               List<String> roles, Instant createdAt) {
        public static UserResponse from(User u) {
            List<String> roles = u.getRoles().stream().map(Role::getName).sorted().toList();
            return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.isEnabled(), roles, u.getCreatedAt());
        }
    }
}
