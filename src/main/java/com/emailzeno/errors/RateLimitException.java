package com.emailzeno.errors;

/** Raised on HTTP 429 — rate limit exceeded. */
public class RateLimitException extends EmailZenoException {

    private static final long serialVersionUID = 1L;

    private final Double retryAfter;

    public RateLimitException(String message, String code, String rawBody, Double retryAfter) {
        super(message, 429, code, rawBody, null);
        this.retryAfter = retryAfter;
    }

    /** Seconds to wait before retrying, parsed from the {@code Retry-After} header, if present. */
    public Double getRetryAfter() {
        return retryAfter;
    }
}
