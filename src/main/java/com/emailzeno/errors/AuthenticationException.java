package com.emailzeno.errors;

/** Raised on HTTP 401 — invalid or missing API key. */
public class AuthenticationException extends EmailZenoException {

    private static final long serialVersionUID = 1L;

    public AuthenticationException(String message, String code, String rawBody) {
        super(message, 401, code, rawBody, null);
    }
}
