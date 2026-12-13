package com.saasgestao.user;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class RbacTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    MockMvc mvc;

    private static final String PASSWORD = "senha1234";
    private static final String CUSTOMER = "{\"name\":\"Cliente Teste\"}";

    @Test
    void rolesControlWhatEachUserCanDo() throws Exception {
        String admin = register("Empresa R1", "admin@r1.com");
        createUser(admin, "Func", "func@r1.com", "FUNCIONARIO");
        createUser(admin, "Fin", "fin@r1.com", "FINANCEIRO");
        String func = login("func@r1.com");
        String fin = login("fin@r1.com");

        // FUNCIONARIO cadastra clientes
        postCustomer(func).andExpect(status().isCreated());

        // FINANCEIRO consulta, mas não cadastra
        postCustomer(fin).andExpect(status().isForbidden());
        mvc.perform(get("/api/customers").header("Authorization", bearer(fin)))
                .andExpect(status().isOk());

        // Gestão de usuários: só ADMIN
        mvc.perform(get("/api/users").header("Authorization", bearer(func))).andExpect(status().isForbidden());
        mvc.perform(get("/api/users").header("Authorization", bearer(fin))).andExpect(status().isForbidden());
        mvc.perform(get("/api/users").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void roleChangeTakesEffectImmediatelyWithTheSameToken() throws Exception {
        String admin = register("Empresa R2", "admin@r2.com");
        String funcId = createUser(admin, "Func", "func@r2.com", "FUNCIONARIO");
        String func = login("func@r2.com");

        postCustomer(func).andExpect(status().isCreated());

        mvc.perform(put("/api/users/" + funcId + "/roles").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"roles\":[\"FINANCEIRO\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value("FINANCEIRO"));

        // mesmo token de antes, mas agora o papel é outro
        postCustomer(func).andExpect(status().isForbidden());
    }

    @Test
    void disabledUserLosesAccessEvenWithAValidToken() throws Exception {
        String admin = register("Empresa R3", "admin@r3.com");
        String funcId = createUser(admin, "Func", "func@r3.com", "FUNCIONARIO");
        String func = login("func@r3.com");

        mvc.perform(put("/api/users/" + funcId + "/status").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        // token antigo deixa de funcionar
        mvc.perform(get("/api/customers").header("Authorization", bearer(func)))
                .andExpect(status().isUnauthorized());

        // e não consegue logar de novo
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"func@r3.com\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminOnlyManagesUsersOfTheirOwnTenant() throws Exception {
        String adminA = register("Empresa R4A", "admin@r4a.com");
        String adminB = register("Empresa R4B", "admin@r4b.com");
        String userOfA = createUser(adminA, "Func A", "func@r4a.com", "FUNCIONARIO");

        // B só enxerga a si mesmo
        mvc.perform(get("/api/users").header("Authorization", bearer(adminB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("admin@r4b.com"));

        // B conhece o id do usuário da A, mas não consegue mexer nele
        mvc.perform(put("/api/users/" + userOfA + "/roles").header("Authorization", bearer(adminB))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"roles\":[\"ADMIN\"]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminCannotChangeOwnRolesOrDisableThemselves() throws Exception {
        String admin = register("Empresa R5", "admin@r5.com");

        String me = mvc.perform(get("/api/me").header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String myId = JsonPath.read(me, "$.id");

        mvc.perform(put("/api/users/" + myId + "/roles").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"roles\":[\"FUNCIONARIO\"]}"))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/users/" + myId + "/status").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void duplicatedEmailIsRejected() throws Exception {
        String admin = register("Empresa R6", "admin@r6.com");
        createUser(admin, "Func", "func@r6.com", "FUNCIONARIO");

        mvc.perform(post("/api/users").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson("Outro", "func@r6.com", "FUNCIONARIO")))
                .andExpect(status().isConflict());
    }

    // ---------- helpers ----------

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private org.springframework.test.web.servlet.ResultActions postCustomer(String token) throws Exception {
        return mvc.perform(post("/api/customers").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(CUSTOMER));
    }

    private static String userJson(String name, String email, String role) {
        return "{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"%s\",\"roles\":[\"%s\"]}"
                .formatted(name, email, PASSWORD, role);
    }

    private String register(String company, String email) throws Exception {
        String json = "{\"companyName\":\"%s\",\"name\":\"Admin\",\"email\":\"%s\",\"password\":\"%s\"}"
                .formatted(company, email, PASSWORD);
        String body = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String login(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String createUser(String adminToken, String name, String email, String role) throws Exception {
        String body = mvc.perform(post("/api/users").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(userJson(name, email, role)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }
}
