package com.saasgestao.auth;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class MeController {

    public record MeResponse(UUID id, UUID tenantId, String email, List<String> roles) {}

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal CustomUserDetails user) {
        return new MeResponse(user.getId(), user.getTenantId(), user.getUsername(),
                user.getAuthorities().stream().map(Object::toString).toList());
    }

    /** Endpoint de demonstração de autorização por papel (RBAC). */
    @GetMapping("/admin/ping")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> adminPing() {
        return Map.of("message", "pong (somente ADMIN)");
    }
}
