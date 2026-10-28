package ai.elthoria.rules;

import ai.elthoria.rules.spi.RuleToggleProvider;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pathfinder 1e damage application pipeline.
 * Applies energy resistance and damage reduction (DR) to incoming damage.
 *
 * Gated behind the damageReduction toggle in RuleEnforcementConfig.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DamageApplicationService {

    private final RuleToggleProvider ruleToggleProvider;

    // Pattern: "DR 10/magic" or "DR 5/cold iron and silver" or "DR 15/—"
    private static final Pattern DR_PATTERN = Pattern.compile(
            "(?:DR\\s+)?(\\d+)/([\\w\\s]+|[—-])",
            Pattern.CASE_INSENSITIVE
    );

    /**
     * Apply energy resistance to typed damage.
     * Returns the damage after resistance is subtracted (minimum 0).
     */
    public int applyEnergyResistance(int rawDamage, int resistance) {
        return Math.max(0, rawDamage - resistance);
    }

    /**
     * Apply damage reduction to physical damage.
     * DR is bypassed if the attack has a matching bypass type.
     */
    public DamageAfterDR applyDamageReduction(int rawDamage, DamageReductionEntry dr,
                                               Set<String> attackProperties) {
        if (dr == null || dr.getAmount() <= 0) {
            return new DamageAfterDR(rawDamage, 0, false);
        }

        // Check if DR is bypassed
        boolean bypassed = isDRBypassed(dr, attackProperties);
        if (bypassed) {
            return new DamageAfterDR(rawDamage, 0, true);
        }

        int reduced = Math.min(rawDamage, dr.getAmount());
        return new DamageAfterDR(Math.max(0, rawDamage - dr.getAmount()), reduced, false);
    }

    /**
     * Full damage application: apply all energy resistances, then DR.
     */
    public DamageApplicationResult applyFullDamage(DamagePacket packet,
                                                    Map<String, Integer> energyResistances,
                                                    List<DamageReductionEntry> drEntries,
                                                    Set<String> attackProperties) {
        int totalDamage = 0;
        int totalReduced = 0;
        List<String> log = new ArrayList<>();

        for (DamageComponent component : packet.getComponents()) {
            int damage = component.getAmount();
            String type = component.getDamageType().toLowerCase();

            // Apply energy resistance
            if (energyResistances.containsKey(type)) {
                int resistance = energyResistances.get(type);
                int before = damage;
                damage = applyEnergyResistance(damage, resistance);
                int resisted = before - damage;
                if (resisted > 0) {
                    totalReduced += resisted;
                    log.add(String.format("%s resistance %d absorbed %d of %d %s damage",
                            type, resistance, resisted, before, type));
                }
            }

            // Apply DR to physical damage types
            if (isPhysicalDamage(type) && drEntries != null) {
                for (DamageReductionEntry dr : drEntries) {
                    DamageAfterDR result = applyDamageReduction(damage, dr, attackProperties);
                    if (result.getReduced() > 0) {
                        totalReduced += result.getReduced();
                        log.add(String.format("DR %d/%s absorbed %d damage",
                                dr.getAmount(), dr.getBypassType(), result.getReduced()));
                    }
                    damage = result.getFinalDamage();
                }
            }

            totalDamage += damage;
        }

        return DamageApplicationResult.builder()
                .rawDamage(packet.getTotalRawDamage())
                .finalDamage(totalDamage)
                .totalReduced(totalReduced)
                .log(log)
                .build();
    }

    /**
     * Parse a DR string like "DR 10/magic" or "DR 5/cold iron and silver" into structured data.
     */
    public List<DamageReductionEntry> parseDRString(String drString) {
        List<DamageReductionEntry> entries = new ArrayList<>();
        if (drString == null || drString.trim().isEmpty()) {
            return entries;
        }

        Matcher matcher = DR_PATTERN.matcher(drString);
        while (matcher.find()) {
            int amount = Integer.parseInt(matcher.group(1));
            String bypassRaw = matcher.group(2).trim();

            // Handle "—" or "-" meaning no bypass
            if (bypassRaw.equals("—") || bypassRaw.equals("-")) {
                entries.add(new DamageReductionEntry(amount, "—", Set.of()));
            } else if (bypassRaw.contains(" and ")) {
                // AND bypass: all types required
                String[] parts = bypassRaw.split("\\s+and\\s+");
                Set<String> types = new LinkedHashSet<>();
                for (String p : parts) types.add(p.trim().toLowerCase());
                entries.add(new DamageReductionEntry(amount, bypassRaw, types, true));
            } else if (bypassRaw.contains(" or ")) {
                // OR bypass: any type sufficient
                String[] parts = bypassRaw.split("\\s+or\\s+");
                Set<String> types = new LinkedHashSet<>();
                for (String p : parts) types.add(p.trim().toLowerCase());
                entries.add(new DamageReductionEntry(amount, bypassRaw, types, false));
            } else {
                entries.add(new DamageReductionEntry(amount, bypassRaw,
                        Set.of(bypassRaw.toLowerCase())));
            }
        }
        return entries;
    }

    private boolean isDRBypassed(DamageReductionEntry dr, Set<String> attackProperties) {
        if (dr.getBypassType().equals("—")) return false; // DR X/— is never bypassed
        if (attackProperties == null || attackProperties.isEmpty()) return false;

        Set<String> lowerProps = new HashSet<>();
        for (String p : attackProperties) lowerProps.add(p.toLowerCase());

        if (dr.isRequireAll()) {
            // AND: all bypass types must be present
            return lowerProps.containsAll(dr.getBypassTypes());
        } else {
            // OR: any bypass type sufficient
            for (String bt : dr.getBypassTypes()) {
                if (lowerProps.contains(bt)) return true;
            }
            return false;
        }
    }

    private boolean isPhysicalDamage(String type) {
        return type.equals("slashing") || type.equals("piercing") ||
               type.equals("bludgeoning") || type.equals("physical") ||
               type.equals("normal");
    }

    public boolean isEnabled(Long gameId) {
        return ruleToggleProvider.isDamageReductionEnabled(gameId);
    }

    // --- Inner DTOs ---

    @Data
    @Builder
    public static class DamageApplicationResult {
        private int rawDamage;
        private int finalDamage;
        private int totalReduced;
        private List<String> log;
    }

    @Data
    public static class DamageComponent {
        private int amount;
        private String damageType; // "fire", "slashing", "piercing", etc.

        public DamageComponent(int amount, String damageType) {
            this.amount = amount;
            this.damageType = damageType;
        }
    }

    @Data
    public static class DamagePacket {
        private final List<DamageComponent> components = new ArrayList<>();

        public void add(int amount, String type) {
            components.add(new DamageComponent(amount, type));
        }

        public int getTotalRawDamage() {
            return components.stream().mapToInt(DamageComponent::getAmount).sum();
        }
    }

    @Data
    public static class DamageReductionEntry {
        private int amount;
        private String bypassType; // display string: "magic", "cold iron and silver", "—"
        private Set<String> bypassTypes; // parsed individual types
        private boolean requireAll; // true = AND, false = OR

        public DamageReductionEntry(int amount, String bypassType, Set<String> bypassTypes) {
            this(amount, bypassType, bypassTypes, false);
        }

        public DamageReductionEntry(int amount, String bypassType, Set<String> bypassTypes, boolean requireAll) {
            this.amount = amount;
            this.bypassType = bypassType;
            this.bypassTypes = bypassTypes;
            this.requireAll = requireAll;
        }
    }

    @Data
    public static class DamageAfterDR {
        private final int finalDamage;
        private final int reduced;
        private final boolean bypassed;
    }
}
