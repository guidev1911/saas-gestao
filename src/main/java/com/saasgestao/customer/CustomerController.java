package com.saasgestao.customer;

import com.saasgestao.common.PageResponse;
import com.saasgestao.customer.CustomerDtos.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    // FINANCEIRO só consulta; quem altera clientes é ADMIN ou FUNCIONARIO
    private static final String CAN_WRITE = "hasAnyRole('ADMIN', 'FUNCIONARIO')";
    private static final String CAN_READ = "hasAnyRole('ADMIN', 'FINANCEIRO', 'FUNCIONARIO')";

    private final CustomerService service;

    public CustomerController(CustomerService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(CAN_WRITE)
    public CustomerResponse create(@Valid @RequestBody CustomerRequest request) {
        return service.create(request);
    }

    /** Exemplo: GET /api/customers?search=ana&active=true&page=0&size=20&sort=name,asc */
    @GetMapping
    @PreAuthorize(CAN_READ)
    public PageResponse<CustomerResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "true") boolean active,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return service.list(search, active, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize(CAN_READ)
    public CustomerResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize(CAN_WRITE)
    public CustomerResponse update(@PathVariable UUID id, @Valid @RequestBody CustomerRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(CAN_WRITE)
    public void deactivate(@PathVariable UUID id) {
        service.deactivate(id);
    }

    @PostMapping("/{id}/reactivate")
    @PreAuthorize(CAN_WRITE)
    public CustomerResponse reactivate(@PathVariable UUID id) {
        return service.reactivate(id);
    }
}
