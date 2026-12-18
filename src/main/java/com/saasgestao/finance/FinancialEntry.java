package com.saasgestao.finance;

import com.saasgestao.common.BusinessRuleException;
import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Um lançamento financeiro. As regras de transição de estado ficam AQUI, na própria entidade,
 * para que nenhum caminho do código consiga, por exemplo, pagar um lançamento cancelado.
 */
@Entity
@Table(name = "financial_entries")
public class FinancialEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @TenantId
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private EntryType type;

    @Column(nullable = false, length = 200)
    private String description;

    // Dinheiro é sempre BigDecimal (nunca double/float, que acumulam erro de arredondamento)
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EntryStatus status = EntryStatus.PENDING;

    @Column(name = "payment_date")
    private LocalDate paymentDate;

    @Column(name = "customer_id")
    private UUID customerId;

    @Column(name = "supplier_id")
    private UUID supplierId;

    // Controle de concorrência otimista: se dois pagamentos chegam juntos, o segundo falha em vez de sobrescrever
    @Version
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected FinancialEntry() {}

    public FinancialEntry(EntryType type, String description, BigDecimal amount, LocalDate dueDate,
                          UUID customerId, UUID supplierId) {
        this.type = type;
        this.description = description;
        this.amount = amount;
        this.dueDate = dueDate;
        this.customerId = customerId;
        this.supplierId = supplierId;
    }

    public void update(String description, BigDecimal amount, LocalDate dueDate,
                       UUID customerId, UUID supplierId) {
        requirePending("editados");
        this.description = description;
        this.amount = amount;
        this.dueDate = dueDate;
        this.customerId = customerId;
        this.supplierId = supplierId;
    }

    public void pay(LocalDate paymentDate) {
        requirePending("pagos");
        this.status = EntryStatus.PAID;
        this.paymentDate = paymentDate;
    }

    public void cancel() {
        if (status == EntryStatus.PAID) {
            throw new BusinessRuleException("Um lançamento já pago não pode ser cancelado");
        }
        if (status == EntryStatus.CANCELED) {
            throw new BusinessRuleException("O lançamento já está cancelado");
        }
        this.status = EntryStatus.CANCELED;
    }

    /** Atrasado = ainda pendente e com vencimento anterior a hoje. */
    public boolean isOverdue(LocalDate today) {
        return status == EntryStatus.PENDING && dueDate.isBefore(today);
    }

    private void requirePending(String action) {
        if (status != EntryStatus.PENDING) {
            throw new BusinessRuleException(
                    "Apenas lançamentos pendentes podem ser " + action + " (status atual: " + status + ")");
        }
    }

    public UUID getId() { return id; }
    public EntryType getType() { return type; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getDueDate() { return dueDate; }
    public EntryStatus getStatus() { return status; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public UUID getCustomerId() { return customerId; }
    public UUID getSupplierId() { return supplierId; }
    public Instant getCreatedAt() { return createdAt; }
}
