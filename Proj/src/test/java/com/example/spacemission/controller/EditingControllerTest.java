package com.example.spacemission.controller;

import com.example.spacemission.command.HistoryRegistry;
import com.example.spacemission.repository.MissionRepository;
import com.example.spacemission.simulation.SimulationEvent;
import com.example.spacemission.simulation.SimulationRegistry;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:editingapitest",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "demo.seed=false",
        "simulation.incident-probability=0"})
@AutoConfigureMockMvc
class EditingControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private MissionRepository missions;
    @Autowired
    private HistoryRegistry histories;
    @Autowired
    private SimulationRegistry registry;

    @BeforeEach
    void clean() {
        missions.deleteAll();
    }

    private ResultActions send(String path, String json) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions change(String path, String json) throws Exception {
        return mvc.perform(put(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long addItem(long maneuverId, String type, String params) throws Exception {
        return created("/api/maneuvers/" + maneuverId + "/items", item(type, params));
    }

    private long created(String path, String json) throws Exception {
        MvcResult result = send(path, json).andExpect(status().isCreated()).andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private long createMission(double fuelCapacityKg) throws Exception {
        return created("/api/missions",
                "{\"name\":\"Editing\",\"fuelCapacityKg\":" + fuelCapacityKg + ",\"deltaVBudgetMps\":20000}");
    }

    private long addPhase(long missionId) throws Exception {
        return created("/api/missions/" + missionId + "/phases", phase("Launch", "EARTH", "LEO"));
    }

    private long addManeuver(long phaseId) throws Exception {
        return created("/api/phases/" + phaseId + "/maneuvers", maneuver("Ascent"));
    }

    private static String phase(String name, String from, String to) {
        return "{\"name\":\"" + name + "\",\"from\":\"" + from + "\",\"to\":\"" + to + "\"}";
    }

    private static String maneuver(String name) {
        return "{\"name\":\"" + name + "\"}";
    }

    private static String item(String type, String params) {
        return "{\"type\":\"" + type + "\",\"params\":" + params + "}";
    }

    @Test
    void aPhaseAManeuverAndAnItemCanBeAddedAndShowUpInTheTree() throws Exception {
        long missionId = createMission(5000);
        long phaseId = addPhase(missionId);
        long maneuverId = addManeuver(phaseId);
        long itemId = created("/api/maneuvers/" + maneuverId + "/items", item("fuel", "{\"kg\":1200}"));

        assertThat(List.of(phaseId, maneuverId, itemId)).allMatch(id -> id > 0);
        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children[0].id").value(phaseId))
                .andExpect(jsonPath("$.children[0].name").value("Launch"))
                .andExpect(jsonPath("$.children[0].children[0].id").value(maneuverId))
                .andExpect(jsonPath("$.children[0].children[0].children[0].id").value(itemId))
                .andExpect(jsonPath("$.children[0].children[0].children[0].data.kg").value(1200))
                .andExpect(jsonPath("$.totals.fuelKg").value(1200));
        assertThat(histories.of(missionId).undoDescriptions()).hasSize(3);
    }

    @Test
    void locationCodesAreAcceptedInAnyCaseAndStoredAsTheCatalogCode() throws Exception {
        long missionId = createMission(5000);

        created("/api/missions/" + missionId + "/phases", phase("Launch", "earth", " leo "));

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children[0].data.from").value("EARTH"))
                .andExpect(jsonPath("$.children[0].data.to").value("LEO"));
    }

    @Test
    void blankFieldsAreRejectedWithEveryProblemListed() throws Exception {
        long missionId = createMission(5000);

        send("/api/missions/" + missionId + "/phases", phase(" ", "", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("name must not be blank")))
                .andExpect(jsonPath("$.message").value(containsString("from must not be blank")))
                .andExpect(jsonPath("$.message").value(containsString("to must not be blank")));
    }

    @Test
    void anUnknownLocationIsRejectedAndTheValidCodesAreListed() throws Exception {
        long missionId = createMission(5000);

        send("/api/missions/" + missionId + "/phases", phase("Launch", "PLUTO", "LEO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(startsWith("Unknown location: PLUTO (valid: EARTH")));
    }

    @Test
    void anUnknownItemTypeIsRejected() throws Exception {
        long maneuverId = addManeuver(addPhase(createMission(5000)));

        send("/api/maneuvers/" + maneuverId + "/items", item("engine", "{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown item type: engine"));
    }

    @Test
    void anUnknownParentIsNotFound() throws Exception {
        send("/api/missions/9999/phases", phase("Launch", "EARTH", "LEO"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Mission not found: 9999"));
        send("/api/phases/9999/maneuvers", maneuver("Ascent"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Phase not found: 9999"));
        send("/api/maneuvers/9999/items", item("fuel", "{\"kg\":1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Maneuver not found: 9999"));
    }

    @Test
    void aRepeatedPhaseNameIsRejectedByTheValidationChainAndNotRecorded() throws Exception {
        long missionId = createMission(5000);
        addPhase(missionId);

        send("/api/missions/" + missionId + "/phases", phase(" launch ", "LEO", "LLO"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.rule").value("UniquePhaseNameHandler"));

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children.length()").value(1));
        assertThat(histories.of(missionId).undoDescriptions()).hasSize(1);
    }

    @Test
    void fuelAboveTheCapacityIsRejectedButReachingItExactlyIsFine() throws Exception {
        long missionId = createMission(1000);
        long maneuverId = addManeuver(addPhase(missionId));
        String items = "/api/maneuvers/" + maneuverId + "/items";

        send(items, item("fuel", "{\"kg\":1200}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.rule").value("BudgetHandler"));
        send(items, item("fuel", "{\"kg\":1000}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.totals.fuelKg").value(1000));
    }

    @Test
    void everyAddIsRefusedWhileARunIsUnderWayAndWorksAgainAfterTheReset() throws Exception {
        long missionId = createMission(5000);
        long phaseId = addPhase(missionId);
        long maneuverId = addManeuver(phaseId);
        registry.simulation(missionId).run().step();

        send("/api/missions/" + missionId + "/phases", phase("Landing", "LLO", "MOON"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Reset the mission before editing"));
        send("/api/phases/" + phaseId + "/maneuvers", maneuver("Burn"))
                .andExpect(status().isConflict());
        send("/api/maneuvers/" + maneuverId + "/items", item("fuel", "{\"kg\":1}"))
                .andExpect(status().isConflict());

        registry.stop(missionId);

        send("/api/missions/" + missionId + "/phases", phase("Landing", "LLO", "MOON"))
                .andExpect(status().isCreated());
    }

    @Test
    void aSuccessfulAddTellsTheOpenTabsAndARejectedOneDoesNot() throws Exception {
        long missionId = createMission(5000);
        List<SimulationEvent> heard = new CopyOnWriteArrayList<>();
        registry.hub(missionId).subscribe(heard::add);

        addPhase(missionId);
        send("/api/missions/" + missionId + "/phases", phase("Launch", "LEO", "LLO"))
                .andExpect(status().isUnprocessableEntity());

        assertThat(heard).containsExactly(new SimulationEvent.PlanChanged(missionId));
    }

    @Test
    void aPhaseIsEditedInPlaceAndTheEditIsRecorded() throws Exception {
        long missionId = createMission(5000);
        long phaseId = addPhase(missionId);

        change("/api/phases/" + phaseId, phase("Ascent", "leo", "llo")).andExpect(status().isNoContent());

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children.length()").value(1))
                .andExpect(jsonPath("$.children[0].id").value(phaseId))
                .andExpect(jsonPath("$.children[0].name").value("Ascent"))
                .andExpect(jsonPath("$.children[0].data.from").value("LEO"))
                .andExpect(jsonPath("$.children[0].data.to").value("LLO"));
        assertThat(histories.of(missionId).undoDescriptions()).hasSize(2);
    }

    @Test
    void aManeuverCanBeRenamed() throws Exception {
        long missionId = createMission(5000);
        long maneuverId = addManeuver(addPhase(missionId));

        change("/api/maneuvers/" + maneuverId, maneuver("Circularize")).andExpect(status().isNoContent());

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children[0].children[0].id").value(maneuverId))
                .andExpect(jsonPath("$.children[0].children[0].name").value("Circularize"));
    }

    @Test
    void anItemEditChangesItsValuesAndTheTotalsFollow() throws Exception {
        long missionId = createMission(5000);
        long itemId = addItem(addManeuver(addPhase(missionId)), "fuel", "{\"kg\":1200}");

        change("/api/items/" + itemId, item("fuel", "{\"kg\":300}")).andExpect(status().isNoContent());

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children[0].children[0].children[0].id").value(itemId))
                .andExpect(jsonPath("$.children[0].children[0].children[0].data.kg").value(300))
                .andExpect(jsonPath("$.totals.fuelKg").value(300));
    }

    @Test
    void anItemCannotChangeItsKind() throws Exception {
        long missionId = createMission(5000);
        long itemId = addItem(addManeuver(addPhase(missionId)), "fuel", "{\"kg\":1200}");

        change("/api/items/" + itemId, item("note", "{\"text\":\"hello\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Cannot change")));

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.totals.fuelKg").value(1200));
        assertThat(histories.of(missionId).undoDescriptions()).hasSize(3);
    }

    @Test
    void anEditDoesNotCountTheOldAmountAgainstTheCapacity() throws Exception {
        long missionId = createMission(1000);
        long itemId = addItem(addManeuver(addPhase(missionId)), "fuel", "{\"kg\":800}");

        change("/api/items/" + itemId, item("fuel", "{\"kg\":1000}")).andExpect(status().isNoContent());
        change("/api/items/" + itemId, item("fuel", "{\"kg\":1001}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.rule").value("BudgetHandler"));

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.totals.fuelKg").value(1000));
    }

    @Test
    void aPhaseKeepsItsOwnNameButCannotTakeAnotherPhasesName() throws Exception {
        long missionId = createMission(5000);
        long launchId = addPhase(missionId);
        long landingId = created("/api/missions/" + missionId + "/phases", phase("Landing", "LLO", "MOON"));

        change("/api/phases/" + launchId, phase("LAUNCH", "EARTH", "LEO")).andExpect(status().isNoContent());
        change("/api/phases/" + landingId, phase("launch", "LLO", "MOON"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.rule").value("UniquePhaseNameHandler"));
    }

    @Test
    void aBadPhaseEditIsRejectedAndNothingChanges() throws Exception {
        long missionId = createMission(5000);
        long phaseId = addPhase(missionId);
        String path = "/api/phases/" + phaseId;

        change(path, phase(" ", "EARTH", "LEO")).andExpect(status().isBadRequest());
        change(path, phase("Launch", "PLUTO", "LEO")).andExpect(status().isBadRequest());
        change(path, phase("Launch", "LEO", "leo"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.rule").value("DistinctLocationsHandler"));

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children[0].name").value("Launch"))
                .andExpect(jsonPath("$.children[0].data.from").value("EARTH"));
        assertThat(histories.of(missionId).undoDescriptions()).hasSize(1);
    }

    @Test
    void editingAnUnknownNodeIsNotFound() throws Exception {
        change("/api/phases/9999", phase("Launch", "EARTH", "LEO"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Phase not found: 9999"));
        change("/api/maneuvers/9999", maneuver("Ascent"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Maneuver not found: 9999"));
        change("/api/items/9999", item("fuel", "{\"kg\":1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Item not found: 9999"));
    }

    @Test
    void everyEditIsRefusedWhileARunIsUnderWay() throws Exception {
        long missionId = createMission(5000);
        long phaseId = addPhase(missionId);
        long maneuverId = addManeuver(phaseId);
        long itemId = addItem(maneuverId, "fuel", "{\"kg\":100}");
        registry.simulation(missionId).run().step();

        change("/api/phases/" + phaseId, phase("Other", "EARTH", "LEO"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Reset the mission before editing"));
        change("/api/maneuvers/" + maneuverId, maneuver("Other")).andExpect(status().isConflict());
        change("/api/items/" + itemId, item("fuel", "{\"kg\":200}")).andExpect(status().isConflict());
    }

    @Test
    void aPhaseThatIsNotPlannedStaysLockedEvenWhenNoRunExists() throws Exception {
        long missionId = createMission(5000);
        long phaseId = addPhase(missionId);
        addManeuver(phaseId);
        registry.simulation(missionId).run().step();
        registry.remove(missionId);

        change("/api/phases/" + phaseId, phase("Other", "EARTH", "LEO"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("ACTIVE")));
    }

    @Test
    void aSuccessfulEditTellsTheOpenTabs() throws Exception {
        long missionId = createMission(5000);
        long phaseId = addPhase(missionId);
        List<SimulationEvent> heard = new CopyOnWriteArrayList<>();
        registry.hub(missionId).subscribe(heard::add);

        change("/api/phases/" + phaseId, phase("Ascent", "EARTH", "LEO")).andExpect(status().isNoContent());

        assertThat(heard).containsExactly(new SimulationEvent.PlanChanged(missionId));
    }

    private static String missionJson(String name, double fuelCapacityKg, double deltaVBudgetMps) {
        return "{\"name\":\"" + name + "\",\"fuelCapacityKg\":" + fuelCapacityKg
                + ",\"deltaVBudgetMps\":" + deltaVBudgetMps + "}";
    }

    @Test
    void aMissionIsRenamedAndGetsNewBudgetsWithoutTouchingTheHistory() throws Exception {
        long missionId = createMission(5000);
        addPhase(missionId);

        change("/api/missions/" + missionId, missionJson("Renamed", 7000, 9000))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/missions/{id}", missionId))
                .andExpect(jsonPath("$.name").value("Renamed"))
                .andExpect(jsonPath("$.fuelCapacityKg").value(7000))
                .andExpect(jsonPath("$.deltaVBudgetMps").value(9000))
                .andExpect(jsonPath("$.phaseCount").value(1));
        assertThat(histories.of(missionId).undoDescriptions()).hasSize(1);
    }

    @Test
    void aBudgetCanBeLoweredBelowThePlanAndTheSummaryThenSaysInfeasible() throws Exception {
        long missionId = createMission(5000);
        long maneuverId = addManeuver(addPhase(missionId));
        addItem(maneuverId, "fuel", "{\"kg\":1200}");

        change("/api/missions/" + missionId, missionJson("Editing", 1000, 20000))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/missions/{id}/summary", missionId))
                .andExpect(jsonPath("$.feasible").value(false))
                .andExpect(jsonPath("$.fuelExceededAtManeuverId").value(maneuverId));
    }

    @Test
    void aBadMissionUpdateListsEveryProblem() throws Exception {
        long missionId = createMission(5000);

        change("/api/missions/" + missionId, missionJson(" ", 0, -5))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("name must not be blank")))
                .andExpect(jsonPath("$.message").value(containsString("fuelCapacityKg must be greater than 0")))
                .andExpect(jsonPath("$.message").value(containsString("deltaVBudgetMps must be greater than 0")));
    }

    @Test
    void updatingAnUnknownMissionIsNotFound() throws Exception {
        change("/api/missions/9999", missionJson("Ghost", 1, 1))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Mission not found: 9999"));
    }

    @Test
    void aMissionUnderWayCannotBeUpdatedUntilItIsReset() throws Exception {
        long missionId = createMission(5000);
        addManeuver(addPhase(missionId));
        registry.simulation(missionId).run().step();

        change("/api/missions/" + missionId, missionJson("Renamed", 7000, 9000))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Reset the mission before editing"));

        registry.stop(missionId);

        change("/api/missions/" + missionId, missionJson("Renamed", 7000, 9000))
                .andExpect(status().isNoContent());
    }

    @Test
    void aMissionUpdateTellsTheOpenTabs() throws Exception {
        long missionId = createMission(5000);
        List<SimulationEvent> heard = new CopyOnWriteArrayList<>();
        registry.hub(missionId).subscribe(heard::add);

        change("/api/missions/" + missionId, missionJson("Renamed", 7000, 9000))
                .andExpect(status().isNoContent());

        assertThat(heard).containsExactly(new SimulationEvent.PlanChanged(missionId));
    }

    private ResultActions undo(long missionId) throws Exception {
        return mvc.perform(post("/api/missions/{id}/undo", missionId));
    }

    private ResultActions redo(long missionId) throws Exception {
        return mvc.perform(post("/api/missions/{id}/redo", missionId));
    }

    private ResultActions history(long missionId) throws Exception {
        return mvc.perform(get("/api/missions/{id}/history", missionId));
    }

    @Test
    void undoRemovesTheLastAddedNodeAndRedoBringsItBack() throws Exception {
        long missionId = createMission(5000);
        addPhase(missionId);

        undo(missionId).andExpect(status().isNoContent());

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children.length()").value(0));
        history(missionId)
                .andExpect(jsonPath("$.undo.length()").value(0))
                .andExpect(jsonPath("$.redo.length()").value(1));

        redo(missionId).andExpect(status().isNoContent());

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children.length()").value(1))
                .andExpect(jsonPath("$.children[0].name").value("Launch"));
        history(missionId)
                .andExpect(jsonPath("$.undo.length()").value(1))
                .andExpect(jsonPath("$.redo.length()").value(0));
    }

    @Test
    void aRedoneNodeComesBackUnderANewId() throws Exception {
        long missionId = createMission(5000);
        long phaseId = addPhase(missionId);
        undo(missionId);
        redo(missionId);

        String tree = mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andReturn().getResponse().getContentAsString();

        Number redoneId = JsonPath.read(tree, "$.children[0].id");
        assertThat(redoneId.longValue()).isNotEqualTo(phaseId);
    }

    @Test
    void redoingTwiceRebuildsAPhaseAndItsManeuverInTheRightOrder() throws Exception {
        long missionId = createMission(5000);
        addManeuver(addPhase(missionId));

        undo(missionId).andExpect(status().isNoContent());
        undo(missionId).andExpect(status().isNoContent());
        redo(missionId).andExpect(status().isNoContent());
        redo(missionId).andExpect(status().isNoContent());

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children.length()").value(1))
                .andExpect(jsonPath("$.children[0].children.length()").value(1))
                .andExpect(jsonPath("$.children[0].children[0].name").value("Ascent"));
    }

    @Test
    void undoingAnEditPutsTheOldValuesBackAndRedoRepeatsIt() throws Exception {
        long missionId = createMission(5000);
        long phaseId = addPhase(missionId);
        change("/api/phases/" + phaseId, phase("Ascent", "LEO", "LLO"));

        undo(missionId).andExpect(status().isNoContent());

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children[0].id").value(phaseId))
                .andExpect(jsonPath("$.children[0].name").value("Launch"))
                .andExpect(jsonPath("$.children[0].data.from").value("EARTH"));

        redo(missionId).andExpect(status().isNoContent());

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children[0].name").value("Ascent"))
                .andExpect(jsonPath("$.children[0].data.to").value("LLO"));
    }

    @Test
    void undoAndRedoWithNothingToDoAreConflicts() throws Exception {
        long missionId = createMission(5000);

        undo(missionId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Nothing to undo"));
        redo(missionId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Nothing to redo"));
    }

    @Test
    void aNewEditClearsWhatCouldHaveBeenRedone() throws Exception {
        long missionId = createMission(5000);
        addPhase(missionId);
        undo(missionId);

        created("/api/missions/" + missionId + "/phases", phase("Landing", "LLO", "MOON"));

        history(missionId).andExpect(jsonPath("$.redo.length()").value(0));
        redo(missionId).andExpect(status().isConflict());
    }

    @Test
    void theHistoryListsTheNewestStepFirst() throws Exception {
        long missionId = createMission(5000);
        long phaseId = addPhase(missionId);
        change("/api/phases/" + phaseId, phase("Ascent", "LEO", "LLO"));

        history(missionId)
                .andExpect(jsonPath("$.undo.length()").value(2))
                .andExpect(jsonPath("$.undo[0]").value(startsWith("Edit phase")))
                .andExpect(jsonPath("$.undo[1]").value(startsWith("Add phase 'Launch'")));

        undo(missionId);

        history(missionId)
                .andExpect(jsonPath("$.undo.length()").value(1))
                .andExpect(jsonPath("$.redo[0]").value(startsWith("Edit phase")));
    }

    @Test
    void undoRedoAndHistoryOfAnUnknownMissionAreNotFound() throws Exception {
        undo(9999).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Mission not found: 9999"));
        redo(9999).andExpect(status().isNotFound());
        history(9999).andExpect(status().isNotFound());
    }

    @Test
    void undoAndRedoAreRefusedWhileARunIsUnderWayButTheHistoryStaysReadable() throws Exception {
        long missionId = createMission(5000);
        long phaseId = addPhase(missionId);
        addManeuver(phaseId);
        created("/api/phases/" + phaseId + "/maneuvers", maneuver("Burn"));
        undo(missionId);
        registry.simulation(missionId).run().step();

        undo(missionId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Reset the mission before editing"));
        redo(missionId).andExpect(status().isConflict());
        history(missionId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.undo.length()").value(2))
                .andExpect(jsonPath("$.redo.length()").value(1));

        registry.stop(missionId);

        undo(missionId).andExpect(status().isNoContent());
    }

    @Test
    void anUndoRefusedByALockedPhaseLeavesTheHistoryUntouched() throws Exception {
        long missionId = createMission(5000);
        addManeuver(addPhase(missionId));
        registry.simulation(missionId).run().step();
        registry.remove(missionId);

        undo(missionId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("ACTIVE")));

        history(missionId)
                .andExpect(jsonPath("$.undo.length()").value(2))
                .andExpect(jsonPath("$.redo.length()").value(0));
        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children[0].children.length()").value(1));
    }

    @Test
    void deletingAMissionDropsItsHistory() throws Exception {
        long missionId = createMission(5000);
        addPhase(missionId);
        assertThat(histories.of(missionId).undoDescriptions()).hasSize(1);

        mvc.perform(delete("/api/missions/{id}", missionId)).andExpect(status().isNoContent());

        assertThat(histories.of(missionId).undoDescriptions()).isEmpty();
        history(missionId).andExpect(status().isNotFound());
    }

    @Test
    void undoAndRedoTellTheOpenTabsButARefusedOneDoesNot() throws Exception {
        long missionId = createMission(5000);
        addPhase(missionId);
        List<SimulationEvent> heard = new CopyOnWriteArrayList<>();
        registry.hub(missionId).subscribe(heard::add);

        undo(missionId).andExpect(status().isNoContent());
        undo(missionId).andExpect(status().isConflict());
        redo(missionId).andExpect(status().isNoContent());

        assertThat(heard).containsExactly(
                new SimulationEvent.PlanChanged(missionId), new SimulationEvent.PlanChanged(missionId));
    }
}
