package com.emailzeno.model;

import java.util.List;
import java.util.Map;

/**
 * Input for {@code autoresponders().pushJob(jobId, request)}. Not
 * deserialized from the server — the client builds the JSON body from these
 * accessors directly.
 */
public final class AutoresponderPushRequest {
    private final Object connectionId;
    private final Object listId;
    private Map<String, Object> filters;
    private List<String> tags;

    public AutoresponderPushRequest(Object connectionId, Object listId) {
        if (connectionId == null) {
            throw new IllegalArgumentException("connectionId is required");
        }
        if (listId == null) {
            throw new IllegalArgumentException("listId is required");
        }
        this.connectionId = connectionId;
        this.listId = listId;
    }

    public AutoresponderPushRequest filters(Map<String, Object> filters) {
        this.filters = filters;
        return this;
    }

    public AutoresponderPushRequest tags(List<String> tags) {
        this.tags = tags;
        return this;
    }

    public Object getConnectionId() {
        return connectionId;
    }

    public Object getListId() {
        return listId;
    }

    public Map<String, Object> getFilters() {
        return filters;
    }

    public List<String> getTags() {
        return tags;
    }
}
