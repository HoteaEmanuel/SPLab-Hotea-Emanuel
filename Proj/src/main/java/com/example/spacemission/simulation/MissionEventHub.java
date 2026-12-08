package com.example.spacemission.simulation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class MissionEventHub {

    private static final Logger log = LoggerFactory.getLogger(MissionEventHub.class);

    private final List<SimulationListener> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(SimulationListener listener) {
        listeners.add(listener);
    }

    public void unsubscribe(SimulationListener listener) {
        listeners.remove(listener);
    }

    public void publish(SimulationEvent event) {
        for (SimulationListener listener : listeners) {
            try {
                listener.onEvent(event);
            } catch (RuntimeException e) {
                log.warn("Removing listener after it failed on {}: {}", event.type(), e.getMessage());
                listeners.remove(listener);
            }
        }
    }

    public int listenerCount() {
        return listeners.size();
    }
}
