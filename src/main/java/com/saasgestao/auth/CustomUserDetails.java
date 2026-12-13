package com.saasgestao.auth;

import com.saasgestao.user.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Representação do usuário autenticado para o Spring Security.
 * Além do básico (e-mail, senha, roles), carrega o tenantId, que usaremos para isolar os dados.
 */
public class CustomUserDetails implements UserDetails {

    private final UUID id;
    private final UUID tenantId;
    private final String email;
    private final String passwordHash;
    private final boolean enabled;
    private final List<GrantedAuthority> authorities;

    private CustomUserDetails(User user) {
        this.id = user.getId();
        this.tenantId = user.getTenantId();
        this.email = user.getEmail();
        this.passwordHash = user.getPasswordHash();
        this.enabled = user.isEnabled();
        // Convenção do Spring: papéis ganham o prefixo ROLE_ (hasRole('ADMIN') procura ROLE_ADMIN)
        this.authorities = user.getRoles().stream()
                .<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r.getName()))
                .toList();
    }

    public static CustomUserDetails from(User user) {
        return new CustomUserDetails(user);
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }
    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return email; }
    @Override public boolean isEnabled() { return enabled; }
}
