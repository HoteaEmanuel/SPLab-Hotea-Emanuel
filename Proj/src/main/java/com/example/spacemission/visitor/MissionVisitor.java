package com.example.spacemission.visitor;

import com.example.spacemission.model.DeltaV;
import com.example.spacemission.model.Diagram;
import com.example.spacemission.model.Duration;
import com.example.spacemission.model.Fuel;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Note;
import com.example.spacemission.model.Phase;

public interface MissionVisitor {

    void visit(Mission mission);

    void visit(Phase phase);

    void visit(Maneuver maneuver);

    void visit(Note note);

    void visit(Diagram diagram);

    void visit(Fuel fuel);

    void visit(DeltaV deltaV);

    void visit(Duration duration);
}
