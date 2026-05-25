package com.bookcrossing.backend.request;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class BookRequestExpirationJob {

    private static final Logger log = LoggerFactory.getLogger(BookRequestExpirationJob.class);

    private final BookRequestService bookRequestService;

    public BookRequestExpirationJob(BookRequestService bookRequestService) {
        this.bookRequestService = bookRequestService;
    }

    @Scheduled(fixedDelayString = "${app.requests.expiration-check-interval-ms:60000}")
    public void expirePending() {
        int updated = bookRequestService.expireStaleRequests();
        if (updated > 0) {
            log.info("Marked {} book request(s) as EXPIRED", updated);
        }
    }
}
