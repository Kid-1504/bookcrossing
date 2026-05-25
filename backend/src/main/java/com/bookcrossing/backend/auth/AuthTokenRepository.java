package com.bookcrossing.backend.auth;

import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuthTokenRepository extends JpaRepository<AuthToken, Long> {

    @Query("SELECT t FROM AuthToken t JOIN FETCH t.user WHERE t.accessToken = :accessToken AND t.revoked = false")
    Optional<AuthToken> findByAccessTokenAndRevokedFalse(@Param("accessToken") String accessToken);

    @Query("SELECT t FROM AuthToken t JOIN FETCH t.user WHERE t.refreshToken = :refreshToken AND t.revoked = false")
    Optional<AuthToken> findByRefreshTokenAndRevokedFalse(@Param("refreshToken") String refreshToken);

    void deleteByRefreshExpiresAtBefore(LocalDateTime dateTime);

    void deleteByUser_Id(Long userId);
}
