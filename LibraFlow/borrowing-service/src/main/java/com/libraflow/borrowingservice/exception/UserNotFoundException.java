package com.libraflow.borrowingservice.exception;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String email) { super("User account is not active: " + email); }
}
