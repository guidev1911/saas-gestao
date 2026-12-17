package com.saasgestao.customer;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** O teste mais importante do projeto: a empresa A nunca enxerga os dados da empresa B. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class TenantIsolationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    MockMvc mvc;

    @Test
    void eachTenantOnlySeesItsOwnCustomers() throws Exception {
        String tokenA = register("Empresa A", "admin@a1.com");
        String tokenB = register("Empresa B", "admin@b1.com");

        createCustomer(tokenA, "Cliente da A", null);
        createCustomer(tokenB, "Cliente da B", null);

        mvc.perform(get("/api/customers").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Cliente da A"));

        mvc.perform(get("/api/customers").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Cliente da B"));
    }

    @Test
    void tenantCannotReadAnotherTenantsCustomerById() throws Exception {
        String tokenA = register("Empresa A2", "admin@a2.com");
        String tokenB = register("Empresa B2", "admin@b2.com");

        String customerIdOfA = createCustomer(tokenA, "Segredo da A", null);

        mvc.perform(get("/api/customers/" + customerIdOfA).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Segredo da A"));

        // B conhece o id exato, mas para ele o cliente "não existe"
        mvc.perform(get("/api/customers/" + customerIdOfA).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    void sameDocumentIsAllowedInDifferentTenantsButNotTwiceInTheSameOne() throws Exception {
        String tokenA = register("Empresa A3", "admin@a3.com");
        String tokenB = register("Empresa B3", "admin@b3.com");

        createCustomer(tokenA, "Fulano", "12345678900");
        createCustomer(tokenB, "Fulano", "12345678900");   // outra empresa: permitido

        mvc.perform(post("/api/customers").header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Outro\",\"document\":\"12345678900\"}"))
                .andExpect(status().isConflict());     // mesma empresa: bloqueado
    }

    @Test
    void customersEndpointRequiresAuthentication() throws Exception {
        mvc.perform(get("/api/customers")).andExpect(status().isUnauthorized());
    }

    // ---------- helpers ----------

    private String register(String company, String email) throws Exception {
        String json = """
                {"companyName":"%s","name":"Admin","email":"%s","password":"senha1234"}
                """.formatted(company, email);

        String body = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(body, "$.token");
    }

    private String createCustomer(String token, String name, String document) throws Exception {
        String json = document == null
                ? "{\"name\":\"%s\"}".formatted(name)
                : "{\"name\":\"%s\",\"document\":\"%s\"}".formatted(name, document);

        String body = mvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(body, "$.id");
    }
}
