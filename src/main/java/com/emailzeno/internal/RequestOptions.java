package com.emailzeno.internal;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Describes a single HTTP request: method, path, query, optional JSON body,
 * a per-request timeout override, whether it may be auto-retried, and the
 * expected response shape. See CONTRACT §5 — {@code retryable} MUST be false
 * for credit-mutating / non-idempotent POSTs (verify, verifyBulk,
 * autoresponders.pushJob).
 */
public final class RequestOptions {
    private final String method;
    private final String path;
    private final Map<String, String> query = new LinkedHashMap<>();
    private String jsonBody;
    private Long timeoutMs;
    private boolean retryable = true;
    private boolean textResponse = false;

    public RequestOptions(String method, String path) {
        this.method = method;
        this.path = path;
    }

    public RequestOptions query(String key, Object value) {
        if (value != null) {
            query.put(key, String.valueOf(value));
        }
        return this;
    }

    public RequestOptions jsonBody(String jsonBody) {
        this.jsonBody = jsonBody;
        return this;
    }

    public RequestOptions timeoutMs(Long timeoutMs) {
        this.timeoutMs = timeoutMs;
        return this;
    }

    public RequestOptions retryable(boolean retryable) {
        this.retryable = retryable;
        return this;
    }

    /** Use for the CSV export endpoint — the response body is plain text, not JSON. */
    public RequestOptions textResponse(boolean textResponse) {
        this.textResponse = textResponse;
        return this;
    }

    public String getMethod() {
        return method;
    }

    public String getPath() {
        return path;
    }

    public Map<String, String> getQuery() {
        return query;
    }

    public String getJsonBody() {
        return jsonBody;
    }

    public Long getTimeoutMs() {
        return timeoutMs;
    }

    public boolean isRetryable() {
        return retryable;
    }

    public boolean isTextResponse() {
        return textResponse;
    }
}
