package ai.elthoria.services;

import ai.elthoria.models.*;
import ai.elthoria.models.items.Item;
import ai.elthoria.repositories.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import ai.elthoria.models.*;
import ai.elthoria.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Service for managing rules snapshots.
 * Provides backwards-compatible snapshot functionality alongside live rules.
 */
@Service
public class RulesSnapshotService {

    @Autowired
    private RulesSnapshotRepository snapshotRepository;

    @Autowired
    private SnapshotFeatRepository snapshotFeatRepository;

    @Autowired
    private SnapshotSpellRepository snapshotSpellRepository;

    @Autowired
    private SnapshotClassRepository snapshotClassRepository;

    @Autowired
    private SnapshotRaceRepository snapshotRaceRepository;

    @Autowired
    private SnapshotItemRepository snapshotItemRepository;

    @Autowired
    private FeatRepository featRepository;

    @Autowired
    private SpellRepository spellRepository;

    @Autowired
    private SpellService spellService;

    @Autowired
    private RPGClassRepository rpgClassRepository;

    @Autowired
    private RaceRepository raceRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Creates a new snapshot from current live rules.
     *
     * @param name Snapshot name
     * @param version Version identifier
     * @param description Optional description
     * @return The created snapshot
     */
    @Transactional
    public RulesSnapshot createSnapshot(String name, String version, String description) {
        // Create snapshot entity
        RulesSnapshot snapshot = RulesSnapshot.builder()
                .name(name)
                .version(version)
                .description(description)
                .active(false)
                .build();

        snapshot = snapshotRepository.save(snapshot);

        // Snapshot all feats
        List<Feat> feats = featRepository.findAll();
        for (Feat feat : feats) {
            try {
                String featJson = objectMapper.writeValueAsString(feat);
                SnapshotFeat snapshotFeat = SnapshotFeat.builder()
                        .snapshot(snapshot)
                        .featData(featJson)
                        .originalFeatId(feat.getId())
                        .featName(feat.getName())
                        .build();
                snapshotFeatRepository.save(snapshotFeat);
            } catch (Exception e) {
                System.err.println("Failed to snapshot feat " + feat.getId() + ": " + e.getMessage());
            }
        }

        // Snapshot all spells - use eager-loading method to ensure all relationships are loaded
        // This fixes the issue where lazy-loaded collections (components, spellLevels, effects,
        // saveRequirements, bonuses) were not being serialized in the snapshot
        List<Spell> spells = spellService.getAllSpellsWithAllRelationships();
        for (Spell spell : spells) {
            try {
                String spellJson = objectMapper.writeValueAsString(spell);
                SnapshotSpell snapshotSpell = SnapshotSpell.builder()
                        .snapshot(snapshot)
                        .spellData(spellJson)
                        .originalSpellId(spell.getId())
                        .spellName(spell.getName())
                        .build();
                snapshotSpellRepository.save(snapshotSpell);
            } catch (Exception e) {
                System.err.println("Failed to snapshot spell " + spell.getId() + ": " + e.getMessage());
                e.printStackTrace();
            }
        }

        // Snapshot all classes
        List<RPGClass> classes = rpgClassRepository.findAll();
        for (RPGClass rpgClass : classes) {
            try {
                String classJson = objectMapper.writeValueAsString(rpgClass);
                SnapshotClass snapshotClass = SnapshotClass.builder()
                        .snapshot(snapshot)
                        .classData(classJson)
                        .originalClassId(rpgClass.getId())
                        .className(rpgClass.getName())
                        .build();
                snapshotClassRepository.save(snapshotClass);
            } catch (Exception e) {
                System.err.println("Failed to snapshot class " + rpgClass.getId() + ": " + e.getMessage());
            }
        }

        // Snapshot all races
        List<Race> races = raceRepository.findAll();
        for (Race race : races) {
            try {
                String raceJson = objectMapper.writeValueAsString(race);
                SnapshotRace snapshotRace = SnapshotRace.builder()
                        .snapshot(snapshot)
                        .raceData(raceJson)
                        .originalRaceId(race.getId())
                        .raceName(race.getName())
                        .build();
                snapshotRaceRepository.save(snapshotRace);
            } catch (Exception e) {
                System.err.println("Failed to snapshot race " + race.getId() + ": " + e.getMessage());
            }
        }

        // Snapshot all items
        List<Item> items = itemRepository.findAll();
        for (Item item : items) {
            try {
                String itemJson = objectMapper.writeValueAsString(item);
                SnapshotItem snapshotItem = SnapshotItem.builder()
                        .snapshot(snapshot)
                        .itemData(itemJson)
                        .originalItemId(item.getId())
                        .itemName(item.getName())
                        .itemType(item.getClass().getSimpleName())
                        .build();
                snapshotItemRepository.save(snapshotItem);
            } catch (Exception e) {
                System.err.println("Failed to snapshot item " + item.getId() + ": " + e.getMessage());
            }
        }

        return snapshot;
    }

    /**
     * Gets the currently active snapshot (for new characters).
     *
     * @return Active snapshot or empty if none set
     */
    public Optional<RulesSnapshot> getActiveSnapshot() {
        return snapshotRepository.findFirstByActiveTrue();
    }

    /**
     * Sets a snapshot as active for new characters.
     *
     * @param snapshotId ID of snapshot to activate
     */
    @Transactional
    public void setActiveSnapshot(Long snapshotId) {
        // Deactivate all snapshots
        List<RulesSnapshot> allSnapshots = snapshotRepository.findAll();
        for (RulesSnapshot snapshot : allSnapshots) {
            snapshot.setActive(false);
            snapshotRepository.save(snapshot);
        }

        // Activate the specified snapshot
        Optional<RulesSnapshot> snapshotOpt = snapshotRepository.findById(snapshotId);
        if (snapshotOpt.isPresent()) {
            RulesSnapshot snapshot = snapshotOpt.get();
            snapshot.setActive(true);
            snapshotRepository.save(snapshot);
        }
    }

    /**
     * Gets a specific snapshot by ID.
     *
     * @param id Snapshot ID
     * @return The snapshot or empty
     */
    public Optional<RulesSnapshot> getSnapshot(Long id) {
        return snapshotRepository.findById(id);
    }

    /**
     * Lists all snapshots.
     *
     * @return List of all snapshots, ordered by creation date
     */
    public List<RulesSnapshot> listSnapshots() {
        return snapshotRepository.findAllByOrderByCreatedAtDesc();
    }

    /**
     * Deletes a snapshot and all its data.
     *
     * @param snapshotId ID of snapshot to delete
     */
    @Transactional
    public void deleteSnapshot(Long snapshotId) {
        snapshotRepository.deleteById(snapshotId);
    }

    /**
     * Resolves a feat - uses snapshot version if character has snapshot, otherwise live version.
     *
     * @param character Character to resolve for (may be null for live rules)
     * @param featId ID of the feat in live rules
     * @return Feat object (from snapshot or live)
     */
    public Feat resolveFeat(RPGCharacter character, Long featId) {
        if (character != null && character.getRulesSnapshot() != null) {
            // Try to find in snapshot
            Optional<SnapshotFeat> snapshotFeat = snapshotFeatRepository
                    .findBySnapshotIdAndOriginalFeatId(character.getRulesSnapshot().getId(), featId);

            if (snapshotFeat.isPresent()) {
                try {
                    return objectMapper.readValue(snapshotFeat.get().getFeatData(), Feat.class);
                } catch (Exception e) {
                    System.err.println("Failed to deserialize feat from snapshot: " + e.getMessage());
                    // Fall through to live version
                }
            }
        }

        // Default: use live version (backwards compatible)
        return featRepository.findById(featId).orElse(null);
    }

    /**
     * Resolves a spell - uses snapshot version if character has snapshot, otherwise live version.
     */
    public Spell resolveSpell(RPGCharacter character, Long spellId) {
        if (character != null && character.getRulesSnapshot() != null) {
            Optional<SnapshotSpell> snapshotSpell = snapshotSpellRepository
                    .findBySnapshotIdAndOriginalSpellId(character.getRulesSnapshot().getId(), spellId);

            if (snapshotSpell.isPresent()) {
                try {
                    return objectMapper.readValue(snapshotSpell.get().getSpellData(), Spell.class);
                } catch (Exception e) {
                    System.err.println("Failed to deserialize spell from snapshot: " + e.getMessage());
                }
            }
        }

        return spellRepository.findById(spellId).orElse(null);
    }

    /**
     * Resolves a class - uses snapshot version if character has snapshot, otherwise live version.
     */
    public RPGClass resolveClass(RPGCharacter character, Long classId) {
        if (character != null && character.getRulesSnapshot() != null) {
            Optional<SnapshotClass> snapshotClass = snapshotClassRepository
                    .findBySnapshotIdAndOriginalClassId(character.getRulesSnapshot().getId(), classId);

            if (snapshotClass.isPresent()) {
                try {
                    return objectMapper.readValue(snapshotClass.get().getClassData(), RPGClass.class);
                } catch (Exception e) {
                    System.err.println("Failed to deserialize class from snapshot: " + e.getMessage());
                }
            }
        }

        return rpgClassRepository.findById(classId).orElse(null);
    }

    /**
     * Resolves a race - uses snapshot version if character has snapshot, otherwise live version.
     */
    public Race resolveRace(RPGCharacter character, Long raceId) {
        if (character != null && character.getRulesSnapshot() != null) {
            Optional<SnapshotRace> snapshotRace = snapshotRaceRepository
                    .findBySnapshotIdAndOriginalRaceId(character.getRulesSnapshot().getId(), raceId);

            if (snapshotRace.isPresent()) {
                try {
                    return objectMapper.readValue(snapshotRace.get().getRaceData(), Race.class);
                } catch (Exception e) {
                    System.err.println("Failed to deserialize race from snapshot: " + e.getMessage());
                }
            }
        }

        return raceRepository.findById(raceId).orElse(null);
    }

    /**
     * Resolves an item - uses snapshot version if character has snapshot, otherwise live version.
     */
    public Item resolveItem(RPGCharacter character, Long itemId) {
        if (character != null && character.getRulesSnapshot() != null) {
            Optional<SnapshotItem> snapshotItem = snapshotItemRepository
                    .findBySnapshotIdAndOriginalItemId(character.getRulesSnapshot().getId(), itemId);

            if (snapshotItem.isPresent()) {
                try {
                    return objectMapper.readValue(snapshotItem.get().getItemData(), Item.class);
                } catch (Exception e) {
                    System.err.println("Failed to deserialize item from snapshot: " + e.getMessage());
                }
            }
        }

        return itemRepository.findById(itemId).orElse(null);
    }
}
