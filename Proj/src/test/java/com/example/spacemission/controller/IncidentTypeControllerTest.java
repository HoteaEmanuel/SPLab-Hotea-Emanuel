package com.example.spacemission.controller;

import com.example.spacemission.simulation.IncidentType;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class IncidentTypeControllerTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new IncidentTypeController()).build();

    @Test
    void everyKindOfIncidentIsListed() throws Exception {
        mvc.perform(get("/api/incident-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(IncidentType.values().length))
                .andExpect(jsonPath("$[0].code").value("SENSOR_FAULT"));
    }

    @Test
    void anEntryCarriesItsSeverityMessageAndLosses() throws Exception {
        mvc.perform(get("/api/incident-types"))
                .andExpect(jsonPath("$[?(@.code=='FUEL_LEAK')].severity").value("WARNING"))
                .andExpect(jsonPath("$[?(@.code=='FUEL_LEAK')].message").value("Slow fuel leak in the main tank"))
                .andExpect(jsonPath("$[?(@.code=='FUEL_LEAK')].fuelLossKg").value(80.0))
                .andExpect(jsonPath("$[?(@.code=='GUIDANCE_DRIFT')].deltaVLossMps").value(50.0))
                .andExpect(jsonPath("$[?(@.code=='ENGINE_FAILURE')].severity").value("CRITICAL"));
    }
}
