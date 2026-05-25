package com.bookcrossing.backend.notification;

import com.bookcrossing.backend.transaction.ExchangeTransaction;
import com.bookcrossing.backend.transaction.ExchangeTransactionRepository;
import com.bookcrossing.backend.transaction.TransactionStatus;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ConfirmationReminderJob {

    private static final Logger log = LoggerFactory.getLogger(ConfirmationReminderJob.class);

    private final ExchangeTransactionRepository transactionRepository;
    private final NotificationService notificationService;
    private final int secondsBeforeDeadline;

    public ConfirmationReminderJob(
        ExchangeTransactionRepository transactionRepository,
        NotificationService notificationService,
        @Value("${app.notifications.confirm-reminder-seconds-before-deadline:86400}") int secondsBeforeDeadline
    ) {
        this.transactionRepository = transactionRepository;
        this.notificationService = notificationService;
        this.secondsBeforeDeadline = secondsBeforeDeadline;
    }

    @Scheduled(fixedDelayString = "${app.notifications.reminder-check-interval-ms:60000}")
    @Transactional
    public void sendReminders() {
        Instant now = Instant.now();
        Instant remindBefore = now.plus(secondsBeforeDeadline, ChronoUnit.SECONDS);
        List<ExchangeTransaction> pending = transactionRepository.findPendingForConfirmationReminder(
            TransactionStatus.PENDING_CONFIRMATION,
            now,
            remindBefore
        );
        int sent = 0;
        for (ExchangeTransaction tx : pending) {
            if (!tx.isOwnerConfirmed()) {
                notificationService.sendIfAbsent(
                    tx.getOwner().getId(),
                    NotificationType.CONFIRM_REMINDER,
                    "Подтвердите передачу книги",
                    "Сделка #" + tx.getId() + ": осталось мало времени на подтверждение передачи.",
                    NotificationReferenceType.TRANSACTION,
                    tx.getId()
                );
                sent++;
            }
            if (!tx.isRequesterConfirmed()) {
                notificationService.sendIfAbsent(
                    tx.getRequester().getId(),
                    NotificationType.CONFIRM_REMINDER,
                    "Подтвердите получение книги",
                    "Сделка #" + tx.getId() + ": осталось мало времени на подтверждение получения.",
                    NotificationReferenceType.TRANSACTION,
                    tx.getId()
                );
                sent++;
            }
        }
        if (sent > 0) {
            log.info("Sent {} confirmation reminder(s)", sent);
        }
    }
}
