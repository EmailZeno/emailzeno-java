package com.emailzeno.errors;

/** Raised on HTTP 402 — account lacks credits for the request. */
public class InsufficientCreditsException extends EmailZenoException {

    private static final long serialVersionUID = 1L;

    private final Double required;
    private final Double balance;

    public InsufficientCreditsException(String message, String code, String rawBody, Double required, Double balance) {
        super(message, 402, code, rawBody, null);
        this.required = required;
        this.balance = balance;
    }

    public Double getRequired() {
        return required;
    }

    public Double getBalance() {
        return balance;
    }
}
