-- Defesa em profundidade: o banco garante que um lançamento só aponte para cliente/fornecedor
-- DA MESMA EMPRESA (chave estrangeira composta com o tenant_id).
ALTER TABLE customers ADD CONSTRAINT uq_customers_id_tenant UNIQUE (id, tenant_id);
ALTER TABLE suppliers ADD CONSTRAINT uq_suppliers_id_tenant UNIQUE (id, tenant_id);

CREATE TABLE financial_entries (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id    UUID          NOT NULL REFERENCES tenants (id),
    type         VARCHAR(20)   NOT NULL CHECK (type IN ('RECEIVABLE', 'PAYABLE')),
    description  VARCHAR(200)  NOT NULL,
    amount       NUMERIC(15,2) NOT NULL CHECK (amount > 0),
    due_date     DATE          NOT NULL,
    status       VARCHAR(20)   NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'PAID', 'CANCELED')),
    payment_date DATE,
    customer_id  UUID,
    supplier_id  UUID,
    version      BIGINT        NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),

    FOREIGN KEY (customer_id, tenant_id) REFERENCES customers (id, tenant_id),
    FOREIGN KEY (supplier_id, tenant_id) REFERENCES suppliers (id, tenant_id),

    -- conta a receber só tem cliente; conta a pagar só tem fornecedor
    CHECK (type = 'RECEIVABLE' OR customer_id IS NULL),
    CHECK (type = 'PAYABLE' OR supplier_id IS NULL),
    -- data de pagamento existe se, e somente se, o lançamento está pago
    CHECK ((status = 'PAID') = (payment_date IS NOT NULL))
);

CREATE INDEX idx_entries_tenant_due ON financial_entries (tenant_id, due_date);
CREATE INDEX idx_entries_tenant_status ON financial_entries (tenant_id, status);
