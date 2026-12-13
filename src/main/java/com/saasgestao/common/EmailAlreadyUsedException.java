package com.saasgestao.common;

public class EmailAlreadyUsedException extends RuntimeException {
    public EmailAlreadyUsedException(String email) {
        super("O e-mail " + email + " já está em uso");
    }
}
