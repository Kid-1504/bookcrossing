package com.bookcrossing.backend.review;

import com.bookcrossing.backend.transaction.TransactionStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DealReviewRepository extends JpaRepository<DealReview, Long> {

    boolean existsByExchangeTransaction_IdAndReviewer_Id(Long transactionId, Long reviewerId);

    Optional<DealReview> findByExchangeTransaction_IdAndReviewer_Id(Long transactionId, Long reviewerId);

    @Query(
        "SELECT r FROM DealReview r JOIN FETCH r.reviewer JOIN FETCH r.reviewee WHERE r.id = :id"
    )
    Optional<DealReview> findDetailById(@Param("id") Long id);

    @Query(
        value = "SELECT r FROM DealReview r JOIN FETCH r.reviewer WHERE r.reviewee.id = :revieweeId",
        countQuery = "SELECT COUNT(r) FROM DealReview r WHERE r.reviewee.id = :revieweeId"
    )
    Page<DealReview> findByRevieweeId(@Param("revieweeId") Long revieweeId, Pageable pageable);

    @Query("SELECT AVG(r.rating) FROM DealReview r WHERE r.reviewee.id = :revieweeId")
    Double averageRatingForReviewee(@Param("revieweeId") Long revieweeId);

    @Query(
        "SELECT t.id FROM ExchangeTransaction t "
            + "WHERE (t.owner.id = :userId OR t.requester.id = :userId) "
            + "AND t.status = :status "
            + "AND NOT EXISTS ("
            + "SELECT 1 FROM DealReview r WHERE r.exchangeTransaction.id = t.id AND r.reviewer.id = :userId"
            + ")"
    )
    List<Long> findCompletedTransactionIdsPendingReview(
        @Param("userId") Long userId,
        @Param("status") TransactionStatus status
    );
}
