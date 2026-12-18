package com.saasgestao.finance;

/**
 * Estados gravados no banco. "Atrasado" NÃO é um estado: é derivado (pendente + vencimento no passado),
 * porque o tempo passa sozinho e ninguém precisa rodar um job para "virar" atrasado.
 */
public enum EntryStatus {
    PENDING,
    PAID,
    CANCELED
}
