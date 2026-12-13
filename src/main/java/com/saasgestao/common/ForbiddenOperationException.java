package com.saasgestao.common;

/** Regra de negócio que proíbe a operação para este usuário (HTTP 403). */
public class ForbiddenOperationException extends RuntimeException {
    public ForbiddenOperationException(String message) {
        super(message);
    }
}
