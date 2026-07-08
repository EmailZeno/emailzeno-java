package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class UsageDailyQuota {
    public Integer limit;
    public Integer used;
    public Integer remaining;

    public UsageDailyQuota() {
    }
}
