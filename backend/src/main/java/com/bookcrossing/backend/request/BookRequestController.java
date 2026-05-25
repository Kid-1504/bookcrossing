package com.bookcrossing.backend.request;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.request.dto.BookRequestResponse;
import com.bookcrossing.backend.request.dto.PlaceBookRequestPayload;
import com.bookcrossing.backend.request.dto.ReasonPayload;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/requests")
public class BookRequestController {

    private final BookRequestService bookRequestService;

    public BookRequestController(BookRequestService bookRequestService) {
        this.bookRequestService = bookRequestService;
    }

    @PostMapping
    public BookRequestResponse create(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestBody @Valid PlaceBookRequestPayload payload
    ) {
        return bookRequestService.create(user, payload);
    }

    @GetMapping("/incoming")
    public Page<BookRequestResponse> incoming(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
        @RequestParam(required = false) RequestStatus status
    ) {
        return bookRequestService.listIncoming(user, pageable, Optional.ofNullable(status));
    }

    @GetMapping("/outgoing")
    public Page<BookRequestResponse> outgoing(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
        @RequestParam(required = false) RequestStatus status
    ) {
        return bookRequestService.listOutgoing(user, pageable, Optional.ofNullable(status));
    }

    @GetMapping("/{id:\\d+}")
    public BookRequestResponse get(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id
    ) {
        return bookRequestService.getById(user, id);
    }

    @PostMapping("/{id:\\d+}/accept")
    public BookRequestResponse accept(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id
    ) {
        return bookRequestService.accept(user, id);
    }

    @PostMapping("/{id:\\d+}/reject")
    public BookRequestResponse reject(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @RequestBody @Valid ReasonPayload reason
    ) {
        return bookRequestService.reject(user, id, reason);
    }

    @PostMapping("/{id:\\d+}/cancel")
    public BookRequestResponse cancel(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @RequestBody @Valid ReasonPayload reason
    ) {
        return bookRequestService.cancel(user, id, reason);
    }
}
