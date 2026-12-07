package com.example.spacemission.factory;

import com.example.spacemission.model.DeltaV;
import com.example.spacemission.model.Diagram;
import com.example.spacemission.model.DiagramKind;
import com.example.spacemission.model.Duration;
import com.example.spacemission.model.Fuel;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.ManeuverItem;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Note;
import com.example.spacemission.model.Phase;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NodeFactoryTest {

    private final NodeFactory factory = new NodeFactory();

    @Test
    void createsEachItemType() {
        assertThat(factory.createItem("fuel", Map.of("kg", 1200))).isInstanceOfSatisfying(Fuel.class,
                f -> assertThat(f.getKg()).isEqualTo(1200.0));
        assertThat(factory.createItem("delta_v", Map.of("mps", 9400.5))).isInstanceOfSatisfying(DeltaV.class,
                d -> assertThat(d.getMps()).isEqualTo(9400.5));
        assertThat(factory.createItem("duration", Map.of("hours", 0.15))).isInstanceOfSatisfying(Duration.class,
                d -> assertThat(d.getHours()).isEqualTo(0.15));
        assertThat(factory.createItem("note", Map.of("text", "Max-Q"))).isInstanceOfSatisfying(Note.class,
                n -> assertThat(n.getText()).isEqualTo("Max-Q"));
        assertThat(factory.createItem("diagram", Map.of("kind", "TRANSFER", "caption", "Leave orbit")))
                .isInstanceOfSatisfying(Diagram.class, d -> {
                    assertThat(d.getKind()).isEqualTo(DiagramKind.TRANSFER);
                    assertThat(d.getCaption()).isEqualTo("Leave orbit");
                });
    }

    @Test
    void typeNameIsCaseAndSeparatorTolerant() {
        assertThat(factory.createItem("Delta-V", Map.of("mps", 1))).isInstanceOf(DeltaV.class);
        assertThat(factory.createItem(" FUEL ", Map.of("kg", 1))).isInstanceOf(Fuel.class);
    }

    @Test
    void diagramCaptionIsOptional() {
        Diagram diagram = (Diagram) factory.createItem("diagram", Map.of("kind", "landing"));

        assertThat(diagram.getKind()).isEqualTo(DiagramKind.LANDING);
        assertThat(diagram.getCaption()).isNull();
    }

    @Test
    void rejectsUnknownOrMissingType() {
        assertThatThrownBy(() -> factory.createItem("engine", Map.of()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Unknown item type: engine");
        assertThatThrownBy(() -> factory.createItem(null, Map.of()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("required");
    }

    @Test
    void rejectsMissingOrWrongParameters() {
        assertThatThrownBy(() -> factory.createItem("fuel", Map.of()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Missing parameter: kg");
        assertThatThrownBy(() -> factory.createItem("fuel", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Missing parameter: kg");
        Map<String, Object> nullValue = new HashMap<>();
        nullValue.put("kg", null);
        assertThatThrownBy(() -> factory.createItem("fuel", nullValue))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Missing parameter: kg");
        assertThatThrownBy(() -> factory.createItem("fuel", Map.of("kg", "lots")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("must be a number");
        assertThatThrownBy(() -> factory.createItem("diagram", Map.of("kind", "WARP")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Unknown diagram kind: WARP");
    }

    @Test
    void addMethodsCreateAndAttachToTheParent() {
        Mission mission = new Mission("Demo", 1000, 5000);

        Phase phase = factory.addPhase(mission, "Launch", Location.EARTH, Location.LEO);
        Maneuver maneuver = factory.addManeuver(phase, "Ascent");
        ManeuverItem item = factory.addItem(maneuver, "fuel", Map.of("kg", 300));

        assertThat(mission.getChildren()).containsExactly(phase);
        assertThat(phase.getMission()).isSameAs(mission);
        assertThat(phase.getFromLocation()).isEqualTo(Location.EARTH);
        assertThat(phase.getChildren()).containsExactly(maneuver);
        assertThat(maneuver.getPhase()).isSameAs(phase);
        assertThat(maneuver.getChildren()).containsExactly(item);
        assertThat(item.getManeuver()).isSameAs(maneuver);
    }

    @Test
    void failedAddLeavesTheParentUntouched() {
        Maneuver maneuver = factory.createManeuver("Burn");

        assertThatThrownBy(() -> factory.addItem(maneuver, "fuel", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(maneuver.getChildren()).isEmpty();
    }
}
