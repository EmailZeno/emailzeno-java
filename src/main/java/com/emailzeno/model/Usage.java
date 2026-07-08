package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** {@code getUsage()} response — credits + plan + daily quota. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Usage {
    public Integer creditsBalance;
    public UsagePlan plan;
    public UsageDailyQuota dailyQuota;

    public Usage() {
    }
}
