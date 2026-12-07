package com.example.spacemission.model;

import com.example.spacemission.visitor.MissionVisitor;

import java.util.List;

public interface MissionComponent {

    Long getId();

    String getName();

    List<? extends MissionComponent> getChildren();

    void accept(MissionVisitor visitor);
}
