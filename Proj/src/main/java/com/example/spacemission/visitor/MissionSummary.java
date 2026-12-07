package com.example.spacemission.visitor;

import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.MissionComponent;

import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

public final class MissionSummary {

    private final Map<MissionComponent, Totals> totals;
    private final Map<Resource, Maneuver> firstExceeded;

    MissionSummary(Map<MissionComponent, Totals> totals, Map<Resource, Maneuver> firstExceeded) {
        IdentityHashMap<MissionComponent, Totals> copy = new IdentityHashMap<>(totals);
        this.totals = Collections.unmodifiableMap(copy);
        this.firstExceeded = Collections.unmodifiableMap(new EnumMap<>(firstExceeded));
    }

    public Totals totalsFor(MissionComponent node) {
        Totals found = totals.get(node);
        if (found == null) {
            throw new IllegalArgumentException("No totals for node: " + node.getName());
        }
        return found;
    }

    public Optional<Maneuver> exceededAt(Resource resource) {
        return Optional.ofNullable(firstExceeded.get(resource));
    }

    public boolean isFeasible() {
        return firstExceeded.isEmpty();
    }
}
