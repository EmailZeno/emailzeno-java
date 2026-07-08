package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AutoresponderConnection {
    /** Number or string, depending on the API response. */
    public Object id;
    public String provider;
    public String name;
    public String status;

    public AutoresponderConnection() {
    }
}
