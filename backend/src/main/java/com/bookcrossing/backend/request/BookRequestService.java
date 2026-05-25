package com.bookcrossing.backend.request;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.book.Book;
import com.bookcrossing.backend.book.BookRepository;
import com.bookcrossing.backend.book.BookStatus;
import com.bookcrossing.backend.book.OfferType;
import com.bookcrossing.backend.request.dto.BookBrief;
import com.bookcrossing.backend.request.dto.BookRequestResponse;
import com.bookcrossing.backend.request.dto.PlaceBookRequestPayload;
import com.bookcrossing.backend.request.dto.ReasonPayload;
import com.bookcrossing.backend.request.dto.UserBrief;
import com.bookcrossing.backend.notification.NotificationReferenceType;
import com.bookcrossing.backend.notification.NotificationService;
import com.bookcrossing.backend.notification.NotificationType;
import com.bookcrossing.backend.transaction.ExchangeTransaction;
import com.bookcrossing.backend.transaction.ExchangeTransactionRepository;
import com.bookcrossing.backend.transaction.ExchangeTransactionService;
import com.bookcrossing.backend.user.User;
import com.bookcrossing.backend.user.UserRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BookRequestService {

    public static final String AUTO_REJECT_REASON = "Another request for this book was accepted.";

    private final BookRequestRepository bookRequestRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final ExchangeTransactionService exchangeTransactionService;
    private final ExchangeTransactionRepository exchangeTransactionRepository;
    private final NotificationService notificationService;
    private final int pendingTtlDays;

    public BookRequestService(
        BookRequestRepository bookRequestRepository,
        BookRepository bookRepository,
        UserRepository userRepository,
        ExchangeTransactionService exchangeTransactionService,
        ExchangeTransactionRepository exchangeTransactionRepository,
        NotificationService notificationService,
        @Value("${app.requests.pending-ttl-days:7}") int pendingTtlDays
    ) {
        this.bookRequestRepository = bookRequestRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
        this.exchangeTransactionService = exchangeTransactionService;
        this.exchangeTransactionRepository = exchangeTransactionRepository;
        this.notificationService = notificationService;
        this.pendingTtlDays = pendingTtlDays;
    }

    @Transactional
    public BookRequestResponse create(AuthenticatedUser authUser, PlaceBookRequestPayload payload) {
        User requester = requireActiveUser(authUser.id());
        Book requested = bookRepository.findDetailById(payload.requestedBookId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));

        if (requested.getOwner().getId().equals(requester.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot request your own book");
        }
        if (requested.getStatus() != BookStatus.AVAILABLE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Book is not available for requests");
        }
        if (bookRequestRepository.existsOpenAcceptedRequestForBook(requested.getId())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "По этой книге уже идёт сделка (принят другой запрос). Дождитесь завершения или отмены."
            );
        }
        if (bookRequestRepository.existsByRequester_IdAndRequestedBook_IdAndStatus(
            requester.getId(), requested.getId(), RequestStatus.PENDING
        )) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "У вас уже есть ожидающий запрос на эту книгу"
            );
        }

        RequestType type = payload.requestType();
        Book offered = null;
        if (requested.getOfferType() == OfferType.GIVE_AWAY) {
            if (type != RequestType.RECEIVE) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Giveaway listings only allow RECEIVE requests");
            }
            if (payload.offeredBookId() != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Giveaway request must not include an offered book");
            }
        } else {
            if (type != RequestType.EXCHANGE) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Exchange listings require an EXCHANGE request");
            }
            Long offeredId = payload.offeredBookId();
            if (offeredId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Exchange request must include offeredBookId");
            }
            offered = bookRepository.findDetailById(offeredId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offered book not found"));
            if (!offered.getOwner().getId().equals(requester.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Offered book must belong to you");
            }
            if (offered.getStatus() != BookStatus.AVAILABLE) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Offered book is not available");
            }
            if (offered.getId().equals(requested.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Offered book must differ from requested book");
            }
        }

        BookRequest entity = new BookRequest();
        entity.setRequestedBook(requested);
        entity.setRequester(requester);
        entity.setRequestType(type);
        entity.setOfferedBook(offered);
        entity.setStatus(RequestStatus.PENDING);
        entity.setExpiresAt(Instant.now().plus(pendingTtlDays, ChronoUnit.DAYS));

        BookRequest saved = bookRequestRepository.save(entity);
        BookRequest detail = bookRequestRepository.findDetailById(saved.getId()).orElse(saved);
        User owner = detail.getRequestedBook().getOwner();
        notificationService.send(
            owner.getId(),
            NotificationType.NEW_REQUEST,
            "Новый запрос на книгу",
            requester.getFirstName() + " " + requester.getFamilyName()
                + " хочет получить «" + detail.getRequestedBook().getTitle() + "».",
            NotificationReferenceType.REQUEST,
            detail.getId()
        );
        return toResponse(detail);
    }

    @Transactional(readOnly = true)
    public BookRequestResponse getById(AuthenticatedUser authUser, Long id) {
        BookRequest br = bookRequestRepository.findDetailById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found"));
        requireParticipant(authUser.id(), br);
        return toResponse(br);
    }

    @Transactional(readOnly = true)
    public Page<BookRequestResponse> listIncoming(
        AuthenticatedUser authUser,
        Pageable pageable,
        Optional<RequestStatus> status
    ) {
        requireActiveUser(authUser.id());
        Page<BookRequest> page = status
            .map(s -> bookRequestRepository.findByRequestedBook_Owner_IdAndStatusOrderByCreatedAtDesc(authUser.id(), s, pageable))
            .orElseGet(() -> bookRequestRepository.findByRequestedBook_Owner_IdOrderByCreatedAtDesc(authUser.id(), pageable));
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<BookRequestResponse> listOutgoing(
        AuthenticatedUser authUser,
        Pageable pageable,
        Optional<RequestStatus> status
    ) {
        requireActiveUser(authUser.id());
        Page<BookRequest> page = status
            .map(s -> bookRequestRepository.findByRequester_IdAndStatusOrderByCreatedAtDesc(authUser.id(), s, pageable))
            .orElseGet(() -> bookRequestRepository.findByRequester_IdOrderByCreatedAtDesc(authUser.id(), pageable));
        return page.map(this::toResponse);
    }

    @Transactional
    public BookRequestResponse accept(AuthenticatedUser authUser, Long requestId) {
        User owner = requireActiveUser(authUser.id());
        BookRequest accepted = bookRequestRepository.findDetailById(requestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found"));
        Book requested = accepted.getRequestedBook();
        if (!requested.getOwner().getId().equals(owner.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the book owner can accept");
        }
        if (accepted.getStatus() != RequestStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PENDING requests can be accepted");
        }

        bookRepository.findByIdForUpdate(requested.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));

        List<BookRequest> pending = bookRequestRepository.findByRequestedBook_IdAndStatus(requested.getId(), RequestStatus.PENDING);
        boolean stillPending = pending.stream().anyMatch(r -> r.getId().equals(requestId));
        if (!stillPending) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Request is no longer pending");
        }
        for (BookRequest br : pending) {
            if (br.getId().equals(requestId)) {
                br.setStatus(RequestStatus.ACCEPTED);
                br.setRejectionReason(null);
            } else {
                br.setStatus(RequestStatus.REJECTED);
                br.setRejectionReason(AUTO_REJECT_REASON);
            }
        }
        requested.setStatus(BookStatus.UNAVAILABLE);
        bookRepository.save(requested);
        bookRequestRepository.saveAll(pending);

        BookRequest acceptedEntity = bookRequestRepository.findDetailById(requestId).orElseThrow();
        ExchangeTransaction tx = exchangeTransactionService.createFromAcceptedRequest(acceptedEntity);
        notificationService.send(
            acceptedEntity.getRequester().getId(),
            NotificationType.REQUEST_ACCEPTED,
            "Запрос принят",
            "Владелец принял ваш запрос на «" + acceptedEntity.getRequestedBook().getTitle() + "».",
            NotificationReferenceType.REQUEST,
            acceptedEntity.getId()
        );
        for (BookRequest br : pending) {
            if (!br.getId().equals(requestId) && br.getStatus() == RequestStatus.REJECTED) {
                notificationService.send(
                    br.getRequester().getId(),
                    NotificationType.REQUEST_REJECTED,
                    "Запрос отклонён",
                    "Другой запрос на «" + requested.getTitle() + "» был принят.",
                    NotificationReferenceType.REQUEST,
                    br.getId()
                );
            }
        }
        notificationService.send(
            acceptedEntity.getRequester().getId(),
            NotificationType.TRANSACTION_STARTED,
            "Сделка начата",
            "Подтвердите передачу и получение по сделке #" + tx.getId() + ".",
            NotificationReferenceType.TRANSACTION,
            tx.getId()
        );
        notificationService.send(
            owner.getId(),
            NotificationType.TRANSACTION_STARTED,
            "Сделка начата",
            "Подтвердите передачу и получение по сделке #" + tx.getId() + ".",
            NotificationReferenceType.TRANSACTION,
            tx.getId()
        );
        return toResponse(acceptedEntity);
    }

    @Transactional
    public BookRequestResponse reject(AuthenticatedUser authUser, Long requestId, ReasonPayload reason) {
        User owner = requireActiveUser(authUser.id());
        BookRequest br = bookRequestRepository.findDetailById(requestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found"));
        if (!br.getRequestedBook().getOwner().getId().equals(owner.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the book owner can reject");
        }
        if (br.getStatus() != RequestStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PENDING requests can be rejected");
        }
        br.setStatus(RequestStatus.REJECTED);
        br.setRejectionReason(reason.reason().trim());
        bookRequestRepository.save(br);
        BookRequest detail = bookRequestRepository.findDetailById(requestId).orElseThrow();
        notificationService.send(
            detail.getRequester().getId(),
            NotificationType.REQUEST_REJECTED,
            "Запрос отклонён",
            "Владелец отклонил запрос на «" + detail.getRequestedBook().getTitle() + "».",
            NotificationReferenceType.REQUEST,
            detail.getId()
        );
        return toResponse(detail);
    }

    @Transactional
    public BookRequestResponse cancel(AuthenticatedUser authUser, Long requestId, ReasonPayload reason) {
        User user = requireActiveUser(authUser.id());
        BookRequest br = bookRequestRepository.findDetailById(requestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found"));
        boolean isRequester = br.getRequester().getId().equals(user.getId());
        boolean isOwner = br.getRequestedBook().getOwner().getId().equals(user.getId());
        if (!isRequester && !isOwner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only requester or book owner can cancel");
        }
        if (br.getStatus() != RequestStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PENDING requests can be cancelled");
        }
        br.setStatus(RequestStatus.CANCELLED);
        br.setCancellationReason(reason.reason().trim());
        br.setCancelledBy(user);
        bookRequestRepository.save(br);
        BookRequest detail = bookRequestRepository.findDetailById(requestId).orElseThrow();
        Long notifyUserId = isRequester
            ? detail.getRequestedBook().getOwner().getId()
            : detail.getRequester().getId();
        notificationService.send(
            notifyUserId,
            NotificationType.REQUEST_CANCELLED,
            "Запрос отменён",
            "Запрос на «" + detail.getRequestedBook().getTitle() + "» был отменён.",
            NotificationReferenceType.REQUEST,
            detail.getId()
        );
        return toResponse(detail);
    }

    @Transactional
    public int expireStaleRequests() {
        return bookRequestRepository.expirePendingBefore(RequestStatus.EXPIRED, RequestStatus.PENDING, Instant.now());
    }

    private void requireParticipant(Long userId, BookRequest br) {
        boolean ok = br.getRequester().getId().equals(userId)
            || br.getRequestedBook().getOwner().getId().equals(userId);
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed to view this request");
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

    private BookRequestResponse toResponse(BookRequest br) {
        User requester = br.getRequester();
        Book requested = br.getRequestedBook();
        BookBrief requestedBrief = toBookBrief(requested);
        BookBrief offeredBrief = br.getOfferedBook() != null ? toBookBrief(br.getOfferedBook()) : null;
        UserBrief requesterBrief = UserBrief.from(requester);
        Long cancelledById = br.getCancelledBy() != null ? br.getCancelledBy().getId() : null;
        Long transactionId = exchangeTransactionRepository.findByBookRequest_Id(br.getId())
            .map(ExchangeTransaction::getId)
            .orElse(null);
        return new BookRequestResponse(
            br.getId(),
            br.getRequestType(),
            br.getStatus(),
            br.getExpiresAt(),
            br.getCreatedAt(),
            br.getUpdatedAt(),
            br.getRejectionReason(),
            br.getCancellationReason(),
            cancelledById,
            transactionId,
            requesterBrief,
            requestedBrief,
            offeredBrief
        );
    }

    private static BookBrief toBookBrief(Book b) {
        User o = b.getOwner();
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
}
