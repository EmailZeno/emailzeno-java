package com.emailzeno;

import com.emailzeno.errors.EmailZenoException;
import com.emailzeno.internal.HttpTransport;
import com.emailzeno.internal.Json;
import com.emailzeno.internal.RequestOptions;
import com.emailzeno.model.JobListResponse;
import com.emailzeno.model.JobResultsResponse;
import com.emailzeno.model.JobStatus;
import com.emailzeno.model.JobStatusEnvelope;
import com.emailzeno.model.PingResult;
import com.emailzeno.model.Usage;
import com.emailzeno.model.UsageSeriesPoint;
import com.emailzeno.model.VerifyBulkResponse;
import com.emailzeno.model.VerifyResult;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Official EmailZeno client.
 *
 * <pre>{@code
 * EmailZenoClient client = EmailZenoClient.builder("ec_live_your_api_key").build();
 * VerifyResult result = client.verify("someone@example.com");
 * }</pre>
 *
 * See {@code sdks/CONTRACT.md} for the full method surface and behavioral spec.
 */
public final class EmailZenoClient {

    public static final String DEFAULT_BASE_URL = "https://app.emailzeno.com/api";
    public static final long DEFAULT_TIMEOUT_MS = 15_000;
    public static final long DEFAULT_BULK_TIMEOUT_MS = 60_000;
    public static final int DEFAULT_MAX_RETRIES = 2;

    /** {@code waitForJob} polling defaults (CONTRACT §6 — mandatory timeout, never infinite). */
    private static final long DEFAULT_POLL_INTERVAL_MS = 2_000;

    private static final long DEFAULT_WAIT_TIMEOUT_MS = 300_000;
    private static final Set<String> TERMINAL_STATUSES =
            new HashSet<>(Arrays.asList("completed", "failed", "cancelled"));

    private final HttpTransport transport;
    private final ObjectMapper mapper;
    private final long bulkTimeoutMs;
    private final Autoresponders autoresponders;

    private EmailZenoClient(Builder builder) {
        this.mapper = Json.newMapper();
        this.bulkTimeoutMs = builder.bulkTimeout;
        HttpClient httpClient =
                builder.httpClient != null ? builder.httpClient : HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.transport = new HttpTransport(
                builder.apiKey,
                builder.baseUrl,
                builder.timeout,
                builder.maxRetries,
                builder.userAgent,
                builder.allowInsecure,
                httpClient,
                mapper);
        this.autoresponders = new Autoresponders(transport, mapper);
    }

    public static Builder builder(String apiKey) {
        return new Builder(apiKey);
    }

    /** Namespace for permission-gated autoresponder integration endpoints. */
    public Autoresponders autoresponders() {
        return autoresponders;
    }

    /** Credit-mutating → never auto-retried (CONTRACT §5). */
    public VerifyResult verify(String email) {
        return verify(email, false);
    }

    /** Credit-mutating → never auto-retried (CONTRACT §5). */
    public VerifyResult verify(String email, boolean deepProbe) {
        validateEmail(email);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("email", email);
        body.put("deep_probe", deepProbe);
        RequestOptions options = new RequestOptions("POST", "/v1/verify")
                .retryable(false)
                .jsonBody(Json.writeValueAsString(mapper, body));
        return transport.request(options, mapper.getTypeFactory().constructType(VerifyResult.class));
    }

    /**
     * Submit a bulk verification job for up to 100,000 emails. Credit-mutating
     * → never auto-retried (CONTRACT §5). Returns a job handle in live mode
     * (HTTP 202, no {@code results}), or an inlined completed result in test
     * mode ({@code ec_test_} keys) — use {@link VerifyBulkResponse#isTestModeResult()}
     * to discriminate (CONTRACT §11).
     */
    public VerifyBulkResponse verifyBulk(List<String> emails) {
        return verifyBulk(emails, false);
    }

    public VerifyBulkResponse verifyBulk(List<String> emails, boolean deepProbe) {
        if (emails == null || emails.isEmpty()) {
            throw new EmailZenoException("emails must not be empty");
        }
        if (emails.size() > 100_000) {
            throw new EmailZenoException("emails must not exceed 100000 entries");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("emails", emails);
        body.put("deep_probe", deepProbe);
        RequestOptions options = new RequestOptions("POST", "/v1/verify/bulk")
                .retryable(false)
                .timeoutMs(bulkTimeoutMs)
                .jsonBody(Json.writeValueAsString(mapper, body));
        return transport.request(options, mapper.getTypeFactory().constructType(VerifyBulkResponse.class));
    }

    /**
     * Convenience overload: {@code emails} is a CSV string, split SDK-side
     * before sending — the server rejects a raw string with a 422.
     */
    public VerifyBulkResponse verifyBulk(String emailsCsv) {
        return verifyBulk(csvToEmails(emailsCsv), false);
    }

    public VerifyBulkResponse verifyBulk(String emailsCsv, boolean deepProbe) {
        return verifyBulk(csvToEmails(emailsCsv), deepProbe);
    }

    public JobStatus getJob(Object id) {
        requireId(id);
        RequestOptions options = new RequestOptions("GET", "/v1/jobs/" + encodePathSegment(id)).retryable(true);
        JobStatusEnvelope envelope =
                transport.request(options, mapper.getTypeFactory().constructType(JobStatusEnvelope.class));
        return envelope.job;
    }

    public JobListResponse listJobs() {
        return listJobs(new ListJobsParams());
    }

    public JobListResponse listJobs(ListJobsParams params) {
        RequestOptions options = new RequestOptions("GET", "/v1/jobs").retryable(true);
        options.query("status", params.getStatus());
        options.query("since", params.getSince());
        options.query("page", params.getPage() != null ? params.getPage() : 1);
        options.query("per_page", params.getPerPage() != null ? params.getPerPage() : 20);
        return transport.request(options, mapper.getTypeFactory().constructType(JobListResponse.class));
    }

    public JobResultsResponse getJobResults(Object id) {
        return getJobResults(id, 1, 50);
    }

    public JobResultsResponse getJobResults(Object id, int page, int perPage) {
        requireId(id);
        RequestOptions options = new RequestOptions("GET", "/v1/jobs/" + encodePathSegment(id) + "/results")
                .retryable(true)
                .query("page", page)
                .query("per_page", perPage);
        return transport.request(options, mapper.getTypeFactory().constructType(JobResultsResponse.class));
    }

    /** Returns the raw CSV export body as a string. */
    public String exportJobResults(Object id) {
        requireId(id);
        RequestOptions options = new RequestOptions("GET", "/v1/jobs/" + encodePathSegment(id) + "/results/export")
                .retryable(true)
                .textResponse(true);
        return transport.requestRaw(options);
    }

    public PingResult ping() {
        RequestOptions options = new RequestOptions("GET", "/v1/ping").retryable(true);
        return transport.request(options, mapper.getTypeFactory().constructType(PingResult.class));
    }

    public Usage getUsage() {
        RequestOptions options = new RequestOptions("GET", "/v1/usage").retryable(true);
        return transport.request(options, mapper.getTypeFactory().constructType(Usage.class));
    }

    public List<UsageSeriesPoint> getUsageSeries() {
        return getUsageSeries(30);
    }

    public List<UsageSeriesPoint> getUsageSeries(int days) {
        RequestOptions options = new RequestOptions("GET", "/v1/usage/series").retryable(true).query("days", days);
        return transport.request(
                options, mapper.getTypeFactory().constructCollectionType(List.class, UsageSeriesPoint.class));
    }

    /**
     * Polls {@link #getJob(Object)} until a terminal state. Exits on ANY
     * terminal state ({@code completed}, {@code failed}, {@code cancelled}) —
     * returns on {@code completed}, throws on {@code failed}/{@code cancelled}.
     * Caps total polls via a mandatory {@code timeoutMs} (a failed job never
     * reaches {@code completed}, so this never polls forever).
     */
    public JobStatus waitForJob(Object jobId) {
        return waitForJob(jobId, new WaitForJobOptions());
    }

    public JobStatus waitForJob(Object jobId, WaitForJobOptions options) {
        long pollIntervalMs = options.getPollIntervalMs() != null ? options.getPollIntervalMs() : DEFAULT_POLL_INTERVAL_MS;
        long timeoutMs = options.getTimeoutMs() != null ? options.getTimeoutMs() : DEFAULT_WAIT_TIMEOUT_MS;
        long deadline = System.currentTimeMillis() + timeoutMs;

        while (true) {
            JobStatus job = getJob(jobId);
            String status = job.status;
            if (status != null && TERMINAL_STATUSES.contains(status)) {
                if ("failed".equals(status) || "cancelled".equals(status)) {
                    String suffix = job.errorMessage != null ? ": " + job.errorMessage : "";
                    throw new EmailZenoException("Job " + jobId + " ended with status \"" + status + "\"" + suffix);
                }
                return job;
            }
            if (System.currentTimeMillis() + pollIntervalMs > deadline) {
                throw new EmailZenoException(
                        "Timed out waiting for job " + jobId + " after " + timeoutMs + "ms (last status: " + status + ")");
            }
            sleep(pollIntervalMs);
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new EmailZenoException("waitForJob sleep interrupted", null, null, null, e);
        }
    }

    private static void validateEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new EmailZenoException("email must be a non-empty string");
        }
    }

    private static void requireId(Object id) {
        if (id == null || (id instanceof String && ((String) id).isEmpty())) {
            throw new EmailZenoException("id is required");
        }
    }

    private static String encodePathSegment(Object id) {
        return URLEncoder.encode(String.valueOf(id), StandardCharsets.UTF_8);
    }

    private static List<String> csvToEmails(String csv) {
        List<String> result = new ArrayList<>();
        if (csv == null) {
            return result;
        }
        for (String part : csv.split("\\r?\\n|,")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    /** Builder for {@link EmailZenoClient}. */
    public static final class Builder {
        private final String apiKey;
        private String baseUrl = DEFAULT_BASE_URL;
        private long timeout = DEFAULT_TIMEOUT_MS;
        private long bulkTimeout = DEFAULT_BULK_TIMEOUT_MS;
        private int maxRetries = DEFAULT_MAX_RETRIES;
        private String userAgent;
        private boolean allowInsecure = false;
        private HttpClient httpClient;

        private Builder(String apiKey) {
            if (apiKey == null || apiKey.isEmpty()) {
                throw new EmailZenoException("apiKey is required");
            }
            this.apiKey = apiKey;
        }

        /** Default {@code https://app.emailzeno.com/api}. MUST be https unless {@link #allowInsecure}. */
        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        /** Per-request timeout in milliseconds. Default 15000. */
        public Builder timeout(long timeoutMs) {
            this.timeout = timeoutMs;
            return this;
        }

        /** Timeout in milliseconds for {@code verifyBulk} submits. Default 60000. */
        public Builder bulkTimeout(long bulkTimeoutMs) {
            this.bulkTimeout = bulkTimeoutMs;
            return this;
        }

        /** Max retry attempts for idempotent GETs. Default 2. */
        public Builder maxRetries(int maxRetries) {
            this.maxRetries = maxRetries;
            return this;
        }

        public Builder userAgent(String userAgent) {
            this.userAgent = userAgent;
            return this;
        }

        /** Allow a non-https {@code baseUrl}. Not recommended — the Bearer key would ride an insecure scheme. */
        public Builder allowInsecure(boolean allowInsecure) {
            this.allowInsecure = allowInsecure;
            return this;
        }

        /** Injectable {@link HttpClient}, primarily for testing. */
        public Builder httpClient(HttpClient httpClient) {
            this.httpClient = httpClient;
            return this;
        }

        public EmailZenoClient build() {
            return new EmailZenoClient(this);
        }
    }
}
