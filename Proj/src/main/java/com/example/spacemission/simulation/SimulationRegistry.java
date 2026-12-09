package com.example.spacemission.simulation;

import com.example.spacemission.command.NodeNotFoundException;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import com.example.spacemission.model.PhaseStatus;
import com.example.spacemission.repository.MissionRepository;
import com.example.spacemission.simulation.SimulationEvent.PlanChanged;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;

@Component
public class SimulationRegistry {

    private final MissionRepository missions;
    private final PhaseStatusListener phaseStatusListener;
    private final TransactionTemplate transaction;
    private final ScheduledExecutorService scheduler;
    private final long stepIntervalMillis;
    private final double incidentProbability;
    private final int maxIncidents;
    private final Random seeds = new Random();
    private final Map<Long, MissionEventHub> hubs = new ConcurrentHashMap<>();
    private final Map<Long, MissionSimulation> simulations = new ConcurrentHashMap<>();
    private final Map<Long, IncidentRate> rates = new ConcurrentHashMap<>();

    public SimulationRegistry(MissionRepository missions,
                              PhaseStatusListener phaseStatusListener,
                              TransactionTemplate transaction,
                              ScheduledExecutorService scheduler,
                              @Value("${simulation.step-interval-ms:1500}") long stepIntervalMillis,
                              @Value("${simulation.incident-probability:0.2}") double incidentProbability,
                              @Value("${simulation.max-incidents:3}") int maxIncidents) {
        this.missions = missions;
        this.phaseStatusListener = phaseStatusListener;
        this.transaction = transaction;
        this.scheduler = scheduler;
        this.stepIntervalMillis = stepIntervalMillis;
        this.incidentProbability = incidentProbability;
        this.maxIncidents = maxIncidents;
    }

    public MissionEventHub hub(long missionId) {
        return hubs.computeIfAbsent(missionId, id -> {
            MissionEventHub hub = new MissionEventHub();
            hub.subscribe(phaseStatusListener);
            return hub;
        });
    }

    public MissionSimulation simulation(long missionId) {
        return simulations.computeIfAbsent(missionId, this::create);
    }

    public boolean isUnderWay(long missionId) {
        MissionSimulation simulation = simulations.get(missionId);
        return simulation != null && simulation.run().state().mode() != RunMode.IDLE;
    }

    public IncidentRate incidentRate(long missionId) {
        return rates.getOrDefault(missionId, IncidentRate.NORMAL);
    }

    // Only before a run starts: the random source is fixed when the run is created, so an idle run is dropped
    // and the next one is built with the new rate.
    public void setIncidentRate(long missionId, IncidentRate rate) {
        if (isUnderWay(missionId)) {
            throw new SimulationStateException("Reset the mission before changing the incident rate");
        }
        rates.put(missionId, rate);
        MissionSimulation idle = simulations.remove(missionId);
        if (idle != null) {
            idle.player().pause();
        }
    }

    public void remove(long missionId) {
        rates.remove(missionId);
        MissionSimulation simulation = simulations.remove(missionId);
        if (simulation != null) {
            simulation.player().pause();
        }
        hubs.remove(missionId);
    }

    public void stop(long missionId) {
        MissionSimulation simulation = simulations.remove(missionId);
        if (simulation != null) {
            simulation.player().pause();
        }
        transaction.executeWithoutResult(status -> {
            for (Phase phase : loadMission(missionId).getPhases()) {
                if (phase.getStatus() != PhaseStatus.PLANNED) {
                    phase.reset();
                }
            }
        });
        tellTabs(missionId);
    }

    public void planChanged(long missionId) {
        MissionSimulation simulation = simulations.get(missionId);
        if (simulation != null && simulation.run().state().mode() == RunMode.IDLE) {
            simulations.remove(missionId, simulation);
        }
        tellTabs(missionId);
    }

    private void tellTabs(long missionId) {
        MissionEventHub hub = hubs.get(missionId);
        if (hub != null) {
            hub.publish(new PlanChanged(missionId));
        }
    }

    private Mission loadMission(long missionId) {
        return missions.findById(missionId).orElseThrow(() -> new NodeNotFoundException("Mission", missionId));
    }

    private MissionSimulation create(long missionId) {
        SimulationPlan plan = transaction.execute(status -> SimulationPlan.of(loadMission(missionId)));
        SimulationRun run = new SimulationRun(plan, hub(missionId),
                new RandomIncidents(seeds.nextLong(), incidentRate(missionId).probability(incidentProbability), maxIncidents));
        return new MissionSimulation(run, new SimulationPlayer(run, scheduler, stepIntervalMillis));
    }
}
