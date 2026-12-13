package com.saasgestao.customer;

import com.saasgestao.common.ResourceNotFoundException;
import com.saasgestao.customer.CustomerDtos.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CustomerService {

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public CustomerResponse create(CustomerRequest req) {
        Customer customer = new Customer(req.name().trim(), blankToNull(req.email()),
                blankToNull(req.phone()), blankToNull(req.document()));
        // saveAndFlush: força o INSERT agora, para erros de unicidade surgirem aqui
        return CustomerResponse.from(repository.saveAndFlush(customer));
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> list() {
        return repository.findAll(Sort.by("name")).stream().map(CustomerResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CustomerResponse get(UUID id) {
        // Se o cliente existir mas for de OUTRA empresa, o filtro de tenant faz parecer inexistente (404)
        return repository.findById(id)
                .map(CustomerResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado"));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
