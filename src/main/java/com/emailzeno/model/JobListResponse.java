package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

/** Paginated list of jobs from {@code listJobs}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class JobListResponse {
    public List<JobStatus> data = new ArrayList<>();
    public PaginationMeta meta;

    public JobListResponse() {
    }
}
