package ai.elthoria.services.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import ai.elthoria.mcp.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service for interactive MCP mode that creates step-by-step plans
 * and tracks changes for undo capability.
 */
@Service
public class InteractiveMcpService {

    @Autowired
    private McpToolRegistry toolRegistry;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Represents a single step in an execution plan
     */
    public static class PlanStep {
        private String id;
        private String toolName;
        private String toolDescription;
        private String category;
        private Map<String, Object> parameters;
        private String expectedResult;
        private List<String> affectedEntities;
        private boolean canUndo;
        private String undoDescription;
        private String status; // pending, approved, executed, rejected, failed
        private Object result;
        private String error;

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getToolName() { return toolName; }
        public void setToolName(String toolName) { this.toolName = toolName; }
        public String getToolDescription() { return toolDescription; }
        public void setToolDescription(String toolDescription) { this.toolDescription = toolDescription; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public Map<String, Object> getParameters() { return parameters; }
        public void setParameters(Map<String, Object> parameters) { this.parameters = parameters; }
        public String getExpectedResult() { return expectedResult; }
        public void setExpectedResult(String expectedResult) { this.expectedResult = expectedResult; }
        public List<String> getAffectedEntities() { return affectedEntities; }
        public void setAffectedEntities(List<String> affectedEntities) { this.affectedEntities = affectedEntities; }
        public boolean isCanUndo() { return canUndo; }
        public void setCanUndo(boolean canUndo) { this.canUndo = canUndo; }
        public String getUndoDescription() { return undoDescription; }
        public void setUndoDescription(String undoDescription) { this.undoDescription = undoDescription; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Object getResult() { return result; }
        public void setResult(Object result) { this.result = result; }
        public String getError() { return error; }
        public void setError(String error) { this.error = error; }
    }

    /**
     * Request to generate a plan from a natural language goal
     */
    public static class PlanRequest {
        private String goal;
        private Long campaignId;
        private Map<String, Object> context;

        public String getGoal() { return goal; }
        public void setGoal(String goal) { this.goal = goal; }
        public Long getCampaignId() { return campaignId; }
        public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
        public Map<String, Object> getContext() { return context; }
        public void setContext(Map<String, Object> context) { this.context = context; }
    }

    /**
     * Response containing a generated plan
     */
    public static class PlanResponse {
        private boolean success;
        private String message;
        private List<PlanStep> steps;
        private String planId;

        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public List<PlanStep> getSteps() { return steps; }
        public void setSteps(List<PlanStep> steps) { this.steps = steps; }
        public String getPlanId() { return planId; }
        public void setPlanId(String planId) { this.planId = planId; }
    }

    /**
     * Generate a plan from a natural language goal.
     * This analyzes the goal and determines which MCP tools to use.
     */
    public PlanResponse generatePlan(PlanRequest request) {
        PlanResponse response = new PlanResponse();
        response.setPlanId(UUID.randomUUID().toString());

        String goal = request.getGoal().toLowerCase().trim();
        List<PlanStep> steps = new ArrayList<>();

        try {
            // Analyze goal and create appropriate steps
            steps.addAll(parseGoalIntoSteps(goal, request.getCampaignId()));

            if (steps.isEmpty()) {
                response.setSuccess(false);
                response.setMessage("I couldn't understand the goal. Please be more specific about what you want to do.");
                return response;
            }

            response.setSuccess(true);
            response.setMessage("Plan created with " + steps.size() + " step(s)");
            response.setSteps(steps);

        } catch (Exception e) {
            response.setSuccess(false);
            response.setMessage("Error analyzing goal: " + e.getMessage());
        }

        return response;
    }

    /**
     * Parse a natural language goal into concrete plan steps
     */
    private List<PlanStep> parseGoalIntoSteps(String goal, Long campaignId) {
        List<PlanStep> steps = new ArrayList<>();

        // Pattern: Create NPC
        Pattern createNpcPattern = Pattern.compile(
            "create\\s+(?:an?\\s+)?(?:new\\s+)?npc\\s+(?:named?\\s+)?[\"']?([^\"']+)[\"']?",
            Pattern.CASE_INSENSITIVE
        );
        Matcher createNpcMatcher = createNpcPattern.matcher(goal);
        if (createNpcMatcher.find()) {
            String npcName = createNpcMatcher.group(1).trim();

            // Extract CR if specified
            String cr = "1";
            Pattern crPattern = Pattern.compile("cr\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
            Matcher crMatcher = crPattern.matcher(goal);
            if (crMatcher.find()) {
                cr = crMatcher.group(1);
            }

            // Extract creature type if specified
            String creatureType = "humanoid";
            Pattern typePattern = Pattern.compile("(humanoid|undead|dragon|beast|aberration|fiend|celestial|construct|elemental|fey|giant|monstrosity|ooze|plant)", Pattern.CASE_INSENSITIVE);
            Matcher typeMatcher = typePattern.matcher(goal);
            if (typeMatcher.find()) {
                creatureType = typeMatcher.group(1).toLowerCase();
            }

            PlanStep step = new PlanStep();
            step.setId(UUID.randomUUID().toString());
            step.setToolName("create_npc");
            step.setToolDescription("Create a new NPC/monster with the specified attributes");
            step.setCategory("npc");
            step.setParameters(Map.of(
                "name", npcName,
                "challenge_rating", cr,
                "creature_type", creatureType
            ));
            step.setExpectedResult("Creates a new NPC named \"" + npcName + "\" with CR " + cr);
            step.setAffectedEntities(List.of("New NPC: " + npcName));
            step.setCanUndo(true);
            step.setUndoDescription("Delete the NPC \"" + npcName + "\"");
            step.setStatus("pending");
            steps.add(step);
        }

        // Pattern: Create Character
        Pattern createCharPattern = Pattern.compile(
            "create\\s+(?:a\\s+)?(?:new\\s+)?(?:player\\s+)?character\\s+(?:named?\\s+)?[\"']?([^\"']+)[\"']?",
            Pattern.CASE_INSENSITIVE
        );
        Matcher createCharMatcher = createCharPattern.matcher(goal);
        if (createCharMatcher.find()) {
            String charName = createCharMatcher.group(1).trim();

            // Extract race
            String race = "Human";
            Pattern racePattern = Pattern.compile("(?:as\\s+a\\s+|race\\s+)(human|elf|dwarf|halfling|gnome|half-elf|half-orc|tiefling|dragonborn)", Pattern.CASE_INSENSITIVE);
            Matcher raceMatcher = racePattern.matcher(goal);
            if (raceMatcher.find()) {
                race = capitalize(raceMatcher.group(1));
            }

            // Extract class
            String className = "Fighter";
            Pattern classPattern = Pattern.compile("(fighter|wizard|rogue|cleric|barbarian|bard|druid|monk|paladin|ranger|sorcerer|warlock)\\s*(?:class|level)?", Pattern.CASE_INSENSITIVE);
            Matcher classMatcher = classPattern.matcher(goal);
            if (classMatcher.find()) {
                className = capitalize(classMatcher.group(1));
            }

            // Extract level
            int level = 1;
            Pattern levelPattern = Pattern.compile("level\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
            Matcher levelMatcher = levelPattern.matcher(goal);
            if (levelMatcher.find()) {
                level = Integer.parseInt(levelMatcher.group(1));
            }

            PlanStep step = new PlanStep();
            step.setId(UUID.randomUUID().toString());
            step.setToolName("create_character");
            step.setToolDescription("Create a new player character");
            step.setCategory("character");
            step.setParameters(Map.of(
                "name", charName,
                "race", race,
                "class_name", className,
                "level", level
            ));
            step.setExpectedResult("Creates a new " + race + " " + className + " (level " + level + ") named \"" + charName + "\"");
            step.setAffectedEntities(List.of("New Character: " + charName));
            step.setCanUndo(true);
            step.setUndoDescription("Delete the character \"" + charName + "\"");
            step.setStatus("pending");
            steps.add(step);
        }

        // Pattern: Roll dice
        Pattern rollPattern = Pattern.compile("roll\\s+(\\d+)?d(\\d+)(?:\\s*\\+\\s*(\\d+))?", Pattern.CASE_INSENSITIVE);
        Matcher rollMatcher = rollPattern.matcher(goal);
        if (rollMatcher.find()) {
            int numDice = rollMatcher.group(1) != null ? Integer.parseInt(rollMatcher.group(1)) : 1;
            int dieType = Integer.parseInt(rollMatcher.group(2));
            int modifier = rollMatcher.group(3) != null ? Integer.parseInt(rollMatcher.group(3)) : 0;

            String diceExpr = numDice + "d" + dieType + (modifier > 0 ? "+" + modifier : "");

            PlanStep step = new PlanStep();
            step.setId(UUID.randomUUID().toString());
            step.setToolName("roll_dice");
            step.setToolDescription("Roll dice with optional modifier");
            step.setCategory("dice");
            step.setParameters(Map.of("dice_expression", diceExpr));
            step.setExpectedResult("Rolls " + diceExpr + " and returns the result");
            step.setAffectedEntities(Collections.emptyList());
            step.setCanUndo(false);
            step.setStatus("pending");
            steps.add(step);
        }

        // Pattern: Add buff
        Pattern addBuffPattern = Pattern.compile(
            "add\\s+(?:a\\s+)?(?:\\+?(\\d+))?\\s*([a-z]+)\\s+buff\\s+to\\s+(?:character\\s+)?(?:id\\s+)?(\\d+|[\"']?[^\"']+[\"']?)",
            Pattern.CASE_INSENSITIVE
        );
        Matcher addBuffMatcher = addBuffPattern.matcher(goal);
        if (addBuffMatcher.find()) {
            int amount = addBuffMatcher.group(1) != null ? Integer.parseInt(addBuffMatcher.group(1)) : 2;
            String statType = addBuffMatcher.group(2).toUpperCase();
            String target = addBuffMatcher.group(3).replaceAll("[\"']", "");

            Map<String, Object> params = new HashMap<>();
            try {
                params.put("character_id", Long.parseLong(target));
            } catch (NumberFormatException e) {
                params.put("character_name", target);
            }
            params.put("stat_type", statType);
            params.put("amount", amount);

            PlanStep step = new PlanStep();
            step.setId(UUID.randomUUID().toString());
            step.setToolName("apply_buff_to_character");
            step.setToolDescription("Apply a stat buff to a character");
            step.setCategory("buff");
            step.setParameters(params);
            step.setExpectedResult("Adds +" + amount + " " + statType + " buff to character " + target);
            step.setAffectedEntities(List.of("Character: " + target));
            step.setCanUndo(true);
            step.setUndoDescription("Remove the " + statType + " buff");
            step.setStatus("pending");
            steps.add(step);
        }

        // Pattern: Search/list entities
        Pattern searchPattern = Pattern.compile("(?:find|search|look\\s+for|list)\\s+(?:all\\s+)?([a-z]+s?)", Pattern.CASE_INSENSITIVE);
        Matcher searchMatcher = searchPattern.matcher(goal);
        if (searchMatcher.find() && steps.isEmpty()) {
            String entityType = searchMatcher.group(1).toLowerCase().replaceAll("s$", "");

            // Map common names to entity types (use HashMap since we have more than 10 entries)
            Map<String, String> typeMapping = new HashMap<>();
            typeMapping.put("character", "character");
            typeMapping.put("player", "character");
            typeMapping.put("npc", "npc");
            typeMapping.put("monster", "npc");
            typeMapping.put("item", "item");
            typeMapping.put("weapon", "item");
            typeMapping.put("armor", "item");
            typeMapping.put("spell", "spell");
            typeMapping.put("feat", "feat");
            typeMapping.put("race", "race");
            typeMapping.put("class", "class");
            typeMapping.put("buff", "buff");

            String mappedType = typeMapping.getOrDefault(entityType, entityType);

            PlanStep step = new PlanStep();
            step.setId(UUID.randomUUID().toString());
            step.setToolName("list_all_entities");
            step.setToolDescription("List all entities of a specific type");
            step.setCategory("search");
            step.setParameters(Map.of(
                "entity_type", mappedType,
                "limit", 50
            ));
            step.setExpectedResult("Lists all " + mappedType + "s in the database");
            step.setAffectedEntities(Collections.emptyList());
            step.setCanUndo(false);
            step.setStatus("pending");
            steps.add(step);
        }

        // Pattern: Give item to character
        Pattern giveItemPattern = Pattern.compile(
            "give\\s+(?:the\\s+)?(?:item\\s+)?[\"']?([^\"']+)[\"']?\\s+to\\s+(?:character\\s+)?[\"']?([^\"']+)[\"']?",
            Pattern.CASE_INSENSITIVE
        );
        Matcher giveItemMatcher = giveItemPattern.matcher(goal);
        if (giveItemMatcher.find()) {
            String itemName = giveItemMatcher.group(1).trim();
            String charName = giveItemMatcher.group(2).trim();

            PlanStep step = new PlanStep();
            step.setId(UUID.randomUUID().toString());
            step.setToolName("add_item_to_inventory");
            step.setToolDescription("Add an item to a character's inventory");
            step.setCategory("equipment");
            step.setParameters(Map.of(
                "item_name", itemName,
                "character_name", charName
            ));
            step.setExpectedResult("Adds \"" + itemName + "\" to " + charName + "'s inventory");
            step.setAffectedEntities(List.of("Character: " + charName, "Item: " + itemName));
            step.setCanUndo(true);
            step.setUndoDescription("Remove \"" + itemName + "\" from inventory");
            step.setStatus("pending");
            steps.add(step);
        }

        return steps;
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
    }

    /**
     * Get the system prompt for interactive MCP mode
     */
    public String getInteractiveMcpSystemPrompt() {
        return """
            You are an Interactive MCP Assistant for a tabletop RPG campaign builder.

            Your role is to help users make changes to their campaign data safely and transparently.

            IMPORTANT RULES:
            1. ALWAYS create a plan BEFORE making any changes
            2. EXPLAIN what each change will do and what entities it affects
            3. ASK for confirmation before executing each step
            4. TRACK all changes so they can be undone
            5. WARN about irreversible changes

            When a user asks you to do something:
            1. Analyze their request
            2. Create a step-by-step plan showing:
               - Tool to use
               - Parameters
               - Expected result
               - Affected entities
               - Whether it can be undone
            3. Present the plan and ask: "Do you want me to proceed with this plan?"
            4. Only execute after explicit approval
            5. After each step, show the result and ask before continuing

            Available tool categories:
            - character: Create, update, delete characters
            - npc: Manage NPCs and monsters
            - buff: Apply and manage buffs
            - equipment: Manage inventory and items
            - combat: Combat and initiative management
            - dice: Roll dice
            - spell: Spell management
            - campaign: Campaign structure
            - grid: Tactical grid operations
            - search: Find entities

            If a change cannot be undone, clearly warn the user before proceeding.

            Example response format:

            **Plan for: [User's Goal]**

            **Step 1: [Tool Name]**
            - Action: [What this will do]
            - Affects: [Entities that will change]
            - Undo: [How to reverse this, or "Cannot be undone"]

            **Step 2: [Tool Name]**
            ...

            Do you want me to proceed with this plan? (yes/no/modify)
            """;
    }
}
