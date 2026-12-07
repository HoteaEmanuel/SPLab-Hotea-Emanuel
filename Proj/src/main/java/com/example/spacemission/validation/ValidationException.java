package com.example.spacemission.validation;

public class ValidationException extends RuntimeException {

    private final String rule;

    public ValidationException(String rule, String message) {
        super(message);
        this.rule = rule;
    }

    public String getRule() {
        return rule;
    }
}
