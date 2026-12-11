package com.libraflow.borrowingservice.messaging.listener;

import com.libraflow.borrowingservice.messaging.saga.BookEventProcessor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class BookEventListener {
    private final BookEventProcessor processor;
    public BookEventListener(BookEventProcessor processor) { this.processor = processor; }

    @KafkaListener(topics = "${app.kafka.topics.book-events}")
    public void onBookEvent(String json) { processor.process(json); }

    @KafkaListener(topics = "${app.kafka.topics.book-events}.DLT", groupId = "borrowing-service-saga-dlt")
    public void onBookEventDeadLetter(String json) { processor.compensateDeadLetter(json); }
}
