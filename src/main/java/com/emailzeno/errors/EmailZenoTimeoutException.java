package com.emailzeno.errors;

/** Raised when a request exceeds the configured client timeout. */
public class EmailZenoTimeoutException extends EmailZenoException {

    private static final long serialVersionUID = 1L;

    public EmailZenoTimeoutException(String message, Throwable cause) {
        super(message, null, null, null, cause);
    }
}
