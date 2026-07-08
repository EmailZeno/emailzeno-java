package com.emailzeno;

import com.emailzeno.errors.EmailZenoException;
import com.emailzeno.model.JobStatus;
import com.emailzeno.testutil.StubHttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaitForJobTest {
    private StubHttpServer server;

    @BeforeEach
    void setUp() {
        server = new StubHttpServer();
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private EmailZenoClient client() {
        return EmailZenoClient.builder("ec_test_EXAMPLE")
                .baseUrl(server.baseUrl())
                .allowInsecure(true)
                .build();
    }

    @Test
    void resolvesWhenJobReachesCompleted() {
        server.enqueue(new StubHttpServer.StubResponse(200, "{\"job\":{\"id\":1,\"status\":\"processing\"}}"));
        server.enqueue(new StubHttpServer.StubResponse(200, "{\"job\":{\"id\":1,\"status\":\"processing\"}}"));
        server.enqueue(new StubHttpServer.StubResponse(200, "{\"job\":{\"id\":1,\"status\":\"completed\"}}"));

        JobStatus job = client().waitForJob(1, new WaitForJobOptions().pollIntervalMs(5).timeoutMs(5000));

        assertEquals("completed", job.status);
        assertEquals(3, server.recordedRequests().size());
    }

    @Test
    void throwsWhenJobFails() {
        server.enqueue(new StubHttpServer.StubResponse(
                200, "{\"job\":{\"id\":1,\"status\":\"failed\",\"error_message\":\"boom\"}}"));

        EmailZenoClient c = client();
        EmailZenoException ex = assertThrows(
                EmailZenoException.class,
                () -> c.waitForJob(1, new WaitForJobOptions().pollIntervalMs(5).timeoutMs(5000)));
        assertTrue(ex.getMessage().contains("failed"));
    }

    @Test
    void throwsWhenJobCancelled() {
        server.enqueue(new StubHttpServer.StubResponse(200, "{\"job\":{\"id\":1,\"status\":\"cancelled\"}}"));

        EmailZenoClient c = client();
        EmailZenoException ex = assertThrows(
                EmailZenoException.class,
                () -> c.waitForJob(1, new WaitForJobOptions().pollIntervalMs(5).timeoutMs(5000)));
        assertTrue(ex.getMessage().contains("cancelled"));
    }

    @Test
    void honorsTimeoutInsteadOfPollingForever() {
        for (int i = 0; i < 20; i++) {
            server.enqueue(new StubHttpServer.StubResponse(200, "{\"job\":{\"id\":1,\"status\":\"processing\"}}"));
        }

        EmailZenoClient c = client();
        EmailZenoException ex = assertThrows(
                EmailZenoException.class,
                () -> c.waitForJob(1, new WaitForJobOptions().pollIntervalMs(10).timeoutMs(35)));
        assertTrue(ex.getMessage().contains("Timed out"));
        // Bounded poll count: never an infinite loop for a job stuck non-terminal.
        assertTrue(server.recordedRequests().size() < 10);
    }
}
