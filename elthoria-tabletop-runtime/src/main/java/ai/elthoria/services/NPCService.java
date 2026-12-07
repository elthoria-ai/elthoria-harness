package ai.elthoria.services;

import ai.elthoria.models.npc.NPC;
import ai.elthoria.repositories.NPCRepository;
import ai.elthoria.models.dto.NPCSearchRequest;
import ai.elthoria.util.NPCParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class NPCService {
    
    private static final Logger log = LoggerFactory.getLogger(NPCService.class);
    
    @Autowired
    private NPCRepository npcRepository;

    @Autowired
    private NPCParser parser;


    @Transactional(readOnly = true)
    public List<NPC> getAllNPCs() {
        return npcRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<NPC> getAllNPCsSortedByCR() {
        return npcRepository.findAll(Sort.by(Sort.Direction.ASC, "challengeRating"));
    }

    public NPC parseText(String text) {
        return parser.parseNPCText(text);
    }

    @Transactional(readOnly = true)
    public Optional<NPC> getNPCById(Long id) {
        return npcRepository.findById(id);
    }

    /**
     * Alias for getNPCById for compatibility
     */
    @Transactional(readOnly = true)
    public Optional<NPC> findById(Long id) {
        return getNPCById(id);
    }
    
    public NPC createNPC(NPC npc) {
        return npcRepository.save(npc);
    }
    
    public NPC updateNPC(Long id, NPC npcDetails) {
        NPC npc = npcRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "NPC not found with id: " + id));
            
        npc.setName(npcDetails.getName());
        npc.setType(npcDetails.getType());
        npc.setChallengeRating(npcDetails.getChallengeRating());
        npc.setXp(npcDetails.getXp());
        npc.setSize(npcDetails.getSize());
        npc.setAlignment(npcDetails.getAlignment());
        npc.setCreatureType(npcDetails.getCreatureType());
        npc.setDefense(npcDetails.getDefense());
        npc.setOffense(npcDetails.getOffense());
        npc.setStatistics(npcDetails.getStatistics());
        npc.setLanguages(npcDetails.getLanguages());
        npc.setCombatGear(npcDetails.getCombatGear());
        npc.setOtherGear(npcDetails.getOtherGear());
        npc.setDescription(npcDetails.getDescription());
        return npcRepository.save(npc);
    }
    
    public void deleteNPC(Long id) {
        npcRepository.deleteById(id);
    }
    
    /**
     * Save NPC to repository (called from entity stat block service)
     */
    public NPC saveNPC(NPC npc) {
        return npcRepository.save(npc);
    }
    
    /**
     * Find NPC by name (returns first match if duplicates exist)
     */
    @Transactional(readOnly = true)
    public Optional<NPC> findByName(String name) {
        return npcRepository.findFirstByName(name);
    }

    /**
     * Find existing NPC by name, or create new one if not found
     * Used for seamless auto-save with deduplication
     */
    public NPC findOrCreateByName(NPC npc) {
        if (npc.getName() == null || npc.getName().trim().isEmpty()) {
            log.warn("Cannot save NPC without a name, skipping auto-save");
            return npc; // Return unsaved NPC
        }

        Optional<NPC> existing = npcRepository.findFirstByName(npc.getName());

        if (existing.isPresent()) {
            log.info("NPC '{}' already exists in library (ID: {}), skipping duplicate",
                npc.getName(), existing.get().getId());
            return existing.get();
        } else {
            NPC saved = saveNPC(npc);
            log.info("Auto-saved new NPC '{}' to library (ID: {})", saved.getName(), saved.getId());
            return saved;
        }
    }

    // ===== Search Methods for AI-Assisted Encounter Design =====

    /**
     * Search NPCs with comprehensive filters.
     * Used for AI-assisted encounter design and NPC browser.
     */
    @Transactional(readOnly = true)
    public List<NPC> searchNPCs(NPCSearchRequest request) {
        int limit = request.getLimit() != null ? request.getLimit() : 20;

        // Convert CR range to XP thresholds if provided
        Integer crMinXP = request.getCrMin() != null ? crToXP(request.getCrMin()) : null;
        Integer crMaxXP = request.getCrMax() != null ? crToXP(request.getCrMax()) : null;

        return npcRepository.searchNPCs(
            request.getEnvironment(),
            request.getCreatureType(),
            crMinXP,
            crMaxXP,
            request.getNamePattern(),
            request.getAlignment(),
            request.getSize(),
            PageRequest.of(0, limit)
        );
    }

    /**
     * Get NPCs matching hex environment context.
     * Maps terrain type to appropriate environment keywords.
     */
    @Transactional(readOnly = true)
    public List<NPC> getNPCsForEnvironment(String terrainType, String climate, double targetCR) {
        String environment = mapTerrainToEnvironment(terrainType, climate);
        int crXP = crToXP(targetCR);
        int minXP = crToXP(Math.max(0.25, targetCR - 2));
        int maxXP = crToXP(targetCR + 2);

        return npcRepository.findByEnvironmentAndCRRange(environment, minXP, maxXP);
    }

    /**
     * Find NPCs by creature type.
     */
    @Transactional(readOnly = true)
    public List<NPC> findByCreatureType(String creatureType) {
        return npcRepository.findByCreatureType(creatureType);
    }

    /**
     * Find unique/boss monsters.
     */
    @Transactional(readOnly = true)
    public List<NPC> findUniqueMonsters() {
        return npcRepository.findUniqueMonsters();
    }

    /**
     * Find NPCs by challenge rating.
     */
    @Transactional(readOnly = true)
    public List<NPC> findByChallengeRating(String cr) {
        return npcRepository.findByChallengeRating(cr);
    }

    /**
     * Map terrain type to NPC environment keywords.
     */
    private String mapTerrainToEnvironment(String terrainType, String climate) {
        Map<String, String> terrainMap = new HashMap<>();
        terrainMap.put("forest", "forest");
        terrainMap.put("mountain", "mountain");
        terrainMap.put("desert", "desert");
        terrainMap.put("swamp", "swamp");
        terrainMap.put("arctic", "cold");
        terrainMap.put("volcanic", "volcanic");
        terrainMap.put("cave", "underground");
        terrainMap.put("dungeon", "underground");
        terrainMap.put("plains", "plains");
        terrainMap.put("hills", "hills");
        terrainMap.put("jungle", "jungle");
        terrainMap.put("coastal", "aquatic");
        terrainMap.put("ocean", "aquatic");
        terrainMap.put("urban", "urban");
        terrainMap.put("underground", "underground");

        String environment = terrainMap.getOrDefault(
            terrainType != null ? terrainType.toLowerCase() : "",
            terrainType
        );

        // Add climate qualifier if relevant
        if (climate != null && !climate.isEmpty()) {
            if (climate.equalsIgnoreCase("arctic") || climate.equalsIgnoreCase("cold")) {
                environment = "cold " + environment;
            } else if (climate.equalsIgnoreCase("tropical")) {
                environment = "warm " + environment;
            }
        }

        return environment;
    }

    /**
     * Convert CR to XP value for database queries.
     * Uses Pathfinder XP progression.
     */
    private int crToXP(double cr) {
        Map<Double, Integer> crXPMap = new HashMap<>();
        crXPMap.put(0.125, 50);   // CR 1/8
        crXPMap.put(0.25, 100);   // CR 1/4
        crXPMap.put(0.5, 200);    // CR 1/2
        crXPMap.put(1.0, 400);
        crXPMap.put(2.0, 600);
        crXPMap.put(3.0, 800);
        crXPMap.put(4.0, 1200);
        crXPMap.put(5.0, 1600);
        crXPMap.put(6.0, 2400);
        crXPMap.put(7.0, 3200);
        crXPMap.put(8.0, 4800);
        crXPMap.put(9.0, 6400);
        crXPMap.put(10.0, 9600);
        crXPMap.put(11.0, 12800);
        crXPMap.put(12.0, 19200);
        crXPMap.put(13.0, 25600);
        crXPMap.put(14.0, 38400);
        crXPMap.put(15.0, 51200);
        crXPMap.put(16.0, 76800);
        crXPMap.put(17.0, 102400);
        crXPMap.put(18.0, 153600);
        crXPMap.put(19.0, 204800);
        crXPMap.put(20.0, 307200);

        // Find closest match
        Double closestCR = crXPMap.keySet().stream()
            .min((a, b) -> Double.compare(Math.abs(a - cr), Math.abs(b - cr)))
            .orElse(1.0);

        return crXPMap.getOrDefault(closestCR, 400);
    }
}
