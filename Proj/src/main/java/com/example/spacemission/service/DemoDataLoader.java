package com.example.spacemission.service;

import com.example.spacemission.factory.NodeFactory;
import com.example.spacemission.model.DiagramKind;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import com.example.spacemission.repository.MissionRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "demo.seed", havingValue = "true")
public class DemoDataLoader implements ApplicationRunner {

    private final MissionRepository missions;
    private final NodeFactory factory;

    public DemoDataLoader(MissionRepository missions, NodeFactory factory) {
        this.missions = missions;
        this.factory = factory;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (missions.count() == 0) {
            missions.saveAll(List.of(lunarLanding(), marsTransfer(), venusFlyby(), sandbox()));
        }
    }

    private Mission lunarLanding() {
        Mission mission = new Mission("Lunar Landing", 15000, 16000);

        Phase launch = factory.addPhase(mission, "Launch", Location.EARTH, Location.LEO);
        Maneuver ascent = burn(launch, "Ascent", 8200, 9400, 0.15);
        diagram(ascent, DiagramKind.ORBIT_INSERTION, "Insertion into a 400 km parking orbit");
        note(ascent, "Max-Q at T+70 s, stage separation at T+160 s");
        burn(launch, "Orbit circularization", 250, 150, 0.05);

        Phase transfer = factory.addPhase(mission, "Trans-Lunar Transfer", Location.LEO, Location.LLO);
        diagram(burn(transfer, "Trans-lunar injection", 3300, 3100, 0.1),
                DiagramKind.TRANSFER, "Burn from the parking orbit onto the lunar transfer");
        coast(transfer, "Coast to the Moon", 72, "No burns, only tracking and one course check");
        diagram(burn(transfer, "Lunar orbit insertion", 1300, 900, 0.1),
                DiagramKind.ORBIT_INSERTION, "Capture into low lunar orbit");

        Phase landing = factory.addPhase(mission, "Landing", Location.LLO, Location.MOON);
        diagram(burn(landing, "Descent burn", 1000, 1500, 0.2),
                DiagramKind.LANDING, "Powered descent to the surface");
        note(burn(landing, "Touchdown", 200, 150, 0.1), "Hover and hazard avoidance");
        return mission;
    }

    private Mission marsTransfer() {
        Mission mission = new Mission("Mars Transfer", 20000, 18000);

        Phase launch = factory.addPhase(mission, "Launch", Location.EARTH, Location.LEO);
        diagram(burn(launch, "Ascent", 9500, 9400, 0.15),
                DiagramKind.ORBIT_INSERTION, "Insertion into a 400 km parking orbit");

        Phase transfer = factory.addPhase(mission, "Trans-Mars Transfer", Location.LEO, Location.MARS);
        diagram(burn(transfer, "Trans-Mars injection", 6000, 3600, 0.2),
                DiagramKind.TRANSFER, "Burn onto the Hohmann transfer to Mars");
        coast(transfer, "Cruise to Mars", 5800, "About eight months without burns");
        burn(transfer, "Course correction", 150, 20, 0.05);

        Phase arrival = factory.addPhase(mission, "Mars Arrival", Location.MARS, Location.LMO);
        Maneuver insertion = burn(arrival, "Mars orbit insertion", 4800, 2100, 0.5);
        diagram(insertion, DiagramKind.ORBIT_INSERTION, "Capture into low Mars orbit");
        note(insertion, "Over the fuel budget on purpose: this burn passes the capacity by 450 kg");
        burn(arrival, "Orbit trim", 300, 90, 0.1);
        return mission;
    }

    private Mission venusFlyby() {
        Mission mission = new Mission("Venus Flyby", 12000, 14000);

        Phase launch = factory.addPhase(mission, "Launch", Location.EARTH, Location.LEO);
        diagram(burn(launch, "Ascent", 6800, 9400, 0.15),
                DiagramKind.ORBIT_INSERTION, "Insertion into a 400 km parking orbit");

        Phase cruise = factory.addPhase(mission, "Cruise to Venus", Location.LEO, Location.VENUS);
        diagram(burn(cruise, "Trans-Venus injection", 2600, 3500, 0.2),
                DiagramKind.TRANSFER, "Burn onto the transfer to Venus");
        coast(cruise, "Cruise", 3600, "About five months without burns");
        burn(cruise, "Course correction", 100, 40, 0.05);

        Phase encounter = factory.addPhase(mission, "Venus Encounter", Location.VENUS, Location.LVO);
        diagram(burn(encounter, "Gravity-assist flyby", 150, 50, 0.5),
                DiagramKind.FLYBY, "Close pass that bends the trajectory");
        Maneuver insertion = burn(encounter, "Venus orbit insertion", 1900, 900, 0.3);
        note(insertion, "Delta-v budget is almost fully used, there is no room for incidents");
        return mission;
    }

    private Mission sandbox() {
        return new Mission("Sandbox", 10000, 12000);
    }

    private Maneuver burn(Phase phase, String name, double fuelKg, double deltaVMps, double hours) {
        Maneuver maneuver = factory.addManeuver(phase, name);
        factory.addItem(maneuver, "fuel", Map.of("kg", fuelKg));
        factory.addItem(maneuver, "delta_v", Map.of("mps", deltaVMps));
        factory.addItem(maneuver, "duration", Map.of("hours", hours));
        return maneuver;
    }

    private void coast(Phase phase, String name, double hours, String text) {
        Maneuver maneuver = factory.addManeuver(phase, name);
        factory.addItem(maneuver, "duration", Map.of("hours", hours));
        note(maneuver, text);
    }

    private void diagram(Maneuver maneuver, DiagramKind kind, String caption) {
        factory.addItem(maneuver, "diagram", Map.of("kind", kind.name(), "caption", caption));
    }

    private void note(Maneuver maneuver, String text) {
        factory.addItem(maneuver, "note", Map.of("text", text));
    }
}
