package com.saasgestao.common;

import org.springframework.data.domain.Pageable;

import java.util.Set;

public final class PageableSupport {

    private PageableSupport() {}

    /**
     * O cliente da API escolhe a ordenação pela URL (?sort=campo,asc). Sem esta checagem, um campo
     * inexistente vira erro 500 e um campo interno poderia ser usado para ordenar. Só aceitamos uma lista fixa.
     */
    public static Pageable validate(Pageable pageable, Set<String> allowedSortFields) {
        pageable.getSort().forEach(order -> {
            if (!allowedSortFields.contains(order.getProperty())) {
                throw new InvalidRequestException("Ordenação inválida. Campos permitidos: " + allowedSortFields);
            }
        });
        return pageable;
    }
}
