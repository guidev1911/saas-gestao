package com.saasgestao.finance;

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

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static com.saasgestao.support.ApiTestHelper.bearer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class FinancialEntryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private static final AtomicInteger SEQ = new AtomicInteger();
    private static final String BASE = "/api/finance/entries";

    @Autowired
    MockMvc mvc;

    ApiTestHelper api;
    LocalDate today;

    @BeforeEach
    void setUp() {
        api = new ApiTestHelper(mvc);
        today = LocalDate.now();
    }

    private String newAdmin() throws Exception {
        int n = SEQ.incrementAndGet();
        return api.register("Empresa Fin " + n, "admin" + n + "@fin.com");
    }

    @Test
    void receivableLifecycle() throws Exception {
        String admin = newAdmin();
        String customerId = createCustomer(admin, "Cliente X");

        String id = idOf(createEntry(admin, entryJson("RECEIVABLE", "Venda #1", "150.00", today.plusDays(10), customerId, null))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.overdue").value(false))
                .andExpect(jsonPath("$.amount").value(150.0))
                .andExpect(jsonPath("$.customerId").value(customerId)));

        // editar enquanto pendente
        mvc.perform(put(BASE + "/" + id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Venda #1 (ajustada)\",\"amount\":99.90,\"dueDate\":\"" + today.plusDays(12) + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(99.9))
                .andExpect(jsonPath("$.description").value("Venda #1 (ajustada)"));

        // pagar com data no passado
        mvc.perform(post(BASE + "/" + id + "/pay").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentDate\":\"" + today.minusDays(1) + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.paymentDate").value(today.minusDays(1).toString()));

        // depois de pago: não paga de novo, não cancela, não edita
        mvc.perform(post(BASE + "/" + id + "/pay").header("Authorization", bearer(admin))).andExpect(status().isConflict());
        mvc.perform(post(BASE + "/" + id + "/cancel").header("Authorization", bearer(admin))).andExpect(status().isConflict());
        mvc.perform(put(BASE + "/" + id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"X\",\"amount\":10.00,\"dueDate\":\"" + today + "\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void payableBecomesOverdueUntilPaid() throws Exception {
        String admin = newAdmin();
        String supplierId = createSupplier(admin, "Fornecedor Y");

        String id = idOf(createEntry(admin, entryJson("PAYABLE", "Aluguel", "2500.00", today.minusDays(10), null, supplierId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.overdue").value(true)));      // pendente + vencimento no passado

        mvc.perform(get(BASE + "?overdue=true").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.totalElements").value(1));

        // pagar sem corpo: vale para hoje
        mvc.perform(post(BASE + "/" + id + "/pay").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.overdue").value(false))
                .andExpect(jsonPath("$.paymentDate").exists());

        mvc.perform(get(BASE + "?overdue=true").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void canceledEntryCannotBePaid() throws Exception {
        String admin = newAdmin();
        String id = idOf(createEntry(admin, entryJson("RECEIVABLE", "Cancelar", "10.00", today.plusDays(1), null, null))
                .andExpect(status().isCreated()));

        mvc.perform(post(BASE + "/" + id + "/cancel").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELED"));

        mvc.perform(post(BASE + "/" + id + "/pay").header("Authorization", bearer(admin))).andExpect(status().isConflict());
        mvc.perform(post(BASE + "/" + id + "/cancel").header("Authorization", bearer(admin))).andExpect(status().isConflict());
    }

    @Test
    void businessAndValidationRules() throws Exception {
        String admin = newAdmin();
        String customerId = createCustomer(admin, "Cliente");
        String supplierId = createSupplier(admin, "Fornecedor");

        // tipo x contraparte
        createEntry(admin, entryJson("RECEIVABLE", "Errado", "10.00", today, null, supplierId)).andExpect(status().isBadRequest());
        createEntry(admin, entryJson("PAYABLE", "Errado", "10.00", today, customerId, null)).andExpect(status().isBadRequest());

        // contraparte inexistente
        createEntry(admin, entryJson("RECEIVABLE", "Fantasma", "10.00", today, UUID.randomUUID().toString(), null))
                .andExpect(status().isNotFound());

        // valores inválidos
        createEntry(admin, entryJson("RECEIVABLE", "Zero", "0", today, null, null)).andExpect(status().isBadRequest());
        createEntry(admin, entryJson("RECEIVABLE", "Negativo", "-5.00", today, null, null)).andExpect(status().isBadRequest());
        createEntry(admin, entryJson("RECEIVABLE", "Centavos demais", "10.123", today, null, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists());

        // campos obrigatórios
        createEntry(admin, "{\"description\":\"Sem tipo\",\"amount\":10.00,\"dueDate\":\"" + today + "\"}")
                .andExpect(status().isBadRequest());

        // cliente inativo
        String inactive = createCustomer(admin, "Inativo");
        mvc.perform(delete("/api/customers/" + inactive).header("Authorization", bearer(admin))).andExpect(status().isNoContent());
        createEntry(admin, entryJson("RECEIVABLE", "Para inativo", "10.00", today, inactive, null)).andExpect(status().isBadRequest());

        // pagamento no futuro
        String id = idOf(createEntry(admin, entryJson("RECEIVABLE", "Futuro", "10.00", today, null, null)));
        mvc.perform(post(BASE + "/" + id + "/pay").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentDate\":\"" + today.plusDays(5) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void filtersSortingAndPagination() throws Exception {
        String admin = newAdmin();
        createEntry(admin, entryJson("RECEIVABLE", "Receber +5", "100.00", today.plusDays(5), null, null));
        createEntry(admin, entryJson("PAYABLE", "Pagar +20", "200.00", today.plusDays(20), null, null));
        createEntry(admin, entryJson("PAYABLE", "Pagar +40", "300.00", today.plusDays(40), null, null));

        // ordenação padrão: vencimento crescente
        mvc.perform(get(BASE).header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].description").value("Receber +5"));

        mvc.perform(get(BASE + "?type=PAYABLE").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.totalElements").value(2));

        mvc.perform(get(BASE + "?dueFrom=" + today.plusDays(10) + "&dueTo=" + today.plusDays(30)).header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].description").value("Pagar +20"));

        mvc.perform(get(BASE + "?status=PAID").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.totalElements").value(0));

        mvc.perform(get(BASE + "?size=2&page=1&sort=amount,desc").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].description").value("Receber +5"));   // o menor valor fica na 2ª página

        // intervalo invertido e ordenação proibida
        mvc.perform(get(BASE + "?dueFrom=" + today.plusDays(30) + "&dueTo=" + today).header("Authorization", bearer(admin)))
                .andExpect(status().isBadRequest());
        mvc.perform(get(BASE + "?sort=tenantId,asc").header("Authorization", bearer(admin)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tenantsCannotSeeOrUseEachOthersData() throws Exception {
        String adminA = newAdmin();
        String adminB = newAdmin();
        String customerOfA = createCustomer(adminA, "Cliente da A");
        String entryOfA = idOf(createEntry(adminA, entryJson("RECEIVABLE", "Da A", "10.00", today, customerOfA, null)));

        // B não pode apontar para o cliente da A
        createEntry(adminB, entryJson("RECEIVABLE", "Roubo", "10.00", today, customerOfA, null)).andExpect(status().isNotFound());

        // B não vê, não consulta, não paga e não cancela o lançamento da A
        mvc.perform(get(BASE).header("Authorization", bearer(adminB))).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get(BASE + "/" + entryOfA).header("Authorization", bearer(adminB))).andExpect(status().isNotFound());
        mvc.perform(post(BASE + "/" + entryOfA + "/pay").header("Authorization", bearer(adminB))).andExpect(status().isNotFound());
        mvc.perform(post(BASE + "/" + entryOfA + "/cancel").header("Authorization", bearer(adminB))).andExpect(status().isNotFound());

        // e para a dona continua tudo intacto
        mvc.perform(get(BASE + "/" + entryOfA).header("Authorization", bearer(adminA)))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void onlyAdminAndFinanceUseTheFinancialModule() throws Exception {
        String admin = newAdmin();
        int n = SEQ.incrementAndGet();
        String fin = api.createUserAndLogin(admin, "fin" + n + "@fin.com", "FINANCEIRO");
        String func = api.createUserAndLogin(admin, "func" + n + "@fin.com", "FUNCIONARIO");

        mvc.perform(get(BASE).header("Authorization", bearer(func))).andExpect(status().isForbidden());
        createEntry(func, entryJson("RECEIVABLE", "Nao pode", "10.00", today, null, null)).andExpect(status().isForbidden());

        String id = idOf(createEntry(fin, entryJson("RECEIVABLE", "Do financeiro", "10.00", today, null, null))
                .andExpect(status().isCreated()));
        mvc.perform(post(BASE + "/" + id + "/pay").header("Authorization", bearer(fin))).andExpect(status().isOk());
    }

    // ---------- helpers ----------

    private ResultActions createEntry(String token, String json) throws Exception {
        return mvc.perform(post(BASE).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String entryJson(String type, String description, String amount, LocalDate due,
                                    String customerId, String supplierId) {
        StringBuilder sb = new StringBuilder("{\"type\":\"%s\",\"description\":\"%s\",\"amount\":%s,\"dueDate\":\"%s\""
                .formatted(type, description, amount, due));
        if (customerId != null) sb.append(",\"customerId\":\"").append(customerId).append("\"");
        if (supplierId != null) sb.append(",\"supplierId\":\"").append(supplierId).append("\"");
        return sb.append("}").toString();
    }

    private String idOf(ResultActions actions) throws Exception {
        return JsonPath.read(actions.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private String createCustomer(String token, String name) throws Exception {
        return idOf(mvc.perform(post("/api/customers").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated()));
    }

    private String createSupplier(String token, String name) throws Exception {
        return idOf(mvc.perform(post("/api/suppliers").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated()));
    }
}
