package com.example.spacemission.visitor;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.DeltaV;
import com.example.spacemission.model.Diagram;
import com.example.spacemission.model.DiagramKind;
import com.example.spacemission.model.Duration;
import com.example.spacemission.model.Fuel;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.MissionComponent;
import com.example.spacemission.model.Note;
import com.example.spacemission.model.Phase;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TreeViewVisitorTest {

    private final NodeFactory factory = new NodeFactory();

    private Mission sampleMission() {
        Mission mission = new Mission("Artemis Demo", 3500, 15500);

        Phase launch = factory.addPhase(mission, "Launch", Location.EARTH, Location.LEO);
        Maneuver ascent = factory.addManeuver(launch, "Ascent burn");
        factory.addItem(ascent, "fuel", Map.of("kg", 1200));
        factory.addItem(ascent, "delta_v", Map.of("mps", 9400));
        factory.addItem(ascent, "duration", Map.of("hours", 0.15));
        factory.addItem(ascent, "note", Map.of("text", "Max-Q at T+70s"));

        Phase transfer = factory.addPhase(mission, "Lunar transfer", Location.LEO, Location.LLO);
        Maneuver tli = factory.addManeuver(transfer, "Trans-lunar injection");
        factory.addItem(tli, "diagram", Map.of("kind", "TRANSFER", "caption", "Leave Earth orbit"));
        factory.addItem(tli, "diagram", Map.of("kind", "FLYBY"));
        return mission;
    }

    @Test
    void printsTheWholeTreeIndented() {
        TreeViewVisitor view = new TreeViewVisitor();

        sampleMission().accept(view);

        assertThat(view.getResult()).isEqualTo("""
                Mission: Artemis Demo (fuel 3500 kg, Δv 15500 m/s)
                  Phase: Launch [EARTH → LEO, PLANNED]
                    Maneuver: Ascent burn
                      Fuel 1200 kg
                      Delta-v 9400 m/s
                      Duration 0.15 h
                      Note: Max-Q at T+70s
                  Phase: Lunar transfer [LEO → LLO, PLANNED]
                    Maneuver: Trans-lunar injection
                      Diagram: TRANSFER - Leave Earth orbit
                      Diagram: FLYBY
                """);
    }

    @Test
    void canStartFromAnyNode() {
        Mission mission = sampleMission();
        TreeViewVisitor view = new TreeViewVisitor();

        mission.getPhases().get(0).getManeuvers().get(0).accept(view);

        assertThat(view.getResult()).startsWith("Maneuver: Ascent burn\n  Fuel 1200 kg\n");
    }

    @Test
    void emptyCompositesPrintOnlyTheirOwnLine() {
        Mission mission = new Mission("Empty", 10.5, 20);
        TreeViewVisitor view = new TreeViewVisitor();

        mission.accept(view);

        assertThat(view.getResult()).isEqualTo("Mission: Empty (fuel 10.5 kg, Δv 20 m/s)\n");
    }

    @Test
    void everyNodeTypeCallsItsOwnVisitOverload() {
        List<String> seen = new ArrayList<>();
        MissionVisitor recorder = new MissionVisitor() {
            public void visit(Mission m) { seen.add("Mission"); }
            public void visit(Phase p) { seen.add("Phase"); }
            public void visit(Maneuver m) { seen.add("Maneuver"); }
            public void visit(Note n) { seen.add("Note"); }
            public void visit(Diagram d) { seen.add("Diagram"); }
            public void visit(Fuel f) { seen.add("Fuel"); }
            public void visit(DeltaV d) { seen.add("DeltaV"); }
            public void visit(Duration d) { seen.add("Duration"); }
        };
        List<MissionComponent> nodes = List.of(
                new Mission("m", 1, 1),
                new Phase("p", Location.EARTH, Location.LEO),
                new Maneuver("x"),
                new Note("n"),
                new Diagram(DiagramKind.LANDING, null),
                new Fuel(1),
                new DeltaV(1),
                new Duration(1));

        nodes.forEach(node -> node.accept(recorder));

        assertThat(seen).containsExactly("Mission", "Phase", "Maneuver", "Note", "Diagram", "Fuel", "DeltaV", "Duration");
    }
}
