package com.example.spacemission.simulation;

import com.example.spacemission.command.NodeNotFoundException;
import com.example.spacemission.model.PhaseStatus;
import com.example.spacemission.simulation.SimulationEvent.BudgetExceeded;
import com.example.spacemission.simulation.SimulationEvent.Effect;
import com.example.spacemission.simulation.SimulationEvent.Incident;
import com.example.spacemission.simulation.SimulationEvent.ManeuverCompleted;
import com.example.spacemission.simulation.SimulationEvent.ManeuverStarted;
import com.example.spacemission.simulation.SimulationEvent.MissionAborted;
import com.example.spacemission.simulation.SimulationEvent.MissionCompleted;
import com.example.spacemission.simulation.SimulationEvent.MissionStarted;
import com.example.spacemission.simulation.SimulationEvent.Navigated;
import com.example.spacemission.simulation.SimulationEvent.PhaseCompleted;
import com.example.spacemission.simulation.SimulationEvent.PhaseStarted;
import com.example.spacemission.visitor.Resource;
import com.example.spacemission.visitor.Totals;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class SimulationRun {

    private record LoggedIncident(int stepIndex, Incident incident) {
    }

    private final SimulationPlan plan;
    private final MissionEventHub hub;
    private final IncidentSource incidentSource;
    private final List<LoggedIncident> incidentLog = new ArrayList<>();
    private int cursor = -1;
    private int furthest = -1;
    private boolean completed;
    private RunMode mode = RunMode.IDLE;

    public SimulationRun(SimulationPlan plan, MissionEventHub hub) {
        this(plan, hub, IncidentSource.NONE);
    }

    public SimulationRun(SimulationPlan plan, MissionEventHub hub, IncidentSource incidentSource) {
        this.plan = plan;
        this.hub = hub;
        this.incidentSource = incidentSource;
    }

    public synchronized SimulationState state() {
        return snapshot(cursor);
    }

    public synchronized SimulationState step() {
        requireSteps();
        return snapshot(advance());
    }

    public synchronized SimulationState play() {
        requireSteps();
        if (!ended()) {
            mode = RunMode.PLAYING;
        }
        return snapshot(cursor);
    }

    public synchronized SimulationState pause() {
        requireSteps();
        if (mode == RunMode.PLAYING) {
            mode = RunMode.PAUSED;
        }
        return snapshot(cursor);
    }

    public synchronized SimulationState tick() {
        requireSteps();
        if (mode != RunMode.PLAYING) {
            return snapshot(cursor);
        }
        int from = advance();
        if (mode == RunMode.PAUSED) {
            mode = RunMode.PLAYING;
        }
        return snapshot(from);
    }

    private int advance() {
        int from = cursor;
        if (ended()) {
            return from;
        }
        if (cursor + 1 < plan.size()) {
            moveForward();
        } else {
            finish();
        }
        return from;
    }

    public synchronized SimulationState back() {
        requireSteps();
        if (cursor <= 0) {
            return snapshot(cursor);
        }
        return goTo(cursor - 1);
    }

    public synchronized SimulationState goTo(int index) {
        requireSteps();
        plan.step(index);
        int from = cursor;
        if (index == from || (index > from && mode == RunMode.ABORTED)) {
            if (mode == RunMode.FINISHED) {
                mode = RunMode.PAUSED;
            }
            return snapshot(from);
        }
        if (index > cursor) {
            while (cursor < index && mode != RunMode.ABORTED) {
                moveForward();
            }
        } else {
            cursor = index;
            mode = RunMode.PAUSED;
        }
        hub.publish(new Navigated(from, cursor, plan.path(Math.max(from, 0), cursor)));
        return snapshot(from);
    }

    public SimulationState goToManeuver(long maneuverId) {
        int index = plan.indexOfManeuver(maneuverId)
                .orElseThrow(() -> new NodeNotFoundException("Maneuver", maneuverId));
        return goTo(index);
    }

    public synchronized SimulationState inject(IncidentSeverity severity, String message, Effect effect) {
        requireSteps();
        if (cursor < 0 || ended()) {
            throw new SimulationStateException("Incidents can only be injected while the mission is under way");
        }
        List<Resource> before = exceededAt(cursor);
        Incident incident = new Incident("manual-" + (incidentLog.size() + 1), severity, message,
                plan.step(cursor).maneuverId(), effect);
        incidentLog.add(new LoggedIncident(cursor, incident));
        hub.publish(incident);
        publishNewlyExceeded(before, cursor);
        if (severity == IncidentSeverity.CRITICAL) {
            mode = RunMode.ABORTED;
            hub.publish(new MissionAborted(plan.missionId(), message));
        }
        return snapshot(cursor);
    }

    private void publishNewlyExceeded(List<Resource> before, int index) {
        long maneuverId = plan.step(index).maneuverId();
        for (Resource resource : exceededAt(index)) {
            if (!before.contains(resource)) {
                hub.publish(new BudgetExceeded(maneuverId, resource));
            }
        }
    }

    private boolean ended() {
        return mode == RunMode.FINISHED || mode == RunMode.ABORTED;
    }

    private Optional<Incident> criticalIncidentAt(int index) {
        return incidentLog.stream()
                .filter(logged -> logged.stepIndex() == index)
                .map(LoggedIncident::incident)
                .filter(incident -> incident.severity() == IncidentSeverity.CRITICAL)
                .findFirst();
    }

    private void moveForward() {
        int from = cursor;
        int to = cursor + 1;
        SimulationStep next = plan.step(to);
        boolean newPhase = from < 0 || plan.step(from).phaseId() != next.phaseId();
        boolean firstVisit = to > furthest;

        if (from >= 0) {
            hub.publish(new ManeuverCompleted(plan.step(from).maneuverId()));
        }
        if (firstVisit) {
            if (from < 0) {
                hub.publish(new MissionStarted(plan.missionId()));
            }
            if (newPhase) {
                if (from >= 0) {
                    hub.publish(new PhaseCompleted(plan.step(from).phaseId()));
                }
                hub.publish(new PhaseStarted(next.phaseId()));
            }
        }
        hub.publish(new ManeuverStarted(next.maneuverId()));
        if (firstVisit) {
            incidentSource.roll(next).ifPresent(incident -> {
                incidentLog.add(new LoggedIncident(to, incident));
                hub.publish(incident);
            });
        }
        publishNewlyExceeded(from < 0 ? List.of() : exceededAt(from), to);

        cursor = to;
        furthest = Math.max(furthest, to);
        Optional<Incident> failure = criticalIncidentAt(to);
        mode = failure.isPresent() ? RunMode.ABORTED : RunMode.PAUSED;
        if (firstVisit) {
            failure.ifPresent(incident ->
                    hub.publish(new MissionAborted(plan.missionId(), incident.message())));
        }
    }

    private void finish() {
        SimulationStep last = plan.step(cursor);
        hub.publish(new ManeuverCompleted(last.maneuverId()));
        if (!completed) {
            hub.publish(new PhaseCompleted(last.phaseId()));
            hub.publish(new MissionCompleted(plan.missionId()));
            completed = true;
        }
        mode = RunMode.FINISHED;
    }

    private void requireSteps() {
        if (plan.size() == 0) {
            throw new SimulationStateException("The mission has no maneuvers to simulate");
        }
    }

    private Totals usedAt(int index) {
        Totals used = plan.step(index).cumulative();
        for (LoggedIncident logged : incidentLog) {
            if (logged.stepIndex() <= index) {
                Effect effect = logged.incident().effect();
                used = used.plus(new Totals(effect.fuelLossKg(), effect.deltaVLossMps(), 0));
            }
        }
        return used;
    }

    private List<Incident> incidentsUpTo(int index) {
        return incidentLog.stream()
                .filter(logged -> logged.stepIndex() <= index)
                .map(LoggedIncident::incident)
                .toList();
    }

    private List<Resource> exceededAt(int index) {
        Totals used = usedAt(index);
        List<Resource> exceeded = new ArrayList<>();
        if (used.fuelKg() > plan.fuelCapacityKg()) {
            exceeded.add(Resource.FUEL);
        }
        if (used.deltaVMps() > plan.deltaVBudgetMps()) {
            exceeded.add(Resource.DELTA_V);
        }
        return exceeded;
    }

    private SimulationState snapshot(int from) {
        if (cursor < 0) {
            return new SimulationState(mode, cursor, from, null, null, List.of(),
                    plan.fuelCapacityKg(), 0, 0, List.of(), List.of(), phaseStatuses());
        }
        SimulationStep current = plan.step(cursor);
        Totals used = usedAt(cursor);
        List<Long> path = plan.path(Math.max(from, 0), cursor);
        return new SimulationState(mode, cursor, from, current.phaseId(), current.maneuverId(), path,
                plan.fuelCapacityKg() - used.fuelKg(), used.deltaVMps(), used.durationHours(),
                exceededAt(cursor), incidentsUpTo(cursor), phaseStatuses());
    }

    private Map<Long, PhaseStatus> phaseStatuses() {
        Map<Long, PhaseStatus> statuses = new LinkedHashMap<>();
        Long currentPhase = cursor < 0 ? null : plan.step(cursor).phaseId();
        boolean passedCurrent = false;
        for (SimulationStep step : plan.steps()) {
            long phaseId = step.phaseId();
            if (statuses.containsKey(phaseId)) {
                continue;
            }
            if (mode == RunMode.FINISHED) {
                statuses.put(phaseId, PhaseStatus.COMPLETED);
            } else if (currentPhase == null) {
                statuses.put(phaseId, PhaseStatus.PLANNED);
            } else if (phaseId == currentPhase) {
                statuses.put(phaseId, PhaseStatus.ACTIVE);
                passedCurrent = true;
            } else {
                statuses.put(phaseId, passedCurrent ? PhaseStatus.PLANNED : PhaseStatus.COMPLETED);
            }
        }
        return statuses;
    }
}
