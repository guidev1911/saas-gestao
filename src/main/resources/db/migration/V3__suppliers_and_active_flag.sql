-- Exclusão lógica (soft delete): cliente "excluído" fica inativo e preserva o histórico
ALTER TABLE customers ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE suppliers (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id  UUID         NOT NULL REFERENCES tenants (id),
    name       VARCHAR(150) NOT NULL,
    email      VARCHAR(180),
    phone      VARCHAR(30),
    document   VARCHAR(20),
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_suppliers_tenant ON suppliers (tenant_id);

CREATE UNIQUE INDEX uq_suppliers_tenant_document
    ON suppliers (tenant_id, document) WHERE document IS NOT NULL;
