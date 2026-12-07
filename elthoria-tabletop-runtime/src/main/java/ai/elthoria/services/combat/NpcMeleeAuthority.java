package ai.elthoria.services.combat;

import ai.elthoria.util.BonusQuery;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.AbilityType;
import ai.elthoria.models.UnifiedBonusType;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.npc.Attack;
import ai.elthoria.models.npc.Defense;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.models.npc.Offense;
import ai.elthoria.rules.NpcMeleeProfile;
import ai.elthoria.rules.NpcMeleeRoutine;
import ai.elthoria.util.BonusCalculator;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

/** Persisted numerical authority for one ordinary, GM-authorized melee strike; not positional legality. */
@Component
public class NpcMeleeAuthority {
    public record TargetDefense(Integer armorClass, boolean ordinary) {}
    @PersistenceContext private EntityManager entities;
    private static final Pattern RAW = Pattern.compile("([^()]+?)\\s+([+-][0-9]{1,4})\\s*\\(([^()/]+)(?:/([^()]+))?\\)");

    public NpcMeleeProfile select(NPC npc, int index) {
        Offense offense = npc.getOffense();
        if (offense == null || offense.getMeleeAttacks() == null || index >= offense.getMeleeAttacks().size()
                || index < 0 || !empty(offense.getOffenseNote())) {
            throw new IllegalArgumentException("A recorded ordinary melee attack without tactical override notes is required");
        }
        Attack attack = offense.getMeleeAttacks().get(index);
        if (attack == null) throw new IllegalArgumentException("Missing melee profile");
        NpcMeleeProfile profile = NpcMeleeProfile.parse(attack.getAttackBonus(), attack.getDamage(), attack.getCriticalRange(),
                attack.getType(), attack.getSpecial());
        // Legacy importers can drop trailing riders. A recorded raw source must be losslessly ordinary too.
        if (!empty(offense.getRawMelee())) {
            var raw = RAW.matcher(offense.getRawMelee().trim());
            if (offense.getRawMelee().length() > 512 || offense.getMeleeAttacks().size() != 1 || index != 0
                    || !raw.matches() || !raw.group(1).trim().equals(attack.getName())
                    || !profile.equals(NpcMeleeProfile.parse(raw.group(2), raw.group(3), raw.group(4), attack.getType(), null))) {
                throw new IllegalArgumentException("Raw melee source is not one lossless ordinary strike");
            }
        }
        return profile;
    }

    public NpcMeleeRoutine routine(NPC npc) {
        Offense offense = npc.getOffense();
        if (offense == null || offense.getMeleeAttacks() == null || !empty(offense.getOffenseNote())) {
            throw new IllegalArgumentException("A complete ordinary melee routine without tactical override notes is required");
        }
        var definitions = offense.getMeleeAttacks().stream().map(attack -> attack == null ? null
                : new NpcMeleeRoutine.Definition(attack.getName(), attack.getAttackBonus(), attack.getDamage(),
                        attack.getCriticalRange(), attack.getType(), attack.getSpecial())).toList();
        return NpcMeleeRoutine.parse(offense.getRawMelee(), definitions);
    }

    /** Raw profile/defense changes invalidate a command even when its HP and turn did not change. */
    public Object revisionInputs(NPC npc) {
        Offense offense = npc.getOffense();
        List<List<String>> profiles = offense == null || offense.getMeleeAttacks() == null ? List.of()
                : offense.getMeleeAttacks().stream().map(attack -> attack == null ? null : Arrays.asList(
                        attack.getName(), attack.getAttackBonus(), attack.getDamage(), attack.getCriticalRange(),
                        attack.getType(), attack.getSpecial())).toList();
        if (offense != null && !empty(offense.getRawMelee())) {
            try {
                routine(npc);
                // Only the fingerprint is sorted. Execution follows the independently validated raw source.
                profiles = profiles.stream().sorted(Comparator.nullsFirst(NpcMeleeAuthority::compareProfiles)).toList();
            } catch (IllegalArgumentException unsupportedRoutine) {
                // Preserve legacy index-sensitive snapshots when a complete routine is unavailable.
            }
        }
        Defense d = npc.getDefense();
        return Arrays.asList(npc.getId(), profiles, offense == null ? null : offense.getOffenseNote(),
                offense == null ? null : offense.getRawMelee(),
                d == null ? null : Arrays.asList(d.getAc(), d.getDamageReduction(), d.getDefensiveAbilities(),
                        d.getImmunities(), d.getResistances(), d.getVulnerabilities(), d.getHpMods()));
    }

    private static int compareProfiles(List<String> first, List<String> second) {
        Comparator<String> text = Comparator.nullsFirst(Comparator.naturalOrder());
        for (int i = 0; i < first.size(); i++) {
            int comparison = text.compare(first.get(i), second.get(i));
            if (comparison != 0) return comparison;
        }
        return 0;
    }

    public TargetDefense defense(NPC npc) {
        Defense d = npc.getDefense();
        if (d == null) return new TargetDefense(null, false);
        boolean ordinary = empty(d.getDamageReduction()) && empty(d.getDefensiveAbilities())
                && empty(d.getImmunities()) && empty(d.getResistances()) && empty(d.getVulnerabilities())
                && empty(d.getHpMods());
        return new TargetDefense(d.getAc(), ordinary && boundedAc(d.getAc()));
    }

    public TargetDefense defense(RPGCharacter character) {
        freshDefinitions(character);
        if (!readableCharacter(character)) return new TargetDefense(null, false);
        if (character.getStatBlock() == null || character.getStatBlock().getAbilities() == null) return new TargetDefense(null, false);
        var dexterity = character.getStatBlock().getAbilities().stream().filter(a -> a.getType() == AbilityType.DEXTERITY).toList();
        if (dexterity.size() != 1 || dexterity.get(0).getBaseScore() <= 0) return new TargetDefense(null, false);
        BonusCalculator calculator = new BonusCalculator(character);
        var ac = calculator.calculateBonus(BonusQuery.builder().unifiedBonusType(UnifiedBonusType.ARMOR_CLASS).build());
        double fixed = ac.getFixedBonus();
        var reduction = calculator.collectAllBonuses().get(UnifiedBonusType.DAMAGE_REDUCTION);
        boolean standaloneDr = character.getStatBlock().getBonusApplications().stream().anyMatch(app -> app.isActive()
                && app.getUnifiedBonus() != null && app.getUnifiedBonus().getBonusType() == UnifiedBonusType.DAMAGE_REDUCTION);
        boolean ordinary = !standaloneDr && (reduction == null || reduction.isEmpty()) && ac.getBonusDice().isEmpty()
                && Double.isFinite(fixed) && fixed == Math.rint(fixed) && fixed >= -10_000 && fixed <= 10_000;
        return new TargetDefense(ordinary ? (int) fixed : null, ordinary);
    }

    /** Refresh consumed definition rows too: refreshing a character alone does not refresh its shared race/items. */
    private void freshDefinitions(RPGCharacter character) {
        if (character.getStatBlock() != null) {
            for (var ability : present(character.getStatBlock().getAbilities())) {
                fresh(ability); freshAll(ability.getBonuses());
            }
            for (var app : present(character.getStatBlock().getBonusApplications())) {
                fresh(app); fresh(app.getUnifiedBonus());
            }
        }
        freshAll(character.getDefaultSettings());
        if (character.getRace() != null) { fresh(character.getRace()); freshAll(character.getRace().getBonuses()); }
        for (var assigned : present(character.getCharacterFeats())) {
            fresh(assigned); fresh(assigned.getFeat());
            if (assigned.getFeat() != null) freshAll(assigned.getFeat().getBonuses());
        }
        for (var applied : present(character.getCharacterBuffs())) {
            fresh(applied); fresh(applied.getBuff());
            if (applied.getBuff() != null) freshAll(applied.getBuff().getEffects());
        }
        if (character.getInventory() != null) {
            fresh(character.getInventory());
            for (var slot : present(character.getInventory().getItems())) {
                fresh(slot); fresh(slot.getItem());
                if (slot.getItem() != null) freshAll(slot.getItem().getBonuses());
            }
        }
        for (var level : present(character.getCharacterClasses())) {
            fresh(level); fresh(level.getRpgClass());
            if (level.getRpgClass() != null) for (var feature : present(level.getRpgClass().getClassFeatures())) {
                fresh(feature); freshAll(feature.getActiveBonuses());
            }
        }
    }

    private <T> List<T> present(Collection<T> definitions) {
        return definitions == null ? List.of() : new ArrayList<>(definitions).stream().filter(value -> value != null).toList();
    }

    private boolean readableCharacter(RPGCharacter c) {
        var stats = c.getStatBlock(); var inventory = c.getInventory();
        if (stats == null || stats.getAbilities() == null || stats.getBonusApplications() == null
                || inventory == null || inventory.getItems() == null || c.getCharacterFeats() == null
                || c.getCharacterBuffs() == null || c.getCharacterClasses() == null || c.getDefaultSettings() == null) return false;
        if (stats.getAbilities().stream().anyMatch(a -> a == null || a.getBonuses() == null)
                || inventory.getItems().stream().anyMatch(i -> i == null || i.getItem() == null || i.getItem().getBonuses() == null)
                || c.getDefaultSettings().stream().anyMatch(s -> s == null || s.getOverrideType() == null)) return false;
        for (var assigned : c.getCharacterFeats()) if (assigned == null || (assigned.isEnabled()
                && (assigned.getFeat() == null || assigned.getFeat().getBonuses() == null))) return false;
        for (var applied : c.getCharacterBuffs()) if (applied == null || (applied.isEnabled()
                && (applied.getBuff() == null || applied.getBuff().getEffects() == null))) return false;
        for (var level : c.getCharacterClasses()) {
            if (level == null || level.getRpgClass() == null || level.getRpgClass().getClassFeatures() == null) return false;
            for (var feature : level.getRpgClass().getClassFeatures()) if (feature == null || feature.getActiveBonuses() == null) return false;
        }
        return c.getRace() == null || c.getRace().getBonuses() != null;
    }

    private void freshAll(Collection<?> definitions) {
        present(definitions).forEach(this::fresh);
    }

    private void fresh(Object definition) {
        if (definition != null && entities.contains(definition)) entities.refresh(definition);
        // Modifier relevance consumes the referenced ability type too, even for abilities outside this PC's graph.
        if (definition instanceof UnifiedBonus bonus) fresh(bonus.getAbility());
    }

    private static boolean boundedAc(int ac) { return ac >= 1 && ac <= 10_000; }
    private static boolean empty(String value) {
        return value == null || value.isBlank() || value.trim().equals("-") || value.trim().equals("—");
    }
}
