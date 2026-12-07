package com.example.spacemission.repository;

import com.example.spacemission.command.NodeNotFoundException;
import com.example.spacemission.command.NodeStore;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.ManeuverItem;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import org.springframework.stereotype.Component;

@Component
public class RepositoryNodeStore implements NodeStore {

    private final MissionRepository missions;
    private final PhaseRepository phases;
    private final ManeuverRepository maneuvers;
    private final ManeuverItemRepository items;

    public RepositoryNodeStore(MissionRepository missions, PhaseRepository phases,
                               ManeuverRepository maneuvers, ManeuverItemRepository items) {
        this.missions = missions;
        this.phases = phases;
        this.maneuvers = maneuvers;
        this.items = items;
    }

    @Override
    public Mission mission(long id) {
        return missions.findById(id).orElseThrow(() -> new NodeNotFoundException("Mission", id));
    }

    @Override
    public Phase phase(long id) {
        return phases.findById(id).orElseThrow(() -> new NodeNotFoundException("Phase", id));
    }

    @Override
    public Maneuver maneuver(long id) {
        return maneuvers.findById(id).orElseThrow(() -> new NodeNotFoundException("Maneuver", id));
    }

    @Override
    public ManeuverItem item(long id) {
        return items.findById(id).orElseThrow(() -> new NodeNotFoundException("Item", id));
    }

    @Override
    public void flush() {
        missions.flush();
    }
}
