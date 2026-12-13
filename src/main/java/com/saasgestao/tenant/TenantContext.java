package com.saasgestao.tenant;

import java.util.UUID;

/**
 * Guarda o tenant da requisição atual. Cada requisição roda em uma thread,
 * e o ThreadLocal garante que uma requisição nunca enxergue o tenant de outra.
 */
public final class TenantContext {

    private static final ThreadLocal<UUID> CURRENT = new ThreadLocal<>();

    private TenantContext() {}

    public static void set(UUID tenantId) { CURRENT.set(tenantId); }

    public static UUID get() { return CURRENT.get(); }

    /** Sempre chamar no finally: as threads do servidor são reaproveitadas. */
    public static void clear() { CURRENT.remove(); }
}
