package com.emailzeno.errors;

/**
 * Base exception for all EmailZeno SDK errors. Every API error is thrown,
 * never returned. See {@code sdks/CONTRACT.md} section 4 for the canonical
 * HTTP-status mapping this exception hierarchy implements.
 */
public class EmailZenoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final Integer status;
    private final String code;
    private final String rawBody;

    public EmailZenoException(String message) {
        this(message, null, null, null, null);
    }

    public EmailZenoException(String message, Throwable cause) {
        this(message, null, null, null, cause);
    }

    public EmailZenoException(String message, Integer status, String code, String rawBody, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.code = code;
        this.rawBody = rawBody;
    }

    /** HTTP status code, if this error originated from an API response. */
    public Integer getStatus() {
        return status;
    }

    /** Server-provided error code, if present (e.g. {@code "missing_permission"}). */
    public String getCode() {
        return code;
    }

    /** Raw response body, if present. */
    public String getRawBody() {
        return rawBody;
    }
}
