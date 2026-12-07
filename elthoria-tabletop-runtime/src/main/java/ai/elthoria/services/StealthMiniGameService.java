package ai.elthoria.services;

import ai.elthoria.models.*;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.StealthMiniGameRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ai.elthoria.grid.model.Entity;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.StealthMiniGameDTO;
import ai.elthoria.util.BonusCalculator;
import ai.elthoria.util.BonusQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class StealthMiniGameService {

    @Autowired
    private StealthMiniGameRepository stealthMiniGameRepository;

    @Autowired
    private CharacterRepository characterRepository;

    @Autowired
    private DiceRollerService diceRollerService;

    private final Random random = new Random();

    /**
     * Save a stealth mini-game (for applying custom modifiers)
     */
    @Transactional
    public StealthMiniGame saveGame(StealthMiniGame game) {
        return stealthMiniGameRepository.save(game);
    }

    /**
     * Start a new stealth mini-game for a character
     * @param characterId the character playing
     * @param objective the mission objective
     * @param numberOfChallenges number of challenges to generate
     * @param crowdDensity crowd density (0=none, 1=sparse, 2=moderate, 3=dense, 4=packed) - affects DC
     * @param patrolLevel patrol presence (0=none, 1=light, 2=moderate, 3=heavy) - affects DC
     * @param timeLimit optional time limit in rounds (0 = no limit)
     */
    @Transactional
    public StealthMiniGame startNewGame(Long characterId, String objective, int numberOfChallenges,
                                        int crowdDensity, int patrolLevel, int timeLimit) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found with id: " + characterId));

        // Create new game with environmental factors
        StealthMiniGame game = StealthMiniGame.builder()
                .character(character)
                .objective(objective)
                .alertLevel(0)
                .maxAlertLevel(5)
                .currentChallengeIndex(0)
                .status(GameStatus.IN_PROGRESS)
                .gameMode(StealthGameMode.STANDARD)
                // Crowd factors
                .crowdDensity(crowdDensity)
                .crowdAwareness(0)
                .distractionLevel(0)
                .crowdHostilityLevel(0)
                // Patrol factors - patrolAlertBonus starts at patrolLevel
                .patrolAlertBonus(patrolLevel)
                .patrolRotationInterval(patrolLevel > 0 ? Math.max(2, 5 - patrolLevel) : 0) // Heavy patrol = faster rotation
                .roundsUntilRotation(patrolLevel > 0 ? Math.max(2, 5 - patrolLevel) : 0)
                // Time limit
                .timeLimit(timeLimit)
                .currentRound(1)
                .timeBonus(0)
                .createdAt(LocalDateTime.now())
                .build();

        // Generate challenges using oracle
        for (int i = 0; i < numberOfChallenges; i++) {
            Challenge challenge = generateChallenge(i);
            game.addChallenge(challenge);
        }

        StringBuilder logMsg = new StringBuilder("Game started with objective: " + objective);
        if (crowdDensity > 0) {
            logMsg.append(String.format(" | Crowd: %s", getCrowdDensityLabel(crowdDensity)));
        }
        if (patrolLevel > 0) {
            logMsg.append(String.format(" | Patrols: %s", getPatrolLevelLabel(patrolLevel)));
        }
        if (timeLimit > 0) {
            logMsg.append(String.format(" | Time limit: %d rounds", timeLimit));
        }
        game.appendLog(logMsg.toString());

        return stealthMiniGameRepository.save(game);
    }

    /**
     * Start a new stealth mini-game (simplified version without environmental factors)
     */
    @Transactional
    public StealthMiniGame startNewGame(Long characterId, String objective, int numberOfChallenges) {
        return startNewGame(characterId, objective, numberOfChallenges, 0, 0, 0);
    }

    private String getCrowdDensityLabel(int density) {
        switch (density) {
            case 0: return "None";
            case 1: return "Sparse";
            case 2: return "Moderate";
            case 3: return "Dense";
            case 4: return "Packed";
            default: return "Unknown";
        }
    }

    private String getPatrolLevelLabel(int level) {
        switch (level) {
            case 0: return "None";
            case 1: return "Light";
            case 2: return "Moderate";
            case 3: return "Heavy";
            default: return "Unknown";
        }
    }

    /**
     * Generate a challenge using the oracle (d20 roll)
     */
    private Challenge generateChallenge(int orderIndex) {
        int oracleRoll = diceRollerService.rollDie(20);
        ChallengeType type = ChallengeType.rollOracle(oracleRoll);

        // Calculate DC based on challenge type
        int baseDC = type.getBaseDC();
        int diceRange = type.getDiceRange();
        int dcModifier = diceRange > 0 ? diceRollerService.rollDie(diceRange) : 0;
        int finalDC = baseDC + dcModifier;

        return Challenge.builder()
                .challengeType(type)
                .dc(finalDC)
                .completed(false)
                .orderIndex(orderIndex)
                .build();
    }

    /**
     * Perform a skill check against the current challenge
     */
    @Transactional
    public SkillCheckResult performSkillCheck(Long gameId, SkillType skillType, boolean isCreativeUse) {
        StealthMiniGame game = stealthMiniGameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found with id: " + gameId));

        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            throw new RuntimeException("Game is not in progress");
        }

        Challenge currentChallenge = game.getCurrentChallenge();
        if (currentChallenge == null) {
            throw new RuntimeException("No current challenge");
        }

        RPGCharacter character = game.getCharacter();

        // Calculate skill bonus
        int skillBonus = calculateSkillBonus(character, skillType);

        // Roll d20
        int roll = diceRollerService.rollDie(20);
        int total = roll + skillBonus;

        // Get the DC (may be modified if creative use)
        int dc = currentChallenge.getDc();
        if (isCreativeUse) {
            // Creative use might have modified DC (GM discretion)
            // For now, we'll apply a small modifier based on appropriateness
            dc = calculateCreativeUseDC(currentChallenge.getChallengeType(), skillType, dc);
        }

        // Apply patrol and crowd modifiers to DC
        dc += game.getTotalDCModifier();
        dc = Math.max(5, dc); // Minimum DC of 5

        // Determine outcome
        boolean success = total >= dc;
        int margin = total - dc;

        SkillCheckResult result = new SkillCheckResult();
        result.setRoll(roll);
        result.setBonus(skillBonus);
        result.setTotal(total);
        result.setDc(dc);
        result.setSuccess(success);
        result.setMargin(margin);

        // Handle the result
        if (success) {
            // Success - complete the challenge
            game.completeCurrentChallenge();
            game.appendLog(String.format("SUCCESS: %s check (%d+%d=%d vs DC %d) - %s overcome",
                    skillType.getName(), roll, skillBonus, total, dc, currentChallenge.getChallengeType().getDescription()));
            result.setMessage("Success! Challenge overcome.");

            if (game.getStatus() == GameStatus.SUCCESS) {
                result.setMessage("Success! Objective reached - all challenges completed!");
            }
        } else {
            // Failure - increase alert level
            int alertIncrease = (margin <= -6) ? 2 : 1;
            game.increaseAlertLevel(alertIncrease);

            game.appendLog(String.format("FAILURE: %s check (%d+%d=%d vs DC %d) - Alert level increased by %d to %d",
                    skillType.getName(), roll, skillBonus, total, dc, alertIncrease, game.getAlertLevel()));

            if (game.getStatus() == GameStatus.DETECTED) {
                result.setMessage(String.format("Failure! Detected - Alert level reached maximum (%d/%d)",
                        game.getAlertLevel(), game.getMaxAlertLevel()));
            } else {
                // Add a new challenge on critical failure
                if (margin <= -6) {
                    Challenge newChallenge = generateChallenge(game.getChallenges().size());
                    game.addChallenge(newChallenge);
                    game.appendLog("Critical failure - New challenge added!");
                    result.setMessage(String.format("Critical Failure! Alert level increased by 2. New challenge added!"));
                } else {
                    result.setMessage(String.format("Failure. Alert level increased to %d/%d",
                            game.getAlertLevel(), game.getMaxAlertLevel()));
                }
            }
        }

        stealthMiniGameRepository.save(game);
        return result;
    }

    /**
     * Calculate the skill bonus for a character (public for API access)
     */
    public int calculateSkillBonus(RPGCharacter character, SkillType skillType) {
        BonusCalculator calculator = new BonusCalculator(character);

        // Get ranks
        int ranks = character.getCharacterSkills().stream()
                .filter(cs -> cs.getSkillType() == skillType)
                .mapToInt(CharacterSkill::getRanks)
                .findFirst().orElse(0);

        // Get ability modifier
        int abilityMod = calculator.calculateAbilityModifier(skillType.getKeyAbility());

        // Check if class skill
        boolean isClassSkill = character.getCharacterClasses().stream()
                .anyMatch(cc -> cc.getRpgClass().getClassSkillTypes().contains(skillType));
        int classSkillBonus = (ranks > 0 && isClassSkill) ? 3 : 0;

        // Get armor check penalty if applicable
        int acp = 0;
        if (skillType.hasArmorCheckPenalty()) {
            CalculatedBonus acpBonus = calculator.calculateBonus(
                    BonusQuery.builder()
                            .unifiedBonusType(UnifiedBonusType.ARMOR_CHECK_PENALTY)
                            .build()
            );
            acp = (int) acpBonus.getFixedBonus();
        }

        // Get miscellaneous bonuses from generic SKILL_CHECK type
        CalculatedBonus skillCheckBonus = calculator.calculateBonus(
                BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.SKILL_CHECK)
                        .abilityType(skillType.getKeyAbility())
                        .build()
        );
        int miscBonus = (int) skillCheckBonus.getFixedBonus();

        // Get skill-specific bonuses (e.g., STEALTH_SKILL, PERCEPTION_SKILL, etc.)
        UnifiedBonusType skillSpecificType = mapSkillToUnifiedBonusType(skillType);
        if (skillSpecificType != null) {
            CalculatedBonus specificBonus = calculator.calculateBonus(
                    BonusQuery.builder()
                            .unifiedBonusType(skillSpecificType)
                            .build()
            );
            miscBonus += (int) specificBonus.getFixedBonus();
        }

        // For Knowledge skills, also collect KNOWLEDGE_SKILL bonuses (e.g., Bardic Knowledge)
        if (skillType.isKnowledgeSkill()) {
            CalculatedBonus knowledgeBonus = calculator.calculateBonus(
                    BonusQuery.builder()
                            .unifiedBonusType(UnifiedBonusType.KNOWLEDGE_SKILL)
                            .build()
            );
            miscBonus += (int) knowledgeBonus.getFixedBonus();
        }

        return ranks + abilityMod + classSkillBonus + miscBonus + acp;
    }

    /**
     * Maps a SkillType enum to the corresponding UnifiedBonusType for skill-specific bonuses.
     */
    private UnifiedBonusType mapSkillToUnifiedBonusType(SkillType skillType) {
        switch (skillType) {
            case ACROBATICS: return UnifiedBonusType.ACROBATICS_SKILL;
            case APPRAISE: return UnifiedBonusType.APPRAISE_SKILL;
            case BLUFF: return UnifiedBonusType.BLUFF_SKILL;
            case CLIMB: return UnifiedBonusType.CLIMB_SKILL;
            case CRAFT: return UnifiedBonusType.CRAFT_SKILL;
            case DIPLOMACY: return UnifiedBonusType.DIPLOMACY_SKILL;
            case DISABLE_DEVICE: return UnifiedBonusType.DISABLE_DEVICE_SKILL;
            case DISGUISE: return UnifiedBonusType.DISGUISE_SKILL;
            case ESCAPE_ARTIST: return UnifiedBonusType.ESCAPE_ARTIST_SKILL;
            case FLY: return UnifiedBonusType.FLY_SKILL;
            case HANDLE_ANIMAL: return UnifiedBonusType.HANDLE_ANIMAL_SKILL;
            case HEAL: return UnifiedBonusType.HEAL_SKILL;
            case INTIMIDATE: return UnifiedBonusType.INTIMIDATE_SKILL;
            case KNOWLEDGE_ARCANA: return UnifiedBonusType.KNOWLEDGE_ARCANA_SKILL;
            case KNOWLEDGE_DUNGEONEERING: return UnifiedBonusType.KNOWLEDGE_DUNGEONEERING_SKILL;
            case KNOWLEDGE_ENGINEERING: return UnifiedBonusType.KNOWLEDGE_ENGINEERING_SKILL;
            case KNOWLEDGE_GEOGRAPHY: return UnifiedBonusType.KNOWLEDGE_GEOGRAPHY_SKILL;
            case KNOWLEDGE_HISTORY: return UnifiedBonusType.KNOWLEDGE_HISTORY_SKILL;
            case KNOWLEDGE_LOCAL: return UnifiedBonusType.KNOWLEDGE_LOCAL_SKILL;
            case KNOWLEDGE_NATURE: return UnifiedBonusType.KNOWLEDGE_NATURE_SKILL;
            case KNOWLEDGE_NOBILITY: return UnifiedBonusType.KNOWLEDGE_NOBILITY_SKILL;
            case KNOWLEDGE_PLANES: return UnifiedBonusType.KNOWLEDGE_PLANES_SKILL;
            case KNOWLEDGE_RELIGION: return UnifiedBonusType.KNOWLEDGE_RELIGION_SKILL;
            case LINGUISTICS: return UnifiedBonusType.LINGUISTICS_SKILL;
            case PERCEPTION: return UnifiedBonusType.PERCEPTION_SKILL;
            case PERFORM: return UnifiedBonusType.PERFORM_SKILL;
            case PROFESSION: return UnifiedBonusType.PROFESSION_SKILL;
            case RIDE: return UnifiedBonusType.RIDE_SKILL;
            case SENSE_MOTIVE: return UnifiedBonusType.SENSE_MOTIVE_SKILL;
            case SLEIGHT_OF_HAND: return UnifiedBonusType.SLEIGHT_OF_HAND_SKILL;
            case SPELLCRAFT: return UnifiedBonusType.SPELLCRAFT_SKILL;
            case STEALTH: return UnifiedBonusType.STEALTH_SKILL;
            case SURVIVAL: return UnifiedBonusType.SURVIVAL_SKILL;
            case SWIM: return UnifiedBonusType.SWIM_SKILL;
            case USE_MAGIC_DEVICE: return UnifiedBonusType.USE_MAGIC_DEVICE_SKILL;
            default: return null;
        }
    }

    /**
     * Calculate DC for creative skill use
     */
    private int calculateCreativeUseDC(ChallengeType challengeType, SkillType skillUsed, int baseDC) {
        // For creative use, adjust DC based on how appropriate the skill is
        // This is a simplified version - in a real game, the GM would determine this

        // If using the primary skill creatively, keep base DC
        if (skillUsed == challengeType.getPrimarySkill()) {
            return baseDC;
        }

        // Check for reasonable alternatives
        switch (challengeType) {
            case STATIONARY_GUARD:
            case PATROLLING_GUARDS:
                // Bluff, Diplomacy, or Disguise could work as alternatives
                if (skillUsed == SkillType.BLUFF || skillUsed == SkillType.DIPLOMACY ||
                        skillUsed == SkillType.DISGUISE || skillUsed == SkillType.SLEIGHT_OF_HAND) {
                    return baseDC + 2; // Slightly harder
                }
                break;

            case INQUISITIVE_NPC:
                // Stealth, Bluff, or Diplomacy
                if (skillUsed == SkillType.STEALTH || skillUsed == SkillType.BLUFF ||
                        skillUsed == SkillType.DIPLOMACY) {
                    return baseDC; // Equally valid
                }
                break;

            case COMPLEX_LOCK:
                // Sleight of Hand or Strength (break it)
                if (skillUsed == SkillType.SLEIGHT_OF_HAND || skillUsed == SkillType.CLIMB) {
                    return baseDC + 3;
                }
                break;

            case LIT_AREA:
                // Bluff (create distraction), Stealth
                if (skillUsed == SkillType.BLUFF || skillUsed == SkillType.SLEIGHT_OF_HAND) {
                    return baseDC + 2;
                }
                break;
        }

        // For other creative uses, increase DC significantly
        return baseDC + 5;
    }

    /**
     * Get all games for a character
     */
    public List<StealthMiniGameDTO> getGamesForCharacter(Long characterId) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found with id: " + characterId));

        return stealthMiniGameRepository.findByCharacter(character).stream()
                .map(StealthMiniGame::mapToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get a specific game
     */
    public Optional<StealthMiniGameDTO> getGame(Long gameId) {
        return stealthMiniGameRepository.findById(gameId)
                .map(StealthMiniGame::mapToDTO);
    }

    /**
     * Get the most recent game for a character
     */
    public Optional<StealthMiniGameDTO> getMostRecentGame(Long characterId) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found with id: " + characterId));

        return stealthMiniGameRepository.findTopByCharacterOrderByCreatedAtDesc(character)
                .map(StealthMiniGame::mapToDTO);
    }

    /**
     * Abandon a game
     */
    @Transactional
    public void abandonGame(Long gameId) {
        StealthMiniGame game = stealthMiniGameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found with id: " + gameId));

        game.setStatus(GameStatus.ABANDONED);
        game.setCompletedAt(LocalDateTime.now());
        game.appendLog("Game abandoned");

        stealthMiniGameRepository.save(game);
    }

    /**
     * Create a challenge from a grid entity (NPC/monster)
     * Uses the entity's Perception stat for DC calculation
     */
    private Challenge createChallengeFromEntity(Entity entity, int orderIndex) {
        // Extract entity info
        String entityId = entity.getId();
        String entityName = entity.getName();

        // Extract perception bonus from stat block
        Integer perceptionBonus = extractPerceptionBonus(entity);

        // Determine challenge type based on entity type
        ChallengeType type;
        if (entity.isNPC()) {
            type = ChallengeType.INQUISITIVE_NPC;
        } else if (entity.getType() != null && entity.getType().toLowerCase().contains("guard")) {
            type = ChallengeType.STATIONARY_GUARD;
        } else {
            // Default to stationary guard for monsters
            type = ChallengeType.STATIONARY_GUARD;
        }

        // Calculate DC based on perception (10 + perception bonus)
        // Add some randomness (1d6) to make it interesting
        int baseDC = 10 + (perceptionBonus != null ? perceptionBonus : 0);
        int dcModifier = diceRollerService.rollDie(6);
        int finalDC = baseDC + dcModifier;

        return Challenge.builder()
                .challengeType(type)
                .dc(finalDC)
                .completed(false)
                .orderIndex(orderIndex)
                .entityId(entityId)
                .entityName(entityName)
                .entityPerception(perceptionBonus)
                .build();
    }

    /**
     * Extract Perception bonus from an entity's stat block
     * Tries multiple approaches:
     * 1. Parse from skills list (e.g., "Perception +5")
     * 2. Calculate from Wisdom modifier (10 + WIS mod)
     * 3. Default to 0 if neither available
     */
    private Integer extractPerceptionBonus(Entity entity) {
        if (entity.getStatBlock() == null) {
            return 0;
        }

        var statBlock = entity.getStatBlock();

        // Try to parse from skills list
        if (statBlock.getSkills() != null && !statBlock.getSkills().isEmpty()) {
            for (String skill : statBlock.getSkills()) {
                if (skill.toLowerCase().contains("perception")) {
                    // Parse "Perception +5" or "Perception: +5"
                    String[] parts = skill.split("\\s+");
                    for (String part : parts) {
                        if (part.matches("[+-]?\\d+")) {
                            return Integer.parseInt(part.replace("+", ""));
                        }
                    }
                }
            }
        }

        // Try to calculate from Wisdom modifier
        if (statBlock.getAbilities() != null) {
            Integer wisdom = statBlock.getAbilities().get("WIS");
            if (wisdom == null) {
                wisdom = statBlock.getAbilities().get("Wisdom");
            }
            if (wisdom == null) {
                wisdom = statBlock.getAbilities().get("wisdom");
            }
            if (wisdom != null) {
                // Calculate modifier: (ability - 10) / 2
                int wisModifier = (int) Math.floor((wisdom - 10) / 2.0);
                return wisModifier;
            }
        }

        // Default to 0
        return 0;
    }

    /**
     * Start a new stealth mini-game with specific entities as challenges
     * Each entity becomes a guard/NPC challenge with DC based on their Perception
     */
    @Transactional
    public StealthMiniGame startNewGameWithEntities(Long characterId, String objective, List<Entity> entities) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found with id: " + characterId));

        // Create new game
        StealthMiniGame game = StealthMiniGame.builder()
                .character(character)
                .objective(objective)
                .alertLevel(0)
                .maxAlertLevel(5)
                .currentChallengeIndex(0)
                .status(GameStatus.IN_PROGRESS)
                .createdAt(LocalDateTime.now())
                .build();

        // Create challenges from entities
        for (int i = 0; i < entities.size(); i++) {
            Challenge challenge = createChallengeFromEntity(entities.get(i), i);
            game.addChallenge(challenge);
        }

        game.appendLog(String.format("Game started with objective: %s (%d entity-based challenges)",
                objective, entities.size()));
        return stealthMiniGameRepository.save(game);
    }

    /**
     * Result of a skill check
     */
    public static class SkillCheckResult {
        private int roll;
        private int bonus;
        private int total;
        private int dc;
        private boolean success;
        private int margin;
        private String message;
        // Additional fields for pickpocket/crowd results
        private Integer lootValue;
        private String lootDescription;
        private Integer distractionDuration;
        private boolean crowdIncited;

        // Getters and setters
        public int getRoll() { return roll; }
        public void setRoll(int roll) { this.roll = roll; }

        public int getBonus() { return bonus; }
        public void setBonus(int bonus) { this.bonus = bonus; }

        public int getTotal() { return total; }
        public void setTotal(int total) { this.total = total; }

        public int getDc() { return dc; }
        public void setDc(int dc) { this.dc = dc; }

        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }

        public int getMargin() { return margin; }
        public void setMargin(int margin) { this.margin = margin; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public Integer getLootValue() { return lootValue; }
        public void setLootValue(Integer lootValue) { this.lootValue = lootValue; }

        public String getLootDescription() { return lootDescription; }
        public void setLootDescription(String lootDescription) { this.lootDescription = lootDescription; }

        public Integer getDistractionDuration() { return distractionDuration; }
        public void setDistractionDuration(Integer distractionDuration) { this.distractionDuration = distractionDuration; }

        public boolean isCrowdIncited() { return crowdIncited; }
        public void setCrowdIncited(boolean crowdIncited) { this.crowdIncited = crowdIncited; }
    }

    // ========================================
    // PICKPOCKET MODE METHODS
    // ========================================

    /**
     * Start a new pickpocket-focused mini-game with environmental factors (legacy method without item DC)
     * @param characterId the character playing
     * @param objective the mission objective
     * @param numberOfChallenges number of challenges to generate
     * @param crowdDensity crowd density (0=none, 1=sparse, 2=moderate, 3=dense, 4=packed) - affects DC
     * @param patrolLevel patrol presence (0=none, 1=light, 2=moderate, 3=heavy) - affects DC
     * @param targets optional specific target entities
     */
    @Transactional
    public StealthMiniGame startPickpocketGame(Long characterId, String objective, int numberOfChallenges,
                                               int crowdDensity, int patrolLevel, List<Entity> targets) {
        return startPickpocketGame(characterId, objective, numberOfChallenges, crowdDensity, patrolLevel, targets, 0, new ArrayList<>());
    }

    /**
     * Start a new pickpocket-focused mini-game (simplified version without environmental factors)
     */
    @Transactional
    public StealthMiniGame startPickpocketGame(Long characterId, String objective, int numberOfChallenges, List<Entity> targets) {
        return startPickpocketGame(characterId, objective, numberOfChallenges, 0, 0, targets, 0, new ArrayList<>());
    }

    /**
     * Start a new pickpocket-focused mini-game with environmental factors and item DC settings
     * @param characterId the character playing
     * @param objective the mission objective
     * @param numberOfChallenges number of challenges to generate
     * @param crowdDensity crowd density (0=none, 1=sparse, 2=moderate, 3=dense, 4=packed) - affects DC
     * @param patrolLevel patrol presence (0=none, 1=light, 2=moderate, 3=heavy) - affects DC
     * @param targets optional specific target entities
     * @param defaultItemDC default item DC applied to all challenges
     * @param targetItemDCs per-target item DCs (index matches targets array)
     */
    @Transactional
    public StealthMiniGame startPickpocketGame(Long characterId, String objective, int numberOfChallenges,
                                               int crowdDensity, int patrolLevel, List<Entity> targets,
                                               int defaultItemDC, List<Integer> targetItemDCs) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found with id: " + characterId));

        StealthMiniGame game = StealthMiniGame.builder()
                .character(character)
                .objective(objective)
                .alertLevel(0)
                .maxAlertLevel(5)
                .currentChallengeIndex(0)
                .status(GameStatus.IN_PROGRESS)
                .gameMode(StealthGameMode.PICKPOCKET)
                // Crowd factors - crowds can help or hinder pickpocketing
                .crowdDensity(crowdDensity)
                .crowdAwareness(0)
                .distractionLevel(0)
                .crowdHostilityLevel(0)
                // Patrol factors
                .patrolAlertBonus(patrolLevel)
                .patrolRotationInterval(patrolLevel > 0 ? Math.max(2, 5 - patrolLevel) : 0)
                .roundsUntilRotation(patrolLevel > 0 ? Math.max(2, 5 - patrolLevel) : 0)
                .createdAt(LocalDateTime.now())
                .build();

        // Generate pickpocket challenges
        if (targets != null && !targets.isEmpty()) {
            // Create challenges from specific targets with per-target item DCs
            for (int i = 0; i < targets.size(); i++) {
                Challenge challenge = createPickpocketChallengeFromEntity(targets.get(i), i);
                // Apply item DC: use per-target if available, otherwise use default
                int itemDC = (targetItemDCs != null && i < targetItemDCs.size())
                        ? targetItemDCs.get(i)
                        : defaultItemDC;
                challenge.setItemDC(itemDC);
                game.addChallenge(challenge);
            }
        } else {
            // Generate random pickpocket challenges with default item DC
            for (int i = 0; i < numberOfChallenges; i++) {
                Challenge challenge = generatePickpocketChallenge(i);
                challenge.setItemDC(defaultItemDC);
                game.addChallenge(challenge);
            }
        }

        StringBuilder logMsg = new StringBuilder("Pickpocket game started with objective: " + objective);
        if (defaultItemDC > 0) {
            logMsg.append(String.format(" | Item DC: +%d", defaultItemDC));
        }
        if (crowdDensity > 0) {
            logMsg.append(String.format(" | Crowd: %s", getCrowdDensityLabel(crowdDensity)));
        }
        if (patrolLevel > 0) {
            logMsg.append(String.format(" | Patrols: %s", getPatrolLevelLabel(patrolLevel)));
        }
        game.appendLog(logMsg.toString());

        return stealthMiniGameRepository.save(game);
    }

    /**
     * Generate a random pickpocket challenge
     */
    private Challenge generatePickpocketChallenge(int orderIndex) {
        int oracleRoll = diceRollerService.rollDie(20);
        ChallengeType type = ChallengeType.rollPickpocketOracle(oracleRoll);

        int baseDC = type.getBaseDC();
        int diceRange = type.getDiceRange();
        int dcModifier = diceRange > 0 ? diceRollerService.rollDie(diceRange) : 0;
        int finalDC = baseDC + dcModifier;

        // Generate random loot
        int lootValue = 10 + diceRollerService.rollDie(100);
        String lootDescription = generateRandomLoot(lootValue);

        return Challenge.builder()
                .challengeType(type)
                .dc(finalDC)
                .completed(false)
                .orderIndex(orderIndex)
                .lootValue(lootValue)
                .lootDescription(lootDescription)
                .build();
    }

    /**
     * Create a pickpocket challenge from a specific target entity
     */
    private Challenge createPickpocketChallengeFromEntity(Entity entity, int orderIndex) {
        String entityId = entity.getId();
        String entityName = entity.getName();
        Integer perceptionBonus = extractPerceptionBonus(entity);

        // DC = 15 + target's perception + 1d6
        int baseDC = 15 + (perceptionBonus != null ? perceptionBonus : 0);
        int dcModifier = diceRollerService.rollDie(6);
        int finalDC = baseDC + dcModifier;

        // Determine loot based on entity type
        int lootValue = calculateEntityLootValue(entity);
        String lootDescription = generateEntityLoot(entity, lootValue);

        return Challenge.builder()
                .challengeType(ChallengeType.PICKPOCKET_TARGET)
                .dc(finalDC)
                .completed(false)
                .orderIndex(orderIndex)
                .entityId(entityId)
                .entityName(entityName)
                .entityPerception(perceptionBonus)
                .lootValue(lootValue)
                .lootDescription(lootDescription)
                .build();
    }

    /**
     * Generate random loot description
     */
    private String generateRandomLoot(int value) {
        String[] lowValueItems = {"copper coins", "a small trinket", "a worn handkerchief", "a wooden token"};
        String[] medValueItems = {"silver coins", "a silver ring", "a leather pouch", "a brass key"};
        String[] highValueItems = {"gold coins", "a gold necklace", "a gem-studded brooch", "a sealed letter"};
        String[] treasureItems = {"a valuable gem", "a platinum coin", "an enchanted amulet", "important documents"};

        if (value < 25) return lowValueItems[random.nextInt(lowValueItems.length)];
        if (value < 50) return medValueItems[random.nextInt(medValueItems.length)];
        if (value < 100) return highValueItems[random.nextInt(highValueItems.length)];
        return treasureItems[random.nextInt(treasureItems.length)];
    }

    /**
     * Calculate loot value based on entity type
     */
    private int calculateEntityLootValue(Entity entity) {
        int baseValue = 20 + diceRollerService.rollDie(50);

        // Nobles and merchants have more valuables
        String type = entity.getType() != null ? entity.getType().toLowerCase() : "";
        if (type.contains("noble") || type.contains("merchant")) {
            baseValue *= 3;
        } else if (type.contains("guard") || type.contains("soldier")) {
            baseValue /= 2; // Guards have less personal valuables
        }

        return baseValue;
    }

    /**
     * Generate loot description based on entity
     */
    private String generateEntityLoot(Entity entity, int value) {
        String type = entity.getType() != null ? entity.getType().toLowerCase() : "";

        if (type.contains("noble")) {
            return value > 50 ? "an ornate signet ring" : "a silk handkerchief with gold thread";
        } else if (type.contains("merchant")) {
            return value > 50 ? "a heavy coin purse" : "a set of merchant keys";
        } else if (type.contains("guard")) {
            return "a small coin pouch";
        }
        return generateRandomLoot(value);
    }

    /**
     * Perform a pickpocket attempt
     */
    @Transactional
    public SkillCheckResult performPickpocket(Long gameId) {
        StealthMiniGame game = stealthMiniGameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found with id: " + gameId));

        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            throw new RuntimeException("Game is not in progress");
        }

        Challenge currentChallenge = game.getCurrentChallenge();
        if (currentChallenge == null || !currentChallenge.getChallengeType().isPickpocketChallenge()) {
            throw new RuntimeException("Current challenge is not a pickpocket challenge");
        }

        RPGCharacter character = game.getCharacter();
        int skillBonus = calculateSkillBonus(character, SkillType.SLEIGHT_OF_HAND);

        int roll = diceRollerService.rollDie(20);
        int total = roll + skillBonus;

        // Apply all environmental modifiers (patrol, crowd, distraction, time pressure)
        // Also add item-specific DC if set
        int itemDC = currentChallenge.getItemDC() != null ? currentChallenge.getItemDC() : 0;
        int dc = currentChallenge.getDc() + game.getTotalDCModifier() + itemDC;
        dc = Math.max(5, dc); // Minimum DC of 5

        boolean success = total >= dc;
        int margin = total - dc;

        SkillCheckResult result = new SkillCheckResult();
        result.setRoll(roll);
        result.setBonus(skillBonus);
        result.setTotal(total);
        result.setDc(dc);
        result.setSuccess(success);
        result.setMargin(margin);

        if (success) {
            // Success - steal the loot!
            currentChallenge.setLootAcquired(true);
            game.recordPickpocket(currentChallenge.getLootValue() != null ? currentChallenge.getLootValue() : 0);
            game.completeCurrentChallenge();

            result.setLootValue(currentChallenge.getLootValue());
            result.setLootDescription(currentChallenge.getLootDescription());
            result.setMessage(String.format("Success! You steal %s (worth %d gp)!",
                    currentChallenge.getLootDescription(), currentChallenge.getLootValue()));

            game.appendLog(String.format("PICKPOCKET SUCCESS: Stole %s (Sleight of Hand %d+%d=%d vs DC %d)",
                    currentChallenge.getLootDescription(), roll, skillBonus, total, dc));

            if (game.getStatus() == GameStatus.SUCCESS) {
                result.setMessage(result.getMessage() + " All targets complete!");
            }
        } else {
            // Failure
            handlePickpocketFailure(game, currentChallenge, result, roll, skillBonus, total, dc, margin);
        }

        // Fade distraction each turn
        game.fadeDistraction();
        stealthMiniGameRepository.save(game);
        return result;
    }

    private void handlePickpocketFailure(StealthMiniGame game, Challenge challenge, SkillCheckResult result,
                                         int roll, int skillBonus, int total, int dc, int margin) {
        int alertIncrease = (margin <= -6) ? 2 : 1;
        game.increaseAlertLevel(alertIncrease);
        game.increaseCrowdAwareness(1);

        game.appendLog(String.format("PICKPOCKET FAILED: Sleight of Hand %d+%d=%d vs DC %d - Alert +%d",
                roll, skillBonus, total, dc, alertIncrease));

        if (game.getStatus() == GameStatus.DETECTED) {
            result.setMessage("Caught! You've been detected by the crowd!");
        } else if (margin <= -6) {
            // Critical failure - target notices and alerts others
            Challenge newChallenge = generatePickpocketChallenge(game.getChallenges().size());
            game.addChallenge(newChallenge);
            result.setMessage("Critical Failure! The target notices you and shouts for guards!");
        } else {
            result.setMessage(String.format("Failed. You fumble but avoid notice. Alert level: %d/%d",
                    game.getAlertLevel(), game.getMaxAlertLevel()));
        }
    }

    /**
     * Plant an item on a target
     */
    @Transactional
    public SkillCheckResult plantItem(Long gameId, String itemDescription) {
        StealthMiniGame game = stealthMiniGameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found with id: " + gameId));

        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            throw new RuntimeException("Game is not in progress");
        }

        Challenge currentChallenge = game.getCurrentChallenge();
        if (currentChallenge == null) {
            throw new RuntimeException("No current challenge");
        }

        // Update challenge with item to plant
        currentChallenge.setItemToPlant(itemDescription);

        RPGCharacter character = game.getCharacter();
        int skillBonus = calculateSkillBonus(character, SkillType.SLEIGHT_OF_HAND);

        int roll = diceRollerService.rollDie(20);
        int total = roll + skillBonus;

        // Planting is harder than stealing (+3 DC), plus all environmental modifiers
        int dc = currentChallenge.getDc() + 3 + game.getTotalDCModifier();
        dc = Math.max(5, dc);

        boolean success = total >= dc;
        int margin = total - dc;

        SkillCheckResult result = new SkillCheckResult();
        result.setRoll(roll);
        result.setBonus(skillBonus);
        result.setTotal(total);
        result.setDc(dc);
        result.setSuccess(success);
        result.setMargin(margin);

        if (success) {
            currentChallenge.setItemPlanted(true);
            game.recordPlantedItem();
            game.completeCurrentChallenge();

            result.setMessage(String.format("Success! You plant %s on the target!", itemDescription));
            game.appendLog(String.format("PLANT ITEM SUCCESS: Planted '%s' (Sleight of Hand %d+%d=%d vs DC %d)",
                    itemDescription, roll, skillBonus, total, dc));
        } else {
            int alertIncrease = (margin <= -6) ? 2 : 1;
            game.increaseAlertLevel(alertIncrease);

            game.appendLog(String.format("PLANT ITEM FAILED: Sleight of Hand %d+%d=%d vs DC %d",
                    roll, skillBonus, total, dc));

            if (game.getStatus() == GameStatus.DETECTED) {
                result.setMessage("Caught! The target feels you attempting to plant the item!");
            } else {
                result.setMessage(String.format("Failed. The target shifts before you can place the item. Alert: %d/%d",
                        game.getAlertLevel(), game.getMaxAlertLevel()));
            }
        }

        game.fadeDistraction();
        stealthMiniGameRepository.save(game);
        return result;
    }

    // ========================================
    // CROWD MANAGEMENT MODE METHODS
    // ========================================

    /**
     * Start a new crowd management mini-game
     */
    @Transactional
    public StealthMiniGame startCrowdGame(Long characterId, String objective, int numberOfChallenges,
                                          int crowdDensity, List<Entity> npcsPresent) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found with id: " + characterId));

        // Serialize NPCs to JSON
        String presentNpcsJson = null;
        if (npcsPresent != null && !npcsPresent.isEmpty()) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                List<Map<String, Object>> npcData = npcsPresent.stream()
                        .map(e -> {
                            Map<String, Object> data = new HashMap<>();
                            data.put("id", e.getId());
                            data.put("name", e.getName());
                            data.put("type", e.getType());
                            return data;
                        })
                        .collect(Collectors.toList());
                presentNpcsJson = mapper.writeValueAsString(npcData);
            } catch (JsonProcessingException e) {
                // Ignore serialization errors
            }
        }

        StealthMiniGame game = StealthMiniGame.builder()
                .character(character)
                .objective(objective)
                .alertLevel(0)
                .maxAlertLevel(5)
                .currentChallengeIndex(0)
                .status(GameStatus.IN_PROGRESS)
                .gameMode(StealthGameMode.CROWD_MANAGEMENT)
                .crowdDensity(crowdDensity)
                .crowdHostilityLevel(0)
                .distractionLevel(0)
                .crowdAwareness(0)
                .presentNpcs(presentNpcsJson)
                .createdAt(LocalDateTime.now())
                .build();

        // Generate crowd challenges
        for (int i = 0; i < numberOfChallenges; i++) {
            Challenge challenge = generateCrowdChallenge(i, crowdDensity);
            game.addChallenge(challenge);
        }

        game.appendLog(String.format("Crowd management game started. Density: %d, Objective: %s",
                crowdDensity, objective));
        return stealthMiniGameRepository.save(game);
    }

    /**
     * Generate a crowd management challenge
     */
    private Challenge generateCrowdChallenge(int orderIndex, int crowdDensity) {
        int oracleRoll = diceRollerService.rollDie(20);
        ChallengeType type = ChallengeType.rollCrowdOracle(oracleRoll);

        int baseDC = type.getBaseDC();
        int diceRange = type.getDiceRange();
        int dcModifier = diceRange > 0 ? diceRollerService.rollDie(diceRange) : 0;

        // Crowd density affects DC
        int densityModifier = crowdDensity * 2;
        int finalDC = baseDC + dcModifier + densityModifier;

        // Generate crowd size (affects certain challenge outcomes)
        int crowdSize = 10 + (crowdDensity * 10) + diceRollerService.rollDie(20);

        return Challenge.builder()
                .challengeType(type)
                .dc(finalDC)
                .completed(false)
                .orderIndex(orderIndex)
                .crowdSize(crowdSize)
                .crowdHostility(0) // Neutral by default
                .build();
    }

    /**
     * Create a distraction in the crowd
     */
    @Transactional
    public SkillCheckResult createDistraction(Long gameId, SkillType skillUsed) {
        StealthMiniGame game = stealthMiniGameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found with id: " + gameId));

        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            throw new RuntimeException("Game is not in progress");
        }

        RPGCharacter character = game.getCharacter();
        int skillBonus = calculateSkillBonus(character, skillUsed);

        int roll = diceRollerService.rollDie(20);
        int total = roll + skillBonus;

        // DC based on crowd awareness and density
        int dc = 12 + game.getCrowdAwareness() + (game.getCrowdDensity() * 2);

        boolean success = total >= dc;
        int margin = total - dc;

        SkillCheckResult result = new SkillCheckResult();
        result.setRoll(roll);
        result.setBonus(skillBonus);
        result.setTotal(total);
        result.setDc(dc);
        result.setSuccess(success);
        result.setMargin(margin);

        if (success) {
            // Calculate distraction duration based on margin
            int duration = Math.max(1, 1 + (margin / 5));
            game.addDistraction(duration);

            Challenge currentChallenge = game.getCurrentChallenge();
            if (currentChallenge != null) {
                currentChallenge.setDistractionCreated(true);
                currentChallenge.setDistractionDuration(duration);
            }

            result.setDistractionDuration(duration);
            result.setMessage(String.format("Success! You create a distraction lasting %d rounds. DCs reduced by %d!",
                    duration, duration * 2));
            game.appendLog(String.format("DISTRACTION: %s check %d+%d=%d vs DC %d - Duration: %d rounds",
                    skillUsed.getName(), roll, skillBonus, total, dc, duration));
        } else {
            game.increaseCrowdAwareness(1);
            result.setMessage("Failed. Your attempt to create a distraction draws suspicion.");
            game.appendLog(String.format("DISTRACTION FAILED: %s check %d+%d=%d vs DC %d",
                    skillUsed.getName(), roll, skillBonus, total, dc));
        }

        stealthMiniGameRepository.save(game);
        return result;
    }

    /**
     * Blend into the crowd to avoid detection
     */
    @Transactional
    public SkillCheckResult blendIntoCrowd(Long gameId) {
        StealthMiniGame game = stealthMiniGameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found with id: " + gameId));

        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            throw new RuntimeException("Game is not in progress");
        }

        Challenge currentChallenge = game.getCurrentChallenge();
        if (currentChallenge == null) {
            throw new RuntimeException("No current challenge");
        }

        RPGCharacter character = game.getCharacter();

        // Can use Disguise or Stealth, pick higher bonus
        int disguiseBonus = calculateSkillBonus(character, SkillType.DISGUISE);
        int stealthBonus = calculateSkillBonus(character, SkillType.STEALTH);
        SkillType skillUsed = disguiseBonus >= stealthBonus ? SkillType.DISGUISE : SkillType.STEALTH;
        int skillBonus = Math.max(disguiseBonus, stealthBonus);

        int roll = diceRollerService.rollDie(20);
        int total = roll + skillBonus;

        // DC modified by crowd factors
        int dc = currentChallenge.getDc() + game.getCrowdDCModifier();
        dc = Math.max(5, dc);

        boolean success = total >= dc;
        int margin = total - dc;

        SkillCheckResult result = new SkillCheckResult();
        result.setRoll(roll);
        result.setBonus(skillBonus);
        result.setTotal(total);
        result.setDc(dc);
        result.setSuccess(success);
        result.setMargin(margin);

        if (success) {
            game.completeCurrentChallenge();

            // Great success reduces crowd awareness
            if (margin >= 10) {
                game.setCrowdAwareness(Math.max(0, game.getCrowdAwareness() - 2));
                result.setMessage("Perfect blend! You disappear into the crowd and suspicion drops.");
            } else {
                result.setMessage("Success! You blend seamlessly into the crowd.");
            }

            game.appendLog(String.format("BLEND SUCCESS: %s check %d+%d=%d vs DC %d",
                    skillUsed.getName(), roll, skillBonus, total, dc));
        } else {
            int alertIncrease = (margin <= -6) ? 2 : 1;
            game.increaseAlertLevel(alertIncrease);
            game.increaseCrowdAwareness(2);

            game.appendLog(String.format("BLEND FAILED: %s check %d+%d=%d vs DC %d",
                    skillUsed.getName(), roll, skillBonus, total, dc));

            if (game.getStatus() == GameStatus.DETECTED) {
                result.setMessage("You stand out like a sore thumb! The crowd turns hostile!");
            } else {
                result.setMessage(String.format("Failed. People notice you don't belong. Alert: %d/%d",
                        game.getAlertLevel(), game.getMaxAlertLevel()));
            }
        }

        game.fadeDistraction();
        stealthMiniGameRepository.save(game);
        return result;
    }

    /**
     * Incite the crowd to create chaos
     */
    @Transactional
    public SkillCheckResult inciteCrowd(Long gameId, String message) {
        StealthMiniGame game = stealthMiniGameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found with id: " + gameId));

        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            throw new RuntimeException("Game is not in progress");
        }

        Challenge currentChallenge = game.getCurrentChallenge();
        if (currentChallenge == null) {
            throw new RuntimeException("No current challenge");
        }

        RPGCharacter character = game.getCharacter();
        int skillBonus = calculateSkillBonus(character, SkillType.INTIMIDATE);

        int roll = diceRollerService.rollDie(20);
        int total = roll + skillBonus;

        // DC based on crowd hostility (easier if already hostile)
        int hostilityModifier = game.getCrowdHostilityLevel() * -2; // Hostile = easier to incite
        int dc = currentChallenge.getDc() + hostilityModifier;
        dc = Math.max(5, dc);

        boolean success = total >= dc;
        int margin = total - dc;

        SkillCheckResult result = new SkillCheckResult();
        result.setRoll(roll);
        result.setBonus(skillBonus);
        result.setTotal(total);
        result.setDc(dc);
        result.setSuccess(success);
        result.setMargin(margin);

        if (success) {
            currentChallenge.setCrowdIncited(true);
            game.setCrowdHostilityLevel(Math.min(2, game.getCrowdHostilityLevel() + 1));
            game.addDistraction(3); // Major distraction
            game.completeCurrentChallenge();

            result.setCrowdIncited(true);
            result.setDistractionDuration(3);

            if (margin >= 10) {
                result.setMessage("The crowd erupts! Chaos ensues as people scatter and shout!");
                game.setCrowdAwareness(0); // Too much chaos to notice you
            } else {
                result.setMessage("The crowd grows agitated. Guards are distracted by the unrest.");
            }

            game.appendLog(String.format("INCITE SUCCESS: Intimidate %d+%d=%d vs DC %d - Message: '%s'",
                    roll, skillBonus, total, dc, message));
        } else {
            game.setCrowdHostilityLevel(Math.max(-2, game.getCrowdHostilityLevel() - 1));
            game.increaseCrowdAwareness(2);

            result.setMessage("The crowd turns on you! Your rabble-rousing is seen for what it is.");
            game.appendLog(String.format("INCITE FAILED: Intimidate %d+%d=%d vs DC %d",
                    roll, skillBonus, total, dc));

            if (margin <= -6) {
                game.increaseAlertLevel(2);
                result.setMessage("Critical Failure! The crowd identifies you as a troublemaker!");
            }
        }

        stealthMiniGameRepository.save(game);
        return result;
    }

    /**
     * Work the crowd (diplomacy/persuasion to gain favor)
     */
    @Transactional
    public SkillCheckResult workTheCrowd(Long gameId) {
        StealthMiniGame game = stealthMiniGameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found with id: " + gameId));

        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            throw new RuntimeException("Game is not in progress");
        }

        Challenge currentChallenge = game.getCurrentChallenge();
        if (currentChallenge == null) {
            throw new RuntimeException("No current challenge");
        }

        RPGCharacter character = game.getCharacter();
        int skillBonus = calculateSkillBonus(character, SkillType.DIPLOMACY);

        int roll = diceRollerService.rollDie(20);
        int total = roll + skillBonus;

        int dc = currentChallenge.getDc() + game.getCrowdDCModifier();
        dc = Math.max(5, dc);

        boolean success = total >= dc;
        int margin = total - dc;

        SkillCheckResult result = new SkillCheckResult();
        result.setRoll(roll);
        result.setBonus(skillBonus);
        result.setTotal(total);
        result.setDc(dc);
        result.setSuccess(success);
        result.setMargin(margin);

        if (success) {
            game.setCrowdHostilityLevel(Math.max(-2, game.getCrowdHostilityLevel() - 1)); // More friendly
            game.setCrowdAwareness(Math.max(0, game.getCrowdAwareness() - 1));
            game.completeCurrentChallenge();

            if (margin >= 10) {
                result.setMessage("The crowd loves you! People actively help cover for you.");
                game.addDistraction(2);
            } else {
                result.setMessage("Success! You make friends in the crowd who look the other way.");
            }

            game.appendLog(String.format("WORK CROWD SUCCESS: Diplomacy %d+%d=%d vs DC %d",
                    roll, skillBonus, total, dc));
        } else {
            game.increaseCrowdAwareness(1);
            result.setMessage("The crowd is unimpressed by your attempts at charm.");
            game.appendLog(String.format("WORK CROWD FAILED: Diplomacy %d+%d=%d vs DC %d",
                    roll, skillBonus, total, dc));
        }

        game.fadeDistraction();
        stealthMiniGameRepository.save(game);
        return result;
    }

    /**
     * Navigate through a dense crowd using acrobatics
     */
    @Transactional
    public SkillCheckResult navigateCrowd(Long gameId) {
        StealthMiniGame game = stealthMiniGameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found with id: " + gameId));

        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            throw new RuntimeException("Game is not in progress");
        }

        Challenge currentChallenge = game.getCurrentChallenge();
        if (currentChallenge == null) {
            throw new RuntimeException("No current challenge");
        }

        RPGCharacter character = game.getCharacter();

        // Can use Acrobatics or Stealth
        int acrobaticsBonus = calculateSkillBonus(character, SkillType.ACROBATICS);
        int stealthBonus = calculateSkillBonus(character, SkillType.STEALTH);
        SkillType skillUsed = acrobaticsBonus >= stealthBonus ? SkillType.ACROBATICS : SkillType.STEALTH;
        int skillBonus = Math.max(acrobaticsBonus, stealthBonus);

        int roll = diceRollerService.rollDie(20);
        int total = roll + skillBonus;

        int dc = currentChallenge.getDc() + game.getCrowdDCModifier();
        dc = Math.max(5, dc);

        boolean success = total >= dc;
        int margin = total - dc;

        SkillCheckResult result = new SkillCheckResult();
        result.setRoll(roll);
        result.setBonus(skillBonus);
        result.setTotal(total);
        result.setDc(dc);
        result.setSuccess(success);
        result.setMargin(margin);

        if (success) {
            game.completeCurrentChallenge();

            if (margin >= 10) {
                result.setMessage("You slip through the crowd like a ghost! No one notices your passage.");
            } else {
                result.setMessage("Success! You navigate the crowd without incident.");
            }

            game.appendLog(String.format("NAVIGATE SUCCESS: %s check %d+%d=%d vs DC %d",
                    skillUsed.getName(), roll, skillBonus, total, dc));
        } else {
            int alertIncrease = (margin <= -6) ? 2 : 1;
            game.increaseAlertLevel(alertIncrease);
            game.increaseCrowdAwareness(1);

            game.appendLog(String.format("NAVIGATE FAILED: %s check %d+%d=%d vs DC %d",
                    skillUsed.getName(), roll, skillBonus, total, dc));

            if (game.getStatus() == GameStatus.DETECTED) {
                result.setMessage("You collide with someone important! Guards are summoned!");
            } else {
                result.setMessage(String.format("You bump into people, drawing attention. Alert: %d/%d",
                        game.getAlertLevel(), game.getMaxAlertLevel()));
            }
        }

        game.fadeDistraction();
        stealthMiniGameRepository.save(game);
        return result;
    }

    // ========================================
    // PATROL AND TIME LIMIT METHODS
    // ========================================

    /**
     * Start a new patrol-focused stealth game with time limit
     */
    @Transactional
    public StealthMiniGame startPatrolGame(Long characterId, String objective, int numberOfChallenges,
                                           int timeLimit, int patrolRotationInterval, List<Entity> guards) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found with id: " + characterId));

        StealthMiniGame game = StealthMiniGame.builder()
                .character(character)
                .objective(objective)
                .alertLevel(0)
                .maxAlertLevel(5)
                .currentChallengeIndex(0)
                .status(GameStatus.IN_PROGRESS)
                .gameMode(StealthGameMode.STANDARD)
                .timeLimit(timeLimit)
                .currentRound(1)
                .patrolRotationInterval(patrolRotationInterval > 0 ? patrolRotationInterval : 3)
                .roundsUntilRotation(patrolRotationInterval > 0 ? patrolRotationInterval : 3)
                .patrolAlertBonus(0)
                .createdAt(LocalDateTime.now())
                .build();

        // Generate patrol challenges
        if (guards != null && !guards.isEmpty()) {
            for (int i = 0; i < guards.size(); i++) {
                Challenge challenge = createPatrolChallengeFromEntity(guards.get(i), i, patrolRotationInterval);
                game.addChallenge(challenge);
            }
        } else {
            for (int i = 0; i < numberOfChallenges; i++) {
                Challenge challenge = generatePatrolChallenge(i);
                game.addChallenge(challenge);
            }
        }

        game.appendLog(String.format("Patrol game started. Time limit: %d rounds, Patrol rotation: every %d rounds",
                timeLimit, patrolRotationInterval));
        return stealthMiniGameRepository.save(game);
    }

    /**
     * Generate a random patrol challenge
     */
    private Challenge generatePatrolChallenge(int orderIndex) {
        int oracleRoll = diceRollerService.rollDie(20);
        ChallengeType type = ChallengeType.rollPatrolOracle(oracleRoll);

        int baseDC = type.getBaseDC();
        int diceRange = type.getDiceRange();
        int dcModifier = diceRange > 0 ? diceRollerService.rollDie(diceRange) : 0;
        int finalDC = baseDC + dcModifier;

        // Patrol timing
        int roundsUntilArrives = 1 + diceRollerService.rollDie(3);
        int windowDuration = 1 + diceRollerService.rollDie(2);

        return Challenge.builder()
                .challengeType(type)
                .dc(finalDC)
                .completed(false)
                .orderIndex(orderIndex)
                .requiresTiming(true)
                .roundsUntilPatrolArrives(roundsUntilArrives)
                .patrolWindowDuration(windowDuration)
                .build();
    }

    /**
     * Create a patrol challenge from a guard entity
     */
    private Challenge createPatrolChallengeFromEntity(Entity entity, int orderIndex, int rotationInterval) {
        String entityId = entity.getId();
        String entityName = entity.getName();
        Integer perceptionBonus = extractPerceptionBonus(entity);

        // DC based on perception and patrol experience
        int baseDC = 12 + (perceptionBonus != null ? perceptionBonus : 0);
        int dcModifier = diceRollerService.rollDie(6);
        int finalDC = baseDC + dcModifier;

        // Determine patrol window based on rotation
        int roundsUntilArrives = diceRollerService.rollDie(rotationInterval);
        int windowDuration = 1 + diceRollerService.rollDie(2);

        return Challenge.builder()
                .challengeType(ChallengeType.TIMED_PATROL)
                .dc(finalDC)
                .completed(false)
                .orderIndex(orderIndex)
                .entityId(entityId)
                .entityName(entityName)
                .entityPerception(perceptionBonus)
                .patrolId("patrol_" + entityId)
                .requiresTiming(true)
                .roundsUntilPatrolArrives(roundsUntilArrives)
                .patrolWindowDuration(windowDuration)
                .build();
    }

    /**
     * Advance the round and handle patrol rotation
     */
    @Transactional
    public StealthMiniGameDTO advanceRound(Long gameId) {
        StealthMiniGame game = stealthMiniGameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found with id: " + gameId));

        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            throw new RuntimeException("Game is not in progress");
        }

        boolean timeUp = game.advanceRound();

        if (timeUp) {
            game.appendLog("Time has run out!");
        } else {
            game.appendLog(String.format("Round %d begins. Patrol rotation in %d rounds.",
                    game.getCurrentRound(), game.getRoundsUntilRotation()));

            // Update patrol countdowns for challenges
            for (Challenge challenge : game.getChallenges()) {
                if (!challenge.isCompleted() && challenge.getRoundsUntilPatrolArrives() != null) {
                    int remaining = challenge.getRoundsUntilPatrolArrives() - 1;
                    challenge.setRoundsUntilPatrolArrives(Math.max(0, remaining));

                    if (remaining == 0) {
                        game.appendLog(String.format("Patrol arrives at challenge %d!", challenge.getOrderIndex() + 1));
                    }
                }
            }
        }

        stealthMiniGameRepository.save(game);
        return game.mapToDTO();
    }

    /**
     * Wait for an opening in patrol coverage (uses Perception to time it right)
     */
    @Transactional
    public SkillCheckResult waitForOpening(Long gameId) {
        StealthMiniGame game = stealthMiniGameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found with id: " + gameId));

        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            throw new RuntimeException("Game is not in progress");
        }

        Challenge currentChallenge = game.getCurrentChallenge();
        if (currentChallenge == null) {
            throw new RuntimeException("No current challenge");
        }

        RPGCharacter character = game.getCharacter();
        int skillBonus = calculateSkillBonus(character, SkillType.PERCEPTION);

        int roll = diceRollerService.rollDie(20);
        int total = roll + skillBonus;

        // DC based on patrol alertness
        int dc = 12 + game.getPatrolAlertBonus() + game.getTotalDCModifier();
        dc = Math.max(5, dc);

        boolean success = total >= dc;
        int margin = total - dc;

        SkillCheckResult result = new SkillCheckResult();
        result.setRoll(roll);
        result.setBonus(skillBonus);
        result.setTotal(total);
        result.setDc(dc);
        result.setSuccess(success);
        result.setMargin(margin);

        if (success) {
            // Successful timing - next patrol check is easier
            if (currentChallenge.getRoundsUntilPatrolArrives() != null) {
                currentChallenge.setRoundsUntilPatrolArrives(
                        currentChallenge.getRoundsUntilPatrolArrives() + margin / 5 + 1);
            }
            game.completeCurrentChallenge();

            if (margin >= 10) {
                result.setMessage("Perfect timing! You identify a large gap in patrol coverage.");
                game.addTimeBonus(1); // Bonus time for excellent work
            } else {
                result.setMessage("Success! You spot the patrol pattern and find your opening.");
            }

            game.appendLog(String.format("WAIT SUCCESS: Perception %d+%d=%d vs DC %d",
                    roll, skillBonus, total, dc));
        } else {
            // Waiting costs time
            game.advanceRound();
            result.setMessage(String.format("Failed. You misjudge the timing and waste a round. Round: %d/%d",
                    game.getCurrentRound(), game.getTimeLimit() + game.getTimeBonus()));

            game.appendLog(String.format("WAIT FAILED: Perception %d+%d=%d vs DC %d - Round wasted",
                    roll, skillBonus, total, dc));
        }

        stealthMiniGameRepository.save(game);
        return result;
    }

    /**
     * Rush through before patrol rotation (uses Acrobatics for speed)
     */
    @Transactional
    public SkillCheckResult rushBeforeRotation(Long gameId) {
        StealthMiniGame game = stealthMiniGameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found with id: " + gameId));

        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            throw new RuntimeException("Game is not in progress");
        }

        Challenge currentChallenge = game.getCurrentChallenge();
        if (currentChallenge == null) {
            throw new RuntimeException("No current challenge");
        }

        RPGCharacter character = game.getCharacter();
        int skillBonus = calculateSkillBonus(character, SkillType.ACROBATICS);

        int roll = diceRollerService.rollDie(20);
        int total = roll + skillBonus;

        // Higher DC if rotation is imminent
        int urgencyBonus = game.isPatrolRotationImminent() ? 4 : 0;
        int dc = currentChallenge.getDc() + game.getTotalDCModifier() + urgencyBonus;
        dc = Math.max(5, dc);

        boolean success = total >= dc;
        int margin = total - dc;

        SkillCheckResult result = new SkillCheckResult();
        result.setRoll(roll);
        result.setBonus(skillBonus);
        result.setTotal(total);
        result.setDc(dc);
        result.setSuccess(success);
        result.setMargin(margin);

        if (success) {
            game.completeCurrentChallenge();

            if (margin >= 10) {
                result.setMessage("Lightning fast! You dash through just as patrols turn their backs!");
            } else {
                result.setMessage("Success! You make it through before the patrol rotation!");
            }

            game.appendLog(String.format("RUSH SUCCESS: Acrobatics %d+%d=%d vs DC %d",
                    roll, skillBonus, total, dc));
        } else {
            int alertIncrease = (margin <= -6) ? 3 : 2; // Rushing is riskier
            game.increaseAlertLevel(alertIncrease);

            if (game.getStatus() == GameStatus.DETECTED) {
                result.setMessage("You're spotted mid-dash! The patrols converge on your position!");
            } else {
                result.setMessage(String.format("Failed! Your rush draws attention. Alert: %d/%d",
                        game.getAlertLevel(), game.getMaxAlertLevel()));
            }

            game.appendLog(String.format("RUSH FAILED: Acrobatics %d+%d=%d vs DC %d - Alert +%d",
                    roll, skillBonus, total, dc, alertIncrease));
        }

        // Advance round after rush attempt
        game.advanceRound();
        stealthMiniGameRepository.save(game);
        return result;
    }

    /**
     * Distract patrol guards to reset their rotation timer
     */
    @Transactional
    public SkillCheckResult distractPatrol(Long gameId, SkillType skillUsed) {
        StealthMiniGame game = stealthMiniGameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found with id: " + gameId));

        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            throw new RuntimeException("Game is not in progress");
        }

        RPGCharacter character = game.getCharacter();
        int skillBonus = calculateSkillBonus(character, skillUsed);

        int roll = diceRollerService.rollDie(20);
        int total = roll + skillBonus;

        // DC based on patrol alertness
        int dc = 14 + game.getPatrolAlertBonus();
        dc = Math.max(5, dc);

        boolean success = total >= dc;
        int margin = total - dc;

        SkillCheckResult result = new SkillCheckResult();
        result.setRoll(roll);
        result.setBonus(skillBonus);
        result.setTotal(total);
        result.setDc(dc);
        result.setSuccess(success);
        result.setMargin(margin);

        if (success) {
            // Reset patrol rotation timer and reduce alert bonus
            game.distractPatrols();

            int duration = Math.max(1, 1 + (margin / 5));
            game.addDistraction(duration);
            result.setDistractionDuration(duration);

            result.setMessage(String.format("Success! The patrols are distracted. Rotation timer reset, alert reduced."));

            game.appendLog(String.format("DISTRACT PATROL SUCCESS: %s %d+%d=%d vs DC %d - Duration: %d rounds",
                    skillUsed.getName(), roll, skillBonus, total, dc, duration));
        } else {
            game.increaseAlertLevel(1);

            result.setMessage("Failed. The patrol notices your distraction attempt and becomes more alert.");

            game.appendLog(String.format("DISTRACT PATROL FAILED: %s %d+%d=%d vs DC %d",
                    skillUsed.getName(), roll, skillBonus, total, dc));
        }

        stealthMiniGameRepository.save(game);
        return result;
    }

    /**
     * Get all skill bonuses for a character
     * Returns map of skill type name -> total bonus
     * Uses eager loading to prevent N+1 queries
     */
    public Map<String, Integer> getCharacterSkillBonuses(Long characterId) {
        // Use eager loading method to prevent N+1 queries during skill bonus calculation
        RPGCharacter character = characterRepository.findByIdWithAllAssociations(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found with id: " + characterId));

        Map<String, Integer> bonuses = new HashMap<>();
        for (SkillType skillType : SkillType.values()) {
            bonuses.put(skillType.name(), calculateSkillBonus(character, skillType));
        }
        return bonuses;
    }

    /**
     * Get detailed skill bonus breakdown for a character
     */
    public Map<String, Object> getCharacterSkillBonusDetails(Long characterId, SkillType skillType) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found with id: " + characterId));

        BonusCalculator calculator = new BonusCalculator(character);

        // Get ranks
        int ranks = character.getCharacterSkills().stream()
                .filter(cs -> cs.getSkillType() == skillType)
                .mapToInt(CharacterSkill::getRanks)
                .findFirst().orElse(0);

        // Get ability modifier
        int abilityMod = calculator.calculateAbilityModifier(skillType.getKeyAbility());

        // Check if class skill
        boolean isClassSkill = character.getCharacterClasses().stream()
                .anyMatch(cc -> cc.getRpgClass().getClassSkillTypes().contains(skillType));
        int classSkillBonus = (ranks > 0 && isClassSkill) ? 3 : 0;

        // Get armor check penalty if applicable
        int acp = 0;
        if (skillType.hasArmorCheckPenalty()) {
            CalculatedBonus acpBonus = calculator.calculateBonus(
                    BonusQuery.builder()
                            .unifiedBonusType(UnifiedBonusType.ARMOR_CHECK_PENALTY)
                            .build()
            );
            acp = (int) acpBonus.getFixedBonus();
        }

        // Get miscellaneous bonuses from generic SKILL_CHECK type
        CalculatedBonus skillCheckBonus = calculator.calculateBonus(
                BonusQuery.builder()
                        .unifiedBonusType(UnifiedBonusType.SKILL_CHECK)
                        .abilityType(skillType.getKeyAbility())
                        .build()
        );
        int miscBonus = (int) skillCheckBonus.getFixedBonus();

        // Get skill-specific bonuses (e.g., STEALTH_SKILL, PERCEPTION_SKILL, etc.)
        UnifiedBonusType skillSpecificType = mapSkillToUnifiedBonusType(skillType);
        if (skillSpecificType != null) {
            CalculatedBonus specificBonus = calculator.calculateBonus(
                    BonusQuery.builder()
                            .unifiedBonusType(skillSpecificType)
                            .build()
            );
            miscBonus += (int) specificBonus.getFixedBonus();
        }

        // For Knowledge skills, also collect KNOWLEDGE_SKILL bonuses (e.g., Bardic Knowledge)
        if (skillType.isKnowledgeSkill()) {
            CalculatedBonus knowledgeBonus = calculator.calculateBonus(
                    BonusQuery.builder()
                            .unifiedBonusType(UnifiedBonusType.KNOWLEDGE_SKILL)
                            .build()
            );
            miscBonus += (int) knowledgeBonus.getFixedBonus();
        }

        int total = ranks + abilityMod + classSkillBonus + miscBonus + acp;

        Map<String, Object> details = new HashMap<>();
        details.put("skillType", skillType.name());
        details.put("skillName", skillType.getName());
        details.put("ranks", ranks);
        details.put("abilityModifier", abilityMod);
        details.put("abilityType", skillType.getKeyAbility().name());
        details.put("isClassSkill", isClassSkill);
        details.put("classSkillBonus", classSkillBonus);
        details.put("armorCheckPenalty", acp);
        details.put("miscBonus", miscBonus);
        details.put("total", total);
        return details;
    }

    /**
     * Get remaining time info
     */
    public Map<String, Object> getTimeInfo(Long gameId) {
        StealthMiniGame game = stealthMiniGameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found with id: " + gameId));

        Map<String, Object> info = new HashMap<>();
        info.put("currentRound", game.getCurrentRound());
        info.put("timeLimit", game.getTimeLimit());
        info.put("timeBonus", game.getTimeBonus());
        info.put("remainingRounds", game.getRemainingRounds());
        info.put("isLowOnTime", game.isLowOnTime());
        info.put("roundsUntilRotation", game.getRoundsUntilRotation());
        info.put("patrolRotationInterval", game.getPatrolRotationInterval());
        info.put("isRotationImminent", game.isPatrolRotationImminent());
        info.put("patrolAlertBonus", game.getPatrolAlertBonus());
        return info;
    }
}
