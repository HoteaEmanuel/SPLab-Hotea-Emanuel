package com.example.spacemission.command;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class HistoryRegistry {

    private final Map<Long, CommandHistory> histories = new ConcurrentHashMap<>();

    public CommandHistory of(long missionId) {
        return histories.computeIfAbsent(missionId, id -> new CommandHistory());
    }

    public void remove(long missionId) {
        histories.remove(missionId);
    }
}
