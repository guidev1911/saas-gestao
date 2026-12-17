package com.saasgestao.customer;

import com.jayway.jsonpath.JsonPath;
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

import java.util.concurrent.atomic.AtomicInteger;

import static com.saasgestao.support.ApiTestHelper.bearer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class CustomerCrudTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private static final AtomicInteger SEQ = new AtomicInteger();

    @Autowired
    MockMvc mvc;

    ApiTestHelper api;

    @BeforeEach
    void setUp() {
        api = new ApiTestHelper(mvc);
    }

    /** Cada teste usa uma empresa nova, então as listagens começam vazias. */
    private String newAdmin() throws Exception {
        int n = SEQ.incrementAndGet();
        return api.register("Empresa " + n, "admin" + n + "@crud.com");
    }

    @Test
    void createUpdateAndNormalizeDocument() throws Exception {
        String admin = newAdmin();

        String body = create(admin, "{\"name\":\"Ana Silva\",\"email\":\"ana@x.com\",\"document\":\"123.456.789-00\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.document").value("12345678900"))   // pontuação removida
                .andExpect(jsonPath("$.active").value(true))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");

        mvc.perform(put("/api/customers/" + id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ana Souza\",\"document\":\"98765432100\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ana Souza"))
                .andExpect(jsonPath("$.document").value("98765432100"));

        mvc.perform(get("/api/customers/" + id).header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ana Souza"));
    }

    @Test
    void deleteIsSoftAndCanBeUndone() throws Exception {
        String admin = newAdmin();
        String id = JsonPath.read(create(admin, "{\"name\":\"Para Inativar\"}")
                .andReturn().getResponse().getContentAsString(), "$.id");

        mvc.perform(delete("/api/customers/" + id).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());

        // some da listagem padrão, aparece com active=false
        mvc.perform(get("/api/customers").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/customers?active=false").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.totalElements").value(1));

        mvc.perform(post("/api/customers/" + id + "/reactivate").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
        mvc.perform(get("/api/customers").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void paginationAndSorting() throws Exception {
        String admin = newAdmin();
        for (int i = 1; i <= 5; i++) {
            create(admin, "{\"name\":\"Cliente " + i + "\"}").andExpect(status().isCreated());
        }

        mvc.perform(get("/api/customers?page=0&size=2&sort=name,asc").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Cliente 1"))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));

        mvc.perform(get("/api/customers?page=2&size=2&sort=name,asc").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Cliente 5"));

        mvc.perform(get("/api/customers?size=1&sort=name,desc").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.content[0].name").value("Cliente 5"));
    }

    @Test
    void searchByNameEmailAndDocument() throws Exception {
        String admin = newAdmin();
        create(admin, "{\"name\":\"Ana Silva\",\"email\":\"ana@x.com\",\"document\":\"11111111111\"}");
        create(admin, "{\"name\":\"Bruno Souza\",\"email\":\"bruno@x.com\",\"document\":\"22222222222\"}");
        create(admin, "{\"name\":\"Carla Dias\"}");

        mvc.perform(get("/api/customers?search=ANA").header("Authorization", bearer(admin)))   // ignora maiúsculas
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Ana Silva"));

        mvc.perform(get("/api/customers?search=bruno@x").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.totalElements").value(1));

        mvc.perform(get("/api/customers?search=2222").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.content[0].name").value("Bruno Souza"));

        mvc.perform(get("/api/customers?search=inexistente").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void invalidInputIsRejectedWith400() throws Exception {
        String admin = newAdmin();

        create(admin, "{\"name\":\"\"}").andExpect(status().isBadRequest());
        create(admin, "{\"name\":\"X\",\"document\":\"123\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.document").exists());
        create(admin, "{\"name\":\"X\",\"email\":\"nao-e-email\"}").andExpect(status().isBadRequest());

        // ordenar por campo não permitido
        mvc.perform(get("/api/customers?sort=tenantId,asc").header("Authorization", bearer(admin)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anotherTenantCannotUpdateOrDelete() throws Exception {
        String adminA = newAdmin();
        String adminB = newAdmin();
        String id = JsonPath.read(create(adminA, "{\"name\":\"Da A\"}")
                .andReturn().getResponse().getContentAsString(), "$.id");

        mvc.perform(put("/api/customers/" + id).header("Authorization", bearer(adminB))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Invadido\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/customers/" + id).header("Authorization", bearer(adminB)))
                .andExpect(status().isNotFound());

        // continua intacto para a dona
        mvc.perform(get("/api/customers/" + id).header("Authorization", bearer(adminA)))
                .andExpect(jsonPath("$.name").value("Da A"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void financeCanReadButNotChangeCustomers() throws Exception {
        String admin = newAdmin();
        String fin = api.createUserAndLogin(admin, "fin" + SEQ.incrementAndGet() + "@crud.com", "FINANCEIRO");
        String id = JsonPath.read(create(admin, "{\"name\":\"Alvo\"}")
                .andReturn().getResponse().getContentAsString(), "$.id");

        mvc.perform(get("/api/customers").header("Authorization", bearer(fin))).andExpect(status().isOk());
        mvc.perform(put("/api/customers/" + id).header("Authorization", bearer(fin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"X\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/customers/" + id).header("Authorization", bearer(fin)))
                .andExpect(status().isForbidden());
    }

    private ResultActions create(String token, String json) throws Exception {
        return mvc.perform(post("/api/customers").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
