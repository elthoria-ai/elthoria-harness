package ai.elthoria.datapopulator;

import ai.elthoria.models.Party;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.items.Inventory;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.PartyRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Populates test parties by grouping existing characters.
 * Depends on CharacterPopulator being run first.
 *
 * TWEAK THIS FILE TO:
 * - Create different party compositions
 * - Add shared resources
 * - Configure party goals
 */
@Component
@Transactional
public class PartyPopulator extends BaseDataPopulator {

    @Autowired
    private PartyRepository partyRepository;

    @Autowired
    private CharacterRepository characterRepository;

    @Override
    public String getName() {
        return "Parties";
    }

    @Override
    public String getDescription() {
        return "Populates test parties by grouping existing characters";
    }

    @Override
    public boolean isPopulated() {
        return partyRepository.count() >= getPartyDefinitions().size();
    }

    @Override
    public int getExistingCount() {
        return (int) partyRepository.count();
    }

    @Override
    public void clear() {
        logger.info("Clearing parties");
        partyRepository.deleteAll();
        entityManager.flush();
    }

    @Override
    protected List<PopulatedEntity> doPopulate() {
        List<PopulatedEntity> entities = new ArrayList<>();

        // Check if characters exist
        if (characterRepository.count() == 0) {
            logger.warn("No characters found. Please run CharacterPopulator first.");
            return entities;
        }

        for (PartyDefinition def : getPartyDefinitions()) {
            try {
                Party party = createParty(def);
                if (party != null) {
                    party = persistEntity(party);

                    entities.add(createEntity(
                        "Party",
                        party.getId(),
                        party.getName(),
                        String.format("%d members - %s",
                            party.getMembers().size(), def.goal)
                    ));

                    logger.info("Created party: {} ({} members)",
                        party.getName(), party.getMembers().size());
                }
            } catch (Exception e) {
                logger.error("Failed to create party: {}", def.name, e);
            }
        }

        return entities;
    }

    private Party createParty(PartyDefinition def) {
        // Find characters by name
        List<RPGCharacter> members = new ArrayList<>();
        for (String characterName : def.memberNames) {
            RPGCharacter character = characterRepository.findByName(characterName);
            if (character != null) {
                members.add(character);
            } else {
                logger.warn("Character not found for party {}: {}", def.name, characterName);
            }
        }

        if (members.isEmpty()) {
            logger.warn("No members found for party: {}", def.name);
            return null;
        }

        return Party.builder()
            .name(def.name)
            .goal(def.goal)
            .members(members)
            .resources(new ArrayList<>(def.resources))
            .sharedInventory(Inventory.builder().build())
            .build();
    }

    /**
     * ==========================================
     * TWEAK THIS METHOD TO ADD/MODIFY PARTIES
     * ==========================================
     */
    private List<PartyDefinition> getPartyDefinitions() {
        List<PartyDefinition> parties = new ArrayList<>();

        // =====================
        // CLASSIC ADVENTURING PARTY
        // =====================
        parties.add(new PartyDefinition(
            "The Heroes of Dawn",
            "Defeat the ancient evil and save the realm",
            List.of(
                "Thorgrim Ironheart",  // Fighter tank
                "Sneaky Pete",          // Rogue
                "Gandorf the Grey",     // Wizard
                "Sister Mary Benevolent" // Cleric healer
            ),
            List.of(
                "500 gold pieces",
                "Horses and wagon",
                "Camping supplies",
                "Map of the region"
            )
        ));

        // =====================
        // MARTIAL COMBAT PARTY
        // =====================
        parties.add(new PartyDefinition(
            "The Iron Company",
            "Serve as mercenaries and protectors",
            List.of(
                "Thorgrim Ironheart",   // Fighter tank
                "Kragar the Breaker",   // Barbarian damage
                "Sir Galahad",          // Paladin
                "Alaara Swiftarrow"     // Ranger archer
            ),
            List.of(
                "1000 gold pieces",
                "Mercenary contract",
                "War horses",
                "Siege equipment"
            )
        ));

        // =====================
        // SPELLCASTER PARTY
        // =====================
        parties.add(new PartyDefinition(
            "The Arcane Circle",
            "Research and preserve magical knowledge",
            List.of(
                "Gandorf the Grey",     // Wizard evocation
                "Elara Moonwhisper",    // Wizard illusion
                "Seraphina Flameheart", // Sorcerer
                "Oakenheart"            // Druid
            ),
            List.of(
                "Arcane library access",
                "Spell components (rare)",
                "Enchanted laboratory",
                "Research notes"
            )
        ));

        // =====================
        // STEALTH AND SUBTERFUGE PARTY
        // =====================
        parties.add(new PartyDefinition(
            "The Shadow Guild",
            "Gather information and acquire valuable items",
            List.of(
                "Sneaky Pete",          // Rogue
                "Finnegan Goldentongue", // Bard face
                "Li Wei",               // Monk
                "Elara Moonwhisper"     // Wizard illusion
            ),
            List.of(
                "Guild contacts",
                "Disguise kits",
                "Thieves' tools",
                "Safe house keys"
            )
        ));

        // =====================
        // HOLY WARRIORS PARTY
        // =====================
        parties.add(new PartyDefinition(
            "The Radiant Order",
            "Protect the innocent and smite evil",
            List.of(
                "Sir Galahad",          // Paladin
                "Sister Mary Benevolent", // Cleric healer
                "Brother Thadeus"       // Battle cleric
            ),
            List.of(
                "Temple blessing",
                "Holy relics",
                "Healing supplies",
                "Sacred texts"
            )
        ));

        // =====================
        // BEGINNER TEST PARTY
        // =====================
        parties.add(new PartyDefinition(
            "The Novices",
            "Learn the basics of adventuring",
            List.of(
                "Bob the Fighter",
                "Alice the Wizard"
            ),
            List.of(
                "50 gold pieces",
                "Basic supplies"
            )
        ));

        return parties;
    }

    /**
     * Inner class to define party properties
     */
    private static class PartyDefinition {
        final String name;
        final String goal;
        final List<String> memberNames;
        final List<String> resources;

        PartyDefinition(String name, String goal, List<String> memberNames, List<String> resources) {
            this.name = name;
            this.goal = goal;
            this.memberNames = memberNames;
            this.resources = resources;
        }
    }
}
