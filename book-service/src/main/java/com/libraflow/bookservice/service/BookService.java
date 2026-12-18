package com.libraflow.bookservice.service;

import com.libraflow.bookservice.dto.BookDtos.BookRequest;
import com.libraflow.bookservice.dto.BookDtos.BookResponse;
import com.libraflow.bookservice.entity.Book;
import com.libraflow.bookservice.exception.BookNotFoundException;
import com.libraflow.bookservice.exception.DuplicateIsbnException;
import com.libraflow.bookservice.exception.OutOfStockException;
import com.libraflow.bookservice.repository.BookRepository;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookService {
    private final BookRepository repository;

    public BookService(BookRepository repository) { this.repository = repository; }

    @Transactional(readOnly = true)
    public BookStats stats() {
        return new BookStats(repository.count(), repository.sumTotalCopies(), repository.sumAvailableCopies());
    }

    public record BookStats(long totalTitles, long totalCopies, long availableCopies) { }

    public BookResponse create(BookRequest request) {
        if (repository.existsByIsbn(request.isbn())) throw new DuplicateIsbnException(request.isbn());
        validateCopies(request);
        return BookResponse.from(repository.save(new Book(request.isbn(), request.title(), request.author(),
                request.publisher(), request.publishedYear(), request.category(), request.totalCopies(), request.availableCopies())));
    }

    @Transactional(readOnly = true)
    public Page<BookResponse> findAll(String query, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new IllegalArgumentException("page must be non-negative and size must be between 1 and 100");
        var pageable = PageRequest.of(page, size, Sort.by("title").ascending());
        Page<Book> books = query == null || query.isBlank() ? repository.findAll(pageable)
                : repository.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(query.trim(), query.trim(), pageable);
        return books.map(BookResponse::from);
    }

    @Transactional(readOnly = true)
    public BookResponse findById(UUID id) { return BookResponse.from(getBook(id)); }

    public BookResponse update(UUID id, BookRequest request) {
        Book book = getBook(id);
        if (repository.existsByIsbnAndIdNot(request.isbn(), id)) throw new DuplicateIsbnException(request.isbn());
        validateCopies(request);
        int borrowedCopies = book.getTotalCopies() - book.getAvailableCopies();
        if (request.totalCopies() < borrowedCopies
                || request.availableCopies() != request.totalCopies() - borrowedCopies) {
            throw new IllegalArgumentException("copy updates must preserve the number of currently borrowed copies");
        }
        book.update(request.isbn(), request.title(), request.author(), request.publisher(), request.publishedYear(),
                request.category(), request.totalCopies(), request.availableCopies());
        return BookResponse.from(repository.save(book));
    }

    public void delete(UUID id) {
        Book book = getBook(id);
        if (book.getAvailableCopies() != book.getTotalCopies()) {
            throw new IllegalArgumentException("Book cannot be deleted while copies are borrowed");
        }
        repository.delete(book);
    }

    public void reserveCopy(UUID id) {
        if (repository.reserveCopy(id) == 0) {
            if (repository.existsById(id)) throw new OutOfStockException(id);
            throw new BookNotFoundException(id);
        }
    }

    public void releaseCopy(UUID id) {
        if (repository.releaseCopy(id) == 0) {
            if (repository.existsById(id)) throw new IllegalArgumentException("availableCopies cannot exceed totalCopies");
            throw new BookNotFoundException(id);
        }
    }

    private Book getBook(UUID id) { return repository.findById(id).orElseThrow(() -> new BookNotFoundException(id)); }

    private void validateCopies(BookRequest request) {
        if (request.availableCopies() > request.totalCopies())
            throw new IllegalArgumentException("availableCopies cannot exceed totalCopies");
    }
}
