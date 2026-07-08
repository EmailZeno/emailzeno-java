package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AutoresponderPush {
    /** Number or string, depending on the API response. */
    public Object id;
    public Object jobId;
    public Object connectionId;
    public Object listId;
    public String status;

    public AutoresponderPush() {
    }
}
