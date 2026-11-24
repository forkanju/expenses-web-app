package com.forkan.expenses.ledger;

import com.forkan.expenses.security.AuthenticatedUserProvider;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ledger")
public class LedgerController {

    private final LedgerService ledgerService;
    private final AuthenticatedUserProvider userProvider;

    public LedgerController(LedgerService ledgerService, AuthenticatedUserProvider userProvider) {
        this.ledgerService = ledgerService;
        this.userProvider = userProvider;
    }

    @GetMapping
    public List<LedgerEntryResponse> getAll(
            @RequestParam(required = false) LedgerType type,
            @RequestParam(required = false) LedgerStatus status,
            @RequestParam(required = false) String personName,
            @RequestParam(required = false) String search) {
        String userId = userProvider.getCurrentUserSub();
        return ledgerService.getEntries(userId, type, status, personName, search);
    }

    @GetMapping("/{id}")
    public LedgerEntryResponse getOne(@PathVariable Long id) {
        String userId = userProvider.getCurrentUserSub();
        return ledgerService.getEntry(userId, id);
    }

    @GetMapping("/summary")
    public LedgerSummaryResponse getSummary() {
        String userId = userProvider.getCurrentUserSub();
        return ledgerService.getSummary(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LedgerEntryResponse create(@Valid @RequestBody LedgerEntryRequest request) {
        String userId = userProvider.getCurrentUserSub();
        return ledgerService.createEntry(userId, request);
    }

    @PutMapping("/{id}")
    public LedgerEntryResponse update(@PathVariable Long id, @Valid @RequestBody LedgerEntryRequest request) {
        String userId = userProvider.getCurrentUserSub();
        return ledgerService.updateEntry(userId, id, request);
    }

    @PatchMapping("/{id}/status")
    public LedgerEntryResponse updateStatus(@PathVariable Long id, @Valid @RequestBody LedgerStatusUpdateRequest request) {
        String userId = userProvider.getCurrentUserSub();
        return ledgerService.updateStatus(userId, id, request.status(), request.settledDate());
    }

    @GetMapping("/{id}/payments")
    public List<LedgerPaymentResponse> getPayments(@PathVariable Long id) {
        String userId = userProvider.getCurrentUserSub();
        return ledgerService.getPayments(userId, id);
    }

    @PostMapping("/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public LedgerEntryResponse recordPayment(@PathVariable Long id, @Valid @RequestBody LedgerPaymentRequest request) {
        String userId = userProvider.getCurrentUserSub();
        return ledgerService.recordPayment(userId, id, request);
    }

    @DeleteMapping("/{id}/payments/{paymentId}")
    public LedgerEntryResponse deletePayment(@PathVariable Long id, @PathVariable Long paymentId) {
        String userId = userProvider.getCurrentUserSub();
        return ledgerService.deletePayment(userId, id, paymentId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        String userId = userProvider.getCurrentUserSub();
        ledgerService.deleteEntry(userId, id);
    }
}
