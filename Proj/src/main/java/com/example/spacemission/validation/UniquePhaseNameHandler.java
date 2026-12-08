package com.example.spacemission.validation;

public class UniquePhaseNameHandler extends ValidationHandler {

    @Override
    protected void check(ValidationRequest request) {
        request.newPhase().ifPresent(phase -> {
            String name = phase.getName().trim();
            boolean taken = request.mission().getPhases().stream()
                    .filter(existing -> request.replacedPhase().map(replaced -> replaced != existing).orElse(true))
                    .anyMatch(existing -> existing.getName().trim().equalsIgnoreCase(name));
            if (taken) {
                fail("Phase name already used in this mission: " + name);
            }
        });
    }
}
