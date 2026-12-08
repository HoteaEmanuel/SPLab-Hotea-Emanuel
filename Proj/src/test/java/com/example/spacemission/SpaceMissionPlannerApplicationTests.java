package com.example.spacemission;

import com.example.spacemission.repository.MissionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:contexttest",
		"spring.jpa.hibernate.ddl-auto=create-drop"})
class SpaceMissionPlannerApplicationTests {

	@Autowired
	private MissionRepository missions;

	@Test
	void contextLoads() {
	}

	@Test
	void theDemoMissionsAreSeededWhenTheApplicationStarts() {
		assertThat(missions.count()).isEqualTo(4);
	}

}
