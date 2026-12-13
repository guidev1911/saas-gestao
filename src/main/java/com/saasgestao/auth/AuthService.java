package com.saasgestao.auth;

import com.saasgestao.auth.AuthDtos.*;
import com.saasgestao.common.EmailAlreadyUsedException;
import com.saasgestao.tenant.Tenant;
import com.saasgestao.tenant.TenantRepository;
import com.saasgestao.user.RoleRepository;
import com.saasgestao.user.User;
import com.saasgestao.user.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(TenantRepository tenantRepository, UserRepository userRepository,
                       RoleRepository roleRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService) {
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    /** Cria a empresa (tenant) e o primeiro usuário, que nasce como ADMIN. */
    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyUsedException(email);
        }

        Tenant tenant = tenantRepository.save(new Tenant(req.companyName().trim()));

        User user = new User(tenant.getId(), req.name().trim(), email, passwordEncoder.encode(req.password()));
        user.getRoles().add(roleRepository.findByName("ADMIN").orElseThrow());
        userRepository.save(user);

        return toResponse(CustomUserDetails.from(user));
    }

    public AuthResponse login(LoginRequest req) {
        // Delega ao Spring Security: busca o usuário, compara a senha com BCrypt
        // e lança BadCredentialsException se algo estiver errado.
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email().trim().toLowerCase(), req.password()));

        return toResponse((CustomUserDetails) auth.getPrincipal());
    }

    private AuthResponse toResponse(CustomUserDetails user) {
        return new AuthResponse(jwtService.generateToken(user), "Bearer", jwtService.getExpirationMs());
    }
}
