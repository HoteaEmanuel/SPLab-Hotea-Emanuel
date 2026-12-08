package com.example.spacemission.dto;

import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.visitor.MissionSummary;
import com.example.spacemission.visitor.Resource;
import com.example.spacemission.visitor.Totals;

public record SummaryResponse(
        Totals totals,
        boolean feasible,
        Long fuelExceededAtManeuverId,
        Long deltaVExceededAtManeuverId) {

    public static SummaryResponse from(Mission mission, MissionSummary summary) {
        return new SummaryResponse(
                summary.totalsFor(mission),
                summary.isFeasible(),
                summary.exceededAt(Resource.FUEL).map(Maneuver::getId).orElse(null),
                summary.exceededAt(Resource.DELTA_V).map(Maneuver::getId).orElse(null));
    }
}
