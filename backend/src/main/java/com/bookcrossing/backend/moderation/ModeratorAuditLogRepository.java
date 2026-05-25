package com.bookcrossing.backend.moderation;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ModeratorAuditLogRepository extends JpaRepository<ModeratorAuditLog, Long> {
}
