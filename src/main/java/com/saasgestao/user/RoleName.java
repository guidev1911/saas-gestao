package com.saasgestao.user;

/** Papéis do sistema. Os nomes precisam bater com as linhas da tabela roles (migration V1). */
public enum RoleName {
    ADMIN,        // gerencia usuários e tem acesso a tudo da empresa
    FINANCEIRO,   // acesso ao módulo financeiro (Fase 5) e leitura de clientes
    FUNCIONARIO   // operação do dia a dia: cadastra e consulta clientes
}
