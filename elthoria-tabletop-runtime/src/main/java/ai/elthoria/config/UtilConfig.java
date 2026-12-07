package ai.elthoria.config;

import ai.elthoria.character.verification.CharacterStateCalculator;
import ai.elthoria.character.verification.CharacterVerificationCalculator;
import ai.elthoria.contenttooling.ArmorLoader;
import ai.elthoria.contenttooling.ContentSource;
import ai.elthoria.contenttooling.FeatLoader;
import ai.elthoria.contenttooling.MagicItemLoader;
import ai.elthoria.contenttooling.MonsterLoader;
import ai.elthoria.contenttooling.PathfinderParseUtils;
import ai.elthoria.contenttooling.SpellLoader;
import ai.elthoria.contenttooling.SpellTextParser;
import ai.elthoria.contenttooling.StringFieldSanitizer;
import ai.elthoria.contenttooling.WeaponLoader;
import ai.elthoria.contenttooling.importvalidation.ImportValidator;
import ai.elthoria.contenttooling.table.WeightedTableParser;
import ai.elthoria.contenttooling.table.WeightedTableRoller;
import ai.elthoria.contenttooling.usage.ContentUsageAnalyzer;
import ai.elthoria.util.CharacterImporter;
import ai.elthoria.util.NPCParser;
import ai.elthoria.util.StatBlockFormatter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.random.RandomGenerator;

@Configuration
public class UtilConfig {

    @Bean
    public CharacterImporter characterImporter() {
        return new CharacterImporter();
    }

    @Bean
    @Primary
    public NPCParser npcParser() {
        return new NPCParser();
    }

    @Bean
    public StatBlockFormatter statBlockFormatter() {
        return new StatBlockFormatter();
    }

    @Bean
    public CharacterStateCalculator characterStateCalculator() {
        return new CharacterStateCalculator();
    }

    @Bean
    public CharacterVerificationCalculator characterVerificationCalculator() {
        return new CharacterVerificationCalculator();
    }

    @Bean
    public PathfinderParseUtils pathfinderParseUtils() {
        return new PathfinderParseUtils();
    }

    @Bean
    public StringFieldSanitizer stringFieldSanitizer() {
        return new StringFieldSanitizer();
    }

    @Bean
    public SpellTextParser spellTextParser() {
        return new SpellTextParser();
    }

    @Bean
    public WeightedTableParser weightedTableParser() {
        return new WeightedTableParser();
    }

    @Bean
    public WeightedTableRoller weightedTableRoller() {
        return new WeightedTableRoller();
    }

    @Bean
    public ContentUsageAnalyzer contentUsageAnalyzer() {
        return new ContentUsageAnalyzer();
    }

    @Bean
    public ImportValidator importValidator() {
        return new ImportValidator();
    }

    @Bean
    public RandomGenerator tableRollerRandomGenerator() {
        return new Random();
    }

    @Bean
    public WeaponLoader weaponLoader(ResourceLoader resourceLoader) {
        return new WeaponLoader(classpathSource(resourceLoader, "classpath:weapons.csv"));
    }

    @Bean
    public ArmorLoader armorLoader(ResourceLoader resourceLoader) {
        return new ArmorLoader(classpathSource(resourceLoader, "classpath:armor_and_shields.csv"));
    }

    @Bean
    public SpellLoader spellLoader(ResourceLoader resourceLoader, PathfinderParseUtils parseUtils) {
        return new SpellLoader(
                classpathSource(resourceLoader, "classpath:spell_full - Updated 31Mar2020.csv"),
                parseUtils
        );
    }

    @Bean
    public MonsterLoader monsterLoader(
            ResourceLoader resourceLoader,
            PathfinderParseUtils parseUtils,
            StringFieldSanitizer sanitizer
    ) {
        return new MonsterLoader(
                classpathSource(resourceLoader, "classpath:monster_stat_blocks_full - Updated 19Jan2020.csv"),
                parseUtils,
                sanitizer
        );
    }

    @Bean
    public MagicItemLoader magicItemLoader(ResourceLoader resourceLoader, PathfinderParseUtils parseUtils) {
        return new MagicItemLoader(
                classpathSource(resourceLoader, "classpath:magic_items_full - Updated 19Jan2020.csv"),
                parseUtils
        );
    }

    @Bean
    public FeatLoader featLoader(ResourceLoader resourceLoader) {
        return new FeatLoader(
                classpathSource(resourceLoader, "classpath:Feats - Updated 19Jan2020.csv")
        );
    }

    private static ContentSource classpathSource(ResourceLoader resourceLoader, String location) {
        Resource resource = resourceLoader.getResource(location);
        return new ContentSource() {
            @Override
            public Reader openReader() throws IOException {
                return new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8);
            }

            @Override
            public String description() {
                return resource.getDescription();
            }
        };
    }
}
