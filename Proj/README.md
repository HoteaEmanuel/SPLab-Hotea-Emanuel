# Space Mission Planner

Plan a space mission as a tree of phases, maneuvers and items, check that fuel and delta-v hold, and replay it step by
step with live events and random incidents.

Spring Boot 4 (Java 17) backend, React frontend, H2 database. The built frontend is included, so no Node is needed.

## Run it

Requirements: **JDK 17** and an internet connection on the first run (Maven downloads its dependencies).

```bash
cd Proj
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

Open **http://localhost:8080**. Run it from the `Proj` folder: the database is created in `./data`, relative to where
the app starts. Port 8080 must be free.

On the first start the database is empty and seven demo missions are created:

| Mission | Notes |
| --- | --- |
| Lunar Landing | Feasible, every item type |
| Mars Transfer | Fuel over budget on purpose |
| Venus Flyby | Very long durations |
| Sandbox | Empty, to try planning from scratch |
| Crewed Lunar Sortie | 6 phases, 27 maneuvers, feasible |
| Mars Sample Return | Fuel runs out on the way home |
| Lunar Gateway Resupply | Feasible with a tiny margin |

Missions are saved in `Proj/data/`. To get the originals back, stop the app and delete that folder.

The page **How it works** (link on the missions page) explains the UI.

## What to try

1. Open *Lunar Landing*, press **Step** a few times, then **Back**, or click a maneuver in the strip to jump to it.
2. Press **Play**. Inject an incident from the **Inject an incident** block; a critical one aborts the mission.
3. Open *Mars Transfer* and run it: the fuel budget is passed at "Mars orbit insertion" and shown in red.
4. Open *Sandbox*, **Stop & reset** any run, add a phase, a maneuver and a fuel item. Try more fuel than the tank
   holds: the server refuses it with the rule that failed. Use **Undo** and **Redo**.

## Design patterns

Code is grouped by pattern under `src/main/java/com/example/spacemission`:

| Pattern | Package | Used for |
| --- | --- | --- |
| Composite | `model` | Mission > Phase > Maneuver > Item, one `MissionComponent` interface |
| Factory | `factory` | `NodeFactory` creates phases, maneuvers and items |
| Visitor | `visitor` | Text tree view, JSON tree, totals and feasibility summary |
| Chain of Responsibility | `validation` | Business rules: distinct locations, unique names, positive amounts, budgets |
| Command | `command` | Add and edit with undo / redo per mission |
| State | `state` | Phase lifecycle PLANNED > ACTIVE > COMPLETED, with an edit lock |
| Observer | `simulation` | Event hub per mission; listeners update phase status and push Server-Sent Events |

The REST controllers (`controller`) are thin, the `service` layer is transactional, `repository` is Spring Data JPA.

## API without the UI

`api-requests/*.http` contains ready-made requests (IntelliJ HTTP Client or the VS Code REST Client) for missions,
tree, summary, locations, editing and simulation. Examples:

- `GET /api/missions`
- `GET /api/missions/1/tree`
- `GET /api/missions/1/summary`
- `GET /api/missions/1/view` (plain-text tree)
- `GET /api/missions/1/simulation/events` (live stream, only while a run is under way)

The H2 console is at `/h2-console` (JDBC URL `jdbc:h2:file:./data/missiondb`).

## Tests

```bash
./mvnw test                      # backend, about 300 tests
cd frontend && npm install && npm test
```

## Working on the frontend

The UI source is in `frontend/`. For development run the backend, then in `frontend/`:

```bash
npm install
npm run dev                      # http://localhost:5173, /api is proxied to 8080
```

`npm run build` writes the bundle into `src/main/resources/static`; commit it so the app runs without Node.
