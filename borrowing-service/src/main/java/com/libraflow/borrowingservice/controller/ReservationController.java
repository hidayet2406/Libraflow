package com.libraflow.borrowingservice.controller;

import com.libraflow.borrowingservice.dto.ReservationDtos.CreateReservationRequest;
import com.libraflow.borrowingservice.dto.ReservationDtos.ReservationResponse;
import com.libraflow.borrowingservice.dto.ReservationDtos.UpdateReservationStatusRequest;
import com.libraflow.borrowingservice.service.ReservationService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {
    private final ReservationService service;

    public ReservationController(ReservationService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse create(@AuthenticationPrincipal Jwt jwt,
                                      @Valid @RequestBody CreateReservationRequest request) {
        return service.create(jwt.getSubject(), request);
    }

    @GetMapping("/me")
    public Page<ReservationResponse> mine(@AuthenticationPrincipal Jwt jwt,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return service.mine(jwt.getSubject(), page, size);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<ReservationResponse> all(@RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return service.all(page, size);
    }

    @DeleteMapping("/{id}")
    public ReservationResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.cancel(jwt.getSubject(), id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ReservationResponse updateStatus(@PathVariable UUID id,
                                            @Valid @RequestBody UpdateReservationStatusRequest request) {
        return service.updateStatus(id, request.status());
    }
}
