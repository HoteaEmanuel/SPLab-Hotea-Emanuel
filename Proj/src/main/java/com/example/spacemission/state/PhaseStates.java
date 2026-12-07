package com.example.spacemission.state;

import com.example.spacemission.model.PhaseStatus;

public final class PhaseStates {

    private PhaseStates() {
    }

    public static PhaseState of(PhaseStatus status) {
        return switch (status) {
            case PLANNED -> PlannedState.INSTANCE;
            case ACTIVE -> ActiveState.INSTANCE;
            case COMPLETED -> CompletedState.INSTANCE;
        };
    }
}
