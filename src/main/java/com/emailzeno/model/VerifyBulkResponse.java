package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Response of {@code verifyBulk} — accommodates either shape CONTRACT §3/§11
 * defines:
 *
 * <ul>
 *   <li><b>Live mode (HTTP 202):</b> a job handle — {@code jobId}, {@code id}
 *       (string alias), {@code emailCount}, {@code status} (hardcoded
 *       {@code "queued"}), {@code message}, {@code creditsUsed}. No {@code results}.</li>
 *   <li><b>Test mode (HTTP 200, {@code ec_test_} keys):</b> an inlined
 *       completed result — {@code status: "completed"}, {@code emailCount},
 *       {@code results}, {@code testMode: true}. No {@code jobId}, not a 202.</li>
 * </ul>
 *
 * Use {@link #isTestModeResult()} to discriminate.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class VerifyBulkResponse {
    public Integer jobId;
    /** String alias of {@link #jobId}; absent in test mode. */
    public String id;
    public Integer emailCount;
    public String status;
    public String message;
    public Integer creditsUsed;
    public Boolean testMode;
    /** Present only in the inlined test-mode shape. */
    public List<VerifyResult> results;

    public VerifyBulkResponse() {
    }

    /** True when this is the inlined test-mode shape ({@code test_mode: true} with inlined {@code results}). */
    public boolean isTestModeResult() {
        return Boolean.TRUE.equals(testMode) && results != null;
    }
}
