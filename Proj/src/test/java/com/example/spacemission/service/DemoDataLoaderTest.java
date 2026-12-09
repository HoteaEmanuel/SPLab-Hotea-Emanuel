package com.example.spacemission.service;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.repository.MissionRepository;
import com.example.spacemission.simulation.SimulationPlan;
import com.example.spacemission.visitor.MissionSummary;
import com.example.spacemission.visitor.Resource;
import com.example.spacemission.visitor.SummaryVisitor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(NodeFactory.class)
class DemoDataLoaderTest {

    @Autowired
    private MissionRepository missions;
    @Autowired
    private NodeFactory factory;

    private DemoDataLoader loader;

    @BeforeEach
    void createLoader() {
        loader = new DemoDataLoader(missions, factory);
    }

    private void seed() {
        loader.run(new DefaultApplicationArguments());
        missions.flush();
    }

    private Mission mission(String name) {
        return missions.findAll().stream()
                .filter(mission -> mission.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }

    private static MissionSummary summaryOf(Mission mission) {
        SummaryVisitor visitor = new SummaryVisitor();
        mission.accept(visitor);
        return visitor.getSummary();
    }

    @Test
    void sevenMissionsAreCreatedInOrder() {
        seed();

        assertThat(missions.findAll(Sort.by("id")))
                .extracting(Mission::getName)
                .containsExactly("Lunar Landing", "Mars Transfer", "Venus Flyby", "Sandbox",
                        "Crewed Lunar Sortie", "Mars Sample Return", "Lunar Gateway Resupply");
    }

    @Test
    void lunarLandingAndVenusFlybyFitTheirBudgets() {
        seed();

        assertThat(summaryOf(mission("Lunar Landing")).isFeasible()).isTrue();
        assertThat(summaryOf(mission("Venus Flyby")).isFeasible()).isTrue();
    }

    @Test
    void marsTransferPassesTheFuelBudgetAtTheOrbitInsertionButNotTheDeltaVBudget() {
        seed();

        MissionSummary summary = summaryOf(mission("Mars Transfer"));

        assertThat(summary.isFeasible()).isFalse();
        assertThat(summary.exceededAt(Resource.FUEL).map(Maneuver::getName)).contains("Mars orbit insertion");
        assertThat(summary.exceededAt(Resource.DELTA_V)).isEmpty();
    }

    @Test
    void theLargeMissionsHaveManyPhasesAndManeuvers() {
        seed();

        assertThat(mission("Crewed Lunar Sortie").getPhases()).hasSize(6);
        assertThat(mission("Mars Sample Return").getPhases()).hasSize(6);
        assertThat(mission("Lunar Gateway Resupply").getPhases()).hasSize(4);
    }

    @Test
    void theCrewedLunarSortieAndTheGatewayResupplyFitTheirBudgets() {
        seed();

        assertThat(summaryOf(mission("Crewed Lunar Sortie")).isFeasible()).isTrue();
        assertThat(summaryOf(mission("Lunar Gateway Resupply")).isFeasible()).isTrue();
    }

    @Test
    void theMarsSampleReturnRunsOutOfFuelOnTheWayHome() {
        seed();

        MissionSummary summary = summaryOf(mission("Mars Sample Return"));

        assertThat(summary.isFeasible()).isFalse();
        assertThat(summary.exceededAt(Resource.FUEL).map(Maneuver::getName)).contains("Trans-Earth injection");
        assertThat(summary.exceededAt(Resource.DELTA_V)).isEmpty();
    }

    @Test
    void theSandboxIsEmpty() {
        seed();

        assertThat(mission("Sandbox").getPhases()).isEmpty();
    }

    @Test
    void everyMissionWithPhasesCanBeSimulatedAndTheSandboxHasNothingToPlay() {
        seed();

        assertThat(SimulationPlan.of(mission("Lunar Landing")).size()).isEqualTo(7);
        assertThat(SimulationPlan.of(mission("Mars Transfer")).size()).isEqualTo(6);
        assertThat(SimulationPlan.of(mission("Venus Flyby")).size()).isEqualTo(6);
        assertThat(SimulationPlan.of(mission("Crewed Lunar Sortie")).size()).isEqualTo(27);
        assertThat(SimulationPlan.of(mission("Mars Sample Return")).size()).isEqualTo(25);
        assertThat(SimulationPlan.of(mission("Lunar Gateway Resupply")).size()).isEqualTo(17);
        assertThat(SimulationPlan.of(mission("Sandbox")).size()).isZero();
    }

    @Test
    void runningTheLoaderAgainDoesNotDuplicateTheMissions() {
        seed();
        seed();

        assertThat(missions.count()).isEqualTo(7);
    }

    @Test
    void nothingIsAddedWhenTheDatabaseAlreadyHasMissions() {
        missions.saveAndFlush(new Mission("Mine", 100, 100));

        seed();

        assertThat(missions.findAll()).extracting(Mission::getName).containsExactly("Mine");
    }
}
