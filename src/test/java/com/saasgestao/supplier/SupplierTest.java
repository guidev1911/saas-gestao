package com.saasgestao.supplier;

import com.saasgestao.support.ApiTestHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static com.saasgestao.support.ApiTestHelper.bearer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class SupplierTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    MockMvc mvc;

    ApiTestHelper api;

    @BeforeEach
    void setUp() {
        api = new ApiTestHelper(mvc);
    }

    @Test
    void adminAndFinanceManageSuppliersButEmployeesCannot() throws Exception {
        String admin = api.register("Empresa S1", "admin@s1.com");
        String fin = api.createUserAndLogin(admin, "fin@s1.com", "FINANCEIRO");
        String func = api.createUserAndLogin(admin, "func@s1.com", "FUNCIONARIO");

        create(admin, "{\"name\":\"Fornecedor do Admin\"}").andExpect(status().isCreated());
        create(fin, "{\"name\":\"Fornecedor do Financeiro\",\"document\":\"12.345.678/0001-90\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.document").value("12345678000190"));

        mvc.perform(get("/api/suppliers").header("Authorization", bearer(fin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        // FUNCIONARIO não vê nem cria fornecedores
        mvc.perform(get("/api/suppliers").header("Authorization", bearer(func))).andExpect(status().isForbidden());
        create(func, "{\"name\":\"Nao deveria\"}").andExpect(status().isForbidden());
    }

    @Test
    void suppliersAreIsolatedByTenantAndDocumentIsUniquePerTenant() throws Exception {
        String adminA = api.register("Empresa S2A", "admin@s2a.com");
        String adminB = api.register("Empresa S2B", "admin@s2b.com");

        create(adminA, "{\"name\":\"Forn A\",\"document\":\"12345678000190\"}").andExpect(status().isCreated());
        // mesmo CNPJ em outra empresa: permitido
        create(adminB, "{\"name\":\"Forn B\",\"document\":\"12345678000190\"}").andExpect(status().isCreated());
        // mesmo CNPJ na mesma empresa: bloqueado
        create(adminA, "{\"name\":\"Duplicado\",\"document\":\"12.345.678/0001-90\"}").andExpect(status().isConflict());

        mvc.perform(get("/api/suppliers").header("Authorization", bearer(adminA)))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Forn A"));
        mvc.perform(get("/api/suppliers").header("Authorization", bearer(adminB)))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Forn B"));
    }

    private ResultActions create(String token, String json) throws Exception {
        return mvc.perform(post("/api/suppliers").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
