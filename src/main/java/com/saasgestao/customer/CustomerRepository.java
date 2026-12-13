package com.saasgestao.customer;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

/** Repare: nenhum método menciona tenant. O filtro é responsabilidade do Hibernate. */
public interface CustomerRepository extends JpaRepository<Customer, UUID> {}
