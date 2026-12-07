package ai.elthoria.controllers;

import ai.elthoria.grid.model.Entity;
import ai.elthoria.models.StealthMiniGame;
import ai.elthoria.models.SkillType;
import ai.elthoria.models.dto.StealthMiniGameDTO;
import ai.elthoria.services.StealthMiniGameService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stealth-game")
@CrossOrigin(origins = "*")
public class StealthMiniGameController {

    @Autowired
    private StealthMiniGameService stealthMiniGameService;

    /**
     * Start a new stealth mini-game
     * POST /api/stealth-game/start
     * Body: { "characterId": 123, "objective": "Infiltrate the castle", "numberOfChallenges": 4,
     *         "crowdDensity": 2, "patrolLevel": 1, "timeLimit": 10, "entities": [...] }
     * If entities are provided, they will be used to create targeted challenges
     * Otherwise, random challenges will be generated via oracle
     * Environmental factors (crowdDensity, patrolLevel) affect DC of all checks
     */
    @PostMapping("/start")
    public ResponseEntity<StealthMiniGameDTO> startNewGame(@RequestBody StartGameRequest request) {
        try {
            var game = (request.getEntities() != null && !request.getEntities().isEmpty())
                    ? stealthMiniGameService.startNewGameWithEntities(
                            request.getCharacterId(),
                            request.getObjective(),
                            request.getEntities()
                    )
                    : stealthMiniGameService.startNewGame(
                            request.getCharacterId(),
                            request.getObjective(),
                            request.getNumberOfChallenges() != null ? request.getNumberOfChallenges() : 4,
                            request.getCrowdDensity() != null ? request.getCrowdDensity() : 0,
                            request.getPatrolLevel() != null ? request.getPatrolLevel() : 0,
                            request.getTimeLimit() != null ? request.getTimeLimit() : 0
                    );
            // Apply custom DC modifiers if provided
            applyCustomModifiers(game, request.getCrowdDCPerLevel(), request.getDistractionDCPerLevel(),
                    request.getPatrolDCPerLevel(), request.getTimePressureDCBonus());
            return ResponseEntity.ok(game.mapToDTO());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Helper method to apply custom DC modifiers to a game
     */
    private void applyCustomModifiers(StealthMiniGame game,
                                      Integer crowdDCPerLevel, Integer distractionDCPerLevel,
                                      Integer patrolDCPerLevel, Integer timePressureDCBonus) {
        if (crowdDCPerLevel != null && crowdDCPerLevel > 0) {
            game.setCrowdDCPerLevel(crowdDCPerLevel);
        }
        if (distractionDCPerLevel != null && distractionDCPerLevel > 0) {
            game.setDistractionDCPerLevel(distractionDCPerLevel);
        }
        if (patrolDCPerLevel != null && patrolDCPerLevel > 0) {
            game.setPatrolDCPerLevel(patrolDCPerLevel);
        }
        if (timePressureDCBonus != null && timePressureDCBonus > 0) {
            game.setTimePressureDCBonus(timePressureDCBonus);
        }
        // Save the updated game
        stealthMiniGameService.saveGame(game);
    }

    /**
     * Perform a skill check
     * POST /api/stealth-game/{gameId}/skill-check
     * Body: { "skillType": "STEALTH", "isCreativeUse": false }
     */
    @PostMapping("/{gameId}/skill-check")
    public ResponseEntity<StealthMiniGameService.SkillCheckResult> performSkillCheck(
            @PathVariable Long gameId,
            @RequestBody SkillCheckRequest request) {
        try {
            var result = stealthMiniGameService.performSkillCheck(
                    gameId,
                    request.getSkillType(),
                    request.isCreativeUse()
            );
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get all games for a character
     * GET /api/stealth-game/character/{characterId}
     */
    @GetMapping("/character/{characterId}")
    public ResponseEntity<List<StealthMiniGameDTO>> getGamesForCharacter(@PathVariable Long characterId) {
        try {
            return ResponseEntity.ok(stealthMiniGameService.getGamesForCharacter(characterId));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get a specific game
     * GET /api/stealth-game/{gameId}
     */
    @GetMapping("/{gameId}")
    public ResponseEntity<StealthMiniGameDTO> getGame(@PathVariable Long gameId) {
        return stealthMiniGameService.getGame(gameId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get the most recent game for a character
     * GET /api/stealth-game/character/{characterId}/recent
     */
    @GetMapping("/character/{characterId}/recent")
    public ResponseEntity<StealthMiniGameDTO> getMostRecentGame(@PathVariable Long characterId) {
        try {
            return stealthMiniGameService.getMostRecentGame(characterId)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Abandon a game
     * POST /api/stealth-game/{gameId}/abandon
     */
    @PostMapping("/{gameId}/abandon")
    public ResponseEntity<Void> abandonGame(@PathVariable Long gameId) {
        try {
            stealthMiniGameService.abandonGame(gameId);
            return ResponseEntity.ok().build();
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ========================================
    // PICKPOCKET MODE ENDPOINTS
    // ========================================

    /**
     * Start a new pickpocket mini-game
     * POST /api/stealth-game/start-pickpocket
     * Environmental factors (crowdDensity, patrolLevel) affect DC of all checks
     */
    @PostMapping("/start-pickpocket")
    public ResponseEntity<StealthMiniGameDTO> startPickpocketGame(@RequestBody StartPickpocketRequest request) {
        try {
            var game = stealthMiniGameService.startPickpocketGame(
                    request.getCharacterId(),
                    request.getObjective(),
                    request.getNumberOfChallenges() != null ? request.getNumberOfChallenges() : 4,
                    request.getCrowdDensity() != null ? request.getCrowdDensity() : 0,
                    request.getPatrolLevel() != null ? request.getPatrolLevel() : 0,
                    request.getTargets(),
                    request.getDefaultItemDC() != null ? request.getDefaultItemDC() : 0,
                    request.getTargetItemDCs() != null ? request.getTargetItemDCs() : new ArrayList<>()
            );
            // Apply custom DC modifiers if provided
            applyCustomModifiers(game, request.getCrowdDCPerLevel(), request.getDistractionDCPerLevel(),
                    request.getPatrolDCPerLevel(), request.getTimePressureDCBonus());
            return ResponseEntity.ok(game.mapToDTO());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Perform a pickpocket attempt
     * POST /api/stealth-game/{gameId}/pickpocket
     */
    @PostMapping("/{gameId}/pickpocket")
    public ResponseEntity<StealthMiniGameService.SkillCheckResult> performPickpocket(@PathVariable Long gameId) {
        try {
            var result = stealthMiniGameService.performPickpocket(gameId);
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Plant an item on a target
     * POST /api/stealth-game/{gameId}/plant-item
     */
    @PostMapping("/{gameId}/plant-item")
    public ResponseEntity<StealthMiniGameService.SkillCheckResult> plantItem(
            @PathVariable Long gameId,
            @RequestBody PlantItemRequest request) {
        try {
            var result = stealthMiniGameService.plantItem(gameId, request.getItemDescription());
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ========================================
    // CROWD MANAGEMENT MODE ENDPOINTS
    // ========================================

    /**
     * Start a new crowd management mini-game
     * POST /api/stealth-game/start-crowd
     */
    @PostMapping("/start-crowd")
    public ResponseEntity<StealthMiniGameDTO> startCrowdGame(@RequestBody StartCrowdRequest request) {
        try {
            var game = stealthMiniGameService.startCrowdGame(
                    request.getCharacterId(),
                    request.getObjective(),
                    request.getNumberOfChallenges() != null ? request.getNumberOfChallenges() : 4,
                    request.getCrowdDensity() != null ? request.getCrowdDensity() : 1,
                    request.getNpcsPresent()
            );
            // Apply custom DC modifiers if provided
            applyCustomModifiers(game, request.getCrowdDCPerLevel(), request.getDistractionDCPerLevel(),
                    request.getPatrolDCPerLevel(), request.getTimePressureDCBonus());
            return ResponseEntity.ok(game.mapToDTO());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Create a distraction in the crowd
     * POST /api/stealth-game/{gameId}/create-distraction
     */
    @PostMapping("/{gameId}/create-distraction")
    public ResponseEntity<StealthMiniGameService.SkillCheckResult> createDistraction(
            @PathVariable Long gameId,
            @RequestBody DistractionRequest request) {
        try {
            var result = stealthMiniGameService.createDistraction(gameId, request.getSkillType());
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Blend into the crowd
     * POST /api/stealth-game/{gameId}/blend
     */
    @PostMapping("/{gameId}/blend")
    public ResponseEntity<StealthMiniGameService.SkillCheckResult> blendIntoCrowd(@PathVariable Long gameId) {
        try {
            var result = stealthMiniGameService.blendIntoCrowd(gameId);
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Incite the crowd
     * POST /api/stealth-game/{gameId}/incite
     */
    @PostMapping("/{gameId}/incite")
    public ResponseEntity<StealthMiniGameService.SkillCheckResult> inciteCrowd(
            @PathVariable Long gameId,
            @RequestBody InciteRequest request) {
        try {
            var result = stealthMiniGameService.inciteCrowd(gameId, request.getMessage());
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Work the crowd (diplomacy)
     * POST /api/stealth-game/{gameId}/work-crowd
     */
    @PostMapping("/{gameId}/work-crowd")
    public ResponseEntity<StealthMiniGameService.SkillCheckResult> workTheCrowd(@PathVariable Long gameId) {
        try {
            var result = stealthMiniGameService.workTheCrowd(gameId);
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Navigate through the crowd
     * POST /api/stealth-game/{gameId}/navigate
     */
    @PostMapping("/{gameId}/navigate")
    public ResponseEntity<StealthMiniGameService.SkillCheckResult> navigateCrowd(@PathVariable Long gameId) {
        try {
            var result = stealthMiniGameService.navigateCrowd(gameId);
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ========================================
    // PATROL MODE ENDPOINTS
    // ========================================

    /**
     * Start a new patrol mini-game with time limit and rotation mechanics
     * POST /api/stealth-game/start-patrol
     */
    @PostMapping("/start-patrol")
    public ResponseEntity<StealthMiniGameDTO> startPatrolGame(@RequestBody StartPatrolRequest request) {
        try {
            var game = stealthMiniGameService.startPatrolGame(
                    request.getCharacterId(),
                    request.getObjective(),
                    request.getNumberOfChallenges() != null ? request.getNumberOfChallenges() : 4,
                    request.getTimeLimit() != null ? request.getTimeLimit() : 10,
                    request.getPatrolRotationInterval() != null ? request.getPatrolRotationInterval() : 3,
                    request.getGuards()
            );
            // Apply custom DC modifiers if provided
            applyCustomModifiers(game, request.getCrowdDCPerLevel(), request.getDistractionDCPerLevel(),
                    request.getPatrolDCPerLevel(), request.getTimePressureDCBonus());
            return ResponseEntity.ok(game.mapToDTO());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Advance the round (for time-limited games)
     * POST /api/stealth-game/{gameId}/advance-round
     */
    @PostMapping("/{gameId}/advance-round")
    public ResponseEntity<StealthMiniGameDTO> advanceRound(@PathVariable Long gameId) {
        try {
            var game = stealthMiniGameService.advanceRound(gameId);
            return ResponseEntity.ok(game);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Wait for a patrol opening (uses Perception)
     * POST /api/stealth-game/{gameId}/wait-for-opening
     */
    @PostMapping("/{gameId}/wait-for-opening")
    public ResponseEntity<StealthMiniGameService.SkillCheckResult> waitForOpening(@PathVariable Long gameId) {
        try {
            var result = stealthMiniGameService.waitForOpening(gameId);
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Rush before patrol rotation (uses Acrobatics)
     * POST /api/stealth-game/{gameId}/rush
     */
    @PostMapping("/{gameId}/rush")
    public ResponseEntity<StealthMiniGameService.SkillCheckResult> rushBeforeRotation(@PathVariable Long gameId) {
        try {
            var result = stealthMiniGameService.rushBeforeRotation(gameId);
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Distract the patrol guards
     * POST /api/stealth-game/{gameId}/distract-patrol
     */
    @PostMapping("/{gameId}/distract-patrol")
    public ResponseEntity<StealthMiniGameService.SkillCheckResult> distractPatrol(
            @PathVariable Long gameId,
            @RequestBody DistractionRequest request) {
        try {
            var result = stealthMiniGameService.distractPatrol(gameId, request.getSkillType());
            return ResponseEntity.ok(result);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get time and patrol info for a game
     * GET /api/stealth-game/{gameId}/time-info
     */
    @GetMapping("/{gameId}/time-info")
    public ResponseEntity<Map<String, Object>> getTimeInfo(@PathVariable Long gameId) {
        try {
            var info = stealthMiniGameService.getTimeInfo(gameId);
            return ResponseEntity.ok(info);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get all skill bonuses for a character
     * GET /api/stealth-game/character/{characterId}/skill-bonuses
     * Returns map of skill type -> total bonus
     */
    @GetMapping("/character/{characterId}/skill-bonuses")
    public ResponseEntity<Map<String, Integer>> getCharacterSkillBonuses(@PathVariable Long characterId) {
        try {
            return ResponseEntity.ok(stealthMiniGameService.getCharacterSkillBonuses(characterId));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get a specific skill bonus for a character
     * GET /api/stealth-game/character/{characterId}/skill-bonus/{skillType}
     */
    @GetMapping("/character/{characterId}/skill-bonus/{skillType}")
    public ResponseEntity<Map<String, Object>> getCharacterSkillBonus(
            @PathVariable Long characterId,
            @PathVariable String skillType) {
        try {
            SkillType skill = SkillType.valueOf(skillType);
            return ResponseEntity.ok(stealthMiniGameService.getCharacterSkillBonusDetails(characterId, skill));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Request DTOs
    public static class StartGameRequest {
        private Long characterId;
        private String objective;
        private Integer numberOfChallenges;
        private List<Entity> entities; // Optional: for entity-based challenges
        // Environmental factors that affect DC
        private Integer crowdDensity; // 0=none, 1=sparse, 2=moderate, 3=dense, 4=packed
        private Integer patrolLevel;  // 0=none, 1=light, 2=moderate, 3=heavy
        private Integer timeLimit;    // Optional time limit in rounds (0 = no limit)
        // Custom DC modifiers (with sane defaults)
        private Integer crowdDCPerLevel;      // DC modifier per crowd density level (default: +1)
        private Integer distractionDCPerLevel; // DC reduction per distraction level (default: -2)
        private Integer patrolDCPerLevel;     // DC modifier per patrol alert level (default: +1)
        private Integer timePressureDCBonus;  // DC bonus when low on time (default: +2)

        public Long getCharacterId() { return characterId; }
        public void setCharacterId(Long characterId) { this.characterId = characterId; }

        public String getObjective() { return objective; }
        public void setObjective(String objective) { this.objective = objective; }

        public Integer getNumberOfChallenges() { return numberOfChallenges; }
        public void setNumberOfChallenges(Integer numberOfChallenges) { this.numberOfChallenges = numberOfChallenges; }

        public List<Entity> getEntities() { return entities; }
        public void setEntities(List<Entity> entities) { this.entities = entities; }

        public Integer getCrowdDensity() { return crowdDensity; }
        public void setCrowdDensity(Integer crowdDensity) { this.crowdDensity = crowdDensity; }

        public Integer getPatrolLevel() { return patrolLevel; }
        public void setPatrolLevel(Integer patrolLevel) { this.patrolLevel = patrolLevel; }

        public Integer getTimeLimit() { return timeLimit; }
        public void setTimeLimit(Integer timeLimit) { this.timeLimit = timeLimit; }

        public Integer getCrowdDCPerLevel() { return crowdDCPerLevel; }
        public void setCrowdDCPerLevel(Integer crowdDCPerLevel) { this.crowdDCPerLevel = crowdDCPerLevel; }

        public Integer getDistractionDCPerLevel() { return distractionDCPerLevel; }
        public void setDistractionDCPerLevel(Integer distractionDCPerLevel) { this.distractionDCPerLevel = distractionDCPerLevel; }

        public Integer getPatrolDCPerLevel() { return patrolDCPerLevel; }
        public void setPatrolDCPerLevel(Integer patrolDCPerLevel) { this.patrolDCPerLevel = patrolDCPerLevel; }

        public Integer getTimePressureDCBonus() { return timePressureDCBonus; }
        public void setTimePressureDCBonus(Integer timePressureDCBonus) { this.timePressureDCBonus = timePressureDCBonus; }
    }

    public static class SkillCheckRequest {
        private SkillType skillType;
        private boolean isCreativeUse;

        public SkillType getSkillType() {
            return skillType;
        }

        public void setSkillType(SkillType skillType) {
            this.skillType = skillType;
        }

        public boolean isCreativeUse() {
            return isCreativeUse;
        }

        public void setCreativeUse(boolean creativeUse) {
            isCreativeUse = creativeUse;
        }
    }

    // Pickpocket mode requests
    public static class StartPickpocketRequest {
        private Long characterId;
        private String objective;
        private Integer numberOfChallenges;
        private List<Entity> targets;
        // Environmental factors that affect DC
        private Integer crowdDensity; // 0=none, 1=sparse, 2=moderate, 3=dense, 4=packed
        private Integer patrolLevel;  // 0=none, 1=light, 2=moderate, 3=heavy
        // Item difficulty settings
        private Integer defaultItemDC;  // Default item DC for all challenges (0 = no extra DC)
        private List<Integer> targetItemDCs; // Per-target item DCs (index matches targets array)
        // Custom DC modifiers (with sane defaults)
        private Integer crowdDCPerLevel;      // DC modifier per crowd density level (default: +1)
        private Integer distractionDCPerLevel; // DC reduction per distraction level (default: -2)
        private Integer patrolDCPerLevel;     // DC modifier per patrol alert level (default: +1)
        private Integer timePressureDCBonus;  // DC bonus when low on time (default: +2)

        public Long getCharacterId() { return characterId; }
        public void setCharacterId(Long characterId) { this.characterId = characterId; }
        public String getObjective() { return objective; }
        public void setObjective(String objective) { this.objective = objective; }
        public Integer getNumberOfChallenges() { return numberOfChallenges; }
        public void setNumberOfChallenges(Integer numberOfChallenges) { this.numberOfChallenges = numberOfChallenges; }
        public List<Entity> getTargets() { return targets; }
        public void setTargets(List<Entity> targets) { this.targets = targets; }
        public Integer getCrowdDensity() { return crowdDensity; }
        public void setCrowdDensity(Integer crowdDensity) { this.crowdDensity = crowdDensity; }
        public Integer getPatrolLevel() { return patrolLevel; }
        public void setPatrolLevel(Integer patrolLevel) { this.patrolLevel = patrolLevel; }
        public Integer getDefaultItemDC() { return defaultItemDC; }
        public void setDefaultItemDC(Integer defaultItemDC) { this.defaultItemDC = defaultItemDC; }
        public List<Integer> getTargetItemDCs() { return targetItemDCs; }
        public void setTargetItemDCs(List<Integer> targetItemDCs) { this.targetItemDCs = targetItemDCs; }
        public Integer getCrowdDCPerLevel() { return crowdDCPerLevel; }
        public void setCrowdDCPerLevel(Integer crowdDCPerLevel) { this.crowdDCPerLevel = crowdDCPerLevel; }
        public Integer getDistractionDCPerLevel() { return distractionDCPerLevel; }
        public void setDistractionDCPerLevel(Integer distractionDCPerLevel) { this.distractionDCPerLevel = distractionDCPerLevel; }
        public Integer getPatrolDCPerLevel() { return patrolDCPerLevel; }
        public void setPatrolDCPerLevel(Integer patrolDCPerLevel) { this.patrolDCPerLevel = patrolDCPerLevel; }
        public Integer getTimePressureDCBonus() { return timePressureDCBonus; }
        public void setTimePressureDCBonus(Integer timePressureDCBonus) { this.timePressureDCBonus = timePressureDCBonus; }
    }

    public static class PlantItemRequest {
        private String itemDescription;

        public String getItemDescription() { return itemDescription; }
        public void setItemDescription(String itemDescription) { this.itemDescription = itemDescription; }
    }

    // Crowd mode requests
    public static class StartCrowdRequest {
        private Long characterId;
        private String objective;
        private Integer numberOfChallenges;
        private Integer crowdDensity;
        private List<Entity> npcsPresent;
        // Custom DC modifiers (with sane defaults)
        private Integer crowdDCPerLevel;      // DC modifier per crowd density level (default: +1)
        private Integer distractionDCPerLevel; // DC reduction per distraction level (default: -2)
        private Integer patrolDCPerLevel;     // DC modifier per patrol alert level (default: +1)
        private Integer timePressureDCBonus;  // DC bonus when low on time (default: +2)

        public Long getCharacterId() { return characterId; }
        public void setCharacterId(Long characterId) { this.characterId = characterId; }
        public String getObjective() { return objective; }
        public void setObjective(String objective) { this.objective = objective; }
        public Integer getNumberOfChallenges() { return numberOfChallenges; }
        public void setNumberOfChallenges(Integer numberOfChallenges) { this.numberOfChallenges = numberOfChallenges; }
        public Integer getCrowdDensity() { return crowdDensity; }
        public void setCrowdDensity(Integer crowdDensity) { this.crowdDensity = crowdDensity; }
        public List<Entity> getNpcsPresent() { return npcsPresent; }
        public void setNpcsPresent(List<Entity> npcsPresent) { this.npcsPresent = npcsPresent; }
        public Integer getCrowdDCPerLevel() { return crowdDCPerLevel; }
        public void setCrowdDCPerLevel(Integer crowdDCPerLevel) { this.crowdDCPerLevel = crowdDCPerLevel; }
        public Integer getDistractionDCPerLevel() { return distractionDCPerLevel; }
        public void setDistractionDCPerLevel(Integer distractionDCPerLevel) { this.distractionDCPerLevel = distractionDCPerLevel; }
        public Integer getPatrolDCPerLevel() { return patrolDCPerLevel; }
        public void setPatrolDCPerLevel(Integer patrolDCPerLevel) { this.patrolDCPerLevel = patrolDCPerLevel; }
        public Integer getTimePressureDCBonus() { return timePressureDCBonus; }
        public void setTimePressureDCBonus(Integer timePressureDCBonus) { this.timePressureDCBonus = timePressureDCBonus; }
    }

    public static class DistractionRequest {
        private SkillType skillType;

        public SkillType getSkillType() { return skillType; }
        public void setSkillType(SkillType skillType) { this.skillType = skillType; }
    }

    public static class InciteRequest {
        private String message;

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    // Patrol mode requests
    public static class StartPatrolRequest {
        private Long characterId;
        private String objective;
        private Integer numberOfChallenges;
        private Integer timeLimit;
        private Integer patrolRotationInterval;
        private List<Entity> guards;
        // Custom DC modifiers (with sane defaults)
        private Integer crowdDCPerLevel;      // DC modifier per crowd density level (default: +1)
        private Integer distractionDCPerLevel; // DC reduction per distraction level (default: -2)
        private Integer patrolDCPerLevel;     // DC modifier per patrol alert level (default: +1)
        private Integer timePressureDCBonus;  // DC bonus when low on time (default: +2)

        public Long getCharacterId() { return characterId; }
        public void setCharacterId(Long characterId) { this.characterId = characterId; }
        public String getObjective() { return objective; }
        public void setObjective(String objective) { this.objective = objective; }
        public Integer getNumberOfChallenges() { return numberOfChallenges; }
        public void setNumberOfChallenges(Integer numberOfChallenges) { this.numberOfChallenges = numberOfChallenges; }
        public Integer getTimeLimit() { return timeLimit; }
        public void setTimeLimit(Integer timeLimit) { this.timeLimit = timeLimit; }
        public Integer getPatrolRotationInterval() { return patrolRotationInterval; }
        public void setPatrolRotationInterval(Integer patrolRotationInterval) { this.patrolRotationInterval = patrolRotationInterval; }
        public List<Entity> getGuards() { return guards; }
        public void setGuards(List<Entity> guards) { this.guards = guards; }
        public Integer getCrowdDCPerLevel() { return crowdDCPerLevel; }
        public void setCrowdDCPerLevel(Integer crowdDCPerLevel) { this.crowdDCPerLevel = crowdDCPerLevel; }
        public Integer getDistractionDCPerLevel() { return distractionDCPerLevel; }
        public void setDistractionDCPerLevel(Integer distractionDCPerLevel) { this.distractionDCPerLevel = distractionDCPerLevel; }
        public Integer getPatrolDCPerLevel() { return patrolDCPerLevel; }
        public void setPatrolDCPerLevel(Integer patrolDCPerLevel) { this.patrolDCPerLevel = patrolDCPerLevel; }
        public Integer getTimePressureDCBonus() { return timePressureDCBonus; }
        public void setTimePressureDCBonus(Integer timePressureDCBonus) { this.timePressureDCBonus = timePressureDCBonus; }
    }
}
