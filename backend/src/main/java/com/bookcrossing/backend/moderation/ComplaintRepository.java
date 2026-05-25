package com.bookcrossing.backend.moderation;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    @Query(
        "SELECT c FROM Complaint c "
            + "JOIN FETCH c.reporter "
            + "LEFT JOIN FETCH c.reportedUser "
            + "LEFT JOIN FETCH c.exchangeTransaction "
            + "LEFT JOIN FETCH c.resolvedBy "
            + "WHERE c.id = :id"
    )
    Optional<Complaint> findDetailById(@Param("id") Long id);

    @Query(
        value = "SELECT c FROM Complaint c WHERE c.status = :status",
        countQuery = "SELECT COUNT(c) FROM Complaint c WHERE c.status = :status"
    )
    Page<Complaint> findAllByStatus(@Param("status") ComplaintStatus status, Pageable pageable);

    @Query(
        value = "SELECT c FROM Complaint c",
        countQuery = "SELECT COUNT(c) FROM Complaint c"
    )
    Page<Complaint> findAllPaged(Pageable pageable);
}
