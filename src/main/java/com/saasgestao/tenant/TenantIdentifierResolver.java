package com.saasgestao.tenant;

import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * O Hibernate chama este resolver sempre que abre uma sessão para saber "de qual tenant é esta operação".
 * Com isso, entidades marcadas com @TenantId passam a ter o filtro aplicado automaticamente.
 */
@Component
public class TenantIdentifierResolver implements CurrentTenantIdentifierResolver<UUID> {

    /**
     * Valor usado quando não há tenant (ex.: cadastro e login). Nenhuma empresa real tem este id,
     * então uma consulta a dados de tenant sem contexto devolve vazio, em vez de vazar dados.
     */
    public static final UUID NO_TENANT = new UUID(0L, 0L);

    @Override
    public UUID resolveCurrentTenantIdentifier() {
        UUID tenantId = TenantContext.get();
        return tenantId != null ? tenantId : NO_TENANT;
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return true;
    }
}
