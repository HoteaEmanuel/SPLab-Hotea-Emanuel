package com.example.spacemission.controller;

import com.example.spacemission.model.Location;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LocationControllerTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new LocationController()).build();

    @Test
    void everyLocationIsListedInDeclarationOrder() throws Exception {
        mvc.perform(get("/api/locations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(Location.values().length))
                .andExpect(jsonPath("$[0].code").value("EARTH"))
                .andExpect(jsonPath("$[1].code").value("LEO"));
    }

    @Test
    void anEntryCarriesItsLabelKindAndParent() throws Exception {
        mvc.perform(get("/api/locations"))
                .andExpect(jsonPath("$[?(@.code=='LEO')].label").value("Low Earth orbit"))
                .andExpect(jsonPath("$[?(@.code=='LEO')].kind").value("ORBIT"))
                .andExpect(jsonPath("$[?(@.code=='LEO')].parent").value("EARTH"))
                .andExpect(jsonPath("$[?(@.code=='MARS')].kind").value("BODY"))
                .andExpect(jsonPath("$[?(@.code=='MARS')].parent").value((Object) null))
                .andExpect(jsonPath("$[?(@.code=='LMO')].parent").value("MARS"));
    }

    @Test
    void everyParentCodeIsItselfInTheList() throws Exception {
        String body = mvc.perform(get("/api/locations")).andReturn().getResponse().getContentAsString();

        List<String> codes = JsonPath.read(body, "$[*].code");
        List<String> parents = JsonPath.read(body, "$[?(@.parent != null)].parent");

        assertThat(parents).isNotEmpty();
        assertThat(codes).containsAll(parents);
    }
}
