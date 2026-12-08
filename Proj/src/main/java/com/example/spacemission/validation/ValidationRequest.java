package com.example.spacemission.validation;

import com.example.spacemission.model.ManeuverItem;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;

import java.util.Optional;

public final class ValidationRequest {

    private final Mission mission;
    private final Phase newPhase;
    private final ManeuverItem newItem;
    private final Phase replacedPhase;
    private final ManeuverItem replacedItem;

    private ValidationRequest(Mission mission, Phase newPhase, ManeuverItem newItem,
                              Phase replacedPhase, ManeuverItem replacedItem) {
        this.mission = mission;
        this.newPhase = newPhase;
        this.newItem = newItem;
        this.replacedPhase = replacedPhase;
        this.replacedItem = replacedItem;
    }

    public static ValidationRequest addPhase(Mission mission, Phase phase) {
        return new ValidationRequest(mission, phase, null, null, null);
    }

    public static ValidationRequest addItem(Mission mission, ManeuverItem item) {
        return new ValidationRequest(mission, null, item, null, null);
    }

    public static ValidationRequest editPhase(Mission mission, Phase existing, Phase template) {
        return new ValidationRequest(mission, template, null, existing, null);
    }

    public static ValidationRequest editItem(Mission mission, ManeuverItem existing, ManeuverItem template) {
        return new ValidationRequest(mission, null, template, null, existing);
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

    public Optional<Phase> replacedPhase() {
        return Optional.ofNullable(replacedPhase);
    }

    public Optional<ManeuverItem> replacedItem() {
        return Optional.ofNullable(replacedItem);
    }
}
