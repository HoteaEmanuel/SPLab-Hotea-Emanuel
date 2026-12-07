package com.example.spacemission.validation;

import com.example.spacemission.model.ManeuverItem;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;

import java.util.Optional;

public final class ValidationRequest {

    private final Mission mission;
    private final Phase newPhase;
    private final ManeuverItem newItem;

    private ValidationRequest(Mission mission, Phase newPhase, ManeuverItem newItem) {
        this.mission = mission;
        this.newPhase = newPhase;
        this.newItem = newItem;
    }

    public static ValidationRequest addPhase(Mission mission, Phase phase) {
        return new ValidationRequest(mission, phase, null);
    }

    public static ValidationRequest addItem(Mission mission, ManeuverItem item) {
        return new ValidationRequest(mission, null, item);
    }

    public Mission mission() {
        return mission;
    }

    public Optional<Phase> newPhase() {
        return Optional.ofNullable(newPhase);
    }

    public Optional<ManeuverItem> newItem() {
        return Optional.ofNullable(newItem);
    }
}
