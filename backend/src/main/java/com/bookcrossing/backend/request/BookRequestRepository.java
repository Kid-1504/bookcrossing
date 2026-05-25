package com.bookcrossing.backend.request;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRequestRepository extends JpaRepository<BookRequest, Long> {

    boolean existsByRequestedBook_IdAndStatus(Long requestedBookId, RequestStatus status);

    @Query(
        "SELECT CASE WHEN COUNT(br) > 0 THEN true ELSE false END "
            + "FROM BookRequest br JOIN ExchangeTransaction et ON et.bookRequest.id = br.id "
            + "WHERE br.requestedBook.id = :bookId AND br.status = com.bookcrossing.backend.request.RequestStatus.ACCEPTED "
            + "AND et.status IN ("
            + "com.bookcrossing.backend.transaction.TransactionStatus.PENDING_CONFIRMATION, "
            + "com.bookcrossing.backend.transaction.TransactionStatus.DISPUTED)"
    )
    boolean existsOpenAcceptedRequestForBook(@Param("bookId") Long bookId);

    boolean existsByRequester_IdAndRequestedBook_IdAndStatus(
        Long requesterId,
        Long requestedBookId,
        RequestStatus status
    );

    boolean existsByRequester_IdAndStatus(Long requesterId, RequestStatus status);

    List<BookRequest> findByRequester_IdAndStatus(Long requesterId, RequestStatus status);

    @Query(
        "SELECT br FROM BookRequest br JOIN FETCH br.requestedBook WHERE br.requestedBook.owner.id = :ownerId AND br.status = :status"
    )
    List<BookRequest> findByOwnerBooksAndStatus(
        @Param("ownerId") Long ownerId,
        @Param("status") RequestStatus status
    );

    @Query(
        "SELECT CASE WHEN COUNT(br) > 0 THEN true ELSE false END FROM BookRequest br "
            + "WHERE br.requestedBook.owner.id = :ownerId AND br.status = com.bookcrossing.backend.request.RequestStatus.PENDING"
    )
    boolean existsPendingOnOwnerBooks(@Param("ownerId") Long ownerId);

    List<BookRequest> findByRequestedBook_IdAndStatus(Long requestedBookId, RequestStatus status);

    Page<BookRequest> findByRequestedBook_Owner_IdOrderByCreatedAtDesc(Long ownerId, Pageable pageable);

    Page<BookRequest> findByRequestedBook_Owner_IdAndStatusOrderByCreatedAtDesc(
        Long ownerId,
        RequestStatus status,
        Pageable pageable
    );

    Page<BookRequest> findByRequester_IdOrderByCreatedAtDesc(Long requesterId, Pageable pageable);

    Page<BookRequest> findByRequester_IdAndStatusOrderByCreatedAtDesc(
        Long requesterId,
        RequestStatus status,
        Pageable pageable
    );

    @Query(
        "SELECT DISTINCT r FROM BookRequest r "
            + "JOIN FETCH r.requestedBook rb JOIN FETCH rb.owner "
            + "JOIN FETCH r.requester "
            + "LEFT JOIN FETCH r.offeredBook ob LEFT JOIN FETCH ob.owner "
            + "LEFT JOIN FETCH r.cancelledBy WHERE r.id = :id"
    )
    Optional<BookRequest> findDetailById(@Param("id") Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE BookRequest r SET r.status = :expired, r.updatedAt = :now WHERE r.status = :pending AND r.expiresAt < :now")
    int expirePendingBefore(
        @Param("expired") RequestStatus expired,
        @Param("pending") RequestStatus pending,
        @Param("now") Instant now
    );
}
