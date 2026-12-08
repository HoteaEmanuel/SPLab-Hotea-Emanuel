package com.example.spacemission.simulation;

import com.example.spacemission.simulation.SimulationEvent.ManeuverStarted;
import com.example.spacemission.simulation.SimulationEvent.MissionStarted;
import com.example.spacemission.simulation.SimulationEvent.PhaseStarted;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class MissionEventHubTest {

    private final MissionEventHub hub = new MissionEventHub();

    private static class Recorder implements SimulationListener {
        final List<SimulationEvent> received = new ArrayList<>();

        @Override
        public void onEvent(SimulationEvent event) {
            received.add(event);
        }
    }

    @Test
    void everySubscriberReceivesEveryEventInOrder() {
        Recorder first = new Recorder();
        Recorder second = new Recorder();
        hub.subscribe(first);
        hub.subscribe(second);

        hub.publish(new MissionStarted(1));
        hub.publish(new PhaseStarted(2));
        hub.publish(new ManeuverStarted(3));

        List<SimulationEvent> expected = List.of(new MissionStarted(1), new PhaseStarted(2), new ManeuverStarted(3));
        assertThat(first.received).isEqualTo(expected);
        assertThat(second.received).isEqualTo(expected);
    }

    @Test
    void anUnsubscribedListenerReceivesNothingMore() {
        Recorder leaving = new Recorder();
        Recorder staying = new Recorder();
        hub.subscribe(leaving);
        hub.subscribe(staying);
        hub.publish(new MissionStarted(1));

        hub.unsubscribe(leaving);
        hub.publish(new PhaseStarted(2));

        assertThat(leaving.received).containsExactly(new MissionStarted(1));
        assertThat(staying.received).containsExactly(new MissionStarted(1), new PhaseStarted(2));
        assertThat(hub.listenerCount()).isEqualTo(1);
    }

    @Test
    void publishingWithoutListenersDoesNothing() {
        hub.publish(new MissionStarted(1));

        assertThat(hub.listenerCount()).isZero();
    }

    @Test
    void aFailingListenerIsRemovedAndDoesNotStopTheOthers() {
        Recorder before = new Recorder();
        Recorder after = new Recorder();
        hub.subscribe(before);
        hub.subscribe(event -> {
            throw new IllegalStateException("connection closed");
        });
        hub.subscribe(after);

        hub.publish(new MissionStarted(1));
        hub.publish(new PhaseStarted(2));

        assertThat(before.received).hasSize(2);
        assertThat(after.received).hasSize(2);
        assertThat(hub.listenerCount()).isEqualTo(2);
    }

    @Test
    void aListenerMayUnsubscribeItselfWhileBeingNotified() {
        List<SimulationEvent> received = new ArrayList<>();
        SimulationListener once = new SimulationListener() {
            @Override
            public void onEvent(SimulationEvent event) {
                received.add(event);
                hub.unsubscribe(this);
            }
        };
        Recorder other = new Recorder();
        hub.subscribe(once);
        hub.subscribe(other);

        hub.publish(new MissionStarted(1));
        hub.publish(new PhaseStarted(2));

        assertThat(received).containsExactly(new MissionStarted(1));
        assertThat(other.received).hasSize(2);
    }

    @Test
    void everyEventTypeIsReportedByItsRecord() {
        assertThat(new MissionStarted(1).type()).isEqualTo(EventType.MISSION_STARTED);
        assertThat(new PhaseStarted(1).type()).isEqualTo(EventType.PHASE_STARTED);
        assertThat(new ManeuverStarted(1).type()).isEqualTo(EventType.MANEUVER_STARTED);
        assertThat(new SimulationEvent.Incident("i1", IncidentSeverity.INFO, "x", null,
                SimulationEvent.Effect.NONE).type()).isEqualTo(EventType.INCIDENT);
        assertThat(new SimulationEvent.Navigated(2, 0, List.of(2L, 1L, 0L)).type())
                .isEqualTo(EventType.NAVIGATED);
    }

    @Test
    void subscribingAndPublishingFromSeveralThreadsLosesNothingForAStableListener() throws Exception {
        AtomicInteger stableCount = new AtomicInteger();
        hub.subscribe(event -> stableCount.incrementAndGet());
        int publishers = 4;
        int eventsEach = 500;
        ExecutorService pool = Executors.newFixedThreadPool(publishers + 1);
        CountDownLatch start = new CountDownLatch(1);
        List<java.util.concurrent.Future<?>> futures = new ArrayList<>();

        for (int p = 0; p < publishers; p++) {
            futures.add(pool.submit(() -> {
                start.await();
                for (int i = 0; i < eventsEach; i++) {
                    hub.publish(new MissionStarted(i));
                }
                return null;
            }));
        }
        futures.add(pool.submit(() -> {
            start.await();
            for (int i = 0; i < eventsEach; i++) {
                SimulationListener temporary = event -> { };
                hub.subscribe(temporary);
                hub.unsubscribe(temporary);
            }
            return null;
        }));
        start.countDown();
        for (java.util.concurrent.Future<?> future : futures) {
            future.get(10, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(stableCount.get()).isEqualTo(publishers * eventsEach);
        assertThat(hub.listenerCount()).isEqualTo(1);
    }
}
