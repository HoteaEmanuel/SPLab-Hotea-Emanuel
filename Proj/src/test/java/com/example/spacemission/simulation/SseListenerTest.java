package com.example.spacemission.simulation;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter.DataWithMediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SseListenerTest {

    private static class RecordingEmitter extends SseEmitter {

        final List<Object> sent = new ArrayList<>();

        RecordingEmitter() {
            super(0L);
        }

        @Override
        public void send(SseEventBuilder builder) {
            builder.build().stream().map(DataWithMediaType::getData).forEach(sent::add);
        }
    }

    private static class BrokenEmitter extends SseEmitter {

        BrokenEmitter() {
            super(0L);
        }

        @Override
        public void send(SseEventBuilder builder) throws IOException {
            throw new IOException("connection closed");
        }
    }

    @Test
    void anEventIsSentUnderItsTypeNameWithTheEventAsData() {
        RecordingEmitter emitter = new RecordingEmitter();
        SimulationEvent event = new SimulationEvent.ManeuverStarted(7);

        new SseListener(emitter).onEvent(event);

        assertThat(emitter.sent).contains(event);
        assertThat(emitter.sent).anyMatch(part -> part instanceof String text && text.contains("event:MANEUVER_STARTED"));
    }

    @Test
    void aBrokenConnectionMakesTheHubDropTheListenerAndTheOthersKeepReceiving() {
        MissionEventHub hub = new MissionEventHub();
        List<SimulationEvent> heard = new ArrayList<>();
        SseListener closedTab = new SseListener(new BrokenEmitter());
        hub.subscribe(closedTab);
        hub.subscribe(heard::add);

        assertThatThrownBy(() -> closedTab.onEvent(new SimulationEvent.PlanChanged(1)))
                .isInstanceOf(UncheckedIOException.class);

        hub.publish(new SimulationEvent.PlanChanged(1));

        assertThat(hub.listenerCount()).isEqualTo(1);
        assertThat(heard).hasSize(1);
    }

    @Test
    void openSubscribesOneListenerToTheHub() {
        MissionEventHub hub = new MissionEventHub();

        SseListener.open(hub);

        assertThat(hub.listenerCount()).isEqualTo(1);
    }
}
