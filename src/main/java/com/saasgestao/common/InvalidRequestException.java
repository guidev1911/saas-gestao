package com.saasgestao.common;

/** Pedido inválido do cliente da API (HTTP 400). */
public class InvalidRequestException extends RuntimeException {
    public InvalidRequestException(String message) {
        super(message);
    }
}
