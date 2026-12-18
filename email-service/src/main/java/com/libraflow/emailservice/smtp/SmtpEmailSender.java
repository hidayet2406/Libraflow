package com.libraflow.emailservice.smtp;

import com.libraflow.emailservice.messaging.EmailMessage;
import com.libraflow.emailservice.template.EmailTemplateRenderer;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
public class SmtpEmailSender {
    private static final Logger log = LoggerFactory.getLogger(SmtpEmailSender.class);

    private final JavaMailSender mailSender;
    private final EmailTemplateRenderer renderer;
    private final String from;

    public SmtpEmailSender(JavaMailSender mailSender, EmailTemplateRenderer renderer,
                           @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.renderer = renderer;
        this.from = from;
    }

    public void send(EmailMessage message) {
        try {
            var mail = mailSender.createMimeMessage();
            var helper = new MimeMessageHelper(mail, true, StandardCharsets.UTF_8.name());
            helper.setFrom(new InternetAddress(from, "LibraFlow", StandardCharsets.UTF_8.name()));
            helper.setTo(message.recipient());
            helper.setSubject(message.subject());
            helper.setText(message.body(), renderer.render(message));
            mailSender.send(mail);
        } catch (MessagingException | UnsupportedEncodingException exception) {
            throw new IllegalStateException("Could not prepare email", exception);
        }
        log.info("Email sent eventId={} recipient={}", message.eventId(), message.recipient());
    }
}
