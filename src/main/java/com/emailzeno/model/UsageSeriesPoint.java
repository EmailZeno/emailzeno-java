package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** One daily point from {@code getUsageSeries()}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class UsageSeriesPoint {
    public String date;
    public Integer verifications;
    public Integer pushes;

    public UsageSeriesPoint() {
    }
}
