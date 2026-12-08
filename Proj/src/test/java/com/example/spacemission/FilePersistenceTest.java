package com.example.spacemission;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import com.example.spacemission.repository.MissionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FilePersistenceTest {

    @TempDir
    Path dataDir;

    private ConfigurableApplicationContext boot() {
        return new SpringApplicationBuilder(SpaceMissionPlannerApplication.class)
                .web(WebApplicationType.NONE)
                .run("--spring.datasource.url=jdbc:h2:file:" + dataDir.resolve("missiondb"),
                        "--spring.jpa.hibernate.ddl-auto=update",
                        "--spring.h2.console.enabled=false",
                        "--demo.seed=false");
    }

    @Test
    void missionsSurviveARestartOfTheApplication() {
        long savedId;
        try (ConfigurableApplicationContext first = boot()) {
            NodeFactory factory = first.getBean(NodeFactory.class);
            Mission mission = new Mission("Persisted", 5000, 20000);
            Phase phase = factory.addPhase(mission, "Launch", Location.EARTH, Location.LEO);
            factory.addItem(factory.addManeuver(phase, "Ascent"), "fuel", Map.of("kg", 1200));
            savedId = first.getBean(MissionRepository.class).saveAndFlush(mission).getId();
        }

        try (ConfigurableApplicationContext second = boot()) {
            TransactionTemplate transaction = second.getBean(TransactionTemplate.class);
            List<String> tree = transaction.execute(status -> {
                Mission loaded = second.getBean(MissionRepository.class).findById(savedId).orElseThrow();
                return List.of(loaded.getName(), loaded.getPhases().get(0).getName(),
                        loaded.getPhases().get(0).getManeuvers().get(0).getName());
            });

            assertThat(tree).containsExactly("Persisted", "Launch", "Ascent");
        }
    }
}
