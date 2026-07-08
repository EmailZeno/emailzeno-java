package com.emailzeno.internal;

import com.emailzeno.errors.AuthenticationException;
import com.emailzeno.errors.ConnectionException;
import com.emailzeno.errors.EmailZenoException;
import com.emailzeno.errors.EmailZenoTimeoutException;
import com.emailzeno.errors.InsufficientCreditsException;
import com.emailzeno.errors.PermissionException;
import com.emailzeno.errors.RateLimitException;
import com.emailzeno.errors.ServiceUnavailableException;
import com.emailzeno.errors.ValidationException;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Low-level HTTP transport: request building, retry policy, and error
 * mapping. See {@code sdks/CONTRACT.md} §4 (error taxonomy) and §5 (retry
 * policy — GET-only, load-bearing, do not relax).
 */
public final class HttpTransport {

    private static final String SDK_VERSION = "0.1.0";
    private static final long DEFAULT_BACKOFF_BASE_MS = 250;

    private final String apiKey;
    private final String baseUrl;
    private final long defaultTimeoutMs;
    private final int maxRetries;
    private final String userAgent;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public HttpTransport(
            String apiKey,
            String baseUrl,
            long defaultTimeoutMs,
            int maxRetries,
            String userAgent,
            boolean allowInsecure,
            HttpClient httpClient,
            ObjectMapper objectMapper) {
        if (apiKey == null || apiKey.isEmpty()) {
            throw new EmailZenoException("apiKey is required");
        }
        if (baseUrl == null || baseUrl.isEmpty()) {
            throw new EmailZenoException("baseUrl is required");
        }
        URI parsed;
        try {
            parsed = new URI(baseUrl);
        } catch (URISyntaxException e) {
            throw new EmailZenoException("Invalid baseUrl: " + baseUrl, null, null, null, e);
        }
        String scheme = parsed.getScheme();
        if (!"https".equalsIgnoreCase(scheme) && !allowInsecure) {
            throw new EmailZenoException(
                    "Refusing to use non-https baseUrl \"" + baseUrl + "\" — call allowInsecure(true) on the "
                            + "builder to override (not recommended, leaks the Bearer key over an insecure scheme).");
        }
        this.apiKey = apiKey;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        this.defaultTimeoutMs = defaultTimeoutMs;
        this.maxRetries = maxRetries;
        this.userAgent = userAgent != null ? userAgent : "emailzeno-java/" + SDK_VERSION;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    /** Sends the request (with retry policy applied) and deserializes the JSON response as {@code T}. */
    public <T> T request(RequestOptions options, JavaType responseType) {
        String raw = requestRaw(options);
        try {
            return objectMapper.readValue(raw, responseType);
        } catch (IOException e) {
            throw new EmailZenoException(
                    "Failed to parse response JSON for " + options.getPath(), null, null, raw, e);
        }
    }

    /** Sends the request (with retry policy applied) and returns the raw response body. */
    public String requestRaw(RequestOptions options) {
        int attempts = options.isRetryable() ? maxRetries + 1 : 1;
        RuntimeException lastError = null;

        for (int attempt = 0; attempt < attempts; attempt++) {
            try {
                return sendOnce(options);
            } catch (RuntimeException error) {
                lastError = error;
                if (!options.isRetryable() || !isRetryable(error) || attempt == attempts - 1) {
                    throw error;
                }
                sleep(computeDelayMs(error, attempt));
            }
        }
        // Unreachable in practice — attempts >= 1 always returns or throws above.
        throw lastError != null ? lastError : new EmailZenoException("Request failed");
    }

    private boolean isRetryable(RuntimeException error) {
        if (error instanceof RateLimitException) {
            return true;
        }
        if (error instanceof ServiceUnavailableException) {
            return true;
        }
        if (error instanceof EmailZenoException) {
            Integer status = ((EmailZenoException) error).getStatus();
            return status != null && status >= 500;
        }
        return false;
    }

    private long computeDelayMs(RuntimeException error, int attempt) {
        if (error instanceof RateLimitException) {
            Double retryAfter = ((RateLimitException) error).getRetryAfter();
            if (retryAfter != null) {
                return Math.max(0, Math.round(retryAfter * 1000));
            }
        }
        return DEFAULT_BACKOFF_BASE_MS * (1L << attempt);
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ConnectionException("Retry sleep interrupted", e);
        }
    }

    private String sendOnce(RequestOptions options) {
        URI uri = buildUri(options.getPath(), options.getQuery());
        long timeoutMs = options.getTimeoutMs() != null ? options.getTimeoutMs() : defaultTimeoutMs;

        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofMillis(timeoutMs))
                .header("Authorization", "Bearer " + apiKey)
                .header("Accept", "application/json")
                .header("User-Agent", userAgent);

        if (options.getJsonBody() != null) {
            builder.header("Content-Type", "application/json");
            builder.method(
                    options.getMethod(),
                    HttpRequest.BodyPublishers.ofString(options.getJsonBody(), StandardCharsets.UTF_8));
        } else {
            builder.method(options.getMethod(), HttpRequest.BodyPublishers.noBody());
        }

        HttpResponse<String> response;
        try {
            response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException e) {
            throw new EmailZenoTimeoutException(
                    "Request to " + options.getPath() + " timed out after " + timeoutMs + "ms", e);
        } catch (IOException e) {
            throw new ConnectionException("Failed to reach " + baseUrl, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ConnectionException("Request interrupted", e);
        }

        int status = response.statusCode();
        String rawBody = response.body();

        if (status >= 200 && status < 300) {
            return rawBody;
        }

        Double retryAfter = parseRetryAfter(response.headers().firstValue("retry-after").orElse(null));
        throw mapErrorResponse(status, rawBody, retryAfter);
    }

    private URI buildUri(String path, Map<String, String> query) {
        String trimmedPath = path.startsWith("/") ? path.substring(1) : path;
        StringBuilder sb = new StringBuilder(baseUrl).append(trimmedPath);
        if (query != null && !query.isEmpty()) {
            sb.append('?');
            boolean first = true;
            for (Map.Entry<String, String> entry : query.entrySet()) {
                if (!first) {
                    sb.append('&');
                }
                first = false;
                sb.append(urlEncode(entry.getKey())).append('=').append(urlEncode(entry.getValue()));
            }
        }
        return URI.create(sb.toString());
    }

    private static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static Double parseRetryAfter(String headerValue) {
        if (headerValue == null || headerValue.isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(headerValue);
        } catch (NumberFormatException ignored) {
            // fall through to HTTP-date parsing
        }
        try {
            ZonedDateTime dateTime = ZonedDateTime.parse(headerValue, DateTimeFormatter.RFC_1123_DATE_TIME);
            long deltaMs = Duration.between(ZonedDateTime.now(), dateTime).toMillis();
            return Math.max(0.0, deltaMs / 1000.0);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    /** Maps an HTTP error response to the appropriate typed {@link EmailZenoException} subclass. */
    private RuntimeException mapErrorResponse(int status, String rawBody, Double retryAfter) {
        JsonNode node = tryParseJson(rawBody);
        String message = node != null && node.hasNonNull("message")
                ? node.get("message").asText()
                : "Request failed with status " + status;
        String code = node != null && node.hasNonNull("code") ? node.get("code").asText() : null;

        switch (status) {
            case 401:
                return new AuthenticationException(message, code, rawBody);
            case 402: {
                Double required = node != null && node.hasNonNull("required") ? node.get("required").asDouble() : null;
                Double balance = node != null && node.hasNonNull("balance") ? node.get("balance").asDouble() : null;
                return new InsufficientCreditsException(message, code, rawBody, required, balance);
            }
            case 403:
                return new PermissionException(message, code, rawBody);
            case 422: {
                Map<String, List<String>> errors = new LinkedHashMap<>();
                if (node != null && node.has("errors") && node.get("errors").isObject()) {
                    node.get("errors").fields().forEachRemaining(entry -> {
                        List<String> values = new ArrayList<>();
                        entry.getValue().forEach(v -> values.add(v.asText()));
                        errors.put(entry.getKey(), values);
                    });
                }
                return new ValidationException(message, code, rawBody, errors);
            }
            case 429:
                return new RateLimitException(message, code, rawBody, retryAfter);
            case 503:
            case 504:
                return new ServiceUnavailableException(message, status, code, rawBody);
            default:
                return new EmailZenoException(message, status, code, rawBody, null);
        }
    }

    private JsonNode tryParseJson(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.readTree(raw);
        } catch (IOException e) {
            return null;
        }
    }
}
