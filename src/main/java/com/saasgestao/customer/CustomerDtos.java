package com.saasgestao.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class CustomerDtos {

    private CustomerDtos() {}

    public record CustomerRequest(
            @NotBlank @Size(max = 150) String name,
            @Email @Size(max = 180) String email,
            @Size(max = 30) String phone,
            @Size(max = 20) String document) {}

    public record CustomerResponse(UUID id, String name, String email, String phone,
                                   String document, Instant createdAt) {
        public static CustomerResponse from(Customer c) {
            return new CustomerResponse(c.getId(), c.getName(), c.getEmail(), c.getPhone(),
                    c.getDocument(), c.getCreatedAt());
        }
    }
}
