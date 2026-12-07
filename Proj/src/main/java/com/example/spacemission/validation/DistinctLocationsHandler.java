package com.example.spacemission.validation;

public class DistinctLocationsHandler extends ValidationHandler {

    @Override
    protected void check(ValidationRequest request) {
        request.newPhase().ifPresent(phase -> {
            if (phase.getFromLocation() == phase.getToLocation()) {
                fail("A phase must go somewhere: from and to are both " + phase.getFromLocation());
            }
        });
    }
}
