package ai.elthoria.services.combat;

import ai.elthoria.models.Ability;
import ai.elthoria.models.AbilityType;
import ai.elthoria.models.ArmorLoadMovementPolicy;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.UnifiedBonusType;
import ai.elthoria.models.items.Armor;
import ai.elthoria.models.items.ArmorType;
import ai.elthoria.models.items.Inventory;
import ai.elthoria.models.items.InventoryItem;
import ai.elthoria.models.items.Item;
import ai.elthoria.rules.EncumbranceService;
import ai.elthoria.rules.EncumbranceService.LoadCategory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;

/** A narrow unmodified biped allowance, captured from the caller's fresh character graph. */
@Component
public class PcMovementAuthority {
    private static final int MAX_ITEMS = 1024;
    // Movement classification only: mithral scale mail retains its recorded nominal type and proficiency rules.
    private static final Set<ArmorType> NON_REDUCING_ARMOR = EnumSet.of(ArmorType.PADDED, ArmorType.LEATHER,
            ArmorType.STUDDED_LEATHER, ArmorType.CHAIN_SHIRT, ArmorType.LIGHT, ArmorType.MITHRIL_SCALE_MAIL);
    private static final Set<ArmorType> REDUCING_ARMOR = EnumSet.of(ArmorType.HIDE, ArmorType.SCALE_MAIL,
            ArmorType.CHAINMAIL, ArmorType.BREASTPLATE, ArmorType.SPLINT_MAIL, ArmorType.BANDED_MAIL,
            ArmorType.HALF_PLATE, ArmorType.FULL_PLATE);
    private final EncumbranceService encumbrance;
    @PersistenceContext private EntityManager entities;

    public PcMovementAuthority(EncumbranceService encumbrance) { this.encumbrance = encumbrance; }
    public record Snapshot(Integer allowanceFeet, List<Object> revisionInputs) {
        public Snapshot { revisionInputs = List.copyOf(revisionInputs); }
    }

    /** Unsupported movement must not disable unrelated combat commands or invent default values. */
    public Snapshot snapshot(RPGCharacter character) {
        var stats = character.getStatBlock();
        if (stats == null) return new Snapshot(null, List.of("no-stat-block"));
        List<Object> inputs = new ArrayList<>();
        inputs.add(Arrays.asList(stats.getBaseSpeed(), stats.getSpeed(), stats.getSize()));
        List<Ability> strength = stats.getAbilities() == null ? List.of() : stats.getAbilities().stream()
                .filter(a -> a != null && a.getType() == AbilityType.STRENGTH).sorted(Comparator.comparingLong(Ability::getId)).toList();
        List<Object> strengthInputs = new ArrayList<>();
        for (Ability ability : strength) {
            // Ability-owned modifiers are not included by the generic bonus-source collector.
            if (entities != null && entities.contains(ability)) entities.refresh(ability);
            strengthInputs.add(Arrays.asList(ability.getId(), ability.getBaseScore(), ability.getTotalScore(),
                    ability.getBonuses() == null ? null : ability.getBonuses().isEmpty()));
        }
        inputs.add(strengthInputs);
        Inventory inventory = character.getInventory();
        if (inventory == null || inventory.getItems() == null) {
            inputs.add("missing-inventory"); return new Snapshot(null, inputs);
        }
        inputs.add(Arrays.asList(inventory.getId(), inventory.getGold(), inventory.getItems().size()));
        List<InventoryItem> rows = inventory.getItems().stream()
                .sorted(Comparator.nullsFirst(Comparator.comparingLong(InventoryItem::getId))).limit(MAX_ITEMS + 1L).toList();
        List<Object> rowInputs = new ArrayList<>(); boolean ordinaryEquipment = rows.size() <= MAX_ITEMS;
        int wornArmorRows = 0;
        boolean armorReducesSpeed = false;
        for (InventoryItem row : rows) {
            if (row == null || row.getItem() == null) { rowInputs.add(null); ordinaryEquipment = false; continue; }
            Item item = Hibernate.unproxy(row.getItem(), Item.class);
            ArmorType armor = item instanceof Armor worn ? worn.getArmorType() : null;
            rowInputs.add(Arrays.asList(row.getId(), row.getQuantity(), row.isEquipped(), item.getId(),
                    item.getWeight(), item.getClass().getSimpleName(), armor));
            if (row.getQuantity() <= 0 || item.getWeight() < 0) ordinaryEquipment = false;
            if (row.isEquipped() && item instanceof Armor) {
                wornArmorRows++;
                if (row.getQuantity() != 1 || (!NON_REDUCING_ARMOR.contains(armor) && !REDUCING_ARMOR.contains(armor))) {
                    ordinaryEquipment = false;
                }
                armorReducesSpeed |= REDUCING_ARMOR.contains(armor);
            }
        }
        ordinaryEquipment &= wornArmorRows <= 1;
        inputs.add(rowInputs);
        boolean modifiers = unsupportedModifiers(character);
        inputs.add(modifiers);
        // Prose traits may exempt armor/load penalties (e.g. steady); never infer immunity from a race name.
        boolean unknownRacialTraits = character.getRace() != null && (character.getRace().getSpecialAbilities() == null
                || !character.getRace().getSpecialAbilities().isEmpty());
        inputs.add(unknownRacialTraits);
        ArmorLoadMovementPolicy racialPolicy = character.getRace() == null ? null
                : character.getRace().getArmorLoadMovementPolicy();
        // Copy the explicit review decision, not a mutable Race reference, even when it leaves the speed unchanged.
        inputs.add(Arrays.asList("racial-armor-load-policy", racialPolicy));
        boolean reviewed = racialPolicy != null && racialPolicy != ArmorLoadMovementPolicy.UNREVIEWED;
        Integer allowance = null;
        if (ordinaryEquipment && !modifiers && inventory.getGold() >= 0 && strength.size() == 1
                && strength.get(0).getBaseScore() > 0 && strength.get(0).getBonuses() != null && strength.get(0).getBonuses().isEmpty()
                && (strength.get(0).getTotalScore() == 0 || strength.get(0).getTotalScore() == strength.get(0).getBaseScore())
                && stats.getSize() != null && (stats.getSize().equalsIgnoreCase("Small") || stats.getSize().equalsIgnoreCase("Medium"))
                && stats.getBaseSpeed() >= 5 && stats.getBaseSpeed() <= 1000 && stats.getBaseSpeed() % 5 == 0
                && (stats.getSpeed() == 0 || stats.getSpeed() == stats.getBaseSpeed())) {
            try {
                var capacity = encumbrance.getCarryingCapacity(strength.get(0).getBaseScore());
                double sizeFactor = stats.getSize().equalsIgnoreCase("Small") ? 0.75 : 1.0;
                // Stored item weights are pounds; stored gold is counted as gold pieces (50 coins/lb).
                double carried = inventory.getCurrentWeight() + inventory.getGold() / 50.0;
                var load = carried <= capacity.getLightLoad() * sizeFactor ? LoadCategory.LIGHT
                        : carried <= capacity.getMediumLoad() * sizeFactor ? LoadCategory.MEDIUM
                        : carried <= capacity.getHeavyLoad() * sizeFactor ? LoadCategory.HEAVY
                        : LoadCategory.OVERLOADED;
                if (load != LoadCategory.OVERLOADED) {
                    boolean reduced = armorReducesSpeed || load != LoadCategory.LIGHT;
                    // Armor and weight penalties use the worse result, not successive reductions.
                    if (!reduced || racialPolicy == ArmorLoadMovementPolicy.IGNORE_ARMOR_AND_LOAD_REDUCTION) {
                        allowance = stats.getBaseSpeed();
                    } else if (reviewed || !unknownRacialTraits) {
                        allowance = encumbrance.getReducedSpeed(stats.getBaseSpeed(), LoadCategory.MEDIUM);
                    }
                }
            } catch (IllegalArgumentException unsupported) { /* Unrepresentable recorded sources remain unsupported. */ }
        }
        return new Snapshot(allowance, inputs);
    }

    private boolean unsupportedModifiers(RPGCharacter c) {
        if (c.getStatBlock().getBonusApplications() == null || c.getCharacterFeats() == null || c.getCharacterBuffs() == null
                || c.getCharacterClasses() == null || c.getDefaultSettings() == null) return true;
        for (var setting : c.getDefaultSettings()) if (setting == null || setting.getOverrideType() == null
                || setting.getOverrideType() == UnifiedBonusType.SPEED || setting.getOverrideType() == UnifiedBonusType.SIZE) return true;
        for (var application : c.getStatBlock().getBonusApplications()) {
            if (application == null || (application.isActive() && relevant(application.getUnifiedBonus()))) return true;
        }
        for (var assigned : c.getCharacterFeats()) if (assigned == null || (assigned.isEnabled()
                && (assigned.getFeat() == null || relevant(assigned.getFeat().getBonuses())))) return true;
        for (var buff : c.getCharacterBuffs()) if (buff == null || (buff.isEnabled()
                && (buff.getBuff() == null || relevant(buff.getBuff().getEffects())))) return true;
        for (var row : c.getInventory().getItems()) if (row == null || row.getItem() == null
                || (row.isEquipped() && relevant(Hibernate.unproxy(row.getItem(), Item.class).getBonuses()))) return true;
        for (var level : c.getCharacterClasses()) {
            if (level == null || level.getRpgClass() == null) return true;
            var definition = level.getRpgClass();
            if (definition.getClassFeatures() == null) return true;
            for (var feature : definition.getClassFeatures()) if (feature == null
                    || (feature.isEnabled() && relevant(feature.getActiveBonuses()))) return true;
        }
        return c.getRace() != null && relevant(c.getRace().getBonuses());
    }

    private boolean relevant(Iterable<UnifiedBonus> bonuses) {
        if (bonuses == null) return true;
        for (UnifiedBonus bonus : bonuses) if (relevant(bonus)) return true;
        return false;
    }
    private boolean relevant(UnifiedBonus bonus) {
        return bonus == null || bonus.getBonusType() == UnifiedBonusType.SPEED || bonus.getPenaltyType() == UnifiedBonusType.SPEED
                || bonus.getBonusType() == UnifiedBonusType.SIZE || bonus.getPenaltyType() == UnifiedBonusType.SIZE
                || bonus.getDirectAbilityType() == AbilityType.STRENGTH || bonus.getPenaltyAbilityType() == AbilityType.STRENGTH
                || (bonus.getAbility() != null && bonus.getAbility().getType() == AbilityType.STRENGTH)
                || bonus.getMovementType() != null || bonus.getConditionType() != null || bonus.getTerrainType() != null;
    }
}
