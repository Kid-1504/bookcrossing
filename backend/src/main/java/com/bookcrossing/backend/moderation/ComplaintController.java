package com.bookcrossing.backend.moderation;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.moderation.dto.ComplaintResponse;
import com.bookcrossing.backend.moderation.dto.CreateComplaintRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/complaints")
public class ComplaintController {

    private final ModerationService moderationService;

    public ComplaintController(ModerationService moderationService) {
        this.moderationService = moderationService;
    }

    @PostMapping
    public ComplaintResponse create(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestBody @Valid CreateComplaintRequest request
    ) {
        return moderationService.createComplaint(user, request);
    }
}
