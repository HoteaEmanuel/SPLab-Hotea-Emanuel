package com.example.spacemission.validation;

public abstract class ValidationHandler {

    private ValidationHandler next;

    public ValidationHandler then(ValidationHandler next) {
        this.next = next;
        return next;
    }

    public void handle(ValidationRequest request) {
        check(request);
        if (next != null) {
            next.handle(request);
        }
    }

    protected abstract void check(ValidationRequest request);

    protected void fail(String message) {
        throw new ValidationException(getClass().getSimpleName(), message);
    }
}
