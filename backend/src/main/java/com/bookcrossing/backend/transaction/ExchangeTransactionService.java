package com.bookcrossing.backend.transaction;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.book.Book;
import com.bookcrossing.backend.book.BookRepository;
import com.bookcrossing.backend.book.BookStatus;
import com.bookcrossing.backend.request.BookRequest;
import com.bookcrossing.backend.request.BookRequestRepository;
import com.bookcrossing.backend.request.RequestStatus;
import com.bookcrossing.backend.request.RequestType;
import com.bookcrossing.backend.request.dto.BookBrief;
import com.bookcrossing.backend.request.dto.ReasonPayload;
import com.bookcrossing.backend.request.dto.UserBrief;
import com.bookcrossing.backend.notification.NotificationReferenceType;
import com.bookcrossing.backend.notification.NotificationService;
import com.bookcrossing.backend.notification.NotificationType;
import com.bookcrossing.backend.review.ReliabilityService;
import com.bookcrossing.backend.transaction.dto.ExchangeTransactionResponse;
import com.bookcrossing.backend.user.User;
import com.bookcrossing.backend.user.UserRepository;
import java.util.List;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ExchangeTransactionService {

    private final ExchangeTransactionRepository transactionRepository;
    private final BookRepository bookRepository;
    private final BookRequestRepository bookRequestRepository;
    private final UserRepository userRepository;
    private final ReliabilityService reliabilityService;
    private final NotificationService notificationService;
    private final int confirmationDeadlineMinutes;

    public ExchangeTransactionService(
        ExchangeTransactionRepository transactionRepository,
        BookRepository bookRepository,
        BookRequestRepository bookRequestRepository,
        UserRepository userRepository,
        ReliabilityService reliabilityService,
        NotificationService notificationService,
        @Value("${app.transactions.confirmation-deadline-minutes:10080}") int confirmationDeadlineMinutes
    ) {
        this.transactionRepository = transactionRepository;
        this.bookRepository = bookRepository;
        this.bookRequestRepository = bookRequestRepository;
        this.userRepository = userRepository;
        this.reliabilityService = reliabilityService;
        this.notificationService = notificationService;
        this.confirmationDeadlineMinutes = confirmationDeadlineMinutes;
    }

    @Transactional
    public ExchangeTransaction createFromAcceptedRequest(BookRequest accepted) {
        if (accepted.getStatus() != RequestStatus.ACCEPTED) {
            throw new IllegalStateException("Transaction can only be created from ACCEPTED request");
        }
        if (transactionRepository.findByBookRequest_Id(accepted.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Transaction already exists for this request");
        }

        Book requested = accepted.getRequestedBook();
        User owner = requested.getOwner();
        User requester = accepted.getRequester();

        ExchangeTransaction tx = new ExchangeTransaction();
        tx.setBookRequest(accepted);
        tx.setRequestedBook(requested);
        tx.setOfferedBook(accepted.getOfferedBook());
        tx.setOwner(owner);
        tx.setRequester(requester);
        tx.setStatus(TransactionStatus.PENDING_CONFIRMATION);
        tx.setOwnerConfirmed(false);
        tx.setRequesterConfirmed(false);
        tx.setDeadlineAt(Instant.now().plus(confirmationDeadlineMinutes, ChronoUnit.MINUTES));

        if (accepted.getOfferedBook() != null) {
            Book offered = accepted.getOfferedBook();
            offered.setStatus(BookStatus.UNAVAILABLE);
            bookRepository.save(offered);
        }

        return transactionRepository.save(tx);
    }

    @Transactional(readOnly = true)
    public ExchangeTransactionResponse getById(AuthenticatedUser authUser, Long id) {
        ExchangeTransaction tx = transactionRepository.findDetailById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
        requireParticipant(authUser.id(), tx);
        return toResponse(tx, authUser.id());
    }

    @Transactional(readOnly = true)
    public ExchangeTransactionResponse getByBookRequestId(AuthenticatedUser authUser, Long bookRequestId) {
        ExchangeTransaction tx = transactionRepository.findByBookRequest_Id(bookRequestId)
            .flatMap(r -> transactionRepository.findDetailById(r.getId()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
        requireParticipant(authUser.id(), tx);
        return toResponse(tx, authUser.id());
    }

    @Transactional(readOnly = true)
    public Page<ExchangeTransactionResponse> listMine(
        AuthenticatedUser authUser,
        Pageable pageable,
        Optional<TransactionStatus> status
    ) {
        requireActiveUser(authUser.id());
        Page<ExchangeTransaction> page = status
            .map(s -> transactionRepository.findAllForUserAndStatus(authUser.id(), s, pageable))
            .orElseGet(() -> transactionRepository.findAllForUser(authUser.id(), pageable));
        return page.map(tx -> toResponse(loadDetail(tx.getId()), authUser.id()));
    }

    @Transactional
    public ExchangeTransactionResponse confirmHandover(AuthenticatedUser authUser, Long transactionId) {
        User owner = requireActiveUser(authUser.id());
        ExchangeTransaction tx = loadForUpdate(transactionId);
        if (!tx.getOwner().getId().equals(owner.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the book owner can confirm handover");
        }
        ensurePendingConfirmation(tx);
        if (tx.isOwnerConfirmed()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Handover already confirmed");
        }
        tx.setOwnerConfirmed(true);
        transactionRepository.save(tx);
        return tryComplete(tx.getId(), authUser.id());
    }

    @Transactional
    public ExchangeTransactionResponse confirmReceipt(AuthenticatedUser authUser, Long transactionId) {
        User requester = requireActiveUser(authUser.id());
        ExchangeTransaction tx = loadForUpdate(transactionId);
        if (!tx.getRequester().getId().equals(requester.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the requester can confirm receipt");
        }
        ensurePendingConfirmation(tx);
        if (tx.isRequesterConfirmed()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Receipt already confirmed");
        }
        tx.setRequesterConfirmed(true);
        transactionRepository.save(tx);
        return tryComplete(tx.getId(), authUser.id());
    }

    @Transactional
    public ExchangeTransactionResponse cancel(AuthenticatedUser authUser, Long transactionId, ReasonPayload reason) {
        User user = requireActiveUser(authUser.id());
        ExchangeTransaction tx = loadForUpdate(transactionId);
        requireParticipant(user.getId(), tx);
        ensurePendingConfirmation(tx);

        tx.setStatus(TransactionStatus.CANCELLED);
        tx.setCancellationReason(reason.reason().trim());
        releaseBooks(tx);
        finalizeLinkedRequest(tx, RequestStatus.CANCELLED);
        reliabilityService.recordTerminalOutcome(tx);
        transactionRepository.save(tx);
        notifyTransactionCancelled(tx, user.getId());
        return toResponse(loadDetail(tx.getId()), authUser.id());
    }

    @Transactional
    public int markDisputedAfterDeadline() {
        List<Long> ids = transactionRepository.findExpiredPendingIds(
            TransactionStatus.PENDING_CONFIRMATION,
            Instant.now()
        );
        for (Long id : ids) {
            ExchangeTransaction tx = loadForUpdate(id);
            tx.setStatus(TransactionStatus.DISPUTED);
            reliabilityService.recordTerminalOutcome(tx);
            transactionRepository.save(tx);
            notifyTransactionDisputed(tx);
        }
        return ids.size();
    }

    @Transactional
    public ExchangeTransactionResponse moderatorForceComplete(Long transactionId, Long moderatorUserId) {
        ExchangeTransaction tx = loadForUpdate(transactionId);
        ensureDisputed(tx);
        transferOwnership(tx);
        tx.setOwnerConfirmed(true);
        tx.setRequesterConfirmed(true);
        tx.setStatus(TransactionStatus.COMPLETED);
        tx.setCancellationReason(null);
        finalizeLinkedRequest(tx, RequestStatus.COMPLETED);
        reliabilityService.recordTerminalOutcome(tx);
        transactionRepository.save(tx);
        incrementExchanges(tx.getOwner(), tx.getRequester());
        notifyTransactionCompleted(tx);
        return toResponse(loadDetail(transactionId), moderatorUserId);
    }

    @Transactional
    public ExchangeTransactionResponse moderatorForceCancel(Long transactionId, String reason, Long moderatorUserId) {
        ExchangeTransaction tx = loadForUpdate(transactionId);
        ensureDisputed(tx);
        tx.setStatus(TransactionStatus.CANCELLED);
        tx.setCancellationReason(reason.trim());
        releaseBooks(tx);
        finalizeLinkedRequest(tx, RequestStatus.CANCELLED);
        if (!tx.isReliabilityRecorded()) {
            reliabilityService.recordTerminalOutcome(tx);
        }
        transactionRepository.save(tx);
        notifyTransactionCancelled(tx, moderatorUserId);
        return toResponse(loadDetail(transactionId), moderatorUserId);
    }

    private void ensureDisputed(ExchangeTransaction tx) {
        if (tx.getStatus() != TransactionStatus.DISPUTED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Transaction is not disputed");
        }
    }

    private ExchangeTransactionResponse tryComplete(Long transactionId, Long currentUserId) {
        ExchangeTransaction tx = loadForUpdate(transactionId);
        if (tx.getStatus() != TransactionStatus.PENDING_CONFIRMATION) {
            return toResponse(loadDetail(transactionId), currentUserId);
        }
        if (!tx.isOwnerConfirmed() || !tx.isRequesterConfirmed()) {
            return toResponse(loadDetail(transactionId), currentUserId);
        }
        transferOwnership(tx);
        tx.setStatus(TransactionStatus.COMPLETED);
        finalizeLinkedRequest(tx, RequestStatus.COMPLETED);
        reliabilityService.recordTerminalOutcome(tx);
        transactionRepository.save(tx);
        incrementExchanges(tx.getOwner(), tx.getRequester());
        notifyTransactionCompleted(tx);
        return toResponse(loadDetail(transactionId), currentUserId);
    }

    private void finalizeLinkedRequest(ExchangeTransaction tx, RequestStatus terminalStatus) {
        BookRequest request = tx.getBookRequest();
        if (request == null || request.getStatus() != RequestStatus.ACCEPTED) {
            return;
        }
        request.setStatus(terminalStatus);
        bookRequestRepository.save(request);
    }

    private void transferOwnership(ExchangeTransaction tx) {
        Book requested = bookRepository.findByIdForUpdate(tx.getRequestedBook().getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requested book not found"));
        User requester = tx.getRequester();
        requested.setOwner(requester);
        requested.setStatus(BookStatus.AVAILABLE);
        bookRepository.save(requested);

        if (tx.getOfferedBook() != null) {
            Book offered = bookRepository.findByIdForUpdate(tx.getOfferedBook().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offered book not found"));
            offered.setOwner(tx.getOwner());
            offered.setStatus(BookStatus.AVAILABLE);
            bookRepository.save(offered);
        }
    }

    @Transactional
    public void forceCancelForAccountDeletion(Long transactionId) {
        ExchangeTransaction tx = loadForUpdate(transactionId);
        TransactionStatus status = tx.getStatus();
        if (status != TransactionStatus.PENDING_CONFIRMATION && status != TransactionStatus.DISPUTED) {
            return;
        }
        tx.setStatus(TransactionStatus.CANCELLED);
        tx.setCancellationReason("Отменено из-за удаления аккаунта");
        releaseBooksSafe(tx);
        finalizeLinkedRequest(tx, RequestStatus.CANCELLED);
        reliabilityService.recordTerminalOutcome(tx);
        transactionRepository.save(tx);
    }

    private void releaseBooks(ExchangeTransaction tx) {
        releaseBooksSafe(tx);
    }

    private void releaseBooksSafe(ExchangeTransaction tx) {
        if (tx.getRequestedBook() != null) {
            bookRepository.findByIdForUpdate(tx.getRequestedBook().getId()).ifPresent(requested -> {
                requested.setStatus(BookStatus.AVAILABLE);
                bookRepository.save(requested);
            });
        }
        if (tx.getOfferedBook() != null) {
            bookRepository.findByIdForUpdate(tx.getOfferedBook().getId()).ifPresent(offered -> {
                offered.setStatus(BookStatus.AVAILABLE);
                bookRepository.save(offered);
            });
        }
    }

    private void incrementExchanges(User owner, User requester) {
        if (owner != null) {
            owner.setTotalExchanges(owner.getTotalExchanges() + 1);
            userRepository.save(owner);
        }
        if (requester != null) {
            requester.setTotalExchanges(requester.getTotalExchanges() + 1);
            userRepository.save(requester);
        }
    }

    private ExchangeTransaction loadForUpdate(Long id) {
        ExchangeTransaction tx = transactionRepository.findDetailById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
        if (tx.getRequestedBook() != null) {
            bookRepository.findByIdForUpdate(tx.getRequestedBook().getId());
        }
        if (tx.getOfferedBook() != null) {
            bookRepository.findByIdForUpdate(tx.getOfferedBook().getId());
        }
        return tx;
    }

    private ExchangeTransaction loadDetail(Long id) {
        return transactionRepository.findDetailById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
    }

    private void ensurePendingConfirmation(ExchangeTransaction tx) {
        if (tx.getStatus() != TransactionStatus.PENDING_CONFIRMATION) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Transaction is not awaiting confirmation");
        }
        if (Instant.now().isAfter(tx.getDeadlineAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Confirmation deadline has passed");
        }
    }

    private void requireParticipant(Long userId, ExchangeTransaction tx) {
        boolean ok = tx.getOwner().getId().equals(userId) || tx.getRequester().getId().equals(userId);
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed to view this transaction");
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

    public ExchangeTransactionResponse toResponseForModerator(Long transactionId) {
        return toResponse(loadDetail(transactionId), null);
    }

    private ExchangeTransactionResponse toResponse(ExchangeTransaction tx, Long currentUserId) {
        UserBrief ownerBrief = UserBrief.from(tx.getOwner());
        UserBrief requesterBrief = UserBrief.from(tx.getRequester());
        BookBrief requestedBrief = toBookBrief(tx.getRequestedBook());
        BookBrief offeredBrief = toBookBriefOrNull(tx.getOfferedBook());
        RequestType type = tx.getBookRequest().getRequestType();

        return new ExchangeTransactionResponse(
            tx.getId(),
            tx.getBookRequest().getId(),
            type,
            tx.getStatus(),
            tx.isOwnerConfirmed(),
            tx.isRequesterConfirmed(),
            tx.getDeadlineAt(),
            tx.getCreatedAt(),
            tx.getUpdatedAt(),
            tx.getCancellationReason(),
            ownerBrief,
            requesterBrief,
            requestedBrief,
            offeredBrief,
            resolveNextAction(tx, currentUserId)
        );
    }

    private static String resolveNextAction(ExchangeTransaction tx, Long currentUserId) {
        if (currentUserId == null) {
            return "Просмотр модератором.";
        }
        if (tx.getStatus() == TransactionStatus.COMPLETED) {
            return "Сделка завершена.";
        }
        if (tx.getStatus() == TransactionStatus.CANCELLED) {
            return "Сделка отменена.";
        }
        if (tx.getStatus() == TransactionStatus.DISPUTED) {
            return "Сделка в споре. Ожидайте решения модератора.";
        }
        User owner = tx.getOwner();
        User requester = tx.getRequester();
        if (owner == null || requester == null) {
            return "Вторая сторона сделки удалила аккаунт.";
        }
        boolean isOwner = owner.getId().equals(currentUserId);
        boolean isRequester = requester.getId().equals(currentUserId);
        if (Instant.now().isAfter(tx.getDeadlineAt())) {
            return "Срок подтверждения истёк.";
        }
        if (isOwner && !tx.isOwnerConfirmed()) {
            return "Подтвердите, что передали книгу.";
        }
        if (isOwner && tx.isOwnerConfirmed() && !tx.isRequesterConfirmed()) {
            return "Ожидаем подтверждение получения от запросившего.";
        }
        if (isRequester && !tx.isRequesterConfirmed()) {
            return "Подтвердите, что получили книгу.";
        }
        if (isRequester && tx.isRequesterConfirmed() && !tx.isOwnerConfirmed()) {
            return "Ожидаем подтверждение передачи от владельца.";
        }
        if (tx.isOwnerConfirmed() && tx.isRequesterConfirmed()) {
            return "Завершение сделки…";
        }
        return "Ожидайте действий второй стороны.";
    }

    private static final BookBrief DELETED_BOOK = new BookBrief(
        0,
        "Книга удалена",
        "",
        0,
        "",
        "",
        0,
        false
    );

    private static BookBrief toBookBrief(Book b) {
        if (b == null) {
            return DELETED_BOOK;
        }
        User o = b.getOwner();
        if (o == null) {
            return new BookBrief(
                b.getId(),
                b.getTitle(),
                b.getAuthor(),
                0,
                "",
                "",
                0,
                false
            );
        }
        return new BookBrief(
            b.getId(),
            b.getTitle(),
            b.getAuthor(),
            o.getId(),
            o.getFirstName(),
            o.getFamilyName(),
            o.getRating(),
            o.isUnreliable()
        );
    }

    private static BookBrief toBookBriefOrNull(Book b) {
        return b == null ? null : toBookBrief(b);
    }

    private void notifyTransactionCompleted(ExchangeTransaction tx) {
        String message = "Сделка #" + tx.getId() + " успешно завершена.";
        notificationService.send(
            tx.getOwner().getId(),
            NotificationType.TRANSACTION_COMPLETED,
            "Сделка завершена",
            message,
            NotificationReferenceType.TRANSACTION,
            tx.getId()
        );
        notificationService.send(
            tx.getRequester().getId(),
            NotificationType.TRANSACTION_COMPLETED,
            "Сделка завершена",
            message,
            NotificationReferenceType.TRANSACTION,
            tx.getId()
        );
    }

    private void notifyTransactionCancelled(ExchangeTransaction tx, Long cancelledByUserId) {
        Long otherUserId = tx.getOwner().getId().equals(cancelledByUserId)
            ? tx.getRequester().getId()
            : tx.getOwner().getId();
        notificationService.send(
            otherUserId,
            NotificationType.TRANSACTION_CANCELLED,
            "Сделка отменена",
            "Сделка #" + tx.getId() + " была отменена.",
            NotificationReferenceType.TRANSACTION,
            tx.getId()
        );
    }

    private void notifyTransactionDisputed(ExchangeTransaction tx) {
        String message = "Сделка #" + tx.getId() + " переведена в спор. Ожидайте решения модератора.";
        notificationService.send(
            tx.getOwner().getId(),
            NotificationType.TRANSACTION_DISPUTED,
            "Сделка в споре",
            message,
            NotificationReferenceType.TRANSACTION,
            tx.getId()
        );
        notificationService.send(
            tx.getRequester().getId(),
            NotificationType.TRANSACTION_DISPUTED,
            "Сделка в споре",
            message,
            NotificationReferenceType.TRANSACTION,
            tx.getId()
        );
    }
}
