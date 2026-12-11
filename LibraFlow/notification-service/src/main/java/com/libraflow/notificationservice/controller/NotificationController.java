package com.libraflow.notificationservice.controller;

import com.libraflow.notificationservice.dto.NotificationResponse;
import com.libraflow.notificationservice.repository.NotificationRecordRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationRecordRepository records;
    private final Clock clock;

    public NotificationController(NotificationRecordRepository records, Clock clock) {
        this.records = records;
        this.clock = clock;
    }

    @GetMapping("/me")
    public Page<NotificationResponse> mine(@AuthenticationPrincipal Jwt jwt,
                                            @RequestParam(defaultValue = "false") boolean unreadOnly,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        validatePage(page, size);
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<?> result = unreadOnly ? records.findByRecipientAndReadAtIsNull(jwt.getSubject(), pageable)
                : records.findByRecipient(jwt.getSubject(), pageable);
        @SuppressWarnings("unchecked")
        Page<com.libraflow.notificationservice.entity.NotificationRecord> notifications =
                (Page<com.libraflow.notificationservice.entity.NotificationRecord>) result;
        return notifications.map(NotificationResponse::from);
    }

    @GetMapping("/unread-count")
    public UnreadCount unreadCount(@AuthenticationPrincipal Jwt jwt) {
        return new UnreadCount(records.countByRecipientAndReadAtIsNull(jwt.getSubject()));
    }

    @PatchMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        if (records.markRead(id, jwt.getSubject()) == 0 && records.findById(id)
                .filter(record -> record.getRecipient().equals(jwt.getSubject())).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found");
        }
    }

    @PostMapping("/me/read-all")
    public UnreadCount markAllRead(@AuthenticationPrincipal Jwt jwt) {
        records.markAllRead(jwt.getSubject());
        return new UnreadCount(0);
    }

    private static void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page must be non-negative and size must be between 1 and 100");
        }
    }

    public record UnreadCount(long unreadCount) { }
}
