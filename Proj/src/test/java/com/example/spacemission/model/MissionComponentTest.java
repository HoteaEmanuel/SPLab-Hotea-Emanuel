package com.example.spacemission.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MissionComponentTest {

    private Mission buildMission() {
        Mission mission = new Mission("Artemis Demo", 3500, 15500);

        Phase launch = new Phase("Launch", Location.EARTH, Location.LEO);
        Maneuver ascent = new Maneuver("Ascent burn");
        ascent.addItem(new Fuel(1200.0));
        ascent.addItem(new DeltaV(9400.0));
        ascent.addItem(new Duration(0.15));
        ascent.addItem(new Note("Max-Q at T+70s"));
        launch.addManeuver(ascent);

        Phase transfer = new Phase("Lunar transfer", Location.LEO, Location.LLO);
        Maneuver tli = new Maneuver("Trans-lunar injection");
        tli.addItem(new Diagram(DiagramKind.TRANSFER, "Leave Earth orbit"));
        transfer.addManeuver(tli);

        mission.addPhase(launch);
        mission.addPhase(transfer);
        return mission;
    }

    private void walk(MissionComponent node, int depth, List<String> out) {
        out.add("  ".repeat(depth) + node.getName());
        for (MissionComponent child : node.getChildren()) {
            walk(child, depth + 1, out);
        }
    }

    @Test
    void walksTheWholeTreeThroughTheInterfaceOnly() {
        MissionComponent root = buildMission();
        List<String> lines = new ArrayList<>();

        walk(root, 0, lines);

        assertThat(lines).containsExactly(
                "Artemis Demo",
                "  Launch",
                "    Ascent burn",
                "      Fuel 1200.0 kg",
                "      Delta-v 9400.0 m/s",
                "      Duration 0.15 h",
                "      Max-Q at T+70s",
                "  Lunar transfer",
                "    Trans-lunar injection",
                "      Diagram TRANSFER");
    }

    @Test
    void leavesHaveNoChildren() {
        Maneuver maneuver = new Maneuver("Burn");
        maneuver.addItem(new Fuel(10.0));
        maneuver.addItem(new Note("n"));

        assertThat(maneuver.getChildren()).allSatisfy(item ->
                assertThat(item.getChildren()).isEmpty());
    }

    @Test
    void childrenCannotBeChangedThroughTheInterface() {
        MissionComponent mission = buildMission();

        assertThat(mission.getChildren()).hasSize(2);
        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class,
                () -> ((List<MissionComponent>) mission.getChildren()).clear());
    }
}
