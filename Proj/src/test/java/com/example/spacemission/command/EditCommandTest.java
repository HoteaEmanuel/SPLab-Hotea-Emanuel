package com.example.spacemission.command;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.DeltaV;
import com.example.spacemission.model.Fuel;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.ManeuverItem;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Note;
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
class EditCommandTest {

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

    private Phase addPhase(String name, Location from, Location to) {
        history.run(new AddPhaseCommand(context, missionId, name, from, to));
        return mission.getPhases().get(mission.getPhases().size() - 1);
    }

    private Maneuver addManeuver(Phase phase, String name) {
        history.run(new AddManeuverCommand(context, phase.getId(), name));
        return phase.getManeuvers().get(phase.getManeuvers().size() - 1);
    }

    private ManeuverItem addItem(Maneuver maneuver, String type, Map<String, Object> params) {
        history.run(new AddItemCommand(context, maneuver.getId(), type, params));
        return maneuver.getItems().get(maneuver.getItems().size() - 1);
    }

    @Test
    void editingAPhaseChangesItInPlaceAndUndoAndRedoMoveBetweenTheValues() {
        Phase launch = addPhase("Launch", Location.EARTH, Location.LEO);
        long id = launch.getId();

        history.run(new EditPhaseCommand(context, id, "Ascent", Location.LEO, Location.LLO));

        assertThat(launch.getName()).isEqualTo("Ascent");
        assertThat(launch.getFromLocation()).isEqualTo(Location.LEO);
        assertThat(launch.getToLocation()).isEqualTo(Location.LLO);
        assertThat(launch.getId()).isEqualTo(id);
        assertThat(phases.count()).isEqualTo(1);

        history.undo();
        assertThat(launch.getName()).isEqualTo("Launch");
        assertThat(launch.getFromLocation()).isEqualTo(Location.EARTH);
        assertThat(launch.getToLocation()).isEqualTo(Location.LEO);

        history.redo();
        assertThat(launch.getName()).isEqualTo("Ascent");
        assertThat(launch.getToLocation()).isEqualTo(Location.LLO);
        assertThat(phases.count()).isEqualTo(1);
    }

    @Test
    void aPhaseMayKeepItsOwnNameButNotTakeAnotherPhasesName() {
        Phase launch = addPhase("Launch", Location.EARTH, Location.LEO);
        Phase landing = addPhase("Landing", Location.LLO, Location.MOON);

        history.run(new EditPhaseCommand(context, launch.getId(), "launch", Location.EARTH, Location.LLO));
        assertThat(launch.getName()).isEqualTo("launch");

        assertThatThrownBy(() -> history.run(
                new EditPhaseCommand(context, landing.getId(), " LAUNCH ", Location.LLO, Location.MOON)))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("rule", "UniquePhaseNameHandler");

        assertThat(landing.getName()).isEqualTo("Landing");
        assertThat(history.undoDescriptions()).hasSize(3);
    }

    @Test
    void aPhaseEditWithIdenticalLocationsIsRejectedAndNothingChanges() {
        Phase launch = addPhase("Launch", Location.EARTH, Location.LEO);

        assertThatThrownBy(() -> history.run(
                new EditPhaseCommand(context, launch.getId(), "Launch", Location.LEO, Location.LEO)))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("rule", "DistinctLocationsHandler");

        assertThat(launch.getFromLocation()).isEqualTo(Location.EARTH);
        assertThat(launch.getToLocation()).isEqualTo(Location.LEO);
        assertThat(history.undoDescriptions()).hasSize(1);
    }

    @Test
    void renamingAManeuverCanBeUndoneAndRedone() {
        Phase launch = addPhase("Launch", Location.EARTH, Location.LEO);
        Maneuver ascent = addManeuver(launch, "Ascent");

        history.run(new EditManeuverCommand(context, ascent.getId(), "Gravity turn"));
        assertThat(ascent.getName()).isEqualTo("Gravity turn");

        history.undo();
        assertThat(ascent.getName()).isEqualTo("Ascent");

        history.redo();
        assertThat(ascent.getName()).isEqualTo("Gravity turn");
        assertThat(maneuvers.count()).isEqualTo(1);
    }

    @Test
    void anEditedFuelAmountIsCheckedAgainstTheBudgetWithoutCountingItsOldValue() {
        Phase launch = addPhase("Launch", Location.EARTH, Location.LEO);
        Maneuver ascent = addManeuver(launch, "Ascent");
        Fuel fuel = (Fuel) addItem(ascent, "fuel", Map.of("kg", 800));

        history.run(new EditItemCommand(context, fuel.getId(), "fuel", Map.of("kg", 300)));
        assertThat(fuel.getKg()).isEqualTo(300.0);

        history.run(new EditItemCommand(context, fuel.getId(), "fuel", Map.of("kg", 1000)));
        assertThat(fuel.getKg()).isEqualTo(1000.0);

        assertThatThrownBy(() -> history.run(
                new EditItemCommand(context, fuel.getId(), "fuel", Map.of("kg", 1001))))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("rule", "BudgetHandler");
        assertThat(fuel.getKg()).isEqualTo(1000.0);

        history.undo();
        assertThat(fuel.getKg()).isEqualTo(300.0);
        history.undo();
        assertThat(fuel.getKg()).isEqualTo(800.0);
        assertThat(items.count()).isEqualTo(1);
    }

    @Test
    void editingDeltaVIsNotAffectedByTheFuelTotal() {
        Phase launch = addPhase("Launch", Location.EARTH, Location.LEO);
        Maneuver ascent = addManeuver(launch, "Ascent");
        addItem(ascent, "fuel", Map.of("kg", 1000));
        DeltaV deltaV = (DeltaV) addItem(ascent, "delta_v", Map.of("mps", 4000));

        history.run(new EditItemCommand(context, deltaV.getId(), "delta_v", Map.of("mps", 5000)));

        assertThat(deltaV.getMps()).isEqualTo(5000.0);
    }

    @Test
    void anEditedAmountMustStillBePositive() {
        Phase launch = addPhase("Launch", Location.EARTH, Location.LEO);
        Maneuver ascent = addManeuver(launch, "Ascent");
        Fuel fuel = (Fuel) addItem(ascent, "fuel", Map.of("kg", 800));

        assertThatThrownBy(() -> history.run(
                new EditItemCommand(context, fuel.getId(), "fuel", Map.of("kg", 0))))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("rule", "PositiveAmountHandler");

        assertThat(fuel.getKg()).isEqualTo(800.0);
        assertThat(history.undoDescriptions()).hasSize(3);
    }

    @Test
    void anItemCannotBecomeAnotherType() {
        Phase launch = addPhase("Launch", Location.EARTH, Location.LEO);
        Maneuver ascent = addManeuver(launch, "Ascent");
        Note note = (Note) addItem(ascent, "note", Map.of("text", "hello"));

        assertThatThrownBy(() -> history.run(
                new EditItemCommand(context, note.getId(), "fuel", Map.of("kg", 100))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cannot change a Note into a Fuel");

        assertThat(note.getText()).isEqualTo("hello");
        assertThat(history.undoDescriptions()).hasSize(3);
    }

    @Test
    void editsAreRefusedOnARunningPhaseAndWorkAgainAfterAReset() {
        Phase launch = addPhase("Launch", Location.EARTH, Location.LEO);
        Maneuver ascent = addManeuver(launch, "Ascent");
        Fuel fuel = (Fuel) addItem(ascent, "fuel", Map.of("kg", 800));
        launch.start();

        assertThatThrownBy(() -> history.run(
                new EditPhaseCommand(context, launch.getId(), "Other", Location.EARTH, Location.LEO)))
                .isInstanceOf(IllegalPhaseTransitionException.class);
        assertThatThrownBy(() -> history.run(new EditManeuverCommand(context, ascent.getId(), "Other")))
                .isInstanceOf(IllegalPhaseTransitionException.class);
        assertThatThrownBy(() -> history.run(
                new EditItemCommand(context, fuel.getId(), "fuel", Map.of("kg", 100))))
                .isInstanceOf(IllegalPhaseTransitionException.class);
        assertThat(launch.getName()).isEqualTo("Launch");
        assertThat(ascent.getName()).isEqualTo("Ascent");
        assertThat(fuel.getKg()).isEqualTo(800.0);

        launch.reset();
        history.run(new EditManeuverCommand(context, ascent.getId(), "Other"));
        assertThat(ascent.getName()).isEqualTo("Other");
    }

    @Test
    void undoingAnEditIsRefusedWhileThePhaseRunsAndKeepsTheStep() {
        Phase launch = addPhase("Launch", Location.EARTH, Location.LEO);
        history.run(new EditPhaseCommand(context, launch.getId(), "Ascent", Location.LEO, Location.LLO));
        launch.start();

        assertThatThrownBy(history::undo).isInstanceOf(IllegalPhaseTransitionException.class);
        assertThat(launch.getName()).isEqualTo("Ascent");
        assertThat(history.undoDescriptions()).hasSize(2);

        launch.reset();
        history.undo();

        assertThat(launch.getName()).isEqualTo("Launch");
    }

    @Test
    void anEditFollowsItsPhaseWhenAnEarlierRedoRecreatesItUnderANewId() {
        Phase launch = addPhase("Launch", Location.EARTH, Location.LEO);
        long oldId = launch.getId();
        history.run(new EditPhaseCommand(context, oldId, "Ascent", Location.LEO, Location.LLO));

        history.undo();
        history.undo();
        assertThat(phases.count()).isZero();

        history.redo();
        history.redo();

        assertThat(mission.getPhases()).hasSize(1);
        Phase rebuilt = mission.getPhases().get(0);
        assertThat(rebuilt.getId()).isNotEqualTo(oldId);
        assertThat(rebuilt.getName()).isEqualTo("Ascent");
        assertThat(rebuilt.getToLocation()).isEqualTo(Location.LLO);
        assertThat(phases.count()).isEqualTo(1);
    }

    @Test
    void undoingAnEditThatWasNeverRunIsRejected() {
        EditPhaseCommand neverRun = new EditPhaseCommand(context, 1L, "Ghost", Location.EARTH, Location.LEO);

        assertThatThrownBy(neverRun::undo).isInstanceOf(IllegalStateException.class);
    }
}
