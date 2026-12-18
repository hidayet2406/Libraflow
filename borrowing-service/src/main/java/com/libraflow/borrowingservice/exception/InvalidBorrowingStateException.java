package com.libraflow.borrowingservice.exception;

public class InvalidBorrowingStateException extends RuntimeException {
    public InvalidBorrowingStateException(String message) { super(message); }
}
