package com.emailzeno.testutil;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Minimal in-process HTTP stub server for SDK tests — avoids pulling in a
 * mocking library dependency. Responses are consumed in FIFO order; call
 * {@link #enqueue} once per request the test expects to receive.
 */
public final class StubHttpServer implements AutoCloseable {

    /** A canned response to return for the next incoming request. */
    public static final class StubResponse {
        public final int status;
        public final String body;
        public final Map<String, String> headers;

        public StubResponse(int status, String body) {
            this(status, body, Collections.emptyMap());
        }

        public StubResponse(int status, String body, Map<String, String> headers) {
            this.status = status;
            this.body = body;
            this.headers = headers;
        }
    }

    /** A request the stub server received, for test assertions. */
    public static final class RecordedRequest {
        public final String method;
        public final String path;
        public final com.sun.net.httpserver.Headers headers;
        public final String body;

        RecordedRequest(String method, String path, com.sun.net.httpserver.Headers headers, String body) {
            this.method = method;
            this.path = path;
            this.headers = headers;
            this.body = body;
        }
    }

    private final HttpServer server;
    private final Deque<StubResponse> queue = new ArrayDeque<>();
    private final List<RecordedRequest> recorded = new ArrayList<>();

    public StubHttpServer() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to start stub HTTP server", e);
        }
        server.createContext("/", this::handle);
        server.setExecutor(Executors.newSingleThreadExecutor());
        server.start();
    }

    public void enqueue(StubResponse response) {
        synchronized (queue) {
            queue.addLast(response);
        }
    }

    public List<RecordedRequest> recordedRequests() {
        synchronized (recorded) {
            return new ArrayList<>(recorded);
        }
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/";
    }

    private void handle(HttpExchange exchange) throws IOException {
        String requestBody;
        try (var is = exchange.getRequestBody()) {
            requestBody = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
        synchronized (recorded) {
            recorded.add(new RecordedRequest(
                    exchange.getRequestMethod(), exchange.getRequestURI().toString(), exchange.getRequestHeaders(), requestBody));
        }

        StubResponse response;
        synchronized (queue) {
            response = queue.pollFirst();
        }
        if (response == null) {
            response = new StubResponse(500, "{\"message\":\"no stub response queued\"}");
        }

        byte[] bytes = response.body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        for (Map.Entry<String, String> header : response.headers.entrySet()) {
            exchange.getResponseHeaders().add(header.getKey(), header.getValue());
        }
        exchange.sendResponseHeaders(response.status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
