package com.example.spacemission.service;

import com.example.spacemission.command.NodeNotFoundException;
import com.example.spacemission.dto.IncidentRequest;
import com.example.spacemission.repository.MissionRepository;
import com.example.spacemission.simulation.IncidentRate;
import com.example.spacemission.simulation.MissionSimulation;
import com.example.spacemission.simulation.SimulationEvent.Effect;
import com.example.spacemission.simulation.SimulationRegistry;
import com.example.spacemission.simulation.SimulationRun;
import com.example.spacemission.simulation.SimulationState;
import com.example.spacemission.simulation.SimulationStateException;
import com.example.spacemission.simulation.SseListener;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

// Not @Transactional on purpose: the registry and the phase listener open their own short transactions.
@Service
public class SimulationService {

    private final SimulationRegistry registry;
    private final MissionRepository missions;

    public SimulationService(SimulationRegistry registry, MissionRepository missions) {
        this.registry = registry;
        this.missions = missions;
    }

    public SimulationState state(long missionId) {
        return run(missionId).state();
    }

    public SimulationState step(long missionId) {
        return run(missionId).step();
    }

    public SimulationState back(long missionId) {
        return run(missionId).back();
    }

    public SimulationState goTo(long missionId, long maneuverId) {
        return run(missionId).goToManeuver(maneuverId);
    }

    public SimulationState play(long missionId) {
        MissionSimulation simulation = registry.simulation(missionId);
        simulation.player().play();
        return simulation.run().state();
    }

    public SimulationState pause(long missionId) {
        MissionSimulation simulation = registry.simulation(missionId);
        simulation.player().pause();
        return simulation.run().state();
    }

    public SimulationState inject(long missionId, IncidentRequest request) {
        Effect effect = new Effect(request.fuelLossKg(), request.deltaVLossMps());
        return run(missionId).inject(request.severity(), request.message(), effect);
    }

    public IncidentRate incidentRate(long missionId) {
        requireMission(missionId);
        return registry.incidentRate(missionId);
    }

    public IncidentRate setIncidentRate(long missionId, IncidentRate rate) {
        requireMission(missionId);
        registry.setIncidentRate(missionId, rate);
        return rate;
    }

    public void stop(long missionId) {
        registry.stop(missionId);
    }

    public SseEmitter events(long missionId) {
        requireMission(missionId);
        if (!registry.isUnderWay(missionId)) {
            throw new SimulationStateException("The mission is not running");
        }
        return SseListener.open(registry.hub(missionId));
    }

    private void requireMission(long missionId) {
        if (!missions.existsById(missionId)) {
            throw new NodeNotFoundException("Mission", missionId);
        }
    }

    private SimulationRun run(long missionId) {
        return registry.simulation(missionId).run();
    }
}
