package com.libraflow.bookservice.repository;

import com.libraflow.bookservice.entity.Book;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, UUID> {
    @Query("select coalesce(sum(b.totalCopies), 0) from Book b")
    long sumTotalCopies();

    @Query("select coalesce(sum(b.availableCopies), 0) from Book b")
    long sumAvailableCopies();

    boolean existsByIsbn(String isbn);
    boolean existsByIsbnAndIdNot(String isbn, UUID id);
    Page<Book> findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(String title, String author, Pageable pageable);

    @Modifying
    @Query("update Book b set b.availableCopies = b.availableCopies - 1, b.updatedAt = CURRENT_TIMESTAMP where b.id = :id and b.availableCopies > 0")
    int reserveCopy(@Param("id") UUID id);

    @Modifying
    @Query("update Book b set b.availableCopies = b.availableCopies + 1, b.updatedAt = CURRENT_TIMESTAMP where b.id = :id and b.availableCopies < b.totalCopies")
    int releaseCopy(@Param("id") UUID id);
}
