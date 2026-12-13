package com.saasgestao.user;

import com.saasgestao.auth.CustomUserDetails;
import com.saasgestao.user.UserDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** Gestão de usuários da própria empresa: somente ADMIN. */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request,
                               @AuthenticationPrincipal CustomUserDetails actor) {
        return service.create(request, actor);
    }

    @GetMapping
    public List<UserResponse> list(@AuthenticationPrincipal CustomUserDetails actor) {
        return service.list(actor);
    }

    @PutMapping("/{id}/roles")
    public UserResponse updateRoles(@PathVariable UUID id,
                                    @Valid @RequestBody UpdateRolesRequest request,
                                    @AuthenticationPrincipal CustomUserDetails actor) {
        return service.updateRoles(id, request, actor);
    }

    @PutMapping("/{id}/status")
    public UserResponse updateStatus(@PathVariable UUID id,
                                     @Valid @RequestBody UpdateStatusRequest request,
                                     @AuthenticationPrincipal CustomUserDetails actor) {
        return service.updateStatus(id, request, actor);
    }
}
