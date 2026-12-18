package com.libraflow.borrowingservice.exception;

import java.util.UUID;

public class BorrowingNotFoundException extends RuntimeException {
    public BorrowingNotFoundException(UUID id) { super("Borrowing record not found: " + id); }
}
