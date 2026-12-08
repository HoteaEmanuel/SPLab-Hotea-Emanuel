package com.example.spacemission.simulation;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class SimulationPlayer {

    private final SimulationRun run;
    private final ScheduledExecutorService scheduler;
    private final long intervalMillis;
    private ScheduledFuture<?> timer;

    public SimulationPlayer(SimulationRun run, ScheduledExecutorService scheduler, long intervalMillis) {
        this.run = run;
        this.scheduler = scheduler;
        this.intervalMillis = intervalMillis;
    }

    public synchronized void play() {
        run.play();
        if (timer == null) {
            timer = scheduler.scheduleWithFixedDelay(this::tick, 0, intervalMillis, TimeUnit.MILLISECONDS);
        }
    }

    public synchronized void pause() {
        stopTimer();
        run.pause();
    }

    private synchronized void tick() {
        if (run.tick().mode() != RunMode.PLAYING) {
            stopTimer();
        }
    }

    private void stopTimer() {
        if (timer != null) {
            timer.cancel(false);
            timer = null;
        }
    }
}
