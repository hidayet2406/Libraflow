package com.libraflow.bookservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "books")
public class Book {
    @Id
    private UUID id;
    @Column(nullable = false, unique = true, length = 17)
    private String isbn;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(nullable = false, length = 160)
    private String author;
    @Column(length = 160)
    private String publisher;
    @Column(name = "published_year")
    private Integer publishedYear;
    @Column(length = 80)
    private String category;
    @Column(name = "total_copies", nullable = false)
    private int totalCopies;
    @Column(name = "available_copies", nullable = false)
    private int availableCopies;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Book() { }

    public Book(String isbn, String title, String author, String publisher, Integer publishedYear,
                String category, int totalCopies, int availableCopies) {
        this.id = UUID.randomUUID();
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.publisher = publisher;
        this.publishedYear = publishedYear;
        this.category = category;
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    @PreUpdate
    void updateTimestamp() { this.updatedAt = Instant.now(); }

    public void update(String isbn, String title, String author, String publisher, Integer publishedYear,
                       String category, int totalCopies, int availableCopies) {
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.publisher = publisher;
        this.publishedYear = publishedYear;
        this.category = category;
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
    }

    public UUID getId() { return id; }
    public String getIsbn() { return isbn; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getPublisher() { return publisher; }
    public Integer getPublishedYear() { return publishedYear; }
    public String getCategory() { return category; }
    public int getTotalCopies() { return totalCopies; }
    public int getAvailableCopies() { return availableCopies; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
