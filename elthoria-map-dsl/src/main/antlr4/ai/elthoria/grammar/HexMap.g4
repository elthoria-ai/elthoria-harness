grammar HexMap;

// ============================================================================
// PARSER RULES
// ============================================================================

// Root rule - a complete hex campaign map file
hexCampaignMap
    : header mapDefinition hexGrid locations? pointsOfInterest? connections? blockers? events? encounters?
      weather? resources? timeCalendar? visibility? travelModifiers? tacticalInfo? magicalFeatures?
      factions? regions? metadata? EOF
    ;

// ============================================================================
// HEADER SECTION
// ============================================================================

header
    : HEADER_MARKER headerField+
    ;

headerField
    : titleField
    | createdField
    | campaignField
    | scaleField
    | seasonField
    | dateField
    ;

titleField
    : 'Title:' STRING_VALUE
    ;

createdField
    : 'Created:' ISO_DATETIME
    ;

campaignField
    : 'Campaign:' STRING_VALUE
    ;

scaleField
    : 'Scale:' INTEGER IDENTIFIER 'per' 'hex'  // e.g., "6 miles per hex"
    ;

seasonField
    : 'Season:' IDENTIFIER
    ;

dateField
    : 'Date:' STRING_VALUE
    ;

// ============================================================================
// MAP DEFINITION SECTION
// ============================================================================

mapDefinition
    : MAP_DEFINITION_MARKER coordinateSystemDef widthDef heightDef
    ;

coordinateSystemDef
    : 'coordinate_system' EQUALS coordinateType
    ;

coordinateType
    : 'offset-odd-r'    // Offset coordinates (odd rows shifted)
    | 'offset-even-r'   // Offset coordinates (even rows shifted)
    | 'axial'           // Axial coordinates (q,r)
    | 'cube'            // Cube coordinates (x,y,z)
    ;

widthDef
    : 'width' EQUALS INTEGER
    ;

heightDef
    : 'height' EQUALS INTEGER
    ;

// ============================================================================
// HEX GRID SECTION
// ============================================================================

hexGrid
    : HEX_GRID_MARKER hexRow+
    ;

hexRow
    : hexCell+ NEWLINE
    ;

hexCell
    : QUESTION_MARK      // Unexplored/Unknown
    | terrainCode        // Terrain types
    ;

terrainCode
    : 'P'    // Plains/Grassland
    | 'F'    // Forest
    | 'M'    // Mountain
    | 'H'    // Hills
    | 'D'    // Desert
    | 'S'    // Swamp
    | 'W'    // Water/Ocean
    | 'R'    // River
    | 'T'    // Tundra
    | 'J'    // Jungle
    | 'C'    // City/Settlement
    | 'V'    // Village
    | 'r'    // Ruins
    | 'd'    // Dungeon entrance
    | 'X'    // Special/Points of Interest
    | DOT    // Road/Path
    ;

// ============================================================================
// POINTS OF INTEREST SECTION (Minor locations, landmarks, features)
// ============================================================================

pointsOfInterest
    : POI_MARKER poiEntry+
    ;

poiEntry
    : IDENTIFIER COLON poiAttributes NEWLINE
    ;

poiAttributes
    : poiAttribute+
    ;

poiAttribute
    : nameAttr
    | poiTypeAttr
    | poiCategoryAttr
    | descriptionAttr
    | coordinate
    | visibilityDistanceAttr
    | interactableAttr
    | dangerRatingAttr
    | discoveryDCAttr
    | lootTableAttr
    | inhabitantsAttr
    | historyAttr
    | conditionAttr
    | sizeScaleAttr
    | notableFeatureAttr
    | questHooksAttr
    | secretsAttr
    ;

poiTypeAttr
    : 'poi_type' EQUALS poiType
    ;

poiType
    : 'landmark-natural'         // Mountain peak, waterfall, ancient tree
    | 'landmark-artificial'      // Statue, monument, obelisk
    | 'ruin-ancient'             // Prehistoric ruins
    | 'ruin-recent'              // Recently destroyed structure
    | 'ruin-dungeon'             // Dungeon entrance
    | 'ruin-temple'              // Ruined temple/shrine
    | 'ruin-fortress'            // Ruined fort/castle
    | 'ruin-town'                // Ghost town/abandoned settlement
    | 'structure-bridge'         // Bridge crossing
    | 'structure-tower'          // Watchtower, wizard tower
    | 'structure-shrine'         // Small shrine/altar
    | 'structure-cairn'          // Burial mound/cairn
    | 'structure-standing-stones' // Stone circle
    | 'structure-camp'           // Campsite, temporary settlement
    | 'natural-cave'             // Cave entrance
    | 'natural-spring'           // Water source
    | 'natural-grove'            // Sacred grove
    | 'natural-clearing'         // Forest clearing
    | 'natural-valley'           // Notable valley
    | 'natural-pass'             // Mountain pass
    | 'natural-ford'             // River crossing
    | 'natural-beach'            // Shoreline feature
    | 'hazard-battlefield'       // Site of past battle
    | 'hazard-graveyard'         // Cemetery
    | 'hazard-quicksand'         // Dangerous terrain
    | 'hazard-deadfall'          // Trap area
    | 'hazard-sinkhole'          // Unstable ground
    | 'magical-node'             // Concentration of magic
    | 'magical-portal'           // Teleportation circle
    | 'magical-anomaly'          // Strange magical effect
    | 'magical-seal'             // Sealed location
    | 'resource-mine'            // Mining site
    | 'resource-quarry'          // Stone quarry
    | 'resource-lumber'          // Logging site
    | 'resource-hunting'         // Good hunting grounds
    | 'resource-fishing'         // Fishing spot
    | 'resource-herbs'           // Herb gathering location
    | 'encounter-lair'           // Creature lair
    | 'encounter-nest'           // Creature nest
    | 'encounter-den'            // Animal den
    | 'encounter-hive'           // Insect/monster hive
    | 'encounter-ambush'         // Ambush point
    | 'social-crossroads'        // Road intersection
    | 'social-inn'               // Roadside inn
    | 'social-market'            // Small market/trading post
    | 'social-hermit'            // Hermit dwelling
    | 'social-bandit-camp'       // Outlaw hideout
    | 'treasure-cache'           // Hidden treasure
    | 'treasure-wreck'           // Shipwreck, caravan wreck
    | 'information-signpost'     // Direction marker
    | 'information-map-stone'    // Map carved in stone
    | 'information-warning'      // Warning sign/marker
    | 'mystery-artifact'         // Unexplained object
    | 'mystery-phenomenon'       // Strange occurrence site
    | 'scenic-vista'             // Beautiful viewpoint
    | 'waypoint'                 // Travel marker
    | IDENTIFIER                 // Custom POI type
    ;

poiCategoryAttr
    : 'poi_category' EQUALS LBRACKET poiCategory (',' poiCategory)* RBRACKET
    ;

poiCategory
    : 'landmark'
    | 'ruin'
    | 'structure'
    | 'natural'
    | 'hazard'
    | 'magical'
    | 'resource'
    | 'encounter'
    | 'social'
    | 'treasure'
    | 'information'
    | 'mystery'
    | 'scenic'
    | 'travel'
    | IDENTIFIER
    ;

visibilityDistanceAttr
    : 'visibility_distance' EQUALS STRING_VALUE  // "1 hex", "visible from 3 hexes", "hidden"
    ;

interactableAttr
    : 'interactable' EQUALS BOOLEAN
    ;

dangerRatingAttr
    : 'danger_rating' EQUALS INTEGER  // 0-10 scale
    ;

discoveryDCAttr
    : 'discovery_dc' EQUALS INTEGER  // Perception/Investigation DC
    ;

lootTableAttr
    : 'loot_table' EQUALS IDENTIFIER  // Reference to loot table
    ;

inhabitantsAttr
    : 'inhabitants' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

sizeScaleAttr
    : 'size_scale' EQUALS sizeScale
    ;

sizeScale
    : 'tiny'           // Small object/feature
    | 'small'          // House-sized
    | 'medium'         // Large building
    | 'large'          // Complex of buildings
    | 'huge'           // Village-sized
    | 'gargantuan'     // City-sized
    | 'colossal'       // Mountain-sized
    ;

notableFeatureAttr
    : 'notable_feature' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

questHooksAttr
    : 'quest_hooks' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

secretsAttr
    : 'secrets' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

// ============================================================================
// LOCATIONS SECTION
// ============================================================================

locations
    : LOCATIONS_MARKER locationEntry+
    ;

locationEntry
    : IDENTIFIER COLON coordinate locationAttributes NEWLINE
    ;

locationAttributes
    : locationAttribute+
    ;

locationAttribute
    : nameAttr
    | typeAttr
    | descriptionAttr
    | populationAttr
    | notableNPCsAttr
    | questsAttr
    | servicesAttr
    | dangerLevelAttr
    | factionControlAttr
    | accessibilityAttr
    | resourcesAttr
    | magicalPropertiesAttr
    | historyAttr
    | rumorAttr
    ;

nameAttr
    : 'name' EQUALS STRING_VALUE
    ;

descriptionAttr
    : 'description' EQUALS STRING_VALUE
    ;

populationAttr
    : 'population' EQUALS INTEGER
    ;

notableNPCsAttr
    : 'notable_npcs' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

questsAttr
    : 'quests' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

servicesAttr
    : 'services' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

dangerLevelAttr
    : 'danger_level' EQUALS INTEGER
    ;

factionControlAttr
    : 'faction_control' EQUALS IDENTIFIER
    ;

accessibilityAttr
    : 'accessibility' EQUALS STRING_VALUE
    ;

resourcesAttr
    : 'resources' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

magicalPropertiesAttr
    : 'magical_properties' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

historyAttr
    : 'history' EQUALS STRING_VALUE
    ;

rumorAttr
    : 'rumor' EQUALS STRING_VALUE
    ;

// ============================================================================
// BLOCKERS SECTION (Terrain and Access Restrictions)
// ============================================================================

blockers
    : BLOCKERS_MARKER blockerEntry+
    ;

blockerEntry
    : IDENTIFIER COLON blockerAttributes NEWLINE
    ;

blockerAttributes
    : blockerAttribute+
    ;

blockerAttribute
    : nameAttr
    | blockerTypeAttr
    | descriptionAttr
    | hexesAttr
    | directionsAttr
    | passConditionsAttr
    | severityAttr
    | bypassMethodsAttr
    ;

blockerTypeAttr
    : 'blocker_type' EQUALS blockerType
    ;

blockerType
    : 'cliff'                    // Natural elevation change
    | 'water-deep'               // Deep water/ocean
    | 'water-rapid'              // Fast-moving water/rapids
    | 'chasm'                    // Deep gap in terrain
    | 'wall-stone'               // Stone walls/fortifications
    | 'wall-magical'             // Magical barriers
    | 'wall-ice'                 // Ice walls
    | 'wall-fire'                // Fire barriers
    | 'dense-forest'             // Impassable vegetation
    | 'rubble'                   // Collapsed structures
    | 'lava'                     // Molten rock
    | 'quicksand'                // Dangerous soft ground
    | 'thorns'                   // Thorn barriers
    | 'fog-magical'              // Obscuring magical fog
    | 'miasma'                   // Toxic gas/atmosphere
    | 'guard-tower'              // Guarded checkpoint
    | 'gate-locked'              // Locked gate
    | 'portal-inactive'          // Non-functional portal
    | 'avalanche-zone'           // Unstable terrain
    | 'cursed-ground'            // Magically warded area
    | 'holy-ground'              // Sacred protected area
    | 'private-property'         // Legal restriction
    | 'military-zone'            // Restricted military area
    | IDENTIFIER                 // Custom type
    ;

directionsAttr
    : 'directions' EQUALS LBRACKET direction (',' direction)* RBRACKET
    ;

direction
    : 'north'
    | 'northeast'
    | 'southeast'
    | 'south'
    | 'southwest'
    | 'northwest'
    | 'all'         // Blocks all directions from hex
    | 'none'        // No directional blocking (affects hex itself)
    ;

passConditionsAttr
    : 'pass_conditions' EQUALS LBRACKET passCondition (',' passCondition)* RBRACKET
    ;

passCondition
    : STRING_VALUE  // Examples: "DC 15 Athletics check", "Speak password", "Pay 10gp toll", "Have royal seal"
    ;

severityAttr
    : 'severity' EQUALS severityLevel
    ;

severityLevel
    : 'absolute'       // Cannot be passed by normal means
    | 'extreme'        // Very difficult (DC 25+)
    | 'hard'           // Difficult (DC 20-24)
    | 'moderate'       // Moderate (DC 15-19)
    | 'easy'           // Simple (DC 10-14)
    | 'trivial'        // Minimal challenge (DC 5-9)
    ;

bypassMethodsAttr
    : 'bypass_methods' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

// ============================================================================
// CONNECTIONS SECTION (Roads, Paths, Travel Routes)
// ============================================================================

connections
    : CONNECTIONS_MARKER connectionEntry+
    ;

connectionEntry
    : IDENTIFIER COLON connectionAttributes NEWLINE
    ;

connectionAttributes
    : fromAttr toAttr connectionAttribute*
    ;

fromAttr
    : 'from' EQUALS coordinate
    ;

toAttr
    : 'to' EQUALS coordinate
    ;

connectionAttribute
    : typeAttr
    | travelTimeAttr
    | difficultyAttr
    | conditionAttr
    | encounterRateAttr
    ;

travelTimeAttr
    : 'travel_time' EQUALS INTEGER IDENTIFIER  // e.g., "2 days"
    ;

difficultyAttr
    : 'difficulty' EQUALS IDENTIFIER  // easy, moderate, hard, extreme
    ;

conditionAttr
    : 'condition' EQUALS STRING_VALUE
    ;

encounterRateAttr
    : 'encounter_rate' EQUALS STRING_VALUE  // e.g., "1d6 per day"
    ;

// ============================================================================
// EVENTS SECTION (Timed Events, Triggers, and Occurrences)
// ============================================================================

events
    : EVENTS_MARKER eventEntry+
    ;

eventEntry
    : IDENTIFIER COLON eventAttributes NEWLINE
    ;

eventAttributes
    : eventAttribute+
    ;

eventAttribute
    : nameAttr
    | eventTypeAttr
    | descriptionAttr
    | hexesAttr
    | triggerAttr
    | scheduledTimeAttr
    | durationAttr
    | frequencyAttr
    | conditionsAttr
    | effectsAttr
    | outcomeAttr
    | repeatingAttr
    | questRelatedAttr
    | participantsAttr
    ;

eventTypeAttr
    : 'event_type' EQUALS eventType
    ;

eventType
    : 'combat'                   // Battle or skirmish
    | 'social'                   // Social encounter/gathering
    | 'exploration'              // Discovery event
    | 'weather'                  // Weather phenomenon
    | 'natural-disaster'         // Earthquake, flood, etc.
    | 'festival'                 // Celebration or holiday
    | 'market'                   // Traveling market/fair
    | 'quest-start'              // Quest becomes available
    | 'quest-end'                // Quest deadline/completion
    | 'invasion'                 // Enemy force movement
    | 'migration'                // Creature/people movement
    | 'diplomatic'               // Political event
    | 'magical-surge'            // Wild magic event
    | 'celestial'                // Astronomical event
    | 'ritual'                   // Magical ritual
    | 'plague'                   // Disease outbreak
    | 'famine'                   // Resource shortage
    | 'construction'             // Building/demolition
    | 'arrival'                  // NPC/faction arrives
    | 'departure'                // NPC/faction leaves
    | 'reveal'                   // Information revealed
    | 'betrayal'                 // Betrayal event
    | 'discovery'                // Finding something
    | 'ambush'                   // Trap/ambush trigger
    | 'haunting'                 // Supernatural occurrence
    | 'portal-open'              // Portal activation
    | 'portal-close'             // Portal deactivation
    | 'prophecy'                 // Prophetic event
    | 'curse'                    // Curse activation
    | 'blessing'                 // Divine blessing
    | 'auction'                  // Rare item auction
    | 'tournament'               // Competition event
    | 'execution'                // Public execution
    | 'coronation'               // Leadership change
    | 'wedding'                  // Marriage ceremony
    | 'funeral'                  // Funeral/memorial
    | 'siege'                    // City under siege
    | 'breakthrough'             // Research/discovery
    | 'manifestation'            // Entity appears
    | 'transformation'           // Location/entity changes
    | IDENTIFIER                 // Custom event type
    ;

triggerAttr
    : 'trigger' EQUALS triggerType
    ;

triggerType
    : 'time-based'               // Occurs at specific time
    | 'player-entry'             // When players enter hex
    | 'player-exit'              // When players leave hex
    | 'quest-completion'         // After quest completed
    | 'item-obtained'            // When item acquired
    | 'npc-death'                // When NPC dies
    | 'faction-change'           // Faction relationship changes
    | 'location-discovered'      // When location found
    | 'condition-met'            // Custom condition
    | 'random-roll'              // Random chance
    | 'manual'                   // DM triggered
    | IDENTIFIER                 // Custom trigger
    ;

scheduledTimeAttr
    : 'scheduled_time' EQUALS STRING_VALUE  // "Day 5", "Month 3 Day 15", "Spring 1", etc.
    ;

durationAttr
    : 'duration' EQUALS STRING_VALUE  // "1 day", "3 hours", "permanent", "until resolved"
    ;

frequencyAttr
    : 'frequency' EQUALS STRING_VALUE  // "once", "daily", "weekly", "monthly", "yearly"
    ;

conditionsAttr
    : 'conditions' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

effectsAttr
    : 'effects' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

outcomeAttr
    : 'outcome' EQUALS STRING_VALUE
    ;

repeatingAttr
    : 'repeating' EQUALS BOOLEAN
    ;

questRelatedAttr
    : 'quest_related' EQUALS LBRACKET (IDENTIFIER (',' IDENTIFIER)*)? RBRACKET
    ;

participantsAttr
    : 'participants' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

// ============================================================================
// WEATHER SECTION (Weather patterns and climate effects)
// ============================================================================

weather
    : WEATHER_MARKER weatherEntry+
    ;

weatherEntry
    : IDENTIFIER COLON weatherAttributes NEWLINE
    ;

weatherAttributes
    : weatherAttribute+
    ;

weatherAttribute
    : nameAttr
    | weatherTypeAttr
    | hexesAttr
    | seasonAttr
    | durationAttr
    | intensityAttr
    | travelImpactAttr
    | visibilityImpactAttr
    | encounterModifierAttr
    | damageAttr
    | specialEffectsAttr
    ;

weatherTypeAttr
    : 'weather_type' EQUALS weatherType
    ;

weatherType
    : 'clear'
    | 'cloudy'
    | 'rain-light'
    | 'rain-heavy'
    | 'storm'
    | 'thunderstorm'
    | 'snow-light'
    | 'snow-heavy'
    | 'blizzard'
    | 'fog'
    | 'mist'
    | 'wind-strong'
    | 'wind-gale'
    | 'hail'
    | 'sleet'
    | 'heat-wave'
    | 'cold-snap'
    | 'sandstorm'
    | 'hurricane'
    | 'tornado'
    | 'magical-storm'
    | IDENTIFIER
    ;

seasonAttr
    : 'season' EQUALS LBRACKET season (',' season)* RBRACKET
    ;

season
    : 'spring'
    | 'summer'
    | 'autumn'
    | 'winter'
    | 'all'
    | IDENTIFIER
    ;

intensityAttr
    : 'intensity' EQUALS INTEGER  // 1-10 scale
    ;

travelImpactAttr
    : 'travel_impact' EQUALS STRING_VALUE  // "Speed halved", "+2 hours per hex", "impassable"
    ;

visibilityImpactAttr
    : 'visibility_impact' EQUALS STRING_VALUE  // "Reduced to 1 hex", "heavily obscured"
    ;

encounterModifierAttr
    : 'encounter_modifier' EQUALS STRING_VALUE  // "+2 to encounter rolls", "no encounters"
    ;

damageAttr
    : 'damage' EQUALS STRING_VALUE  // "1d6 cold per hour", "none"
    ;

specialEffectsAttr
    : 'special_effects' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

// ============================================================================
// RESOURCES SECTION (Natural resources and economy)
// ============================================================================

resources
    : RESOURCES_MARKER resourceEntry+
    ;

resourceEntry
    : IDENTIFIER COLON resourceAttributes NEWLINE
    ;

resourceAttributes
    : resourceAttribute+
    ;

resourceAttribute
    : nameAttr
    | resourceTypeAttr
    | hexesAttr
    | abundanceAttr
    | qualityAttr
    | harvestDCAttr
    | baseValueAttr
    | renewableAttr
    | seasonalAttr
    | ownershipAttr
    | extractionMethodAttr
    ;

resourceTypeAttr
    : 'resource_type' EQUALS resourceType
    ;

resourceType
    : 'mineral-iron'
    | 'mineral-copper'
    | 'mineral-silver'
    | 'mineral-gold'
    | 'mineral-gems'
    | 'mineral-stone'
    | 'mineral-coal'
    | 'mineral-salt'
    | 'lumber-common'
    | 'lumber-rare'
    | 'lumber-magical'
    | 'food-game'
    | 'food-fish'
    | 'food-crops'
    | 'food-livestock'
    | 'herb-medicinal'
    | 'herb-poison'
    | 'herb-magical'
    | 'fur-common'
    | 'fur-rare'
    | 'water-fresh'
    | 'water-mineral'
    | 'magical-components'
    | 'alchemical-ingredients'
    | IDENTIFIER
    ;

abundanceAttr
    : 'abundance' EQUALS abundanceLevel
    ;

abundanceLevel
    : 'depleted'
    | 'scarce'
    | 'limited'
    | 'moderate'
    | 'abundant'
    | 'rich'
    | 'inexhaustible'
    ;

qualityAttr
    : 'quality' EQUALS qualityLevel
    ;

qualityLevel
    : 'poor'
    | 'common'
    | 'good'
    | 'excellent'
    | 'masterwork'
    | 'legendary'
    ;

harvestDCAttr
    : 'harvest_dc' EQUALS INTEGER
    ;

baseValueAttr
    : 'base_value' EQUALS STRING_VALUE  // "10gp per unit", "varies"
    ;

renewableAttr
    : 'renewable' EQUALS BOOLEAN
    ;

seasonalAttr
    : 'seasonal' EQUALS LBRACKET (season (',' season)*)? RBRACKET
    ;

ownershipAttr
    : 'ownership' EQUALS STRING_VALUE  // "Kingdom of X", "Unclaimed", "Disputed"
    ;

extractionMethodAttr
    : 'extraction_method' EQUALS STRING_VALUE
    ;

// ============================================================================
// TIME/CALENDAR SECTION
// ============================================================================

timeCalendar
    : TIME_CALENDAR_MARKER timeCalendarEntry+
    ;

timeCalendarEntry
    : IDENTIFIER COLON timeCalendarAttributes NEWLINE
    ;

timeCalendarAttributes
    : timeCalendarAttribute+
    ;

timeCalendarAttribute
    : currentDateAttr
    | currentTimeAttr
    | calendarSystemAttr
    | monthsAttr
    | daysPerMonthAttr
    | daysPerWeekAttr
    | hoursPerDayAttr
    | moonPhasesAttr
    | seasonLengthsAttr
    | specialDatesAttr
    | timeFlowRateAttr
    ;

currentDateAttr
    : 'current_date' EQUALS STRING_VALUE
    ;

currentTimeAttr
    : 'current_time' EQUALS STRING_VALUE
    ;

calendarSystemAttr
    : 'calendar_system' EQUALS STRING_VALUE
    ;

monthsAttr
    : 'months' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

daysPerMonthAttr
    : 'days_per_month' EQUALS INTEGER
    ;

daysPerWeekAttr
    : 'days_per_week' EQUALS INTEGER
    ;

hoursPerDayAttr
    : 'hours_per_day' EQUALS INTEGER
    ;

moonPhasesAttr
    : 'moon_phases' EQUALS LBRACKET moonPhase (',' moonPhase)* RBRACKET
    ;

moonPhase
    : IDENTIFIER COLON STRING_VALUE  // full:"Day 1", new:"Day 15"
    ;

seasonLengthsAttr
    : 'season_lengths' EQUALS LBRACKET seasonLength (',' seasonLength)* RBRACKET
    ;

seasonLength
    : season COLON INTEGER  // spring:90
    ;

specialDatesAttr
    : 'special_dates' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

timeFlowRateAttr
    : 'time_flow_rate' EQUALS STRING_VALUE  // "1:1", "1 day per session"
    ;

// ============================================================================
// VISIBILITY SECTION (Fog of war, exploration)
// ============================================================================

visibility
    : VISIBILITY_MARKER visibilityEntry+
    ;

visibilityEntry
    : IDENTIFIER COLON visibilityAttributes NEWLINE
    ;

visibilityAttributes
    : visibilityAttribute+
    ;

visibilityAttribute
    : hexesAttr
    | explorationStatusAttr
    | knowledgeLevelAttr
    | lastVisitedAttr
    | mapAccuracyAttr
    | rumorsKnownAttr
    | hiddenFeaturesAttr
    ;

explorationStatusAttr
    : 'exploration_status' EQUALS explorationStatus
    ;

explorationStatus
    : 'unexplored'
    | 'heard-rumors'
    | 'seen-from-distance'
    | 'passed-through'
    | 'explored-partially'
    | 'explored-fully'
    | 'mapped'
    ;

knowledgeLevelAttr
    : 'knowledge_level' EQUALS INTEGER  // 0-10 scale
    ;

lastVisitedAttr
    : 'last_visited' EQUALS STRING_VALUE
    ;

mapAccuracyAttr
    : 'map_accuracy' EQUALS INTEGER  // 0-100 percentage
    ;

rumorsKnownAttr
    : 'rumors_known' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

hiddenFeaturesAttr
    : 'hidden_features' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

// ============================================================================
// TRAVEL MODIFIERS SECTION
// ============================================================================

travelModifiers
    : TRAVEL_MODIFIERS_MARKER travelModifierEntry+
    ;

travelModifierEntry
    : IDENTIFIER COLON travelModifierAttributes NEWLINE
    ;

travelModifierAttributes
    : travelModifierAttribute+
    ;

travelModifierAttribute
    : hexesAttr
    | terrainTypeAttr
    | movementCostAttr
    | roadQualityAttr
    | weatherModifierAttr
    | mountedModifierAttr
    | vehicleModifierAttr
    | magicalModifierAttr
    ;

movementCostAttr
    : 'movement_cost' EQUALS FLOAT  // 1.0 = normal, 2.0 = double time, 0.5 = half time
    ;

roadQualityAttr
    : 'road_quality' EQUALS roadQuality
    ;

roadQuality
    : 'none'
    | 'trail'
    | 'poor-road'
    | 'road'
    | 'good-road'
    | 'highway'
    | 'paved-highway'
    | 'magical-road'
    ;

weatherModifierAttr
    : 'weather_modifier' EQUALS FLOAT
    ;

mountedModifierAttr
    : 'mounted_modifier' EQUALS FLOAT
    ;

vehicleModifierAttr
    : 'vehicle_modifier' EQUALS FLOAT
    ;

magicalModifierAttr
    : 'magical_modifier' EQUALS FLOAT
    ;

// ============================================================================
// TACTICAL INFO SECTION
// ============================================================================

tacticalInfo
    : TACTICAL_INFO_MARKER tacticalEntry+
    ;

tacticalEntry
    : IDENTIFIER COLON tacticalAttributes NEWLINE
    ;

tacticalAttributes
    : tacticalAttribute+
    ;

tacticalAttribute
    : hexesAttr
    | elevationAttr
    | coverTypeAttr
    | chokepointAttr
    | defensivePositionAttr
    | lineOfSightAttr
    | ambushSitesAttr
    | strategicValueAttr
    ;

elevationAttr
    : 'elevation' EQUALS INTEGER  // Feet above sea level or relative height
    ;

coverTypeAttr
    : 'cover_type' EQUALS coverType
    ;

coverType
    : 'none'
    | 'partial'
    | 'half'
    | 'three-quarters'
    | 'full'
    | 'superior'
    ;

chokepointAttr
    : 'chokepoint' EQUALS BOOLEAN
    ;

defensivePositionAttr
    : 'defensive_position' EQUALS INTEGER  // +0 to +5 bonus
    ;

lineOfSightAttr
    : 'line_of_sight' EQUALS LBRACKET coordinate (',' coordinate)* RBRACKET
    ;

ambushSitesAttr
    : 'ambush_sites' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

strategicValueAttr
    : 'strategic_value' EQUALS INTEGER  // 0-10 scale
    ;

// ============================================================================
// MAGICAL FEATURES SECTION
// ============================================================================

magicalFeatures
    : MAGICAL_FEATURES_MARKER magicalFeatureEntry+
    ;

magicalFeatureEntry
    : IDENTIFIER COLON magicalFeatureAttributes NEWLINE
    ;

magicalFeatureAttributes
    : magicalFeatureAttribute+
    ;

magicalFeatureAttribute
    : nameAttr
    | magicalFeatureTypeAttr
    | hexesAttr
    | magicIntensityAttr
    | magicSchoolAttr
    | effectsAttr
    | leyLineConnectionsAttr
    | planarInfluenceAttr
    | divinePresenceAttr
    | arcaneRadiationAttr
    | deadMagicAttr
    | wildMagicAttr
    ;

magicalFeatureTypeAttr
    : 'magical_feature_type' EQUALS magicalFeatureType
    ;

magicalFeatureType
    : 'ley-line'
    | 'ley-nexus'
    | 'dead-magic-zone'
    | 'wild-magic-zone'
    | 'planar-rift'
    | 'planar-boundary'
    | 'divine-sanctum'
    | 'consecrated-ground'
    | 'desecrated-ground'
    | 'arcane-wellspring'
    | 'mana-font'
    | 'anti-magic-field'
    | 'teleportation-circle'
    | 'scrying-blind-spot'
    | 'temporal-anomaly'
    | 'dimensional-pocket'
    | IDENTIFIER
    ;

magicIntensityAttr
    : 'magic_intensity' EQUALS INTEGER  // 0-10 scale
    ;

magicSchoolAttr
    : 'magic_school' EQUALS LBRACKET (IDENTIFIER (',' IDENTIFIER)*)? RBRACKET
    ;

leyLineConnectionsAttr
    : 'ley_line_connections' EQUALS LBRACKET (IDENTIFIER (',' IDENTIFIER)*)? RBRACKET
    ;

planarInfluenceAttr
    : 'planar_influence' EQUALS STRING_VALUE
    ;

divinePresenceAttr
    : 'divine_presence' EQUALS STRING_VALUE
    ;

arcaneRadiationAttr
    : 'arcane_radiation' EQUALS INTEGER
    ;

deadMagicAttr
    : 'dead_magic' EQUALS BOOLEAN
    ;

wildMagicAttr
    : 'wild_magic' EQUALS BOOLEAN
    ;

// ============================================================================
// METADATA SECTION (DM notes, session logs)
// ============================================================================

metadata
    : METADATA_MARKER metadataEntry+
    ;

metadataEntry
    : IDENTIFIER COLON metadataAttributes NEWLINE
    ;

metadataAttributes
    : metadataAttribute+
    ;

metadataAttribute
    : hexesAttr
    | dmNotesAttr
    | sessionHistoryAttr
    | playerDiscoveriesAttr
    | unresolvedPlotsAttr
    | npcsMetAttr
    | importantDatesAttr
    | tagsAttr
    ;

dmNotesAttr
    : 'dm_notes' EQUALS STRING_VALUE
    ;

sessionHistoryAttr
    : 'session_history' EQUALS LBRACKET sessionLog (',' sessionLog)* RBRACKET
    ;

sessionLog
    : STRING_VALUE  // "Session 5: Players defeated bandits"
    ;

playerDiscoveriesAttr
    : 'player_discoveries' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

unresolvedPlotsAttr
    : 'unresolved_plots' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

npcsMetAttr
    : 'npcs_met' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

importantDatesAttr
    : 'important_dates' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

tagsAttr
    : 'tags' EQUALS LBRACKET (IDENTIFIER (',' IDENTIFIER)*)? RBRACKET
    ;

// ============================================================================
// ENCOUNTERS SECTION (Random Encounters by Region/Hex)
// ============================================================================

encounters
    : ENCOUNTERS_MARKER encounterTable+
    ;

encounterTable
    : IDENTIFIER COLON encounterAttributes NEWLINE
    ;

encounterAttributes
    : hexesAttr encounterList
    ;

hexesAttr
    : 'hexes' EQUALS LBRACKET coordinate (',' coordinate)* RBRACKET
    ;

encounterList
    : 'encounters' EQUALS LBRACKET encounterEntry (',' encounterEntry)* RBRACKET
    ;

encounterEntry
    : STRING_VALUE
    ;

// ============================================================================
// FACTIONS SECTION
// ============================================================================

factions
    : FACTIONS_MARKER factionEntry+
    ;

factionEntry
    : IDENTIFIER COLON factionAttributes NEWLINE
    ;

factionAttributes
    : factionAttribute+
    ;

factionAttribute
    : nameAttr
    | descriptionAttr
    | territoryAttr
    | alignmentAttr
    | relationshipsAttr
    | goalsAttr
    | resourcesAttr
    | influenceAttr
    ;

territoryAttr
    : 'territory' EQUALS LBRACKET coordinate (',' coordinate)* RBRACKET
    ;

alignmentAttr
    : 'alignment' EQUALS IDENTIFIER
    ;

relationshipsAttr
    : 'relationships' EQUALS LBRACKET relationship (',' relationship)* RBRACKET
    ;

relationship
    : IDENTIFIER COLON STRING_VALUE  // faction_id:"allied" or "hostile"
    ;

goalsAttr
    : 'goals' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

influenceAttr
    : 'influence' EQUALS INTEGER  // 1-10 scale
    ;

// ============================================================================
// REGIONS SECTION (Named Areas)
// ============================================================================

regions
    : REGIONS_MARKER regionEntry+
    ;

regionEntry
    : IDENTIFIER COLON regionAttributes NEWLINE
    ;

regionAttributes
    : regionAttribute+
    ;

regionAttribute
    : nameAttr
    | descriptionAttr
    | hexesAttr
    | bordersAttr
    | regionGroupAttr
    | parentRegionAttr
    | subRegionsAttr
    | terrainTypeAttr
    | climateAttr
    | dangerLevelAttr
    | rulerAttr
    | specialRulesAttr
    ;

bordersAttr
    : 'borders' EQUALS LBRACKET borderDefinition (',' borderDefinition)* RBRACKET
    ;

borderDefinition
    : LBRACKET coordinate (',' coordinate)+ RBRACKET borderProperties?
    ;

borderProperties
    : COLON LBRACKET borderProperty (',' borderProperty)* RBRACKET
    ;

borderProperty
    : 'type' EQUALS STRING_VALUE           // "natural", "political", "magical", "contested"
    | 'status' EQUALS STRING_VALUE         // "open", "closed", "guarded", "disputed"
    | 'crossable' EQUALS BOOLEAN           // true/false
    | 'adjacent_region' EQUALS IDENTIFIER  // ID of bordering region
    | 'markers' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET  // border posts, walls, rivers
    ;

regionGroupAttr
    : 'region_group' EQUALS LBRACKET (IDENTIFIER (',' IDENTIFIER)*)? RBRACKET  // Tags like "kingdom", "wilderness", "underground"
    ;

parentRegionAttr
    : 'parent_region' EQUALS IDENTIFIER  // For nested regions (county -> duchy -> kingdom)
    ;

subRegionsAttr
    : 'sub_regions' EQUALS LBRACKET (IDENTIFIER (',' IDENTIFIER)*)? RBRACKET
    ;

terrainTypeAttr
    : 'terrain_type' EQUALS IDENTIFIER
    ;

climateAttr
    : 'climate' EQUALS STRING_VALUE
    ;

rulerAttr
    : 'ruler' EQUALS STRING_VALUE
    ;

specialRulesAttr
    : 'special_rules' EQUALS LBRACKET (STRING_VALUE (',' STRING_VALUE)*)? RBRACKET
    ;

// ============================================================================
// SHARED RULES
// ============================================================================

coordinate
    : INTEGER COMMA INTEGER                    // 2D: x,y or q,r
    | INTEGER COMMA INTEGER COMMA INTEGER      // 3D: x,y,z (cube coordinates)
    ;

typeAttr
    : 'type' EQUALS IDENTIFIER
    ;

// ============================================================================
// LEXER RULES
// ============================================================================

// Section markers
HEADER_MARKER           : '##' WS+ 'HEADER' WS* NEWLINE ;
MAP_DEFINITION_MARKER   : '##' WS+ 'MAP_DEFINITION' WS* NEWLINE ;
HEX_GRID_MARKER         : '##' WS+ 'HEX_GRID' WS* NEWLINE ;
LOCATIONS_MARKER        : '##' WS+ 'LOCATIONS' WS* NEWLINE ;
POI_MARKER              : '##' WS+ 'POINTS_OF_INTEREST' WS* NEWLINE ;
CONNECTIONS_MARKER      : '##' WS+ 'CONNECTIONS' WS* NEWLINE ;
BLOCKERS_MARKER         : '##' WS+ 'BLOCKERS' WS* NEWLINE ;
EVENTS_MARKER           : '##' WS+ 'EVENTS' WS* NEWLINE ;
ENCOUNTERS_MARKER       : '##' WS+ 'ENCOUNTERS' WS* NEWLINE ;
WEATHER_MARKER          : '##' WS+ 'WEATHER' WS* NEWLINE ;
RESOURCES_MARKER        : '##' WS+ 'RESOURCES' WS* NEWLINE ;
TIME_CALENDAR_MARKER    : '##' WS+ 'TIME_CALENDAR' WS* NEWLINE ;
VISIBILITY_MARKER       : '##' WS+ 'VISIBILITY' WS* NEWLINE ;
TRAVEL_MODIFIERS_MARKER : '##' WS+ 'TRAVEL_MODIFIERS' WS* NEWLINE ;
TACTICAL_INFO_MARKER    : '##' WS+ 'TACTICAL_INFO' WS* NEWLINE ;
MAGICAL_FEATURES_MARKER : '##' WS+ 'MAGICAL_FEATURES' WS* NEWLINE ;
FACTIONS_MARKER         : '##' WS+ 'FACTIONS' WS* NEWLINE ;
REGIONS_MARKER          : '##' WS+ 'REGIONS' WS* NEWLINE ;
METADATA_MARKER         : '##' WS+ 'METADATA' WS* NEWLINE ;

// Literals
EQUALS          : '=' ;
COLON           : ':' ;
COMMA           : ',' ;
DOT             : '.' ;
QUESTION_MARK   : '?' ;
LBRACKET        : '[' ;
RBRACKET        : ']' ;
LPAREN          : '(' ;
RPAREN          : ')' ;
BOOLEAN         : 'true' | 'false' ;

// Complex tokens
ISO_DATETIME
    : DIGIT DIGIT DIGIT DIGIT '-' DIGIT DIGIT '-' DIGIT DIGIT 'T'
      DIGIT DIGIT ':' DIGIT DIGIT ':' DIGIT DIGIT ('.' DIGIT+)? ('Z' | ('+' | '-') DIGIT DIGIT ':' DIGIT DIGIT)?
    ;

STRING_VALUE
    : '"' (~["\\\r\n] | '\\' .)* '"'
    ;

IDENTIFIER
    : [a-zA-Z_] [a-zA-Z0-9_-]*
    ;

INTEGER
    : DIGIT+
    ;

FLOAT
    : DIGIT+ '.' DIGIT+
    | '.' DIGIT+
    | DIGIT+ '.'
    ;

// Whitespace and comments
WS
    : [ \t]+ -> channel(HIDDEN)
    ;

NEWLINE
    : '\r'? '\n'
    | '\r'
    ;

COMMENT
    : '//' ~[\r\n]* -> skip
    ;

BLOCK_COMMENT
    : '/*' .*? '*/' -> skip
    ;

// Fragment rules
fragment DIGIT
    : [0-9]
    ;

fragment LETTER
    : [a-zA-Z]
    ;