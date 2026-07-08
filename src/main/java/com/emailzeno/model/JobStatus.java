package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Map;

/**
 * {@code getJob(id)} result — the server envelopes as {@code { "job": {...} } };
 * {@link com.emailzeno.EmailZenoClient#getJob} unwraps this so callers
 * receive the inner object directly. Canonical status vocabulary:
 * {@code queued|pending|processing|completed|failed|cancelled}; treat any
 * other value as unknown. Non-terminal: {@code queued, pending, processing}.
 * Terminal: {@code completed, failed, cancelled}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class JobStatus {
    /** Number or string, depending on the API response. */
    public Object id;
    public String status;
    public Integer totalEmails;
    public Integer processedEmails;
    public Double progressPct;
    public Map<String, Object> summary;
    public String queuedAt;
    public String startedAt;
    public String completedAt;
    public Double durationSeconds;
    public Integer creditsConsumed;
    public String errorMessage;
    public String createdAt;
    public Object fileUpload;

    public JobStatus() {
    }
}
