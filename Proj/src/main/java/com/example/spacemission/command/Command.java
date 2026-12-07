package com.example.spacemission.command;

import java.util.Optional;

public interface Command {

    void execute();

    void undo();

    String describe();

    default Optional<NodeRef> created() {
        return Optional.empty();
    }

    default void onNodeRecreated(NodeRef old, NodeRef now) {
    }
}
