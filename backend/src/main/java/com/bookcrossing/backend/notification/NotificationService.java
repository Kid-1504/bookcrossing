package com.bookcrossing.backend.notification;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.notification.dto.NotificationResponse;
import com.bookcrossing.backend.notification.dto.UnreadCountResponse;
import com.bookcrossing.backend.user.User;
import com.bookcrossing.backend.user.UserRepository;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NotificationService {

    private final AppNotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(
        AppNotificationRepository notificationRepository,
        UserRepository userRepository
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void send(
        Long userId,
        NotificationType type,
        String title,
        String message,
        NotificationReferenceType referenceType,
        Long referenceId
    ) {
        sendIfAbsent(userId, type, title, message, referenceType, referenceId);
    }

    @Transactional
    public void sendIfAbsent(
        Long userId,
        NotificationType type,
        String title,
        String message,
        NotificationReferenceType referenceType,
        Long referenceId
    ) {
        if (referenceType != null
            && referenceId != null
            && notificationRepository.existsByUser_IdAndNotificationTypeAndReferenceTypeAndReferenceId(
                userId,
                type,
                referenceType,
                referenceId
            )) {
            return;
        }
        User user = userRepository.findById(userId).orElse(null);
        if (user == null || user.isBlocked()) {
            return;
        }
        AppNotification notification = new AppNotification();
        notification.setUser(user);
        notification.setNotificationType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setReferenceType(referenceType);
        notification.setReferenceId(referenceId);
        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> listMine(AuthenticatedUser authUser, Pageable pageable) {
        return notificationRepository.findByUser_IdOrderByCreatedAtDesc(authUser.id(), pageable)
            .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public UnreadCountResponse unreadCount(AuthenticatedUser authUser) {
        long count = notificationRepository.countByUser_IdAndReadAtIsNull(authUser.id());
        return new UnreadCountResponse(count);
    }

    @Transactional
    public NotificationResponse markRead(AuthenticatedUser authUser, Long notificationId) {
        AppNotification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (!notification.getUser().getId().equals(authUser.id())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your notification");
        }
        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now());
            notificationRepository.save(notification);
        }
        return toResponse(notification);
    }

    @Transactional
    public int markAllRead(AuthenticatedUser authUser) {
        return notificationRepository.markAllReadForUser(authUser.id(), Instant.now());
    }

    private NotificationResponse toResponse(AppNotification n) {
        return new NotificationResponse(
            n.getId(),
            n.getNotificationType(),
            n.getTitle(),
            n.getMessage(),
            n.getReferenceType(),
            n.getReferenceId(),
            n.getReadAt() != null,
            n.getCreatedAt()
        );
    }
}
