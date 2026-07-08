package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Raw envelope shape returned by {@code GET /v1/jobs/{id}} before unwrapping. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class JobStatusEnvelope {
    public JobStatus job;

    public JobStatusEnvelope() {
    }
}
