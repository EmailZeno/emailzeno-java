package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class UsagePlan {
    public String name;
    public String code;
    public String billingPeriod;

    public UsagePlan() {
    }
}
