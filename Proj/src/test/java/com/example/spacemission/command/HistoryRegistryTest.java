package com.example.spacemission.command;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

class HistoryRegistryTest {

    private final HistoryRegistry registry = new HistoryRegistry();

    @Test
    void theSameMissionAlwaysGetsTheSameHistory() {
        assertThat(registry.of(1)).isSameAs(registry.of(1));
    }

    @Test
    void eachMissionHasItsOwnHistory() {
        assertThat(registry.of(1)).isNotSameAs(registry.of(2));
    }

    @Test
    void aRemovedHistoryStartsFreshTheNextTime() {
        CommandHistory before = registry.of(1);

        registry.remove(1);

        assertThat(registry.of(1)).isNotSameAs(before);
    }

    @Test
    void removingAMissionThatHasNoHistoryIsHarmless() {
        registry.remove(99);

        assertThat(registry.of(99).canUndo()).isFalse();
    }

    @Test
    void severalThreadsAskingAtTheSameTimeStillGetOneHistory() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<CommandHistory>> results = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return registry.of(7);
            }));
        }

        start.countDown();
        HashSet<CommandHistory> distinct = new HashSet<>();
        for (Future<CommandHistory> result : results) {
            distinct.add(result.get());
        }
        pool.shutdown();

        assertThat(distinct).hasSize(1);
    }
}
