package com.emailzeno;

import com.emailzeno.errors.AuthenticationException;
import com.emailzeno.errors.EmailZenoException;
import com.emailzeno.errors.InsufficientCreditsException;
import com.emailzeno.errors.PermissionException;
import com.emailzeno.errors.RateLimitException;
import com.emailzeno.errors.ServiceUnavailableException;
import com.emailzeno.errors.ValidationException;
import com.emailzeno.model.VerifyResult;
import com.emailzeno.testutil.StubHttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VerifyTest {
    private StubHttpServer server;

    @BeforeEach
    void setUp() {
        server = new StubHttpServer();
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private EmailZenoClient client(int maxRetries) {
        return EmailZenoClient.builder("ec_test_EXAMPLE")
                .baseUrl(server.baseUrl())
                .allowInsecure(true)
                .maxRetries(maxRetries)
                .build();
    }

    @Test
    void happyPathReturnsResultWithHelpers() {
        server.enqueue(new StubHttpServer.StubResponse(
                200,
                "{\"email\":\"someone@example.com\",\"status\":\"valid\",\"state\":\"deliverable\","
                        + "\"flags\":[],\"credit_charged\":1}"));

        VerifyResult result = client(0).verify("someone@example.com");

        assertEquals("valid", result.status);
        assertTrue(result.isValid());
        assertTrue(result.isDeliverable());
        assertFalse(result.isRisky());

        assertEquals(1, server.recordedRequests().size());
        StubHttpServer.RecordedRequest req = server.recordedRequests().get(0);
        assertEquals("POST", req.method);
        assertTrue(req.path.contains("/v1/verify"));
        assertEquals("Bearer ec_test_EXAMPLE", req.headers.getFirst("Authorization"));
    }

    @Test
    void toleratesReducedTestModeShape() {
        server.enqueue(new StubHttpServer.StubResponse(
                200,
                "{\"email\":\"someone@example.com\",\"status\":\"valid\",\"flags\":[],\"smtp_code\":250,"
                        + "\"smtp_message\":\"OK\",\"mx_host\":\"mx.example.com\",\"duration_ms\":120,"
                        + "\"test_mode\":true,\"credit_charged\":0,\"credit_skip_reason\":\"test_mode\"}"));

        VerifyResult result = client(0).verify("someone@example.com");

        assertEquals(Boolean.TRUE, result.testMode);
        assertNull(result.qualityScore);
        assertNull(result.signals);
        assertNull(result.state);
        assertTrue(result.isValid());
    }

    @Test
    void rejectsEmptyEmailBeforeRequest() {
        EmailZenoClient c = client(0);
        assertThrows(EmailZenoException.class, () -> c.verify(""));
        assertTrue(server.recordedRequests().isEmpty());
    }

    @Test
    void mapsAuthenticationError() {
        server.enqueue(new StubHttpServer.StubResponse(401, "{\"message\":\"invalid key\"}"));
        EmailZenoClient c = client(0);
        assertThrows(AuthenticationException.class, () -> c.verify("someone@example.com"));
    }

    @Test
    void mapsInsufficientCreditsError() {
        server.enqueue(new StubHttpServer.StubResponse(402, "{\"message\":\"no credits\",\"required\":5,\"balance\":0}"));
        EmailZenoClient c = client(0);
        InsufficientCreditsException ex =
                assertThrows(InsufficientCreditsException.class, () -> c.verify("someone@example.com"));
        assertEquals(5.0, ex.getRequired());
        assertEquals(0.0, ex.getBalance());
    }

    @Test
    void mapsPermissionError() {
        server.enqueue(
                new StubHttpServer.StubResponse(403, "{\"message\":\"forbidden\",\"code\":\"missing_permission\"}"));
        EmailZenoClient c = client(0);
        PermissionException ex = assertThrows(PermissionException.class, () -> c.verify("someone@example.com"));
        assertEquals("missing_permission", ex.getCode());
    }

    @Test
    void mapsValidationError() {
        server.enqueue(new StubHttpServer.StubResponse(
                422, "{\"message\":\"invalid\",\"errors\":{\"email\":[\"not a valid email\"]}}"));
        EmailZenoClient c = client(0);
        ValidationException ex = assertThrows(ValidationException.class, () -> c.verify("someone@example.com"));
        assertEquals("not a valid email", ex.getErrors().get("email").get(0));
    }

    @Test
    void mapsRateLimitErrorWithRetryAfter() {
        server.enqueue(new StubHttpServer.StubResponse(
                429, "{\"message\":\"slow down\"}", Collections.singletonMap("Retry-After", "3")));
        EmailZenoClient c = client(0);
        RateLimitException ex = assertThrows(RateLimitException.class, () -> c.verify("someone@example.com"));
        assertEquals(3.0, ex.getRetryAfter());
    }

    @Test
    void doesNotRetryVerifyOn503() {
        server.enqueue(new StubHttpServer.StubResponse(503, "{\"message\":\"engine down\"}"));
        EmailZenoClient c = client(3);
        assertThrows(ServiceUnavailableException.class, () -> c.verify("someone@example.com"));
        assertEquals(1, server.recordedRequests().size());
    }
}
