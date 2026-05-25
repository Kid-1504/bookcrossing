package com.bookcrossing.backend.transaction;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.request.dto.ReasonPayload;
import com.bookcrossing.backend.transaction.dto.ExchangeTransactionResponse;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/transactions")
public class ExchangeTransactionController {

    private final ExchangeTransactionService exchangeTransactionService;

    public ExchangeTransactionController(ExchangeTransactionService exchangeTransactionService) {
        this.exchangeTransactionService = exchangeTransactionService;
    }

    @GetMapping("/mine")
    public Page<ExchangeTransactionResponse> listMine(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
        @RequestParam(required = false) TransactionStatus status
    ) {
        return exchangeTransactionService.listMine(user, pageable, Optional.ofNullable(status));
    }

    @GetMapping("/by-request/{requestId:\\d+}")
    public ExchangeTransactionResponse byRequest(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long requestId
    ) {
        return exchangeTransactionService.getByBookRequestId(user, requestId);
    }

    @GetMapping("/{id:\\d+}")
    public ExchangeTransactionResponse get(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id
    ) {
        return exchangeTransactionService.getById(user, id);
    }

    @PostMapping("/{id:\\d+}/confirm-handover")
    public ExchangeTransactionResponse confirmHandover(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id
    ) {
        return exchangeTransactionService.confirmHandover(user, id);
    }

    @PostMapping("/{id:\\d+}/confirm-receipt")
    public ExchangeTransactionResponse confirmReceipt(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id
    ) {
        return exchangeTransactionService.confirmReceipt(user, id);
    }

    @PostMapping("/{id:\\d+}/cancel")
    public ExchangeTransactionResponse cancel(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @RequestBody @Valid ReasonPayload reason
    ) {
        return exchangeTransactionService.cancel(user, id, reason);
    }
}
