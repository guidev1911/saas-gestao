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

    /** Preenchido e filtrado automaticamente pelo Hibernate (ver Fase 2). */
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

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Customer() {}

    public Customer(String name, String email, String phone, String document) {
        update(name, email, phone, document);
    }

    public void update(String name, String email, String phone, String document) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.document = document;
    }

    public void setActive(boolean active) { this.active = active; }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getDocument() { return document; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}
