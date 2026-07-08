package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** {@code ping()} response. Does not consume credits. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class PingResult {
    public Boolean ok;
    public String accountEmail;
    public String accountName;
    public Integer creditsBalance;
    public String apiKeyLabel;
    public Boolean apiKeyIsPublic;

    public PingResult() {
    }
}
