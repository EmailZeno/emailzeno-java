package com.emailzeno.errors;

/** Raised on HTTP 403 — the API key lacks a required permission. */
public class PermissionException extends EmailZenoException {

    private static final long serialVersionUID = 1L;

    public PermissionException(String message, String code, String rawBody) {
        super(message, 403, code, rawBody, null);
    }
}
