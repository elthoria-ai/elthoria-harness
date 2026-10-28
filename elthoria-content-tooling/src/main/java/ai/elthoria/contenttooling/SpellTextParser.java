package ai.elthoria.contenttooling;

import ai.elthoria.models.ComponentType;
import ai.elthoria.models.dto.SpellComponentDTO;
import ai.elthoria.models.dto.SpellDTO;
import ai.elthoria.models.dto.SpellLevelDTO;
import ai.elthoria.models.spells.SpellSchool;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SpellTextParser {
    
    private static final Pattern SCHOOL_LEVEL_PATTERN = Pattern.compile("School ([^;]+); Level (.+)");
    private static final Pattern CASTING_TIME_PATTERN = Pattern.compile("Casting Time (.+)");
    private static final Pattern COMPONENTS_PATTERN = Pattern.compile("Components (.+)");
    private static final Pattern RANGE_PATTERN = Pattern.compile("Range (.+)");
    private static final Pattern AREA_PATTERN = Pattern.compile("Area (.+)");
    private static final Pattern EFFECT_PATTERN = Pattern.compile("Effect (.+)");
    private static final Pattern TARGET_PATTERN = Pattern.compile("Target (.+)");
    private static final Pattern DURATION_PATTERN = Pattern.compile("Duration (.+)");
    private static final Pattern SAVING_THROW_PATTERN = Pattern.compile("Saving Throw (.+)");
    private static final Pattern SPELL_RESISTANCE_PATTERN = Pattern.compile("Spell Resistance (.+)");

    // Map common component abbreviations to ComponentType enum values
    private static final Map<String, ComponentType> COMPONENT_MAP = new HashMap<String, ComponentType>() {{
        put("V", ComponentType.VERBAL);
        put("S", ComponentType.SOMATIC);
        put("M", ComponentType.MATERIAL);
        put("F", ComponentType.FOCUS);
        put("DF", ComponentType.DIVINE_FOCUS);
    }};

    public SpellDTO parseSpellText(String spellText) {
        String[] sections = spellText.split("\n\n");
        if (sections.length < 4) {
            throw new IllegalArgumentException("Invalid spell text format");
        }

        SpellDTO dto = new SpellDTO();

        // Parse name and school/level line
        String[] headerLines = sections[0].split("\n");
        dto.setName(headerLines[0].trim());

        // Parse school and level
        if (headerLines.length > 1) {
            Matcher schoolLevelMatcher = SCHOOL_LEVEL_PATTERN.matcher(headerLines[1]);
            if (schoolLevelMatcher.find()) {
                dto.setSchool(parseSchool(schoolLevelMatcher.group(1).trim()));
                dto.setLevels(parseSpellLevels(schoolLevelMatcher.group(2)));
            }
        }

        // Parse CASTING section
        String castingSection = findSection(sections, "CASTING");
        if (castingSection != null) {
            parseCastingSection(castingSection, dto);
        }

        // Parse EFFECT section
        String effectSection = findSection(sections, "EFFECT");
        if (effectSection != null) {
            parseEffectSection(effectSection, dto);
        }

        // Parse DESCRIPTION section
        String descriptionSection = findSection(sections, "DESCRIPTION");
        if (descriptionSection != null) {
            dto.setDescription(descriptionSection.replace("DESCRIPTION\n", "").trim());
        }

        return dto;
    }

    private SpellSchool parseSchool(String schoolStr) {
        try {
            return SpellSchool.valueOf(schoolStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return SpellSchool.UNIVERSAL; // Default fallback
        }
    }

    private Set<SpellLevelDTO> parseSpellLevels(String levelText) {
        Set<SpellLevelDTO> spellLevels = new HashSet<>();
        String[] levelParts = levelText.split(",");
        for (String part : levelParts) {
            String[] classLevel = part.trim().split("\\s+");
            if (classLevel.length >= 2) {
                String className = classLevel[0].trim();
                try {
                    int level = Integer.parseInt(classLevel[1]);
                    SpellLevelDTO sld = new SpellLevelDTO();
                    sld.setClassName(className);
                    sld.setLevel(level);
                    spellLevels.add(sld);
                } catch (NumberFormatException e) {
                    // Skip invalid level numbers
                }
            }
        }
        return spellLevels;
    }

    private void parseCastingSection(String castingSection, SpellDTO dto) {
        Matcher castingTimeMatcher = CASTING_TIME_PATTERN.matcher(castingSection);
        if (castingTimeMatcher.find()) {
            dto.setCastingTime(castingTimeMatcher.group(1).trim());
        }

        Matcher componentsMatcher = COMPONENTS_PATTERN.matcher(castingSection);
        if (componentsMatcher.find()) {
            dto.setComponents(parseComponents(componentsMatcher.group(1).trim()));
        }
    }

    private Set<SpellComponentDTO> parseComponents(String componentStr) {
        Set<SpellComponentDTO> components = new HashSet<>();
        String[] parts = componentStr.split(",");
        for (String part : parts) {
            part = part.trim();
            String[] details = part.split("\\s+", 2);
            String typeStr = details[0].toUpperCase();
            String componentDetails = details.length > 1 ? details[1].trim() : null;
            
            ComponentType type = COMPONENT_MAP.getOrDefault(typeStr, ComponentType.VERBAL);
            
            SpellComponentDTO scd = new SpellComponentDTO();
            scd.setType(type);
            scd.setDetails(componentDetails);
            scd.setConsumed(false);
            components.add(scd);
        }
        return components;
    }

    private void parseEffectSection(String effectSection, SpellDTO dto) {
        Matcher rangeMatcher = RANGE_PATTERN.matcher(effectSection);
        if (rangeMatcher.find()) {
            dto.setRange(rangeMatcher.group(1).trim());
        }

        Matcher areaMatcher = AREA_PATTERN.matcher(effectSection);
        if (areaMatcher.find()) {
            dto.setArea(areaMatcher.group(1).trim());
        }

        Matcher effectMatcher = EFFECT_PATTERN.matcher(effectSection);
        if (effectMatcher.find()) {
            dto.setEffect(effectMatcher.group(1).trim());
        }

        Matcher targetMatcher = TARGET_PATTERN.matcher(effectSection);
        if (targetMatcher.find()) {
            dto.setTarget(targetMatcher.group(1).trim());
        }

        Matcher durationMatcher = DURATION_PATTERN.matcher(effectSection);
        if (durationMatcher.find()) {
            dto.setDuration(durationMatcher.group(1).trim());
        }

        Matcher savingThrowMatcher = SAVING_THROW_PATTERN.matcher(effectSection);
        if (savingThrowMatcher.find()) {
            dto.setSavingThrow(savingThrowMatcher.group(1).trim());
        }

        Matcher spellResistanceMatcher = SPELL_RESISTANCE_PATTERN.matcher(effectSection);
        if (spellResistanceMatcher.find()) {
            dto.setSpellResistance(spellResistanceMatcher.group(1).trim());
        }
    }

    private String findSection(String[] sections, String sectionName) {
        for (String section : sections) {
            if (section.trim().startsWith(sectionName)) {
                return section.trim();
            }
        }
        return null;
    }
}
