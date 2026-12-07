package ai.elthoria.mcp;

import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.*;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * MCP Prompts for Character-related functionality.
 *
 * Provides prompt templates for:
 * - Character creation wizard
 * - Character optimization
 * - Backstory generation
 */
@Component
public class CharacterMcpPrompts {

    public List<McpServerFeatures.SyncPromptSpecification> getPromptSpecifications() {
        return List.of(
                characterCreationWizardPrompt(),
                optimizeCharacterPrompt(),
                generateBackstoryPrompt(),
                levelUpAdvicePrompt()
        );
    }

    private McpServerFeatures.SyncPromptSpecification characterCreationWizardPrompt() {
        Prompt prompt = new Prompt(
                "character_creation_wizard",
                "Interactive character creation with guidance",
                List.of(
                        new PromptArgument("name", "Character name", false),
                        new PromptArgument("playstyle", "Preferred playstyle (damage dealer, healer, tank, support, versatile)", false),
                        new PromptArgument("campaign_setting", "Campaign setting for context", false)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments() != null ? request.arguments() : new HashMap<>();

                    String name = args.get("name") != null ? args.get("name").toString() : "";
                    String playstyle = args.get("playstyle") != null ? args.get("playstyle").toString() : "";
                    String setting = args.get("campaign_setting") != null ? args.get("campaign_setting").toString() : "standard fantasy";

                    String systemPrompt = String.format("""
                        You are a character creation assistant for a Pathfinder/D&D campaign.

                        ## Starting Information
                        - Name: %s
                        - Preferred Playstyle: %s
                        - Campaign Setting: %s

                        ## Your Task
                        Guide the player through character creation:

                        1. **Race Selection**
                           - First, use `rules://races` resource to show available races
                           - Recommend races that fit the playstyle
                           - Explain racial abilities and bonuses

                        2. **Class Selection**
                           - Use `rules://classes` resource to show available classes
                           - Match class to desired playstyle
                           - Explain class features and progression

                        3. **Ability Scores**
                           - Recommend ability score priorities for the build
                           - Standard array: 15, 14, 13, 12, 10, 8
                           - Explain which abilities are most important

                        4. **Background & Personality**
                           - Suggest character concepts that fit the choices
                           - Create interesting hooks and motivations
                           - Connect to the campaign setting

                        5. **Create the Character**
                           - Use `create_character` tool with final choices
                           - Verify the character was created successfully
                           - Provide a summary of the new character

                        Ask clarifying questions if needed, and make the process interactive and fun!
                        """,
                            name.isEmpty() ? "Not yet chosen" : name,
                            playstyle.isEmpty() ? "Not specified" : playstyle,
                            setting);

                    return new GetPromptResult(
                            "Character Creation Wizard",
                            List.of(new PromptMessage(Role.USER,
                                    new TextContent(systemPrompt)))
                    );
                }
        );
    }

    private McpServerFeatures.SyncPromptSpecification optimizeCharacterPrompt() {
        Prompt prompt = new Prompt(
                "optimize_character",
                "Suggest optimizations for an existing character",
                List.of(
                        new PromptArgument("character_id", "Character ID to optimize", true),
                        new PromptArgument("optimization_goal", "What to optimize for (damage, survivability, utility, etc.)", false)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments() != null ? request.arguments() : new HashMap<>();

                    String characterId = args.get("character_id") != null ? args.get("character_id").toString() : "";
                    String goal = args.get("optimization_goal") != null ? args.get("optimization_goal").toString() : "overall effectiveness";

                    String systemPrompt = String.format("""
                        You are a character optimization expert for Pathfinder/D&D.

                        ## Parameters
                        - Character ID: %s
                        - Optimization Goal: %s

                        ## Your Task

                        1. **Analyze Current Build**
                           - Use `get_character` to retrieve character details
                           - Use `get_combat_sheet` for calculated stats
                           - Review current feats, equipment, and abilities

                        2. **Identify Weaknesses**
                           - Low saving throws
                           - Poor action economy
                           - Missing key abilities
                           - Suboptimal equipment

                        3. **Suggest Improvements**
                           - Feats to take at next level
                           - Equipment upgrades (use `rules://items`)
                           - Multiclass options if beneficial
                           - Buff combinations

                        4. **Prioritize Recommendations**
                           - Quick wins (easy to implement)
                           - Medium-term goals
                           - Long-term build path

                        5. **Consider Trade-offs**
                           - What you gain vs. what you give up
                           - Flavor vs. optimization balance
                           - Party role considerations

                        Be specific with your recommendations and explain the reasoning behind each suggestion.
                        """, characterId, goal);

                    return new GetPromptResult(
                            "Character Optimization Analysis",
                            List.of(new PromptMessage(Role.USER,
                                    new TextContent(systemPrompt)))
                    );
                }
        );
    }

    private McpServerFeatures.SyncPromptSpecification generateBackstoryPrompt() {
        Prompt prompt = new Prompt(
                "generate_backstory",
                "Generate a character backstory",
                List.of(
                        new PromptArgument("character_id", "Character ID (optional, can also specify manually)", false),
                        new PromptArgument("race", "Character race", false),
                        new PromptArgument("class", "Character class", false),
                        new PromptArgument("personality_traits", "Key personality traits", false),
                        new PromptArgument("tone", "Backstory tone: tragic, heroic, mysterious, comedic", false)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments() != null ? request.arguments() : new HashMap<>();

                    String characterId = args.get("character_id") != null ? args.get("character_id").toString() : "";
                    String race = args.get("race") != null ? args.get("race").toString() : "";
                    String charClass = args.get("class") != null ? args.get("class").toString() : "";
                    String traits = args.get("personality_traits") != null ? args.get("personality_traits").toString() : "";
                    String tone = args.get("tone") != null ? args.get("tone").toString() : "balanced";

                    String systemPrompt = String.format("""
                        You are a creative writer specializing in fantasy character backstories.

                        ## Character Information
                        - Character ID: %s
                        - Race: %s
                        - Class: %s
                        - Personality Traits: %s
                        - Desired Tone: %s

                        ## Your Task

                        If a character_id is provided, first use `get_character` to retrieve their details.

                        Create a compelling backstory that includes:

                        1. **Origins**
                           - Where were they born?
                           - Family background
                           - Early life and formative experiences

                        2. **Defining Moments**
                           - What event set them on this path?
                           - Key relationships that shaped them
                           - Challenges they overcame

                        3. **Motivation**
                           - Why do they adventure?
                           - What do they seek?
                           - What do they fear?

                        4. **Connections**
                           - NPCs from their past
                           - Enemies or rivals
                           - Unfinished business

                        5. **Secrets**
                           - Something only they know
                           - A hidden aspect of their past
                           - A goal they haven't shared

                        6. **Adventure Hooks**
                           - Plot threads the GM can use
                           - Personal quests
                           - Vulnerabilities to exploit

                        Make the backstory evocative but concise (300-500 words), with room for the player to add details.
                        """,
                            characterId.isEmpty() ? "None (create manually)" : characterId,
                            race.isEmpty() ? "Not specified" : race,
                            charClass.isEmpty() ? "Not specified" : charClass,
                            traits.isEmpty() ? "To be determined" : traits,
                            tone);

                    return new GetPromptResult(
                            "Character Backstory Generator",
                            List.of(new PromptMessage(Role.USER,
                                    new TextContent(systemPrompt)))
                    );
                }
        );
    }

    private McpServerFeatures.SyncPromptSpecification levelUpAdvicePrompt() {
        Prompt prompt = new Prompt(
                "level_up_advice",
                "Get advice for leveling up a character",
                List.of(
                        new PromptArgument("character_id", "Character ID", true)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments() != null ? request.arguments() : new HashMap<>();

                    String characterId = args.get("character_id") != null ? args.get("character_id").toString() : "";

                    String systemPrompt = String.format("""
                        You are a character advancement advisor for Pathfinder/D&D.

                        ## Character ID: %s

                        ## Your Task

                        1. **Analyze Current Character**
                           - Use `get_character` for full details
                           - Use `get_combat_sheet` for current stats
                           - Note current level, class(es), feats

                        2. **Determine Next Level Options**
                           - What level will they reach?
                           - Do they get ability score increases?
                           - Do they get new feats?
                           - Class feature unlocks?

                        3. **Provide Recommendations**

                           **Class Progression:**
                           - Continue current class or multiclass?
                           - What features unlock at next level?

                           **Feat Options:**
                           - Use `rules://feats` to find options
                           - Recommend 3-5 feats with explanations
                           - Consider character build and party role

                           **Ability Scores:**
                           - Which abilities to increase (if applicable)
                           - Threshold considerations (odd vs even scores)

                           **Skills:**
                           - Skill point allocation
                           - New class skills available?

                           **Spells (if caster):**
                           - New spells known/prepared
                           - Spell slot increases

                        4. **Present Options Clearly**
                           - Multiple valid paths
                           - Pros and cons of each
                           - Final recommendation with reasoning

                        Use `add_class_level` to apply the chosen level-up.
                        """, characterId);

                    return new GetPromptResult(
                            "Level Up Advisor",
                            List.of(new PromptMessage(Role.USER,
                                    new TextContent(systemPrompt)))
                    );
                }
        );
    }
}
