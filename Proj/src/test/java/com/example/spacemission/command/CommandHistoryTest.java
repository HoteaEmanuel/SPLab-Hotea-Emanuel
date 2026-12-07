package com.example.spacemission.command;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import com.example.spacemission.repository.ManeuverItemRepository;
import com.example.spacemission.repository.ManeuverRepository;
import com.example.spacemission.repository.MissionRepository;
import com.example.spacemission.repository.PhaseRepository;
import com.example.spacemission.repository.RepositoryNodeStore;
import com.example.spacemission.state.IllegalPhaseTransitionException;
import com.example.spacemission.validation.ValidationConfig;
import com.example.spacemission.validation.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import({RepositoryNodeStore.class, NodeFactory.class, ValidationConfig.class, CommandContext.class})
class CommandHistoryTest {

    @Autowired
    private CommandContext context;
    @Autowired
    private MissionRepository missions;
    @Autowired
    private PhaseRepository phases;
    @Autowired
    private ManeuverRepository maneuvers;
    @Autowired
    private ManeuverItemRepository items;

    private CommandHistory history;
    private Mission mission;
    private long missionId;

    @BeforeEach
    void setUp() {
        history = new CommandHistory();
        mission = missions.saveAndFlush(new Mission("Demo", 1000, 5000));
        missionId = mission.getId();
    }

    private AddPhaseCommand addPhase(String name, Location from, Location to) {
        return new AddPhaseCommand(context, missionId, name, from, to);
    }

    private Phase onlyPhase() {
        return mission.getPhases().get(0);
    }

    @Test
    void runningAnAddPhaseCommandAttachesAndPersistsThePhase() {
        history.run(addPhase("Launch", Location.EARTH, Location.LEO));

        assertThat(mission.getPhases()).extracting(Phase::getName).containsExactly("Launch");
        assertThat(onlyPhase().getId()).isNotNull();
        assertThat(phases.count()).isEqualTo(1);
        assertThat(history.canUndo()).isTrue();
        assertThat(history.canRedo()).isFalse();
    }

    @Test
    void undoDeletesTheRowAndRedoRecreatesIt() {
        history.run(addPhase("Launch", Location.EARTH, Location.LEO));

        history.undo();
        assertThat(mission.getPhases()).isEmpty();
        assertThat(phases.count()).isZero();
        assertThat(history.canRedo()).isTrue();

        history.redo();
        assertThat(mission.getPhases()).extracting(Phase::getName).containsExactly("Launch");
        assertThat(phases.count()).isEqualTo(1);
    }

    @Test
    void undoesCommandsInReverseOrder() {
        history.run(addPhase("Launch", Location.EARTH, Location.LEO));
        Phase launch = onlyPhase();
        history.run(new AddManeuverCommand(context, launch.getId(), "Ascent"));
        Maneuver ascent = launch.getManeuvers().get(0);
        history.run(new AddItemCommand(context, ascent.getId(), "fuel", Map.of("kg", 300)));

        history.undo();
        assertThat(ascent.getItems()).isEmpty();
        assertThat(items.count()).isZero();
        assertThat(maneuvers.count()).isEqualTo(1);

        history.undo();
        assertThat(launch.getManeuvers()).isEmpty();
        assertThat(maneuvers.count()).isZero();
        assertThat(phases.count()).isEqualTo(1);

        history.undo();
        assertThat(mission.getPhases()).isEmpty();
        assertThat(phases.count()).isZero();
        assertThat(history.canUndo()).isFalse();
    }

    @Test
    void redoingAllStepsRebuildsTheWholeChainEvenThoughEveryNodeGetsANewId() {
        history.run(addPhase("Launch", Location.EARTH, Location.LEO));
        Phase launch = onlyPhase();
        history.run(new AddManeuverCommand(context, launch.getId(), "Ascent"));
        Maneuver ascent = launch.getManeuvers().get(0);
        history.run(new AddItemCommand(context, ascent.getId(), "fuel", Map.of("kg", 300)));
        long oldPhaseId = launch.getId();

        history.undo();
        history.undo();
        history.undo();
        history.redo();
        history.redo();
        history.redo();

        assertThat(mission.getPhases()).hasSize(1);
        Phase rebuilt = onlyPhase();
        assertThat(rebuilt.getName()).isEqualTo("Launch");
        assertThat(rebuilt.getId()).isNotEqualTo(oldPhaseId);
        assertThat(rebuilt.getManeuvers()).extracting(Maneuver::getName).containsExactly("Ascent");
        assertThat(rebuilt.getManeuvers().get(0).getItems()).hasSize(1);
        assertThat(phases.count()).isEqualTo(1);
        assertThat(maneuvers.count()).isEqualTo(1);
        assertThat(items.count()).isEqualTo(1);
    }

    @Test
    void runningANewCommandClearsTheRedoStack() {
        history.run(addPhase("Launch", Location.EARTH, Location.LEO));
        history.undo();
        assertThat(history.canRedo()).isTrue();

        history.run(addPhase("Landing", Location.LLO, Location.MOON));

        assertThat(history.canRedo()).isFalse();
        assertThat(history.redo()).isEmpty();
    }

    @Test
    void aRejectedCommandChangesNothingAndIsNotRecorded() {
        history.run(addPhase("Launch", Location.EARTH, Location.LEO));

        assertThatThrownBy(() -> history.run(addPhase("Launch", Location.LEO, Location.LLO)))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("rule", "UniquePhaseNameHandler");

        assertThat(mission.getPhases()).hasSize(1);
        assertThat(phases.count()).isEqualTo(1);
        assertThat(history.undoDescriptions()).hasSize(1);
    }

    @Test
    void aRejectedItemDoesNotReachTheManeuver() {
        history.run(addPhase("Launch", Location.EARTH, Location.LEO));
        Phase launch = onlyPhase();
        history.run(new AddManeuverCommand(context, launch.getId(), "Ascent"));
        Maneuver ascent = launch.getManeuvers().get(0);
        history.run(new AddItemCommand(context, ascent.getId(), "fuel", Map.of("kg", 800)));

        assertThatThrownBy(() -> history.run(new AddItemCommand(context, ascent.getId(), "fuel", Map.of("kg", 300))))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("rule", "BudgetHandler");

        assertThat(ascent.getItems()).hasSize(1);
        assertThat(items.count()).isEqualTo(1);
        assertThat(history.undoDescriptions()).hasSize(3);
    }

    @Test
    void anUnknownParentIsRejectedAndNotRecorded() {
        assertThatThrownBy(() -> history.run(new AddManeuverCommand(context, 9999L, "Ghost")))
                .isInstanceOf(NodeNotFoundException.class)
                .hasMessageContaining("Phase not found: 9999");

        assertThat(history.canUndo()).isFalse();
    }

    @Test
    void undoAndRedoOnEmptyHistoryDoNothing() {
        assertThat(history.undo()).isEmpty();
        assertThat(history.redo()).isEmpty();
    }

    @Test
    void describesCommandsMostRecentFirst() {
        history.run(addPhase("Launch", Location.EARTH, Location.LEO));
        Phase launch = onlyPhase();
        history.run(new AddManeuverCommand(context, launch.getId(), "Ascent"));
        Maneuver ascent = launch.getManeuvers().get(0);
        history.run(new AddItemCommand(context, ascent.getId(), "fuel", Map.of("kg", 300)));

        assertThat(history.undoDescriptions()).containsExactly(
                "Add Fuel 300.0 kg to maneuver " + ascent.getId(),
                "Add maneuver 'Ascent' to phase " + launch.getId(),
                "Add phase 'Launch' (EARTH → LEO)");

        history.undo();
        assertThat(history.redoDescriptions())
                .containsExactly("Add Fuel 300.0 kg to maneuver " + ascent.getId());
    }

    @Test
    void aManeuverCannotBeAddedToARunningOrFinishedPhase() {
        history.run(addPhase("Launch", Location.EARTH, Location.LEO));
        Phase launch = onlyPhase();
        launch.start();

        assertThatThrownBy(() -> history.run(new AddManeuverCommand(context, launch.getId(), "Ascent")))
                .isInstanceOf(IllegalPhaseTransitionException.class)
                .hasMessage("Cannot edit a phase that is ACTIVE");

        launch.complete();
        assertThatThrownBy(() -> history.run(new AddManeuverCommand(context, launch.getId(), "Ascent")))
                .isInstanceOf(IllegalPhaseTransitionException.class)
                .hasMessage("Cannot edit a phase that is COMPLETED");
        assertThat(launch.getManeuvers()).isEmpty();
        assertThat(maneuvers.count()).isZero();
        assertThat(history.undoDescriptions()).hasSize(1);
    }

    @Test
    void anItemCannotBeAddedToAManeuverOfARunningPhase() {
        history.run(addPhase("Launch", Location.EARTH, Location.LEO));
        Phase launch = onlyPhase();
        history.run(new AddManeuverCommand(context, launch.getId(), "Ascent"));
        Maneuver ascent = launch.getManeuvers().get(0);
        launch.start();

        assertThatThrownBy(() -> history.run(new AddItemCommand(context, ascent.getId(), "fuel", Map.of("kg", 300))))
                .isInstanceOf(IllegalPhaseTransitionException.class);

        assertThat(ascent.getItems()).isEmpty();
        assertThat(items.count()).isZero();
        assertThat(history.undoDescriptions()).hasSize(2);
    }

    @Test
    void undoIsRefusedWhileThePhaseRunsAndWorksAgainAfterAReset() {
        history.run(addPhase("Launch", Location.EARTH, Location.LEO));
        Phase launch = onlyPhase();
        history.run(new AddManeuverCommand(context, launch.getId(), "Ascent"));
        launch.start();

        assertThatThrownBy(history::undo).isInstanceOf(IllegalPhaseTransitionException.class);
        assertThat(launch.getManeuvers()).hasSize(1);
        assertThat(history.undoDescriptions()).hasSize(2);
        assertThat(history.canRedo()).isFalse();

        launch.reset();
        history.undo();

        assertThat(launch.getManeuvers()).isEmpty();
        assertThat(history.undoDescriptions()).hasSize(1);
        assertThat(history.canRedo()).isTrue();
    }

    @Test
    void anItemUndoIsRefusedWhileThePhaseRunsAndRedoIsRefusedToo() {
        history.run(addPhase("Launch", Location.EARTH, Location.LEO));
        Phase launch = onlyPhase();
        history.run(new AddManeuverCommand(context, launch.getId(), "Ascent"));
        Maneuver ascent = launch.getManeuvers().get(0);
        history.run(new AddItemCommand(context, ascent.getId(), "fuel", Map.of("kg", 300)));
        history.undo();
        launch.start();

        assertThatThrownBy(history::redo).isInstanceOf(IllegalPhaseTransitionException.class);
        assertThat(history.redoDescriptions()).hasSize(1);

        launch.reset();
        history.redo();
        assertThat(ascent.getItems()).hasSize(1);
        assertThat(history.canRedo()).isFalse();
    }

    @Test
    void undoingACommandThatWasNeverRunIsRejected() {
        AddPhaseCommand neverRun = addPhase("Ghost", Location.EARTH, Location.LEO);

        assertThatThrownBy(neverRun::undo).isInstanceOf(IllegalStateException.class);
    }
}
