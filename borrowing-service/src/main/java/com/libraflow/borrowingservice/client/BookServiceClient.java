package com.libraflow.borrowingservice.client;

import com.libraflow.borrowingservice.exception.BookNotFoundException;
import com.libraflow.borrowingservice.exception.BookUnavailableException;
import com.libraflow.borrowingservice.exception.ServiceUnavailableException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class BookServiceClient {
    private final RestClient client;

    public BookServiceClient(@Qualifier("bookServiceRestClient") RestClient client) { this.client = client; }

    public void verifyExists(UUID bookId) {
        try {
            client.get().uri("/api/books/{id}", bookId).retrieve()
                    .onStatus(status -> status.value() == 404,
                            (request, response) -> { throw new BookNotFoundException(bookId); })
                    .toBodilessEntity();
        } catch (BookNotFoundException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException("Book", exception);
        }
    }

    @CircuitBreaker(name = "bookService", fallbackMethod = "bookServiceFallback")
    public void reserve(UUID bookId) {
        try {
            client.post().uri("/internal/books/{id}/reserve", bookId).retrieve()
                    .onStatus(status -> status.value() == 404,
                            (request, response) -> { throw new BookNotFoundException(bookId); })
                    .onStatus(status -> status.value() == 409,
                            (request, response) -> { throw new BookUnavailableException("Book has no available copies: " + bookId); })
                    .toBodilessEntity();
        } catch (BookNotFoundException | BookUnavailableException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException("Book", exception);
        }
    }

    @CircuitBreaker(name = "bookService", fallbackMethod = "bookServiceFallback")
    public void release(UUID bookId) {
        try {
            client.post().uri("/internal/books/{id}/release", bookId).retrieve()
                    .onStatus(status -> status.value() == 404,
                            (request, response) -> { throw new BookNotFoundException(bookId); })
                    .onStatus(status -> status.value() == 409,
                            (request, response) -> { throw new BookUnavailableException("Book inventory cannot be released: " + bookId); })
                    .onStatus(status -> status.is5xxServerError(),
                            (request, response) -> { throw new ServiceUnavailableException("Book", null); })
                    .toBodilessEntity();
        } catch (BookNotFoundException | BookUnavailableException | ServiceUnavailableException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException("Book", exception);
        }
    }

    public void bookServiceFallback(UUID bookId, Throwable cause) {
        if (cause instanceof BookNotFoundException exception) throw exception;
        if (cause instanceof BookUnavailableException exception) throw exception;
        throw new ServiceUnavailableException("Book", cause);
    }
}
