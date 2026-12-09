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
            // The first four keep ids 1-4 (the api-requests files rely on them); the large missions come after.
            missions.saveAll(List.of(lunarLanding(), marsTransfer(), venusFlyby(), sandbox(),
                    crewedLunarSortie(), marsSampleReturn(), lunarGatewayResupply()));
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

    private Mission crewedLunarSortie() {
        Mission mission = new Mission("Crewed Lunar Sortie", 17800, 20600);

        Phase phase1 = factory.addPhase(mission, "Launch", Location.EARTH, Location.LEO);
        note(burn(phase1, "Liftoff and max-Q", 5200, 2400, 0.04), "Max-Q at T+70 s, throttle down through the dense atmosphere");
        coast(phase1, "Booster separation", 0.01, "Boosters jettisoned at T+130 s, fairing at T+210 s");
        burn(phase1, "Second stage burn", 3400, 5300, 0.1);
        diagram(burn(phase1, "Orbit insertion burn", 420, 1500, 0.02),
                DiagramKind.ORBIT_INSERTION, "Insertion into a 400 km parking orbit");

        Phase phase2 = factory.addPhase(mission, "Earth Orbit Raising", Location.LEO, Location.GEO);
        burn(phase2, "Perigee raise", 1250, 2450, 0.1);
        coast(phase2, "Phasing coast", 18, "Wait for the apogee to line up with the transfer window");
        diagram(burn(phase2, "Apogee circularization", 700, 1450, 0.1),
                DiagramKind.ORBIT_INSERTION, "Circularize at high Earth orbit");

        Phase phase3 = factory.addPhase(mission, "Trans-Lunar Transfer", Location.GEO, Location.LLO);
        diagram(burn(phase3, "Trans-lunar injection", 800, 650, 0.1),
                DiagramKind.TRANSFER, "Burn from high Earth orbit onto the lunar transfer");
        coast(phase3, "Coast to the Moon", 66, "Tracking passes and a crew health check");
        burn(phase3, "Mid-course correction 1", 40, 12, 0.02);
        burn(phase3, "Mid-course correction 2", 30, 8, 0.02);
        diagram(burn(phase3, "Lunar orbit insertion", 1350, 850, 0.1),
                DiagramKind.ORBIT_INSERTION, "Capture into low lunar orbit");

        Phase phase4 = factory.addPhase(mission, "Descent and Landing", Location.LLO, Location.MOON);
        burn(phase4, "Deorbit burn", 120, 60, 0.03);
        diagram(burn(phase4, "Powered descent initiation", 900, 1100, 0.1),
                DiagramKind.LANDING, "Start of the powered descent");
        burn(phase4, "Braking phase", 520, 600, 0.05);
        note(burn(phase4, "Approach phase", 230, 300, 0.03), "Pitch-over and landing site designation");
        burn(phase4, "Terminal descent", 180, 180, 0.03);
        note(burn(phase4, "Touchdown", 60, 40, 0.01), "Engine cut-off on contact, safe the vehicle");

        Phase phase5 = factory.addPhase(mission, "Ascent and Rendezvous", Location.MOON, Location.LLO);
        burn(phase5, "Lunar liftoff", 600, 1700, 0.05);
        diagram(burn(phase5, "Ascent orbit insertion", 120, 250, 0.02),
                DiagramKind.ORBIT_INSERTION, "Insertion into a 100 km orbit");
        burn(phase5, "Rendezvous burn", 90, 60, 0.02);
        diagram(coast(phase5, "Docking", 2, "Automated approach and capture with the orbiting module"),
                DiagramKind.DOCKING, "Capture with the orbiting module");

        Phase phase6 = factory.addPhase(mission, "Trans-Earth Return", Location.LLO, Location.EARTH);
        diagram(burn(phase6, "Trans-Earth injection", 1050, 800, 0.1),
                DiagramKind.TRANSFER, "Burn out of lunar orbit toward Earth");
        coast(phase6, "Return coast", 72, "Three days back with one scheduled correction window");
        burn(phase6, "Return correction 1", 25, 10, 0.02);
        burn(phase6, "Return correction 2", 20, 6, 0.02);
        coast(phase6, "Service module separation", 0.1, "Capsule alone for the entry interface");

        return mission;
    }

    private Mission marsSampleReturn() {
        Mission mission = new Mission("Mars Sample Return", 26000, 23500);

        Phase phase1 = factory.addPhase(mission, "Launch", Location.EARTH, Location.LEO);
        burn(phase1, "Liftoff and max-Q", 6200, 2600, 0.04);
        coast(phase1, "Stage separation", 0.01, "First stage and fairing released");
        burn(phase1, "Upper stage burn", 3000, 5600, 0.12);
        diagram(burn(phase1, "Orbit insertion burn", 350, 1200, 0.02),
                DiagramKind.ORBIT_INSERTION, "Insertion into a 400 km parking orbit");

        Phase phase2 = factory.addPhase(mission, "Departure to Mars", Location.LEO, Location.MARS);
        diagram(burn(phase2, "Trans-Mars injection", 5200, 3700, 0.2),
                DiagramKind.TRANSFER, "Burn onto the Hohmann transfer to Mars");
        coast(phase2, "Cruise to Mars", 4900, "About seven months without burns");
        burn(phase2, "Trajectory correction 1", 120, 25, 0.02);
        burn(phase2, "Trajectory correction 2", 90, 15, 0.02);
        burn(phase2, "Trajectory correction 3", 70, 10, 0.02);

        Phase phase3 = factory.addPhase(mission, "Mars Arrival", Location.MARS, Location.LMO);
        diagram(burn(phase3, "Mars orbit insertion", 3600, 1900, 0.5),
                DiagramKind.ORBIT_INSERTION, "Capture into low Mars orbit");
        burn(phase3, "Orbit trim 1", 250, 80, 0.05);
        burn(phase3, "Orbit trim 2", 150, 40, 0.03);

        Phase phase4 = factory.addPhase(mission, "Descent and Landing", Location.LMO, Location.MARS);
        burn(phase4, "Deorbit burn", 300, 120, 0.05);
        coast(phase4, "Entry interface", 0.3, "Heat shield carries the peak deceleration");
        coast(phase4, "Parachute deploy", 0.05, "Supersonic chute opens, heat shield released");
        diagram(burn(phase4, "Powered descent", 900, 700, 0.1),
                DiagramKind.LANDING, "Retro-propulsive final descent");
        note(burn(phase4, "Touchdown", 100, 50, 0.01), "Sample collection starts after the dust settles");

        Phase phase5 = factory.addPhase(mission, "Ascent to Orbit", Location.MARS, Location.LMO);
        note(burn(phase5, "Mars ascent", 2800, 4100, 0.1), "Two-stage ascent vehicle, the first stage stays on the surface");
        burn(phase5, "Ascent orbit insertion", 250, 300, 0.03);
        diagram(coast(phase5, "Rendezvous and capture", 6, "Sample container handed over to the orbiter"),
                DiagramKind.DOCKING, "Capture of the sample container");

        Phase phase6 = factory.addPhase(mission, "Return to Earth", Location.LMO, Location.EARTH);
        Maneuver m6 = burn(phase6, "Trans-Earth injection", 3400, 2300, 0.3);
        diagram(m6, DiagramKind.TRANSFER, "Burn out of Mars orbit toward Earth");
        note(m6, "Over the fuel budget on purpose: the tanks run dry on the way home");
        coast(phase6, "Return cruise", 5100, "Seven months back");
        burn(phase6, "Return correction 1", 100, 20, 0.02);
        burn(phase6, "Return correction 2", 60, 10, 0.02);
        coast(phase6, "Earth entry", 0.1, "Sample capsule released and reenters");

        return mission;
    }

    private Mission lunarGatewayResupply() {
        Mission mission = new Mission("Lunar Gateway Resupply", 12000, 13050);

        Phase phase1 = factory.addPhase(mission, "Launch", Location.EARTH, Location.LEO);
        burn(phase1, "Liftoff and max-Q", 4800, 2300, 0.04);
        coast(phase1, "Stage separation", 0.01, "First stage released at T+150 s");
        burn(phase1, "Upper stage burn", 2600, 5200, 0.1);
        diagram(burn(phase1, "Orbit insertion burn", 300, 1100, 0.02),
                DiagramKind.ORBIT_INSERTION, "Insertion into a 300 km parking orbit");

        Phase phase2 = factory.addPhase(mission, "Orbit Raising", Location.LEO, Location.GEO);
        burn(phase2, "Raising burn 1", 500, 700, 0.08);
        burn(phase2, "Raising burn 2", 500, 700, 0.08);
        coast(phase2, "Phasing coast", 24, "Wait for the transfer window");
        burn(phase2, "Raising burn 3", 500, 700, 0.08);
        diagram(burn(phase2, "Raising burn 4", 500, 700, 0.08),
                DiagramKind.ORBIT_INSERTION, "Arrival at high Earth orbit");

        Phase phase3 = factory.addPhase(mission, "Transfer to the Gateway", Location.GEO, Location.LLO);
        diagram(burn(phase3, "Trans-lunar injection", 700, 600, 0.1),
                DiagramKind.TRANSFER, "Burn from high Earth orbit onto the lunar transfer");
        coast(phase3, "Coast to the Moon", 96, "Cargo thermal checks, no burns");
        burn(phase3, "Mid-course correction", 35, 10, 0.02);
        diagram(burn(phase3, "Lunar orbit insertion", 1200, 800, 0.1),
                DiagramKind.ORBIT_INSERTION, "Capture into the Gateway orbit");
        burn(phase3, "Phasing burn", 80, 40, 0.05);
        burn(phase3, "Final approach", 60, 20, 0.1);
        diagram(coast(phase3, "Docking", 3, "Automated capture by the Gateway arm"),
                DiagramKind.DOCKING, "Capture at the Gateway docking port");

        Phase phase4 = factory.addPhase(mission, "Stage Disposal", Location.LLO, Location.MOON);
        note(burn(phase4, "Deorbit of the spent stage", 150, 70, 0.05), "Controlled impact on the far side, away from planned landing sites");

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

    private Maneuver coast(Phase phase, String name, double hours, String text) {
        Maneuver maneuver = factory.addManeuver(phase, name);
        factory.addItem(maneuver, "duration", Map.of("hours", hours));
        note(maneuver, text);
        return maneuver;
    }

    private void diagram(Maneuver maneuver, DiagramKind kind, String caption) {
        factory.addItem(maneuver, "diagram", Map.of("kind", kind.name(), "caption", caption));
    }

    private void note(Maneuver maneuver, String text) {
        factory.addItem(maneuver, "note", Map.of("text", text));
    }
}
