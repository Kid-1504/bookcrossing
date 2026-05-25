package com.bookcrossing.backend.notification;

import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppNotificationRepository extends JpaRepository<AppNotification, Long> {

    Page<AppNotification> findByUser_IdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    long countByUser_IdAndReadAtIsNull(Long userId);

    boolean existsByUser_IdAndNotificationTypeAndReferenceTypeAndReferenceId(
        Long userId,
        NotificationType notificationType,
        NotificationReferenceType referenceType,
        Long referenceId
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
        "UPDATE AppNotification n SET n.readAt = :now "
            + "WHERE n.user.id = :userId AND n.readAt IS NULL"
    )
    int markAllReadForUser(@Param("userId") Long userId, @Param("now") Instant now);
}
