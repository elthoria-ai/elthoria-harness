package ai.elthoria.models;

import ai.elthoria.models.dto.UnifiedBonusDTO;
import com.fasterxml.jackson.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import ai.elthoria.models.dto.FeatDTO;

import javax.persistence.*;
import org.hibernate.annotations.BatchSize;
import java.util.*;
import java.util.stream.Collectors;

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "feats")
public class Feat {
    @Id
    @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @Column()
    private String name;

    @Enumerated(EnumType.STRING)
    @Column()
    private FeatType type;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String prerequisites;

    @Column(name = "prerequisite_feats", columnDefinition = "TEXT")
    private String prerequisiteFeats;

    @Column(columnDefinition = "TEXT")
    private String benefit;

    @Column(columnDefinition = "TEXT")
    private String normal;

    @Column(columnDefinition = "TEXT")
    private String special;

    @Column
    private String source;

    @Column(columnDefinition = "TEXT")
    private String fulltext;

    @Column
    private boolean teamwork;

    @Column
    private boolean critical;

    @Column
    private boolean grit;

    @Column
    private boolean style;

    @Column
    private boolean performance;

    @Column
    private boolean racial;

    @Column(name = "companion_familiar")
    private boolean companionFamiliar;

    @Column(name = "race_name")
    private String raceName;

    @Column
    private String note;

    @Column
    private String goal;

    @Column(name = "completion_benefit", columnDefinition = "TEXT")
    private String completionBenefit;

    @Column
    private boolean multiples;

    @Column(name = "suggested_traits", columnDefinition = "TEXT")
    private String suggestedTraits;

    @Column(name = "prerequisite_skills", columnDefinition = "TEXT")
    private String prerequisiteSkills;

    @Column
    private boolean panache;

    @Column
    private boolean betrayal;

    @Column
    private boolean targeting;

    @Column
    private boolean esoteric;

    @Column
    private boolean stare;

    @Column(name = "weapon_mastery")
    private boolean weaponMastery;

    @Column(name = "item_mastery")
    private boolean itemMastery;

    @Column(name = "armor_mastery")
    private boolean armorMastery;

    @Column(name = "shield_mastery")
    private boolean shieldMastery;

    @Column(name = "blood_hex")
    private boolean bloodHex;

    @Column
    private boolean trick;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prerequisite_feat_id")
    private Feat prerequisiteFeat;

    // Note: Changed cascade types to avoid persist issues
    // Changed to LAZY loading for performance - use JOIN FETCH when bonuses are needed
    @OneToMany(mappedBy = "feat",
            cascade = {CascadeType.REFRESH, CascadeType.MERGE},
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    @BatchSize(size = 50)
    @Builder.Default
    private Set<UnifiedBonus> bonuses = new HashSet<>();

    // Note: Changed cascade types to avoid persist issues with detached entities
    // Changed to LAZY loading for performance - enablements rarely needed in list views
    @Builder.Default
    @OneToMany(mappedBy = "feat",
            cascade = {CascadeType.REFRESH},
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    @BatchSize(size = 50)
    private Set<CharacterFeat> enablements = new HashSet<>();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Feat feat = (Feat) o;
        return id == feat.id;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }

    public enum FeatType {
        COMBAT,
        SKILL,
        MAGIC,
        GENERAL,
        UTILITY
    }

    /**
     * Adds a bonus to the feat.
     */
    public void addBonus(UnifiedBonus bonus) {
        if (bonuses == null) {
            bonuses = new HashSet<>();
        }
        bonuses.add(bonus);
        bonus.setFeat(this);
        bonus.setSource(BonusSourceType.FEAT);
    }

    /**
     * Removes a bonus from the feat.
     */
    public boolean removeBonus(UnifiedBonus bonus) {
        if (bonuses != null && bonuses.contains(bonus)) {
            bonuses.remove(bonus);
            bonus.setFeat(null);
            return true;
        }
        return false;
    }

    /**
     * Adds a bonus with specified parameters.
     */
    public void addBonus(UnifiedBonusType bonusType, int amount, AbilityType abilityType) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(bonusType)
                .amount(amount)
                .directAbilityType(abilityType)
                .source(BonusSourceType.FEAT)
                .feat(this)
                .build();
        addBonus(bonus);
    }

    /**
     * Adds a penalty bonus.
     */
    public void addPenalty(UnifiedBonusType penaltyType, double penalty, boolean applicableToAll) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(UnifiedBonusType.NONE)
                .penaltyType(penaltyType)
                .penalty(penalty)
                .penaltyApplicableToAll(applicableToAll)
                .source(BonusSourceType.FEAT)
                .feat(this)
                .build();
        addBonus(bonus);
    }

    /**
     * Adds a mathematical operation bonus.
     */
    public void addMathBonus(double multiply, double divide, double add, double subtract) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .multiplyBonus(multiply)
                .divideBonus(divide)
                .addBonus(add)
                .subtractBonus(subtract)
                .source(BonusSourceType.FEAT)
                .feat(this)
                .build();
        addBonus(bonus);
    }

    /**
     * Safely disables a feat for a character
     */
    public void disableForCharacter(RPGCharacter character) {
        if (enablements == null) {
            enablements = new HashSet<>();
            return;
        }
        
        boolean exists = false;
        for (CharacterFeat enablement : enablements) {
            if (enablement.getCharacter() != null && 
                character != null && 
                enablement.getCharacter().getId() == character.getId()) {
                enablement.setEnabled(false);
                exists = true;
                break;
            }
        }

        if (!exists && character != null) {
            CharacterFeat enablement = CharacterFeat.builder()
                    .character(character)
                    .feat(this)
                    .enabled(false)
                    .build();
            enablements.add(enablement);
            
            // Add to character's collection if not null
            if (character.getCharacterFeats() != null) {
                character.getCharacterFeats().add(enablement);
            }
        }
    }

    /**
     * Safely enables a feat for a character
     */
    public void enableForCharacter(RPGCharacter character) {
        if (enablements == null) {
            enablements = new HashSet<>();
        }
        
        boolean exists = false;
        for (CharacterFeat enablement : enablements) {
            if (enablement.getCharacter() != null && 
                character != null && 
                enablement.getCharacter().getId() == character.getId()) {
                enablement.setEnabled(true);
                exists = true;
                break;
            }
        }

        if (!exists && character != null) {
            CharacterFeat enablement = CharacterFeat.builder()
                    .character(character)
                    .feat(this)
                    .enabled(true)
                    .build();
            enablements.add(enablement);
            
            // Add to character's collection if not null
            if (character.getCharacterFeats() != null) {
                character.getCharacterFeats().add(enablement);
            }
        }
    }

    /**
     * Updates all references ensuring bidirectional relationships are maintained
     */
    public void updateReferences() {
        if (enablements != null) {
            // Create a new ArrayList with a copy of the elements to safely iterate
            List<CharacterFeat> enablementsCopy = new ArrayList<>(enablements);
            for (CharacterFeat enablement : enablementsCopy) {
                if (enablement != null) {
                    enablement.setFeat(this);
                }
            }
        }

        if (bonuses != null) {
            // Create a new ArrayList with a copy of the elements to safely iterate
            List<UnifiedBonus> bonusesCopy = new ArrayList<>(bonuses);
            for (UnifiedBonus bonus : bonusesCopy) {
                if (bonus != null) {
                    bonus.setFeat(this);
                }
            }
        }
    }

    /**
     * Clears all associations to prepare for deletion
     */
    public void clearAssociations() {
        // Clear enablements
        if (enablements != null) {
            enablements.clear();
        }
        
        // Clear bonuses
        if (bonuses != null) {
            bonuses.clear();
        }
        
        // Clear prerequisite feat reference
        this.prerequisiteFeat = null;
    }

    public FeatDTO mapToDTO() {
        return mapToDTO(true);
    }

    public FeatDTO mapToDTO(boolean includeIds) {
        // Create minimal prerequisite DTO to avoid circular reference / stack overflow
        FeatDTO prerequisiteDTO = null;
        if (this.prerequisiteFeat != null) {
            prerequisiteDTO = FeatDTO.builder()
                    .id(includeIds ? this.prerequisiteFeat.getId() : 0)
                    .name(this.prerequisiteFeat.getName())
                    .type(this.prerequisiteFeat.getType())
                    .description(this.prerequisiteFeat.getDescription())
                    // Don't recursively map prerequisite's prerequisite or bonuses
                    .build();
        }

        FeatDTO.FeatDTOBuilder builder = FeatDTO.builder()
                .name(this.name)
                .type(this.type)
                .description(this.description)
                .bonuses(this.bonuses != null ?
                        this.bonuses.stream()
                                .map(bonus -> bonus.mapToDTO(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .prerequisiteFeat(prerequisiteDTO);

        if (includeIds) {
            builder.id(this.id);
        }

        FeatDTO ret = builder.build();
        ret.updateRelationships();
        return ret;
    }

    // Improved updateFromDTO method with more careful relationship handling
    // Enhanced updateFromDTO method for Feat.java to ensure bonus types are preserved

    public void updateFromDTO(FeatDTO dto) {
        this.name = dto.getName();
        this.type = dto.getType();
        this.description = dto.getDescription();

        // Handle prerequisite feat - IMPORTANT: Do NOT recursively call updateFromDTO
        // to avoid StackOverflowError from circular references (A -> B -> A)
        // The prerequisite feat should be looked up separately, not updated through this feat
        if (dto.getPrerequisiteFeat() != null && dto.getPrerequisiteFeat().getId() > 0) {
            // Only set the reference if it's a different feat (avoid self-reference)
            if (dto.getPrerequisiteFeat().getId() != this.id) {
                // Create a minimal reference - the actual feat should be resolved by the repository
                // We just need the ID for the relationship, not to update the prerequisite's data
                if (this.prerequisiteFeat == null || this.prerequisiteFeat.getId() != dto.getPrerequisiteFeat().getId()) {
                    // Create a minimal stub that JPA can use for the relationship
                    // The actual prerequisite feat data remains unchanged
                    Feat prereqStub = new Feat();
                    prereqStub.setId(dto.getPrerequisiteFeat().getId());
                    prereqStub.setName(dto.getPrerequisiteFeat().getName());
                    this.prerequisiteFeat = prereqStub;
                }
                // If same ID, keep the existing reference - don't update it
            } else {
                // Self-reference detected - clear it to avoid infinite loops
                this.prerequisiteFeat = null;
            }
        } else {
            this.prerequisiteFeat = null;
        }

        // Handle bonuses with proper JPA orphan removal
        if (dto.getBonuses() != null) {
            // First, make a copy of existing bonuses to avoid ConcurrentModificationException
            Set<UnifiedBonus> existingBonuses = new HashSet<>(this.bonuses != null ? this.bonuses : Collections.emptySet());

            // Track which bonuses should be kept by ID
            Set<Long> bonusIdsInDto = dto.getBonuses().stream()
                    .map(UnifiedBonusDTO::getId)
                    .filter(id -> id > 0)  // Only consider existing bonuses with valid IDs
                    .collect(Collectors.toSet());

            // Step 1: Remove bonuses that are not in the DTO (were deleted in UI)
            for (UnifiedBonus existingBonus : existingBonuses) {
                if (existingBonus != null && existingBonus.getId() > 0 && !bonusIdsInDto.contains(existingBonus.getId())) {
                    // This bonus exists in DB but not in DTO - it was removed in UI
                    // IMPORTANT: First remove from the collection
                    if (this.bonuses != null) {
                        this.bonuses.remove(existingBonus);
                    }

                    // Then break the bidirectional relationship
                    existingBonus.setFeat(null);
                    existingBonus.setSource(BonusSourceType.NONE);
                }
            }

            // Step 2: Update existing bonuses and add new ones
            if (this.bonuses == null) {
                this.bonuses = new HashSet<>();
            }

            for (UnifiedBonusDTO bonusDTO : dto.getBonuses()) {
                if (bonusDTO.getId() > 0) {
                    // Find the existing bonus in our collection
                    Optional<UnifiedBonus> existingOpt = this.bonuses.stream()
                            .filter(b -> b.getId() == bonusDTO.getId())
                            .findFirst();

                    if (existingOpt.isPresent()) {
                        // Update existing bonus
                        UnifiedBonus existingBonus = existingOpt.get();

                        // Store the current feat reference to restore it after the update
                        Feat currentFeat = existingBonus.getFeat();

                        // Create a clone of the DTO to prevent circular references
                        UnifiedBonusDTO dtoCopy = new UnifiedBonusDTO();
                        dtoCopy.updateFromEntity(existingBonus); // Copy existing values

                        // Apply changes from the incoming DTO to our copy
                        dtoCopy.setAmount(bonusDTO.getAmount());
                        dtoCopy.setBonusType(bonusDTO.getBonusType());
                        dtoCopy.setDerivedReferenceBonusType(bonusDTO.getDerivedReferenceBonusType());
                        dtoCopy.setPenaltyType(bonusDTO.getPenaltyType());
                        dtoCopy.setPenalty(bonusDTO.getPenalty());
                        dtoCopy.setPenaltyApplicableToAll(bonusDTO.isPenaltyApplicableToAll());
                        dtoCopy.setDirectAbilityType(bonusDTO.getDirectAbilityType());
                        dtoCopy.setAbilityReferenceType(bonusDTO.getAbilityReferenceType());
                        dtoCopy.setPenaltyAbilityType(bonusDTO.getPenaltyAbilityType());
                        dtoCopy.setMultiplyBonus(bonusDTO.getMultiplyBonus());
                        dtoCopy.setDivideBonus(bonusDTO.getDivideBonus());
                        dtoCopy.setAddBonus(bonusDTO.getAddBonus());
                        dtoCopy.setSubtractBonus(bonusDTO.getSubtractBonus());
                        dtoCopy.setMinLevelApplied(bonusDTO.getMinLevelApplied());
                        dtoCopy.setApplyEveryNLevels(bonusDTO.getApplyEveryNLevels());
                        dtoCopy.setSettingsToOverride(bonusDTO.getSettingsToOverride());

                        // Set feat to null to prevent circular reference issues
                        dtoCopy.setFeat(null);

                        // Update the existing bonus with our modified copy
                        existingBonus.updateFromDTO(dtoCopy);

                        // Restore the feat reference and ensure source type is correct
                        existingBonus.setFeat(currentFeat);
                        existingBonus.setSource(BonusSourceType.FEAT);
                    }
                } else {
                    // Create a new bonus
                    UnifiedBonus newBonus = bonusDTO.mapToEntity();

                    // Explicitly set critical types again after mapping
                    newBonus.setBonusType(bonusDTO.getBonusType());
                    newBonus.setDerivedReferenceBonusType(bonusDTO.getDerivedReferenceBonusType());
                    newBonus.setPenaltyType(bonusDTO.getPenaltyType());

                    newBonus.setFeat(this);
                    newBonus.setSource(BonusSourceType.FEAT);
                    this.bonuses.add(newBonus);
                }
            }
        } else {
            // If bonuses is null, clear existing bonuses
            if (this.bonuses != null) {
                Set<UnifiedBonus> bonusesToRemove = new HashSet<>(this.bonuses);

                for (UnifiedBonus bonus : bonusesToRemove) {
                    // First remove from collection
                    this.bonuses.remove(bonus);

                    // Then break relationship
                    bonus.setFeat(null);
                    bonus.setSource(BonusSourceType.NONE);
                }
            }
        }

        // Update all relationships to ensure consistency
        updateReferences();
    }
}
