package com.saasgestao.finance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

/** O filtro por empresa continua automático (@TenantId), inclusive nas consultas montadas por Specification. */
public interface FinancialEntryRepository
        extends JpaRepository<FinancialEntry, UUID>, JpaSpecificationExecutor<FinancialEntry> {}
