package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AutoresponderList {
    /** Number or string, depending on the API response. */
    public Object id;
    public String name;
    public Integer subscriberCount;

    public AutoresponderList() {
    }
}
