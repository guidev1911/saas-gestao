CREATE TABLE customers (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id  UUID         NOT NULL REFERENCES tenants (id),
    name       VARCHAR(150) NOT NULL,
    email      VARCHAR(180),
    phone      VARCHAR(30),
    document   VARCHAR(20),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_customers_tenant ON customers (tenant_id);

-- O mesmo documento pode existir em empresas diferentes, mas não duas vezes na mesma empresa
CREATE UNIQUE INDEX uq_customers_tenant_document
    ON customers (tenant_id, document) WHERE document IS NOT NULL;
