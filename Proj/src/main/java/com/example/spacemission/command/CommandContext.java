package com.example.spacemission.command;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.validation.ValidationHandler;
import org.springframework.stereotype.Component;

@Component
public record CommandContext(NodeStore store, NodeFactory factory, ValidationHandler validation) {
}
