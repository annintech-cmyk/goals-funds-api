package com.annintech.goalsfunds.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * ASYNC EXAMPLE, part 3: the listener that reacts to FundCreatedEvent.
 *
 * - @TransactionalEventListener waits until the fund is really committed to the database.
 * - @Async runs this method on a background thread (see AsyncConfig), so the
 *   POST /api/funds response is not slowed down by it.
 *
 * In a real system this is where you would send an email, push a message to
 * Kafka/RabbitMQ, or call another microservice.
 */
@Component
public class FundNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(FundNotificationListener.class);

    @Async
    @TransactionalEventListener
    public void onFundCreated(FundCreatedEvent event) throws InterruptedException {
        log.info("[{}] Sending notification for fund {} ...", Thread.currentThread().getName(), event.fundId());
        Thread.sleep(2000); // pretend this is a slow email / external call
        log.info("[{}] Notification sent: {} added to goal '{}'",
                Thread.currentThread().getName(), event.fundAmount(), event.fundGoalName());
    }
}
