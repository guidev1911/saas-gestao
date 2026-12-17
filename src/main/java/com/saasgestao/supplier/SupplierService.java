package com.saasgestao.supplier;

import com.saasgestao.common.Documents;
import com.saasgestao.common.PageResponse;
import com.saasgestao.common.PageableSupport;
import com.saasgestao.common.ResourceNotFoundException;
import com.saasgestao.supplier.SupplierDtos.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
public class SupplierService {

    private static final Set<String> SORTABLE_FIELDS = Set.of("name", "email", "createdAt");

    private final SupplierRepository repository;

    public SupplierService(SupplierRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public SupplierResponse create(SupplierRequest req) {
        Supplier supplier = new Supplier(req.name().trim(), blankToNull(req.email()),
                blankToNull(req.phone()), Documents.normalize(req.document()));
        // saveAndFlush: força o INSERT agora, para erros de unicidade surgirem aqui
        return SupplierResponse.from(repository.saveAndFlush(supplier));
    }

    @Transactional(readOnly = true)
    public PageResponse<SupplierResponse> list(String search, boolean active, Pageable pageable) {
        Pageable safe = PageableSupport.validate(pageable, SORTABLE_FIELDS);
        String term = blankToNull(search);

        Page<Supplier> page = term == null
                ? repository.findByActive(active, safe)
                : repository.search(active, term, safe);

        return PageResponse.of(page, SupplierResponse::from);
    }

    @Transactional(readOnly = true)
    public SupplierResponse get(UUID id) {
        return SupplierResponse.from(find(id));
    }

    @Transactional
    public SupplierResponse update(UUID id, SupplierRequest req) {
        Supplier supplier = find(id);
        supplier.update(req.name().trim(), blankToNull(req.email()),
                blankToNull(req.phone()), Documents.normalize(req.document()));
        return SupplierResponse.from(repository.saveAndFlush(supplier));
    }

    /** "Excluir" = inativar. O registro e o histórico continuam no banco. */
    @Transactional
    public void deactivate(UUID id) {
        find(id).setActive(false);
    }

    @Transactional
    public SupplierResponse reactivate(UUID id) {
        Supplier supplier = find(id);
        supplier.setActive(true);
        return SupplierResponse.from(supplier);
    }

    // Fornecedor de OUTRA empresa é filtrado pelo Hibernate e cai aqui como "não encontrado" (404)
    private Supplier find(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fornecedor não encontrado"));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
