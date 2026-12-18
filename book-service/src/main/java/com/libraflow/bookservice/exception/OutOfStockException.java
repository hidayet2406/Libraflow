package com.libraflow.bookservice.exception;

import java.util.UUID;

public class OutOfStockException extends RuntimeException {
    public OutOfStockException(UUID id) { super("No copies are currently available for book " + id); }
}
