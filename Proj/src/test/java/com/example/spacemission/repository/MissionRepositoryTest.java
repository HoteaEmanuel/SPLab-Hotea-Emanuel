package com.example.spacemission.repository;

import com.example.spacemission.model.DeltaV;
import com.example.spacemission.model.Diagram;
import com.example.spacemission.model.DiagramKind;
import com.example.spacemission.model.Duration;
import com.example.spacemission.model.Fuel;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Note;
import com.example.spacemission.model.Phase;
import com.example.spacemission.model.PhaseStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class MissionRepositoryTest {

    @Autowired
    private MissionRepository missionRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Long saveAndDetach(Mission mission) {
        Long id = missionRepository.save(mission).getId();
        entityManager.flush();
        entityManager.clear();
        return id;
    }

    @Test
    void savesAndReloadsFullMissionTree() {
        Mission mission = new Mission("Artemis Demo", 3500, 15500);

        Phase launch = new Phase("Launch", Location.EARTH, Location.LEO);
        Maneuver ascent = new Maneuver("Ascent burn");
        ascent.addItem(new Fuel(1200.0));
        ascent.addItem(new Fuel(300.0));
        ascent.addItem(new DeltaV(9400.0));
        ascent.addItem(new Duration(0.15));
        ascent.addItem(new Note("Max-Q at T+70s"));
        launch.addManeuver(ascent);

        Phase transfer = new Phase("Lunar transfer", Location.LEO, Location.LLO);
        Maneuver tli = new Maneuver("Trans-lunar injection");
        tli.addItem(new DeltaV(3150.0));
        tli.addItem(new Diagram(DiagramKind.TRANSFER, "Leave Earth orbit"));
        transfer.addManeuver(tli);

        mission.addPhase(launch);
        mission.addPhase(transfer);

        Mission reloaded = missionRepository.findById(saveAndDetach(mission)).orElseThrow();

        assertThat(reloaded.getName()).isEqualTo("Artemis Demo");
        assertThat(reloaded.getFuelCapacityKg()).isEqualTo(3500);
        assertThat(reloaded.getDeltaVBudgetMps()).isEqualTo(15500);
        assertThat(reloaded.getPhases()).extracting(Phase::getName)
                .containsExactly("Launch", "Lunar transfer");

        Phase reloadedLaunch = reloaded.getPhases().get(0);
        assertThat(reloadedLaunch.getStatus()).isEqualTo(PhaseStatus.PLANNED);
        assertThat(reloadedLaunch.getFromLocation()).isEqualTo(Location.EARTH);
        assertThat(reloadedLaunch.getToLocation()).isEqualTo(Location.LEO);
        assertThat(reloadedLaunch.getMission()).isSameAs(reloaded);

        Maneuver reloadedAscent = reloadedLaunch.getManeuvers().get(0);
        assertThat(reloadedAscent.getPhase()).isSameAs(reloadedLaunch);
        assertThat(reloadedAscent.getItems()).hasSize(5);
        assertThat(reloadedAscent.getItems()).filteredOn(Fuel.class::isInstance)
                .extracting(item -> ((Fuel) item).getKg())
                .containsExactly(1200.0, 300.0);
        assertThat(reloadedAscent.getItems()).allSatisfy(item ->
                assertThat(item.getManeuver()).isSameAs(reloadedAscent));

        Maneuver reloadedTli = reloaded.getPhases().get(1).getManeuvers().get(0);
        assertThat(reloadedTli.getItems()).hasExactlyElementsOfTypes(DeltaV.class, Diagram.class);
        Diagram diagram = (Diagram) reloadedTli.getItems().get(1);
        assertThat(diagram.getKind()).isEqualTo(DiagramKind.TRANSFER);
        assertThat(diagram.getCaption()).isEqualTo("Leave Earth orbit");
    }

    @Test
    void removingAPhaseDeletesItsManeuversAndItems() {
        Mission mission = new Mission("Short hop", 1000, 5000);
        Phase phase = new Phase("Only phase", Location.EARTH, Location.LEO);
        Maneuver burn = new Maneuver("Burn");
        burn.addItem(new Fuel(50.0));
        phase.addManeuver(burn);
        mission.addPhase(phase);
        Long id = saveAndDetach(mission);

        Mission reloaded = missionRepository.findById(id).orElseThrow();
        reloaded.removePhase(reloaded.getPhases().get(0));
        entityManager.flush();
        entityManager.clear();

        assertThat(missionRepository.findById(id).orElseThrow().getPhases()).isEmpty();
        assertThat(count("Phase")).isZero();
        assertThat(count("Maneuver")).isZero();
        assertThat(count("ManeuverItem")).isZero();
    }

    @Test
    void deletingAMissionDeletesTheWholeTree() {
        Mission mission = new Mission("Doomed", 1000, 5000);
        Phase phase = new Phase("Phase", Location.LEO, Location.LLO);
        Maneuver burn = new Maneuver("Burn");
        burn.addItem(new Fuel(50.0));
        burn.addItem(new Note("gone soon"));
        phase.addManeuver(burn);
        mission.addPhase(phase);
        Long id = saveAndDetach(mission);

        missionRepository.deleteById(id);
        entityManager.flush();

        assertThat(missionRepository.findById(id)).isEmpty();
        assertThat(count("Phase")).isZero();
        assertThat(count("Maneuver")).isZero();
        assertThat(count("ManeuverItem")).isZero();
    }

    private long count(String entity) {
        return entityManager.getEntityManager()
                .createQuery("select count(e) from " + entity + " e", Long.class)
                .getSingleResult();
    }
}
