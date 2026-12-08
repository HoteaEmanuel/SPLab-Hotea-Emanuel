package com.example.spacemission.simulation;

import com.example.spacemission.command.NodeNotFoundException;
import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import com.example.spacemission.model.PhaseStatus;
import com.example.spacemission.repository.MissionRepository;
import com.example.spacemission.repository.PhaseRepository;
import com.example.spacemission.simulation.SimulationEvent.PlanChanged;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(NodeFactory.class)
class SimulationRegistryTest {

    @Autowired
    private NodeFactory factory;
    @Autowired
    private MissionRepository missions;
    @Autowired
    private PhaseRepository phases;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private SimulationRegistry registry;
    private Mission mission;
    private Phase launch;
    private Phase transfer;

    private void burn(Phase phase, String name) {
        Maneuver maneuver = factory.addManeuver(phase, name);
        factory.addItem(maneuver, "fuel", Map.of("kg", 100));
    }

    private PhaseStatus statusOf(Phase phase) {
        return phases.findById(phase.getId()).orElseThrow().getStatus();
    }

    @BeforeEach
    void setUp() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        registry = new SimulationRegistry(missions, new PhaseStatusListener(phases, transaction), transaction,
                scheduler, 10, 0, 0);
        Mission unsaved = new Mission("Demo", 5000, 20000);
        launch = factory.addPhase(unsaved, "Launch", Location.EARTH, Location.LEO);
        burn(launch, "Ascent");
        burn(launch, "Circularize");
        transfer = factory.addPhase(unsaved, "Transfer", Location.LEO, Location.LLO);
        burn(transfer, "TLI");
        mission = missions.saveAndFlush(unsaved);
    }

    @AfterEach
    void tearDown() {
        scheduler.shutdownNow();
    }

    @Test
    void aMissionGetsOneSimulationAndOneHubThatAreReused() {
        MissionSimulation first = registry.simulation(mission.getId());

        assertThat(registry.simulation(mission.getId())).isSameAs(first);
        assertThat(registry.hub(mission.getId())).isSameAs(registry.hub(mission.getId()));
        assertThat(first.run().state().mode()).isEqualTo(RunMode.IDLE);
        assertThat(first.run().state().phaseStatus()).hasSize(2);
    }

    @Test
    void differentMissionsAreIndependent() {
        Mission other = missions.saveAndFlush(new Mission("Other", 1, 1));

        assertThat(registry.hub(other.getId())).isNotSameAs(registry.hub(mission.getId()));
        assertThat(registry.simulation(other.getId())).isNotSameAs(registry.simulation(mission.getId()));
    }

    @Test
    void anUnknownMissionIsNotFound() {
        assertThatThrownBy(() -> registry.simulation(9999)).isInstanceOf(NodeNotFoundException.class);
    }

    @Test
    void theHubComesWithThePhaseStatusListenerSoRunningUpdatesTheDatabase() {
        MissionSimulation simulation = registry.simulation(mission.getId());

        simulation.run().step();

        assertThat(registry.hub(mission.getId()).listenerCount()).isEqualTo(1);
        assertThat(statusOf(launch)).isEqualTo(PhaseStatus.ACTIVE);
    }

    @Test
    void aMissionIsUnderWayOnceItsRunHasLeftIdle() {
        assertThat(registry.isUnderWay(mission.getId())).isFalse();

        registry.simulation(mission.getId());
        assertThat(registry.isUnderWay(mission.getId())).isFalse();

        registry.simulation(mission.getId()).run().step();
        assertThat(registry.isUnderWay(mission.getId())).isTrue();
    }

    @Test
    void stopDropsTheRunResetsTheStatusesAndTellsTheTabs() {
        List<SimulationEvent> seen = new ArrayList<>();
        registry.hub(mission.getId()).subscribe(seen::add);
        MissionSimulation before = registry.simulation(mission.getId());
        before.run().goTo(2);
        assertThat(statusOf(launch)).isEqualTo(PhaseStatus.COMPLETED);
        assertThat(statusOf(transfer)).isEqualTo(PhaseStatus.ACTIVE);
        seen.clear();

        registry.stop(mission.getId());

        assertThat(statusOf(launch)).isEqualTo(PhaseStatus.PLANNED);
        assertThat(statusOf(transfer)).isEqualTo(PhaseStatus.PLANNED);
        assertThat(seen).containsExactly(new PlanChanged(mission.getId()));
        assertThat(registry.isUnderWay(mission.getId())).isFalse();
        MissionSimulation after = registry.simulation(mission.getId());
        assertThat(after).isNotSameAs(before);
        assertThat(after.run().state().cursor()).isEqualTo(-1);
    }

    @Test
    void stopCancelsAPlayingTimer() throws InterruptedException {
        MissionSimulation simulation = registry.simulation(mission.getId());
        simulation.player().play();
        Thread.sleep(50);

        registry.stop(mission.getId());
        int cursorAtStop = simulation.run().state().cursor();
        Thread.sleep(100);

        assertThat(simulation.run().state().cursor()).isEqualTo(cursorAtStop);
        assertThat(statusOf(launch)).isEqualTo(PhaseStatus.PLANNED);
    }

    @Test
    void stopOnAMissionThatNeverRanJustWorks() {
        registry.stop(mission.getId());

        assertThat(statusOf(launch)).isEqualTo(PhaseStatus.PLANNED);
    }

    @Test
    void aPlanChangeDropsARunThatHasNotStartedButKeepsOneInProgress() {
        MissionSimulation idle = registry.simulation(mission.getId());
        registry.planChanged(mission.getId());
        MissionSimulation fresh = registry.simulation(mission.getId());
        assertThat(fresh).isNotSameAs(idle);

        fresh.run().step();
        registry.planChanged(mission.getId());

        assertThat(registry.simulation(mission.getId())).isSameAs(fresh);
    }

    @Test
    void aPlanChangeTellsTheTabsOnlyWhenSomeoneCanBeListening() {
        registry.planChanged(mission.getId());
        List<SimulationEvent> seen = new ArrayList<>();
        registry.hub(mission.getId()).subscribe(seen::add);

        registry.planChanged(mission.getId());

        assertThat(seen).containsExactly(new PlanChanged(mission.getId()));
    }

    @Test
    void removingAMissionForgetsItsHubAndRun() {
        MissionEventHub hub = registry.hub(mission.getId());
        MissionSimulation simulation = registry.simulation(mission.getId());

        registry.remove(mission.getId());

        assertThat(registry.hub(mission.getId())).isNotSameAs(hub);
        assertThat(registry.simulation(mission.getId())).isNotSameAs(simulation);
    }
}
