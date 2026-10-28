package ai.elthoria.util;

import ai.elthoria.models.*;
import java.util.*;

public class BuffEffectMapping {

    private static final Map<String, List<UnifiedBonus>> buffEffects = initializeBuffEffects();
    private static final Map<String, Integer> buffDurations = initializeBuffDurations();
    private static final Set<String> stackableBuffs = initializeStackableBuffs();

    public static Map<String, List<UnifiedBonus>> getBuffEffects() {
        return Collections.unmodifiableMap(buffEffects);
    }

    private static Map<String, List<UnifiedBonus>> initializeBuffEffects() {
        Map<String, List<UnifiedBonus>> effects = new HashMap<>();
        effects.put("Haste", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.REFLEX_SAVE)  // +1 dodge bonus to AC
                        .amount(1)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.DODGE)  // +1 dodge bonus to AC
                        .amount(1)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ATTACK)  // +1 to attack rolls
                        .amount(1)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.SPEED)  // +30 ft movement speed
                        .amount(30)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK)  // Extra attack
                        .amount(1)
                        .deriveAttackBonusFromBaseAttackAt(0)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Bless", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ATTACK)
                        .amount(1)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.WILL_SAVE)
                        .amount(1)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Mage Armor", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ARMOR)
                        .amount(4)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Eagle's Splendor", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ENHANCEMENT)
                        .directAbilityType(AbilityType.CHARISMA)
                        .amount(4)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Bull's Strength", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ENHANCEMENT)
                        .directAbilityType(AbilityType.STRENGTH)
                        .amount(4)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Power Attack", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ATTACK)
                        .amount(-3)
                        .source(BonusSourceType.BUFF)
                        .globalPenalty(-3)
                        .penaltyApplicableToAll(true)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                        .amount(9)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Charge", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ATTACK)
                        .amount(2)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ARMOR_CLASS)
                        .amount(-2)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Flanking", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ATTACK)
                        .amount(2)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Weapon of Awe", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                        .amount(2)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Divine Favor", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ATTACK)
                        .amount(3)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                        .amount(3)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));



        effects.put("Smite", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ATTACK)
                        .amount(5)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                        .amount(10)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Enlarge Person", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.SIZE)
                        .directAbilityType(AbilityType.STRENGTH)
                        .amount(2)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.SIZE)
                        .directAbilityType(AbilityType.DEXTERITY)
                        .amount(-2)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.NATURAL)
                        .amount(-1)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Rapid Shot", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK)
                        .amount(1)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ATTACK)
                        .amount(-2)
                        .globalPenalty(-2)
                        .penaltyApplicableToAll(true)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Protection from Alignment", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.DEFLECTION)
                        .amount(2)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.WILL_SAVE)
                        .amount(2)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Raging Song", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.MORALE)
                        .directAbilityType(AbilityType.STRENGTH)
                        .amount(4)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.MORALE)
                        .directAbilityType(AbilityType.CONSTITUTION)
                        .amount(4)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.WILL_SAVE)
                        .amount(2)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Good Hope", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ATTACK)
                        .amount(2)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                        .amount(2)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.FORTITUDE_SAVE)
                        .amount(2)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.REFLEX_SAVE)
                        .amount(2)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.WILL_SAVE)
                        .amount(2)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Sure Casting", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.CASTER_LEVEL)
                        .amount(4)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Studied Target", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ATTACK)
                        .amount(2)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                        .amount(2)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Shoot into melee", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ATTACK)
                        .amount(-4)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        effects.put("Cleave", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ARMOR_CLASS)
                        .amount(-2)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK)
                        .amount(1)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        // Add to initializeBuffEffects() method, alongside other effects
        effects.put("Mutagen_DEX", Arrays.asList(
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ENHANCEMENT)
                        .directAbilityType(AbilityType.DEXTERITY)
                        .amount(4)
                        .source(BonusSourceType.BUFF)
                        .build(),
                UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ENHANCEMENT)
                        .directAbilityType(AbilityType.WISDOM)
                        .amount(-2)
                        .source(BonusSourceType.BUFF)
                        .build()
        ));

        return effects;

    }

    private static Map<String, Integer> initializeBuffDurations() {
        Map<String, Integer> durations = new HashMap<>();

        durations.put("Haste", 10);
        durations.put("Bless", 60);
        durations.put("Mage Armor", 600);
        durations.put("Eagle's Splendor", 60);
        durations.put("Bull's Strength", 60);
        durations.put("Power Attack", -1);
        durations.put("Charge", 1);
        durations.put("Flanking", -2);
        durations.put("Weapon of Awe", 60);
        durations.put("Divine Favor", 10);
        durations.put("Smite", -2);
        durations.put("Enlarge Person", 60);
        durations.put("Rapid Shot", -1);
        durations.put("Protection from Alignment", 60);
        durations.put("Raging Song", -2);
        durations.put("Good Hope", 60);
        durations.put("Sure Casting", 60);
        durations.put("Studied Target", -2);
        durations.put("Shoot into melee", -2);
        durations.put("Cleave", 1);

        return durations;
    }

    private static Set<String> initializeStackableBuffs() {
        Set<String> stackable = new HashSet<>();
        stackable.add("Smite");
        stackable.add("Divine Favor");
        stackable.add("Weapon of Awe");
        stackable.add("Protection from Alignment");
        return stackable;
    }

    public static int getBuffDuration(String buffName) {
        return buffDurations.getOrDefault(buffName, -1);
    }

    public static boolean isStackable(String buffName) {
        return stackableBuffs.contains(buffName);
    }

    public static Buff createBuff(String buffName, int casterLevel) {
        if (!buffEffects.containsKey(buffName)) {
            return null;
        }

        int duration = getBuffDuration(buffName);
        if (duration > 0) {
            duration *= casterLevel;
        }

        Buff buff = Buff.builder()
                .name(buffName)
                .duration(duration)
                .effects(new ArrayList<>())
                .build();

        List<UnifiedBonus> effects = buffEffects.get(buffName);
        for (UnifiedBonus effect : effects) {
            UnifiedBonus newEffect = UnifiedBonus.builder()
                    .bonusType(effect.getBonusType())
                    .amount(effect.getAmount())
                    .source(effect.getSource())
                    .deriveAttackBonusFromBaseAttackAt(effect.getDeriveAttackBonusFromBaseAttackAt())
                    .directAbilityType(effect.getDirectAbilityType())
                    .globalPenalty(effect.getGlobalPenalty())
                    .penaltyApplicableToAll(effect.isPenaltyApplicableToAll())
                    .build();
            newEffect.setBuff(buff);
            buff.getEffects().add(newEffect);
        }

        return buff;
    }


}