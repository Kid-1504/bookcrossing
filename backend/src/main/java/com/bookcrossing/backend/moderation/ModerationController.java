package com.bookcrossing.backend.moderation;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.moderation.dto.BlockUserRequest;
import com.bookcrossing.backend.moderation.dto.ComplaintResponse;
import com.bookcrossing.backend.moderation.dto.ResolveComplaintRequest;
import com.bookcrossing.backend.moderation.dto.ResolveDisputeRequest;
import com.bookcrossing.backend.transaction.dto.ExchangeTransactionResponse;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/moderation")
@PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN')")
public class ModerationController {

    private final ModerationService moderationService;

    public ModerationController(ModerationService moderationService) {
        this.moderationService = moderationService;
    }

    @GetMapping("/disputes")
    public Page<ExchangeTransactionResponse> listDisputes(
        @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return moderationService.listDisputedTransactions(pageable);
    }

    @PostMapping("/disputes/{transactionId}/resolve")
    public ExchangeTransactionResponse resolveDispute(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long transactionId,
        @RequestBody @Valid ResolveDisputeRequest request
    ) {
        return moderationService.resolveDispute(user, transactionId, request);
    }

    @GetMapping("/complaints")
    public Page<ComplaintResponse> listComplaints(
        @RequestParam(required = false) ComplaintStatus status,
        @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return moderationService.listComplaints(Optional.ofNullable(status), pageable);
    }

    @PostMapping("/complaints/{complaintId}/resolve")
    public ComplaintResponse resolveComplaint(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long complaintId,
        @RequestBody @Valid ResolveComplaintRequest request
    ) {
        return moderationService.resolveComplaint(user, complaintId, request);
    }

    @PostMapping("/users/{userId}/block")
    public void blockUser(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long userId,
        @RequestBody @Valid BlockUserRequest request
    ) {
        moderationService.blockUser(user, userId, request);
    }
}
