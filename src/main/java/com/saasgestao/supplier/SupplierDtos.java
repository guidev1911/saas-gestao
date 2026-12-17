package com.saasgestao.supplier;

import com.saasgestao.common.Documents;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class SupplierDtos {

    private SupplierDtos() {}

    public record SupplierRequest(
            @NotBlank @Size(max = 150) String name,
            @Email @Size(max = 180) String email,
            @Size(max = 30) String phone,
            @Pattern(regexp = Documents.CPF_CNPJ_REGEX, message = "Informe um CPF (11 dígitos) ou CNPJ (14 dígitos)")
            String document) {}

    public record SupplierResponse(UUID id, String name, String email, String phone,
                                   String document, boolean active, Instant createdAt) {
        public static SupplierResponse from(Supplier c) {
            return new SupplierResponse(c.getId(), c.getName(), c.getEmail(), c.getPhone(),
                    c.getDocument(), c.isActive(), c.getCreatedAt());
        }
    }
}
