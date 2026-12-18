package com.saasgestao.finance;

import com.saasgestao.common.InvalidRequestException;
import com.saasgestao.common.PageResponse;
import com.saasgestao.common.PageableSupport;
import com.saasgestao.common.ResourceNotFoundException;
import com.saasgestao.customer.Customer;
import com.saasgestao.customer.CustomerRepository;
import com.saasgestao.finance.FinancialDtos.*;
import com.saasgestao.supplier.Supplier;
import com.saasgestao.supplier.SupplierRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class FinancialEntryService {

    private static final Set<String> SORTABLE_FIELDS = Set.of("dueDate", "amount", "createdAt");

    private final FinancialEntryRepository repository;
    private final CustomerRepository customerRepository;
    private final SupplierRepository supplierRepository;
    private final Clock clock;

    public FinancialEntryService(FinancialEntryRepository repository, CustomerRepository customerRepository,
                                 SupplierRepository supplierRepository, Clock clock) {
        this.repository = repository;
        this.customerRepository = customerRepository;
        this.supplierRepository = supplierRepository;
        this.clock = clock;
    }

    @Transactional
    public EntryResponse create(CreateEntryRequest req) {
        validateCounterparty(req.type(), req.customerId(), req.supplierId());

        FinancialEntry entry = new FinancialEntry(req.type(), req.description().trim(),
                req.amount().setScale(2), req.dueDate(), req.customerId(), req.supplierId());

        return toResponse(repository.saveAndFlush(entry));
    }

    @Transactional(readOnly = true)
    public PageResponse<EntryResponse> list(EntryType type, EntryStatus status, boolean overdue,
                                            LocalDate dueFrom, LocalDate dueTo, Pageable pageable) {
        if (dueFrom != null && dueTo != null && dueFrom.isAfter(dueTo)) {
            throw new InvalidRequestException("dueFrom não pode ser depois de dueTo");
        }

        Pageable validated = PageableSupport.validate(pageable, SORTABLE_FIELDS);
        // "id" como critério de desempate: sem ele, páginas podem repetir ou pular itens com o mesmo vencimento
        Pageable stable = PageRequest.of(validated.getPageNumber(), validated.getPageSize(),
                validated.getSort().and(Sort.by("id")));

        LocalDate today = LocalDate.now(clock);
        Page<FinancialEntry> page = repository.findAll(filter(type, status, overdue, dueFrom, dueTo, today), stable);

        return PageResponse.of(page, e -> EntryResponse.from(e, today));
    }

    @Transactional(readOnly = true)
    public EntryResponse get(UUID id) {
        return toResponse(find(id));
    }

    @Transactional
    public EntryResponse update(UUID id, UpdateEntryRequest req) {
        FinancialEntry entry = find(id);
        validateCounterparty(entry.getType(), req.customerId(), req.supplierId());

        entry.update(req.description().trim(), req.amount().setScale(2), req.dueDate(),
                req.customerId(), req.supplierId());

        return toResponse(repository.saveAndFlush(entry));
    }

    @Transactional
    public EntryResponse pay(UUID id, LocalDate paymentDate) {
        LocalDate today = LocalDate.now(clock);
        LocalDate date = paymentDate != null ? paymentDate : today;
        if (date.isAfter(today)) {
            throw new InvalidRequestException("A data de pagamento não pode estar no futuro");
        }

        FinancialEntry entry = find(id);
        entry.pay(date);
        return toResponse(repository.saveAndFlush(entry));
    }

    @Transactional
    public EntryResponse cancel(UUID id) {
        FinancialEntry entry = find(id);
        entry.cancel();
        return toResponse(repository.saveAndFlush(entry));
    }

    // ---------- internos ----------

    // Lançamento de OUTRA empresa é filtrado pelo Hibernate e cai aqui como "não encontrado" (404)
    private FinancialEntry find(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Lançamento não encontrado"));
    }

    private EntryResponse toResponse(FinancialEntry entry) {
        return EntryResponse.from(entry, LocalDate.now(clock));
    }

    /** Conta a receber só pode ter cliente; conta a pagar só pode ter fornecedor (ativo e da mesma empresa). */
    private void validateCounterparty(EntryType type, UUID customerId, UUID supplierId) {
        if (type == EntryType.RECEIVABLE) {
            if (supplierId != null) {
                throw new InvalidRequestException("Conta a receber não pode ter fornecedor");
            }
            if (customerId != null) {
                // findById já respeita o tenant: cliente de outra empresa "não existe" aqui
                Customer customer = customerRepository.findById(customerId)
                        .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado"));
                if (!customer.isActive()) {
                    throw new InvalidRequestException("O cliente está inativo");
                }
            }
        } else {
            if (customerId != null) {
                throw new InvalidRequestException("Conta a pagar não pode ter cliente");
            }
            if (supplierId != null) {
                Supplier supplier = supplierRepository.findById(supplierId)
                        .orElseThrow(() -> new ResourceNotFoundException("Fornecedor não encontrado"));
                if (!supplier.isActive()) {
                    throw new InvalidRequestException("O fornecedor está inativo");
                }
            }
        }
    }

    /** Monta a consulta só com os filtros que vieram preenchidos. */
    private Specification<FinancialEntry> filter(EntryType type, EntryStatus status, boolean overdue,
                                                 LocalDate dueFrom, LocalDate dueTo, LocalDate today) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (overdue) {
                predicates.add(cb.equal(root.get("status"), EntryStatus.PENDING));
                predicates.add(cb.lessThan(root.get("dueDate"), today));
            }
            if (dueFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("dueDate"), dueFrom));
            }
            if (dueTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("dueDate"), dueTo));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
