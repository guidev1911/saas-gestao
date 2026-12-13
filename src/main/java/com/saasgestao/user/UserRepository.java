package com.saasgestao.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    // Filtro de tenant EXPLÍCITO: User não usa @TenantId, então toda consulta de gestão passa o tenantId.
    List<User> findAllByTenantIdOrderByName(UUID tenantId);
    Optional<User> findByIdAndTenantId(UUID id, UUID tenantId);
}
