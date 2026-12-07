# Data Populators

Flexible utilities for populating the database with test data.

## Overview

Data populators allow you to quickly set up test data for development and testing. Each populator is independently configurable and can be triggered via REST API or programmatically.

## Available Populators

### 1. RPGClassPopulator (`classes`)
Populates standard Pathfinder-style character classes.

**Classes Created:**
- Fighter (d10, Full BAB)
- Barbarian (d12, Full BAB)
- Paladin (d10, Full BAB)
- Ranger (d10, Full BAB)
- Rogue (d8, 3/4 BAB)
- Cleric (d8, 3/4 BAB)
- Druid (d8, 3/4 BAB)
- Monk (d8, 3/4 BAB)
- Bard (d8, 3/4 BAB)
- Wizard (d6, 1/2 BAB)
- Sorcerer (d6, 1/2 BAB)

**To Customize:**
Edit `RPGClassPopulator.java` → `getClassDefinitions()` method

### 2. RacePopulator (`races`)
Populates standard fantasy races.

**Races Created:**
- Human (versatile, no fixed bonuses)
- Elf (+2 DEX, +2 INT, -2 CON)
- Dwarf (+2 CON, +2 WIS, -2 CHA)
- Halfling (+2 DEX, +2 CHA, Small)
- Gnome (-2 STR, +2 CON, +2 CHA, Small)
- Half-Elf (versatile)
- Half-Orc (+2 STR)

**To Customize:**
Edit `RacePopulator.java` → `getRaceDefinitions()` method

### 3. CharacterPopulator (`characters`)
Populates test characters with various archetypes.

**Characters Created (15 total):**
- Tank Fighters (Thorgrim, Kragar)
- Skill Rogues (Sneaky Pete)
- Blaster/Controller Wizards (Gandorf, Elara)
- Healer/Battle Clerics (Sister Mary, Brother Thadeus)
- Ranger Archer (Alaara)
- Paladin Tank (Sir Galahad)
- Support Bard (Finnegan)
- Unarmed Monk (Li Wei)
- Shapeshifter Druid (Oakenheart)
- Sorcerer (Seraphina)
- Level 1 Test Characters (Bob, Alice)

**To Customize:**
Edit `CharacterPopulator.java` → `getCharacterDefinitions()` method

### 4. CampaignPopulator (`campaigns`)
Populates test campaigns.

**Campaigns Created:**
- Classic Fantasy
- Planar Adventures
- City of Shadows (urban intrigue)
- Untamed Wilds (wilderness survival)
- Gods and Legends (epic level)

**To Customize:**
Edit `CampaignPopulator.java` → `getCampaignDefinitions()` method

## Usage

### Via REST API

#### List Available Populators
```bash
curl http://localhost:8082/api/data-populator/list
```

#### Populate Specific Data
```bash
# Populate classes
curl -X POST http://localhost:8082/api/data-populator/populate/classes

# Populate races
curl -X POST http://localhost:8082/api/data-populator/populate/races

# Populate characters (requires classes and races first!)
curl -X POST http://localhost:8082/api/data-populator/populate/characters

# Populate campaigns
curl -X POST http://localhost:8082/api/data-populator/populate/campaigns
```

#### Populate Everything
```bash
# Populates in correct order: classes → races → campaigns → characters
curl -X POST http://localhost:8082/api/data-populator/populate-all
```

#### Populate Just Game Data
```bash
# Populates only classes and races (no test characters)
curl -X POST http://localhost:8082/api/data-populator/populate-game-data
```

#### Clear Data
```bash
# Clear specific populator
curl -X POST http://localhost:8082/api/data-populator/clear/characters

# Clear everything (WARNING: deletes all data!)
curl -X POST http://localhost:8082/api/data-populator/clear-all
```

### Via Java Code

```java
@Autowired
private DataPopulatorService populatorService;

// Populate everything
List<PopulationResult> results = populatorService.populateAll();

// Populate specific
PopulationResult result = populatorService.populate("classes");

// Check if populated
boolean isPopulated = populatorService.isPopulated("classes");

// Clear specific
populatorService.clear("characters");

// Clear all
populatorService.clearAll();
```

### Via Web UI

Navigate to: `http://localhost:8082/data-populator-ui.html`

The UI provides buttons to:
- View status of all populators
- Populate individual populators
- Populate all data
- Clear data

## How to Customize

### Adding a New Character

Edit `CharacterPopulator.java`:

```java
characters.add(new CharacterDefinition(
    "Your Character Name",
    "Description of the character",
    "Fighter",           // Class name (must exist in DB)
    "Dwarf",            // Race name (must exist in DB)
    10,                 // Level
    20, 14, 18, 10, 12, 8,  // STR, DEX, CON, INT, WIS, CHA
    Alignment.LAWFUL_GOOD
));
```

### Adding a New Class

Edit `RPGClassPopulator.java`:

```java
classes.add(new ClassDefinition(
    "Warlock",
    "Arcane caster with otherworldly patron",
    8,    // Hit die (d8)
    0.75, // BAB progression (0.5 = low, 0.75 = medium, 1.0 = full)
    2     // Skill points per level (+ INT modifier)
));
```

### Adding a New Race

Edit `RacePopulator.java`:

```java
races.add(new RaceDefinition(
    "Dragonborn",
    "Proud dragon-descended warriors",
    Size.MEDIUM,
    30,  // Base speed in feet
    2, 0, 0, 0, 0, 1  // STR, DEX, CON, INT, WIS, CHA bonuses
));
```

### Adding a New Campaign

Edit `CampaignPopulator.java`:

```java
campaigns.add(new CampaignDefinition(
    "Test Campaign - Your Campaign Name",
    "Description of your campaign"
));
```

## Execution Order

When running `populate-all`, populators execute in this order:

1. **Classes** - Must be first (characters reference classes)
2. **Races** - Must be second (characters reference races)
3. **Campaigns** - Can be any time
4. **Characters** - Must be last (depends on classes and races)

## Common Workflows

### Development Setup (Fresh Database)
```bash
# Start with clean slate
curl -X POST http://localhost:8082/api/data-populator/clear-all

# Populate everything
curl -X POST http://localhost:8082/api/data-populator/populate-all
```

### Production-Like Setup (No Test Data)
```bash
# Only populate game rules (classes and races)
curl -X POST http://localhost:8082/api/data-populator/populate-game-data
```

### Testing Specific Scenario
```bash
# Clear just characters
curl -X POST http://localhost:8082/api/data-populator/clear/characters

# Repopulate with your changes
curl -X POST http://localhost:8082/api/data-populator/populate/characters
```

### Add More Characters Without Clearing
```bash
# Edit CharacterPopulator.java to add new characters
# Then just repopulate - it will skip if already populated unless you clear first

# Clear characters
curl -X POST http://localhost:8082/api/data-populator/clear/characters

# Repopulate with new additions
curl -X POST http://localhost:8082/api/data-populator/populate/characters
```

## Tips

1. **Always populate classes and races before characters** - Characters reference these entities
2. **Use meaningful names** - Makes testing and debugging easier
3. **Vary the levels** - Create characters at different levels for various test scenarios
4. **Comment out unused definitions** - Keep your favorites, comment out the rest
5. **Use the UI** - Easier than curl commands for quick testing
6. **Check logs** - Populators log detailed information about what they create

## Creating Your Own Populator

1. Create a class extending `BaseDataPopulator`
2. Implement required methods
3. Register in `DataPopulatorService`

Example:

```java
@Component
@Transactional
public class MyCustomPopulator extends BaseDataPopulator {

    @Override
    public String getName() {
        return "My Custom Data";
    }

    @Override
    public String getDescription() {
        return "Populates custom data for my feature";
    }

    @Override
    public boolean isPopulated() {
        // Check if data exists
        return myRepository.count() > 0;
    }

    @Override
    public void clear() {
        // Clear your data
        myRepository.deleteAll();
    }

    @Override
    protected List<PopulatedEntity> doPopulate() {
        List<PopulatedEntity> entities = new ArrayList<>();

        // Create your entities
        MyEntity entity = new MyEntity();
        entity = persistEntity(entity);

        entities.add(createEntity(
            "MyEntity",
            entity.getId(),
            entity.getName(),
            "Description"
        ));

        return entities;
    }
}
```

Then register in `DataPopulatorService` constructor:

```java
populators.put("my-custom", myCustomPopulator);
```

## Troubleshooting

**Characters not created:**
- Make sure classes and races are populated first
- Check that class and race names in CharacterDefinition match exactly

**Duplicate key errors:**
- Clear existing data first: `curl -X POST http://localhost:8082/api/data-populator/clear-all`

**Changes not reflected:**
- Rebuild the project: `mvn clean package`
- Restart the application
- Clear and repopulate: clear specific populator, then populate again

**Foreign key errors:**
- Ensure proper order: classes → races → characters
- Use `populate-all` to ensure correct order
