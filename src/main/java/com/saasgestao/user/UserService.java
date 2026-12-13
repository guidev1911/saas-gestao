package com.saasgestao.user;

import com.saasgestao.auth.CustomUserDetails;
import com.saasgestao.common.EmailAlreadyUsedException;
import com.saasgestao.common.ForbiddenOperationException;
import com.saasgestao.common.ResourceNotFoundException;
import com.saasgestao.user.UserDtos.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse create(CreateUserRequest req, CustomUserDetails actor) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyUsedException(email);
        }

        // O novo usuário SEMPRE nasce na empresa de quem o criou. O tenant nunca vem do corpo da requisição.
        User user = new User(actor.getTenantId(), req.name().trim(), email,
                passwordEncoder.encode(req.password()));
        user.replaceRoles(resolveRoles(req.roles()));

        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list(CustomUserDetails actor) {
        return userRepository.findAllByTenantIdOrderByName(actor.getTenantId())
                .stream().map(UserResponse::from).toList();
    }

    @Transactional
    public UserResponse updateRoles(UUID id, UpdateRolesRequest req, CustomUserDetails actor) {
        User target = findInTenant(id, actor);
        preventSelfChange(target, actor, "alterar os próprios papéis");
        target.replaceRoles(resolveRoles(req.roles()));
        return UserResponse.from(target);
    }

    @Transactional
    public UserResponse updateStatus(UUID id, UpdateStatusRequest req, CustomUserDetails actor) {
        User target = findInTenant(id, actor);
        preventSelfChange(target, actor, "desativar a própria conta");
        target.setEnabled(req.enabled());
        return UserResponse.from(target);
    }

    // Usuário de outra empresa é tratado como inexistente (404), igual fizemos com clientes.
    private User findInTenant(UUID id, CustomUserDetails actor) {
        return userRepository.findByIdAndTenantId(id, actor.getTenantId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
    }

    // Garante que a empresa nunca fique sem ADMIN: quem altera é sempre outro admin.
    private void preventSelfChange(User target, CustomUserDetails actor, String action) {
        if (target.getId().equals(actor.getId())) {
            throw new ForbiddenOperationException("Você não pode " + action);
        }
    }

    private Set<Role> resolveRoles(Set<RoleName> names) {
        List<String> wanted = names.stream().map(Enum::name).toList();
        Set<Role> roles = new HashSet<>(roleRepository.findByNameIn(wanted));
        if (roles.size() != wanted.size()) {
            throw new IllegalStateException("Papéis não encontrados no banco: " + wanted);
        }
        return roles;
    }
}
