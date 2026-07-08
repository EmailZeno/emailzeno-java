package com.emailzeno.errors;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Raised on HTTP 422 — request failed server-side validation. */
public class ValidationException extends EmailZenoException {

    private static final long serialVersionUID = 1L;

    private final Map<String, List<String>> errors;

    public ValidationException(String message, String code, String rawBody, Map<String, List<String>> errors) {
        super(message, 422, code, rawBody, null);
        this.errors = errors != null ? errors : Collections.emptyMap();
    }

    /** Field name -> validation messages, parsed from the 422 body's {@code errors} object. */
    public Map<String, List<String>> getErrors() {
        return errors;
    }
}
