package com.example.spacemission.state;

import com.example.spacemission.model.PhaseStatus;

public final class CompletedState implements PhaseState {

    public static final CompletedState INSTANCE = new CompletedState();

    private CompletedState() {
    }

    @Override
    public PhaseStatus status() {
        return PhaseStatus.COMPLETED;
    }

    @Override
    public PhaseState start() {
        throw new IllegalPhaseTransitionException(status(), "start");
    }

    @Override
    public PhaseState complete() {
        throw new IllegalPhaseTransitionException(status(), "complete");
    }

    @Override
    public PhaseState reset() {
        return PlannedState.INSTANCE;
    }

    @Override
    public boolean canEdit() {
        return false;
    }
}
