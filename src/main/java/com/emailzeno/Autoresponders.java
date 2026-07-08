package com.emailzeno;

import com.emailzeno.errors.EmailZenoException;
import com.emailzeno.internal.HttpTransport;
import com.emailzeno.internal.Json;
import com.emailzeno.internal.RequestOptions;
import com.emailzeno.model.AutoresponderConnection;
import com.emailzeno.model.AutoresponderList;
import com.emailzeno.model.AutoresponderPush;
import com.emailzeno.model.AutoresponderPushRequest;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Namespace for permission-gated autoresponder integration endpoints
 * (requires {@code autoresponders.view} / {@code autoresponders.push} on the
 * API key, and an OAuth-connected ESP). CONTRACT §2.
 */
public final class Autoresponders {
    private final HttpTransport transport;
    private final ObjectMapper mapper;

    Autoresponders(HttpTransport transport, ObjectMapper mapper) {
        this.transport = transport;
        this.mapper = mapper;
    }

    public List<AutoresponderConnection> listConnections() {
        RequestOptions options = new RequestOptions("GET", "/v1/autoresponders/connections").retryable(true);
        return transport.request(
                options, mapper.getTypeFactory().constructCollectionType(List.class, AutoresponderConnection.class));
    }

    public List<AutoresponderList> listLists(Object connectionId) {
        if (connectionId == null) {
            throw new EmailZenoException("connectionId is required");
        }
        RequestOptions options = new RequestOptions(
                        "GET", "/v1/autoresponders/connections/" + encode(connectionId) + "/lists")
                .retryable(true);
        return transport.request(
                options, mapper.getTypeFactory().constructCollectionType(List.class, AutoresponderList.class));
    }

    /** Never auto-retried — retrying would duplicate ESP writes (CONTRACT §5). */
    public AutoresponderPush pushJob(Object jobId, AutoresponderPushRequest request) {
        if (jobId == null) {
            throw new EmailZenoException("jobId is required");
        }
        if (request == null) {
            throw new EmailZenoException("request is required");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("connection_id", request.getConnectionId());
        body.put("list_id", request.getListId());
        if (request.getFilters() != null) {
            body.put("filters", request.getFilters());
        }
        if (request.getTags() != null) {
            body.put("tags", request.getTags());
        }
        RequestOptions options = new RequestOptions("POST", "/v1/autoresponders/jobs/" + encode(jobId) + "/push")
                .retryable(false)
                .jsonBody(Json.writeValueAsString(mapper, body));
        return transport.request(options, mapper.getTypeFactory().constructType(AutoresponderPush.class));
    }

    public AutoresponderPush getPush(Object id) {
        if (id == null) {
            throw new EmailZenoException("id is required");
        }
        RequestOptions options =
                new RequestOptions("GET", "/v1/autoresponders/pushes/" + encode(id)).retryable(true);
        return transport.request(options, mapper.getTypeFactory().constructType(AutoresponderPush.class));
    }

    private static String encode(Object value) {
        return URLEncoder.encode(String.valueOf(value), StandardCharsets.UTF_8);
    }
}
