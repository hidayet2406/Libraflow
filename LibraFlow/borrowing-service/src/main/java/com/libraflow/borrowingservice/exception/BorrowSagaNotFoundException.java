package com.libraflow.borrowingservice.exception;

import java.util.UUID;

public class BorrowSagaNotFoundException extends RuntimeException {
    public BorrowSagaNotFoundException(UUID id) { super("Borrow request not found: " + id); }
}
