package com.example.spacemission.validation;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValidationChainTest {

    private final NodeFactory factory = new NodeFactory();
    private final ValidationHandler chain = new ValidationConfig().validationChain();

    private Mission mission;
    private Maneuver maneuver;

    private void givenMissionWithBudgets(double fuelKg, double deltaVMps) {
        mission = new Mission("Demo", fuelKg, deltaVMps);
        Phase phase = factory.addPhase(mission, "Launch", Location.EARTH, Location.LEO);
        maneuver = factory.addManeuver(phase, "Ascent");
    }

    private void validatePhase(String name, Location from, Location to) {
        chain.handle(ValidationRequest.addPhase(mission, factory.createPhase(name, from, to)));
    }

    private void validateItem(String type, Map<String, Object> params) {
        chain.handle(ValidationRequest.addItem(mission, factory.createItem(type, params)));
    }

    @Test
    void acceptsValidPhasesAndItems() {
        givenMissionWithBudgets(1000, 5000);

        assertThatCode(() -> validatePhase("Transfer", Location.LEO, Location.LLO)).doesNotThrowAnyException();
        assertThatCode(() -> validateItem("fuel", Map.of("kg", 400))).doesNotThrowAnyException();
        assertThatCode(() -> validateItem("delta_v", Map.of("mps", 2000))).doesNotThrowAnyException();
        assertThatCode(() -> validateItem("note", Map.of("text", "anything"))).doesNotThrowAnyException();
    }

    @Test
    void rejectsAPhaseThatGoesNowhere() {
        givenMissionWithBudgets(1000, 5000);

        assertThatThrownBy(() -> validatePhase("Loop", Location.LEO, Location.LEO))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("rule", "DistinctLocationsHandler")
                .hasMessageContaining("LEO");
    }

    @Test
    void rejectsADuplicatePhaseNameIgnoringCaseAndSpaces() {
        givenMissionWithBudgets(1000, 5000);

        assertThatThrownBy(() -> validatePhase("  launch ", Location.LEO, Location.LLO))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("rule", "UniquePhaseNameHandler");
    }

    @Test
    void rejectsNonPositiveAmounts() {
        givenMissionWithBudgets(1000, 5000);

        assertThatThrownBy(() -> validateItem("fuel", Map.of("kg", 0)))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("rule", "PositiveAmountHandler")
                .hasMessageContaining("Fuel");
        assertThatThrownBy(() -> validateItem("delta_v", Map.of("mps", -5)))
                .isInstanceOf(ValidationException.class).hasMessageContaining("Delta-v");
        assertThatThrownBy(() -> validateItem("duration", Map.of("hours", -0.1)))
                .isInstanceOf(ValidationException.class).hasMessageContaining("Duration");
        assertThatThrownBy(() -> validateItem("fuel", Map.of("kg", Double.NaN)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void rejectsFuelThatWouldPassTheMissionBudget() {
        givenMissionWithBudgets(1000, 5000);
        factory.addItem(maneuver, "fuel", Map.of("kg", 700));

        assertThatThrownBy(() -> validateItem("fuel", Map.of("kg", 400)))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("rule", "BudgetHandler")
                .hasMessageContaining("Fuel budget exceeded");
        assertThatCode(() -> validateItem("fuel", Map.of("kg", 300))).doesNotThrowAnyException();
    }

    @Test
    void rejectsDeltaVThatWouldPassTheMissionBudget() {
        givenMissionWithBudgets(1000, 5000);
        factory.addItem(maneuver, "delta_v", Map.of("mps", 4500));

        assertThatThrownBy(() -> validateItem("delta_v", Map.of("mps", 600)))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("rule", "BudgetHandler")
                .hasMessageContaining("Delta-v budget exceeded");
    }

    @Test
    void firstFailingRuleStopsTheChain() {
        givenMissionWithBudgets(1000, 5000);

        assertThatThrownBy(() -> validateItem("fuel", Map.of("kg", -5000)))
                .hasFieldOrPropertyWithValue("rule", "PositiveAmountHandler");
    }

    @Test
    void handlersRunInTheOrderTheyAreLinked() {
        List<String> order = new ArrayList<>();
        ValidationHandler first = recorder("first", order, false);
        ValidationHandler second = recorder("second", order, false);
        ValidationHandler third = recorder("third", order, false);
        first.then(second).then(third);

        first.handle(ValidationRequest.addPhase(new Mission("m", 1, 1), new Phase("p", Location.EARTH, Location.LEO)));

        assertThat(order).containsExactly("first", "second", "third");
    }

    @Test
    void aFailingHandlerPreventsTheNextOnesFromRunning() {
        List<String> order = new ArrayList<>();
        ValidationHandler first = recorder("first", order, false);
        ValidationHandler second = recorder("second", order, true);
        ValidationHandler third = recorder("third", order, false);
        first.then(second).then(third);

        assertThatThrownBy(() -> first.handle(
                ValidationRequest.addPhase(new Mission("m", 1, 1), new Phase("p", Location.EARTH, Location.LEO))))
                .isInstanceOf(ValidationException.class);

        assertThat(order).containsExactly("first", "second");
    }

    private ValidationHandler recorder(String name, List<String> order, boolean failing) {
        return new ValidationHandler() {
            @Override
            protected void check(ValidationRequest request) {
                order.add(name);
                if (failing) {
                    fail(name + " failed");
                }
            }
        };
    }
}
