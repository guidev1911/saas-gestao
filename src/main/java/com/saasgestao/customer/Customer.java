package com.saasgestao.customer;

import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customers")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * A mágica da Fase 2: com @TenantId o Hibernate (1) preenche este campo sozinho no INSERT
     * e (2) acrescenta "tenant_id = ?" em todas as leituras. Nenhum código de negócio precisa lembrar disso.
     */
    @TenantId
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 180)
    private String email;

    @Column(length = 30)
    private String phone;

    @Column(length = 20)
    private String document;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Customer() {}

    public Customer(String name, String email, String phone, String document) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.document = document;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getDocument() { return document; }
    public Instant getCreatedAt() { return createdAt; }
}
