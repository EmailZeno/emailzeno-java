package com.emailzeno.errors;

/** Raised on HTTP 503/504 — engine/SMTP unavailable, or an upstream timeout. */
public class ServiceUnavailableException extends EmailZenoException {

    private static final long serialVersionUID = 1L;

    public ServiceUnavailableException(String message, int status, String code, String rawBody) {
        super(message, status, code, rawBody, null);
    }
}
