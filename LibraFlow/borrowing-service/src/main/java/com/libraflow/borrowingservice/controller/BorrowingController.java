package com.libraflow.borrowingservice.controller;

import com.libraflow.borrowingservice.dto.BorrowingDtos.BorrowRequest;
import com.libraflow.borrowingservice.dto.BorrowingDtos.BorrowRequestResponse;
import com.libraflow.borrowingservice.dto.BorrowingDtos.BorrowingResponse;
import com.libraflow.borrowingservice.service.BorrowingService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/borrowings")
public class BorrowingController {
    private final BorrowingService service;

    public BorrowingController(BorrowingService service) { this.service = service; }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<BorrowingResponse> allBorrowings(@RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return service.allHistory(page, size);
    }

    @GetMapping("/stats")
    public BorrowingService.BorrowingStats stats() { return service.stats(); }

    @PostMapping
    public ResponseEntity<BorrowRequestResponse> borrow(@AuthenticationPrincipal Jwt jwt,
                                                        @RequestHeader("Idempotency-Key") String idempotencyKey,
                                                        @Valid @RequestBody BorrowRequest request) {
        BorrowRequestResponse response = service.borrow(jwt.getSubject(), jwt.getTokenValue(), request.bookId(), idempotencyKey);
        return ResponseEntity.accepted().body(response);
    }

    @GetMapping("/requests/{requestId}")
    public BorrowRequestResponse borrowRequest(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID requestId) {
        return service.getBorrowRequest(requestId, jwt.getSubject());
    }

    @PostMapping("/{id}/return")
    public BorrowingResponse returnBook(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.returnBook(id, jwt.getSubject());
    }

    @GetMapping("/me")
    public Page<BorrowingResponse> history(@AuthenticationPrincipal Jwt jwt,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return service.history(jwt.getSubject(), page, size);
    }
}
