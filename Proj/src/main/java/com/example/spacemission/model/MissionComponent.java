package com.example.spacemission.model;

import java.util.List;

public interface MissionComponent {

    Long getId();

    String getName();

    List<? extends MissionComponent> getChildren();
}
