package com.bookcrossing.backend.moderation;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.moderation.dto.BlockUserRequest;
import com.bookcrossing.backend.moderation.dto.ComplaintResponse;
import com.bookcrossing.backend.moderation.dto.CreateComplaintRequest;
import com.bookcrossing.backend.moderation.dto.ResolveComplaintRequest;
import com.bookcrossing.backend.moderation.dto.ResolveDisputeRequest;
import com.bookcrossing.backend.transaction.ExchangeTransaction;
import com.bookcrossing.backend.transaction.ExchangeTransactionRepository;
import com.bookcrossing.backend.transaction.ExchangeTransactionService;
import com.bookcrossing.backend.transaction.TransactionStatus;
import com.bookcrossing.backend.transaction.dto.ExchangeTransactionResponse;
import com.bookcrossing.backend.user.User;
import com.bookcrossing.backend.user.UserRepository;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ModerationService {

    private final ComplaintRepository complaintRepository;
    private final ModeratorAuditLogRepository auditLogRepository;
    private final ExchangeTransactionRepository transactionRepository;
    private final ExchangeTransactionService transactionService;
    private final UserRepository userRepository;

    public ModerationService(
        ComplaintRepository complaintRepository,
        ModeratorAuditLogRepository auditLogRepository,
        ExchangeTransactionRepository transactionRepository,
        ExchangeTransactionService transactionService,
        UserRepository userRepository
    ) {
        this.complaintRepository = complaintRepository;
        this.auditLogRepository = auditLogRepository;
        this.transactionRepository = transactionRepository;
        this.transactionService = transactionService;
        this.userRepository = userRepository;
    }

    @Transactional
    public ComplaintResponse createComplaint(AuthenticatedUser authUser, CreateComplaintRequest request) {
        User reporter = requireActiveUser(authUser.id());
        if (request.reportedUserId() == null && request.exchangeTransactionId() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Specify reported user or transaction"
            );
        }

        Complaint complaint = new Complaint();
        complaint.setReporter(reporter);
        complaint.setDescription(request.description().trim());
        complaint.setStatus(ComplaintStatus.OPEN);

        if (request.reportedUserId() != null) {
            if (request.reportedUserId().equals(reporter.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot report yourself");
            }
            User reported = userRepository.findById(request.reportedUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reported user not found"));
            complaint.setReportedUser(reported);
        }

        if (request.exchangeTransactionId() != null) {
            ExchangeTransaction tx = transactionRepository.findDetailById(request.exchangeTransactionId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
            requireTransactionParticipant(reporter.getId(), tx);
            complaint.setExchangeTransaction(tx);
            if (complaint.getReportedUser() == null) {
                Long otherId = tx.getOwner().getId().equals(reporter.getId())
                    ? tx.getRequester().getId()
                    : tx.getOwner().getId();
                complaint.setReportedUser(userRepository.findById(otherId).orElse(null));
            }
        }

        Complaint saved = complaintRepository.save(complaint);
        return toComplaintResponse(loadComplaintDetail(saved.getId()));
    }

    @Transactional(readOnly = true)
    public Page<ExchangeTransactionResponse> listDisputedTransactions(Pageable pageable) {
        return transactionRepository.findAllByStatus(TransactionStatus.DISPUTED, pageable)
            .map(tx -> transactionService.toResponseForModerator(tx.getId()));
    }

    @Transactional
    public ExchangeTransactionResponse resolveDispute(
        AuthenticatedUser moderator,
        Long transactionId,
        ResolveDisputeRequest request
    ) {
        User mod = requireModerator(moderator);
        String reason = request.reason().trim();

        ExchangeTransactionResponse response;
        if (request.resolution() == DisputeResolution.COMPLETE) {
            response = transactionService.moderatorForceComplete(transactionId, mod.getId());
            writeAudit(mod, ModeratorAction.RESOLVE_TRANSACTION_COMPLETE, "TRANSACTION", transactionId, reason);
        } else {
            response = transactionService.moderatorForceCancel(transactionId, reason, mod.getId());
            writeAudit(mod, ModeratorAction.RESOLVE_TRANSACTION_CANCEL, "TRANSACTION", transactionId, reason);
        }

        ExchangeTransaction tx = transactionRepository.findDetailById(transactionId).orElseThrow();
        if (request.blockOwner()) {
            blockUserInternal(mod, tx.getOwner(), reason);
        }
        if (request.blockRequester()) {
            blockUserInternal(mod, tx.getRequester(), reason);
        }

        return response;
    }

    @Transactional(readOnly = true)
    public Page<ComplaintResponse> listComplaints(Optional<ComplaintStatus> status, Pageable pageable) {
        Page<Complaint> page = status
            .map(s -> complaintRepository.findAllByStatus(s, pageable))
            .orElseGet(() -> complaintRepository.findAllPaged(pageable));
        return page.map(c -> toComplaintResponse(loadComplaintDetail(c.getId())));
    }

    @Transactional
    public ComplaintResponse resolveComplaint(
        AuthenticatedUser moderator,
        Long complaintId,
        ResolveComplaintRequest request
    ) {
        User mod = requireModerator(moderator);
        if (request.status() != ComplaintStatus.RESOLVED && request.status() != ComplaintStatus.DISMISSED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be RESOLVED or DISMISSED");
        }

        Complaint complaint = complaintRepository.findDetailById(complaintId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Complaint not found"));
        if (complaint.getStatus() != ComplaintStatus.OPEN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Complaint is already closed");
        }

        String reason = request.reason().trim();
        complaint.setStatus(request.status());
        complaint.setResolutionNote(reason);
        complaint.setResolvedAt(Instant.now());
        complaint.setResolvedBy(mod);
        complaintRepository.save(complaint);

        ModeratorAction action = request.status() == ComplaintStatus.RESOLVED
            ? ModeratorAction.RESOLVE_COMPLAINT
            : ModeratorAction.DISMISS_COMPLAINT;
        writeAudit(mod, action, "COMPLAINT", complaintId, reason);

        return toComplaintResponse(loadComplaintDetail(complaintId));
    }

    @Transactional
    public void blockUser(AuthenticatedUser moderator, Long userId, BlockUserRequest request) {
        User mod = requireModerator(moderator);
        User target = userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        blockUserInternal(mod, target, request.reason().trim());
    }

    private void blockUserInternal(User moderator, User target, String reason) {
        if (target.getId().equals(moderator.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot block yourself");
        }
        if (target.isBlocked()) {
            return;
        }
        target.setBlocked(true);
        userRepository.save(target);
        writeAudit(moderator, ModeratorAction.BLOCK_USER, "USER", target.getId(), reason);
    }

    private void writeAudit(User moderator, ModeratorAction action, String entityType, Long entityId, String reason) {
        ModeratorAuditLog log = new ModeratorAuditLog();
        log.setModerator(moderator);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setReason(reason);
        auditLogRepository.save(log);
    }

    private Complaint loadComplaintDetail(Long id) {
        return complaintRepository.findDetailById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Complaint not found"));
    }

    private void requireTransactionParticipant(Long userId, ExchangeTransaction tx) {
        boolean ok = tx.getOwner().getId().equals(userId) || tx.getRequester().getId().equals(userId);
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a participant of this transaction");
        }
    }

    private User requireActiveUser(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        if (user.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is blocked");
        }
        return user;
    }

    private User requireModerator(AuthenticatedUser authUser) {
        if (!authUser.isModerator()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Moderator access required");
        }
        return requireActiveUser(authUser.id());
    }

    private ComplaintResponse toComplaintResponse(Complaint c) {
        return new ComplaintResponse(
            c.getId(),
            c.getStatus(),
            c.getDescription(),
            c.getCreatedAt(),
            c.getResolvedAt(),
            c.getResolutionNote(),
            c.getReporter().getId(),
            c.getReporter().getEmail(),
            c.getReportedUser() != null ? c.getReportedUser().getId() : null,
            c.getReportedUser() != null ? c.getReportedUser().getEmail() : null,
            c.getExchangeTransaction() != null ? c.getExchangeTransaction().getId() : null,
            c.getResolvedBy() != null ? c.getResolvedBy().getId() : null
        );
    }
}
