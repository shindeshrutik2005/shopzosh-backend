package com.zosh.exception;

public class EmailAlreadyExistsException extends UserException {

    private static final long serialVersionUID = 1L;

    public EmailAlreadyExistsException() {
        super("Email is already registered. Please login.");
    }
}
