package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class PaginationMeta {
    public Integer currentPage;
    public Integer perPage;
    public Integer total;
    public Integer lastPage;

    public PaginationMeta() {
    }
}
