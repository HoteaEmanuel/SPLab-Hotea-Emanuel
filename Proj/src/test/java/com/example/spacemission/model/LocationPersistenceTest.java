package com.example.spacemission.model;

import com.example.spacemission.repository.MissionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class LocationPersistenceTest {

    @Autowired
    private MissionRepository missions;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void aPhaseCanStartAndEndAtEveryLocation() {
        Mission mission = new Mission("Grand tour", 1000, 1000);
        Location[] all = Location.values();
        for (int i = 0; i < all.length; i++) {
            mission.addPhase(new Phase("Leg " + i, all[i], all[(i + 1) % all.length]));
        }
        long id = missions.saveAndFlush(mission).getId();
        missions.findAll();

        List<Phase> reloaded = missions.findById(id).orElseThrow().getPhases();

        for (int i = 0; i < all.length; i++) {
            assertThat(reloaded.get(i).getFromLocation()).isEqualTo(all[i]);
            assertThat(reloaded.get(i).getToLocation()).isEqualTo(all[(i + 1) % all.length]);
        }
    }

    @Test
    void theLocationColumnsArePlainTextSoNewPlacesNeedNoSchemaChange() {
        List<String> types = jdbc.queryForList(
                "select data_type from information_schema.columns where table_name = 'PHASE' "
                        + "and column_name in ('FROM_LOCATION', 'TO_LOCATION')", String.class);

        assertThat(types).containsExactly("CHARACTER VARYING", "CHARACTER VARYING");
    }
}
