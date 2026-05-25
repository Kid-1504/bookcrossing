package com.bookcrossing.backend.review;

import com.bookcrossing.backend.auth.AuthenticatedUser;
import com.bookcrossing.backend.review.dto.CreateReviewRequest;
import com.bookcrossing.backend.review.dto.ReviewResponse;
import com.bookcrossing.backend.review.dto.TransactionReviewStatusResponse;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping
    public ReviewResponse create(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestBody @Valid CreateReviewRequest request
    ) {
        return reviewService.create(user, request);
    }

    @GetMapping("/user/{userId:\\d+}")
    public Page<ReviewResponse> listForUser(
        @PathVariable Long userId,
        @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return reviewService.listForUser(userId, pageable);
    }

    @GetMapping("/transactions/{transactionId:\\d+}/status")
    public TransactionReviewStatusResponse reviewStatus(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long transactionId
    ) {
        return reviewService.reviewStatus(user, transactionId);
    }
}
