package com.saasgestao.support;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Atalhos para os testes de integração: cadastrar empresa, logar e criar usuários. */
public class ApiTestHelper {

    public static final String PASSWORD = "senha1234";

    private final MockMvc mvc;

    public ApiTestHelper(MockMvc mvc) {
        this.mvc = mvc;
    }

    public static String bearer(String token) {
        return "Bearer " + token;
    }

    /** Cadastra a empresa e devolve o token do ADMIN. */
    public String register(String company, String email) throws Exception {
        String json = "{\"companyName\":\"%s\",\"name\":\"Admin\",\"email\":\"%s\",\"password\":\"%s\"}"
                .formatted(company, email, PASSWORD);
        String body = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    public String login(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    /** O ADMIN cria um usuário com o papel indicado e devolve o token dele (já logado). */
    public String createUserAndLogin(String adminToken, String email, String role) throws Exception {
        String json = "{\"name\":\"Usuario\",\"email\":\"%s\",\"password\":\"%s\",\"roles\":[\"%s\"]}"
                .formatted(email, PASSWORD, role);
        mvc.perform(post("/api/users").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());
        return login(email);
    }
}
