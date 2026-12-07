package com.example.spacemission.command;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.repository.ManeuverItemRepository;
import com.example.spacemission.repository.ManeuverRepository;
import com.example.spacemission.repository.MissionRepository;
import com.example.spacemission.repository.PhaseRepository;
import com.example.spacemission.repository.RepositoryNodeStore;
import com.example.spacemission.validation.ValidationConfig;
import com.example.spacemission.validation.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({RepositoryNodeStore.class, NodeFactory.class, ValidationConfig.class, CommandContext.class})
class CommandHistoryTransactionTest {

    @Autowired
    private CommandContext context;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private MissionRepository missions;
    @Autowired
    private PhaseRepository phases;
    @Autowired
    private ManeuverRepository maneuvers;
    @Autowired
    private ManeuverItemRepository items;

    private TransactionTemplate tx;
    private CommandHistory history;
    private long missionId;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
        history = new CommandHistory();
        missionId = missions.save(new Mission("Demo", 1000, 5000)).getId();
    }

    @AfterEach
    void cleanUp() {
        missions.deleteAll();
    }

    private void inOwnTransaction(Runnable step) {
        tx.executeWithoutResult(status -> step.run());
    }

    private long onlyPhaseId() {
        return phases.findAll().get(0).getId();
    }

    private long onlyManeuverId() {
        return maneuvers.findAll().get(0).getId();
    }

    private void assertRowCounts(long phaseRows, long maneuverRows, long itemRows) {
        assertThat(phases.count()).isEqualTo(phaseRows);
        assertThat(maneuvers.count()).isEqualTo(maneuverRows);
        assertThat(items.count()).isEqualTo(itemRows);
    }

    @Test
    void undoAndRedoWorkWhenEveryStepIsItsOwnTransaction() {
        inOwnTransaction(() -> history.run(new AddPhaseCommand(context, missionId, "Launch", Location.EARTH, Location.LEO)));
        long firstPhaseId = onlyPhaseId();
        inOwnTransaction(() -> history.run(new AddManeuverCommand(context, firstPhaseId, "Ascent")));
        long firstManeuverId = onlyManeuverId();
        inOwnTransaction(() -> history.run(new AddItemCommand(context, firstManeuverId, "fuel", Map.of("kg", 300))));
        assertRowCounts(1, 1, 1);

        inOwnTransaction(history::undo);
        assertRowCounts(1, 1, 0);
        inOwnTransaction(history::undo);
        assertRowCounts(1, 0, 0);
        inOwnTransaction(history::undo);
        assertRowCounts(0, 0, 0);

        inOwnTransaction(history::redo);
        assertRowCounts(1, 0, 0);
        inOwnTransaction(history::redo);
        assertRowCounts(1, 1, 0);
        inOwnTransaction(history::redo);
        assertRowCounts(1, 1, 1);
    }

    @Test
    void redoneNodesAreWiredToTheirNewParents() {
        inOwnTransaction(() -> history.run(new AddPhaseCommand(context, missionId, "Launch", Location.EARTH, Location.LEO)));
        long firstPhaseId = onlyPhaseId();
        inOwnTransaction(() -> history.run(new AddManeuverCommand(context, firstPhaseId, "Ascent")));
        long firstManeuverId = onlyManeuverId();
        inOwnTransaction(() -> history.run(new AddItemCommand(context, firstManeuverId, "fuel", Map.of("kg", 300))));

        for (int i = 0; i < 3; i++) {
            inOwnTransaction(history::undo);
        }
        for (int i = 0; i < 3; i++) {
            inOwnTransaction(history::redo);
        }

        long newPhaseId = onlyPhaseId();
        long newManeuverId = onlyManeuverId();
        assertThat(newPhaseId).isNotEqualTo(firstPhaseId);
        assertThat(newManeuverId).isNotEqualTo(firstManeuverId);
        tx.executeWithoutResult(status -> {
            Maneuver maneuver = maneuvers.findById(newManeuverId).orElseThrow();
            assertThat(maneuver.getPhase().getId()).isEqualTo(newPhaseId);
            assertThat(maneuver.getPhase().getMission().getId()).isEqualTo(missionId);
            assertThat(maneuver.getItems()).hasSize(1);
        });
    }

    @Test
    void theBudgetCheckWorksOnFreshlyLoadedEntitiesInEachTransaction() {
        inOwnTransaction(() -> history.run(new AddPhaseCommand(context, missionId, "Launch", Location.EARTH, Location.LEO)));
        long phaseId = onlyPhaseId();
        inOwnTransaction(() -> history.run(new AddManeuverCommand(context, phaseId, "Ascent")));
        long maneuverId = onlyManeuverId();
        inOwnTransaction(() -> history.run(new AddItemCommand(context, maneuverId, "fuel", Map.of("kg", 800))));

        assertThatThrownBy(() -> inOwnTransaction(
                () -> history.run(new AddItemCommand(context, maneuverId, "fuel", Map.of("kg", 300)))))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("rule", "BudgetHandler");

        assertRowCounts(1, 1, 1);
        assertThat(history.undoDescriptions()).hasSize(3);
    }

    @Test
    void aRejectedCommandInItsOwnTransactionLeavesTheDatabaseUntouched() {
        inOwnTransaction(() -> history.run(new AddPhaseCommand(context, missionId, "Launch", Location.EARTH, Location.LEO)));

        assertThatThrownBy(() -> inOwnTransaction(
                () -> history.run(new AddPhaseCommand(context, missionId, "launch", Location.LEO, Location.LLO))))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("rule", "UniquePhaseNameHandler");

        assertRowCounts(1, 0, 0);
        assertThat(history.undoDescriptions()).hasSize(1);
    }
}
