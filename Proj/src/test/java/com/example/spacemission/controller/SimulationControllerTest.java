package com.example.spacemission.controller;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import com.example.spacemission.repository.MissionRepository;
import com.example.spacemission.simulation.EventType;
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

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:simulationapitest",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "demo.seed=false",
        "simulation.incident-probability=0",
        "simulation.step-interval-ms=150"})
@AutoConfigureMockMvc
class SimulationControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private MissionRepository missions;
    @Autowired
    private NodeFactory factory;
    @Autowired
    private SimulationRegistry registry;

    private long missionId;
    private long launchId;
    private long transferId;
    private long ascentId;
    private long circularizeId;
    private long injectionId;

    @BeforeEach
    void setUp() {
        missions.deleteAll();
        Mission mission = new Mission("Simulated", 700, 5000);
        Phase launch = factory.addPhase(mission, "Launch", Location.EARTH, Location.LEO);
        Maneuver ascent = burn(launch, "Ascent", 300, 2000);
        Maneuver circularize = burn(launch, "Circularize", 300, 2000);
        Phase transfer = factory.addPhase(mission, "Transfer", Location.LEO, Location.LLO);
        Maneuver injection = burn(transfer, "Injection", 300, 500);
        missions.save(mission);
        missionId = mission.getId();
        launchId = launch.getId();
        transferId = transfer.getId();
        ascentId = ascent.getId();
        circularizeId = circularize.getId();
        injectionId = injection.getId();
    }

    private Maneuver burn(Phase phase, String name, double fuelKg, double deltaVMps) {
        Maneuver maneuver = factory.addManeuver(phase, name);
        factory.addItem(maneuver, "fuel", Map.of("kg", fuelKg));
        factory.addItem(maneuver, "delta_v", Map.of("mps", deltaVMps));
        return maneuver;
    }

    private ResultActions state() throws Exception {
        return mvc.perform(get("/api/missions/{id}/simulation", missionId));
    }

    private ResultActions move(String action) throws Exception {
        return mvc.perform(post("/api/missions/{id}/simulation/" + action, missionId));
    }

    private ResultActions goTo(long maneuverId) throws Exception {
        return mvc.perform(post("/api/missions/{id}/simulation/goto", missionId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"maneuverId\":" + maneuverId + "}"));
    }

    private ResultActions incident(String json) throws Exception {
        return mvc.perform(post("/api/missions/{id}/simulation/incidents", missionId)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private void awaitMode(String mode) {
        await().atMost(Duration.ofSeconds(5)).pollInterval(Duration.ofMillis(15))
                .untilAsserted(() -> state().andExpect(jsonPath("$.mode").value(mode)));
    }

    private void awaitCursorAtLeast(int cursor) {
        await().atMost(Duration.ofSeconds(5)).pollInterval(Duration.ofMillis(15))
                .untilAsserted(() -> assertThat(cursorOf(state())).isGreaterThanOrEqualTo(cursor));
    }

    private MvcResult openStream() throws Exception {
        return mvc.perform(get("/api/missions/{id}/simulation/events", missionId))
                .andExpect(request().asyncStarted())
                .andReturn();
    }

    private static int cursorOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.cursor");
    }

    private static List<EventType> types(List<SimulationEvent> events) {
        return events.stream().map(SimulationEvent::type).toList();
    }

    @Test
    void aNewRunIsIdleWithFullFuelAndEveryPhasePlanned() throws Exception {
        state().andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("IDLE"))
                .andExpect(jsonPath("$.cursor").value(-1))
                .andExpect(jsonPath("$.maneuverId").value(nullValue()))
                .andExpect(jsonPath("$.fuelRemainingKg").value(700.0))
                .andExpect(jsonPath("$.deltaVUsedMps").value(0.0))
                .andExpect(jsonPath("$.phaseStatus['" + launchId + "']").value("PLANNED"))
                .andExpect(jsonPath("$.phaseStatus['" + transferId + "']").value("PLANNED"));
    }

    @Test
    void aStepMovesToTheFirstManeuverAndTheRunIsKeptBetweenRequests() throws Exception {
        move("step").andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("PAUSED"))
                .andExpect(jsonPath("$.cursor").value(0))
                .andExpect(jsonPath("$.previousCursor").value(-1))
                .andExpect(jsonPath("$.phaseId").value(launchId))
                .andExpect(jsonPath("$.maneuverId").value(ascentId))
                .andExpect(jsonPath("$.path.length()").value(1))
                .andExpect(jsonPath("$.path[0]").value(ascentId))
                .andExpect(jsonPath("$.fuelRemainingKg").value(400.0))
                .andExpect(jsonPath("$.deltaVUsedMps").value(2000.0))
                .andExpect(jsonPath("$.exceeded.length()").value(0))
                .andExpect(jsonPath("$.phaseStatus['" + launchId + "']").value("ACTIVE"))
                .andExpect(jsonPath("$.phaseStatus['" + transferId + "']").value("PLANNED"));

        state().andExpect(jsonPath("$.cursor").value(0))
                .andExpect(jsonPath("$.maneuverId").value(ascentId));
    }

    @Test
    void steppingThroughTheWholeMissionPassesTheFuelBudgetAndThenFinishes() throws Exception {
        move("step");
        move("step").andExpect(jsonPath("$.exceeded.length()").value(0));

        move("step").andExpect(jsonPath("$.cursor").value(2))
                .andExpect(jsonPath("$.maneuverId").value(injectionId))
                .andExpect(jsonPath("$.fuelRemainingKg").value(-200.0))
                .andExpect(jsonPath("$.exceeded.length()").value(1))
                .andExpect(jsonPath("$.exceeded[0]").value("FUEL"));

        move("step").andExpect(jsonPath("$.mode").value("FINISHED"))
                .andExpect(jsonPath("$.cursor").value(2))
                .andExpect(jsonPath("$.phaseStatus['" + launchId + "']").value("COMPLETED"))
                .andExpect(jsonPath("$.phaseStatus['" + transferId + "']").value("COMPLETED"));

        move("step").andExpect(jsonPath("$.mode").value("FINISHED"))
                .andExpect(jsonPath("$.cursor").value(2));
    }

    @Test
    void goingBackClearsTheBudgetWarningAndRepeatsNoLifecycleEvent() throws Exception {
        List<SimulationEvent> heard = new CopyOnWriteArrayList<>();
        registry.hub(missionId).subscribe(heard::add);
        move("step");
        move("step");
        move("step").andExpect(jsonPath("$.exceeded.length()").value(1));

        move("back").andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("PAUSED"))
                .andExpect(jsonPath("$.cursor").value(1))
                .andExpect(jsonPath("$.exceeded.length()").value(0));
        move("step").andExpect(jsonPath("$.cursor").value(2));

        assertThat(types(heard).stream().filter(t -> t == EventType.MISSION_STARTED).count()).isEqualTo(1);
        assertThat(types(heard).stream().filter(t -> t == EventType.PHASE_STARTED).count()).isEqualTo(2);
        assertThat(types(heard)).contains(EventType.NAVIGATED);
    }

    @Test
    void theFirstStepPublishesTheLifecycleEventsInOrder() throws Exception {
        List<SimulationEvent> heard = new CopyOnWriteArrayList<>();
        registry.hub(missionId).subscribe(heard::add);

        move("step");

        assertThat(types(heard)).containsExactly(
                EventType.MISSION_STARTED, EventType.PHASE_STARTED, EventType.MANEUVER_STARTED);
    }

    @Test
    void goToJumpsToAManeuverByIdAndBackAgainAlongTheRoute() throws Exception {
        goTo(injectionId).andExpect(status().isOk())
                .andExpect(jsonPath("$.cursor").value(2))
                .andExpect(jsonPath("$.maneuverId").value(injectionId))
                .andExpect(jsonPath("$.path.length()").value(3))
                .andExpect(jsonPath("$.path[0]").value(ascentId))
                .andExpect(jsonPath("$.path[2]").value(injectionId))
                .andExpect(jsonPath("$.phaseStatus['" + launchId + "']").value("COMPLETED"))
                .andExpect(jsonPath("$.phaseStatus['" + transferId + "']").value("ACTIVE"));

        goTo(ascentId).andExpect(jsonPath("$.cursor").value(0))
                .andExpect(jsonPath("$.mode").value("PAUSED"))
                .andExpect(jsonPath("$.path[0]").value(injectionId))
                .andExpect(jsonPath("$.path[2]").value(ascentId))
                .andExpect(jsonPath("$.exceeded.length()").value(0));
    }

    @Test
    void goToAManeuverThatIsNotInThePlanIsNotFound() throws Exception {
        goTo(999999)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Maneuver not found: 999999"));

        state().andExpect(jsonPath("$.mode").value("IDLE"));
    }

    @Test
    void goToNeedsAManeuverId() throws Exception {
        mvc.perform(post("/api/missions/{id}/simulation/goto", missionId)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("maneuverId must not be null"));
    }

    @Test
    void everyCallOnAnUnknownMissionIsNotFound() throws Exception {
        String message = "Mission not found: 9999";

        mvc.perform(get("/api/missions/{id}/simulation", 9999))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value(message));
        mvc.perform(post("/api/missions/{id}/simulation/step", 9999)).andExpect(status().isNotFound());
        mvc.perform(post("/api/missions/{id}/simulation/back", 9999)).andExpect(status().isNotFound());
        mvc.perform(post("/api/missions/{id}/simulation/stop", 9999)).andExpect(status().isNotFound());
        mvc.perform(post("/api/missions/{id}/simulation/goto", 9999)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"maneuverId\":1}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value(message));
    }

    @Test
    void aMissionWithoutManeuversCanBeReadButNotRun() throws Exception {
        Mission empty = new Mission("Empty", 100, 100);
        factory.addPhase(empty, "Lonely", Location.EARTH, Location.LEO);
        missions.save(empty);
        long emptyId = empty.getId();

        mvc.perform(get("/api/missions/{id}/simulation", emptyId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("IDLE"));
        mvc.perform(post("/api/missions/{id}/simulation/step", emptyId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The mission has no maneuvers to simulate"));
        mvc.perform(post("/api/missions/{id}/simulation/back", emptyId))
                .andExpect(status().isConflict());
    }

    @Test
    void stopResetsThePhasesAndTheMissionCanBeRunAgainFromTheStart() throws Exception {
        move("step");
        move("step");
        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children[0].data.status").value("ACTIVE"));

        move("stop").andExpect(status().isNoContent());

        mvc.perform(get("/api/missions/{id}/tree", missionId))
                .andExpect(jsonPath("$.children[0].data.status").value("PLANNED"))
                .andExpect(jsonPath("$.children[1].data.status").value("PLANNED"));
        state().andExpect(jsonPath("$.mode").value("IDLE"))
                .andExpect(jsonPath("$.cursor").value(-1));
        move("step").andExpect(jsonPath("$.cursor").value(0))
                .andExpect(jsonPath("$.phaseStatus['" + launchId + "']").value("ACTIVE"));
    }

    @Test
    void stopTellsTheOpenTabsToReload() throws Exception {
        move("step");
        List<SimulationEvent> heard = new CopyOnWriteArrayList<>();
        registry.hub(missionId).subscribe(heard::add);

        move("stop").andExpect(status().isNoContent());

        assertThat(heard).containsExactly(new SimulationEvent.PlanChanged(missionId));
    }

    @Test
    void aRunUnderWayBlocksEditingUntilTheMissionIsStopped() throws Exception {
        String newPhase = "{\"name\":\"Landing\",\"from\":\"LLO\",\"to\":\"MOON\"}";
        move("step");

        mvc.perform(post("/api/missions/{id}/phases", missionId)
                        .contentType(MediaType.APPLICATION_JSON).content(newPhase))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Reset the mission before editing"));

        move("stop");

        mvc.perform(post("/api/missions/{id}/phases", missionId)
                        .contentType(MediaType.APPLICATION_JSON).content(newPhase))
                .andExpect(status().isCreated());
    }

    @Test
    void anEditBeforeTheFirstStepIsPickedUpByTheNextRun() throws Exception {
        state().andExpect(jsonPath("$.mode").value("IDLE"));
        mvc.perform(post("/api/phases/{id}/maneuvers", transferId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Extra\"}"))
                .andExpect(status().isCreated());

        move("step");
        move("step");
        move("step");
        move("step").andExpect(jsonPath("$.mode").value("PAUSED"))
                .andExpect(jsonPath("$.cursor").value(3));
    }

    @Test
    void playMovesThroughTheMissionOnItsOwnUntilItFinishes() throws Exception {
        List<SimulationEvent> heard = new CopyOnWriteArrayList<>();
        registry.hub(missionId).subscribe(heard::add);

        move("play").andExpect(status().isOk()).andExpect(jsonPath("$.mode").value("PLAYING"));

        awaitMode("FINISHED");
        state().andExpect(jsonPath("$.cursor").value(2));
        assertThat(types(heard).stream().filter(t -> t == EventType.MISSION_COMPLETED).count()).isEqualTo(1);
    }

    @Test
    void backWhilePlayingPausesAndStaysPausedUntilPlayResumesIt() throws Exception {
        List<SimulationEvent> heard = new CopyOnWriteArrayList<>();
        registry.hub(missionId).subscribe(heard::add);
        move("play");
        awaitCursorAtLeast(1);

        ResultActions back = move("back").andExpect(jsonPath("$.mode").value("PAUSED"));
        int pausedAt = cursorOf(back);
        Thread.sleep(350);
        state().andExpect(jsonPath("$.mode").value("PAUSED"))
                .andExpect(jsonPath("$.cursor").value(pausedAt));

        move("play").andExpect(jsonPath("$.mode").value("PLAYING"));
        awaitMode("FINISHED");
        assertThat(types(heard).stream().filter(t -> t == EventType.MISSION_STARTED).count()).isEqualTo(1);
        assertThat(types(heard).stream().filter(t -> t == EventType.PHASE_STARTED).count()).isEqualTo(2);
        assertThat(types(heard).stream().filter(t -> t == EventType.MISSION_COMPLETED).count()).isEqualTo(1);
    }

    @Test
    void aManualStepWhilePlayingPausesIt() throws Exception {
        move("play");
        awaitCursorAtLeast(0);

        ResultActions step = move("step").andExpect(jsonPath("$.mode").value("PAUSED"));
        int pausedAt = cursorOf(step);
        Thread.sleep(350);

        state().andExpect(jsonPath("$.mode").value("PAUSED"))
                .andExpect(jsonPath("$.cursor").value(pausedAt));
    }

    @Test
    void pauseStopsThePlaybackWhereItIs() throws Exception {
        move("play");
        awaitCursorAtLeast(0);

        ResultActions pause = move("pause").andExpect(jsonPath("$.mode").value("PAUSED"));
        int pausedAt = cursorOf(pause);
        Thread.sleep(350);

        state().andExpect(jsonPath("$.cursor").value(pausedAt));
    }

    @Test
    void playAndPauseOnAMissionWithoutManeuversAreConflicts() throws Exception {
        Mission empty = new Mission("Empty", 100, 100);
        factory.addPhase(empty, "Lonely", Location.EARTH, Location.LEO);
        missions.save(empty);

        mvc.perform(post("/api/missions/{id}/simulation/play", empty.getId())).andExpect(status().isConflict());
        mvc.perform(post("/api/missions/{id}/simulation/pause", empty.getId())).andExpect(status().isConflict());
    }

    @Test
    void aManualIncidentIsLoggedAtTheCurrentManeuverAndItsPenaltyIsApplied() throws Exception {
        move("step");

        incident("{\"severity\":\"WARNING\",\"message\":\"Fuel leak\",\"fuelLossKg\":100}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incidents.length()").value(1))
                .andExpect(jsonPath("$.incidents[0].id").value("manual-1"))
                .andExpect(jsonPath("$.incidents[0].severity").value("WARNING"))
                .andExpect(jsonPath("$.incidents[0].message").value("Fuel leak"))
                .andExpect(jsonPath("$.incidents[0].maneuverId").value(ascentId))
                .andExpect(jsonPath("$.fuelRemainingKg").value(300.0))
                .andExpect(jsonPath("$.mode").value("PAUSED"));
    }

    @Test
    void anIncidentThatPushesFuelOverTheBudgetAlsoPublishesBudgetExceeded() throws Exception {
        goTo(circularizeId);
        List<SimulationEvent> heard = new CopyOnWriteArrayList<>();
        registry.hub(missionId).subscribe(heard::add);

        incident("{\"severity\":\"WARNING\",\"message\":\"Big leak\",\"fuelLossKg\":150}")
                .andExpect(jsonPath("$.fuelRemainingKg").value(-50.0))
                .andExpect(jsonPath("$.exceeded[0]").value("FUEL"));

        assertThat(types(heard)).containsExactly(EventType.INCIDENT, EventType.BUDGET_EXCEEDED);
    }

    @Test
    void aCriticalIncidentAbortsTheRun() throws Exception {
        List<SimulationEvent> heard = new CopyOnWriteArrayList<>();
        registry.hub(missionId).subscribe(heard::add);
        move("step");

        incident("{\"severity\":\"CRITICAL\",\"message\":\"Engine failure\"}")
                .andExpect(jsonPath("$.mode").value("ABORTED"));
        move("step").andExpect(jsonPath("$.mode").value("ABORTED"))
                .andExpect(jsonPath("$.cursor").value(0));

        assertThat(types(heard)).contains(EventType.INCIDENT, EventType.MISSION_ABORTED);
    }

    @Test
    void anIncidentCannotBeInjectedBeforeTheRunHasStarted() throws Exception {
        incident("{\"severity\":\"INFO\",\"message\":\"Too early\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Incidents can only be injected while the mission is under way"));
    }

    @Test
    void anIncidentNeedsASeverityAndAMessageAndNoNegativeLoss() throws Exception {
        move("step");

        incident("{\"message\":\" \",\"fuelLossKg\":-1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("severity must not be null")))
                .andExpect(jsonPath("$.message").value(containsString("message must not be blank")))
                .andExpect(jsonPath("$.message").value(containsString("fuelLossKg must not be negative")));
        incident("{\"severity\":\"SEVERE\",\"message\":\"Unknown severity\"}")
                .andExpect(status().isBadRequest());
    }
    @Test
    void theStreamIsRefusedForAMissionThatIsOnlyBeingPlanned() throws Exception {
        mvc.perform(get("/api/missions/{id}/simulation/events", missionId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The mission is not running"));
        mvc.perform(get("/api/missions/{id}/simulation/events", 9999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Mission not found: 9999"));
    }

    @Test
    void theStreamCarriesTheEventsOfARunningMissionToEveryOpenTab() throws Exception {
        move("step");
        MvcResult firstTab = openStream();
        MvcResult secondTab = openStream();

        move("step");

        for (MvcResult tab : List.of(firstTab, secondTab)) {
            assertThat(tab.getResponse().getContentAsString())
                    .contains("event:MANEUVER_COMPLETED", "data:{\"maneuverId\":" + ascentId + "}")
                    .contains("event:MANEUVER_STARTED", "data:{\"maneuverId\":" + circularizeId + "}");
        }
        assertThat(firstTab.getResponse().getContentType()).startsWith("text/event-stream");
    }

    @Test
    void openingTheStreamAddsOneListenerToTheMissionsHub() throws Exception {
        move("step");
        int before = registry.hub(missionId).listenerCount();

        openStream();

        assertThat(registry.hub(missionId).listenerCount()).isEqualTo(before + 1);
    }

    @Test
    void stoppingTheMissionTellsTheStreamToReload() throws Exception {
        move("step");
        MvcResult tab = openStream();

        move("stop").andExpect(status().isNoContent());

        assertThat(tab.getResponse().getContentAsString()).contains("event:PLAN_CHANGED");
    }
}
