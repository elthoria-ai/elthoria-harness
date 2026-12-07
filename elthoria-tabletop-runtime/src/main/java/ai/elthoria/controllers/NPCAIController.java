package ai.elthoria.controllers;

import ai.elthoria.models.npc.NPC;
import ai.elthoria.repositories.NPCRepository;
import ai.elthoria.models.dto.NPCSearchRequest;
import ai.elthoria.models.dto.NPCSuggestion;
import ai.elthoria.models.dto.NPCSuggestionRequest;
import ai.elthoria.services.NPCService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller for AI-assisted NPC suggestions for encounter design.
 * Provides endpoints for getting NPC recommendations based on environment,
 * party composition, and desired difficulty.
 */
@RestController
@RequestMapping("/api/npc-ai")
public class NPCAIController {

    @Autowired
    private NPCRepository npcRepository;

    @Autowired
    private NPCService npcService;

    // CR to XP conversion table (5e style)
    private static final Map<String, Integer> CR_TO_XP = new HashMap<>();
    static {
        CR_TO_XP.put("0", 10);
        CR_TO_XP.put("1/8", 25);
        CR_TO_XP.put("1/4", 50);
        CR_TO_XP.put("1/2", 100);
        CR_TO_XP.put("1", 200);
        CR_TO_XP.put("2", 450);
        CR_TO_XP.put("3", 700);
        CR_TO_XP.put("4", 1100);
        CR_TO_XP.put("5", 1800);
        CR_TO_XP.put("6", 2300);
        CR_TO_XP.put("7", 2900);
        CR_TO_XP.put("8", 3900);
        CR_TO_XP.put("9", 5000);
        CR_TO_XP.put("10", 5900);
        CR_TO_XP.put("11", 7200);
        CR_TO_XP.put("12", 8400);
        CR_TO_XP.put("13", 10000);
        CR_TO_XP.put("14", 11500);
        CR_TO_XP.put("15", 13000);
        CR_TO_XP.put("16", 15000);
        CR_TO_XP.put("17", 18000);
        CR_TO_XP.put("18", 20000);
        CR_TO_XP.put("19", 22000);
        CR_TO_XP.put("20", 25000);
    }

    /**
     * Get NPC suggestions for an encounter based on environment and party info.
     */
    @PostMapping("/suggest")
    public ResponseEntity<List<NPCSuggestion>> suggestNPCs(
            @RequestBody NPCSuggestionRequest request) {

        // Calculate target CR based on party
        double targetCR = calculateTargetCR(
            request.getPartyLevel(),
            request.getPartySize(),
            request.getDesiredDifficulty()
        );

        // Find matching NPCs
        List<NPC> candidates = npcService.getNPCsForEnvironment(
            request.getEnvironment(),
            null, // Climate not in request
            targetCR
        );

        // If no candidates found, try broader search
        if (candidates.isEmpty()) {
            NPCSearchRequest searchRequest = NPCSearchRequest.builder()
                .crMin(Math.max(0, targetCR - 2))
                .crMax(targetCR + 2)
                .limit(20)
                .build();
            candidates = npcService.searchNPCs(searchRequest);
        }

        // Rank by fit
        List<NPCSuggestion> suggestions = candidates.stream()
            .map(npc -> createSuggestion(npc, request, targetCR))
            .sorted(Comparator.comparing(NPCSuggestion::getFitScore).reversed())
            .limit(10)
            .collect(Collectors.toList());

        return ResponseEntity.ok(suggestions);
    }

    /**
     * Get a balanced encounter suggestion with multiple NPCs.
     */
    @PostMapping("/suggest-encounter")
    public ResponseEntity<List<NPCSuggestion>> suggestEncounter(
            @RequestBody NPCSuggestionRequest request) {

        List<NPCSuggestion> encounter = new ArrayList<>();
        int targetXP = calculateTargetXP(
            request.getPartyLevel(),
            request.getPartySize(),
            request.getDesiredDifficulty()
        );

        // Try to build an encounter that matches target XP
        double targetCR = calculateTargetCR(
            request.getPartyLevel(),
            request.getPartySize(),
            request.getDesiredDifficulty()
        );

        // Find candidates
        List<NPC> candidates = npcService.getNPCsForEnvironment(
            request.getEnvironment(),
            null,
            targetCR
        );

        if (candidates.isEmpty()) {
            NPCSearchRequest searchRequest = NPCSearchRequest.builder()
                .crMin(Math.max(0, targetCR - 3))
                .crMax(targetCR + 3)
                .limit(30)
                .build();
            candidates = npcService.searchNPCs(searchRequest);
        }

        // Sort by CR descending for encounter building
        candidates.sort((a, b) -> {
            double crA = parseCR(a.getChallengeRating());
            double crB = parseCR(b.getChallengeRating());
            return Double.compare(crB, crA);
        });

        int currentXP = 0;

        // First, try to add a boss (higher CR)
        for (NPC npc : candidates) {
            double npcCR = parseCR(npc.getChallengeRating());
            int npcXP = getXPForCR(npc.getChallengeRating());

            if (npcCR >= targetCR - 1 && npcCR <= targetCR + 1 && currentXP + npcXP <= targetXP * 0.6) {
                NPCSuggestion suggestion = createSuggestion(npc, request, targetCR);
                suggestion.setRole("boss");
                suggestion.setQuantity(1);
                encounter.add(suggestion);
                currentXP += npcXP;
                break;
            }
        }

        // Then add minions
        for (NPC npc : candidates) {
            if (currentXP >= targetXP) break;

            double npcCR = parseCR(npc.getChallengeRating());
            int npcXP = getXPForCR(npc.getChallengeRating());

            // Skip if this NPC is already added as boss
            long npcId = npc.getId();
            boolean alreadyAdded = encounter.stream()
                .anyMatch(s -> s.getNpc().getId() == npcId);
            if (alreadyAdded) continue;

            // Add minions (lower CR creatures)
            if (npcCR <= targetCR - 2 && npcCR >= 0.25) {
                int quantity = Math.min(4, (targetXP - currentXP) / Math.max(1, npcXP));
                if (quantity > 0) {
                    NPCSuggestion suggestion = createSuggestion(npc, request, targetCR);
                    suggestion.setRole("minion");
                    suggestion.setQuantity(quantity);
                    encounter.add(suggestion);
                    currentXP += npcXP * quantity;
                }
            }
        }

        // Add elites to fill remaining XP budget
        for (NPC npc : candidates) {
            if (currentXP >= targetXP * 0.9) break; // Close enough to target

            double npcCR = parseCR(npc.getChallengeRating());
            int npcXP = getXPForCR(npc.getChallengeRating());

            long npcId = npc.getId();
            boolean alreadyAdded = encounter.stream()
                .anyMatch(s -> s.getNpc().getId() == npcId);
            if (alreadyAdded) continue;

            if (npcCR >= targetCR - 2 && npcCR <= targetCR && currentXP + npcXP <= targetXP * 1.1) {
                NPCSuggestion suggestion = createSuggestion(npc, request, targetCR);
                suggestion.setRole("elite");
                suggestion.setQuantity(1);
                encounter.add(suggestion);
                currentXP += npcXP;
            }
        }

        return ResponseEntity.ok(encounter);
    }

    /**
     * Get NPCs filtered by creature type and CR range.
     */
    @GetMapping("/by-type-and-cr")
    public ResponseEntity<List<NPCSuggestion>> getByTypeAndCR(
            @RequestParam String creatureType,
            @RequestParam double crMin,
            @RequestParam double crMax,
            @RequestParam(defaultValue = "10") int limit) {

        NPCSearchRequest searchRequest = NPCSearchRequest.builder()
            .creatureType(creatureType)
            .crMin(crMin)
            .crMax(crMax)
            .limit(limit)
            .build();

        List<NPC> npcs = npcService.searchNPCs(searchRequest);

        List<NPCSuggestion> suggestions = npcs.stream()
            .map(npc -> {
                NPCSuggestion suggestion = new NPCSuggestion();
                suggestion.setNpc(npc);
                suggestion.setFitScore(100); // 100% fit
                suggestion.setRole("encounter");
                suggestion.setQuantity(1);
                suggestion.setReasoning("Matches creature type and CR criteria");
                return suggestion;
            })
            .collect(Collectors.toList());

        return ResponseEntity.ok(suggestions);
    }

    /**
     * Calculate fit score for an NPC given the request parameters.
     */
    private NPCSuggestion createSuggestion(NPC npc, NPCSuggestionRequest request, double targetCR) {
        double fitScore = 0.0;
        StringBuilder reasoning = new StringBuilder();

        // Environment match (30 points)
        if (request.getEnvironment() != null && npc.getEnvironment() != null) {
            String env = request.getEnvironment().toLowerCase();
            String npcEnv = npc.getEnvironment().toLowerCase();
            if (npcEnv.contains(env) || env.contains(npcEnv)) {
                fitScore += 30;
                reasoning.append("Environment match. ");
            }
        }

        // CR appropriateness (40 points)
        double npcCR = parseCR(npc.getChallengeRating());
        double crDiff = Math.abs(npcCR - targetCR);
        if (crDiff <= 1) {
            fitScore += 40;
            reasoning.append("CR is appropriate. ");
        } else if (crDiff <= 2) {
            fitScore += 25;
            reasoning.append("CR is acceptable. ");
        } else if (crDiff <= 3) {
            fitScore += 10;
            reasoning.append("CR is slightly off. ");
        }

        // Danger level match (20 points)
        Integer dangerLevel = request.getDangerLevel();
        if (dangerLevel != null) {
            if (dangerLevel >= 7 && npcCR >= targetCR) {
                fitScore += 20;
                reasoning.append("High danger suitable. ");
            } else if (dangerLevel <= 3 && npcCR <= targetCR) {
                fitScore += 20;
                reasoning.append("Low danger suitable. ");
            } else {
                fitScore += 10;
            }
        }

        // Creature type bonus (10 points)
        if (npc.getCreatureType() != null) {
            String type = npc.getCreatureType().toLowerCase();
            if (type.equals("humanoid") || type.equals("beast")) {
                fitScore += 5; // Common types
            } else if (type.equals("undead") || type.equals("fiend") || type.equals("dragon")) {
                fitScore += 10; // Thematic types
                reasoning.append("Thematic creature type. ");
            }
        }

        NPCSuggestion suggestion = new NPCSuggestion();
        suggestion.setNpc(npc);
        suggestion.setFitScore((int) fitScore); // Keep as 0-100 scale
        suggestion.setRole(determineBestRole(npc, targetCR));
        suggestion.setQuantity(1);
        suggestion.setReasoning(reasoning.toString().trim());

        return suggestion;
    }

    /**
     * Determine the best role for an NPC in an encounter.
     */
    private String determineBestRole(NPC npc, double targetCR) {
        double npcCR = parseCR(npc.getChallengeRating());

        if (npcCR >= targetCR + 2) {
            return "boss";
        } else if (npcCR >= targetCR - 1) {
            return "elite";
        } else if (npcCR >= targetCR - 3) {
            return "standard";
        } else {
            return "minion";
        }
    }

    /**
     * Calculate target CR based on party parameters.
     */
    private double calculateTargetCR(int partyLevel, int partySize, String difficulty) {
        // Base CR is roughly party level
        double baseCR = partyLevel;

        // Adjust for difficulty
        double difficultyMultiplier = switch (difficulty != null ? difficulty.toLowerCase() : "medium") {
            case "easy" -> 0.6;
            case "medium" -> 1.0;
            case "hard" -> 1.3;
            case "deadly" -> 1.6;
            default -> 1.0;
        };

        // Adjust for party size (standard is 4)
        double sizeMultiplier = partySize / 4.0;

        return baseCR * difficultyMultiplier * Math.sqrt(sizeMultiplier);
    }

    /**
     * Calculate target XP budget for an encounter.
     */
    private int calculateTargetXP(int partyLevel, int partySize, String difficulty) {
        // XP thresholds per character (5e style)
        int[] easyThresholds = {25, 50, 75, 125, 250, 300, 350, 450, 550, 600, 800, 1000, 1100, 1250, 1400, 1600, 2000, 2100, 2400, 2800};
        int[] mediumThresholds = {50, 100, 150, 250, 500, 600, 750, 900, 1100, 1200, 1600, 2000, 2200, 2500, 2800, 3200, 3900, 4200, 4900, 5700};
        int[] hardThresholds = {75, 150, 225, 375, 750, 900, 1100, 1400, 1600, 1900, 2400, 3000, 3400, 3800, 4300, 4800, 5900, 6300, 7300, 8500};
        int[] deadlyThresholds = {100, 200, 400, 500, 1100, 1400, 1700, 2100, 2400, 2800, 3600, 4500, 5100, 5700, 6400, 7200, 8800, 9500, 10900, 12700};

        int levelIndex = Math.max(0, Math.min(partyLevel - 1, 19));

        int[] thresholds = switch (difficulty != null ? difficulty.toLowerCase() : "medium") {
            case "easy" -> easyThresholds;
            case "hard" -> hardThresholds;
            case "deadly" -> deadlyThresholds;
            default -> mediumThresholds;
        };

        return thresholds[levelIndex] * partySize;
    }

    /**
     * Parse CR string to double value.
     */
    private double parseCR(String cr) {
        if (cr == null || cr.isEmpty()) return 1.0;

        try {
            if (cr.contains("/")) {
                String[] parts = cr.split("/");
                return Double.parseDouble(parts[0]) / Double.parseDouble(parts[1]);
            }
            return Double.parseDouble(cr);
        } catch (NumberFormatException e) {
            return 1.0;
        }
    }

    /**
     * Get XP value for a CR.
     */
    private int getXPForCR(String cr) {
        return CR_TO_XP.getOrDefault(cr, 200);
    }
}
