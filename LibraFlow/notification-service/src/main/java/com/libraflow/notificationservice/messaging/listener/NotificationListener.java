package com.libraflow.notificationservice.messaging.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.libraflow.notificationservice.email.EmailSender;
import com.libraflow.notificationservice.entity.NotificationRecord;
import com.libraflow.notificationservice.messaging.event.NotificationMessage;
import com.libraflow.notificationservice.repository.NotificationRecordRepository;
import java.time.Clock;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class NotificationListener {
    private final ObjectMapper mapper;
    private final EmailSender emailSender;
    private final NotificationRecordRepository records;
    private final Clock clock;

    public NotificationListener(ObjectMapper mapper, EmailSender emailSender,
                                 NotificationRecordRepository records, Clock clock) {
        this.mapper = mapper; this.emailSender = emailSender; this.records = records; this.clock = clock;
    }

    @RabbitListener(queues = "${app.rabbitmq.queue}")
    @Transactional
    public void receive(String json) throws Exception {
        NotificationMessage message = mapper.readValue(json, NotificationMessage.class);
        if (!"BookBorrowed".equals(message.eventType()) && !"BookReturned".equals(message.eventType()))
            throw new IllegalArgumentException("Unsupported notification event type");
        if (records.existsById(message.eventId())) return;
        var record = records.saveAndFlush(new NotificationRecord(message.eventId(), message.eventType(),
                message.recipient(), message.bookId(), message.borrowingId(), clock.instant()));
        String action = "BookBorrowed".equals(message.eventType()) ? "borrowed" : "returned";
        String subject = "Library book " + action;
        String body = "Your book (ID: " + message.bookId() + ") was " + action + ". Borrowing ID: " + message.borrowingId();
        emailSender.send(message.recipient(), subject, body);
        record.markSent();
        records.save(record);
    }
}
