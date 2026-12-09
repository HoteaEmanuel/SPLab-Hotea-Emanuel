package com.example.spacemission.controller;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import com.example.spacemission.repository.MissionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Base probability 0.5: FREQUENT doubles it to 1 (every first visit is hit), OFF makes it 0.
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:incidentratetest",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "demo.seed=false",
        "simulation.incident-probability=0.5",
        "simulation.max-incidents=10"})
@AutoConfigureMockMvc
class IncidentRateControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private MissionRepository missions;
    @Autowired
    private NodeFactory factory;

    private long missionId;

    @BeforeEach
    void setUp() {
        missions.deleteAll();
        Mission mission = new Mission("Rated", 100000, 100000);
        Phase phase = factory.addPhase(mission, "Launch", Location.EARTH, Location.LEO);
        for (String name : new String[] {"A", "B", "C", "D"}) {
            Maneuver maneuver = factory.addManeuver(phase, name);
            factory.addItem(maneuver, "fuel", Map.of("kg", 10.0));
        }
        missions.save(mission);
        missionId = mission.getId();
    }

    private ResultActions rate() throws Exception {
        return mvc.perform(get("/api/missions/{id}/simulation/incident-rate", missionId));
    }

    private ResultActions setRate(String json) throws Exception {
        return mvc.perform(put("/api/missions/{id}/simulation/incident-rate", missionId)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private void stepThroughAll() throws Exception {
        for (int i = 0; i < 4; i++) {
            mvc.perform(post("/api/missions/{id}/simulation/step", missionId)).andExpect(status().isOk());
        }
    }

    @Test
    void theRateIsNormalUntilChanged() throws Exception {
        rate().andExpect(status().isOk()).andExpect(jsonPath("$.rate").value("NORMAL"));
    }

    @Test
    void aChosenRateIsKept() throws Exception {
        setRate("{\"rate\":\"RARE\"}").andExpect(status().isOk()).andExpect(jsonPath("$.rate").value("RARE"));
        rate().andExpect(jsonPath("$.rate").value("RARE"));
    }

    @Test
    void frequentHitsEveryManeuver() throws Exception {
        setRate("{\"rate\":\"FREQUENT\"}").andExpect(status().isOk());
        stepThroughAll();
        mvc.perform(get("/api/missions/{id}/simulation", missionId))
                .andExpect(jsonPath("$.incidents", hasSize(greaterThan(0))));
    }

    @Test
    void offNeverHitsAnything() throws Exception {
        setRate("{\"rate\":\"OFF\"}").andExpect(status().isOk());
        stepThroughAll();
        mvc.perform(get("/api/missions/{id}/simulation", missionId))
                .andExpect(jsonPath("$.incidents", hasSize(0)));
    }

    @Test
    void theRateCannotChangeWhileARunIsUnderWay() throws Exception {
        mvc.perform(post("/api/missions/{id}/simulation/step", missionId)).andExpect(status().isOk());
        setRate("{\"rate\":\"OFF\"}").andExpect(status().isConflict());
        rate().andExpect(jsonPath("$.rate").value("NORMAL"));
    }

    @Test
    void theRateCanChangeAgainAfterTheMissionIsReset() throws Exception {
        mvc.perform(post("/api/missions/{id}/simulation/step", missionId)).andExpect(status().isOk());
        mvc.perform(post("/api/missions/{id}/simulation/stop", missionId)).andExpect(status().isNoContent());
        setRate("{\"rate\":\"OFF\"}").andExpect(status().isOk());
    }

    @Test
    void unknownMissionIs404() throws Exception {
        mvc.perform(get("/api/missions/9999/simulation/incident-rate")).andExpect(status().isNotFound());
        mvc.perform(put("/api/missions/9999/simulation/incident-rate")
                .contentType(MediaType.APPLICATION_JSON).content("{\"rate\":\"OFF\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void aMissingOrUnknownRateIs400() throws Exception {
        setRate("{}").andExpect(status().isBadRequest());
        setRate("{\"rate\":\"SOMETIMES\"}").andExpect(status().isBadRequest());
    }
}
