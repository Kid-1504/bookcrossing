package com.bookcrossing.backend.review;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.review.dto.CreateReviewRequest;
import com.bookcrossing.backend.review.dto.ReviewResponse;
import com.bookcrossing.backend.review.dto.TransactionReviewStatusResponse;
import com.bookcrossing.backend.transaction.ExchangeTransaction;
import com.bookcrossing.backend.transaction.ExchangeTransactionRepository;
import com.bookcrossing.backend.transaction.TransactionStatus;
import com.bookcrossing.backend.user.User;
import com.bookcrossing.backend.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReviewService {

    private final DealReviewRepository dealReviewRepository;
    private final ExchangeTransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final ReliabilityService reliabilityService;

    public ReviewService(
        DealReviewRepository dealReviewRepository,
        ExchangeTransactionRepository transactionRepository,
        UserRepository userRepository,
        ReliabilityService reliabilityService
    ) {
        this.dealReviewRepository = dealReviewRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.reliabilityService = reliabilityService;
    }

    @Transactional
    public ReviewResponse create(AuthenticatedUser authUser, CreateReviewRequest request) {
        User reviewer = requireActiveUser(authUser.id());
        ExchangeTransaction tx = transactionRepository.findDetailById(request.exchangeTransactionId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));

        if (tx.getStatus() != TransactionStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reviews are only allowed for completed deals");
        }
        requireParticipant(reviewer.getId(), tx);
        if (dealReviewRepository.existsByExchangeTransaction_IdAndReviewer_Id(tx.getId(), reviewer.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already reviewed this deal");
        }

        User reviewee = resolveReviewee(reviewer.getId(), tx);
        DealReview review = new DealReview();
        review.setExchangeTransaction(tx);
        review.setReviewer(reviewer);
        review.setReviewee(reviewee);
        review.setRating(request.rating());
        review.setComment(trimOrNull(request.comment()));
        DealReview saved = dealReviewRepository.save(review);

        reliabilityService.recalculateRating(reviewee.getId());

        return toResponse(dealReviewRepository.findDetailById(saved.getId()).orElseThrow());
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> listForUser(Long userId, Pageable pageable) {
        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        return dealReviewRepository.findByRevieweeId(userId, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public TransactionReviewStatusResponse reviewStatus(AuthenticatedUser authUser, Long transactionId) {
        User user = requireActiveUser(authUser.id());
        ExchangeTransaction tx = transactionRepository.findDetailById(transactionId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
        requireParticipant(user.getId(), tx);

        boolean completed = tx.getStatus() == TransactionStatus.COMPLETED;
        boolean alreadyReviewed = dealReviewRepository.existsByExchangeTransaction_IdAndReviewer_Id(
            transactionId,
            user.getId()
        );
        User reviewee = completed ? resolveReviewee(user.getId(), tx) : null;

        return new TransactionReviewStatusResponse(
            transactionId,
            completed && !alreadyReviewed,
            alreadyReviewed,
            reviewee != null ? reviewee.getId() : null,
            reviewee != null ? reviewee.getFirstName() : null,
            reviewee != null ? reviewee.getFamilyName() : null
        );
    }

    private User resolveReviewee(Long reviewerId, ExchangeTransaction tx) {
        if (tx.getOwner().getId().equals(reviewerId)) {
            return tx.getRequester();
        }
        if (tx.getRequester().getId().equals(reviewerId)) {
            return tx.getOwner();
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a participant of this transaction");
    }

    private void requireParticipant(Long userId, ExchangeTransaction tx) {
        boolean ok = tx.getOwner().getId().equals(userId) || tx.getRequester().getId().equals(userId);
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed to access this transaction");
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

    private static String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }

    private ReviewResponse toResponse(DealReview review) {
        User reviewer = review.getReviewer();
        User reviewee = review.getReviewee();
        return new ReviewResponse(
            review.getId(),
            review.getExchangeTransaction().getId(),
            review.getRating(),
            review.getComment(),
            review.getCreatedAt(),
            reviewer.getId(),
            reviewer.getFirstName(),
            reviewer.getFamilyName(),
            reviewee.getId(),
            reviewee.getFirstName(),
            reviewee.getFamilyName()
        );
    }
}
