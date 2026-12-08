package com.example.spacemission.simulation;

import com.example.spacemission.simulation.SimulationEvent.Incident;
import com.example.spacemission.visitor.Totals;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class RandomIncidentsTest {

    private static SimulationStep step(int index) {
        return new SimulationStep(index, 1, 100 + index, Totals.ZERO, Totals.ZERO);
    }

    private static List<Optional<Incident>> rollSteps(RandomIncidents source, int steps) {
        List<Optional<Incident>> results = new ArrayList<>();
        for (int i = 0; i < steps; i++) {
            results.add(source.roll(step(i)));
        }
        return results;
    }

    private static SimulationPlan plan(int size) {
        List<SimulationStep> steps = new ArrayList<>();
        Totals running = Totals.ZERO;
        for (int i = 0; i < size; i++) {
            Totals own = new Totals(10, 100, 1);
            running = running.plus(own);
            steps.add(new SimulationStep(i, 1 + i / 2, 100 + i, own, running));
        }
        return new SimulationPlan(1, 100000, 100000, steps);
    }

    @Test
    void theSameSeedGivesTheSameIncidents() {
        List<Optional<Incident>> first = rollSteps(new RandomIncidents(42, 0.5, 100), 50);
        List<Optional<Incident>> second = rollSteps(new RandomIncidents(42, 0.5, 100), 50);
        List<Optional<Incident>> other = rollSteps(new RandomIncidents(43, 0.5, 100), 50);

        assertThat(first).isEqualTo(second);
        assertThat(first).isNotEqualTo(other);
    }

    @Test
    void probabilityZeroNeverHappensAndProbabilityOneAlwaysDoes() {
        assertThat(rollSteps(new RandomIncidents(1, 0, 100), 20)).allMatch(Optional::isEmpty);
        assertThat(rollSteps(new RandomIncidents(1, 1, 100), 20)).allMatch(Optional::isPresent);
    }

    @Test
    void theCapStopsFurtherIncidentsAndIdsCountUp() {
        List<Optional<Incident>> results = rollSteps(new RandomIncidents(7, 1, 3), 10);

        assertThat(results.stream().flatMap(Optional::stream).map(Incident::id))
                .containsExactly("inc-1", "inc-2", "inc-3");
        assertThat(results.subList(3, 10)).allMatch(Optional::isEmpty);
    }

    @Test
    void anIncidentIsTiedToTheManeuverOfTheStep() {
        Incident incident = new RandomIncidents(7, 1, 3).roll(step(4)).orElseThrow();

        assertThat(incident.maneuverId()).isEqualTo(104L);
    }

    @Test
    void everyKindCanHappenAndCommonOnesHappenMoreThanRareOnes() {
        RandomIncidents source = new RandomIncidents(2024, 1, Integer.MAX_VALUE);
        Map<IncidentType, Integer> counts = new EnumMap<>(IncidentType.class);
        for (int i = 0; i < 3000; i++) {
            Incident incident = source.roll(step(i)).orElseThrow();
            for (IncidentType type : IncidentType.values()) {
                if (type.toIncident("x", 0).message().equals(incident.message())) {
                    counts.merge(type, 1, Integer::sum);
                }
            }
        }

        assertThat(counts.keySet()).containsExactlyInAnyOrder(IncidentType.values());
        assertThat(counts.get(IncidentType.SENSOR_FAULT)).isGreaterThan(counts.get(IncidentType.ENGINE_FAILURE));
    }

    @Test
    void aRunGetsTheSameIncidentsWhetherItIsSteppedOrJumped() {
        SimulationRun stepped = new SimulationRun(plan(6), new MissionEventHub(), new RandomIncidents(5, 1, 100));
        SimulationRun jumped = new SimulationRun(plan(6), new MissionEventHub(), new RandomIncidents(5, 1, 100));
        SimulationState last = null;
        for (int i = 0; i < 6 && stepped.state().mode() != RunMode.ABORTED; i++) {
            last = stepped.step();
        }

        SimulationState direct = jumped.goTo(last.cursor());

        assertThat(direct.incidents()).isEqualTo(last.incidents());
        assertThat(direct.fuelRemainingKg()).isEqualTo(last.fuelRemainingKg());
    }
}
