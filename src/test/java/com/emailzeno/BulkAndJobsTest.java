package com.emailzeno;

import com.emailzeno.errors.EmailZenoException;
import com.emailzeno.errors.ServiceUnavailableException;
import com.emailzeno.model.VerifyBulkResponse;
import com.emailzeno.testutil.StubHttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BulkAndJobsTest {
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
    void submitsLiveJobHandle() {
        server.enqueue(new StubHttpServer.StubResponse(
                202,
                "{\"job_id\":42,\"id\":\"42\",\"email_count\":2,\"status\":\"queued\","
                        + "\"message\":\"queued\",\"credits_used\":2}"));

        VerifyBulkResponse response = client(0).verifyBulk(Arrays.asList("a@example.com", "b@example.com"));

        assertEquals(Integer.valueOf(42), response.jobId);
        assertFalse(response.isTestModeResult());
    }

    @Test
    void toleratesInlinedTestModeShape() {
        server.enqueue(new StubHttpServer.StubResponse(
                200,
                "{\"status\":\"completed\",\"email_count\":1,\"test_mode\":true,\"results\":["
                        + "{\"email\":\"a@example.com\",\"status\":\"valid\",\"state\":\"deliverable\",\"flags\":[]}]}"));

        VerifyBulkResponse response = client(0).verifyBulk(Collections.singletonList("a@example.com"));

        assertTrue(response.isTestModeResult());
        assertNull(response.jobId);
        assertEquals(1, response.results.size());
        assertTrue(response.results.get(0).isValid());
    }

    @Test
    void splitsCsvStringBeforeSending() {
        server.enqueue(new StubHttpServer.StubResponse(
                202, "{\"job_id\":1,\"id\":\"1\",\"email_count\":2,\"status\":\"queued\"}"));

        client(0).verifyBulk("a@example.com\nb@example.com");

        String body = server.recordedRequests().get(0).body;
        assertTrue(body.contains("a@example.com"));
        assertTrue(body.contains("b@example.com"));
        assertFalse(body.contains("a@example.com\\nb@example.com"));
    }

    @Test
    void rejectsEmptyEmailList() {
        EmailZenoClient c = client(0);
        assertThrows(EmailZenoException.class, () -> c.verifyBulk(Collections.emptyList()));
        assertTrue(server.recordedRequests().isEmpty());
    }

    @Test
    void doesNotRetryVerifyBulkOn503() {
        server.enqueue(new StubHttpServer.StubResponse(503, "{\"message\":\"down\"}"));

        EmailZenoClient c = client(3);
        assertThrows(ServiceUnavailableException.class, () -> c.verifyBulk(Collections.singletonList("a@example.com")));
        assertEquals(1, server.recordedRequests().size());
    }

    @Test
    void getJobResultsDecoratesRows() {
        server.enqueue(new StubHttpServer.StubResponse(
                200,
                "{\"data\":[{\"email\":\"a@example.com\",\"status\":\"valid\",\"state\":\"deliverable\",\"flags\":[]}],"
                        + "\"meta\":{\"current_page\":1,\"per_page\":50,\"total\":1,\"last_page\":1}}"));

        var response = client(0).getJobResults(42);

        assertEquals(1, response.data.size());
        assertTrue(response.data.get(0).isValid());
        assertEquals(1, response.meta.currentPage);
    }
}
