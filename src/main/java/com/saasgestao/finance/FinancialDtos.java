package com.saasgestao.finance;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class FinancialDtos {

    private FinancialDtos() {}

    public record CreateEntryRequest(
            @NotNull EntryType type,
            @NotBlank @Size(max = 200) String description,
            @NotNull @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero")
            @Digits(integer = 13, fraction = 2, message = "Use no máximo 2 casas decimais") BigDecimal amount,
            @NotNull LocalDate dueDate,
            UUID customerId,
            UUID supplierId) {}

    /** O tipo (receber/pagar) não muda depois de criado, por isso não está aqui. */
    public record UpdateEntryRequest(
            @NotBlank @Size(max = 200) String description,
            @NotNull @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero")
            @Digits(integer = 13, fraction = 2, message = "Use no máximo 2 casas decimais") BigDecimal amount,
            @NotNull LocalDate dueDate,
            UUID customerId,
            UUID supplierId) {}

    /** Corpo opcional: sem data, o pagamento vale para hoje. */
    public record PayRequest(LocalDate paymentDate) {}

    public record EntryResponse(UUID id, EntryType type, String description, BigDecimal amount,
                                LocalDate dueDate, EntryStatus status, boolean overdue,
                                LocalDate paymentDate, UUID customerId, UUID supplierId, Instant createdAt) {

        public static EntryResponse from(FinancialEntry e, LocalDate today) {
            return new EntryResponse(e.getId(), e.getType(), e.getDescription(), e.getAmount(),
                    e.getDueDate(), e.getStatus(), e.isOverdue(today), e.getPaymentDate(),
                    e.getCustomerId(), e.getSupplierId(), e.getCreatedAt());
        }
    }
}
