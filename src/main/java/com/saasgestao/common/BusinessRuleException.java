package com.saasgestao.common;

/** Operação que viola uma regra de negócio dado o estado atual do registro (HTTP 409). */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
