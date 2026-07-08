package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Mirrors the single-verify <b>live-mode</b> response — both the v1 core
 * field set and the Emailable-compat aliases, all present in live mode.
 *
 * <p>Test mode ({@code ec_test_} keys) returns only a reduced core set
 * ({@code email, status, flags, smtp_code, smtp_message, mx_host,
 * duration_ms, test_mode, credit_charged, credit_skip_reason}); every field
 * beyond that core is nullable here so a test-mode response deserializes
 * cleanly. See {@code sdks/CONTRACT.md} §3, §11.
 *
 * <p>Fields use Jackson snake_case-to-camelCase mapping configured on the
 * shared {@code ObjectMapper} (e.g. {@code smtpCode} <-> {@code smtp_code}).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class VerifyResult {

    // --- v1 core ---
    public String email;
    /** One of {@code valid|catch_all|role_based|disposable|invalid|no_mx|bad_syntax|unknown|greylisted|deferred}. */
    public String status;
    public List<String> flags = new ArrayList<>();
    public Integer smtpCode;
    public String smtpMessage;
    public String mxHost;
    public Long durationMs;
    public Double qualityScore;
    /** One of {@code excellent|good|risky|poor}. */
    public String qualityBand;
    public String mxProvider;
    public Boolean isFreeMailbox;
    public List<VerifySignal> signals;
    public Integer creditCharged;
    public String creditSkipReason;

    // --- Emailable-compat aliases (additive) ---
    /** One of {@code deliverable|undeliverable|risky|unknown}. */
    public String state;
    public String reason;
    public Double score;
    public Boolean free;
    public Boolean role;
    public Boolean disposable;
    public Boolean acceptAll;
    public Boolean mailboxFull;
    public String smtpProvider;
    public String didYouMean;
    public String domain;
    public String user;
    public String mxRecord;
    public Double duration;

    // --- test-mode discriminator ---
    public Boolean testMode;

    public VerifyResult() {
    }

    /** {@code state == "deliverable"} (CONTRACT §6). */
    public boolean isDeliverable() {
        return "deliverable".equals(state);
    }

    /** {@code state == "risky"} (CONTRACT §6). */
    public boolean isRisky() {
        return "risky".equals(state);
    }

    /** {@code status == "valid"} (CONTRACT §6). */
    public boolean isValid() {
        return "valid".equals(status);
    }
}
