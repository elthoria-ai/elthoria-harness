package ai.elthoria.contenttooling.consumer;

import ai.elthoria.contenttooling.ArmorLoader;
import ai.elthoria.contenttooling.CategoryConverter;
import ai.elthoria.contenttooling.ContentSource;
import ai.elthoria.contenttooling.FeatLoader;
import ai.elthoria.contenttooling.MagicItemLoader;
import ai.elthoria.contenttooling.MonsterLoader;
import ai.elthoria.contenttooling.ParsedCategory;
import ai.elthoria.contenttooling.PathfinderParseUtils;
import ai.elthoria.contenttooling.SpellLoader;
import ai.elthoria.contenttooling.SpellTextParser;
import ai.elthoria.contenttooling.StringFieldSanitizer;
import ai.elthoria.contenttooling.WeaponLoader;
import ai.elthoria.contenttooling.csv.ArmorTransformer;
import ai.elthoria.contenttooling.csv.FeatTransformer;
import ai.elthoria.contenttooling.csv.NPCTransformer;
import ai.elthoria.contenttooling.csv.RPGClassResolver;
import ai.elthoria.contenttooling.csv.SpellTransformer;
import ai.elthoria.contenttooling.importvalidation.ContentItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ContentKey;
import ai.elthoria.contenttooling.importvalidation.ContentSnapshot;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.ImportAction;
import ai.elthoria.contenttooling.importvalidation.ImportBatch;
import ai.elthoria.contenttooling.importvalidation.ImportDecision;
import ai.elthoria.contenttooling.importvalidation.ImportItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ImportMode;
import ai.elthoria.contenttooling.importvalidation.ImportSummary;
import ai.elthoria.contenttooling.importvalidation.ImportValidationResult;
import ai.elthoria.contenttooling.importvalidation.ImportValidator;
import ai.elthoria.contenttooling.importvalidation.UsageReference;
import ai.elthoria.contenttooling.importvalidation.UsageSnapshot;
import ai.elthoria.contenttooling.table.WeightedEntry;
import ai.elthoria.contenttooling.table.WeightedTable;
import ai.elthoria.contenttooling.table.WeightedTableParser;
import ai.elthoria.contenttooling.table.WeightedTableRoller;
import ai.elthoria.contenttooling.usage.ContentUsageAction;
import ai.elthoria.contenttooling.usage.ContentUsageAnalysis;
import ai.elthoria.contenttooling.usage.ContentUsageAnalyzer;
import ai.elthoria.contenttooling.usage.ContentUsageKey;
import ai.elthoria.contenttooling.usage.ContentUsageKind;
import ai.elthoria.contenttooling.usage.ContentUsageQuery;
import ai.elthoria.contenttooling.usage.ContentUsageReference;
import ai.elthoria.contenttooling.usage.ContentUsageSnapshot;
import ai.elthoria.contenttooling.usage.UsageSubject;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.Spell;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentToolingExternalConsumerTest {

    private static final List<String> FORBIDDEN_ENTRY_PREFIXES = List.of(
            "ai/elthoria/repositories/",
            "ai/elthoria/controllers/",
            "ai/elthoria/application/",
            "ai/elthoria/datapopulator/",
            "org/springframework/",
            "org/hibernate/",
            "javax/persistence/",
            "jakarta/persistence/",
            "BOOT-INF/"
    );
    private static final Class<?>[] REQUIRED_PUBLIC_TYPES = {
            ContentSource.class,
            WeaponLoader.class,
            ArmorLoader.class,
            SpellLoader.class,
            MonsterLoader.class,
            MagicItemLoader.class,
            FeatLoader.class,
            PathfinderParseUtils.class,
            SpellTextParser.class,
            StringFieldSanitizer.class,
            CategoryConverter.class,
            ParsedCategory.class,
            NPCTransformer.class,
            FeatTransformer.class,
            ArmorTransformer.class,
            SpellTransformer.class,
            RPGClassResolver.class,
            WeightedEntry.class,
            WeightedTable.class,
            WeightedTableParser.class,
            WeightedTableRoller.class,
            ContentUsageAction.class,
            ContentUsageAnalysis.class,
            ContentUsageAnalyzer.class,
            ContentUsageKey.class,
            ContentUsageKind.class,
            ContentUsageQuery.class,
            ContentUsageReference.class,
            ContentUsageSnapshot.class,
            UsageSubject.class,
            ContentItemSnapshot.class,
            ContentKey.class,
            ContentSnapshot.class,
            ContentType.class,
            ImportAction.class,
            ImportBatch.class,
            ImportDecision.class,
            ImportItemSnapshot.class,
            ImportMode.class,
            ImportSummary.class,
            ImportValidationResult.class,
            ImportValidator.class,
            UsageReference.class,
            UsageSnapshot.class
    };
    private static final List<String> REQUIRED_DATASETS = List.of(
            "weapons.csv",
            "armor_and_shields.csv",
            "Feats - Updated 19Jan2020.csv",
            "magic_items_full - Updated 19Jan2020.csv",
            "spell_full - Updated 31Mar2020.csv",
            "monster_stat_blocks_full - Updated 19Jan2020.csv"
    );

    @Test
    void externalConsumerResolvesSpellClassesThroughThePublicPort() {
        RPGClass wizard = RPGClass.builder().id(1L).name("Wizard").build();
        RPGClassResolver resolver = className -> "Wizard".equals(className)
                ? Optional.of(wizard)
                : Optional.empty();

        Spell spell = new SpellTransformer(resolver).transformRow(new String[] {
                "Shield", "abjuration", "", "", "", "", "", "", "", "", "",
                "Wizard", "1"
        });

        assertEquals("Shield", spell.getName());
        assertEquals(1, spell.getSpellLevels().size());
        assertEquals("Wizard", spell.getSpellLevels().iterator().next().getRpgClass().getName());
    }

    @Test
    void externalConsumerLoadsInMemoryContentThroughThePublicSource() throws IOException {
        String csv = String.join("\n",
                "category,Armor,cost,Armor_Shield_Bonus,Max_Dex_Bonus,Armor_Check_Penalty,"
                        + "Arcane_Spell_Failure,Speed_30ft,Speed_20ft,Weight,Source",
                "LIGHT_ARMORS,Leather,10 gp,+2,+6,0,10%,30,20,15,Core");

        ContentSource source = ContentSource.fromReader(new StringReader(csv));

        assertEquals("Leather", new ArmorLoader(source).load().get(0).getName());
    }

    @Test
    void externalConsumerParsesAndRollsAWeightedTableDeterministically() {
        WeightedTable<String> table = new WeightedTableParser().parseCsv(String.join("\n",
                "weight,value",
                "1,first",
                "9,second"));
        Random upperBound = new Random() {
            @Override
            public long nextLong(long bound) {
                return bound - 1;
            }
        };

        int selectedIndex = new WeightedTableRoller()
                .selectIndex(table, upperBound)
                .orElseThrow();

        assertEquals(1, selectedIndex);
        assertEquals("second", table.entries().get(selectedIndex).value());
    }

    @Test
    void externalConsumerAnalyzesImmutableUsageSnapshots() {
        UsageSubject character = new UsageSubject(3L, "Aria", 4, "Fighter");
        ContentUsageSnapshot snapshot = ContentUsageSnapshot.of(List.of(
                ContentUsageReference.of(ContentUsageKind.WEAPON, 42L, character),
                ContentUsageReference.of(ContentUsageKind.ITEM, 42L, character)));

        ContentUsageAnalysis analysis = new ContentUsageAnalyzer().analyze(
                snapshot,
                ContentUsageQuery.of(ContentUsageKind.ITEM, 42L, "Longsword"));

        assertTrue(analysis.inUse());
        assertEquals(1, analysis.dependencyCount());
        assertEquals(ContentUsageAction.ARCHIVE, analysis.recommendedAction());
        assertEquals(List.of(character), analysis.dependents());
    }

    @Test
    void externalConsumerValidatesAnImportWithoutSpringOrPersistence() {
        ContentSnapshot content = new ContentSnapshot(Map.of(
                ContentType.FEATS.wireType(),
                List.of(new ContentItemSnapshot(ContentType.FEATS, 7L, "Power Attack"))));
        ImportBatch batch = new ImportBatch(
                ImportMode.UPDATE,
                List.of(new ImportItemSnapshot(ContentType.FEATS, null, "  POWER   ATTACK ")));

        ImportValidationResult result = new ImportValidator().validate(
                batch,
                content,
                new UsageSnapshot(Map.of()));

        assertTrue(result.canProceed());
        assertEquals(1, result.items().size());
        assertEquals(7L, result.items().get(0).existingId());
        assertEquals(ImportAction.UPDATE, result.items().get(0).action());
    }

    @Test
    void packagedJarContainsPublicContentToolsAndRejectsHostContent() throws IOException {
        String configuredJarPath = System.getProperty("content.tooling.jar.path");
        assertNotNull(configuredJarPath, "Maven must pass the packaged content-tooling JAR path");
        Path jarPath = Path.of(configuredJarPath);
        assertTrue(Files.isRegularFile(jarPath),
                "Expected packaged content-tooling JAR at " + jarPath.toAbsolutePath());

        try (JarFile jarFile = new JarFile(jarPath.toFile())) {
            Set<String> entries = jarFile.stream()
                    .map(JarEntry::getName)
                    .collect(Collectors.toSet());

            for (Class<?> requiredType : REQUIRED_PUBLIC_TYPES) {
                assertTrue(entries.contains(classEntry(requiredType)),
                        "Missing packaged production class " + requiredType.getName());
            }
            for (String dataset : REQUIRED_DATASETS) {
                assertTrue(entries.contains(dataset), "Missing packaged dataset " + dataset);
            }

            List<String> forbiddenEntries = entries.stream()
                    .filter(entry -> FORBIDDEN_ENTRY_PREFIXES.stream().anyMatch(entry::startsWith))
                    .sorted()
                    .toList();
            assertTrue(forbiddenEntries.isEmpty(),
                    "Packaged content-tooling JAR contains forbidden host/framework entries: "
                            + forbiddenEntries);
        }
    }

    private static String classEntry(Class<?> type) {
        return type.getName().replace('.', '/') + ".class";
    }
}
