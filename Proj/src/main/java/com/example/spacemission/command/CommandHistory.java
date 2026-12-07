package com.example.spacemission.command;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

public class CommandHistory {

    private record Undone(Command command, Optional<NodeRef> created) {
    }

    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Undone> redoStack = new ArrayDeque<>();

    public void run(Command command) {
        command.execute();
        undoStack.push(command);
        redoStack.clear();
    }

    public Optional<Command> undo() {
        Command command = undoStack.peek();
        if (command == null) {
            return Optional.empty();
        }
        Optional<NodeRef> created = command.created();
        command.undo();
        undoStack.pop();
        redoStack.push(new Undone(command, created));
        return Optional.of(command);
    }

    public Optional<Command> redo() {
        Undone undone = redoStack.peek();
        if (undone == null) {
            return Optional.empty();
        }
        Command command = undone.command();
        command.execute();
        redoStack.pop();
        undoStack.push(command);
        notifyIfRecreated(undone.created(), command.created());
        return Optional.of(command);
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public List<String> undoDescriptions() {
        return undoStack.stream().map(Command::describe).toList();
    }

    public List<String> redoDescriptions() {
        return redoStack.stream().map(undone -> undone.command().describe()).toList();
    }

    private void notifyIfRecreated(Optional<NodeRef> before, Optional<NodeRef> after) {
        if (before.isPresent() && after.isPresent() && !before.get().equals(after.get())) {
            for (Undone waiting : redoStack) {
                waiting.command().onNodeRecreated(before.get(), after.get());
            }
        }
    }
}
