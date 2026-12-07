package com.example.spacemission.state;

import com.example.spacemission.model.PhaseStatus;

public final class PlannedState implements PhaseState {

    public static final PlannedState INSTANCE = new PlannedState();

    private PlannedState() {
    }

    @Override
    public PhaseStatus status() {
        return PhaseStatus.PLANNED;
    }

    @Override
    public PhaseState start() {
        return ActiveState.INSTANCE;
    }

    @Override
    public PhaseState complete() {
        throw new IllegalPhaseTransitionException(status(), "complete");
    }

    @Override
    public PhaseState reset() {
        throw new IllegalPhaseTransitionException(status(), "reset");
    }

    @Override
    public boolean canEdit() {
        return true;
    }
}
