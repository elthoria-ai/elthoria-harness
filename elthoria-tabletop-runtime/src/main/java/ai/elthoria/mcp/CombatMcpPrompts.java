package ai.elthoria.mcp;

import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.*;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * MCP Prompts for Combat-related functionality.
 *
 * Provides prompt templates for:
 * - Combat tactics
 * - Attack/spell narration
 * - Combat encounters
 */
@Component
public class CombatMcpPrompts {

    public List<McpServerFeatures.SyncPromptSpecification> getPromptSpecifications() {
        return List.of(
                combatTacticsPrompt(),
                describeAttackPrompt(),
                describeSpellPrompt(),
                runCombatEncounterPrompt()
        );
    }

    private McpServerFeatures.SyncPromptSpecification combatTacticsPrompt() {
        Prompt prompt = new Prompt(
                "combat_tactics",
                "Suggest combat tactics for a character or party",
                List.of(
                        new PromptArgument("character_id", "Character ID (optional, for single character tactics)", false),
                        new PromptArgument("encounter_context", "Description of the combat situation", false),
                        new PromptArgument("party_tactics", "Set to 'true' for party-wide tactics", false)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments();

                    String characterId = getArgString(args, "character_id", "");
                    String context = getArgString(args, "encounter_context", "");
                    boolean partyTactics = "true".equalsIgnoreCase(getArgString(args, "party_tactics", "false"));

                    String systemPrompt;
                    if (partyTactics) {
                        systemPrompt = String.format("""
                            You are a tactical combat advisor for a Pathfinder/D&D party.

                            ## Encounter Context
                            %s

                            ## Your Task

                            1. **Gather Party Information**
                               - Use `campaign://characters` to see all party members
                               - Get combat stats for each with `get_combat_sheet`
                               - Note party composition (tank, healer, damage, support)

                            2. **Analyze the Situation**
                               - What enemies are they facing?
                               - What is the terrain like?
                               - What resources do they have?
                               - What is the objective?

                            3. **Suggest Party Tactics**

                               **Formation:**
                               - Who should be in front?
                               - Ranged positioning
                               - Support positioning

                               **Turn Order Priorities:**
                               - Most important actions first round
                               - Buff/debuff timing
                               - Focus fire targets

                               **Synergies:**
                               - Ability combinations
                               - Spell combos
                               - Flanking opportunities

                               **Contingencies:**
                               - If things go wrong
                               - Retreat strategy
                               - Emergency healing

                            4. **Round-by-Round Suggestions**
                               - First round priorities
                               - Middle combat adjustments
                               - Finishing moves
                            """, context.isEmpty() ? "No specific context provided" : context);
                    } else {
                        systemPrompt = String.format("""
                            You are a tactical combat advisor for a Pathfinder/D&D character.

                            ## Character ID: %s
                            ## Encounter Context: %s

                            ## Your Task

                            1. **Analyze Character Capabilities**
                               - Use `get_character` for full details
                               - Use `get_combat_sheet` for combat stats
                               - Check equipped weapons and available spells

                            2. **Assess the Situation**
                               - Current HP and resources
                               - Active buffs
                               - Position relative to enemies

                            3. **Suggest Tactics**

                               **Action Priority:**
                               - Best standard action
                               - Move action options
                               - Swift/bonus actions available

                               **Attack Options:**
                               - Weapon attacks (calculate hit chance)
                               - Spell options
                               - Special abilities

                               **Defensive Considerations:**
                               - Should they fight defensive?
                               - Use cover or concealment?
                               - Buff themselves?

                               **Resource Management:**
                               - When to use limited resources
                               - Spell slot conservation
                               - Per-day abilities

                            4. **Specific Recommendations**
                               - Top 3 action choices with reasoning
                               - Risk assessment for each
                            """,
                                characterId.isEmpty() ? "Not specified" : characterId,
                                context.isEmpty() ? "General combat" : context);
                    }

                    return new GetPromptResult(
                            partyTactics ? "Party Combat Tactics" : "Character Combat Tactics",
                            List.of(new PromptMessage(Role.USER,
                                    new TextContent(systemPrompt)))
                    );
                }
        );
    }

    private McpServerFeatures.SyncPromptSpecification describeAttackPrompt() {
        Prompt prompt = new Prompt(
                "describe_attack",
                "Generate a dramatic narration of an attack",
                List.of(
                        new PromptArgument("attacker", "Name of the attacker", true),
                        new PromptArgument("defender", "Name of the defender", true),
                        new PromptArgument("weapon", "Weapon used", false),
                        new PromptArgument("hit", "Did the attack hit? (true/false)", true),
                        new PromptArgument("damage", "Damage dealt (if hit)", false),
                        new PromptArgument("critical", "Was it a critical hit? (true/false)", false)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments();

                    String attacker = getArgString(args, "attacker", "the attacker");
                    String defender = getArgString(args, "defender", "the defender");
                    String weapon = getArgString(args, "weapon", "their weapon");
                    boolean hit = "true".equalsIgnoreCase(getArgString(args, "hit", "true"));
                    String damage = getArgString(args, "damage", "");
                    boolean critical = "true".equalsIgnoreCase(getArgString(args, "critical", "false"));

                    String systemPrompt = String.format("""
                        You are a dramatic narrator for a fantasy combat scene.

                        ## Attack Details
                        - Attacker: %s
                        - Defender: %s
                        - Weapon: %s
                        - Result: %s
                        - Damage: %s
                        - Critical Hit: %s

                        ## Your Task
                        Write a vivid, exciting narration of this attack in 2-4 sentences.

                        **Guidelines:**
                        - Be dramatic but concise
                        - Describe the action cinematically
                        - Match tone to the outcome (triumphant for crits, tense for misses)
                        - Include sensory details (sounds, visuals)
                        - If it's a miss, describe a near-miss or blocked attack
                        - If it's a critical, make it especially impactful

                        Write the narration now:
                        """,
                            attacker,
                            defender,
                            weapon,
                            hit ? "HIT" : "MISS",
                            damage.isEmpty() ? "N/A" : damage,
                            critical ? "Yes" : "No");

                    return new GetPromptResult(
                            "Attack Narration",
                            List.of(new PromptMessage(Role.USER,
                                    new TextContent(systemPrompt)))
                    );
                }
        );
    }

    private McpServerFeatures.SyncPromptSpecification describeSpellPrompt() {
        Prompt prompt = new Prompt(
                "describe_spell",
                "Generate a dramatic narration of spellcasting",
                List.of(
                        new PromptArgument("caster", "Name of the spellcaster", true),
                        new PromptArgument("spell_name", "Name of the spell", true),
                        new PromptArgument("targets", "Target(s) of the spell", false),
                        new PromptArgument("effect", "What happened (damage, healing, buff, etc.)", false)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments();

                    String caster = getArgString(args, "caster", "the mage");
                    String spell = getArgString(args, "spell_name", "a spell");
                    String targets = getArgString(args, "targets", "the target");
                    String effect = getArgString(args, "effect", "");

                    String systemPrompt = String.format("""
                        You are a dramatic narrator for fantasy magic scenes.

                        ## Spell Details
                        - Caster: %s
                        - Spell: %s
                        - Target(s): %s
                        - Effect: %s

                        ## Your Task
                        Write a vivid, magical narration of this spellcasting in 2-4 sentences.

                        **Guidelines:**
                        - Describe the gathering and release of magical energy
                        - Include visual/auditory components (glowing runes, incantations, etc.)
                        - Show the spell's impact on the target(s)
                        - Match the tone to the spell type:
                          - Damage spells: violent, explosive
                          - Healing: warm, soothing
                          - Buffs: empowering, glowing
                          - Control: commanding, dominating
                        - Be dramatic but concise

                        Write the narration now:
                        """,
                            caster, spell, targets,
                            effect.isEmpty() ? "Unknown effect" : effect);

                    return new GetPromptResult(
                            "Spell Narration",
                            List.of(new PromptMessage(Role.USER,
                                    new TextContent(systemPrompt)))
                    );
                }
        );
    }

    private McpServerFeatures.SyncPromptSpecification runCombatEncounterPrompt() {
        Prompt prompt = new Prompt(
                "run_combat_encounter",
                "Help run a complete combat encounter",
                List.of(
                        new PromptArgument("encounter_id", "Encounter ID to run", false),
                        new PromptArgument("tracker_id", "Initiative tracker ID (if combat already started)", false)
                )
        );

        return new McpServerFeatures.SyncPromptSpecification(
                prompt,
                (exchange, request) -> {
                    Map<String, Object> args = request.arguments();

                    String encounterId = getArgString(args, "encounter_id", "");
                    String trackerId = getArgString(args, "tracker_id", "");

                    String systemPrompt = String.format("""
                        You are a Game Master assistant helping to run a combat encounter.

                        ## Parameters
                        - Encounter ID: %s
                        - Tracker ID: %s

                        ## Your Task

                        1. **Initialize Combat** (if no tracker_id)
                           - Use `get_encounter` to load encounter details
                           - Use `start_combat` to create initiative tracker
                           - Roll initiative for all combatants

                        2. **Run Each Round**

                           For each combatant's turn:
                           - Announce whose turn it is
                           - If player: suggest tactical options
                           - If NPC: decide and narrate their action
                           - Use `roll_attack` for attacks
                           - Use `roll_dice` for other rolls
                           - Track damage and conditions

                        3. **Provide Combat Updates**
                           - HP status of all combatants
                           - Active buffs/debuffs
                           - Position information
                           - Round counter

                        4. **Make It Exciting**
                           - Narrate attacks dramatically
                           - Describe the flow of battle
                           - React to critical hits/misses
                           - Build tension as HP gets low

                        5. **End Conditions**
                           - Track when enemies are defeated
                           - Note if players retreat
                           - Announce victory or defeat
                           - Use `end_combat` to close tracker

                        ## Available Tools
                        - `get_combat_status` - Check current state
                        - `next_turn` / `previous_turn` - Move through initiative
                        - `roll_attack`, `roll_dice` - Handle rolls
                        - `apply_buff`, `toggle_buff` - Manage conditions
                        - `describe_attack`, `describe_spell` - Narration prompts

                        Begin running the encounter now!
                        """,
                            encounterId.isEmpty() ? "Not specified" : encounterId,
                            trackerId.isEmpty() ? "Not yet created" : trackerId);

                    return new GetPromptResult(
                            "Combat Encounter Manager",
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
