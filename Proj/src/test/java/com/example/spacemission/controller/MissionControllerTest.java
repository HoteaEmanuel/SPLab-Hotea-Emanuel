package com.example.spacemission.controller;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import com.example.spacemission.repository.MissionRepository;
import com.example.spacemission.repository.PhaseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:missionapitest",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "demo.seed=false"})
@AutoConfigureMockMvc
class MissionControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private MissionRepository missions;
    @Autowired
    private PhaseRepository phases;
    @Autowired
    private NodeFactory factory;

    @BeforeEach
    void clean() {
        missions.deleteAll();
    }

    private MvcResult create(String json) throws Exception {
        return mvc.perform(post("/api/missions").contentType(MediaType.APPLICATION_JSON).content(json))
                .andReturn();
    }

    private static String mission(String name) {
        return "{\"name\":\"" + name + "\",\"fuelCapacityKg\":5000,\"deltaVBudgetMps\":20000}";
    }

    @Test
    void theListIsEmptyAtFirst() throws Exception {
        mvc.perform(get("/api/missions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void aCreatedMissionIsReturnedWithItsLocationAndShowsUpInTheList() throws Exception {
        MvcResult created = create(mission("Artemis"));

        assertThat(created.getResponse().getStatus()).isEqualTo(201);
        mvc.perform(get("/api/missions/{id}", idOf(created)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Artemis"))
                .andExpect(jsonPath("$.fuelCapacityKg").value(5000))
                .andExpect(jsonPath("$.deltaVBudgetMps").value(20000))
                .andExpect(jsonPath("$.phaseCount").value(0));
        assertThat(created.getResponse().getHeader("Location")).isEqualTo("/api/missions/" + idOf(created));
        mvc.perform(get("/api/missions"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Artemis"));
    }

    @Test
    void theListIsOrderedByIdAndCountsPhases() throws Exception {
        Mission second = new Mission("Second", 10, 10);
        factory.addPhase(second, "Launch", Location.EARTH, Location.LEO);
        factory.addPhase(second, "Transfer", Location.LEO, Location.LLO);
        missions.saveAndFlush(new Mission("First", 10, 10));
        missions.saveAndFlush(second);

        mvc.perform(get("/api/missions"))
                .andExpect(jsonPath("$[0].name").value("First"))
                .andExpect(jsonPath("$[0].phaseCount").value(0))
                .andExpect(jsonPath("$[1].name").value("Second"))
                .andExpect(jsonPath("$[1].phaseCount").value(2));
    }

    @Test
    void anUnknownMissionIsNotFound() throws Exception {
        mvc.perform(get("/api/missions/{id}", 9999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Mission not found: 9999"));
    }

    @Test
    void invalidFieldsAreRejectedWithEveryProblemListed() throws Exception {
        mvc.perform(post("/api/missions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  \",\"fuelCapacityKg\":0,\"deltaVBudgetMps\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("name must not be blank")))
                .andExpect(jsonPath("$.message").value(containsString("fuelCapacityKg must be greater than 0")))
                .andExpect(jsonPath("$.message").value(containsString("deltaVBudgetMps must be greater than 0")));
        assertThat(missions.count()).isZero();
    }

    @Test
    void aBrokenBodyIsABadRequest() throws Exception {
        mvc.perform(post("/api/missions").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deletingAMissionRemovesItAndItsPhases() throws Exception {
        Mission withPhase = new Mission("Doomed", 10, 10);
        factory.addPhase(withPhase, "Launch", Location.EARTH, Location.LEO);
        long id = missions.saveAndFlush(withPhase).getId();
        assertThat(phases.count()).isEqualTo(1);

        mvc.perform(delete("/api/missions/{id}", id)).andExpect(status().isNoContent());

        mvc.perform(get("/api/missions/{id}", id)).andExpect(status().isNotFound());
        assertThat(phases.count()).isZero();
    }

    @Test
    void deletingAnUnknownMissionIsNotFound() throws Exception {
        mvc.perform(delete("/api/missions/{id}", 9999)).andExpect(status().isNotFound());
    }

    private Maneuver savedAscent;

    private long missionWithAscent(double fuelCapacityKg) {
        Mission unsaved = new Mission("Demo", fuelCapacityKg, 20000);
        Phase launch = factory.addPhase(unsaved, "Launch", Location.EARTH, Location.LEO);
        Maneuver ascent = factory.addManeuver(launch, "Ascent");
        factory.addItem(ascent, "fuel", Map.of("kg", 1200));
        factory.addItem(ascent, "delta_v", Map.of("mps", 9400));
        Mission saved = missions.saveAndFlush(unsaved);
        savedAscent = saved.getPhases().get(0).getManeuvers().get(0);
        return saved.getId();
    }

    @Test
    void theTreeHasEveryLevelWithTypesDataAndTotals() throws Exception {
        long id = missionWithAscent(5000);

        mvc.perform(get("/api/missions/{id}/tree", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("MISSION"))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.totals.fuelKg").value(1200))
                .andExpect(jsonPath("$.children[0].type").value("PHASE"))
                .andExpect(jsonPath("$.children[0].data.from").value("EARTH"))
                .andExpect(jsonPath("$.children[0].data.to").value("LEO"))
                .andExpect(jsonPath("$.children[0].data.status").value("PLANNED"))
                .andExpect(jsonPath("$.children[0].children[0].type").value("MANEUVER"))
                .andExpect(jsonPath("$.children[0].children[0].children[0].type").value("FUEL"))
                .andExpect(jsonPath("$.children[0].children[0].children[0].data.kg").value(1200))
                .andExpect(jsonPath("$.children[0].children[0].children[1].type").value("DELTA_V"));
    }

    @Test
    void theDepthParameterCutsTheTreeButKeepsTheChildCounts() throws Exception {
        long id = missionWithAscent(5000);

        mvc.perform(get("/api/missions/{id}/tree", id).param("depth", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.children.length()").value(1))
                .andExpect(jsonPath("$.children[0].children.length()").value(0))
                .andExpect(jsonPath("$.children[0].childCount").value(1));
    }

    @Test
    void aDepthBelowOneIsABadRequest() throws Exception {
        long id = missionWithAscent(5000);

        mvc.perform(get("/api/missions/{id}/tree", id).param("depth", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("depth must be greater than 0"));
        mvc.perform(get("/api/missions/{id}/tree", id).param("depth", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("depth must be greater than 0"));
    }

    @Test
    void aBadDepthIsRejectedBeforeTheMissionIsLookedUp() throws Exception {
        mvc.perform(get("/api/missions/{id}/tree", 9999).param("depth", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("depth must be greater than 0"));
    }

    @Test
    void aDepthThatIsNotAWholeNumberIsABadRequestWithAClearMessage() throws Exception {
        long id = missionWithAscent(5000);

        mvc.perform(get("/api/missions/{id}/tree", id).param("depth", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("depth must be a whole number"));
        mvc.perform(get("/api/missions/{id}/tree", id).param("depth", "1.5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("depth must be a whole number"));
    }

    @Test
    void aMissionIdThatIsNotANumberIsABadRequest() throws Exception {
        mvc.perform(get("/api/missions/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("id must be a whole number"));
    }

    @Test
    void theSummaryOfAFeasibleMissionHasNoExceededPoints() throws Exception {
        long id = missionWithAscent(5000);

        mvc.perform(get("/api/missions/{id}/summary", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totals.fuelKg").value(1200))
                .andExpect(jsonPath("$.totals.deltaVMps").value(9400))
                .andExpect(jsonPath("$.feasible").value(true))
                .andExpect(jsonPath("$.fuelExceededAtManeuverId").value((Object) null))
                .andExpect(jsonPath("$.deltaVExceededAtManeuverId").value((Object) null));
    }

    @Test
    void theSummaryNamesTheManeuverWhereTheFuelBudgetIsFirstPassed() throws Exception {
        long id = missionWithAscent(1000);

        mvc.perform(get("/api/missions/{id}/summary", id))
                .andExpect(jsonPath("$.feasible").value(false))
                .andExpect(jsonPath("$.fuelExceededAtManeuverId").value(savedAscent.getId()))
                .andExpect(jsonPath("$.deltaVExceededAtManeuverId").value((Object) null));
    }

    @Test
    void theViewIsTheIndentedTextOfTheTree() throws Exception {
        long id = missionWithAscent(5000);

        mvc.perform(get("/api/missions/{id}/view", id))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/plain")))
                .andExpect(content().string(containsString("Mission: Demo")))
                .andExpect(content().string(containsString("Phase: Launch")))
                .andExpect(content().string(containsString("Maneuver: Ascent")));
    }

    @Test
    void treeSummaryAndViewOfAnUnknownMissionAreNotFound() throws Exception {
        mvc.perform(get("/api/missions/{id}/tree", 9999)).andExpect(status().isNotFound());
        mvc.perform(get("/api/missions/{id}/summary", 9999)).andExpect(status().isNotFound());
        mvc.perform(get("/api/missions/{id}/view", 9999)).andExpect(status().isNotFound());
    }

    private static long idOf(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }
}
