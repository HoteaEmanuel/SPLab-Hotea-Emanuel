package com.example.spacemission.dto;

import com.example.spacemission.model.Mission;

public record MissionResponse(long id, String name, double fuelCapacityKg, double deltaVBudgetMps, int phaseCount) {

    public static MissionResponse from(Mission mission) {
        return new MissionResponse(mission.getId(), mission.getName(), mission.getFuelCapacityKg(),
                mission.getDeltaVBudgetMps(), mission.getPhases().size());
    }
}
