package com.example.spacemission.api;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Mission;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:missionapitest",
        "spring.jpa.hibernate.ddl-auto=create-drop"})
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

    private static long idOf(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }
}
