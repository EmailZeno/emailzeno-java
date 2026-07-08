package com.emailzeno.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * One entry in {@link VerifyResult#signals} — always an array element, never
 * a flat object. {@code key} in {@code syntax|disposable|role_based|mx|
 * free_mailbox|mailbox|catch_all}; {@code kind} in {@code ok|warn|fail}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class VerifySignal {
    public String key;
    public String label;
    public String kind;
    public String detail;

    public VerifySignal() {
    }
}
