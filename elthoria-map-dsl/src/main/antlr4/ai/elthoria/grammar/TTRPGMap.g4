grammar TTRPGMap;

// =============================================================================
// TTRPG Map Grammar (Enhanced with Complete Entity Stat System)
// =============================================================================
// This grammar defines a format for representing TTRPG maps with comprehensive
// entity stat blocks, encounter balancing, and party configuration.
//
// -----------------------------------------------------------------------------
// Comprehensive Cell Symbol Legend
// -----------------------------------------------------------------------------
/*
 === Grid Core Elements ===
 // '.' : Floor (Default walkable space)
 // '#' : Wall (Default impassable structure)
 // '~' : Water (Basic water terrain/liquid)
 // '^' : Rubble (Difficult terrain, obstacle)
 // '+' : Door (Standard passage marker)
 // '/' : Secret Door (Hidden passage marker)
 // 'T' : Trap (Reserved exclusively for traps)
 // 'P' : Puzzle (Reserved exclusively for puzzles)
 // 'L' : Loot (Reserved exclusively for treasure containers)
 // 'O' : Portal (Magical passage marker)
 // '>' : Stair Down (Stairs going down)
 // '<' : Stair Up (Stairs going up)
 // 'F' : Furniture/Obstacle (Primary tile)
 // 'f' : Secondary Furniture (Part of multi-tile furniture)

 === Entity Placement Symbols ===
 // Entities are now placed using the ## ENTITIES section with stat references
 // Legacy single-character symbols (G, D, U, etc.) are deprecated
 // Use entity IDs like E1, E2, goblin_1, etc. in the ENTITIES section

 === NPC Types ===
 // 'N' : Neutral NPC (General non-combat NPCs)
 // '$' : Merchant (Shopkeeper, trader)
 // '!' : Quest Giver (Mission or quest provider)
 // '@' : Guide (Information provider, mentor)
 // '%' : Artisan (Craftsman, blacksmith, etc.)
 // '&' : Ally (Potential companion or helper)
 // '*' : Noble (Aristocrat, official, ruler)
 // '?' : Mysterious Stranger (Unknown motives)

 === Quest Markers ===
 // '◆' : Quest Start Location
 // '◇' : Quest Objective Location
 // '★' : Quest Completion Location
 // '☆' : Optional Quest Location
 // '▲' : Story Point of Interest
 // '▼' : Story Decision Point

 === Magical Features ===
 // '=' : Arcane Rune (Magical inscription)
 // '"' : Sacred Shrine (Holy or blessed site)
 // '`' : Corrupted Area (Unholy or cursed site)
 // '{' : Magic Circle (Summoning or protection)
 // '}' : Planar Gate (Gateway to other realms)
 // ':' : Ley Line (Magical energy current)

 === Natural Features ===
 // ',' : Vegetation (Plants, grass, bushes)
 // ';' : Rock (Stone formations, stalagmites)
 // '|' : Chasm (Pit, ravine, cliff edge)
 // '_' : Bridge (Crossing over gap or water)
 // '\' : Slope (Gradual elevation change)
 // '[' : Alcove (Small recess in wall)
 // ']' : Pillar (Column supporting ceiling)
 // '-' : Ledge (Narrow pathway on height)

 === Resource Nodes ===
 // '1' : Metal Ore (Mining resource)
 // '2' : Herbs (Potion ingredients)
 // '3' : Gems (Precious stones)
 // '4' : Wood (Crafting material)
 // '5' : Water Source (Fresh water, well)
 // '6' : Magic Crystal (Arcane resource)
 // '7' : Fossil (Ancient remains)
 // '8' : Food Source (Mushrooms, fruit)
 // '9' : Enchanted Material (Special crafting)

 === Terrain Types ===
 // 'm' : Marble Floor
 // 'c' : Carpet
 // 'g' : Grass
 // 'w' : Deep Water (Distinct from regular Water ~)
 // 'v' : Lava (Avoiding 'L' conflict)
 // 'i' : Ice
 // 's' : Sand
 // 'd' : Mud
 // 'n' : Snow / Crystal Formation

 === Marker Types (For GM Notes) ===
 // 'R' : Room Note (Room-specific information)
 // 'J' : Danger Zone (Area of hazard)
 // 'K' : Key Item (Important object location)
 // 'S' : Secret Info (Hidden information)
 // 'I' : Entrance Marker (Entry point)
 // 'O' : Exit Marker (Exit point)
 // 'x' : Custom Marker (User-defined)

 === Meta Status Indicators ===
 // 'h' : Hidden Feature (Not immediately visible)
 // 'l' : Locked (Requires key or skill)
 // 't' : Trapped (Has attached trap mechanism)
 // 'r' : Required (Plot-critical element)
 // 'o' : Optional (Side content)
 // 'a' : Alarmed (Triggers alert when activated)
 // 'b' : Blocked (Temporarily inaccessible)
 // 'u' : Underwater (Submerged feature)
*/
// =============================================================================

// === Parser Rules ===

// Top-level rule: A map consists of one or more sections
dungeon
    : section+
    ;

// Defines the possible section types within a map file
section
    : header              // Map metadata
    | gridDef             // Grid dimensions or properties
    | grid                // The main character-based grid layout
    | party               // Party configuration for encounter balancing (NEW)
    | entityStats         // Entity stat block definitions (NEW)
    | entities            // Entity placement with stat references (ENHANCED)
    | encounters          // Encounter group definitions (NEW)
    | traps               // Trap definitions
    | puzzles             // Puzzle or secret definitions
    | loot                // Loot container definitions
    | npcs                // NPC definitions (non-combat)
    | obstacles           // Obstacle definitions
    | rooms               // Logical room area definitions
    | passages            // Passage (door, corridor) definitions
    | markers             // User-placed marker definitions
    | terrain             // Terrain type definitions
    | terrainMap          // Mapping coordinates to terrain types
    | biome               // Biome definition
    | roomTemplate        // Room template definitions
    | resourceNodes       // Resource node definitions
    | magicalFeatures     // Magical feature definitions
    | naturalFeatures     // Natural feature definitions
    | metaStatus          // Status indicators for features
    | quests              // Quest definitions
    | questObjectives     // Quest objective definitions
    | story               // Story context and narrative
    | storyElements       // Story element definitions
    | legends             // User-defined legend or notes
    | line                // Fallback for generic lines
    ;

// --- Core Map Sections ---

// ## HEADER: Contains metadata lines
header : HEADER_SECTION NEWLINE headerLine* ;
headerLine : TEXT NEWLINE ;

// ## GRID_DEFINITION: Contains grid property lines
gridDef : GRID_DEF_SECTION NEWLINE gridDefLine* ;
gridDefLine : TEXT NEWLINE ;

// ## GRID: Contains the map grid, one row per line
grid : GRID_SECTION NEWLINE gridLine* ;
gridLine : TEXT NEWLINE ;

// --- Party Configuration (NEW) ---

// ## PARTY: Defines the player party for encounter balancing
party : PARTY_SECTION NEWLINE partyLine ;
partyLine : TEXT NEWLINE ;
partyProps : (partyProp (COMMA partyProp)*) ;
partyProp : DIFFICULTY_LITERAL difficulty
          | POSITION_LITERAL position
          | REST_STATUS_LITERAL restStatus ;
difficulty : EASY | MEDIUM | HARD | DEADLY ;
restStatus : FRESH | SHORT_REST | LONG_REST | EXHAUSTED ;

// --- Entity Stat Blocks (NEW) ---

// ## ENTITY_STATS: Defines complete stat blocks for entities
entityStats : ENTITY_STATS_SECTION NEWLINE entityStatLine* ;
entityStatLine : entityStatId COLON entityStatDef NEWLINE ;
entityStatId : ID ;

// Main entity stat definition with all core fields
entityStatDef : entityName
                cr=challengeRating
                hp=hitPoints
                ac=armorClass
                size=creatureSize
                type=creatureType
                alignment=creatureAlignment
                entityStatProps? ;

// Core stat block components
entityName : STRING ;
challengeRating : CR_LITERAL crValue ;
crValue : NUMBER | FRACTION ;
hitPoints : HP_LITERAL NUMBER ;
armorClass : AC_LITERAL NUMBER ;
creatureSize : SIZE_LITERAL sizeValue ;
sizeValue : TINY | SMALL | MEDIUM | LARGE | HUGE | GARGANTUAN ;
creatureType : TYPE_LITERAL typeValue ;
typeValue : HUMANOID | BEAST | UNDEAD | DRAGON | ELEMENTAL
          | CONSTRUCT | ABERRATION | MONSTROSITY | FEY
          | FIEND | CELESTIAL | PLANT | OOZE | GIANT ;
creatureAlignment : ALIGNMENT_LITERAL alignmentValue ;
alignmentValue : LG | NG | CG | LN | N | CN | LE | NE | CE | ANY ;

// Extended properties
entityStatProps : (entityStatProp (COMMA entityStatProp)*) ;
entityStatProp : abilityScores
               | saves
               | speed
               | hitDice
               | skills
               | senses
               | languages
               | immunities
               | resistances
               | vulnerabilities
               | traits
               | actions
               | reactions
               | legendaryActions
               | bonuses
               | initiative ;

// Ability scores
abilityScores : ABILITIES_LITERAL LBRACK abilityList RBRACK ;
abilityList : ability (COMMA ability)* ;
ability : abilityName EQUALS NUMBER ;
abilityName : STR | DEX | CON | INT | WIS | CHA ;

// Saving throws
saves : SAVES_LITERAL LBRACK saveList RBRACK ;
saveList : save (COMMA save)* ;
save : saveType PLUS NUMBER ;
saveType : FORT | REF | WILL ;

// Speed
speed : SPEED_LITERAL speedList ;
speedList : speedEntry (COMMA speedEntry)* ;
speedEntry : NUMBER speedType? ;
speedType : FT | FLY | SWIM | BURROW | CLIMB ;

// Hit dice
hitDice : HD_LITERAL hdList ;
hdList : hdEntry (COMMA hdEntry)* ;
hdEntry : NUMBER D NUMBER (PLUS NUMBER | MINUS NUMBER)? ;

// Skills
skills : SKILLS_LITERAL LBRACK skillList RBRACK ;
skillList : skillEntry (COMMA skillEntry)* ;
skillEntry : STRING PLUS NUMBER ;

// Senses
senses : SENSES_LITERAL STRING ;

// Languages
languages : LANGUAGES_LITERAL LBRACK langList RBRACK ;
langList : STRING (COMMA STRING)* ;

// Damage immunities/resistances/vulnerabilities
immunities : IMMUNE_LITERAL LBRACK damageTypeList RBRACK ;
resistances : RESIST_LITERAL LBRACK damageTypeList RBRACK ;
vulnerabilities : VULNERABLE_LITERAL LBRACK damageTypeList RBRACK ;
damageTypeList : damageType (COMMA damageType)* ;
damageType : SLASHING | PIERCING | BLUDGEONING | FIRE | COLD
           | LIGHTNING | THUNDER | POISON | ACID | PSYCHIC
           | NECROTIC | RADIANT | FORCE ;

// Special traits
traits : TRAITS_LITERAL LBRACK traitList RBRACK ;
traitList : STRING (COMMA STRING)* ;

// Actions
actions : ACTIONS_LITERAL LBRACK actionList RBRACK ;
actionList : STRING (COMMA STRING)* ;

// Reactions
reactions : REACTIONS_LITERAL LBRACK reactionList RBRACK ;
reactionList : STRING (COMMA STRING)* ;

// Legendary actions
legendaryActions : LEGENDARY_LITERAL NUMBER ;

// Bonus applications
bonuses : BONUSES_LITERAL LBRACK bonusList RBRACK ;
bonusList : bonusEntry (COMMA bonusEntry)* ;
bonusEntry : bonusType EQUALS NUMBER ;
bonusType : ATTACK | DAMAGE | INITIATIVE | NATURAL_ARMOR ;

// Initiative roll
initiative : INIT_LITERAL NUMBER ;

// --- Entity Placement (ENHANCED) ---

// ## ENTITIES: Places entities on the map with stat references
entities : ENTITIES_SECTION NEWLINE entityLine* ;
entityLine : entityPlacementSimple | entityPlacementDetailed ;

// Simple placement (backward compatible)
entityPlacementSimple : entityId COLON position NEWLINE ;

// Detailed placement with stat reference
entityPlacementDetailed : entityId COLON position entityRef entityInstanceProps? NEWLINE ;
entityId : ID ;
position : NUM COMMA NUM ;
entityRef : STAT_LITERAL entityStatId    // Reference to ENTITY_STATS
          | CR_LITERAL crValue           // Quick CR-only placement
          | NPC_LITERAL NUMBER ;         // Reference to database NPC by ID

// Instance-specific properties
entityInstanceProps : (entityInstanceProp (COMMA entityInstanceProp)*) ;
entityInstanceProp : NAME_LITERAL STRING
                   | HP_LITERAL NUMBER
                   | MAX_HP_LITERAL NUMBER
                   | STATUS_LITERAL entityStatus
                   | FACTION_LITERAL STRING
                   | ATTITUDE_LITERAL attitude
                   | propName EQUALS propValue ;

entityStatus : HEALTHY | WOUNDED | BLOODIED | UNCONSCIOUS | DEAD ;
attitude : HOSTILE | UNFRIENDLY | NEUTRAL | FRIENDLY | HELPFUL ;

// --- Encounter Groups (NEW) ---

// ## ENCOUNTERS: Groups entities into balanced encounters
encounters : ENCOUNTERS_SECTION NEWLINE encounterLine* ;
encounterLine : encounterId COLON encounterDef NEWLINE ;
encounterId : ID ;
encounterDef : encounterName ENTITIES_LITERAL LBRACK entityIdList RBRACK encounterProps? ;
encounterName : STRING ;
entityIdList : entityId (COMMA entityId)* ;
encounterProps : (encounterProp (COMMA encounterProp)*) ;
encounterProp : TRIGGER_LITERAL triggerType
               | XP_OVERRIDE_LITERAL NUMBER
               | TREASURE_LITERAL STRING ;
triggerType : PROXIMITY | TIME | EVENT | ALWAYS ;

// --- Traditional Map Elements ---

// ## TRAPS: Contains trap definitions
traps : TRAPS_SECTION NEWLINE trapLine* ;
trapLine : TEXT NEWLINE ;

// ## PUZZLES: Contains puzzle/secret definitions
puzzles : PUZZLES_SECTION NEWLINE puzzleLine* ;
puzzleLine : TEXT NEWLINE ;

// ## LOOT: Contains loot definitions
loot : LOOT_SECTION NEWLINE lootLine* ;
lootLine : TEXT NEWLINE ;

// ## NPCS: Contains non-combatant character definitions
npcs : NPCS_SECTION NEWLINE npcLine* ;
npcLine : TEXT NEWLINE ;

// ## OBSTACLES: Contains obstacle definitions
obstacles : OBSTACLES_SECTION NEWLINE obstacleLine* ;
obstacleLine : TEXT NEWLINE ;

// ## ROOMS: Contains logical room definitions
rooms : ROOMS_SECTION NEWLINE roomLine* ;
roomLine : TEXT NEWLINE ;

// ## PASSAGES: Contains passage definitions
passages : PASSAGES_SECTION NEWLINE passageLine* ;
passageLine : TEXT NEWLINE ;

// ## MARKERS: Contains user marker definitions
markers : MARKERS_SECTION NEWLINE line* ;

// --- Terrain System ---

// ## TERRAIN_TYPES: Defines different terrain types
terrain : TERRAIN_TYPES_SECTION NEWLINE terrainLine* ;
terrainLine : TERRAINID COLON terrainDef NEWLINE ;
terrainDef : symbol name walkable transparent terrainProps? ;
symbol : CHAR ;
name : STRING ;
walkable : WALKABLE_LITERAL BOOL ;
transparent : TRANSPARENT_LITERAL BOOL ;
terrainProps : (terrainProp (COMMA terrainProp)*) ;
terrainProp : propName EQUALS propValue ;

// ## TERRAIN_MAP: Maps grid coordinates to terrain types
terrainMap : TERRAIN_MAP_SECTION NEWLINE terrainMapLine* ;
terrainMapLine : position COLON TERRAINID NEWLINE ;

// ## BIOME: Defines the map's biome
biome : BIOME_SECTION NEWLINE biomeLine* ;
biomeLine : biomeType biomeProps? NEWLINE ;
biomeType : TYPE_LITERAL STRING ;
biomeProps : (biomeProp (COMMA biomeProp)*) ;
biomeProp : propName EQUALS propValue ;

// --- Templates and Features ---

// ## ROOM_TEMPLATES: Defines reusable room templates
roomTemplate : ROOM_TEMPLATES_SECTION NEWLINE roomTemplateLine* ;
roomTemplateLine : TEMPLATEID COLON templateName templateProps NEWLINE ;
templateName : STRING ;
templateProps : (templateProp (COMMA templateProp)*) ;
templateProp : propName EQUALS propValue ;

// ## RESOURCE_NODES: Defines harvestable resources
resourceNodes : RESOURCE_NODES_SECTION NEWLINE resourceLine* ;
resourceLine : TEXT NEWLINE ;

// ## MAGICAL_FEATURES: Defines magical elements
magicalFeatures : MAGICAL_FEATURES_SECTION NEWLINE magicalFeatureLine* ;
magicalFeatureLine : TEXT NEWLINE ;

// ## NATURAL_FEATURES: Defines natural terrain features
naturalFeatures : NATURAL_FEATURES_SECTION NEWLINE naturalFeatureLine* ;
naturalFeatureLine : TEXT NEWLINE ;

// ## META_STATUS: Defines status indicators
metaStatus : META_STATUS_SECTION NEWLINE metaStatusLine* ;
metaStatusLine : TEXT NEWLINE ;

// --- Quest and Story System ---

// ## QUESTS: Defines quests
quests : QUESTS_SECTION NEWLINE questLine* ;
questLine : TEXT NEWLINE ;

// ## QUEST_OBJECTIVES: Defines quest objectives
questObjectives : QUEST_OBJECTIVES_SECTION NEWLINE questObjectiveLine* ;
questObjectiveLine : TEXT NEWLINE ;

// ## STORY: Contains narrative context
story : STORY_SECTION NEWLINE storyLine* ;
storyLine : TEXT NEWLINE ;

// ## STORY_ELEMENTS: Defines story elements
storyElements : STORY_ELEMENTS_SECTION NEWLINE storyElementLine* ;
storyElementLine : TEXT NEWLINE ;

// ## LEGENDS: Contains free-form legend text
legends : LEGENDS_SECTION NEWLINE line* ;

// Generic line rule
line : TEXT NEWLINE ;

// Common property definitions
propName : EFFECT | COLOR | MOVEMENT_COST | LIQUID | CATEGORY | ID ;
propValue : STRING | NUMBER | BOOL ;

// === Lexer Rules ===

// Section headers (must come before TEXT)
HEADER_SECTION : '## HEADER' ;
GRID_DEF_SECTION : '## GRID_DEFINITION' ;
GRID_SECTION : '## GRID' ;
PARTY_SECTION : '## PARTY' ;
ENTITY_STATS_SECTION : '## ENTITY_STATS' ;
ENTITIES_SECTION : '## ENTITIES' ;
ENCOUNTERS_SECTION : '## ENCOUNTERS' ;
TRAPS_SECTION : '## TRAPS' ;
PUZZLES_SECTION : '## PUZZLES' ;
LOOT_SECTION : '## LOOT' ;
NPCS_SECTION : '## NPCS' ;
OBSTACLES_SECTION : '## OBSTACLES' ;
ROOMS_SECTION : '## ROOMS' ;
PASSAGES_SECTION : '## PASSAGES' ;
MARKERS_SECTION : '## MARKERS' ;
TERRAIN_TYPES_SECTION : '## TERRAIN_TYPES' ;
TERRAIN_MAP_SECTION : '## TERRAIN_MAP' ;
BIOME_SECTION : '## BIOME' ;
ROOM_TEMPLATES_SECTION : '## ROOM_TEMPLATES' ;
RESOURCE_NODES_SECTION : '## RESOURCE_NODES' ;
MAGICAL_FEATURES_SECTION : '## MAGICAL_FEATURES' ;
NATURAL_FEATURES_SECTION : '## NATURAL_FEATURES' ;
META_STATUS_SECTION : '## META_STATUS' ;
QUESTS_SECTION : '## QUESTS' ;
QUEST_OBJECTIVES_SECTION : '## QUEST_OBJECTIVES' ;
STORY_SECTION : '## STORY' ;
STORY_ELEMENTS_SECTION : '## STORY_ELEMENTS' ;
LEGENDS_SECTION : '## LEGENDS' ;

// Keywords and literals (must come before TEXT)
SIZE_LITERAL : 'size=' ;
LEVEL_LITERAL : 'level=' ;
POSITION_LITERAL : 'position=' ;
REST_STATUS_LITERAL : 'rest_status=' ;
DIFFICULTY_LITERAL : 'difficulty=' ;
CR_LITERAL : 'cr=' ;
HP_LITERAL : 'hp=' ;
AC_LITERAL : 'ac=' ;
TYPE_LITERAL : 'type=' ;
ALIGNMENT_LITERAL : 'alignment=' ;
WALKABLE_LITERAL : 'walkable=' ;
TRANSPARENT_LITERAL : 'transparent=' ;
ABILITIES_LITERAL : 'abilities=' ;
SAVES_LITERAL : 'saves=' ;
SPEED_LITERAL : 'speed=' ;
HD_LITERAL : 'hd=' ;
SKILLS_LITERAL : 'skills=' ;
SENSES_LITERAL : 'senses=' ;
LANGUAGES_LITERAL : 'languages=' ;
IMMUNE_LITERAL : 'immune=' ;
RESIST_LITERAL : 'resist=' ;
VULNERABLE_LITERAL : 'vulnerable=' ;
TRAITS_LITERAL : 'traits=' ;
ACTIONS_LITERAL : 'actions=' ;
REACTIONS_LITERAL : 'reactions=' ;
LEGENDARY_LITERAL : 'legendary=' ;
BONUSES_LITERAL : 'bonuses=' ;
INIT_LITERAL : 'init=' ;
STAT_LITERAL : 'stat=' ;
NPC_LITERAL : 'npc=' ;
NAME_LITERAL : 'name=' ;
MAX_HP_LITERAL : 'max_hp=' ;
STATUS_LITERAL : 'status=' ;
FACTION_LITERAL : 'faction=' ;
ATTITUDE_LITERAL : 'attitude=' ;
ENTITIES_LITERAL : 'entities=' ;
TRIGGER_LITERAL : 'trigger=' ;
XP_OVERRIDE_LITERAL : 'xp_override=' ;
TREASURE_LITERAL : 'treasure=' ;

// Keywords for property names
EFFECT : 'effect' ;
COLOR : 'color' ;
MOVEMENT_COST : 'movement_cost' ;
LIQUID : 'liquid' ;
CATEGORY : 'category' ;

// Keywords for values
EASY : 'easy' ;
MEDIUM : 'medium' ;
HARD : 'hard' ;
DEADLY : 'deadly' ;
FRESH : 'fresh' ;
SHORT_REST : 'short_rest' ;
LONG_REST : 'long_rest' ;
EXHAUSTED : 'exhausted' ;
TINY : 'tiny' ;
SMALL : 'small' ;
LARGE : 'large' ;
HUGE : 'huge' ;
GARGANTUAN : 'gargantuan' ;
HUMANOID : 'humanoid' ;
BEAST : 'beast' ;
UNDEAD : 'undead' ;
DRAGON : 'dragon' ;
ELEMENTAL : 'elemental' ;
CONSTRUCT : 'construct' ;
ABERRATION : 'aberration' ;
MONSTROSITY : 'monstrosity' ;
FEY : 'fey' ;
FIEND : 'fiend' ;
CELESTIAL : 'celestial' ;
PLANT : 'plant' ;
OOZE : 'ooze' ;
GIANT : 'giant' ;
LG : 'lg' ;
NG : 'ng' ;
CG : 'cg' ;
LN : 'ln' ;
N : 'n' ;
CN : 'cn' ;
LE : 'le' ;
NE : 'ne' ;
CE : 'ce' ;
ANY : 'any' ;
STR : 'STR' ;
DEX : 'DEX' ;
CON : 'CON' ;
INT : 'INT' ;
WIS : 'WIS' ;
CHA : 'CHA' ;
FORT : 'fort' ;
REF : 'ref' ;
WILL : 'will' ;
FT : 'ft' ;
FLY : 'fly' ;
SWIM : 'swim' ;
BURROW : 'burrow' ;
CLIMB : 'climb' ;
SLASHING : 'slashing' ;
PIERCING : 'piercing' ;
BLUDGEONING : 'bludgeoning' ;
FIRE : 'fire' ;
COLD : 'cold' ;
LIGHTNING : 'lightning' ;
THUNDER : 'thunder' ;
POISON : 'poison' ;
ACID : 'acid' ;
PSYCHIC : 'psychic' ;
NECROTIC : 'necrotic' ;
RADIANT : 'radiant' ;
FORCE : 'force' ;
ATTACK : 'attack' ;
DAMAGE : 'damage' ;
INITIATIVE : 'initiative' ;
NATURAL_ARMOR : 'natural_armor' ;
HEALTHY : 'healthy' ;
WOUNDED : 'wounded' ;
BLOODIED : 'bloodied' ;
UNCONSCIOUS : 'unconscious' ;
DEAD : 'dead' ;
HOSTILE : 'hostile' ;
UNFRIENDLY : 'unfriendly' ;
NEUTRAL : 'neutral' ;
FRIENDLY : 'friendly' ;
HELPFUL : 'helpful' ;
PROXIMITY : 'proximity' ;
TIME : 'time' ;
EVENT : 'event' ;
ALWAYS : 'always' ;

// Punctuation
COLON : ':' ;
COMMA : ',' ;
EQUALS : '=' ;
LBRACK : '[' ;
RBRACK : ']' ;
PLUS : '+' ;
MINUS : '-' ;
D : 'd' ;

// Numbers and values
NUM : [0-9]+ ;
NUMBER : '-'? [0-9]+ ('.' [0-9]+)? ;
FRACTION : [0-9]+ '/' [0-9]+ ;
BOOL : 'true' | 'false' ;

// Strings and characters
CHAR : '\'' . '\'' ;
STRING : '"' (~["\r\n])* '"' ;

// Identifiers (must come after keywords)
TERRAINID : [a-zA-Z][a-zA-Z0-9_]* ;
TEMPLATEID : [a-zA-Z][a-zA-Z0-9_]* ;
ID : [a-zA-Z][a-zA-Z0-9_]* ;

// Whitespace
NEWLINE : [\r\n]+ ;
WS : [ \t]+ -> channel(HIDDEN) ;



// Text (must come last)
TEXT : ~[\r\n]+ ;