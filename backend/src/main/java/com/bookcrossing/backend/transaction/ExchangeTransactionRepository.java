package com.bookcrossing.backend.transaction;

import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExchangeTransactionRepository extends JpaRepository<ExchangeTransaction, Long> {

    Optional<ExchangeTransaction> findByBookRequest_Id(Long bookRequestId);

    @Query(
        "SELECT CASE WHEN COUNT(t) > 0 THEN true ELSE false END FROM ExchangeTransaction t "
            + "WHERE ((t.owner IS NOT NULL AND t.owner.id = :userId) OR (t.requester IS NOT NULL AND t.requester.id = :userId)) "
            + "AND t.status IN :statuses"
    )
    boolean existsActiveForUser(
        @Param("userId") Long userId,
        @Param("statuses") Collection<TransactionStatus> statuses
    );

    @Query(
        "SELECT DISTINCT t FROM ExchangeTransaction t "
            + "JOIN FETCH t.bookRequest br "
            + "LEFT JOIN FETCH t.requestedBook rb LEFT JOIN FETCH rb.owner "
            + "LEFT JOIN FETCH t.owner LEFT JOIN FETCH t.requester "
            + "LEFT JOIN FETCH t.offeredBook ob LEFT JOIN FETCH ob.owner "
            + "WHERE t.id = :id"
    )
    Optional<ExchangeTransaction> findDetailById(@Param("id") Long id);

    @Query(
        value = "SELECT t FROM ExchangeTransaction t WHERE t.owner.id = :userId OR t.requester.id = :userId",
        countQuery = "SELECT COUNT(t) FROM ExchangeTransaction t WHERE t.owner.id = :userId OR t.requester.id = :userId"
    )
    Page<ExchangeTransaction> findAllForUser(@Param("userId") Long userId, Pageable pageable);

    @Query(
        value = "SELECT t FROM ExchangeTransaction t WHERE (t.owner.id = :userId OR t.requester.id = :userId) AND t.status = :status",
        countQuery = "SELECT COUNT(t) FROM ExchangeTransaction t WHERE (t.owner.id = :userId OR t.requester.id = :userId) AND t.status = :status"
    )
    Page<ExchangeTransaction> findAllForUserAndStatus(
        @Param("userId") Long userId,
        @Param("status") TransactionStatus status,
        Pageable pageable
    );

    @Query(
        "SELECT t.id FROM ExchangeTransaction t "
            + "WHERE t.status = :pending AND t.deadlineAt < :now "
            + "AND NOT (t.ownerConfirmed = true AND t.requesterConfirmed = true)"
    )
    java.util.List<Long> findExpiredPendingIds(
        @Param("pending") TransactionStatus pending,
        @Param("now") Instant now
    );

    @Query(
        value = "SELECT t FROM ExchangeTransaction t WHERE t.status = :status",
        countQuery = "SELECT COUNT(t) FROM ExchangeTransaction t WHERE t.status = :status"
    )
    Page<ExchangeTransaction> findAllByStatus(@Param("status") TransactionStatus status, Pageable pageable);

    @Query(
        "SELECT t FROM ExchangeTransaction t JOIN FETCH t.owner JOIN FETCH t.requester "
            + "WHERE t.status = :status AND t.deadlineAt > :now AND t.deadlineAt <= :remindBefore"
    )
    java.util.List<ExchangeTransaction> findPendingForConfirmationReminder(
        @Param("status") TransactionStatus status,
        @Param("now") Instant now,
        @Param("remindBefore") Instant remindBefore
    );

    boolean existsByRequestedBook_IdAndStatusIn(Long bookId, Collection<TransactionStatus> statuses);

    boolean existsByOfferedBook_IdAndStatusIn(Long bookId, Collection<TransactionStatus> statuses);

    @Query(
        "SELECT t FROM ExchangeTransaction t WHERE "
            + "((t.owner IS NOT NULL AND t.owner.id = :userId) OR (t.requester IS NOT NULL AND t.requester.id = :userId)) "
            + "AND t.status IN :statuses"
    )
    java.util.List<ExchangeTransaction> findAllByParticipantAndStatusIn(
        @Param("userId") Long userId,
        @Param("statuses") Collection<TransactionStatus> statuses
    );
}
