package com.example.spacemission.simulation;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import com.example.spacemission.model.PhaseStatus;
import com.example.spacemission.repository.MissionRepository;
import com.example.spacemission.repository.PhaseRepository;
import com.example.spacemission.simulation.SimulationEvent.ManeuverStarted;
import com.example.spacemission.simulation.SimulationEvent.PhaseCompleted;
import com.example.spacemission.simulation.SimulationEvent.PhaseStarted;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(NodeFactory.class)
class PhaseStatusListenerTest {

    @Autowired
    private NodeFactory factory;
    @Autowired
    private MissionRepository missions;
    @Autowired
    private PhaseRepository phases;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private PhaseStatusListener listener;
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
        listener = new PhaseStatusListener(phases, new TransactionTemplate(transactionManager));
        Mission unsaved = new Mission("Demo", 5000, 20000);
        launch = factory.addPhase(unsaved, "Launch", Location.EARTH, Location.LEO);
        burn(launch, "Ascent");
        burn(launch, "Circularize");
        transfer = factory.addPhase(unsaved, "Transfer", Location.LEO, Location.LLO);
        burn(transfer, "TLI");
        mission = missions.saveAndFlush(unsaved);
    }

    @Test
    void aStartedPhaseBecomesActiveAndACompletedOneBecomesCompleted() {
        listener.onEvent(new PhaseStarted(launch.getId()));
        assertThat(statusOf(launch)).isEqualTo(PhaseStatus.ACTIVE);
        assertThat(statusOf(transfer)).isEqualTo(PhaseStatus.PLANNED);

        listener.onEvent(new PhaseCompleted(launch.getId()));
        assertThat(statusOf(launch)).isEqualTo(PhaseStatus.COMPLETED);
    }

    @Test
    void otherEventsChangeNothing() {
        listener.onEvent(new ManeuverStarted(1));
        listener.onEvent(new SimulationEvent.MissionStarted(mission.getId()));

        assertThat(statusOf(launch)).isEqualTo(PhaseStatus.PLANNED);
        assertThat(statusOf(transfer)).isEqualTo(PhaseStatus.PLANNED);
    }

    @Test
    void aRefusedTransitionIsLoggedNotThrown() {
        listener.onEvent(new PhaseStarted(launch.getId()));

        listener.onEvent(new PhaseStarted(launch.getId()));
        listener.onEvent(new PhaseCompleted(transfer.getId()));

        assertThat(statusOf(launch)).isEqualTo(PhaseStatus.ACTIVE);
        assertThat(statusOf(transfer)).isEqualTo(PhaseStatus.PLANNED);
    }

    @Test
    void aPhaseThatNoLongerExistsIsIgnored() {
        listener.onEvent(new PhaseStarted(9999));
        listener.onEvent(new PhaseCompleted(9999));
    }

    @Test
    void aRunDrivesThePersistedStatusesThroughTheHub() {
        MissionEventHub hub = new MissionEventHub();
        hub.subscribe(listener);
        SimulationRun run = new SimulationRun(SimulationPlan.of(mission), hub);

        run.step();
        assertThat(statusOf(launch)).isEqualTo(PhaseStatus.ACTIVE);
        assertThat(statusOf(transfer)).isEqualTo(PhaseStatus.PLANNED);

        run.step();
        run.step();
        assertThat(statusOf(launch)).isEqualTo(PhaseStatus.COMPLETED);
        assertThat(statusOf(transfer)).isEqualTo(PhaseStatus.ACTIVE);

        run.step();
        assertThat(statusOf(transfer)).isEqualTo(PhaseStatus.COMPLETED);
    }

    @Test
    void goingBackAndForwardNeverTouchesThePersistedStatusesAndKeepsTheListenerSubscribed() {
        MissionEventHub hub = new MissionEventHub();
        hub.subscribe(listener);
        SimulationRun run = new SimulationRun(SimulationPlan.of(mission), hub);

        run.goTo(2);
        assertThat(statusOf(launch)).isEqualTo(PhaseStatus.COMPLETED);
        assertThat(statusOf(transfer)).isEqualTo(PhaseStatus.ACTIVE);

        run.goTo(0);
        run.goTo(2);
        run.step();

        assertThat(statusOf(launch)).isEqualTo(PhaseStatus.COMPLETED);
        assertThat(statusOf(transfer)).isEqualTo(PhaseStatus.COMPLETED);
        assertThat(hub.listenerCount()).isEqualTo(1);
    }

    @Test
    void aSecondRunWithoutResettingIsRefusedByThePhasesButDoesNotBreakTheListener() {
        MissionEventHub hub = new MissionEventHub();
        hub.subscribe(listener);
        new SimulationRun(SimulationPlan.of(mission), hub).goTo(2);
        new SimulationRun(SimulationPlan.of(mission), hub).step();

        assertThat(statusOf(launch)).isEqualTo(PhaseStatus.COMPLETED);
        assertThat(hub.listenerCount()).isEqualTo(1);
    }
}
