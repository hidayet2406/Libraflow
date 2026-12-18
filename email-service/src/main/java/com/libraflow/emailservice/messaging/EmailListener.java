package com.libraflow.emailservice.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.libraflow.emailservice.smtp.SmtpEmailSender;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class EmailListener {
    private final ObjectMapper mapper;
    private final SmtpEmailSender emailSender;

    public EmailListener(ObjectMapper mapper, SmtpEmailSender emailSender) {
        this.mapper = mapper;
        this.emailSender = emailSender;
    }

    @RabbitListener(queues = "${app.rabbitmq.queue}")
    public void receive(String json) throws Exception {
        EmailMessage message = mapper.readValue(json, EmailMessage.class);
        if (message.eventId() == null || message.recipient() == null || message.recipient().isBlank()
                || message.subject() == null || message.body() == null) {
            throw new IllegalArgumentException("Email message is missing required fields");
        }
        emailSender.send(message);
    }
}
