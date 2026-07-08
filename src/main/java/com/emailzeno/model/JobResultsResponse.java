package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Paginated list of job result rows from {@code getJobResults} — each row
 * shares the {@link VerifyResult} field vocabulary.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class JobResultsResponse {
    public List<VerifyResult> data = new ArrayList<>();
    public PaginationMeta meta;

    public JobResultsResponse() {
    }
}
