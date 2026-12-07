package com.example.spacemission.command;

import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.ManeuverItem;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;

public interface NodeStore {

    Mission mission(long id);

    Phase phase(long id);

    Maneuver maneuver(long id);

    ManeuverItem item(long id);

    void flush();
}
