package com.libraflow.borrowingservice.messaging.outbox;

import com.libraflow.borrowingservice.repository.OutboxRepository;
import java.time.Clock;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OutboxDispatcher {
    private static final Logger log = LoggerFactory.getLogger(OutboxDispatcher.class);
    private final OutboxRepository repository;
    private final KafkaTemplate<String, String> kafka;
    private final Clock clock;

    public OutboxDispatcher(OutboxRepository repository, KafkaTemplate<String, String> kafka, Clock clock) {
        this.repository = repository;
        this.kafka = kafka;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:1000}")
    public void publishPending() {
        var pending = repository.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc(PageRequest.of(0, 100));
        for (var event : pending) {
            try {
                kafka.send(event.getTopic(), event.getPartitionKey(), event.getPayload()).get(10, TimeUnit.SECONDS);
                event.markPublished(clock.instant());
                repository.save(event);
            } catch (Exception exception) {
                event.incrementAttempts();
                repository.save(event);
                log.warn("Outbox publish failed for eventId={} topic={} attempt={}",
                        event.getEventId(), event.getTopic(), event.getAttempts());
                break;
            }
        }
    }
}
