package ai.elthoria.contenttooling.csv;

import ai.elthoria.models.Spell;
import ai.elthoria.models.SpellLevel;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.spells.SpellSchool;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public class SpellTransformer {
    private final RPGClassResolver rpgClassResolver;

    public SpellTransformer(RPGClassResolver rpgClassResolver) {
        this.rpgClassResolver = Objects.requireNonNull(
                rpgClassResolver,
                "rpgClassResolver must not be null");
    }

    public Spell transformRow(String[] row) {
        Objects.requireNonNull(row, "row must not be null");
        if (row.length < 11) {
            throw new IllegalArgumentException("Spell row must contain at least 11 columns");
        }

        Set<SpellLevel> spellLevels = new LinkedHashSet<>();
        Spell.SpellBuilder builder = Spell.builder()
                .name(row[0])
                .school(SpellSchool.valueOf(row[1].toUpperCase()))
                .subschool(row[2])
                .descriptor(row[3])
                .castingTime(row[4])
                .range(row[5])
                .target(row[6])
                .duration(row[7])
                .savingThrow(row[8])
                .spellResistance(row[9])
                .description(row[10]);

        // Handle class levels from remaining columns
        for (int i = 11; i + 1 < row.length; i += 2) {
            if (row[i] != null && !row[i].isEmpty() && row[i + 1] != null && !row[i + 1].isEmpty()) {
                String className = row[i];
                int level = Integer.parseInt(row[i + 1]);

                RPGClass rpgClass = rpgClassResolver.resolve(className)
                    .orElseThrow(() -> new IllegalArgumentException("Class not found: " + className));

                SpellLevel spellLevel = SpellLevel.builder()
                    .rpgClass(rpgClass)
                    .level(level)
                    .build();

                spellLevels.add(spellLevel);
            }
        }

        return builder.spellLevels(spellLevels).build();
    }
}