package com.example.spacemission.simulation;

import com.example.spacemission.command.NodeNotFoundException;
import com.example.spacemission.model.PhaseStatus;
import com.example.spacemission.simulation.SimulationEvent.BudgetExceeded;
import com.example.spacemission.simulation.SimulationEvent.ManeuverCompleted;
import com.example.spacemission.simulation.SimulationEvent.ManeuverStarted;
import com.example.spacemission.simulation.SimulationEvent.MissionCompleted;
import com.example.spacemission.simulation.SimulationEvent.Navigated;
import com.example.spacemission.simulation.SimulationEvent.PhaseCompleted;
import com.example.spacemission.simulation.SimulationEvent.PhaseStarted;
import com.example.spacemission.visitor.Resource;
import com.example.spacemission.visitor.Totals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimulationRunTest {

    private static final long MISSION_ID = 99;

    private final MissionEventHub hub = new MissionEventHub();
    private final List<SimulationEvent> events = new ArrayList<>();
    private SimulationRun run;

    private static double[] row(double phaseId, double maneuverId, double fuel, double deltaV) {
        return new double[]{phaseId, maneuverId, fuel, deltaV};
    }

    private static SimulationPlan plan(double[]... rows) {
        List<SimulationStep> steps = new ArrayList<>();
        Totals running = Totals.ZERO;
        for (double[] row : rows) {
            Totals own = new Totals(row[2], row[3], 1);
            running = running.plus(own);
            steps.add(new SimulationStep(steps.size(), (long) row[0], (long) row[1], own, running));
        }
        return new SimulationPlan(MISSION_ID, 1000, 5000, steps);
    }

    @BeforeEach
    void setUp() {
        run = new SimulationRun(plan(
                row(1, 10, 300, 2000),
                row(1, 11, 300, 2000),
                row(2, 20, 300, 500),
                row(2, 21, 200, 400),
                row(3, 30, 10, 300)), hub);
        hub.subscribe(events::add);
    }

    private void stepTo(int index) {
        for (int i = 0; i <= index; i++) {
            run.step();
        }
    }

    private List<EventType> types() {
        return events.stream().map(SimulationEvent::type).toList();
    }

    @Test
    void aNewRunIsIdleWithFullFuelAndAllPhasesPlanned() {
        SimulationState state = run.state();

        assertThat(state.mode()).isEqualTo(RunMode.IDLE);
        assertThat(state.cursor()).isEqualTo(-1);
        assertThat(state.phaseId()).isNull();
        assertThat(state.maneuverId()).isNull();
        assertThat(state.path()).isEmpty();
        assertThat(state.fuelRemainingKg()).isEqualTo(1000);
        assertThat(state.deltaVUsedMps()).isZero();
        assertThat(state.exceeded()).isEmpty();
        assertThat(state.phaseStatus()).isEqualTo(Map.of(
                1L, PhaseStatus.PLANNED, 2L, PhaseStatus.PLANNED, 3L, PhaseStatus.PLANNED));
        assertThat(events).isEmpty();
    }

    @Test
    void theFirstStepStartsTheMissionTheFirstPhaseAndTheFirstManeuver() {
        SimulationState state = run.step();

        assertThat(types()).containsExactly(
                EventType.MISSION_STARTED, EventType.PHASE_STARTED, EventType.MANEUVER_STARTED);
        assertThat(events.get(1)).isEqualTo(new PhaseStarted(1));
        assertThat(events.get(2)).isEqualTo(new ManeuverStarted(10));
        assertThat(state.mode()).isEqualTo(RunMode.PAUSED);
        assertThat(state.cursor()).isZero();
        assertThat(state.previousCursor()).isEqualTo(-1);
        assertThat(state.phaseId()).isEqualTo(1L);
        assertThat(state.maneuverId()).isEqualTo(10L);
        assertThat(state.path()).containsExactly(10L);
        assertThat(state.fuelRemainingKg()).isEqualTo(700);
        assertThat(state.deltaVUsedMps()).isEqualTo(2000);
        assertThat(state.elapsedHours()).isEqualTo(1);
        assertThat(state.phaseStatus()).isEqualTo(Map.of(
                1L, PhaseStatus.ACTIVE, 2L, PhaseStatus.PLANNED, 3L, PhaseStatus.PLANNED));
    }

    @Test
    void stepWithinAPhaseCompletesOneManeuverAndStartsTheNext() {
        stepTo(0);
        events.clear();

        run.step();

        assertThat(events).containsExactly(new ManeuverCompleted(10), new ManeuverStarted(11));
    }

    @Test
    void crossingIntoANewPhaseCompletesTheOldOneAndStartsTheNew() {
        stepTo(1);
        events.clear();

        SimulationState state = run.step();

        assertThat(events).containsExactly(
                new ManeuverCompleted(11), new PhaseCompleted(1), new PhaseStarted(2), new ManeuverStarted(20));
        assertThat(state.phaseStatus()).isEqualTo(Map.of(
                1L, PhaseStatus.COMPLETED, 2L, PhaseStatus.ACTIVE, 3L, PhaseStatus.PLANNED));
    }

    @Test
    void eachBudgetIsReportedOnceAtTheManeuverThatFirstPassesIt() {
        stepTo(2);
        events.clear();

        SimulationState fuelOver = run.step();
        assertThat(events).contains(new BudgetExceeded(21, Resource.FUEL));
        assertThat(fuelOver.exceeded()).containsExactly(Resource.FUEL);
        events.clear();

        SimulationState bothOver = run.step();
        assertThat(events).contains(new BudgetExceeded(30, Resource.DELTA_V));
        assertThat(events).doesNotContain(new BudgetExceeded(30, Resource.FUEL));
        assertThat(bothOver.exceeded()).containsExactly(Resource.FUEL, Resource.DELTA_V);
    }

    @Test
    void stepsPastTheLastManeuverFinishTheMission() {
        stepTo(4);
        events.clear();

        SimulationState state = run.step();

        assertThat(events).containsExactly(
                new ManeuverCompleted(30), new PhaseCompleted(3), new MissionCompleted(MISSION_ID));
        assertThat(state.mode()).isEqualTo(RunMode.FINISHED);
        assertThat(state.cursor()).isEqualTo(4);
        assertThat(state.phaseStatus()).isEqualTo(Map.of(
                1L, PhaseStatus.COMPLETED, 2L, PhaseStatus.COMPLETED, 3L, PhaseStatus.COMPLETED));

        events.clear();
        SimulationState again = run.step();
        assertThat(events).isEmpty();
        assertThat(again.cursor()).isEqualTo(4);
        assertThat(again.mode()).isEqualTo(RunMode.FINISHED);
    }

    @Test
    void goingBackMovesTheCursorPublishesNavigationAndClearsPassedBudgets() {
        stepTo(3);
        events.clear();

        SimulationState state = run.back();

        assertThat(events).containsExactly(new Navigated(3, 2, List.of(21L, 20L)));
        assertThat(state.cursor()).isEqualTo(2);
        assertThat(state.previousCursor()).isEqualTo(3);
        assertThat(state.path()).containsExactly(21L, 20L);
        assertThat(state.exceeded()).isEmpty();
        assertThat(state.fuelRemainingKg()).isEqualTo(100);
        assertThat(state.mode()).isEqualTo(RunMode.PAUSED);
    }

    @Test
    void backDoesNothingBeforeTheStartOrAtTheFirstManeuver() {
        run.back();
        assertThat(run.state().cursor()).isEqualTo(-1);

        stepTo(0);
        events.clear();
        SimulationState state = run.back();

        assertThat(state.cursor()).isZero();
        assertThat(events).isEmpty();
    }

    @Test
    void lifecycleEventsAreNotRepeatedWhenRevisitingAPartOfTheRun() {
        stepTo(2);
        run.back();
        events.clear();

        run.step();

        assertThat(events).containsExactly(new ManeuverCompleted(11), new ManeuverStarted(20));
    }

    @Test
    void theMissionCompletesOnlyOnceEvenIfYouGoBackAndFinishAgain() {
        stepTo(4);
        run.step();
        run.back();
        run.step();
        events.clear();

        SimulationState state = run.step();

        assertThat(events).containsExactly(new ManeuverCompleted(30));
        assertThat(state.mode()).isEqualTo(RunMode.FINISHED);
    }

    @Test
    void jumpingForwardPlaysTheSkippedStepsThenReportsTheTravelledPath() {
        SimulationState state = run.goTo(2);

        assertThat(types()).containsExactly(
                EventType.MISSION_STARTED, EventType.PHASE_STARTED, EventType.MANEUVER_STARTED,
                EventType.MANEUVER_COMPLETED, EventType.MANEUVER_STARTED,
                EventType.MANEUVER_COMPLETED, EventType.PHASE_COMPLETED, EventType.PHASE_STARTED,
                EventType.MANEUVER_STARTED, EventType.NAVIGATED);
        assertThat(events.get(events.size() - 1)).isEqualTo(new Navigated(-1, 2, List.of(10L, 11L, 20L)));
        assertThat(state.cursor()).isEqualTo(2);
        assertThat(state.previousCursor()).isEqualTo(-1);
        assertThat(state.path()).containsExactly(10L, 11L, 20L);
    }

    @Test
    void jumpingBackReportsTheReversedPathAndUpdatesTheDisplayedStatuses() {
        run.goTo(4);
        events.clear();

        SimulationState state = run.goTo(1);

        assertThat(events).containsExactly(new Navigated(4, 1, List.of(30L, 21L, 20L, 11L)));
        assertThat(state.cursor()).isEqualTo(1);
        assertThat(state.path()).containsExactly(30L, 21L, 20L, 11L);
        assertThat(state.phaseStatus()).isEqualTo(Map.of(
                1L, PhaseStatus.ACTIVE, 2L, PhaseStatus.PLANNED, 3L, PhaseStatus.PLANNED));
    }

    @Test
    void jumpingToTheCurrentStepChangesNothingExceptReopeningAFinishedRun() {
        stepTo(1);
        events.clear();
        run.goTo(1);
        assertThat(events).isEmpty();

        stepTo(3);
        run.step();
        run.step();
        assertThat(run.state().mode()).isEqualTo(RunMode.FINISHED);

        SimulationState reopened = run.goTo(4);

        assertThat(reopened.mode()).isEqualTo(RunMode.PAUSED);
        assertThat(reopened.cursor()).isEqualTo(4);
    }

    @Test
    void aStepOutsideThePlanIsRejectedAndNothingMoves() {
        stepTo(1);
        events.clear();

        assertThatThrownBy(() -> run.goTo(5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> run.goTo(-1)).isInstanceOf(IllegalArgumentException.class);

        assertThat(run.state().cursor()).isEqualTo(1);
        assertThat(events).isEmpty();
    }
    @Test
    void playMarksTheRunAsPlayingWithoutMovingIt() {
        SimulationState state = run.play();

        assertThat(state.mode()).isEqualTo(RunMode.PLAYING);
        assertThat(state.cursor()).isEqualTo(-1);
        assertThat(events).isEmpty();
    }

    @Test
    void aTickMovesOneStepAndStaysPlaying() {
        run.play();

        SimulationState first = run.tick();
        SimulationState second = run.tick();

        assertThat(first.cursor()).isZero();
        assertThat(second.cursor()).isEqualTo(1);
        assertThat(second.previousCursor()).isZero();
        assertThat(second.mode()).isEqualTo(RunMode.PLAYING);
        assertThat(types()).startsWith(EventType.MISSION_STARTED, EventType.PHASE_STARTED);
    }

    @Test
    void aTickDoesNothingUnlessThePlaying() {
        SimulationState idle = run.tick();
        assertThat(idle.cursor()).isEqualTo(-1);

        run.play();
        run.tick();
        run.pause();
        events.clear();
        SimulationState paused = run.tick();

        assertThat(paused.cursor()).isZero();
        assertThat(paused.mode()).isEqualTo(RunMode.PAUSED);
        assertThat(events).isEmpty();
    }

    @Test
    void theLastTickFinishesTheRunAndStopsPlaying() {
        run.play();
        for (int i = 0; i < 5; i++) {
            run.tick();
        }
        assertThat(run.state().mode()).isEqualTo(RunMode.PLAYING);

        SimulationState state = run.tick();

        assertThat(state.mode()).isEqualTo(RunMode.FINISHED);
        assertThat(types()).endsWith(EventType.MISSION_COMPLETED);
        assertThat(run.play().mode()).isEqualTo(RunMode.FINISHED);
    }

    @Test
    void aManualMoveWhilePlayingPausesTheRun() {
        run.play();
        run.tick();

        assertThat(run.step().mode()).isEqualTo(RunMode.PAUSED);
        assertThat(run.tick().cursor()).isEqualTo(1);

        run.play();
        assertThat(run.back().mode()).isEqualTo(RunMode.PAUSED);

        run.play();
        assertThat(run.goTo(3).mode()).isEqualTo(RunMode.PAUSED);
    }

    @Test
    void pauseOnlyAffectsAPlayingRun() {
        assertThat(run.pause().mode()).isEqualTo(RunMode.IDLE);

        run.play();
        assertThat(run.pause().mode()).isEqualTo(RunMode.PAUSED);
        assertThat(run.pause().mode()).isEqualTo(RunMode.PAUSED);
    }

    @Test
    void aFinishedRunCanBePlayedAgainAfterGoingBack() {
        run.goTo(4);
        run.step();
        run.goTo(3);

        assertThat(run.play().mode()).isEqualTo(RunMode.PLAYING);
        assertThat(run.tick().cursor()).isEqualTo(4);
    }

    @Test
    void goingToAManeuverByIdLandsOnItsStepLikeGoingToTheIndex() {
        SimulationState state = run.goToManeuver(20);

        assertThat(state.cursor()).isEqualTo(2);
        assertThat(state.maneuverId()).isEqualTo(20);
        assertThat(state.phaseId()).isEqualTo(2);
        assertThat(types()).contains(EventType.MISSION_STARTED, EventType.NAVIGATED);
    }

    @Test
    void aManeuverThatIsNotInThePlanIsNotFoundAndNothingMoves() {
        stepTo(1);
        int eventsBefore = events.size();

        assertThatThrownBy(() -> run.goToManeuver(999))
                .isInstanceOf(NodeNotFoundException.class)
                .hasMessage("Maneuver not found: 999");

        assertThat(run.state().cursor()).isEqualTo(1);
        assertThat(events).hasSize(eventsBefore);
    }

    @Test
    void aMissionWithoutManeuversCannotBeRun() {
        SimulationRun empty = new SimulationRun(plan(), hub);

        assertThat(empty.state().mode()).isEqualTo(RunMode.IDLE);
        assertThat(empty.state().phaseStatus()).isEmpty();
        assertThatThrownBy(empty::step).isInstanceOf(SimulationStateException.class)
                .hasMessage("The mission has no maneuvers to simulate");
        assertThatThrownBy(empty::back).isInstanceOf(SimulationStateException.class);
        assertThatThrownBy(() -> empty.goTo(0)).isInstanceOf(SimulationStateException.class);
    }
}
