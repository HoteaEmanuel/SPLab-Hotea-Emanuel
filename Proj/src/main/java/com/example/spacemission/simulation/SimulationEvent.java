package com.example.spacemission.simulation;

import com.example.spacemission.visitor.Resource;

import java.util.List;

public sealed interface SimulationEvent {

    EventType type();

    record MissionStarted(long missionId) implements SimulationEvent {
        public EventType type() {
            return EventType.MISSION_STARTED;
        }
    }

    record PhaseStarted(long phaseId) implements SimulationEvent {
        public EventType type() {
            return EventType.PHASE_STARTED;
        }
    }

    record ManeuverStarted(long maneuverId) implements SimulationEvent {
        public EventType type() {
            return EventType.MANEUVER_STARTED;
        }
    }

    record Progress(long maneuverId, double progress, double fuelRemainingKg,
                    double deltaVUsedMps, double elapsedHours) implements SimulationEvent {
        public EventType type() {
            return EventType.PROGRESS;
        }
    }

    record ManeuverCompleted(long maneuverId) implements SimulationEvent {
        public EventType type() {
            return EventType.MANEUVER_COMPLETED;
        }
    }

    record PhaseCompleted(long phaseId) implements SimulationEvent {
        public EventType type() {
            return EventType.PHASE_COMPLETED;
        }
    }

    record MissionCompleted(long missionId) implements SimulationEvent {
        public EventType type() {
            return EventType.MISSION_COMPLETED;
        }
    }

    record BudgetExceeded(long maneuverId, Resource resource) implements SimulationEvent {
        public EventType type() {
            return EventType.BUDGET_EXCEEDED;
        }
    }

    record MissionAborted(long missionId, String reason) implements SimulationEvent {
        public EventType type() {
            return EventType.MISSION_ABORTED;
        }
    }

    record Effect(double fuelLossKg, double deltaVLossMps) {
        public static final Effect NONE = new Effect(0, 0);
    }

    record Incident(String id, IncidentSeverity severity, String message, Long maneuverId,
                    Effect effect) implements SimulationEvent {
        public EventType type() {
            return EventType.INCIDENT;
        }
    }

    record PlanChanged(long missionId) implements SimulationEvent {
        public EventType type() {
            return EventType.PLAN_CHANGED;
        }
    }

    record Navigated(int fromIndex, int toIndex, List<Long> path) implements SimulationEvent {
        public EventType type() {
            return EventType.NAVIGATED;
        }
    }
}
