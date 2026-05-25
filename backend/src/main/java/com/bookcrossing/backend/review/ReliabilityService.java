package com.bookcrossing.backend.review;

import com.bookcrossing.backend.transaction.ExchangeTransaction;
import com.bookcrossing.backend.transaction.TransactionStatus;
import com.bookcrossing.backend.user.User;
import com.bookcrossing.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReliabilityService {

    private final UserRepository userRepository;
    private final DealReviewRepository dealReviewRepository;

    public ReliabilityService(UserRepository userRepository, DealReviewRepository dealReviewRepository) {
        this.userRepository = userRepository;
        this.dealReviewRepository = dealReviewRepository;
    }

    @Transactional
    public void recordTerminalOutcome(ExchangeTransaction transaction) {
        if (transaction.isReliabilityRecorded()) {
            return;
        }
        TransactionStatus status = transaction.getStatus();
        if (status != TransactionStatus.COMPLETED
            && status != TransactionStatus.CANCELLED
            && status != TransactionStatus.DISPUTED) {
            return;
        }

        boolean problem = status == TransactionStatus.CANCELLED || status == TransactionStatus.DISPUTED;
        User owner = transaction.getOwner();
        User requester = transaction.getRequester();
        if (owner != null) {
            applyFinalizedOutcome(owner, problem);
        }
        if (requester != null) {
            applyFinalizedOutcome(requester, problem);
        }

        transaction.setReliabilityRecorded(true);
    }

    @Transactional
    public void recalculateRating(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();
        Double average = dealReviewRepository.averageRatingForReviewee(userId);
        if (average == null) {
            return;
        }
        int rounded = (int) Math.round(average);
        user.setRating(Math.max(1, Math.min(5, rounded)));
        refreshUnreliableFlag(user);
        userRepository.save(user);
    }

    private void applyFinalizedOutcome(User user, boolean problem) {
        user.setReliabilityFinalizedCount(user.getReliabilityFinalizedCount() + 1);
        if (problem) {
            user.setReliabilityProblemCount(user.getReliabilityProblemCount() + 1);
        }
        refreshUnreliableFlag(user);
        userRepository.save(user);
    }

    private void refreshUnreliableFlag(User user) {
        int finalized = user.getReliabilityFinalizedCount();
        boolean unreliable = user.getRating() < 3;
        if (!unreliable && finalized > 0) {
            double ratio = (double) user.getReliabilityProblemCount() / finalized;
            unreliable = ratio > 0.5;
        }
        user.setUnreliable(unreliable);
    }
}
