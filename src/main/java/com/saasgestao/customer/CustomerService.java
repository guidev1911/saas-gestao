package com.saasgestao.customer;

import com.saasgestao.common.Documents;
import com.saasgestao.common.PageResponse;
import com.saasgestao.common.PageableSupport;
import com.saasgestao.common.ResourceNotFoundException;
import com.saasgestao.customer.CustomerDtos.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
public class CustomerService {

    private static final Set<String> SORTABLE_FIELDS = Set.of("name", "email", "createdAt");

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public CustomerResponse create(CustomerRequest req) {
        Customer customer = new Customer(req.name().trim(), blankToNull(req.email()),
                blankToNull(req.phone()), Documents.normalize(req.document()));
        // saveAndFlush: força o INSERT agora, para erros de unicidade surgirem aqui
        return CustomerResponse.from(repository.saveAndFlush(customer));
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> list(String search, boolean active, Pageable pageable) {
        Pageable safe = PageableSupport.validate(pageable, SORTABLE_FIELDS);
        String term = blankToNull(search);

        Page<Customer> page = term == null
                ? repository.findByActive(active, safe)
                : repository.search(active, term, safe);

        return PageResponse.of(page, CustomerResponse::from);
    }

    @Transactional(readOnly = true)
    public CustomerResponse get(UUID id) {
        return CustomerResponse.from(find(id));
    }

    @Transactional
    public CustomerResponse update(UUID id, CustomerRequest req) {
        Customer customer = find(id);
        customer.update(req.name().trim(), blankToNull(req.email()),
                blankToNull(req.phone()), Documents.normalize(req.document()));
        return CustomerResponse.from(repository.saveAndFlush(customer));
    }

    /** "Excluir" = inativar. O registro e o histórico continuam no banco. */
    @Transactional
    public void deactivate(UUID id) {
        find(id).setActive(false);
    }

    @Transactional
    public CustomerResponse reactivate(UUID id) {
        Customer customer = find(id);
        customer.setActive(true);
        return CustomerResponse.from(customer);
    }

    // Cliente de OUTRA empresa é filtrado pelo Hibernate e cai aqui como "não encontrado" (404)
    private Customer find(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado"));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
