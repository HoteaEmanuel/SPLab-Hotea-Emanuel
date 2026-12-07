package com.example.spacemission.state;

import com.example.spacemission.model.PhaseStatus;

public final class ActiveState implements PhaseState {

    public static final ActiveState INSTANCE = new ActiveState();

    private ActiveState() {
    }

    @Override
    public PhaseStatus status() {
        return PhaseStatus.ACTIVE;
    }

    @Override
    public PhaseState start() {
        throw new IllegalPhaseTransitionException(status(), "start");
    }

    @Override
    public PhaseState complete() {
        return CompletedState.INSTANCE;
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
