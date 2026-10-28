import ai.elthoria.models.Game;
import ai.elthoria.worldsim.decision.WorldSimulationDecisionWorkbenchProjector;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.entity.WorldSimWeekResult;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import javax.persistence.Column;
import javax.persistence.Table;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** TEST ONLY: offline synthetic latest-week fixture, never an engine/HTTP seed endpoint.
 * Compile and run against the disposable INSTALLED elthoria-app.jar, not Maven classes.
 * The caller must first reap its setup bridge and prove that child's API is closed.
 */
public final class ElthoriaDecisionFixtureSeeder {
    private static final String MARKER = "synthetic-offline-decision-fixture-v1";
    private static final String CAMPAIGN_NAME = "Disposable harness board qualification";
    private static final String SIMULATION_NAME = "Disposable reasoning qualification";

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--self-test".equals(args[0])) {
            // Pure canonical serialization check: does not resolve/open any database or server.
            ObjectMapper json = mapper();
            WeekResult copy = json.readValue(json.writeValueAsString(fixture()), WeekResult.class);
            require(copy.getWeek() == 0 && copy.getGameplayChoices().size() == 16
                    && copy.getSignificantEvents().size() == 1
                    && copy.getDecisionTree().getChildren().size() == 2
                    && copy.getTerminalForecasts().size() == 1, "Canonical fixture round-trip failed");
            var projected = WorldSimulationDecisionWorkbenchProjector.project(1L, copy);
            require(projected.summary().choiceCount() == 16 && projected.choices().size() == 12
                    && projected.consequences().size() == 1 && projected.terminalRisks().size() == 1
                    && projected.choices().get(0).continuity().sourceTags().contains(MARKER)
                    && "Known".equals(projected.choices().get(0).visibility().playerKnowledge()),
                    "Canonical projection lost fixture richness/provenance");
            WorldSimState state = WorldSimState.builder().gameId(1L).runId("synthetic-fixture").seed("synthetic-fixture").build();
            state.getMapAttributes().put("fixture-retained", Map.of("nested", List.of("public", 7, true)));
            state.getAgents().put("agent.party", ai.elthoria.worldsim.model.SimAgent.builder()
                    .id("agent.party").name("Fixture party").build());
            String before = json.writeValueAsString(state);
            String after = withFixtureWeek(json, before, 1L);
            ObjectNode expected = (ObjectNode) json.readTree(before); expected.put("week", 1);
            require(expected.equals(json.readTree(after)), "Fixture week edit lost original JSON fields");
            requireLayout();
            System.out.println("Canonical synthetic fixture serialization/state-preservation/layout/projection self-test passed (no DB opened)");
            return;
        }
        if (args.length != 4) throw new IllegalArgumentException("Expected original home, qualification run, campaign id, simulation id");
        // The gate captures this original HOME before replacing HOME and -Duser.home.
        // Never infer the qualification root from the isolated child's mutable HOME.
        Path originalHome = Path.of(args[0]).toRealPath();
        Path qualification = originalHome.resolve(".elthoria/qualification");
        Path run = Path.of(args[1]).toAbsolutePath().normalize();
        require(run.getParent().equals(qualification) && run.getFileName().toString().matches("harness-board-[A-Za-z0-9_-]+"),
                "Only a direct harness-board-* qualification run is permitted");
        require(run.resolve("home").toRealPath().equals(Path.of(System.getProperty("user.home")).toRealPath()),
                "Seeder must retain the gate's isolated JVM home, never the real user profile");
        Path data = run.resolve("installation/data");
        // Reject symlink escapes, including a linked qualification or installation directory.
        Path component = originalHome;
        for (Path name : originalHome.relativize(data)) {
            component = component.resolve(name);
            require(Files.isDirectory(component, LinkOption.NOFOLLOW_LINKS) && !Files.isSymbolicLink(component),
                    "Missing or linked qualification directory: " + component);
        }
        require(data.toRealPath().equals(data), "Qualification data path changed identity");
        Path database = data.resolve("elthoria");
        require(!database.toString().contains(";"), "H2 option separators are not allowed in the fixture path");
        Path databaseFile = data.resolve("elthoria.mv.db");
        Path lockFile = data.resolve(".elthoria-server.lock");
        for (Path file : List.of(databaseFile, lockFile)) {
            require(Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) && !Files.isSymbolicLink(file),
                    "Setup child must have created the real DB and lock: " + file);
        }
        Path installedJar = Path.of(WeekResult.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
        require(installedJar.startsWith(run.resolve("installation/components/elthoria"))
                && installedJar.getFileName().toString().equals("elthoria-app.jar"),
                "Canonical classes must come from this disposable installed candidate jar");
        long gameId = positiveId(args[2]);
        long simulationId = positiveId(args[3]);
        requireLayout();
        ObjectMapper json = mapper();
        // The launcher holds a flock on this same path. FileChannel also guards cooperating
        // offline helpers; H2's exclusive database lock independently rejects any live owner.
        // Never use AUTO_SERVER, FILE_LOCK=NO, recovery, DB creation, or schema DDL here.
        Path runtime = run.resolve("installation/runtime");
        Path configuration = runtime.resolve("application.properties");
        require(Files.isDirectory(runtime, LinkOption.NOFOLLOW_LINKS) && runtime.toRealPath().equals(runtime)
                        && Files.isRegularFile(configuration, LinkOption.NOFOLLOW_LINKS) && !Files.isSymbolicLink(configuration),
                "Explicit isolated runtime DB configuration is required");
        var permissions = Files.getPosixFilePermissions(configuration);
        require(permissions.equals(java.util.Set.of(java.nio.file.attribute.PosixFilePermission.OWNER_READ,
                        java.nio.file.attribute.PosixFilePermission.OWNER_WRITE)), "Fixture DB configuration must be owner-only");
        java.util.Properties settings = new java.util.Properties();
        try (var input = Files.newInputStream(configuration, LinkOption.NOFOLLOW_LINKS)) { settings.load(input); }
        String databaseUser = settings.getProperty("spring.datasource.username");
        String databaseCredential = settings.getProperty("spring.datasource.password");
        require(databaseUser != null && !databaseUser.isBlank() && databaseCredential != null && !databaseCredential.isBlank(),
                "Explicit isolated fixture DB credentials are required");
        try (FileChannel channel = FileChannel.open(lockFile, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
             FileLock lock = channel.tryLock()) {
            require(lock != null, "Qualification data lock is owned; do not seed a live child");
            Class.forName("org.h2.Driver");
            try (Connection db = DriverManager.getConnection("jdbc:h2:file:" + database
                    + ";IFEXISTS=TRUE;DB_CLOSE_ON_EXIT=FALSE;LOCK_TIMEOUT=1000", databaseUser, databaseCredential)) {
                db.setAutoCommit(false);
                try {
                    seed(db, json, gameId, simulationId);
                    db.commit();
                } catch (Exception failure) {
                    db.rollback();
                    throw failure;
                }
            }
        }
        // Receipt metadata only: never emit state JSON or the full fixture document.
        ObjectNode result = json.createObjectNode().put("marker", MARKER).put("synthetic", true)
                .put("offline", true).put("engineAdvanced", false).put("llmInvoked", false)
                .put("campaignId", gameId).put("simulationId", simulationId)
                .put("currentWeek", 1).put("latestWeek", 0).put("sourceChoiceCount", 16);
        System.out.println(json.writeValueAsString(result));
    }

    private static void seed(Connection db, ObjectMapper json, long gameId, long simulationId) throws Exception {
        try (var query = db.prepareStatement("SELECT name FROM game WHERE id = ?")) {
            query.setLong(1, gameId);
            try (var row = query.executeQuery()) {
                require(row.next() && CAMPAIGN_NAME.equals(row.getString(1)) && !row.next(),
                        "Campaign is not the exact disposable setup fixture");
            }
        }
        String originalState;
        long version;
        try (var query = db.prepareStatement("SELECT game_id, name, current_week, state_json, state_version "
                + "FROM world_simulation WHERE id = ? FOR UPDATE")) {
            query.setLong(1, simulationId);
            try (var row = query.executeQuery()) {
                require(row.next(), "Setup simulation does not exist");
                require(row.getLong(1) == gameId && SIMULATION_NAME.equals(row.getString(2)),
                        "Simulation is not owned by this disposable campaign");
                require(row.getInt(3) == 0, "Only a fresh week-zero simulation may be seeded");
                originalState = row.getString(4);
                version = row.getLong(5);
                require(!row.wasNull() && !row.next(), "Missing version or duplicate simulation");
            }
        }
        try (var query = db.prepareStatement("SELECT COUNT(*) FROM world_sim_week_result WHERE simulation_id = ?")) {
            query.setLong(1, simulationId);
            try (var row = query.executeQuery()) {
                require(row.next() && row.getLong(1) == 0, "Refusing to replace persisted week results");
            }
        }
        String updatedState = withFixtureWeek(json, originalState, gameId);
        WeekResult result = fixture();
        try (var insert = db.prepareStatement("INSERT INTO world_sim_week_result "
                + "(simulation_id, week, result_json, created_at) VALUES (?, ?, ?, ?)")) {
            insert.setLong(1, simulationId); insert.setInt(2, result.getWeek());
            insert.setString(3, json.writeValueAsString(result));
            insert.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            require(insert.executeUpdate() == 1, "Fixture week insert did not affect one row");
        }
        try (var update = db.prepareStatement("UPDATE world_simulation SET current_week = ?, state_json = ?, "
                + "state_version = ?, updated_at = ? WHERE id = ? AND game_id = ? AND current_week = ? AND state_version = ?")) {
            update.setInt(1, result.getWeek() + 1); update.setString(2, updatedState);
            update.setLong(3, Math.addExact(version, 1)); update.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            update.setLong(5, simulationId); update.setLong(6, gameId); update.setInt(7, 0); update.setLong(8, version);
            require(update.executeUpdate() == 1, "Fixture state update lost ownership/version");
        }
    }

    private static String withFixtureWeek(ObjectMapper json, String originalState, long gameId) throws Exception {
        // Match Spring's persisted-state reader: derived getter-only fields (e.g.
        // SimAgent.active) may be serialized but have no setter. Validate the model
        // without treating them as writable fields; the ORIGINAL JSON is retained below.
        var reader = json.readerFor(WorldSimState.class)
                .without(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        WorldSimState state = reader.readValue(originalState);
        require(state.getGameId() != null && state.getGameId() == gameId && state.getWeek() == 0,
                "Canonical state ownership/week disagrees with persisted metadata");
        ObjectNode canonicalBefore = json.valueToTree(state);
        state.setWeek(1);
        ObjectNode canonicalAfter = json.valueToTree(state);
        canonicalBefore.remove("week");
        ObjectNode rest = canonicalAfter.deepCopy(); rest.remove("week");
        require(canonicalBefore.equals(rest), "Fixture changed non-week canonical state");
        // Retain the original JSON tree rather than reserializing away defaults/fields.
        // The new week is obtained from canonical WorldSimState serialization and revalidated.
        ObjectNode updated = (ObjectNode) json.readTree(originalState);
        updated.set("week", canonicalAfter.get("week"));
        String updatedState = json.writeValueAsString(updated);
        WorldSimState verified = reader.readValue(updatedState);
        require(verified.getWeek() == 1, "Invalid canonical state update");
        return updatedState;
    }

    private static WeekResult fixture() {
        List<WeekResult.GameplayChoice> choices = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            String id = "fixture.choice." + i;
            choices.add(WeekResult.GameplayChoice.builder().id(id).actionId("ProtectTarget")
                    .label("Synthetic public bridge option " + i)
                    .description("Synthetic fixture only: organize a public repair patrol; this card is inert.")
                    .importanceScore(0.95 - i * 0.02).magnitude(0.6).relativeBand("Local")
                    .targetId("fixture.market-bridge")
                    .sourceEventIds(List.of("fixture.public-notice"))
                    .sourcePressurePacketIds(List.of("fixture.repair-deadline"))
                    .sourceSituationIds(List.of("fixture.market-access"))
                    .domains(List.of("Security", "Economy"))
                    .risks(List.of("Synthetic forecast: repairs may divert the patrol"))
                    .opportunities(List.of("Synthetic forecast: preserve public market access"))
                    .rewards(Map.of("Trust", 0.4))
                    .continuity(WeekResult.ChoiceContinuity.builder().source("Incident").score(0.85)
                            .reasonTags(List.of("SyntheticFixture", "PublicNotice"))
                            .sourceTags(List.of(MARKER, "fixture.public-notice")).build())
                    .visibility(WeekResult.ChoiceVisibility.builder().playerKnowledge("Known")
                            .revealLevel("Direct").presentationMode("Direct").score(0.9)
                            .reasonTags(List.of("SyntheticFixture", "PublicEvidence"))
                            .evidenceLabels(List.of("Synthetic public bridge notice (fixture, not inferred fact)")).build())
                    .build());
        }
        return WeekResult.builder().week(0).title("Synthetic offline bridge-repair decision fixture")
                .gameplayChoices(choices)
                .majorEvents(List.of(WeekResult.VisibleEvent.builder().incidentId("fixture.public-notice")
                        .type("SyntheticFixture").mode("Direct").summary("Synthetic public repair notice; no simulation turn was advanced.").build()))
                .significantEvents(List.of(WeekResult.SignificantEvent.builder().id("fixture.consequence")
                        .title("Synthetic forecast: market access").description("Fixture uncertainty: repairs may preserve access before the fair.")
                        .status("Forecast").weekDue(2).importanceScore(0.8).magnitude(0.6).horizon("OneMonth")
                        .domains(List.of("Economy")).sourceTags(List.of(MARKER, "fixture.public-notice")).build()))
                .decisionTree(WeekResult.DecisionTreeNode.builder().id("fixture.root").kind("Root").depth(0)
                        .label("Synthetic repair outlook").summary("Inert fixture alternatives, not an execution plan")
                        .children(List.of(
                                WeekResult.DecisionTreeNode.builder().id("fixture.tree.choice").kind("Choice").depth(1)
                                        .label("Synthetic patrol").actionId("ProtectTarget").score(0.8).magnitude(0.6)
                                        .children(List.of(WeekResult.DecisionTreeNode.builder().id("fixture.tree.effect")
                                                .kind("ImmediateEffect").depth(2).label("Synthetic access preserved")
                                                .summary("Forecast only; no action has occurred").score(0.6).magnitude(0.4).build())).build(),
                                WeekResult.DecisionTreeNode.builder().id("fixture.tree.risk").kind("Risk").depth(1)
                                        .label("Synthetic delayed repairs").summary("Forecast only").score(0.3).magnitude(0.2).build()))
                        .build())
                .terminalForecasts(List.of(WeekResult.TerminalForecast.builder().terminalId("economic_ruin")
                        .label("Synthetic market disruption risk").pressure(0.3).probability(0.2).horizonWeeks(8)
                        .drivers(List.of("Synthetic forecast, not certainty", "Public bridge repair deadline", MARKER)).build()))
                .build();
    }

    private static void requireLayout() throws Exception {
        requireTable(Game.class, "game");
        requireTable(WorldSimulation.class, "world_simulation");
        requireTable(WorldSimWeekResult.class, "world_sim_week_result");
        requireColumn(WorldSimulation.class, "gameId", "game_id");
        requireColumn(WorldSimulation.class, "currentWeek", "current_week");
        requireColumn(WorldSimulation.class, "stateJson", "state_json");
        requireColumn(WorldSimulation.class, "stateVersion", "state_version");
        requireColumn(WorldSimWeekResult.class, "simulationId", "simulation_id");
        requireColumn(WorldSimWeekResult.class, "resultJson", "result_json");
        requireColumn(WorldSimWeekResult.class, "createdAt", "created_at");
    }
    private static void requireTable(Class<?> type, String expected) {
        Table table = type.getAnnotation(Table.class);
        require(table != null && expected.equals(table.name()), "Canonical JPA table layout changed: " + type.getName());
    }
    private static void requireColumn(Class<?> type, String field, String expected) throws Exception {
        Column column = type.getDeclaredField(field).getAnnotation(Column.class);
        require(column != null && expected.equals(column.name()), "Canonical JPA column layout changed: " + field);
    }
    private static ObjectMapper mapper() {
        return new ObjectMapper().registerModule(new JavaTimeModule()).disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }
    private static long positiveId(String value) {
        require(value.matches("[1-9][0-9]*"), "Expected positive fixture identifier");
        return Long.parseLong(value);
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
