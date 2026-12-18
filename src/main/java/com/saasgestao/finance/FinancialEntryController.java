package com.saasgestao.finance;

import com.saasgestao.common.PageResponse;
import com.saasgestao.finance.FinancialDtos.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

/** Financeiro: acesso restrito a ADMIN e FINANCEIRO. */
@RestController
@RequestMapping("/api/finance/entries")
@PreAuthorize("hasAnyRole('ADMIN', 'FINANCEIRO')")
public class FinancialEntryController {

    private final FinancialEntryService service;

    public FinancialEntryController(FinancialEntryService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EntryResponse create(@Valid @RequestBody CreateEntryRequest request) {
        return service.create(request);
    }

    /**
     * Exemplo: GET /api/finance/entries?type=PAYABLE&overdue=true&dueFrom=2026-12-01&dueTo=2026-12-31
     * (overdue=true mostra só os pendentes já vencidos)
     */
    @GetMapping
    public PageResponse<EntryResponse> list(
            @RequestParam(required = false) EntryType type,
            @RequestParam(required = false) EntryStatus status,
            @RequestParam(defaultValue = "false") boolean overdue,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueTo,
            @PageableDefault(size = 20, sort = "dueDate") Pageable pageable) {
        return service.list(type, status, overdue, dueFrom, dueTo, pageable);
    }

    @GetMapping("/{id}")
    public EntryResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    public EntryResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateEntryRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/pay")
    public EntryResponse pay(@PathVariable UUID id, @RequestBody(required = false) PayRequest request) {
        return service.pay(id, request == null ? null : request.paymentDate());
    }

    @PostMapping("/{id}/cancel")
    public EntryResponse cancel(@PathVariable UUID id) {
        return service.cancel(id);
    }
}
