package com.bookcrossing.backend.notification;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.notification.dto.NotificationResponse;
import com.bookcrossing.backend.notification.dto.UnreadCountResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/mine")
    public Page<NotificationResponse> listMine(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PageableDefault(size = 30, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return notificationService.listMine(user, pageable);
    }

    @GetMapping("/unread-count")
    public UnreadCountResponse unreadCount(@AuthenticationPrincipal AuthenticatedUser user) {
        return notificationService.unreadCount(user);
    }

    @PostMapping("/{id}/read")
    public NotificationResponse markRead(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id
    ) {
        return notificationService.markRead(user, id);
    }

    @PostMapping("/read-all")
    public UnreadCountResponse markAllRead(@AuthenticationPrincipal AuthenticatedUser user) {
        notificationService.markAllRead(user);
        return notificationService.unreadCount(user);
    }
}
