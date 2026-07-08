package com.emailzeno;

/**
 * Options for {@link EmailZenoClient#waitForJob}. {@code timeoutMs} is
 * mandatory (has a sane default) — never "poll until completed" without a
 * bound, since a failed job never reaches {@code completed} (CONTRACT §6).
 */
public final class WaitForJobOptions {
    private Long pollIntervalMs;
    private Long timeoutMs;

    public WaitForJobOptions pollIntervalMs(long pollIntervalMs) {
        this.pollIntervalMs = pollIntervalMs;
        return this;
    }

    public WaitForJobOptions timeoutMs(long timeoutMs) {
        this.timeoutMs = timeoutMs;
        return this;
    }

    public Long getPollIntervalMs() {
        return pollIntervalMs;
    }

    public Long getTimeoutMs() {
        return timeoutMs;
    }
}
