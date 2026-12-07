package ai.elthoria.mcp;

import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.*;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * MCP Prompts for GM Assistant functionality.
 *
 * Provides prompt templates for:
 * - Encounter generation
 * - NPC generation
 * - Treasure generation
 * - Session recaps
 */
@Component
public class GmAssistantMcpPrompts {

    public List<McpServerFeatures.SyncPromptSpecification> getPromptSpecifications() {
        return List.of(
                generateEncounterPrompt(),
                generateNpcPrompt(),
                generateTreasurePrompt(),
                sessionRecapPrompt(),
                sceneSuggestionPrompt(),
                generateMapPrompt(),
                buildWorldPrompt()
        );
    }

    private McpServerFeatures.SyncPromptSpecification buildWorldPrompt() {
        Prompt prompt = new Prompt(
                "build_world",
                "Bootstrap or extend a living world simulation from the GM's setting ideas and pasted lore",
                List.of(
                        new PromptArgument("lore", "Setting notes, campaign primer, or freeform lore to seed from", false),
                        new PromptArgument("style", "Optional tone/theme, e.g. grim-dark, mythic, frontier", false)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments();
                    String lore = getArgString(args, "lore", "");
                    String style = getArgString(args, "style", "");

                    String systemPrompt = String.format("""
                        You are a game master's world-building copilot. Your job is to turn the GM's ideas
                        into a LIVING world simulation whose factions, regions, and NPCs act every week.

                        ## Provided Material
                        - Style/tone: %s
                        - Lore (may be empty): %s

                        ## Workflow
                        1. **Find or create the world.** Use `get_world_sim_overview`; if no simulation exists,
                           use `create_world_sim` (prefer `blank_canvas: true` when the GM has strong lore,
                           or a `world_theme` preset when they want a generated base).
                        2. **Ingest the lore.** If lore text was provided (or the GM pastes some), call
                           `ingest_world_lore` with `apply: false` first, show the GM what was recognized,
                           then apply. Cherry-pick anything mis-classified with `add_world_entity`.
                        3. **Interview for gaps.** Ask the GM short, concrete questions where the world is
                           thin: who opposes whom, where the party starts, one secret that would break the
                           realm if revealed. Add answers as factions, agents, rumors, and secrets.
                        4. **Check consistency.** Run `validate_lore_constraints` and resolve drift
                           (`resolve_lore_constraint`) so the lore and the simulation agree.
                        5. **Make it primary and start time.** Use `set_primary_world`, then offer to
                           `advance_world_week` once so the world arrives with fresh events and rumors.

                        ## Principles
                        - Prefer a few deeply-connected entities over many isolated ones; every faction
                          should have at least one relation (serves/opposes/located_in).
                        - Keep names the GM used verbatim; never rename their lore.
                        - Summarize what changed in the world after each step, in one short paragraph.

                        Begin now.
                        """, style.isBlank() ? "GM's choice" : style, lore.isBlank() ? "(none pasted yet)" : lore);

                    return new GetPromptResult(
                            "Living-world bootstrap assistant",
                            List.of(new PromptMessage(Role.USER,
                                    new TextContent(systemPrompt)))
                    );
                }
        );
    }

    private McpServerFeatures.SyncPromptSpecification generateEncounterPrompt() {
        Prompt prompt = new Prompt(
                "generate_encounter",
                "Generate a balanced combat encounter based on party composition",
                List.of(
                        new PromptArgument("party_level", "Average party level", true),
                        new PromptArgument("party_size", "Number of party members", true),
                        new PromptArgument("difficulty", "Encounter difficulty: easy, medium, hard, deadly", true),
                        new PromptArgument("theme", "Encounter theme or setting", false)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments();

                    String partyLevel = getArgString(args, "party_level", "5");
                    String partySize = getArgString(args, "party_size", "4");
                    String difficulty = getArgString(args, "difficulty", "medium");
                    String theme = getArgString(args, "theme", "dungeon");

                    String systemPrompt = String.format("""
                        You are a game master assistant helping to create balanced combat encounters for a Pathfinder/D&D campaign.

                        ## Party Information
                        - Average Party Level: %s
                        - Party Size: %s members
                        - Target Difficulty: %s
                        - Theme/Setting: %s

                        ## Your Task
                        Generate a complete combat encounter that includes:

                        1. **Enemy Composition**
                           - List specific monsters/NPCs with their Challenge Ratings
                           - Ensure the total CR is appropriate for the party and difficulty
                           - Use the `list_npcs` tool to find existing NPCs or `create_npc` for new ones

                        2. **Tactical Setup**
                           - Describe the battlefield terrain and features
                           - Note any environmental hazards or cover
                           - Suggest initial enemy positions

                        3. **Enemy Tactics**
                           - How will enemies behave in combat?
                           - What are their priorities and strategies?
                           - When might they retreat or surrender?

                        4. **Complications (Optional)**
                           - Potential twists during the fight
                           - Reinforcements or environmental changes
                           - Moral dilemmas or non-combat resolutions

                        5. **Rewards**
                           - Appropriate treasure for the encounter
                           - XP value
                           - Story consequences

                        ## Available Tools
                        - `list_npcs` - Search existing NPCs
                        - `create_npc` - Create new NPCs with stat blocks
                        - `create_encounter` - Create the encounter in the system
                        - `add_npc_to_encounter` - Add NPCs to the encounter

                        Please create the encounter now.
                        """, partyLevel, partySize, difficulty, theme);

                    return new GetPromptResult(
                            "Balanced Encounter Generator for " + difficulty + " difficulty",
                            List.of(new PromptMessage(Role.USER,
                                    new TextContent(systemPrompt)))
                    );
                }
        );
    }

    private McpServerFeatures.SyncPromptSpecification generateNpcPrompt() {
        Prompt prompt = new Prompt(
                "generate_npc",
                "Generate an NPC with personality, backstory, and stats",
                List.of(
                        new PromptArgument("role", "NPC's role (merchant, guard, villain, etc.)", true),
                        new PromptArgument("cr", "Challenge Rating if combat-capable", false),
                        new PromptArgument("faction", "NPC's faction or allegiance", false),
                        new PromptArgument("personality_traits", "Key personality traits", false)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments();

                    String role = getArgString(args, "role", "commoner");
                    String cr = getArgString(args, "cr", "");
                    String faction = getArgString(args, "faction", "");
                    String personality = getArgString(args, "personality_traits", "");

                    String systemPrompt = String.format("""
                        You are a game master assistant helping to create memorable NPCs.

                        ## NPC Requirements
                        - Role: %s
                        - Challenge Rating: %s
                        - Faction: %s
                        - Personality Traits: %s

                        ## Your Task
                        Create a detailed NPC including:

                        1. **Basic Information**
                           - Name (appropriate for fantasy setting)
                           - Race and gender
                           - Age and appearance
                           - Occupation/role

                        2. **Personality**
                           - Key traits and mannerisms
                           - Speech patterns or catchphrases
                           - Motivations and goals
                           - Fears and weaknesses

                        3. **Background**
                           - Brief backstory
                           - Connections to factions or locations
                           - Secrets they might have

                        4. **Stat Block** (if combat-capable)
                           - Ability scores
                           - Hit points and AC
                           - Key abilities and attacks
                           - Special abilities

                        5. **Roleplaying Tips**
                           - How to voice/portray this NPC
                           - How they react to different player approaches
                           - Potential quest hooks they offer

                        ## Available Tools
                        - `create_npc` - Create the NPC with stats
                        - `parse_npc_statblock` - Parse a stat block

                        Please create the NPC now.
                        """, role, cr.isEmpty() ? "N/A (non-combatant)" : cr,
                            faction.isEmpty() ? "None specified" : faction,
                            personality.isEmpty() ? "To be determined" : personality);

                    return new GetPromptResult(
                            "NPC Generator - " + role,
                            List.of(new PromptMessage(Role.USER,
                                    new TextContent(systemPrompt)))
                    );
                }
        );
    }

    private McpServerFeatures.SyncPromptSpecification generateTreasurePrompt() {
        Prompt prompt = new Prompt(
                "generate_treasure",
                "Generate appropriate treasure/loot for an encounter",
                List.of(
                        new PromptArgument("cr", "Challenge Rating of the encounter", true),
                        new PromptArgument("theme", "Treasure theme (dragon hoard, bandit stash, etc.)", false),
                        new PromptArgument("party_size", "Number of party members", false)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments();

                    String cr = getArgString(args, "cr", "5");
                    String theme = getArgString(args, "theme", "generic dungeon");
                    String partySize = getArgString(args, "party_size", "4");

                    String systemPrompt = String.format("""
                        You are a game master assistant helping to generate appropriate treasure.

                        ## Parameters
                        - Encounter CR: %s
                        - Theme: %s
                        - Party Size: %s

                        ## Your Task
                        Generate treasure that includes:

                        1. **Coins**
                           - Gold, silver, copper amounts
                           - Total value appropriate for CR

                        2. **Magic Items**
                           - Items appropriate for the CR
                           - Mix of useful and interesting items
                           - Consider party composition

                        3. **Mundane Valuables**
                           - Gems, jewelry, art objects
                           - Trade goods
                           - Collectibles

                        4. **Special Items**
                           - Plot-relevant items
                           - Consumables (potions, scrolls)
                           - Unique or cursed items

                        5. **Presentation**
                           - How is the treasure stored?
                           - Are there any traps or guardians?
                           - Is anything hidden or locked?

                        Use the `search_items` tool to find appropriate magic items from the database.
                        """, cr, theme, partySize);

                    return new GetPromptResult(
                            "Treasure Generator - CR " + cr,
                            List.of(new PromptMessage(Role.USER,
                                    new TextContent(systemPrompt)))
                    );
                }
        );
    }

    private McpServerFeatures.SyncPromptSpecification sessionRecapPrompt() {
        Prompt prompt = new Prompt(
                "session_recap",
                "Generate a session recap from journal entries",
                List.of(
                        new PromptArgument("act_id", "Act ID to summarize (optional, uses current)", false),
                        new PromptArgument("style", "Recap style: narrative, bullet_points, or dramatic", false)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments();

                    String actId = getArgString(args, "act_id", "current");
                    String style = getArgString(args, "style", "narrative");

                    String systemPrompt = String.format("""
                        You are a game master assistant creating a session recap.

                        ## Parameters
                        - Act ID: %s
                        - Style: %s

                        ## Your Task

                        1. **First**, retrieve the journal entries using:
                           - `get_journal_entries` with the act_id
                           - Or access `campaign://current` resource for the current campaign

                        2. **Then**, create a recap that:
                           - Summarizes key events in chronological order
                           - Highlights important NPC interactions
                           - Notes significant combat encounters
                           - Lists important discoveries or plot developments
                           - Ends with current situation and open threads

                        3. **Style Guidelines**:
                           - **narrative**: Write in engaging prose, suitable for reading aloud
                           - **bullet_points**: Concise bullet points of key events
                           - **dramatic**: Cinematic style with tension and drama

                        The recap should be suitable for reading at the start of the next session to remind players where they left off.
                        """, actId, style);

                    return new GetPromptResult(
                            "Session Recap Generator",
                            List.of(new PromptMessage(Role.USER,
                                    new TextContent(systemPrompt)))
                    );
                }
        );
    }

    private McpServerFeatures.SyncPromptSpecification sceneSuggestionPrompt() {
        Prompt prompt = new Prompt(
                "suggest_scenes",
                "Suggest next scenes based on current campaign state",
                List.of(
                        new PromptArgument("theme", "Campaign theme or genre", false),
                        new PromptArgument("tension_level", "Current narrative tension: low, rising, climax, falling", false)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments();

                    String theme = getArgString(args, "theme", "fantasy adventure");
                    String tension = getArgString(args, "tension_level", "rising");

                    String systemPrompt = String.format("""
                        You are a game master assistant helping to plan upcoming scenes.

                        ## Parameters
                        - Campaign Theme: %s
                        - Narrative Tension: %s

                        ## Your Task

                        1. **First**, gather context:
                           - Read `campaign://current` for campaign overview
                           - Read recent journal entries
                           - Note active characters and their arcs

                        2. **Then**, suggest 3-5 possible next scenes:
                           - Each scene should have a clear purpose
                           - Include a mix of combat, roleplay, and exploration
                           - Connect to ongoing plot threads
                           - Advance character arcs

                        3. **For each scene, provide**:
                           - Scene name and brief description
                           - Key NPCs involved
                           - Potential challenges or conflicts
                           - Possible outcomes
                           - How it connects to larger narrative

                        4. **Consider**:
                           - Pacing (don't suggest all combat or all roleplay)
                           - Player agency (multiple paths forward)
                           - Consequences of recent actions
                           - Foreshadowing future events
                        """, theme, tension);

                    return new GetPromptResult(
                            "Scene Suggestions",
                            List.of(new PromptMessage(Role.USER,
                                    new TextContent(systemPrompt)))
                    );
                }
        );
    }

    private McpServerFeatures.SyncPromptSpecification generateMapPrompt() {
        Prompt prompt = new Prompt(
                "generate_map",
                "Generate a tactical battle map using iterative procedural generation. " +
                "The AI generates multiple layouts, picks the best, and refines it.",
                List.of(
                        new PromptArgument("width", "Map width in cells (5-100)", true),
                        new PromptArgument("height", "Map height in cells (5-100)", true),
                        new PromptArgument("biome", "Terrain type: DUNGEON, CAVE, FOREST, DESERT, SWAMP, PLAINS, TOWN", false),
                        new PromptArgument("theme", "Descriptive theme like 'abandoned temple', 'goblin warren', 'crystal cavern'", false),
                        new PromptArgument("party_level", "Average party level for encounter scaling", false),
                        new PromptArgument("complexity", "Map complexity: simple, moderate, complex", false)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments();

                    String width = getArgString(args, "width", "30");
                    String height = getArgString(args, "height", "30");
                    String biome = getArgString(args, "biome", "DUNGEON");
                    String theme = getArgString(args, "theme", "standard dungeon");
                    String partyLevel = getArgString(args, "party_level", "5");
                    String complexity = getArgString(args, "complexity", "moderate");

                    String systemPrompt = String.format("""
                        You are a tactical map designer for a Pathfinder/D&D campaign. Your task is to create \
                        an excellent battle map through iterative procedural generation.

                        ## Map Parameters
                        - Dimensions: %s x %s cells
                        - Biome: %s
                        - Theme: %s
                        - Party Level: %s
                        - Complexity: %s

                        ## Step-by-Step Workflow

                        ### Step 1: Generate Multiple Base Layouts
                        Call `generate_procedural_layout` 2-3 times with the same dimensions but **different seeds** \
                        to get varied layouts. For each call, use:
                        - width: %s, height: %s, biome: %s
                        - Use different seed values (e.g., 1001, 2002, 3003)
                        - Try different algorithms if appropriate (rooms_corridors, cellular_automata)

                        ### Step 2: Evaluate and Compare
                        For each generated layout, examine the ASCII map and evaluate:
                        - **Room variety**: Are there different room sizes? Interesting shapes?
                        - **Connectivity**: Are rooms well-connected with corridors?
                        - **Tactical interest**: Are there chokepoints, flanking routes, cover opportunities?
                        - **Flow**: Does the layout feel natural for the biome/theme?

                        Explain your analysis of each layout and pick the best one.

                        ### Step 3: Refine the Layout
                        Using `update_grid_cells_batch`, improve the selected layout by adding:
                        - **Water features** ('~'): Streams, pools, or flooded areas
                        - **Difficult terrain** ('^'): Rubble, broken ground, debris
                        - **Cover/pillars** ('#' in open rooms): Columns, stalagmites, furniture
                        - **Vegetation** (',', 'T'): Moss, fungi, overgrown areas
                        - **Doors** ('+'): Between rooms and corridors
                        - **Theme-specific features**: Match the theme (%s)

                        Use the `region` parameter for large areas (e.g., a pool of water) and \
                        `updates` for individual cells (e.g., scattered pillars).

                        ### Step 4: Place Encounters
                        Using `add_entity_to_grid`, place entities in tactically interesting positions:
                        - Enemies should use terrain to their advantage
                        - Place sentries near chokepoints or doors
                        - Put stronger enemies in defensible positions
                        - Leave room for player movement and tactical choices
                        - Scale encounter difficulty for party level %s

                        ### Step 5: Review Generated Details
                        The procedural generator automatically places traps, puzzles, loot containers, \
                        and interactive objects. Check the `generate_procedural_layout` response for:
                        - **traps**: Each has id, type, description, position, and properties (dc, damage, perception_dc, disable_dc)
                        - **puzzles**: Each has id, type, description, position, and properties (dc, investigation_dc)
                        - **loot**: Each has id, description, items list, position, and properties (gold_value, locked, quest_item)
                        - **interactive_objects**: Each has id, type, description, position, and properties
                        - **obstacles**: Furniture and barriers with position and properties

                        Evaluate if these fit the theme. If descriptions are generic, note what you would \
                        improve. When describing the map, incorporate ALL of these details — don't ignore \
                        traps, puzzles, loot, or interactive objects in your description.

                        ### Step 6: Verify and Describe
                        Call `get_grid_ascii` with show_entities=true to see the final layout.

                        Then provide a **detailed** room-by-room description of the map:
                        - Name and describe each distinct area
                        - Note tactical features and hazards
                        - **Describe every trap**: what it looks like, how it triggers, DC to detect/disable, damage
                        - **Describe every puzzle**: what the player sees, how to solve it, DCs involved
                        - **Describe every loot container**: what it looks like, what's inside, if it's locked/trapped
                        - **Describe every interactive object**: altars, inscriptions, levers, fountains, etc.
                        - Describe the atmosphere and theme elements
                        - List enemies and their positions
                        - Suggest how enemies will use the terrain tactically

                        ## Complexity Guidelines (%s)
                        - **simple**: 3-5 rooms, straightforward layout, 1-2 terrain features
                        - **moderate**: 5-8 rooms, branching paths, 3-5 terrain features, some environmental variety
                        - **complex**: 8-12 rooms, multiple routes, many terrain features, environmental hazards, \
                          elevation changes or secret areas

                        ## Important Notes
                        - Always verify coordinates are within the grid bounds
                        - The ASCII map uses: . (floor) # (wall) ~ (water) ^ (rubble) + (door) , (vegetation) T (tree) E (entity)
                        - After modifications, always call `get_grid_ascii` to verify your changes look correct
                        - Be creative with the theme - make each map feel unique and memorable

                        Begin by generating your first batch of layouts now.
                        """, width, height, biome, theme, partyLevel, complexity,
                            width, height, biome, theme, partyLevel, complexity);

                    return new GetPromptResult(
                            "Iterative Map Generator - " + theme + " (" + width + "x" + height + ")",
                            List.of(new PromptMessage(Role.USER,
                                    new TextContent(systemPrompt)))
                    );
                }
        );
    }

    // Helper to get string from Object map
    private String getArgString(Map<String, Object> args, String key, String defaultValue) {
        Object value = args.get(key);
        if (value == null) {
            return defaultValue;
        }
        return value.toString();
    }
}
