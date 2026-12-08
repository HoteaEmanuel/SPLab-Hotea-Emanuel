package com.example.spacemission.simulation;

import com.example.spacemission.simulation.SimulationEvent.ManeuverStarted;
import com.example.spacemission.simulation.SimulationEvent.MissionCompleted;
import com.example.spacemission.visitor.Totals;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class SimulationPlayerTest {

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final MissionEventHub hub = new MissionEventHub();
    private final CountDownLatch firstManeuver = new CountDownLatch(1);
    private final CountDownLatch missionCompleted = new CountDownLatch(1);
    private final List<SimulationEvent> events = new java.util.concurrent.CopyOnWriteArrayList<>();
    private final SimulationRun run = new SimulationRun(plan(), hub);

    private static SimulationPlan plan() {
        List<SimulationStep> steps = new ArrayList<>();
        Totals running = Totals.ZERO;
        for (int i = 0; i < 4; i++) {
            Totals own = new Totals(10, 100, 1);
            running = running.plus(own);
            steps.add(new SimulationStep(i, 1, 10 + i, own, running));
        }
        return new SimulationPlan(99, 1000, 5000, steps);
    }

    private SimulationPlayer playerWith(long intervalMillis) {
        hub.subscribe(event -> {
            events.add(event);
            if (event instanceof ManeuverStarted) {
                firstManeuver.countDown();
            }
            if (event instanceof MissionCompleted) {
                missionCompleted.countDown();
            }
        });
        return new SimulationPlayer(run, scheduler, intervalMillis);
    }

    @AfterEach
    void tearDown() {
        scheduler.shutdownNow();
    }

    @Test
    void playRunsTheMissionToTheEnd() throws InterruptedException {
        SimulationPlayer player = playerWith(10);

        player.play();

        assertThat(missionCompleted.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(run.state().mode()).isEqualTo(RunMode.FINISHED);
        assertThat(run.state().cursor()).isEqualTo(3);
    }

    @Test
    void pauseStopsTheRunWhereItIs() throws InterruptedException {
        SimulationPlayer player = playerWith(100);
        player.play();
        assertThat(firstManeuver.await(5, TimeUnit.SECONDS)).isTrue();

        player.pause();
        int stoppedAt = run.state().cursor();
        Thread.sleep(350);

        assertThat(run.state().cursor()).isEqualTo(stoppedAt);
        assertThat(run.state().mode()).isEqualTo(RunMode.PAUSED);
    }

    @Test
    void playAfterPauseContinuesFromTheSamePlace() throws InterruptedException {
        SimulationPlayer player = playerWith(10);
        player.play();
        assertThat(firstManeuver.await(5, TimeUnit.SECONDS)).isTrue();
        player.pause();

        player.play();

        assertThat(missionCompleted.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(events.stream().filter(MissionCompleted.class::isInstance).count()).isEqualTo(1);
        assertThat(run.state().mode()).isEqualTo(RunMode.FINISHED);
    }

    @Test
    void aManualStepWhilePlayingPausesTheRun() throws InterruptedException {
        SimulationPlayer player = playerWith(200);
        player.play();
        assertThat(firstManeuver.await(5, TimeUnit.SECONDS)).isTrue();

        run.step();
        Thread.sleep(500);

        assertThat(run.state().cursor()).isEqualTo(1);
        assertThat(run.state().mode()).isEqualTo(RunMode.PAUSED);
    }

    @Test
    void playOnAFinishedRunDoesNothing() throws InterruptedException {
        SimulationPlayer player = playerWith(10);
        run.goTo(3);
        run.step();
        events.clear();

        player.play();
        Thread.sleep(100);

        assertThat(run.state().mode()).isEqualTo(RunMode.FINISHED);
        assertThat(events).isEmpty();
    }
}
