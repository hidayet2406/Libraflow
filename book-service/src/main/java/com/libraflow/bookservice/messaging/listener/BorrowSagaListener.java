package com.libraflow.bookservice.messaging.listener;

import com.libraflow.bookservice.messaging.saga.BorrowSagaProcessor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class BorrowSagaListener {
    private final BorrowSagaProcessor processor;
    public BorrowSagaListener(BorrowSagaProcessor processor) { this.processor = processor; }

    @KafkaListener(topics = "${app.kafka.topics.borrowing-commands}")
    public void onCommand(String json) { processor.process(json); }
}
