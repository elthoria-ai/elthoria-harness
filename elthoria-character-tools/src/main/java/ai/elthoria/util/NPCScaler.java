package ai.elthoria.util;


import ai.elthoria.models.npc.*;
import lombok.Builder;
import lombok.Data;
import ai.elthoria.models.npc.*;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility class for scaling NPCs based on Challenge Rating (CR) differences.
 * Implements comprehensive scaling of NPC statistics including HP, AC, saves,
 * attributes, attack bonuses, damage, spell DCs, and caster level.
 */
public class NPCScaler {

    @Data
    @Builder
    public static class ScalingConfig {
        private double hpPerHitDie;
        private int hitDieSize;
        private boolean isPrimaryCaster;
        private String primaryAttribute; // "strength", "dexterity", "constitution", "intelligence", "wisdom", "charisma"
    }

    /**
     * Scales an NPC from its current CR to a target CR
     */
    public static NPC scaleNPC(NPC npc, int targetCR, ScalingConfig config) {
        // Create a deep copy of the NPC to avoid modifying the original
        NPC scaledNPC = NPC.builder()
                .id(npc.getId())
                .name(npc.getName() + " (Scaled CR " + targetCR + ")")
                .type(npc.getType())
                .challengeRating(String.valueOf(targetCR))
                .defense(new Defense())
                .offense(new Offense())
                .statistics(new Statistics())
                .build();

        // Calculate CR difference
        int baseCR = npc.getEffectiveCR();
        int deltaCR = targetCR - baseCR;

        // Scale defensive attributes
        scaleDefense(npc.getDefense(), scaledNPC.getDefense(), deltaCR);

        // Scale offensive attributes
        scaleOffense(npc.getOffense(), scaledNPC.getOffense(), deltaCR);

        // Scale statistics
        scaleStatistics(npc.getStatistics(), scaledNPC.getStatistics(), deltaCR, config);

        // Copy over unchanged attributes
        copyUnchangedAttributes(npc, scaledNPC,deltaCR);

        return scaledNPC;
    }

    /**
     * Scales defensive attributes based on CR difference
     */
    private static void scaleDefense(Defense base, Defense scaled, int deltaCR) {
        if (base == null || scaled == null) return;

        // Scale AC: +1 per 2 CR difference
        scaled.setAc(base.getAc() + (deltaCR / 2));
        scaled.setTouchAc(base.getTouchAc() + (deltaCR / 2));
        scaled.setFlatFootedAc(base.getFlatFootedAc() + (deltaCR / 2));

        // Scale HP
        String baseHpStr = base.getHp();
        if (baseHpStr != null && !baseHpStr.isEmpty()) {
            // Parse HP string (format example: "45 (6d8+18)")
            Pattern pattern = Pattern.compile("(\\d+)\\s*\\((\\d+)d(\\d+)([+-]\\d+)?\\)");
            Matcher matcher = pattern.matcher(baseHpStr);

            if (matcher.find()) {
                int totalHp = Integer.parseInt(matcher.group(1));
                int numDice = Integer.parseInt(matcher.group(2));
                int dieSize = Integer.parseInt(matcher.group(3));
                int modifier = matcher.group(4) != null ? Integer.parseInt(matcher.group(4)) : 0;

                // Scale number of dice based on CR difference
                int newNumDice = numDice + deltaCR;
                int newModifier = modifier + (deltaCR * 2); // Assuming Con bonus increases

                // Calculate new total HP
                double avgDieRoll = (dieSize + 1) / 2.0;
                int newTotalHp = (int)(newNumDice * avgDieRoll) + newModifier;

                scaled.setHp(String.format("%d (%dd%d%+d)",
                        newTotalHp, newNumDice, dieSize, newModifier));
            } else {
                // If HP string doesn't match expected format, do simple scaling
                int baseHp = Integer.parseInt(baseHpStr.replaceAll("\\D+",""));
                int newHp = baseHp + (deltaCR * 15);
                scaled.setHp(String.valueOf(newHp));
            }
        }

        // Scale saves: +1 per 2 CR difference
        scaled.setFortitudeSave(base.getFortitudeSave() + (deltaCR / 2));
        scaled.setReflexSave(base.getReflexSave() + (deltaCR / 2));
        scaled.setWillSave(base.getWillSave() + (deltaCR / 2));

        // Copy other defensive properties
        scaled.setDamageReduction(base.getDamageReduction());
        scaled.setImmunities(base.getImmunities());
        scaled.setResistances(base.getResistances());
        scaled.setVulnerabilities(base.getVulnerabilities());
    }

    /**
     * Scales offensive attributes based on CR difference
     */
    private static void scaleOffense(Offense base, Offense scaled, int deltaCR) {
        if (base == null || scaled == null) return;

        // Scale speed (optional, based on your requirements)
        scaled.setSpeed(base.getSpeed());

        // Scale melee attacks
        List<Attack> scaledMeleeAttacks = new ArrayList<>();
        for (Attack attack : base.getMeleeAttacks()) {
            Attack scaledAttack = scaleAttack(attack, deltaCR);
            scaledMeleeAttacks.add(scaledAttack);
        }
        scaled.setMeleeAttacks(scaledMeleeAttacks);

        // Scale ranged attacks
        List<Attack> scaledRangedAttacks = new ArrayList<>();
        for (Attack attack : base.getRangedAttacks()) {
            Attack scaledAttack = scaleAttack(attack, deltaCR);
            scaledRangedAttacks.add(scaledAttack);
        }
        scaled.setRangedAttacks(scaledRangedAttacks);

        // Scale spells
        List<Spell> scaledSpells = new ArrayList<>();
        for (Spell spell : base.getSpells()) {
            Spell scaledSpell = scaleSpell(spell, deltaCR);
            scaledSpells.add(scaledSpell);
        }
        scaled.setSpells(scaledSpells);

        // Copy special attacks
        scaled.setSpecialAttacks(new ArrayList<>(base.getSpecialAttacks()));
    }

    /**
     * Scales statistics based on CR difference
     */
    private static void scaleStatistics(Statistics base, Statistics scaled, int deltaCR, ScalingConfig config) {
        if (base == null || scaled == null) return;

        // Scale primary attributes: +2 per 4 CR difference
        int primaryStatBonus = (deltaCR / 4) * 2;

        // Scale secondary attributes: +1 per 4 CR difference
        int secondaryStatBonus = deltaCR / 4;

        // Apply stat bonuses based on primary attribute
        scaled.setStrength(base.getStrength() +
                (config.getPrimaryAttribute().equals("strength") ? primaryStatBonus : secondaryStatBonus));
        scaled.setDexterity(base.getDexterity() +
                (config.getPrimaryAttribute().equals("dexterity") ? primaryStatBonus : secondaryStatBonus));
        scaled.setConstitution(base.getConstitution() +
                (config.getPrimaryAttribute().equals("constitution") ? primaryStatBonus : secondaryStatBonus));
        scaled.setIntelligence(base.getIntelligence() +
                (config.getPrimaryAttribute().equals("intelligence") ? primaryStatBonus : secondaryStatBonus));
        scaled.setWisdom(base.getWisdom() +
                (config.getPrimaryAttribute().equals("wisdom") ? primaryStatBonus : secondaryStatBonus));
        scaled.setCharisma(base.getCharisma() +
                (config.getPrimaryAttribute().equals("charisma") ? primaryStatBonus : secondaryStatBonus));

        // Scale BAB, CMB, and CMD
        scaled.setBaseAttackBonus(base.getBaseAttackBonus() + deltaCR);
        scaled.setCombatManeuverBonus(base.getCombatManeuverBonus() + deltaCR);
        scaled.setCombatManeuverDefense(base.getCombatManeuverDefense() + deltaCR);

        // Copy feats and skills
        scaled.setFeats(new HashSet<>(base.getFeats()));
        scaled.setSkills(new HashMap<>(base.getSkills()));

        // Scale skill values
        Map<String, Integer> scaledSkills = scaled.getSkills();
        for (Map.Entry<String, Integer> entry : scaledSkills.entrySet()) {
            scaledSkills.put(entry.getKey(), entry.getValue() + (deltaCR / 2));
        }
    }

    private static Attack scaleAttack(Attack attack, int deltaCR) {
        if (attack == null) return null;

        // Create a new scaled attack
        Attack scaled = Attack.builder()
                .name(attack.getName())
                .type(attack.getType())
                .special(attack.getSpecial())
                .criticalRange(attack.getCriticalRange())
                .build();

        // Scale attack bonus (+1 per CR)
        String baseBonus = attack.getAttackBonus();
        if (baseBonus != null && !baseBonus.isEmpty()) {
            try {
                int bonus = Integer.parseInt(baseBonus.replace("+", ""));
                scaled.setAttackBonus("+" + (bonus + deltaCR));
            } catch (NumberFormatException e) {
                scaled.setAttackBonus(baseBonus);
            }
        }

        // Scale damage (add dice per 2 CR)
        String damage = attack.getDamage();
        if (damage != null && !damage.isEmpty()) {
            Pattern dicePattern = Pattern.compile("(\\d+)d(\\d+)([+-]\\d+)?");
            Matcher matcher = dicePattern.matcher(damage);
            if (matcher.find()) {
                int numDice = Integer.parseInt(matcher.group(1));
                int dieSize = Integer.parseInt(matcher.group(2));
                String modifier = matcher.group(3) != null ? matcher.group(3) : "";

                // Add 1 die per 2 CR difference
                int newNumDice = numDice + (deltaCR / 2);

                // If there's a damage modifier, scale it by half the CR difference
                if (!modifier.isEmpty()) {
                    int mod = Integer.parseInt(modifier.substring(1));
                    char sign = modifier.charAt(0);
                    mod += (deltaCR / 2);
                    modifier = String.format("%c%d", sign, mod);
                }

                scaled.setDamage(String.format("%dd%d%s", newNumDice, dieSize, modifier));
            } else {
                scaled.setDamage(damage);
            }
        }

        return scaled;
    }

    private static Spell scaleSpell(Spell spell, int deltaCR) {
        if (spell == null) return null;

        Spell scaled = Spell.builder()
                .name(spell.getName())
                .level(spell.getLevel())
                .description(spell.getDescription())
                .atWill(spell.isAtWill())
                .school(spell.getSchool())
                .castingTime(spell.getCastingTime())
                .duration(spell.getDuration())
                .build();

        // Scale saving throw DC (+1 per 2 CR)
        String savingThrow = spell.getSavingThrow();
        if (savingThrow != null && !savingThrow.isEmpty()) {
            try {
                int dc = Integer.parseInt(savingThrow);
                scaled.setSavingThrow(String.valueOf(dc + (deltaCR / 2)));
            } catch (NumberFormatException e) {
                scaled.setSavingThrow(savingThrow);
            }
        }

        return scaled;
    }

    private static String scaleItemValue(String item, int deltaCR) {
        // Pattern to match gold piece values: "X gp" or "X,XXX gp"
        if(item == null) {
            return "";
        }
        Pattern gpPattern = Pattern.compile("(\\d+(?:,\\d+)*)\\s*gp");
        Matcher matcher = gpPattern.matcher(item);

        if (matcher.find()) {
            String valueStr = matcher.group(1).replace(",", "");
            try {
                int value = Integer.parseInt(valueStr);
                // Scale value by 25% per CR increase
                double scaleFactor = 1.0 + (deltaCR * 0.25);
                int newValue = (int)(value * scaleFactor);
                // Format with commas for thousands
                String formattedValue = String.format("%,d", newValue);
                return item.substring(0, matcher.start()) + formattedValue + " gp" +
                        item.substring(matcher.end());
            } catch (NumberFormatException e) {
                return item;
            }
        }
        return item;
    }

    private static Set<String> scaleGear(Set<String> gear, int deltaCR) {
        if (gear == null) return new HashSet<>();
        Set<String> scaledGear = new HashSet<>();
        for (String item : gear) {
            scaledGear.add(scaleItemValue(item, deltaCR));
        }
        return scaledGear;
    }

    /**
     * Copies attributes that don't scale with CR
     */
    private static void copyUnchangedAttributes(NPC source, NPC target, int deltaCR) {
        target.setSize(source.getSize());
        target.setAlignment(source.getAlignment());
        target.setCreatureType(source.getCreatureType());
        target.setLanguages(new HashSet<>(source.getLanguages()));

        // Scale gear and treasure values
        target.setCombatGear(scaleGear(source.getCombatGear(), deltaCR));
        target.setOtherGear(scaleGear(source.getOtherGear(), deltaCR));
        target.setTreasure(scaleItemValue(source.getTreasure(), deltaCR));

        target.setDescription(source.getDescription());
        target.setInitiativeModifier(source.getInitiativeModifier());
        target.setSkillDescriptions(source.getSkillDescriptions());
        target.setMonsterClass(source.getMonsterClass());
        target.setMonsterSource(source.getMonsterSource());
        target.setSubType(source.getSubType());
        target.setRace(source.getRace());
        target.setEnvironment(source.getEnvironment());
        target.setOrganization(source.getOrganization());
        target.setSpecialAbilities(source.getSpecialAbilities());

        // Copy remaining unchanged fields
        target.setBeforeCombat(source.getBeforeCombat());
        target.setDuringCombat(source.getDuringCombat());
        target.setMorale(source.getMorale());
        target.setBloodline(source.getBloodline());
        target.setClassArchetypes(source.getClassArchetypes());
        target.setAgeCategory(source.getAgeCategory());
        target.setMystery(source.getMystery());
        target.setPatron(source.getPatron());
        target.setTraits(source.getTraits());
        target.setSpirit(source.getSpirit());
        target.setMount(source.getMount());

        // Copy boolean flags
        target.setTemplate(source.isTemplate());
        target.setCharacterFlag(source.isCharacterFlag());
        target.setCompanionFlag(source.isCompanionFlag());
        target.setUniqueMonster(source.isUniqueMonster());
        target.setMythic(source.isMythic());

        // Copy movement speeds
        target.setFly(source.getFly());
        target.setClimb(source.getClimb());
        target.setBurrow(source.getBurrow());
        target.setSwim(source.getSwim());
        target.setLand(source.getLand());
    }
}

