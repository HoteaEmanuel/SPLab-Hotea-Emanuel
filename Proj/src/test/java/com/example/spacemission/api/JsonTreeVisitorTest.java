package com.example.spacemission.api;

import com.example.spacemission.dto.TreeNode;
import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.DiagramKind;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import com.example.spacemission.model.PhaseStatus;
import com.example.spacemission.repository.MissionRepository;
import com.example.spacemission.visitor.SummaryVisitor;
import com.example.spacemission.visitor.Totals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(NodeFactory.class)
class JsonTreeVisitorTest {

    @Autowired
    private NodeFactory factory;
    @Autowired
    private MissionRepository missions;

    private Mission mission;
    private Phase launch;
    private Maneuver ascent;

    @BeforeEach
    void setUp() {
        Mission unsaved = new Mission("Demo", 5000, 20000);
        launch = factory.addPhase(unsaved, "Launch", Location.EARTH, Location.LEO);
        ascent = factory.addManeuver(launch, "Ascent");
        factory.addItem(ascent, "fuel", Map.of("kg", 1200));
        factory.addItem(ascent, "delta_v", Map.of("mps", 9400));
        factory.addItem(ascent, "duration", Map.of("hours", 0.25));
        factory.addItem(ascent, "note", Map.of("text", "Max-Q at 60 s"));
        factory.addItem(ascent, "diagram", Map.of("kind", "orbit_insertion"));
        Maneuver tli = factory.addManeuver(factory.addPhase(unsaved, "Transfer", Location.LEO, Location.LLO), "TLI");
        factory.addItem(tli, "fuel", Map.of("kg", 800));
        mission = missions.saveAndFlush(unsaved);
    }

    private TreeNode tree(int depth) {
        SummaryVisitor summary = new SummaryVisitor();
        mission.accept(summary);
        JsonTreeVisitor visitor = new JsonTreeVisitor(summary.getSummary(), depth);
        mission.accept(visitor);
        return visitor.getResult();
    }

    @Test
    void theFullTreeFollowsTheMissionStructureWithIds() {
        TreeNode root = tree(3);

        assertThat(root.type()).isEqualTo(TreeNode.Type.MISSION);
        assertThat(root.id()).isEqualTo(mission.getId());
        assertThat(root.name()).isEqualTo("Demo");
        assertThat(root.data()).containsEntry("fuelCapacityKg", 5000.0).containsEntry("deltaVBudgetMps", 20000.0);
        assertThat(root.children()).extracting(TreeNode::name).containsExactly("Launch", "Transfer");
        TreeNode launchNode = root.children().get(0);
        assertThat(launchNode.type()).isEqualTo(TreeNode.Type.PHASE);
        assertThat(launchNode.id()).isEqualTo(launch.getId());
        TreeNode ascentNode = launchNode.children().get(0);
        assertThat(ascentNode.type()).isEqualTo(TreeNode.Type.MANEUVER);
        assertThat(ascentNode.id()).isEqualTo(ascent.getId());
        assertThat(ascentNode.children()).extracting(TreeNode::type).containsExactly(
                TreeNode.Type.FUEL, TreeNode.Type.DELTA_V, TreeNode.Type.DURATION,
                TreeNode.Type.NOTE, TreeNode.Type.DIAGRAM);
        assertThat(ascentNode.children()).allSatisfy(item -> {
            assertThat(item.children()).isEmpty();
            assertThat(item.childCount()).isZero();
        });
    }

    @Test
    void everyNodeCarriesItsOwnFieldsInData() {
        TreeNode root = tree(3);

        TreeNode launchNode = root.children().get(0);
        assertThat(launchNode.data()).containsEntry("from", Location.EARTH)
                .containsEntry("to", Location.LEO).containsEntry("status", PhaseStatus.PLANNED);
        assertThat(launchNode.children().get(0).data()).isEmpty();
        Map<TreeNode.Type, Map<String, Object>> items = new java.util.EnumMap<>(TreeNode.Type.class);
        launchNode.children().get(0).children().forEach(item -> items.put(item.type(), item.data()));
        assertThat(items.get(TreeNode.Type.FUEL)).isEqualTo(Map.of("kg", 1200.0));
        assertThat(items.get(TreeNode.Type.DELTA_V)).isEqualTo(Map.of("mps", 9400.0));
        assertThat(items.get(TreeNode.Type.DURATION)).isEqualTo(Map.of("hours", 0.25));
        assertThat(items.get(TreeNode.Type.NOTE)).isEqualTo(Map.of("text", "Max-Q at 60 s"));
        assertThat(items.get(TreeNode.Type.DIAGRAM)).containsEntry("kind", DiagramKind.ORBIT_INSERTION)
                .containsEntry("caption", null);
    }

    @Test
    void everyNodeCarriesTheTotalsOfItsSubtree() {
        TreeNode root = tree(3);

        assertThat(root.totals()).isEqualTo(new Totals(2000, 9400, 0.25));
        assertThat(root.children().get(0).totals()).isEqualTo(new Totals(1200, 9400, 0.25));
        assertThat(root.children().get(1).totals()).isEqualTo(new Totals(800, 0, 0));
        TreeNode fuel = root.children().get(0).children().get(0).children().get(0);
        assertThat(fuel.totals()).isEqualTo(new Totals(1200, 0, 0));
    }

    @Test
    void depthOneStopsAtThePhasesButStillCountsTheirManeuvers() {
        TreeNode root = tree(1);

        assertThat(root.children()).hasSize(2);
        assertThat(root.childCount()).isEqualTo(2);
        TreeNode launchNode = root.children().get(0);
        assertThat(launchNode.children()).isEmpty();
        assertThat(launchNode.childCount()).isEqualTo(1);
        assertThat(launchNode.totals()).isEqualTo(new Totals(1200, 9400, 0.25));
    }

    @Test
    void depthTwoStopsAtTheManeuversButStillCountsTheirItems() {
        TreeNode root = tree(2);

        TreeNode ascentNode = root.children().get(0).children().get(0);
        assertThat(ascentNode.children()).isEmpty();
        assertThat(ascentNode.childCount()).isEqualTo(5);
    }

    @Test
    void depthZeroIsJustTheMission() {
        TreeNode root = tree(0);

        assertThat(root.children()).isEmpty();
        assertThat(root.childCount()).isEqualTo(2);
        assertThat(root.totals()).isEqualTo(new Totals(2000, 9400, 0.25));
    }

    @Test
    void aDeeperDepthThanTheTreeJustGivesTheWholeTree() {
        assertThat(tree(99)).isEqualTo(tree(3));
    }

    @Test
    void aMissionWithoutPhasesIsASingleNode() {
        Mission empty = missions.saveAndFlush(new Mission("Empty", 1, 1));
        SummaryVisitor summary = new SummaryVisitor();
        empty.accept(summary);
        JsonTreeVisitor visitor = new JsonTreeVisitor(summary.getSummary(), 3);

        empty.accept(visitor);

        assertThat(visitor.getResult().children()).isEmpty();
        assertThat(visitor.getResult().childCount()).isZero();
        assertThat(visitor.getResult().totals()).isEqualTo(Totals.ZERO);
    }

    @Test
    void aNegativeDepthIsRejected() {
        assertThatThrownBy(() -> new JsonTreeVisitor(new SummaryVisitor().getSummary(), -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
