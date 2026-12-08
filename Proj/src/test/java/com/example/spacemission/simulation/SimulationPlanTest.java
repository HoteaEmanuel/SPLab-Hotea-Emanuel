package com.example.spacemission.simulation;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import com.example.spacemission.repository.MissionRepository;
import com.example.spacemission.visitor.Totals;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(NodeFactory.class)
class SimulationPlanTest {

    @Autowired
    private NodeFactory factory;
    @Autowired
    private MissionRepository missions;

    private Mission mission;
    private Phase launch;
    private Phase transfer;
    private Phase landing;
    private Maneuver ascent;
    private Maneuver circularize;
    private Maneuver tli;

    private Maneuver burn(Phase phase, String name, double fuel, double deltaV, double hours) {
        Maneuver maneuver = factory.addManeuver(phase, name);
        factory.addItem(maneuver, "fuel", Map.of("kg", fuel));
        factory.addItem(maneuver, "delta_v", Map.of("mps", deltaV));
        factory.addItem(maneuver, "duration", Map.of("hours", hours));
        return maneuver;
    }

    @BeforeEach
    void setUp() {
        Mission unsaved = new Mission("Demo", 5000, 20000);
        launch = factory.addPhase(unsaved, "Launch", Location.EARTH, Location.LEO);
        ascent = burn(launch, "Ascent", 1200, 9400, 0.25);
        factory.addItem(ascent, "fuel", Map.of("kg", 300));
        factory.addItem(ascent, "note", Map.of("text", "ignored"));
        circularize = burn(launch, "Circularize", 100, 300, 0.5);
        transfer = factory.addPhase(unsaved, "Transfer", Location.LEO, Location.LLO);
        tli = burn(transfer, "TLI", 800, 3150, 0.1);
        landing = factory.addPhase(unsaved, "Landing", Location.LLO, Location.MOON);
        mission = missions.saveAndFlush(unsaved);
    }

    @Test
    void stepsFollowTheTreeOrderAcrossPhases() {
        SimulationPlan plan = SimulationPlan.of(mission);

        assertThat(plan.size()).isEqualTo(3);
        assertThat(plan.steps()).extracting(SimulationStep::index).containsExactly(0, 1, 2);
        assertThat(plan.steps()).extracting(SimulationStep::maneuverId)
                .containsExactly(ascent.getId(), circularize.getId(), tli.getId());
        assertThat(plan.steps()).extracting(SimulationStep::phaseId)
                .containsExactly(launch.getId(), launch.getId(), transfer.getId());
        assertThat(plan.missionId()).isEqualTo(mission.getId());
        assertThat(plan.fuelCapacityKg()).isEqualTo(5000);
        assertThat(plan.deltaVBudgetMps()).isEqualTo(20000);
    }

    @Test
    void everyStepCarriesItsOwnTotalsAndTheRunningTotal() {
        SimulationPlan plan = SimulationPlan.of(mission);

        assertThat(plan.step(0).own()).isEqualTo(new Totals(1500, 9400, 0.25));
        assertThat(plan.step(0).cumulative()).isEqualTo(new Totals(1500, 9400, 0.25));
        assertThat(plan.step(1).own()).isEqualTo(new Totals(100, 300, 0.5));
        assertThat(plan.step(1).cumulative()).isEqualTo(new Totals(1600, 9700, 0.75));
        assertThat(plan.step(2).own()).isEqualTo(new Totals(800, 3150, 0.1));
        assertThat(plan.step(2).cumulative().fuelKg()).isEqualTo(2400);
        assertThat(plan.step(2).cumulative().deltaVMps()).isEqualTo(12850);
        assertThat(plan.step(2).cumulative().durationHours()).isEqualTo(0.85, Offset.offset(1e-9));
    }

    @Test
    void fuelRemainingIsTheCapacityMinusTheFuelUsedSoFar() {
        SimulationPlan plan = SimulationPlan.of(mission);

        assertThat(plan.fuelRemainingAt(0)).isEqualTo(3500);
        assertThat(plan.fuelRemainingAt(1)).isEqualTo(3400);
        assertThat(plan.fuelRemainingAt(2)).isEqualTo(2600);
    }

    @Test
    void aMissionWithoutManeuversGivesAnEmptyPlan() {
        Mission empty = missions.saveAndFlush(new Mission("Empty", 10, 10));

        assertThat(SimulationPlan.of(empty).size()).isZero();
    }

    @Test
    void phasesAndManeuversAreFoundByIdAndAPhaseWithoutManeuversHasNoStep() {
        SimulationPlan plan = SimulationPlan.of(mission);

        assertThat(plan.firstIndexOfPhase(launch.getId())).hasValue(0);
        assertThat(plan.firstIndexOfPhase(transfer.getId())).hasValue(2);
        assertThat(plan.firstIndexOfPhase(landing.getId())).isEmpty();
        assertThat(plan.firstIndexOfPhase(9999)).isEmpty();
        assertThat(plan.indexOfManeuver(circularize.getId())).hasValue(1);
        assertThat(plan.indexOfManeuver(9999)).isEmpty();
    }

    @Test
    void aPathListsEveryManeuverBetweenTwoStepsInTravelOrderBothEndsIncluded() {
        SimulationPlan plan = SimulationPlan.of(mission);

        assertThat(plan.path(0, 2)).containsExactly(ascent.getId(), circularize.getId(), tli.getId());
        assertThat(plan.path(2, 0)).containsExactly(tli.getId(), circularize.getId(), ascent.getId());
        assertThat(plan.path(2, 1)).containsExactly(tli.getId(), circularize.getId());
        assertThat(plan.path(1, 1)).containsExactly(circularize.getId());
    }

    @Test
    void stepsAndPathsOutsideThePlanAreRejected() {
        SimulationPlan plan = SimulationPlan.of(mission);

        assertThatThrownBy(() -> plan.step(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> plan.step(3)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> plan.path(0, 3)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> plan.fuelRemainingAt(5)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void thePlanIsASnapshotThatLaterEditsToTheMissionDoNotChange() {
        SimulationPlan plan = SimulationPlan.of(mission);

        burn(launch, "Late addition", 10, 10, 1);
        missions.flush();

        assertThat(plan.size()).isEqualTo(3);
        assertThat(SimulationPlan.of(mission).size()).isEqualTo(4);
        assertThatThrownBy(() -> plan.steps().add(plan.step(0)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void aMissionThatWasNeverSavedCannotBePlanned() {
        assertThatThrownBy(() -> SimulationPlan.of(new Mission("Unsaved", 1, 1)))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("saved mission");
    }
}
