package com.libraflow.borrowingservice.exception;

public class BookUnavailableException extends RuntimeException {
    public BookUnavailableException(String message) { super(message); }
}
