package com.example.spacemission.visitor;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.ManeuverItem;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SummaryVisitorTest {

    private final NodeFactory factory = new NodeFactory();

    private Maneuver burn(Phase phase, String name, double fuel, double deltaV, double hours) {
        Maneuver maneuver = factory.addManeuver(phase, name);
        factory.addItem(maneuver, "fuel", Map.of("kg", fuel));
        factory.addItem(maneuver, "delta_v", Map.of("mps", deltaV));
        factory.addItem(maneuver, "duration", Map.of("hours", hours));
        return maneuver;
    }

    private MissionSummary summarize(Mission mission) {
        SummaryVisitor visitor = new SummaryVisitor();
        mission.accept(visitor);
        return visitor.getSummary();
    }

    @Test
    void sumsEveryLevelAndMultipleEntriesPerManeuver() {
        Mission mission = new Mission("Demo", 5000, 20000);
        Phase launch = factory.addPhase(mission, "Launch", Location.EARTH, Location.LEO);
        Maneuver ascent = burn(launch, "Ascent", 1200, 9400, 0.25);
        factory.addItem(ascent, "fuel", Map.of("kg", 300));
        ManeuverItem note = factory.addItem(ascent, "note", Map.of("text", "ignored"));
        Maneuver circularize = burn(launch, "Circularize", 100, 300, 0.5);
        Phase transfer = factory.addPhase(mission, "Transfer", Location.LEO, Location.LLO);
        Maneuver tli = burn(transfer, "TLI", 800, 3150, 0.1);

        MissionSummary summary = summarize(mission);

        assertThat(summary.totalsFor(note)).isEqualTo(Totals.ZERO);
        assertThat(summary.totalsFor(ascent)).isEqualTo(new Totals(1500, 9400, 0.25));
        assertThat(summary.totalsFor(circularize)).isEqualTo(new Totals(100, 300, 0.5));
        assertThat(summary.totalsFor(launch)).isEqualTo(new Totals(1600, 9700, 0.75));
        assertThat(summary.totalsFor(tli)).isEqualTo(new Totals(800, 3150, 0.1));
        assertThat(summary.totalsFor(transfer)).isEqualTo(new Totals(800, 3150, 0.1));
        assertThat(summary.totalsFor(mission).fuelKg()).isEqualTo(2400);
        assertThat(summary.totalsFor(mission).deltaVMps()).isEqualTo(12850);
        assertThat(summary.totalsFor(mission).durationHours()).isEqualTo(0.85, org.assertj.core.data.Offset.offset(1e-9));
    }

    @Test
    void missionWithinBudgetsIsFeasible() {
        Mission mission = new Mission("Ok", 1000, 5000);
        Phase phase = factory.addPhase(mission, "P", Location.EARTH, Location.LEO);
        burn(phase, "B1", 400, 2000, 1);
        burn(phase, "B2", 600, 3000, 1);

        MissionSummary summary = summarize(mission);

        assertThat(summary.isFeasible()).isTrue();
        assertThat(summary.exceededAt(Resource.FUEL)).isEmpty();
        assertThat(summary.exceededAt(Resource.DELTA_V)).isEmpty();
    }

    @Test
    void reportsTheFirstManeuverThatPassesEachBudget() {
        Mission mission = new Mission("Over", 1000, 5000);
        Phase p1 = factory.addPhase(mission, "P1", Location.EARTH, Location.LEO);
        burn(p1, "B1", 300, 4000, 1);
        Maneuver b2 = burn(p1, "B2", 300, 2000, 1);
        Phase p2 = factory.addPhase(mission, "P2", Location.LEO, Location.LLO);
        Maneuver b3 = burn(p2, "B3", 500, 100, 1);
        burn(p2, "B4", 500, 100, 1);

        MissionSummary summary = summarize(mission);

        assertThat(summary.isFeasible()).isFalse();
        assertThat(summary.exceededAt(Resource.DELTA_V)).containsSame(b2);
        assertThat(summary.exceededAt(Resource.FUEL)).containsSame(b3);
    }

    @Test
    void exactlyReachingABudgetIsNotExceeding() {
        Mission mission = new Mission("Edge", 1000, 5000);
        Phase phase = factory.addPhase(mission, "P", Location.EARTH, Location.LEO);
        burn(phase, "B", 1000, 5000, 1);

        assertThat(summarize(mission).isFeasible()).isTrue();
    }

    @Test
    void durationNeverCountsAgainstTheBudgets() {
        Mission mission = new Mission("Long", 1000, 5000);
        Phase phase = factory.addPhase(mission, "P", Location.EARTH, Location.LEO);
        burn(phase, "B", 1, 1, 100000);

        assertThat(summarize(mission).isFeasible()).isTrue();
    }

    @Test
    void emptyMissionHasZeroTotalsAndIsFeasible() {
        Mission mission = new Mission("Empty", 10, 10);

        MissionSummary summary = summarize(mission);

        assertThat(summary.totalsFor(mission)).isEqualTo(Totals.ZERO);
        assertThat(summary.isFeasible()).isTrue();
    }

    @Test
    void summarizingASubtreeGivesTotalsButNoFeasibilityCheck() {
        Mission mission = new Mission("Tiny budget", 1, 1);
        Phase phase = factory.addPhase(mission, "P", Location.EARTH, Location.LEO);
        Maneuver maneuver = burn(phase, "B", 500, 500, 1);
        SummaryVisitor visitor = new SummaryVisitor();

        phase.accept(visitor);
        MissionSummary summary = visitor.getSummary();

        assertThat(summary.totalsFor(phase)).isEqualTo(new Totals(500, 500, 1));
        assertThat(summary.totalsFor(maneuver)).isEqualTo(new Totals(500, 500, 1));
        assertThat(summary.isFeasible()).isTrue();
    }

    @Test
    void totalsForAnUnknownNodeIsRejected() {
        MissionSummary summary = summarize(new Mission("M", 1, 1));

        assertThatThrownBy(() -> summary.totalsFor(new Maneuver("stranger")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("stranger");
    }
}
