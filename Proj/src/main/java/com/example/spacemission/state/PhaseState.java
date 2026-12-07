package com.example.spacemission.state;

import com.example.spacemission.model.PhaseStatus;

public interface PhaseState {

    PhaseStatus status();

    PhaseState start();

    PhaseState complete();

    PhaseState reset();

    boolean canEdit();
}
