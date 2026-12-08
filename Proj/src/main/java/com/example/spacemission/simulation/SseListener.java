package com.example.spacemission.simulation;

import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.UncheckedIOException;

public class SseListener implements SimulationListener {

    private final SseEmitter emitter;

    public SseListener(SseEmitter emitter) {
        this.emitter = emitter;
    }

    public static SseEmitter open(MissionEventHub hub) {
        SseEmitter emitter = new SseEmitter(0L);
        SseListener listener = new SseListener(emitter);
        Runnable leave = () -> hub.unsubscribe(listener);
        emitter.onCompletion(leave);
        emitter.onTimeout(leave);
        emitter.onError(error -> leave.run());
        hub.subscribe(listener);
        return emitter;
    }

    @Override
    public void onEvent(SimulationEvent event) {
        try {
            emitter.send(SseEmitter.event().name(event.type().name()).data(event, MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
