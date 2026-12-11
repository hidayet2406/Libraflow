package com.libraflow.bookservice.dto;

import com.libraflow.bookservice.entity.Book;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class BookDtos {
    private BookDtos() { }

    public record BookRequest(
            @NotBlank @Pattern(regexp = "(?:\\d{9}[\\dXx]|\\d{13})", message = "ISBN must be ISBN-10 or ISBN-13") String isbn,
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 160) String author,
            @Size(max = 160) String publisher,
            @Min(1) @Max(9999) Integer publishedYear,
            @Size(max = 80) String category,
            @NotNull @PositiveOrZero Integer totalCopies,
            @NotNull @PositiveOrZero Integer availableCopies
    ) { }

    public record BookResponse(UUID id, String isbn, String title, String author, String publisher,
                               Integer publishedYear, String category, int totalCopies, int availableCopies,
                               Instant createdAt, Instant updatedAt) {
        public static BookResponse from(Book book) {
            return new BookResponse(book.getId(), book.getIsbn(), book.getTitle(), book.getAuthor(),
                    book.getPublisher(), book.getPublishedYear(), book.getCategory(), book.getTotalCopies(),
                    book.getAvailableCopies(), book.getCreatedAt(), book.getUpdatedAt());
        }
    }
}
