package com.example.spacemission.state;

import com.example.spacemission.model.PhaseStatus;

public class IllegalPhaseTransitionException extends RuntimeException {

    private final PhaseStatus status;

    public IllegalPhaseTransitionException(PhaseStatus status, String action) {
        super("Cannot " + action + " a phase that is " + status);
        this.status = status;
    }

    public PhaseStatus getStatus() {
        return status;
    }
}
