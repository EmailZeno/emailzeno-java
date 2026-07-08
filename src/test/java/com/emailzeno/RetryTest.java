package com.emailzeno;

import com.emailzeno.errors.EmailZenoException;
import com.emailzeno.model.PingResult;
import com.emailzeno.testutil.StubHttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RetryTest {
    private StubHttpServer server;

    @BeforeEach
    void setUp() {
        server = new StubHttpServer();
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private EmailZenoClient.Builder clientBuilder(int maxRetries) {
        return EmailZenoClient.builder("ec_test_EXAMPLE")
                .baseUrl(server.baseUrl())
                .allowInsecure(true)
                .maxRetries(maxRetries);
    }

    @Test
    void retriesGetOn503ThenSucceeds() {
        server.enqueue(new StubHttpServer.StubResponse(503, "{\"message\":\"down\"}"));
        server.enqueue(new StubHttpServer.StubResponse(200, "{\"ok\":true,\"credits_balance\":10}"));

        EmailZenoClient client = clientBuilder(2).build();
        PingResult result = client.ping();

        assertTrue(result.ok);
        assertEquals(2, server.recordedRequests().size());
    }

    @Test
    void retriesGetOn429AndHonorsRetryAfter() {
        server.enqueue(new StubHttpServer.StubResponse(
                429, "{\"message\":\"slow down\"}", java.util.Collections.singletonMap("Retry-After", "0")));
        server.enqueue(new StubHttpServer.StubResponse(200, "{\"ok\":true}"));

        EmailZenoClient client = clientBuilder(2).build();
        PingResult result = client.ping();

        assertTrue(result.ok);
        assertEquals(2, server.recordedRequests().size());
    }

    @Test
    void neverRetriesOtherFourXx() {
        server.enqueue(new StubHttpServer.StubResponse(404, "{\"message\":\"not found\"}"));

        EmailZenoClient client = clientBuilder(3).build();
        assertThrows(EmailZenoException.class, client::ping);
        assertEquals(1, server.recordedRequests().size());
    }

    @Test
    void exhaustsMaxRetriesThenThrows() {
        server.enqueue(new StubHttpServer.StubResponse(503, "{\"message\":\"down\"}"));
        server.enqueue(new StubHttpServer.StubResponse(503, "{\"message\":\"down\"}"));
        server.enqueue(new StubHttpServer.StubResponse(503, "{\"message\":\"down\"}"));

        EmailZenoClient client = clientBuilder(2).build();
        assertThrows(EmailZenoException.class, client::ping);
        // Initial attempt + 2 retries = 3 total requests.
        assertEquals(3, server.recordedRequests().size());
    }
}
