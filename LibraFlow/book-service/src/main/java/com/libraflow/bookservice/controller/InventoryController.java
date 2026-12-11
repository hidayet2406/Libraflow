package com.libraflow.bookservice.controller;

import com.libraflow.bookservice.service.BookService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/books")
public class InventoryController {
    private final BookService service;

    public InventoryController(BookService service) { this.service = service; }

    @PostMapping("/{id}/reserve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reserveCopy(@PathVariable UUID id) { service.reserveCopy(id); }

    @PostMapping("/{id}/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void releaseCopy(@PathVariable UUID id) { service.releaseCopy(id); }
}
