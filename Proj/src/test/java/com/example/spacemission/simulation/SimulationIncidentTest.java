package com.example.spacemission.simulation;

import com.example.spacemission.model.PhaseStatus;
import com.example.spacemission.simulation.SimulationEvent.BudgetExceeded;
import com.example.spacemission.simulation.SimulationEvent.Effect;
import com.example.spacemission.simulation.SimulationEvent.Incident;
import com.example.spacemission.simulation.SimulationEvent.ManeuverStarted;
import com.example.spacemission.simulation.SimulationEvent.MissionAborted;
import com.example.spacemission.simulation.SimulationEvent.Navigated;
import com.example.spacemission.visitor.Resource;
import com.example.spacemission.visitor.Totals;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimulationIncidentTest {

    private final MissionEventHub hub = new MissionEventHub();
    private final List<SimulationEvent> events = new ArrayList<>();
    private final List<Integer> rolled = new ArrayList<>();

    private static SimulationPlan plan() {
        double[][] rows = {
                {1, 10, 300, 2000}, {1, 11, 300, 2000}, {2, 20, 300, 500}, {2, 21, 200, 400}, {3, 30, 10, 300}};
        List<SimulationStep> steps = new ArrayList<>();
        Totals running = Totals.ZERO;
        for (double[] row : rows) {
            Totals own = new Totals(row[2], row[3], 1);
            running = running.plus(own);
            steps.add(new SimulationStep(steps.size(), (long) row[0], (long) row[1], own, running));
        }
        return new SimulationPlan(99, 1000, 5000, steps);
    }

    private SimulationRun runWith(Map<Integer, Incident> script) {
        SimulationRun run = new SimulationRun(plan(), hub, step -> {
            rolled.add(step.index());
            return Optional.ofNullable(script.get(step.index()));
        });
        hub.subscribe(events::add);
        return run;
    }

    private static Incident incident(String id, long maneuverId, double fuelLoss, double deltaVLoss) {
        return new Incident(id, IncidentSeverity.WARNING, "Micrometeoroid hit", maneuverId,
                new Effect(fuelLoss, deltaVLoss));
    }

    @Test
    void anIncidentIsPublishedRightAfterTheManeuverItHappensOn() {
        Incident hit = incident("i1", 20, 100, 50);
        SimulationRun run = runWith(Map.of(2, hit));
        run.goTo(1);
        events.clear();

        run.step();

        assertThat(events.get(events.size() - 2)).isEqualTo(new ManeuverStarted(20));
        assertThat(events.get(events.size() - 1)).isEqualTo(hit);
    }

    @Test
    void thePenaltyCountsFromTheStepOfTheIncidentOnwards() {
        Incident hit = incident("i1", 20, 100, 50);
        SimulationRun run = runWith(Map.of(2, hit));

        SimulationState before = run.goTo(1);
        assertThat(before.incidents()).isEmpty();
        assertThat(before.fuelRemainingKg()).isEqualTo(400);
        assertThat(before.deltaVUsedMps()).isEqualTo(4000);

        SimulationState at = run.step();
        assertThat(at.incidents()).containsExactly(hit);
        assertThat(at.fuelRemainingKg()).isEqualTo(0);
        assertThat(at.deltaVUsedMps()).isEqualTo(4550);

        SimulationState after = run.step();
        assertThat(after.incidents()).containsExactly(hit);
        assertThat(after.fuelRemainingKg()).isEqualTo(-200);
        assertThat(after.deltaVUsedMps()).isEqualTo(4950);
    }

    @Test
    void aPenaltyCanPushABudgetOverEarlierThanThePlanAlone() {
        SimulationRun run = runWith(Map.of(2, incident("i1", 20, 150, 0)));
        run.goTo(1);
        events.clear();

        SimulationState state = run.step();

        assertThat(events).contains(new BudgetExceeded(20, Resource.FUEL));
        assertThat(state.exceeded()).containsExactly(Resource.FUEL);
        events.clear();
        run.step();
        assertThat(events).doesNotContain(new BudgetExceeded(21, Resource.FUEL));
    }

    @Test
    void goingBackHidesTheIncidentAndGivesTheFuelBack() {
        Incident hit = incident("i1", 20, 100, 50);
        SimulationRun run = runWith(Map.of(2, hit));
        run.goTo(3);

        SimulationState state = run.goTo(1);

        assertThat(state.incidents()).isEmpty();
        assertThat(state.fuelRemainingKg()).isEqualTo(400);
        assertThat(state.deltaVUsedMps()).isEqualTo(4000);
    }

    @Test
    void revisitingAStepNeitherRollsNorPublishesTheIncidentAgain() {
        Incident hit = incident("i1", 20, 100, 50);
        SimulationRun run = runWith(Map.of(2, hit));
        run.goTo(3);
        run.goTo(0);
        events.clear();

        SimulationState state = run.goTo(3);

        assertThat(events).noneMatch(Incident.class::isInstance);
        assertThat(rolled).containsExactly(0, 1, 2, 3);
        assertThat(state.incidents()).containsExactly(hit);
        assertThat(state.fuelRemainingKg()).isEqualTo(-200);
    }

    @Test
    void aJumpForwardRollsEverySkippedStepInOrder() {
        SimulationRun run = runWith(Map.of(1, incident("i1", 11, 10, 0), 3, incident("i2", 21, 20, 0)));

        SimulationState state = run.goTo(4);

        assertThat(rolled).containsExactly(0, 1, 2, 3, 4);
        assertThat(state.incidents()).extracting(Incident::id).containsExactly("i1", "i2");
        assertThat(state.fuelRemainingKg()).isEqualTo(1000 - 1110 - 30);
    }

    private static Incident engineFailure(long maneuverId) {
        return new Incident("f1", IncidentSeverity.CRITICAL, "Main engine failure", maneuverId, Effect.NONE);
    }

    @Test
    void aCriticalIncidentAbortsTheMissionAndTheAbortIsTheLastEvent() {
        SimulationRun run = runWith(Map.of(2, engineFailure(20)));
        run.goTo(1);
        events.clear();

        SimulationState state = run.step();

        assertThat(events.subList(events.size() - 3, events.size())).containsExactly(
                new ManeuverStarted(20), engineFailure(20), new MissionAborted(99, "Main engine failure"));
        assertThat(state.mode()).isEqualTo(RunMode.ABORTED);
        assertThat(state.cursor()).isEqualTo(2);
        assertThat(state.phaseStatus()).isEqualTo(Map.of(
                1L, PhaseStatus.COMPLETED, 2L, PhaseStatus.ACTIVE, 3L, PhaseStatus.PLANNED));
    }

    @Test
    void anAbortedMissionDoesNotMoveOrPlayAnyMore() {
        SimulationRun run = runWith(Map.of(2, engineFailure(20)));
        run.goTo(2);
        events.clear();

        run.step();
        run.play();
        run.tick();
        SimulationState jumped = run.goTo(4);

        assertThat(events).isEmpty();
        assertThat(jumped.cursor()).isEqualTo(2);
        assertThat(jumped.mode()).isEqualTo(RunMode.ABORTED);
    }

    @Test
    void aTickThatReachesTheFailureStopsThePlayingMode() {
        SimulationRun run = runWith(Map.of(2, engineFailure(20)));
        run.play();

        run.tick();
        run.tick();
        SimulationState state = run.tick();

        assertThat(state.mode()).isEqualTo(RunMode.ABORTED);
        assertThat(run.tick().cursor()).isEqualTo(2);
    }

    @Test
    void aJumpForwardStopsAtTheFailingStep() {
        SimulationRun run = runWith(Map.of(2, engineFailure(20)));

        SimulationState state = run.goTo(4);

        assertThat(state.cursor()).isEqualTo(2);
        assertThat(state.mode()).isEqualTo(RunMode.ABORTED);
        assertThat(rolled).containsExactly(0, 1, 2);
        assertThat(events.get(events.size() - 1)).isEqualTo(new Navigated(-1, 2, List.of(10L, 11L, 20L)));
    }

    @Test
    void goingBackBeforeTheFailureLiftsTheAbortAndGoingForwardHitsItAgainSilently() {
        SimulationRun run = runWith(Map.of(2, engineFailure(20)));
        run.goTo(2);

        SimulationState back = run.back();
        assertThat(back.mode()).isEqualTo(RunMode.PAUSED);
        assertThat(back.cursor()).isEqualTo(1);
        assertThat(back.incidents()).isEmpty();
        events.clear();

        SimulationState again = run.step();

        assertThat(again.mode()).isEqualTo(RunMode.ABORTED);
        assertThat(again.incidents()).containsExactly(engineFailure(20));
        assertThat(events).noneMatch(MissionAborted.class::isInstance);
        assertThat(rolled).containsExactly(0, 1, 2);
    }

    @Test
    void aNonCriticalIncidentDoesNotAbort() {
        SimulationRun run = runWith(Map.of(2, incident("i1", 20, 100, 50)));

        SimulationState state = run.goTo(2);

        assertThat(state.mode()).isEqualTo(RunMode.PAUSED);
        assertThat(events).noneMatch(MissionAborted.class::isInstance);
    }

    @Test
    void anInjectedIncidentHitsTheCurrentStepAndCountsLikeAnyOther() {
        SimulationRun run = runWith(Map.of());
        run.goTo(1);
        events.clear();

        SimulationState state = run.inject(IncidentSeverity.WARNING, "Solar flare", new Effect(50, 0));

        Incident expected = new Incident("manual-1", IncidentSeverity.WARNING, "Solar flare", 11L, new Effect(50, 0));
        assertThat(events).containsExactly(expected);
        assertThat(state.incidents()).containsExactly(expected);
        assertThat(state.fuelRemainingKg()).isEqualTo(350);
        assertThat(state.mode()).isEqualTo(RunMode.PAUSED);
    }

    @Test
    void anInjectedPenaltyCanPushABudgetOver() {
        SimulationRun run = runWith(Map.of());
        run.goTo(2);
        events.clear();

        SimulationState state = run.inject(IncidentSeverity.WARNING, "Fuel leak", new Effect(150, 0));

        assertThat(events).contains(new BudgetExceeded(20, Resource.FUEL));
        assertThat(state.exceeded()).containsExactly(Resource.FUEL);
    }

    @Test
    void anInjectedCriticalIncidentAbortsTheMissionRightAway() {
        SimulationRun run = runWith(Map.of());
        run.goTo(1);
        events.clear();

        SimulationState state = run.inject(IncidentSeverity.CRITICAL, "Engine explosion", Effect.NONE);

        assertThat(events).containsExactly(
                new Incident("manual-1", IncidentSeverity.CRITICAL, "Engine explosion", 11L, Effect.NONE),
                new MissionAborted(99, "Engine explosion"));
        assertThat(state.mode()).isEqualTo(RunMode.ABORTED);
        assertThat(run.step().cursor()).isEqualTo(1);
        assertThat(run.back().mode()).isEqualTo(RunMode.PAUSED);
    }

    @Test
    void anInjectedIncidentStaysInTheLogWhenRevisitingItsStep() {
        SimulationRun run = runWith(Map.of());
        run.goTo(1);
        run.inject(IncidentSeverity.INFO, "Telemetry glitch", Effect.NONE);
        run.goTo(0);
        events.clear();

        SimulationState state = run.goTo(1);

        assertThat(state.incidents()).extracting(Incident::id).containsExactly("manual-1");
        assertThat(events).noneMatch(Incident.class::isInstance);
    }

    @Test
    void injectingDoesNotInterruptPlaying() {
        SimulationRun run = runWith(Map.of());
        run.play();
        run.tick();

        SimulationState state = run.inject(IncidentSeverity.INFO, "Telemetry glitch", Effect.NONE);

        assertThat(state.mode()).isEqualTo(RunMode.PLAYING);
    }

    @Test
    void anIncidentCannotBeInjectedBeforeTheStartOrAfterTheEnd() {
        SimulationRun run = runWith(Map.of(1, engineFailure(11)));

        assertThatThrownBy(() -> run.inject(IncidentSeverity.INFO, "Too early", Effect.NONE))
                .isInstanceOf(SimulationStateException.class);

        run.goTo(1);

        assertThatThrownBy(() -> run.inject(IncidentSeverity.INFO, "Too late", Effect.NONE))
                .isInstanceOf(SimulationStateException.class);
    }

    @Test
    void withoutASourceNothingHappens() {
        SimulationRun run = new SimulationRun(plan(), hub);
        hub.subscribe(events::add);

        SimulationState state = run.goTo(4);

        assertThat(state.incidents()).isEmpty();
        assertThat(events).noneMatch(Incident.class::isInstance);
        assertThat(run.state().fuelRemainingKg()).isEqualTo(1000 - 1110);
    }
}
