package com.emailzeno;

/** Optional filters/pagination for {@link EmailZenoClient#listJobs(ListJobsParams)}. */
public final class ListJobsParams {
    private String status;
    private String since;
    private Integer page;
    private Integer perPage;

    public ListJobsParams status(String status) {
        this.status = status;
        return this;
    }

    public ListJobsParams since(String since) {
        this.since = since;
        return this;
    }

    public ListJobsParams page(int page) {
        this.page = page;
        return this;
    }

    public ListJobsParams perPage(int perPage) {
        this.perPage = perPage;
        return this;
    }

    public String getStatus() {
        return status;
    }

    public String getSince() {
        return since;
    }

    public Integer getPage() {
        return page;
    }

    public Integer getPerPage() {
        return perPage;
    }
}
