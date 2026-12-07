package ai.elthoria.datapopulator;

import ai.elthoria.models.Act;
import ai.elthoria.models.Game;
import ai.elthoria.models.Scene;
import ai.elthoria.repositories.ActRepository;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.repositories.SceneRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Populates test games with acts and scenes for testing.
 *
 * TWEAK THIS FILE TO:
 * - Add custom game structures
 * - Create different campaign scenarios
 * - Modify act/scene hierarchies
 */
@Component
@Transactional
public class GamePopulator extends BaseDataPopulator {

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private ActRepository actRepository;

    @Autowired
    private SceneRepository sceneRepository;

    @Override
    public String getName() {
        return "Games";
    }

    @Override
    public String getDescription() {
        return "Populates test games with acts and scenes for campaign management testing";
    }

    @Override
    public boolean isPopulated() {
        return gameRepository.count() >= getGameDefinitions().size();
    }

    @Override
    public int getExistingCount() {
        return (int) gameRepository.count();
    }

    @Override
    public void clear() {
        logger.info("Clearing games, acts, and scenes");
        sceneRepository.deleteAll();
        entityManager.flush();
        actRepository.deleteAll();
        entityManager.flush();
        gameRepository.deleteAll();
        entityManager.flush();
    }

    @Override
    protected List<PopulatedEntity> doPopulate() {
        List<PopulatedEntity> entities = new ArrayList<>();

        for (GameDefinition def : getGameDefinitions()) {
            try {
                Game game = createGame(def);
                game = persistEntity(game);

                // Create acts and scenes for this game
                int totalScenes = 0;
                for (int i = 0; i < def.acts.size(); i++) {
                    ActDefinition actDef = def.acts.get(i);
                    Act act = createAct(game, actDef, i + 1);
                    act = persistEntity(act);

                    // Create scenes for this act
                    for (int j = 0; j < actDef.scenes.size(); j++) {
                        SceneDefinition sceneDef = actDef.scenes.get(j);
                        Scene scene = createScene(act, sceneDef, j + 1);
                        scene = persistEntity(scene);
                        totalScenes++;
                    }
                }

                entities.add(createEntity(
                    "Game",
                    game.getId(),
                    game.getName(),
                    String.format("%s - %d acts, %d scenes",
                        def.gameSystem, def.acts.size(), totalScenes)
                ));

                logger.info("Created game: {} ({} acts, {} scenes)",
                    game.getName(), def.acts.size(), totalScenes);
            } catch (Exception e) {
                logger.error("Failed to create game: {}", def.name, e);
            }
        }

        return entities;
    }

    private Game createGame(GameDefinition def) {
        return Game.builder()
            .name(def.name)
            .description(def.description)
            .gameSystem(def.gameSystem)
            .createdAt(LocalDateTime.now())
            .build();
    }

    private Act createAct(Game game, ActDefinition def, int order) {
        return Act.builder()
            .game(game)
            .name(def.name)
            .description(def.description)
            .orderInCampaign(order)
            .build();
    }

    private Scene createScene(Act act, SceneDefinition def, int order) {
        return Scene.builder()
            .act(act)
            .name(def.name)
            .description(def.description)
            .orderInAct(order)
            .build();
    }

    /**
     * ==========================================
     * TWEAK THIS METHOD TO ADD/MODIFY GAMES
     * ==========================================
     */
    private List<GameDefinition> getGameDefinitions() {
        List<GameDefinition> games = new ArrayList<>();

        // =====================
        // TEST GAME 1: Classic Dungeon Crawl
        // =====================
        games.add(new GameDefinition(
            "Test Dungeon Crawl",
            "A classic dungeon crawl adventure for testing purposes",
            "Pathfinder 1e",
            List.of(
                new ActDefinition(
                    "The Hook",
                    "Heroes receive the call to adventure",
                    List.of(
                        new SceneDefinition("Tavern Meeting", "The party meets in a tavern and receives a quest"),
                        new SceneDefinition("Journey Begins", "The party sets out toward the dungeon"),
                        new SceneDefinition("Dungeon Entrance", "The party arrives at the dungeon entrance")
                    )
                ),
                new ActDefinition(
                    "The Descent",
                    "Heroes explore the dungeon depths",
                    List.of(
                        new SceneDefinition("First Level", "Goblin guards and traps"),
                        new SceneDefinition("Second Level", "Undead minions"),
                        new SceneDefinition("Third Level", "Elemental guardians"),
                        new SceneDefinition("The Treasury", "Treasure room with puzzles")
                    )
                ),
                new ActDefinition(
                    "The Confrontation",
                    "Heroes face the final challenge",
                    List.of(
                        new SceneDefinition("Boss Lair", "The dragon's chamber"),
                        new SceneDefinition("Final Battle", "Epic confrontation with the ancient dragon"),
                        new SceneDefinition("Escape", "The dungeon begins to collapse")
                    )
                )
            )
        ));

        // =====================
        // TEST GAME 2: Urban Intrigue
        // =====================
        games.add(new GameDefinition(
            "Test Urban Intrigue",
            "A mystery and investigation adventure in a major city",
            "Pathfinder 1e",
            List.of(
                new ActDefinition(
                    "The Murder",
                    "A noble is found dead under mysterious circumstances",
                    List.of(
                        new SceneDefinition("Crime Scene", "Investigation of the noble's manor"),
                        new SceneDefinition("Witness Interviews", "Talking to servants and neighbors"),
                        new SceneDefinition("First Clue", "Discovery of a mysterious symbol")
                    )
                ),
                new ActDefinition(
                    "The Investigation",
                    "Following leads through the city's underworld",
                    List.of(
                        new SceneDefinition("Thieves' Guild", "Seeking information from rogues"),
                        new SceneDefinition("Magic Shop", "Consulting a sage about the symbol"),
                        new SceneDefinition("Warehouse Raid", "Confronting cult members"),
                        new SceneDefinition("The Informant", "A turncoat reveals the mastermind")
                    )
                ),
                new ActDefinition(
                    "The Revelation",
                    "Exposing the conspiracy",
                    List.of(
                        new SceneDefinition("Noble Court", "Presenting evidence to authorities"),
                        new SceneDefinition("The Chase", "Pursuing the fleeing mastermind"),
                        new SceneDefinition("Final Confrontation", "Showdown with the villain")
                    )
                )
            )
        ));

        // =====================
        // TEST GAME 3: Wilderness Exploration
        // =====================
        games.add(new GameDefinition(
            "Test Wilderness Trek",
            "An exploration and survival adventure in untamed lands",
            "Pathfinder 1e",
            List.of(
                new ActDefinition(
                    "Setting Out",
                    "Preparation and initial journey",
                    List.of(
                        new SceneDefinition("Outfitting", "Gathering supplies in frontier town"),
                        new SceneDefinition("The Trail", "First days on the road")
                    )
                ),
                new ActDefinition(
                    "The Wilds",
                    "Deep in unexplored territory",
                    List.of(
                        new SceneDefinition("River Crossing", "Navigating dangerous waters"),
                        new SceneDefinition("Beast Encounter", "Facing wild predators"),
                        new SceneDefinition("Ancient Ruins", "Discovering a lost civilization"),
                        new SceneDefinition("Tribal Contact", "Meeting indigenous peoples")
                    )
                ),
                new ActDefinition(
                    "The Discovery",
                    "Finding the legendary location",
                    List.of(
                        new SceneDefinition("The Valley", "Entering the hidden paradise"),
                        new SceneDefinition("Guardian Spirits", "Tests by ancient protectors"),
                        new SceneDefinition("The Treasure", "Claiming the legendary artifact")
                    )
                )
            )
        ));

        // =====================
        // TEST GAME 4: Minimal test game
        // =====================
        games.add(new GameDefinition(
            "Minimal Test Game",
            "A minimal game for basic testing",
            "Pathfinder 1e",
            List.of(
                new ActDefinition(
                    "Act 1",
                    "First act",
                    List.of(
                        new SceneDefinition("Scene 1", "First scene")
                    )
                )
            )
        ));

        return games;
    }

    /**
     * Inner class to define game properties
     */
    private static class GameDefinition {
        final String name;
        final String description;
        final String gameSystem;
        final List<ActDefinition> acts;

        GameDefinition(String name, String description, String gameSystem, List<ActDefinition> acts) {
            this.name = name;
            this.description = description;
            this.gameSystem = gameSystem;
            this.acts = acts;
        }
    }

    /**
     * Inner class to define act properties
     */
    private static class ActDefinition {
        final String name;
        final String description;
        final List<SceneDefinition> scenes;

        ActDefinition(String name, String description, List<SceneDefinition> scenes) {
            this.name = name;
            this.description = description;
            this.scenes = scenes;
        }
    }

    /**
     * Inner class to define scene properties
     */
    private static class SceneDefinition {
        final String name;
        final String description;

        SceneDefinition(String name, String description) {
            this.name = name;
            this.description = description;
        }
    }
}
