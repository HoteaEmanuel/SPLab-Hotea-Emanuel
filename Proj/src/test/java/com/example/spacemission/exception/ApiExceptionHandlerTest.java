package com.example.spacemission.exception;

import com.example.spacemission.command.NodeNotFoundException;
import com.example.spacemission.model.PhaseStatus;
import com.example.spacemission.service.HistoryEmptyException;
import com.example.spacemission.service.MissionBusyException;
import com.example.spacemission.simulation.SimulationStateException;
import com.example.spacemission.state.IllegalPhaseTransitionException;
import com.example.spacemission.validation.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiExceptionHandlerTest {

    @RestController
    static class ThrowingController {

        @GetMapping("/missing")
        void missing() {
            throw new NodeNotFoundException("Phase", 42);
        }

        @GetMapping("/invalid")
        void invalid() {
            throw new ValidationException("BudgetHandler", "Fuel budget exceeded");
        }

        @GetMapping("/locked")
        void locked() {
            throw new IllegalPhaseTransitionException(PhaseStatus.ACTIVE, "edit");
        }

        @GetMapping("/busy")
        void busy() {
            throw new MissionBusyException();
        }

        @GetMapping("/nothing")
        void nothing() {
            throw new HistoryEmptyException("undo");
        }

        @GetMapping("/simulation")
        void simulation() {
            throw new SimulationStateException("The mission has no maneuvers to simulate");
        }

        @GetMapping("/bug")
        void bug() {
            throw new IllegalStateException("something went wrong inside");
        }

        @GetMapping("/bad")
        void bad() {
            throw new IllegalArgumentException("Unknown item type: engine");
        }
    }

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void unknownNodeBecomesNotFound() throws Exception {
        mvc.perform(get("/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Phase not found: 42"))
                .andExpect(jsonPath("$.rule").doesNotExist());
    }

    @Test
    void validationFailureBecomesUnprocessableWithTheRuleName() throws Exception {
        mvc.perform(get("/invalid"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message").value("Fuel budget exceeded"))
                .andExpect(jsonPath("$.rule").value("BudgetHandler"));
    }

    @Test
    void illegalPhaseTransitionBecomesConflict() throws Exception {
        mvc.perform(get("/locked"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Cannot edit a phase that is ACTIVE"))
                .andExpect(jsonPath("$.rule").doesNotExist());
    }

    @Test
    void aMissionThatIsUnderWayBecomesConflict() throws Exception {
        mvc.perform(get("/busy"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Reset the mission before editing"))
                .andExpect(jsonPath("$.rule").doesNotExist());
    }

    @Test
    void anErrorIsStillJsonWhenTheClientAsksForAnEventStream() throws Exception {
        mvc.perform(get("/busy").accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("Reset the mission before editing"));
    }

    @Test
    void anEmptyHistoryBecomesConflict() throws Exception {
        mvc.perform(get("/nothing"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Nothing to undo"));
    }

    @Test
    void aSimulationThatCannotDoThatBecomesConflict() throws Exception {
        mvc.perform(get("/simulation"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("The mission has no maneuvers to simulate"))
                .andExpect(jsonPath("$.rule").doesNotExist());
    }

    @Test
    void aPlainIllegalStateExceptionIsNotHiddenAsAConflict() {
        assertThatThrownBy(() -> mvc.perform(get("/bug")))
                .hasCauseInstanceOf(IllegalStateException.class)
                .hasRootCauseMessage("something went wrong inside");
    }

    @Test
    void malformedInputBecomesBadRequest() throws Exception {
        mvc.perform(get("/bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Unknown item type: engine"));
    }
}
