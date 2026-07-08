package com.emailzeno.errors;

/** Raised on transport/connection failure (e.g. DNS resolution, TCP refused). */
public class ConnectionException extends EmailZenoException {

    private static final long serialVersionUID = 1L;

    public ConnectionException(String message, Throwable cause) {
        super(message, null, null, null, cause);
    }
}
