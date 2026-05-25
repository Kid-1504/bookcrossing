package com.bookcrossing.backend.transaction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ExchangeTransactionExpirationJob {

    private static final Logger log = LoggerFactory.getLogger(ExchangeTransactionExpirationJob.class);

    private final ExchangeTransactionService exchangeTransactionService;

    public ExchangeTransactionExpirationJob(ExchangeTransactionService exchangeTransactionService) {
        this.exchangeTransactionService = exchangeTransactionService;
    }

    @Scheduled(fixedDelayString = "${app.transactions.dispute-check-interval-ms:60000}")
    public void markDisputed() {
        int updated = exchangeTransactionService.markDisputedAfterDeadline();
        if (updated > 0) {
            log.info("Marked {} transaction(s) as DISPUTED", updated);
        }
    }
}
