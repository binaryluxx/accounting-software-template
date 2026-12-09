package com.accounting.template.exception;

public class UploadFileTooLargeException extends RuntimeException {

    public UploadFileTooLargeException(String message) {
        super(message);
    }
}
