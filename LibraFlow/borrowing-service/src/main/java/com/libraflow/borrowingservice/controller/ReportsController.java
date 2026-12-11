package com.libraflow.borrowingservice.controller;

import com.libraflow.borrowingservice.service.BorrowingService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportsController {
    private final BorrowingService service;

    public ReportsController(BorrowingService service) { this.service = service; }

    @GetMapping("/circulation")
    @PreAuthorize("hasRole('ADMIN')")
    public BorrowingService.CirculationReport circulation(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.report(from, to);
    }
}
