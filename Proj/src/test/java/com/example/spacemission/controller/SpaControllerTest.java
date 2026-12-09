package com.example.spacemission.controller;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SpaControllerTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new SpaController()).build();

    @Test
    void aMissionPageIsServedByTheReactApp() throws Exception {
        mvc.perform(get("/missions/12"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
    }

    @Test
    void theHelpPageIsServedByTheReactApp() throws Exception {
        mvc.perform(get("/help"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
    }

    @Test
    void aNonNumericIdIsNotForwarded() throws Exception {
        mvc.perform(get("/missions/abc")).andExpect(status().isNotFound());
    }
}
