package com.saasgestao.customer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

/** Nenhuma consulta menciona tenant: o filtro é automático (@TenantId), inclusive no JPQL abaixo. */
public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    Page<Customer> findByActive(boolean active, Pageable pageable);

    @Query("""
            select c from Customer c
            where c.active = :active
              and (lower(c.name) like lower(concat('%', :term, '%'))
                or lower(c.email) like lower(concat('%', :term, '%'))
                or c.document like concat('%', :term, '%'))
            """)
    Page<Customer> search(@Param("active") boolean active, @Param("term") String term, Pageable pageable);
}
