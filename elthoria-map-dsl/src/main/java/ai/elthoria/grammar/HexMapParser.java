// Generated from HexMap.g4 by ANTLR 4.13.1
package ai.elthoria.grammar;
import org.antlr.v4.runtime.atn.*;
import org.antlr.v4.runtime.dfa.DFA;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.*;
import java.util.List;

@SuppressWarnings({"all", "warnings", "unchecked", "unused", "cast", "CheckReturnValue"})
public class HexMapParser extends Parser {
	static { RuntimeMetaData.checkVersion("4.13.1", RuntimeMetaData.VERSION); }

	protected static final DFA[] _decisionToDFA;
	protected static final PredictionContextCache _sharedContextCache =
		new PredictionContextCache();
	public static final int
		T__0=1, T__1=2, T__2=3, T__3=4, T__4=5, T__5=6, T__6=7, T__7=8, T__8=9, 
		T__9=10, T__10=11, T__11=12, T__12=13, T__13=14, T__14=15, T__15=16, T__16=17, 
		T__17=18, T__18=19, T__19=20, T__20=21, T__21=22, T__22=23, T__23=24, 
		T__24=25, T__25=26, T__26=27, T__27=28, T__28=29, T__29=30, T__30=31, 
		T__31=32, T__32=33, T__33=34, T__34=35, T__35=36, T__36=37, T__37=38, 
		T__38=39, T__39=40, T__40=41, T__41=42, T__42=43, T__43=44, T__44=45, 
		T__45=46, T__46=47, T__47=48, T__48=49, T__49=50, T__50=51, T__51=52, 
		T__52=53, T__53=54, T__54=55, T__55=56, T__56=57, T__57=58, T__58=59, 
		T__59=60, T__60=61, T__61=62, T__62=63, T__63=64, T__64=65, T__65=66, 
		T__66=67, T__67=68, T__68=69, T__69=70, T__70=71, T__71=72, T__72=73, 
		T__73=74, T__74=75, T__75=76, T__76=77, T__77=78, T__78=79, T__79=80, 
		T__80=81, T__81=82, T__82=83, T__83=84, T__84=85, T__85=86, T__86=87, 
		T__87=88, T__88=89, T__89=90, T__90=91, T__91=92, T__92=93, T__93=94, 
		T__94=95, T__95=96, T__96=97, T__97=98, T__98=99, T__99=100, T__100=101, 
		T__101=102, T__102=103, T__103=104, T__104=105, T__105=106, T__106=107, 
		T__107=108, T__108=109, T__109=110, T__110=111, T__111=112, T__112=113, 
		T__113=114, T__114=115, T__115=116, T__116=117, T__117=118, T__118=119, 
		T__119=120, T__120=121, T__121=122, T__122=123, T__123=124, T__124=125, 
		T__125=126, T__126=127, T__127=128, T__128=129, T__129=130, T__130=131, 
		T__131=132, T__132=133, T__133=134, T__134=135, T__135=136, T__136=137, 
		T__137=138, T__138=139, T__139=140, T__140=141, T__141=142, T__142=143, 
		T__143=144, T__144=145, T__145=146, T__146=147, T__147=148, T__148=149, 
		T__149=150, T__150=151, T__151=152, T__152=153, T__153=154, T__154=155, 
		T__155=156, T__156=157, T__157=158, T__158=159, T__159=160, T__160=161, 
		T__161=162, T__162=163, T__163=164, T__164=165, T__165=166, T__166=167, 
		T__167=168, T__168=169, T__169=170, T__170=171, T__171=172, T__172=173, 
		T__173=174, T__174=175, T__175=176, T__176=177, T__177=178, T__178=179, 
		T__179=180, T__180=181, T__181=182, T__182=183, T__183=184, T__184=185, 
		T__185=186, T__186=187, T__187=188, T__188=189, T__189=190, T__190=191, 
		T__191=192, T__192=193, T__193=194, T__194=195, T__195=196, T__196=197, 
		T__197=198, T__198=199, T__199=200, T__200=201, T__201=202, T__202=203, 
		T__203=204, T__204=205, T__205=206, T__206=207, T__207=208, T__208=209, 
		T__209=210, T__210=211, T__211=212, T__212=213, T__213=214, T__214=215, 
		T__215=216, T__216=217, T__217=218, T__218=219, T__219=220, T__220=221, 
		T__221=222, T__222=223, T__223=224, T__224=225, T__225=226, T__226=227, 
		T__227=228, T__228=229, T__229=230, T__230=231, T__231=232, T__232=233, 
		T__233=234, T__234=235, T__235=236, T__236=237, T__237=238, T__238=239, 
		T__239=240, T__240=241, T__241=242, T__242=243, T__243=244, T__244=245, 
		T__245=246, T__246=247, T__247=248, T__248=249, T__249=250, T__250=251, 
		T__251=252, T__252=253, T__253=254, T__254=255, T__255=256, T__256=257, 
		T__257=258, T__258=259, T__259=260, T__260=261, T__261=262, T__262=263, 
		T__263=264, T__264=265, T__265=266, T__266=267, T__267=268, T__268=269, 
		T__269=270, T__270=271, T__271=272, T__272=273, T__273=274, T__274=275, 
		T__275=276, T__276=277, T__277=278, T__278=279, T__279=280, T__280=281, 
		T__281=282, T__282=283, T__283=284, T__284=285, T__285=286, T__286=287, 
		T__287=288, T__288=289, T__289=290, T__290=291, T__291=292, T__292=293, 
		T__293=294, T__294=295, T__295=296, T__296=297, T__297=298, T__298=299, 
		T__299=300, T__300=301, T__301=302, T__302=303, T__303=304, T__304=305, 
		T__305=306, T__306=307, T__307=308, T__308=309, T__309=310, T__310=311, 
		T__311=312, T__312=313, T__313=314, T__314=315, T__315=316, T__316=317, 
		T__317=318, T__318=319, T__319=320, T__320=321, T__321=322, T__322=323, 
		T__323=324, T__324=325, T__325=326, T__326=327, T__327=328, T__328=329, 
		T__329=330, T__330=331, T__331=332, T__332=333, T__333=334, T__334=335, 
		T__335=336, T__336=337, T__337=338, T__338=339, T__339=340, T__340=341, 
		T__341=342, T__342=343, T__343=344, T__344=345, T__345=346, T__346=347, 
		T__347=348, T__348=349, T__349=350, T__350=351, T__351=352, T__352=353, 
		T__353=354, T__354=355, T__355=356, T__356=357, T__357=358, T__358=359, 
		T__359=360, T__360=361, T__361=362, T__362=363, T__363=364, T__364=365, 
		T__365=366, T__366=367, T__367=368, T__368=369, T__369=370, T__370=371, 
		T__371=372, T__372=373, T__373=374, T__374=375, T__375=376, T__376=377, 
		T__377=378, T__378=379, T__379=380, T__380=381, T__381=382, T__382=383, 
		T__383=384, T__384=385, T__385=386, T__386=387, T__387=388, T__388=389, 
		T__389=390, T__390=391, T__391=392, T__392=393, T__393=394, T__394=395, 
		T__395=396, T__396=397, T__397=398, T__398=399, T__399=400, T__400=401, 
		T__401=402, T__402=403, T__403=404, T__404=405, T__405=406, T__406=407, 
		T__407=408, T__408=409, T__409=410, T__410=411, T__411=412, T__412=413, 
		T__413=414, T__414=415, T__415=416, T__416=417, T__417=418, T__418=419, 
		T__419=420, HEADER_MARKER=421, MAP_DEFINITION_MARKER=422, HEX_GRID_MARKER=423, 
		LOCATIONS_MARKER=424, POI_MARKER=425, CONNECTIONS_MARKER=426, BLOCKERS_MARKER=427, 
		EVENTS_MARKER=428, ENCOUNTERS_MARKER=429, WEATHER_MARKER=430, RESOURCES_MARKER=431, 
		TIME_CALENDAR_MARKER=432, VISIBILITY_MARKER=433, TRAVEL_MODIFIERS_MARKER=434, 
		TACTICAL_INFO_MARKER=435, MAGICAL_FEATURES_MARKER=436, FACTIONS_MARKER=437, 
		REGIONS_MARKER=438, METADATA_MARKER=439, EQUALS=440, COLON=441, COMMA=442, 
		DOT=443, QUESTION_MARK=444, LBRACKET=445, RBRACKET=446, LPAREN=447, RPAREN=448, 
		BOOLEAN=449, ISO_DATETIME=450, STRING_VALUE=451, IDENTIFIER=452, INTEGER=453, 
		FLOAT=454, WS=455, NEWLINE=456, COMMENT=457, BLOCK_COMMENT=458;
	public static final int
		RULE_hexCampaignMap = 0, RULE_header = 1, RULE_headerField = 2, RULE_titleField = 3, 
		RULE_createdField = 4, RULE_campaignField = 5, RULE_scaleField = 6, RULE_seasonField = 7, 
		RULE_dateField = 8, RULE_mapDefinition = 9, RULE_coordinateSystemDef = 10, 
		RULE_coordinateType = 11, RULE_widthDef = 12, RULE_heightDef = 13, RULE_hexGrid = 14, 
		RULE_hexRow = 15, RULE_hexCell = 16, RULE_terrainCode = 17, RULE_pointsOfInterest = 18, 
		RULE_poiEntry = 19, RULE_poiAttributes = 20, RULE_poiAttribute = 21, RULE_poiTypeAttr = 22, 
		RULE_poiType = 23, RULE_poiCategoryAttr = 24, RULE_poiCategory = 25, RULE_visibilityDistanceAttr = 26, 
		RULE_interactableAttr = 27, RULE_dangerRatingAttr = 28, RULE_discoveryDCAttr = 29, 
		RULE_lootTableAttr = 30, RULE_inhabitantsAttr = 31, RULE_sizeScaleAttr = 32, 
		RULE_sizeScale = 33, RULE_notableFeatureAttr = 34, RULE_questHooksAttr = 35, 
		RULE_secretsAttr = 36, RULE_locations = 37, RULE_locationEntry = 38, RULE_locationAttributes = 39, 
		RULE_locationAttribute = 40, RULE_nameAttr = 41, RULE_descriptionAttr = 42, 
		RULE_populationAttr = 43, RULE_notableNPCsAttr = 44, RULE_questsAttr = 45, 
		RULE_servicesAttr = 46, RULE_dangerLevelAttr = 47, RULE_factionControlAttr = 48, 
		RULE_accessibilityAttr = 49, RULE_resourcesAttr = 50, RULE_magicalPropertiesAttr = 51, 
		RULE_historyAttr = 52, RULE_rumorAttr = 53, RULE_blockers = 54, RULE_blockerEntry = 55, 
		RULE_blockerAttributes = 56, RULE_blockerAttribute = 57, RULE_blockerTypeAttr = 58, 
		RULE_blockerType = 59, RULE_directionsAttr = 60, RULE_direction = 61, 
		RULE_passConditionsAttr = 62, RULE_passCondition = 63, RULE_severityAttr = 64, 
		RULE_severityLevel = 65, RULE_bypassMethodsAttr = 66, RULE_connections = 67, 
		RULE_connectionEntry = 68, RULE_connectionAttributes = 69, RULE_fromAttr = 70, 
		RULE_toAttr = 71, RULE_connectionAttribute = 72, RULE_travelTimeAttr = 73, 
		RULE_difficultyAttr = 74, RULE_conditionAttr = 75, RULE_encounterRateAttr = 76, 
		RULE_events = 77, RULE_eventEntry = 78, RULE_eventAttributes = 79, RULE_eventAttribute = 80, 
		RULE_eventTypeAttr = 81, RULE_eventType = 82, RULE_triggerAttr = 83, RULE_triggerType = 84, 
		RULE_scheduledTimeAttr = 85, RULE_durationAttr = 86, RULE_frequencyAttr = 87, 
		RULE_conditionsAttr = 88, RULE_effectsAttr = 89, RULE_outcomeAttr = 90, 
		RULE_repeatingAttr = 91, RULE_questRelatedAttr = 92, RULE_participantsAttr = 93, 
		RULE_weather = 94, RULE_weatherEntry = 95, RULE_weatherAttributes = 96, 
		RULE_weatherAttribute = 97, RULE_weatherTypeAttr = 98, RULE_weatherType = 99, 
		RULE_seasonAttr = 100, RULE_season = 101, RULE_intensityAttr = 102, RULE_travelImpactAttr = 103, 
		RULE_visibilityImpactAttr = 104, RULE_encounterModifierAttr = 105, RULE_damageAttr = 106, 
		RULE_specialEffectsAttr = 107, RULE_resources = 108, RULE_resourceEntry = 109, 
		RULE_resourceAttributes = 110, RULE_resourceAttribute = 111, RULE_resourceTypeAttr = 112, 
		RULE_resourceType = 113, RULE_abundanceAttr = 114, RULE_abundanceLevel = 115, 
		RULE_qualityAttr = 116, RULE_qualityLevel = 117, RULE_harvestDCAttr = 118, 
		RULE_baseValueAttr = 119, RULE_renewableAttr = 120, RULE_seasonalAttr = 121, 
		RULE_ownershipAttr = 122, RULE_extractionMethodAttr = 123, RULE_timeCalendar = 124, 
		RULE_timeCalendarEntry = 125, RULE_timeCalendarAttributes = 126, RULE_timeCalendarAttribute = 127, 
		RULE_currentDateAttr = 128, RULE_currentTimeAttr = 129, RULE_calendarSystemAttr = 130, 
		RULE_monthsAttr = 131, RULE_daysPerMonthAttr = 132, RULE_daysPerWeekAttr = 133, 
		RULE_hoursPerDayAttr = 134, RULE_moonPhasesAttr = 135, RULE_moonPhase = 136, 
		RULE_seasonLengthsAttr = 137, RULE_seasonLength = 138, RULE_specialDatesAttr = 139, 
		RULE_timeFlowRateAttr = 140, RULE_visibility = 141, RULE_visibilityEntry = 142, 
		RULE_visibilityAttributes = 143, RULE_visibilityAttribute = 144, RULE_explorationStatusAttr = 145, 
		RULE_explorationStatus = 146, RULE_knowledgeLevelAttr = 147, RULE_lastVisitedAttr = 148, 
		RULE_mapAccuracyAttr = 149, RULE_rumorsKnownAttr = 150, RULE_hiddenFeaturesAttr = 151, 
		RULE_travelModifiers = 152, RULE_travelModifierEntry = 153, RULE_travelModifierAttributes = 154, 
		RULE_travelModifierAttribute = 155, RULE_movementCostAttr = 156, RULE_roadQualityAttr = 157, 
		RULE_roadQuality = 158, RULE_weatherModifierAttr = 159, RULE_mountedModifierAttr = 160, 
		RULE_vehicleModifierAttr = 161, RULE_magicalModifierAttr = 162, RULE_tacticalInfo = 163, 
		RULE_tacticalEntry = 164, RULE_tacticalAttributes = 165, RULE_tacticalAttribute = 166, 
		RULE_elevationAttr = 167, RULE_coverTypeAttr = 168, RULE_coverType = 169, 
		RULE_chokepointAttr = 170, RULE_defensivePositionAttr = 171, RULE_lineOfSightAttr = 172, 
		RULE_ambushSitesAttr = 173, RULE_strategicValueAttr = 174, RULE_magicalFeatures = 175, 
		RULE_magicalFeatureEntry = 176, RULE_magicalFeatureAttributes = 177, RULE_magicalFeatureAttribute = 178, 
		RULE_magicalFeatureTypeAttr = 179, RULE_magicalFeatureType = 180, RULE_magicIntensityAttr = 181, 
		RULE_magicSchoolAttr = 182, RULE_leyLineConnectionsAttr = 183, RULE_planarInfluenceAttr = 184, 
		RULE_divinePresenceAttr = 185, RULE_arcaneRadiationAttr = 186, RULE_deadMagicAttr = 187, 
		RULE_wildMagicAttr = 188, RULE_metadata = 189, RULE_metadataEntry = 190, 
		RULE_metadataAttributes = 191, RULE_metadataAttribute = 192, RULE_dmNotesAttr = 193, 
		RULE_sessionHistoryAttr = 194, RULE_sessionLog = 195, RULE_playerDiscoveriesAttr = 196, 
		RULE_unresolvedPlotsAttr = 197, RULE_npcsMetAttr = 198, RULE_importantDatesAttr = 199, 
		RULE_tagsAttr = 200, RULE_encounters = 201, RULE_encounterTable = 202, 
		RULE_encounterAttributes = 203, RULE_hexesAttr = 204, RULE_encounterList = 205, 
		RULE_encounterEntry = 206, RULE_factions = 207, RULE_factionEntry = 208, 
		RULE_factionAttributes = 209, RULE_factionAttribute = 210, RULE_territoryAttr = 211, 
		RULE_alignmentAttr = 212, RULE_relationshipsAttr = 213, RULE_relationship = 214, 
		RULE_goalsAttr = 215, RULE_influenceAttr = 216, RULE_regions = 217, RULE_regionEntry = 218, 
		RULE_regionAttributes = 219, RULE_regionAttribute = 220, RULE_bordersAttr = 221, 
		RULE_borderDefinition = 222, RULE_borderProperties = 223, RULE_borderProperty = 224, 
		RULE_regionGroupAttr = 225, RULE_parentRegionAttr = 226, RULE_subRegionsAttr = 227, 
		RULE_terrainTypeAttr = 228, RULE_climateAttr = 229, RULE_rulerAttr = 230, 
		RULE_specialRulesAttr = 231, RULE_coordinate = 232, RULE_typeAttr = 233;
	private static String[] makeRuleNames() {
		return new String[] {
			"hexCampaignMap", "header", "headerField", "titleField", "createdField", 
			"campaignField", "scaleField", "seasonField", "dateField", "mapDefinition", 
			"coordinateSystemDef", "coordinateType", "widthDef", "heightDef", "hexGrid", 
			"hexRow", "hexCell", "terrainCode", "pointsOfInterest", "poiEntry", "poiAttributes", 
			"poiAttribute", "poiTypeAttr", "poiType", "poiCategoryAttr", "poiCategory", 
			"visibilityDistanceAttr", "interactableAttr", "dangerRatingAttr", "discoveryDCAttr", 
			"lootTableAttr", "inhabitantsAttr", "sizeScaleAttr", "sizeScale", "notableFeatureAttr", 
			"questHooksAttr", "secretsAttr", "locations", "locationEntry", "locationAttributes", 
			"locationAttribute", "nameAttr", "descriptionAttr", "populationAttr", 
			"notableNPCsAttr", "questsAttr", "servicesAttr", "dangerLevelAttr", "factionControlAttr", 
			"accessibilityAttr", "resourcesAttr", "magicalPropertiesAttr", "historyAttr", 
			"rumorAttr", "blockers", "blockerEntry", "blockerAttributes", "blockerAttribute", 
			"blockerTypeAttr", "blockerType", "directionsAttr", "direction", "passConditionsAttr", 
			"passCondition", "severityAttr", "severityLevel", "bypassMethodsAttr", 
			"connections", "connectionEntry", "connectionAttributes", "fromAttr", 
			"toAttr", "connectionAttribute", "travelTimeAttr", "difficultyAttr", 
			"conditionAttr", "encounterRateAttr", "events", "eventEntry", "eventAttributes", 
			"eventAttribute", "eventTypeAttr", "eventType", "triggerAttr", "triggerType", 
			"scheduledTimeAttr", "durationAttr", "frequencyAttr", "conditionsAttr", 
			"effectsAttr", "outcomeAttr", "repeatingAttr", "questRelatedAttr", "participantsAttr", 
			"weather", "weatherEntry", "weatherAttributes", "weatherAttribute", "weatherTypeAttr", 
			"weatherType", "seasonAttr", "season", "intensityAttr", "travelImpactAttr", 
			"visibilityImpactAttr", "encounterModifierAttr", "damageAttr", "specialEffectsAttr", 
			"resources", "resourceEntry", "resourceAttributes", "resourceAttribute", 
			"resourceTypeAttr", "resourceType", "abundanceAttr", "abundanceLevel", 
			"qualityAttr", "qualityLevel", "harvestDCAttr", "baseValueAttr", "renewableAttr", 
			"seasonalAttr", "ownershipAttr", "extractionMethodAttr", "timeCalendar", 
			"timeCalendarEntry", "timeCalendarAttributes", "timeCalendarAttribute", 
			"currentDateAttr", "currentTimeAttr", "calendarSystemAttr", "monthsAttr", 
			"daysPerMonthAttr", "daysPerWeekAttr", "hoursPerDayAttr", "moonPhasesAttr", 
			"moonPhase", "seasonLengthsAttr", "seasonLength", "specialDatesAttr", 
			"timeFlowRateAttr", "visibility", "visibilityEntry", "visibilityAttributes", 
			"visibilityAttribute", "explorationStatusAttr", "explorationStatus", 
			"knowledgeLevelAttr", "lastVisitedAttr", "mapAccuracyAttr", "rumorsKnownAttr", 
			"hiddenFeaturesAttr", "travelModifiers", "travelModifierEntry", "travelModifierAttributes", 
			"travelModifierAttribute", "movementCostAttr", "roadQualityAttr", "roadQuality", 
			"weatherModifierAttr", "mountedModifierAttr", "vehicleModifierAttr", 
			"magicalModifierAttr", "tacticalInfo", "tacticalEntry", "tacticalAttributes", 
			"tacticalAttribute", "elevationAttr", "coverTypeAttr", "coverType", "chokepointAttr", 
			"defensivePositionAttr", "lineOfSightAttr", "ambushSitesAttr", "strategicValueAttr", 
			"magicalFeatures", "magicalFeatureEntry", "magicalFeatureAttributes", 
			"magicalFeatureAttribute", "magicalFeatureTypeAttr", "magicalFeatureType", 
			"magicIntensityAttr", "magicSchoolAttr", "leyLineConnectionsAttr", "planarInfluenceAttr", 
			"divinePresenceAttr", "arcaneRadiationAttr", "deadMagicAttr", "wildMagicAttr", 
			"metadata", "metadataEntry", "metadataAttributes", "metadataAttribute", 
			"dmNotesAttr", "sessionHistoryAttr", "sessionLog", "playerDiscoveriesAttr", 
			"unresolvedPlotsAttr", "npcsMetAttr", "importantDatesAttr", "tagsAttr", 
			"encounters", "encounterTable", "encounterAttributes", "hexesAttr", "encounterList", 
			"encounterEntry", "factions", "factionEntry", "factionAttributes", "factionAttribute", 
			"territoryAttr", "alignmentAttr", "relationshipsAttr", "relationship", 
			"goalsAttr", "influenceAttr", "regions", "regionEntry", "regionAttributes", 
			"regionAttribute", "bordersAttr", "borderDefinition", "borderProperties", 
			"borderProperty", "regionGroupAttr", "parentRegionAttr", "subRegionsAttr", 
			"terrainTypeAttr", "climateAttr", "rulerAttr", "specialRulesAttr", "coordinate", 
			"typeAttr"
		};
	}
	public static final String[] ruleNames = makeRuleNames();

	private static String[] makeLiteralNames() {
		return new String[] {
			null, "'Title:'", "'Created:'", "'Campaign:'", "'Scale:'", "'per'", "'hex'", 
			"'Season:'", "'Date:'", "'coordinate_system'", "'offset-odd-r'", "'offset-even-r'", 
			"'axial'", "'cube'", "'width'", "'height'", "'P'", "'F'", "'M'", "'H'", 
			"'D'", "'S'", "'W'", "'R'", "'T'", "'J'", "'C'", "'V'", "'r'", "'d'", 
			"'X'", "'poi_type'", "'landmark-natural'", "'landmark-artificial'", "'ruin-ancient'", 
			"'ruin-recent'", "'ruin-dungeon'", "'ruin-temple'", "'ruin-fortress'", 
			"'ruin-town'", "'structure-bridge'", "'structure-tower'", "'structure-shrine'", 
			"'structure-cairn'", "'structure-standing-stones'", "'structure-camp'", 
			"'natural-cave'", "'natural-spring'", "'natural-grove'", "'natural-clearing'", 
			"'natural-valley'", "'natural-pass'", "'natural-ford'", "'natural-beach'", 
			"'hazard-battlefield'", "'hazard-graveyard'", "'hazard-quicksand'", "'hazard-deadfall'", 
			"'hazard-sinkhole'", "'magical-node'", "'magical-portal'", "'magical-anomaly'", 
			"'magical-seal'", "'resource-mine'", "'resource-quarry'", "'resource-lumber'", 
			"'resource-hunting'", "'resource-fishing'", "'resource-herbs'", "'encounter-lair'", 
			"'encounter-nest'", "'encounter-den'", "'encounter-hive'", "'encounter-ambush'", 
			"'social-crossroads'", "'social-inn'", "'social-market'", "'social-hermit'", 
			"'social-bandit-camp'", "'treasure-cache'", "'treasure-wreck'", "'information-signpost'", 
			"'information-map-stone'", "'information-warning'", "'mystery-artifact'", 
			"'mystery-phenomenon'", "'scenic-vista'", "'waypoint'", "'poi_category'", 
			"'landmark'", "'ruin'", "'structure'", "'natural'", "'hazard'", "'magical'", 
			"'resource'", "'encounter'", "'social'", "'treasure'", "'information'", 
			"'mystery'", "'scenic'", "'travel'", "'visibility_distance'", "'interactable'", 
			"'danger_rating'", "'discovery_dc'", "'loot_table'", "'inhabitants'", 
			"'size_scale'", "'tiny'", "'small'", "'medium'", "'large'", "'huge'", 
			"'gargantuan'", "'colossal'", "'notable_feature'", "'quest_hooks'", "'secrets'", 
			"'name'", "'description'", "'population'", "'notable_npcs'", "'quests'", 
			"'services'", "'danger_level'", "'faction_control'", "'accessibility'", 
			"'resources'", "'magical_properties'", "'history'", "'rumor'", "'blocker_type'", 
			"'cliff'", "'water-deep'", "'water-rapid'", "'chasm'", "'wall-stone'", 
			"'wall-magical'", "'wall-ice'", "'wall-fire'", "'dense-forest'", "'rubble'", 
			"'lava'", "'quicksand'", "'thorns'", "'fog-magical'", "'miasma'", "'guard-tower'", 
			"'gate-locked'", "'portal-inactive'", "'avalanche-zone'", "'cursed-ground'", 
			"'holy-ground'", "'private-property'", "'military-zone'", "'directions'", 
			"'north'", "'northeast'", "'southeast'", "'south'", "'southwest'", "'northwest'", 
			"'all'", "'none'", "'pass_conditions'", "'severity'", "'absolute'", "'extreme'", 
			"'hard'", "'moderate'", "'easy'", "'trivial'", "'bypass_methods'", "'from'", 
			"'to'", "'travel_time'", "'difficulty'", "'condition'", "'encounter_rate'", 
			"'event_type'", "'combat'", "'exploration'", "'weather'", "'natural-disaster'", 
			"'festival'", "'market'", "'quest-start'", "'quest-end'", "'invasion'", 
			"'migration'", "'diplomatic'", "'magical-surge'", "'celestial'", "'ritual'", 
			"'plague'", "'famine'", "'construction'", "'arrival'", "'departure'", 
			"'reveal'", "'betrayal'", "'discovery'", "'ambush'", "'haunting'", "'portal-open'", 
			"'portal-close'", "'prophecy'", "'curse'", "'blessing'", "'auction'", 
			"'tournament'", "'execution'", "'coronation'", "'wedding'", "'funeral'", 
			"'siege'", "'breakthrough'", "'manifestation'", "'transformation'", "'trigger'", 
			"'time-based'", "'player-entry'", "'player-exit'", "'quest-completion'", 
			"'item-obtained'", "'npc-death'", "'faction-change'", "'location-discovered'", 
			"'condition-met'", "'random-roll'", "'manual'", "'scheduled_time'", "'duration'", 
			"'frequency'", "'conditions'", "'effects'", "'outcome'", "'repeating'", 
			"'quest_related'", "'participants'", "'weather_type'", "'clear'", "'cloudy'", 
			"'rain-light'", "'rain-heavy'", "'storm'", "'thunderstorm'", "'snow-light'", 
			"'snow-heavy'", "'blizzard'", "'fog'", "'mist'", "'wind-strong'", "'wind-gale'", 
			"'hail'", "'sleet'", "'heat-wave'", "'cold-snap'", "'sandstorm'", "'hurricane'", 
			"'tornado'", "'magical-storm'", "'season'", "'spring'", "'summer'", "'autumn'", 
			"'winter'", "'intensity'", "'travel_impact'", "'visibility_impact'", 
			"'encounter_modifier'", "'damage'", "'special_effects'", "'resource_type'", 
			"'mineral-iron'", "'mineral-copper'", "'mineral-silver'", "'mineral-gold'", 
			"'mineral-gems'", "'mineral-stone'", "'mineral-coal'", "'mineral-salt'", 
			"'lumber-common'", "'lumber-rare'", "'lumber-magical'", "'food-game'", 
			"'food-fish'", "'food-crops'", "'food-livestock'", "'herb-medicinal'", 
			"'herb-poison'", "'herb-magical'", "'fur-common'", "'fur-rare'", "'water-fresh'", 
			"'water-mineral'", "'magical-components'", "'alchemical-ingredients'", 
			"'abundance'", "'depleted'", "'scarce'", "'limited'", "'abundant'", "'rich'", 
			"'inexhaustible'", "'quality'", "'poor'", "'common'", "'good'", "'excellent'", 
			"'masterwork'", "'legendary'", "'harvest_dc'", "'base_value'", "'renewable'", 
			"'seasonal'", "'ownership'", "'extraction_method'", "'current_date'", 
			"'current_time'", "'calendar_system'", "'months'", "'days_per_month'", 
			"'days_per_week'", "'hours_per_day'", "'moon_phases'", "'season_lengths'", 
			"'special_dates'", "'time_flow_rate'", "'exploration_status'", "'unexplored'", 
			"'heard-rumors'", "'seen-from-distance'", "'passed-through'", "'explored-partially'", 
			"'explored-fully'", "'mapped'", "'knowledge_level'", "'last_visited'", 
			"'map_accuracy'", "'rumors_known'", "'hidden_features'", "'movement_cost'", 
			"'road_quality'", "'trail'", "'poor-road'", "'road'", "'good-road'", 
			"'highway'", "'paved-highway'", "'magical-road'", "'weather_modifier'", 
			"'mounted_modifier'", "'vehicle_modifier'", "'magical_modifier'", "'elevation'", 
			"'cover_type'", "'partial'", "'half'", "'three-quarters'", "'full'", 
			"'superior'", "'chokepoint'", "'defensive_position'", "'line_of_sight'", 
			"'ambush_sites'", "'strategic_value'", "'magical_feature_type'", "'ley-line'", 
			"'ley-nexus'", "'dead-magic-zone'", "'wild-magic-zone'", "'planar-rift'", 
			"'planar-boundary'", "'divine-sanctum'", "'consecrated-ground'", "'desecrated-ground'", 
			"'arcane-wellspring'", "'mana-font'", "'anti-magic-field'", "'teleportation-circle'", 
			"'scrying-blind-spot'", "'temporal-anomaly'", "'dimensional-pocket'", 
			"'magic_intensity'", "'magic_school'", "'ley_line_connections'", "'planar_influence'", 
			"'divine_presence'", "'arcane_radiation'", "'dead_magic'", "'wild_magic'", 
			"'dm_notes'", "'session_history'", "'player_discoveries'", "'unresolved_plots'", 
			"'npcs_met'", "'important_dates'", "'tags'", "'hexes'", "'encounters'", 
			"'territory'", "'alignment'", "'relationships'", "'goals'", "'influence'", 
			"'borders'", "'type'", "'status'", "'crossable'", "'adjacent_region'", 
			"'markers'", "'region_group'", "'parent_region'", "'sub_regions'", "'terrain_type'", 
			"'climate'", "'ruler'", "'special_rules'", null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, "'='", "':'", "','", "'.'", "'?'", "'['", "']'", "'('", "')'"
		};
	}
	private static final String[] _LITERAL_NAMES = makeLiteralNames();
	private static String[] makeSymbolicNames() {
		return new String[] {
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, null, null, null, null, null, null, null, null, null, null, null, 
			null, "HEADER_MARKER", "MAP_DEFINITION_MARKER", "HEX_GRID_MARKER", "LOCATIONS_MARKER", 
			"POI_MARKER", "CONNECTIONS_MARKER", "BLOCKERS_MARKER", "EVENTS_MARKER", 
			"ENCOUNTERS_MARKER", "WEATHER_MARKER", "RESOURCES_MARKER", "TIME_CALENDAR_MARKER", 
			"VISIBILITY_MARKER", "TRAVEL_MODIFIERS_MARKER", "TACTICAL_INFO_MARKER", 
			"MAGICAL_FEATURES_MARKER", "FACTIONS_MARKER", "REGIONS_MARKER", "METADATA_MARKER", 
			"EQUALS", "COLON", "COMMA", "DOT", "QUESTION_MARK", "LBRACKET", "RBRACKET", 
			"LPAREN", "RPAREN", "BOOLEAN", "ISO_DATETIME", "STRING_VALUE", "IDENTIFIER", 
			"INTEGER", "FLOAT", "WS", "NEWLINE", "COMMENT", "BLOCK_COMMENT"
		};
	}
	private static final String[] _SYMBOLIC_NAMES = makeSymbolicNames();
	public static final Vocabulary VOCABULARY = new VocabularyImpl(_LITERAL_NAMES, _SYMBOLIC_NAMES);

	/**
	 * @deprecated Use {@link #VOCABULARY} instead.
	 */
	@Deprecated
	public static final String[] tokenNames;
	static {
		tokenNames = new String[_SYMBOLIC_NAMES.length];
		for (int i = 0; i < tokenNames.length; i++) {
			tokenNames[i] = VOCABULARY.getLiteralName(i);
			if (tokenNames[i] == null) {
				tokenNames[i] = VOCABULARY.getSymbolicName(i);
			}

			if (tokenNames[i] == null) {
				tokenNames[i] = "<INVALID>";
			}
		}
	}

	@Override
	@Deprecated
	public String[] getTokenNames() {
		return tokenNames;
	}

	@Override

	public Vocabulary getVocabulary() {
		return VOCABULARY;
	}

	@Override
	public String getGrammarFileName() { return "HexMap.g4"; }

	@Override
	public String[] getRuleNames() { return ruleNames; }

	@Override
	public String getSerializedATN() { return _serializedATN; }

	@Override
	public ATN getATN() { return _ATN; }

	public HexMapParser(TokenStream input) {
		super(input);
		_interp = new ParserATNSimulator(this,_ATN,_decisionToDFA,_sharedContextCache);
	}

	@SuppressWarnings("CheckReturnValue")
	public static class HexCampaignMapContext extends ParserRuleContext {
		public HeaderContext header() {
			return getRuleContext(HeaderContext.class,0);
		}
		public MapDefinitionContext mapDefinition() {
			return getRuleContext(MapDefinitionContext.class,0);
		}
		public HexGridContext hexGrid() {
			return getRuleContext(HexGridContext.class,0);
		}
		public TerminalNode EOF() { return getToken(HexMapParser.EOF, 0); }
		public LocationsContext locations() {
			return getRuleContext(LocationsContext.class,0);
		}
		public PointsOfInterestContext pointsOfInterest() {
			return getRuleContext(PointsOfInterestContext.class,0);
		}
		public ConnectionsContext connections() {
			return getRuleContext(ConnectionsContext.class,0);
		}
		public BlockersContext blockers() {
			return getRuleContext(BlockersContext.class,0);
		}
		public EventsContext events() {
			return getRuleContext(EventsContext.class,0);
		}
		public EncountersContext encounters() {
			return getRuleContext(EncountersContext.class,0);
		}
		public WeatherContext weather() {
			return getRuleContext(WeatherContext.class,0);
		}
		public ResourcesContext resources() {
			return getRuleContext(ResourcesContext.class,0);
		}
		public TimeCalendarContext timeCalendar() {
			return getRuleContext(TimeCalendarContext.class,0);
		}
		public VisibilityContext visibility() {
			return getRuleContext(VisibilityContext.class,0);
		}
		public TravelModifiersContext travelModifiers() {
			return getRuleContext(TravelModifiersContext.class,0);
		}
		public TacticalInfoContext tacticalInfo() {
			return getRuleContext(TacticalInfoContext.class,0);
		}
		public MagicalFeaturesContext magicalFeatures() {
			return getRuleContext(MagicalFeaturesContext.class,0);
		}
		public FactionsContext factions() {
			return getRuleContext(FactionsContext.class,0);
		}
		public RegionsContext regions() {
			return getRuleContext(RegionsContext.class,0);
		}
		public MetadataContext metadata() {
			return getRuleContext(MetadataContext.class,0);
		}
		public HexCampaignMapContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_hexCampaignMap; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterHexCampaignMap(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitHexCampaignMap(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitHexCampaignMap(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HexCampaignMapContext hexCampaignMap() throws RecognitionException {
		HexCampaignMapContext _localctx = new HexCampaignMapContext(_ctx, getState());
		enterRule(_localctx, 0, RULE_hexCampaignMap);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(468);
			header();
			setState(469);
			mapDefinition();
			setState(470);
			hexGrid();
			setState(472);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==LOCATIONS_MARKER) {
				{
				setState(471);
				locations();
				}
			}

			setState(475);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==POI_MARKER) {
				{
				setState(474);
				pointsOfInterest();
				}
			}

			setState(478);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==CONNECTIONS_MARKER) {
				{
				setState(477);
				connections();
				}
			}

			setState(481);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==BLOCKERS_MARKER) {
				{
				setState(480);
				blockers();
				}
			}

			setState(484);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==EVENTS_MARKER) {
				{
				setState(483);
				events();
				}
			}

			setState(487);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==ENCOUNTERS_MARKER) {
				{
				setState(486);
				encounters();
				}
			}

			setState(490);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==WEATHER_MARKER) {
				{
				setState(489);
				weather();
				}
			}

			setState(493);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==RESOURCES_MARKER) {
				{
				setState(492);
				resources();
				}
			}

			setState(496);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==TIME_CALENDAR_MARKER) {
				{
				setState(495);
				timeCalendar();
				}
			}

			setState(499);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==VISIBILITY_MARKER) {
				{
				setState(498);
				visibility();
				}
			}

			setState(502);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==TRAVEL_MODIFIERS_MARKER) {
				{
				setState(501);
				travelModifiers();
				}
			}

			setState(505);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==TACTICAL_INFO_MARKER) {
				{
				setState(504);
				tacticalInfo();
				}
			}

			setState(508);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==MAGICAL_FEATURES_MARKER) {
				{
				setState(507);
				magicalFeatures();
				}
			}

			setState(511);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==FACTIONS_MARKER) {
				{
				setState(510);
				factions();
				}
			}

			setState(514);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==REGIONS_MARKER) {
				{
				setState(513);
				regions();
				}
			}

			setState(517);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==METADATA_MARKER) {
				{
				setState(516);
				metadata();
				}
			}

			setState(519);
			match(EOF);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class HeaderContext extends ParserRuleContext {
		public TerminalNode HEADER_MARKER() { return getToken(HexMapParser.HEADER_MARKER, 0); }
		public List<HeaderFieldContext> headerField() {
			return getRuleContexts(HeaderFieldContext.class);
		}
		public HeaderFieldContext headerField(int i) {
			return getRuleContext(HeaderFieldContext.class,i);
		}
		public HeaderContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_header; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterHeader(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitHeader(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitHeader(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HeaderContext header() throws RecognitionException {
		HeaderContext _localctx = new HeaderContext(_ctx, getState());
		enterRule(_localctx, 2, RULE_header);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(521);
			match(HEADER_MARKER);
			setState(523); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(522);
				headerField();
				}
				}
				setState(525); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( (((_la) & ~0x3f) == 0 && ((1L << _la) & 414L) != 0) );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class HeaderFieldContext extends ParserRuleContext {
		public TitleFieldContext titleField() {
			return getRuleContext(TitleFieldContext.class,0);
		}
		public CreatedFieldContext createdField() {
			return getRuleContext(CreatedFieldContext.class,0);
		}
		public CampaignFieldContext campaignField() {
			return getRuleContext(CampaignFieldContext.class,0);
		}
		public ScaleFieldContext scaleField() {
			return getRuleContext(ScaleFieldContext.class,0);
		}
		public SeasonFieldContext seasonField() {
			return getRuleContext(SeasonFieldContext.class,0);
		}
		public DateFieldContext dateField() {
			return getRuleContext(DateFieldContext.class,0);
		}
		public HeaderFieldContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_headerField; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterHeaderField(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitHeaderField(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitHeaderField(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HeaderFieldContext headerField() throws RecognitionException {
		HeaderFieldContext _localctx = new HeaderFieldContext(_ctx, getState());
		enterRule(_localctx, 4, RULE_headerField);
		try {
			setState(533);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__0:
				enterOuterAlt(_localctx, 1);
				{
				setState(527);
				titleField();
				}
				break;
			case T__1:
				enterOuterAlt(_localctx, 2);
				{
				setState(528);
				createdField();
				}
				break;
			case T__2:
				enterOuterAlt(_localctx, 3);
				{
				setState(529);
				campaignField();
				}
				break;
			case T__3:
				enterOuterAlt(_localctx, 4);
				{
				setState(530);
				scaleField();
				}
				break;
			case T__6:
				enterOuterAlt(_localctx, 5);
				{
				setState(531);
				seasonField();
				}
				break;
			case T__7:
				enterOuterAlt(_localctx, 6);
				{
				setState(532);
				dateField();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TitleFieldContext extends ParserRuleContext {
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public TitleFieldContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_titleField; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTitleField(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTitleField(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTitleField(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TitleFieldContext titleField() throws RecognitionException {
		TitleFieldContext _localctx = new TitleFieldContext(_ctx, getState());
		enterRule(_localctx, 6, RULE_titleField);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(535);
			match(T__0);
			setState(536);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class CreatedFieldContext extends ParserRuleContext {
		public TerminalNode ISO_DATETIME() { return getToken(HexMapParser.ISO_DATETIME, 0); }
		public CreatedFieldContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_createdField; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterCreatedField(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitCreatedField(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitCreatedField(this);
			else return visitor.visitChildren(this);
		}
	}

	public final CreatedFieldContext createdField() throws RecognitionException {
		CreatedFieldContext _localctx = new CreatedFieldContext(_ctx, getState());
		enterRule(_localctx, 8, RULE_createdField);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(538);
			match(T__1);
			setState(539);
			match(ISO_DATETIME);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class CampaignFieldContext extends ParserRuleContext {
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public CampaignFieldContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_campaignField; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterCampaignField(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitCampaignField(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitCampaignField(this);
			else return visitor.visitChildren(this);
		}
	}

	public final CampaignFieldContext campaignField() throws RecognitionException {
		CampaignFieldContext _localctx = new CampaignFieldContext(_ctx, getState());
		enterRule(_localctx, 10, RULE_campaignField);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(541);
			match(T__2);
			setState(542);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ScaleFieldContext extends ParserRuleContext {
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public ScaleFieldContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_scaleField; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterScaleField(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitScaleField(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitScaleField(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ScaleFieldContext scaleField() throws RecognitionException {
		ScaleFieldContext _localctx = new ScaleFieldContext(_ctx, getState());
		enterRule(_localctx, 12, RULE_scaleField);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(544);
			match(T__3);
			setState(545);
			match(INTEGER);
			setState(546);
			match(IDENTIFIER);
			setState(547);
			match(T__4);
			setState(548);
			match(T__5);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SeasonFieldContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public SeasonFieldContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_seasonField; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSeasonField(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSeasonField(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSeasonField(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SeasonFieldContext seasonField() throws RecognitionException {
		SeasonFieldContext _localctx = new SeasonFieldContext(_ctx, getState());
		enterRule(_localctx, 14, RULE_seasonField);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(550);
			match(T__6);
			setState(551);
			match(IDENTIFIER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DateFieldContext extends ParserRuleContext {
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public DateFieldContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_dateField; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDateField(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDateField(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDateField(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DateFieldContext dateField() throws RecognitionException {
		DateFieldContext _localctx = new DateFieldContext(_ctx, getState());
		enterRule(_localctx, 16, RULE_dateField);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(553);
			match(T__7);
			setState(554);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MapDefinitionContext extends ParserRuleContext {
		public TerminalNode MAP_DEFINITION_MARKER() { return getToken(HexMapParser.MAP_DEFINITION_MARKER, 0); }
		public CoordinateSystemDefContext coordinateSystemDef() {
			return getRuleContext(CoordinateSystemDefContext.class,0);
		}
		public WidthDefContext widthDef() {
			return getRuleContext(WidthDefContext.class,0);
		}
		public HeightDefContext heightDef() {
			return getRuleContext(HeightDefContext.class,0);
		}
		public MapDefinitionContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_mapDefinition; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMapDefinition(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMapDefinition(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMapDefinition(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MapDefinitionContext mapDefinition() throws RecognitionException {
		MapDefinitionContext _localctx = new MapDefinitionContext(_ctx, getState());
		enterRule(_localctx, 18, RULE_mapDefinition);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(556);
			match(MAP_DEFINITION_MARKER);
			setState(557);
			coordinateSystemDef();
			setState(558);
			widthDef();
			setState(559);
			heightDef();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class CoordinateSystemDefContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public CoordinateTypeContext coordinateType() {
			return getRuleContext(CoordinateTypeContext.class,0);
		}
		public CoordinateSystemDefContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_coordinateSystemDef; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterCoordinateSystemDef(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitCoordinateSystemDef(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitCoordinateSystemDef(this);
			else return visitor.visitChildren(this);
		}
	}

	public final CoordinateSystemDefContext coordinateSystemDef() throws RecognitionException {
		CoordinateSystemDefContext _localctx = new CoordinateSystemDefContext(_ctx, getState());
		enterRule(_localctx, 20, RULE_coordinateSystemDef);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(561);
			match(T__8);
			setState(562);
			match(EQUALS);
			setState(563);
			coordinateType();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class CoordinateTypeContext extends ParserRuleContext {
		public CoordinateTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_coordinateType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterCoordinateType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitCoordinateType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitCoordinateType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final CoordinateTypeContext coordinateType() throws RecognitionException {
		CoordinateTypeContext _localctx = new CoordinateTypeContext(_ctx, getState());
		enterRule(_localctx, 22, RULE_coordinateType);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(565);
			_la = _input.LA(1);
			if ( !((((_la) & ~0x3f) == 0 && ((1L << _la) & 15360L) != 0)) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class WidthDefContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public WidthDefContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_widthDef; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterWidthDef(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitWidthDef(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitWidthDef(this);
			else return visitor.visitChildren(this);
		}
	}

	public final WidthDefContext widthDef() throws RecognitionException {
		WidthDefContext _localctx = new WidthDefContext(_ctx, getState());
		enterRule(_localctx, 24, RULE_widthDef);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(567);
			match(T__13);
			setState(568);
			match(EQUALS);
			setState(569);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class HeightDefContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public HeightDefContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_heightDef; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterHeightDef(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitHeightDef(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitHeightDef(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HeightDefContext heightDef() throws RecognitionException {
		HeightDefContext _localctx = new HeightDefContext(_ctx, getState());
		enterRule(_localctx, 26, RULE_heightDef);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(571);
			match(T__14);
			setState(572);
			match(EQUALS);
			setState(573);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class HexGridContext extends ParserRuleContext {
		public TerminalNode HEX_GRID_MARKER() { return getToken(HexMapParser.HEX_GRID_MARKER, 0); }
		public List<HexRowContext> hexRow() {
			return getRuleContexts(HexRowContext.class);
		}
		public HexRowContext hexRow(int i) {
			return getRuleContext(HexRowContext.class,i);
		}
		public HexGridContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_hexGrid; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterHexGrid(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitHexGrid(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitHexGrid(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HexGridContext hexGrid() throws RecognitionException {
		HexGridContext _localctx = new HexGridContext(_ctx, getState());
		enterRule(_localctx, 28, RULE_hexGrid);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(575);
			match(HEX_GRID_MARKER);
			setState(577); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(576);
				hexRow();
				}
				}
				setState(579); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( (((_la) & ~0x3f) == 0 && ((1L << _la) & 2147418112L) != 0) || _la==DOT || _la==QUESTION_MARK );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class HexRowContext extends ParserRuleContext {
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public List<HexCellContext> hexCell() {
			return getRuleContexts(HexCellContext.class);
		}
		public HexCellContext hexCell(int i) {
			return getRuleContext(HexCellContext.class,i);
		}
		public HexRowContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_hexRow; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterHexRow(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitHexRow(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitHexRow(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HexRowContext hexRow() throws RecognitionException {
		HexRowContext _localctx = new HexRowContext(_ctx, getState());
		enterRule(_localctx, 30, RULE_hexRow);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(582); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(581);
				hexCell();
				}
				}
				setState(584); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( (((_la) & ~0x3f) == 0 && ((1L << _la) & 2147418112L) != 0) || _la==DOT || _la==QUESTION_MARK );
			setState(586);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class HexCellContext extends ParserRuleContext {
		public TerminalNode QUESTION_MARK() { return getToken(HexMapParser.QUESTION_MARK, 0); }
		public TerrainCodeContext terrainCode() {
			return getRuleContext(TerrainCodeContext.class,0);
		}
		public HexCellContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_hexCell; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterHexCell(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitHexCell(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitHexCell(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HexCellContext hexCell() throws RecognitionException {
		HexCellContext _localctx = new HexCellContext(_ctx, getState());
		enterRule(_localctx, 32, RULE_hexCell);
		try {
			setState(590);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case QUESTION_MARK:
				enterOuterAlt(_localctx, 1);
				{
				setState(588);
				match(QUESTION_MARK);
				}
				break;
			case T__15:
			case T__16:
			case T__17:
			case T__18:
			case T__19:
			case T__20:
			case T__21:
			case T__22:
			case T__23:
			case T__24:
			case T__25:
			case T__26:
			case T__27:
			case T__28:
			case T__29:
			case DOT:
				enterOuterAlt(_localctx, 2);
				{
				setState(589);
				terrainCode();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TerrainCodeContext extends ParserRuleContext {
		public TerminalNode DOT() { return getToken(HexMapParser.DOT, 0); }
		public TerrainCodeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_terrainCode; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTerrainCode(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTerrainCode(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTerrainCode(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TerrainCodeContext terrainCode() throws RecognitionException {
		TerrainCodeContext _localctx = new TerrainCodeContext(_ctx, getState());
		enterRule(_localctx, 34, RULE_terrainCode);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(592);
			_la = _input.LA(1);
			if ( !((((_la) & ~0x3f) == 0 && ((1L << _la) & 2147418112L) != 0) || _la==DOT) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class PointsOfInterestContext extends ParserRuleContext {
		public TerminalNode POI_MARKER() { return getToken(HexMapParser.POI_MARKER, 0); }
		public List<PoiEntryContext> poiEntry() {
			return getRuleContexts(PoiEntryContext.class);
		}
		public PoiEntryContext poiEntry(int i) {
			return getRuleContext(PoiEntryContext.class,i);
		}
		public PointsOfInterestContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_pointsOfInterest; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterPointsOfInterest(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitPointsOfInterest(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitPointsOfInterest(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PointsOfInterestContext pointsOfInterest() throws RecognitionException {
		PointsOfInterestContext _localctx = new PointsOfInterestContext(_ctx, getState());
		enterRule(_localctx, 36, RULE_pointsOfInterest);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(594);
			match(POI_MARKER);
			setState(596); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(595);
				poiEntry();
				}
				}
				setState(598); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class PoiEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public PoiAttributesContext poiAttributes() {
			return getRuleContext(PoiAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public PoiEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_poiEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterPoiEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitPoiEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitPoiEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PoiEntryContext poiEntry() throws RecognitionException {
		PoiEntryContext _localctx = new PoiEntryContext(_ctx, getState());
		enterRule(_localctx, 38, RULE_poiEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(600);
			match(IDENTIFIER);
			setState(601);
			match(COLON);
			setState(602);
			poiAttributes();
			setState(603);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class PoiAttributesContext extends ParserRuleContext {
		public List<PoiAttributeContext> poiAttribute() {
			return getRuleContexts(PoiAttributeContext.class);
		}
		public PoiAttributeContext poiAttribute(int i) {
			return getRuleContext(PoiAttributeContext.class,i);
		}
		public PoiAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_poiAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterPoiAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitPoiAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitPoiAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PoiAttributesContext poiAttributes() throws RecognitionException {
		PoiAttributesContext _localctx = new PoiAttributesContext(_ctx, getState());
		enterRule(_localctx, 40, RULE_poiAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(606); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(605);
				poiAttribute();
				}
				}
				setState(608); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==T__30 || ((((_la - 88)) & ~0x3f) == 0 && ((1L << (_la - 88)) & 8812740182017L) != 0) || _la==T__178 || _la==INTEGER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class PoiAttributeContext extends ParserRuleContext {
		public NameAttrContext nameAttr() {
			return getRuleContext(NameAttrContext.class,0);
		}
		public PoiTypeAttrContext poiTypeAttr() {
			return getRuleContext(PoiTypeAttrContext.class,0);
		}
		public PoiCategoryAttrContext poiCategoryAttr() {
			return getRuleContext(PoiCategoryAttrContext.class,0);
		}
		public DescriptionAttrContext descriptionAttr() {
			return getRuleContext(DescriptionAttrContext.class,0);
		}
		public CoordinateContext coordinate() {
			return getRuleContext(CoordinateContext.class,0);
		}
		public VisibilityDistanceAttrContext visibilityDistanceAttr() {
			return getRuleContext(VisibilityDistanceAttrContext.class,0);
		}
		public InteractableAttrContext interactableAttr() {
			return getRuleContext(InteractableAttrContext.class,0);
		}
		public DangerRatingAttrContext dangerRatingAttr() {
			return getRuleContext(DangerRatingAttrContext.class,0);
		}
		public DiscoveryDCAttrContext discoveryDCAttr() {
			return getRuleContext(DiscoveryDCAttrContext.class,0);
		}
		public LootTableAttrContext lootTableAttr() {
			return getRuleContext(LootTableAttrContext.class,0);
		}
		public InhabitantsAttrContext inhabitantsAttr() {
			return getRuleContext(InhabitantsAttrContext.class,0);
		}
		public HistoryAttrContext historyAttr() {
			return getRuleContext(HistoryAttrContext.class,0);
		}
		public ConditionAttrContext conditionAttr() {
			return getRuleContext(ConditionAttrContext.class,0);
		}
		public SizeScaleAttrContext sizeScaleAttr() {
			return getRuleContext(SizeScaleAttrContext.class,0);
		}
		public NotableFeatureAttrContext notableFeatureAttr() {
			return getRuleContext(NotableFeatureAttrContext.class,0);
		}
		public QuestHooksAttrContext questHooksAttr() {
			return getRuleContext(QuestHooksAttrContext.class,0);
		}
		public SecretsAttrContext secretsAttr() {
			return getRuleContext(SecretsAttrContext.class,0);
		}
		public PoiAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_poiAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterPoiAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitPoiAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitPoiAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PoiAttributeContext poiAttribute() throws RecognitionException {
		PoiAttributeContext _localctx = new PoiAttributeContext(_ctx, getState());
		enterRule(_localctx, 42, RULE_poiAttribute);
		try {
			setState(627);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__119:
				enterOuterAlt(_localctx, 1);
				{
				setState(610);
				nameAttr();
				}
				break;
			case T__30:
				enterOuterAlt(_localctx, 2);
				{
				setState(611);
				poiTypeAttr();
				}
				break;
			case T__87:
				enterOuterAlt(_localctx, 3);
				{
				setState(612);
				poiCategoryAttr();
				}
				break;
			case T__120:
				enterOuterAlt(_localctx, 4);
				{
				setState(613);
				descriptionAttr();
				}
				break;
			case INTEGER:
				enterOuterAlt(_localctx, 5);
				{
				setState(614);
				coordinate();
				}
				break;
			case T__102:
				enterOuterAlt(_localctx, 6);
				{
				setState(615);
				visibilityDistanceAttr();
				}
				break;
			case T__103:
				enterOuterAlt(_localctx, 7);
				{
				setState(616);
				interactableAttr();
				}
				break;
			case T__104:
				enterOuterAlt(_localctx, 8);
				{
				setState(617);
				dangerRatingAttr();
				}
				break;
			case T__105:
				enterOuterAlt(_localctx, 9);
				{
				setState(618);
				discoveryDCAttr();
				}
				break;
			case T__106:
				enterOuterAlt(_localctx, 10);
				{
				setState(619);
				lootTableAttr();
				}
				break;
			case T__107:
				enterOuterAlt(_localctx, 11);
				{
				setState(620);
				inhabitantsAttr();
				}
				break;
			case T__130:
				enterOuterAlt(_localctx, 12);
				{
				setState(621);
				historyAttr();
				}
				break;
			case T__178:
				enterOuterAlt(_localctx, 13);
				{
				setState(622);
				conditionAttr();
				}
				break;
			case T__108:
				enterOuterAlt(_localctx, 14);
				{
				setState(623);
				sizeScaleAttr();
				}
				break;
			case T__116:
				enterOuterAlt(_localctx, 15);
				{
				setState(624);
				notableFeatureAttr();
				}
				break;
			case T__117:
				enterOuterAlt(_localctx, 16);
				{
				setState(625);
				questHooksAttr();
				}
				break;
			case T__118:
				enterOuterAlt(_localctx, 17);
				{
				setState(626);
				secretsAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class PoiTypeAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public PoiTypeContext poiType() {
			return getRuleContext(PoiTypeContext.class,0);
		}
		public PoiTypeAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_poiTypeAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterPoiTypeAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitPoiTypeAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitPoiTypeAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PoiTypeAttrContext poiTypeAttr() throws RecognitionException {
		PoiTypeAttrContext _localctx = new PoiTypeAttrContext(_ctx, getState());
		enterRule(_localctx, 44, RULE_poiTypeAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(629);
			match(T__30);
			setState(630);
			match(EQUALS);
			setState(631);
			poiType();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class PoiTypeContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public PoiTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_poiType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterPoiType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitPoiType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitPoiType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PoiTypeContext poiType() throws RecognitionException {
		PoiTypeContext _localctx = new PoiTypeContext(_ctx, getState());
		enterRule(_localctx, 46, RULE_poiType);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(633);
			_la = _input.LA(1);
			if ( !(((((_la - 32)) & ~0x3f) == 0 && ((1L << (_la - 32)) & 72057594037927935L) != 0) || _la==IDENTIFIER) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class PoiCategoryAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<PoiCategoryContext> poiCategory() {
			return getRuleContexts(PoiCategoryContext.class);
		}
		public PoiCategoryContext poiCategory(int i) {
			return getRuleContext(PoiCategoryContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public PoiCategoryAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_poiCategoryAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterPoiCategoryAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitPoiCategoryAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitPoiCategoryAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PoiCategoryAttrContext poiCategoryAttr() throws RecognitionException {
		PoiCategoryAttrContext _localctx = new PoiCategoryAttrContext(_ctx, getState());
		enterRule(_localctx, 48, RULE_poiCategoryAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(635);
			match(T__87);
			setState(636);
			match(EQUALS);
			setState(637);
			match(LBRACKET);
			setState(638);
			poiCategory();
			setState(643);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(639);
				match(COMMA);
				setState(640);
				poiCategory();
				}
				}
				setState(645);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(646);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class PoiCategoryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public PoiCategoryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_poiCategory; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterPoiCategory(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitPoiCategory(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitPoiCategory(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PoiCategoryContext poiCategory() throws RecognitionException {
		PoiCategoryContext _localctx = new PoiCategoryContext(_ctx, getState());
		enterRule(_localctx, 50, RULE_poiCategory);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(648);
			_la = _input.LA(1);
			if ( !(((((_la - 89)) & ~0x3f) == 0 && ((1L << (_la - 89)) & 16383L) != 0) || _la==IDENTIFIER) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class VisibilityDistanceAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public VisibilityDistanceAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_visibilityDistanceAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterVisibilityDistanceAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitVisibilityDistanceAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitVisibilityDistanceAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final VisibilityDistanceAttrContext visibilityDistanceAttr() throws RecognitionException {
		VisibilityDistanceAttrContext _localctx = new VisibilityDistanceAttrContext(_ctx, getState());
		enterRule(_localctx, 52, RULE_visibilityDistanceAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(650);
			match(T__102);
			setState(651);
			match(EQUALS);
			setState(652);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class InteractableAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode BOOLEAN() { return getToken(HexMapParser.BOOLEAN, 0); }
		public InteractableAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_interactableAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterInteractableAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitInteractableAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitInteractableAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final InteractableAttrContext interactableAttr() throws RecognitionException {
		InteractableAttrContext _localctx = new InteractableAttrContext(_ctx, getState());
		enterRule(_localctx, 54, RULE_interactableAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(654);
			match(T__103);
			setState(655);
			match(EQUALS);
			setState(656);
			match(BOOLEAN);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DangerRatingAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public DangerRatingAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_dangerRatingAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDangerRatingAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDangerRatingAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDangerRatingAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DangerRatingAttrContext dangerRatingAttr() throws RecognitionException {
		DangerRatingAttrContext _localctx = new DangerRatingAttrContext(_ctx, getState());
		enterRule(_localctx, 56, RULE_dangerRatingAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(658);
			match(T__104);
			setState(659);
			match(EQUALS);
			setState(660);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DiscoveryDCAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public DiscoveryDCAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_discoveryDCAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDiscoveryDCAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDiscoveryDCAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDiscoveryDCAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DiscoveryDCAttrContext discoveryDCAttr() throws RecognitionException {
		DiscoveryDCAttrContext _localctx = new DiscoveryDCAttrContext(_ctx, getState());
		enterRule(_localctx, 58, RULE_discoveryDCAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(662);
			match(T__105);
			setState(663);
			match(EQUALS);
			setState(664);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class LootTableAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public LootTableAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_lootTableAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterLootTableAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitLootTableAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitLootTableAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LootTableAttrContext lootTableAttr() throws RecognitionException {
		LootTableAttrContext _localctx = new LootTableAttrContext(_ctx, getState());
		enterRule(_localctx, 60, RULE_lootTableAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(666);
			match(T__106);
			setState(667);
			match(EQUALS);
			setState(668);
			match(IDENTIFIER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class InhabitantsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public InhabitantsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_inhabitantsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterInhabitantsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitInhabitantsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitInhabitantsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final InhabitantsAttrContext inhabitantsAttr() throws RecognitionException {
		InhabitantsAttrContext _localctx = new InhabitantsAttrContext(_ctx, getState());
		enterRule(_localctx, 62, RULE_inhabitantsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(670);
			match(T__107);
			setState(671);
			match(EQUALS);
			setState(672);
			match(LBRACKET);
			setState(681);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(673);
				match(STRING_VALUE);
				setState(678);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(674);
					match(COMMA);
					setState(675);
					match(STRING_VALUE);
					}
					}
					setState(680);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(683);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SizeScaleAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public SizeScaleContext sizeScale() {
			return getRuleContext(SizeScaleContext.class,0);
		}
		public SizeScaleAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_sizeScaleAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSizeScaleAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSizeScaleAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSizeScaleAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SizeScaleAttrContext sizeScaleAttr() throws RecognitionException {
		SizeScaleAttrContext _localctx = new SizeScaleAttrContext(_ctx, getState());
		enterRule(_localctx, 64, RULE_sizeScaleAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(685);
			match(T__108);
			setState(686);
			match(EQUALS);
			setState(687);
			sizeScale();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SizeScaleContext extends ParserRuleContext {
		public SizeScaleContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_sizeScale; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSizeScale(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSizeScale(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSizeScale(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SizeScaleContext sizeScale() throws RecognitionException {
		SizeScaleContext _localctx = new SizeScaleContext(_ctx, getState());
		enterRule(_localctx, 66, RULE_sizeScale);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(689);
			_la = _input.LA(1);
			if ( !(((((_la - 110)) & ~0x3f) == 0 && ((1L << (_la - 110)) & 127L) != 0)) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class NotableFeatureAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public NotableFeatureAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_notableFeatureAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterNotableFeatureAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitNotableFeatureAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitNotableFeatureAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final NotableFeatureAttrContext notableFeatureAttr() throws RecognitionException {
		NotableFeatureAttrContext _localctx = new NotableFeatureAttrContext(_ctx, getState());
		enterRule(_localctx, 68, RULE_notableFeatureAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(691);
			match(T__116);
			setState(692);
			match(EQUALS);
			setState(693);
			match(LBRACKET);
			setState(702);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(694);
				match(STRING_VALUE);
				setState(699);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(695);
					match(COMMA);
					setState(696);
					match(STRING_VALUE);
					}
					}
					setState(701);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(704);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class QuestHooksAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public QuestHooksAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_questHooksAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterQuestHooksAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitQuestHooksAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitQuestHooksAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final QuestHooksAttrContext questHooksAttr() throws RecognitionException {
		QuestHooksAttrContext _localctx = new QuestHooksAttrContext(_ctx, getState());
		enterRule(_localctx, 70, RULE_questHooksAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(706);
			match(T__117);
			setState(707);
			match(EQUALS);
			setState(708);
			match(LBRACKET);
			setState(717);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(709);
				match(STRING_VALUE);
				setState(714);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(710);
					match(COMMA);
					setState(711);
					match(STRING_VALUE);
					}
					}
					setState(716);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(719);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SecretsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public SecretsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_secretsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSecretsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSecretsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSecretsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SecretsAttrContext secretsAttr() throws RecognitionException {
		SecretsAttrContext _localctx = new SecretsAttrContext(_ctx, getState());
		enterRule(_localctx, 72, RULE_secretsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(721);
			match(T__118);
			setState(722);
			match(EQUALS);
			setState(723);
			match(LBRACKET);
			setState(732);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(724);
				match(STRING_VALUE);
				setState(729);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(725);
					match(COMMA);
					setState(726);
					match(STRING_VALUE);
					}
					}
					setState(731);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(734);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class LocationsContext extends ParserRuleContext {
		public TerminalNode LOCATIONS_MARKER() { return getToken(HexMapParser.LOCATIONS_MARKER, 0); }
		public List<LocationEntryContext> locationEntry() {
			return getRuleContexts(LocationEntryContext.class);
		}
		public LocationEntryContext locationEntry(int i) {
			return getRuleContext(LocationEntryContext.class,i);
		}
		public LocationsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_locations; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterLocations(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitLocations(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitLocations(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LocationsContext locations() throws RecognitionException {
		LocationsContext _localctx = new LocationsContext(_ctx, getState());
		enterRule(_localctx, 74, RULE_locations);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(736);
			match(LOCATIONS_MARKER);
			setState(738); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(737);
				locationEntry();
				}
				}
				setState(740); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class LocationEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public CoordinateContext coordinate() {
			return getRuleContext(CoordinateContext.class,0);
		}
		public LocationAttributesContext locationAttributes() {
			return getRuleContext(LocationAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public LocationEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_locationEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterLocationEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitLocationEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitLocationEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LocationEntryContext locationEntry() throws RecognitionException {
		LocationEntryContext _localctx = new LocationEntryContext(_ctx, getState());
		enterRule(_localctx, 76, RULE_locationEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(742);
			match(IDENTIFIER);
			setState(743);
			match(COLON);
			setState(744);
			coordinate();
			setState(745);
			locationAttributes();
			setState(746);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class LocationAttributesContext extends ParserRuleContext {
		public List<LocationAttributeContext> locationAttribute() {
			return getRuleContexts(LocationAttributeContext.class);
		}
		public LocationAttributeContext locationAttribute(int i) {
			return getRuleContext(LocationAttributeContext.class,i);
		}
		public LocationAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_locationAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterLocationAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitLocationAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitLocationAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LocationAttributesContext locationAttributes() throws RecognitionException {
		LocationAttributesContext _localctx = new LocationAttributesContext(_ctx, getState());
		enterRule(_localctx, 78, RULE_locationAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(749); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(748);
				locationAttribute();
				}
				}
				setState(751); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( ((((_la - 120)) & ~0x3f) == 0 && ((1L << (_la - 120)) & 8191L) != 0) || _la==T__408 );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class LocationAttributeContext extends ParserRuleContext {
		public NameAttrContext nameAttr() {
			return getRuleContext(NameAttrContext.class,0);
		}
		public TypeAttrContext typeAttr() {
			return getRuleContext(TypeAttrContext.class,0);
		}
		public DescriptionAttrContext descriptionAttr() {
			return getRuleContext(DescriptionAttrContext.class,0);
		}
		public PopulationAttrContext populationAttr() {
			return getRuleContext(PopulationAttrContext.class,0);
		}
		public NotableNPCsAttrContext notableNPCsAttr() {
			return getRuleContext(NotableNPCsAttrContext.class,0);
		}
		public QuestsAttrContext questsAttr() {
			return getRuleContext(QuestsAttrContext.class,0);
		}
		public ServicesAttrContext servicesAttr() {
			return getRuleContext(ServicesAttrContext.class,0);
		}
		public DangerLevelAttrContext dangerLevelAttr() {
			return getRuleContext(DangerLevelAttrContext.class,0);
		}
		public FactionControlAttrContext factionControlAttr() {
			return getRuleContext(FactionControlAttrContext.class,0);
		}
		public AccessibilityAttrContext accessibilityAttr() {
			return getRuleContext(AccessibilityAttrContext.class,0);
		}
		public ResourcesAttrContext resourcesAttr() {
			return getRuleContext(ResourcesAttrContext.class,0);
		}
		public MagicalPropertiesAttrContext magicalPropertiesAttr() {
			return getRuleContext(MagicalPropertiesAttrContext.class,0);
		}
		public HistoryAttrContext historyAttr() {
			return getRuleContext(HistoryAttrContext.class,0);
		}
		public RumorAttrContext rumorAttr() {
			return getRuleContext(RumorAttrContext.class,0);
		}
		public LocationAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_locationAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterLocationAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitLocationAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitLocationAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LocationAttributeContext locationAttribute() throws RecognitionException {
		LocationAttributeContext _localctx = new LocationAttributeContext(_ctx, getState());
		enterRule(_localctx, 80, RULE_locationAttribute);
		try {
			setState(767);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__119:
				enterOuterAlt(_localctx, 1);
				{
				setState(753);
				nameAttr();
				}
				break;
			case T__408:
				enterOuterAlt(_localctx, 2);
				{
				setState(754);
				typeAttr();
				}
				break;
			case T__120:
				enterOuterAlt(_localctx, 3);
				{
				setState(755);
				descriptionAttr();
				}
				break;
			case T__121:
				enterOuterAlt(_localctx, 4);
				{
				setState(756);
				populationAttr();
				}
				break;
			case T__122:
				enterOuterAlt(_localctx, 5);
				{
				setState(757);
				notableNPCsAttr();
				}
				break;
			case T__123:
				enterOuterAlt(_localctx, 6);
				{
				setState(758);
				questsAttr();
				}
				break;
			case T__124:
				enterOuterAlt(_localctx, 7);
				{
				setState(759);
				servicesAttr();
				}
				break;
			case T__125:
				enterOuterAlt(_localctx, 8);
				{
				setState(760);
				dangerLevelAttr();
				}
				break;
			case T__126:
				enterOuterAlt(_localctx, 9);
				{
				setState(761);
				factionControlAttr();
				}
				break;
			case T__127:
				enterOuterAlt(_localctx, 10);
				{
				setState(762);
				accessibilityAttr();
				}
				break;
			case T__128:
				enterOuterAlt(_localctx, 11);
				{
				setState(763);
				resourcesAttr();
				}
				break;
			case T__129:
				enterOuterAlt(_localctx, 12);
				{
				setState(764);
				magicalPropertiesAttr();
				}
				break;
			case T__130:
				enterOuterAlt(_localctx, 13);
				{
				setState(765);
				historyAttr();
				}
				break;
			case T__131:
				enterOuterAlt(_localctx, 14);
				{
				setState(766);
				rumorAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class NameAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public NameAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_nameAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterNameAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitNameAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitNameAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final NameAttrContext nameAttr() throws RecognitionException {
		NameAttrContext _localctx = new NameAttrContext(_ctx, getState());
		enterRule(_localctx, 82, RULE_nameAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(769);
			match(T__119);
			setState(770);
			match(EQUALS);
			setState(771);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DescriptionAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public DescriptionAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_descriptionAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDescriptionAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDescriptionAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDescriptionAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DescriptionAttrContext descriptionAttr() throws RecognitionException {
		DescriptionAttrContext _localctx = new DescriptionAttrContext(_ctx, getState());
		enterRule(_localctx, 84, RULE_descriptionAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(773);
			match(T__120);
			setState(774);
			match(EQUALS);
			setState(775);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class PopulationAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public PopulationAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_populationAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterPopulationAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitPopulationAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitPopulationAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PopulationAttrContext populationAttr() throws RecognitionException {
		PopulationAttrContext _localctx = new PopulationAttrContext(_ctx, getState());
		enterRule(_localctx, 86, RULE_populationAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(777);
			match(T__121);
			setState(778);
			match(EQUALS);
			setState(779);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class NotableNPCsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public NotableNPCsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_notableNPCsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterNotableNPCsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitNotableNPCsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitNotableNPCsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final NotableNPCsAttrContext notableNPCsAttr() throws RecognitionException {
		NotableNPCsAttrContext _localctx = new NotableNPCsAttrContext(_ctx, getState());
		enterRule(_localctx, 88, RULE_notableNPCsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(781);
			match(T__122);
			setState(782);
			match(EQUALS);
			setState(783);
			match(LBRACKET);
			setState(792);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(784);
				match(STRING_VALUE);
				setState(789);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(785);
					match(COMMA);
					setState(786);
					match(STRING_VALUE);
					}
					}
					setState(791);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(794);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class QuestsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public QuestsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_questsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterQuestsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitQuestsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitQuestsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final QuestsAttrContext questsAttr() throws RecognitionException {
		QuestsAttrContext _localctx = new QuestsAttrContext(_ctx, getState());
		enterRule(_localctx, 90, RULE_questsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(796);
			match(T__123);
			setState(797);
			match(EQUALS);
			setState(798);
			match(LBRACKET);
			setState(807);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(799);
				match(STRING_VALUE);
				setState(804);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(800);
					match(COMMA);
					setState(801);
					match(STRING_VALUE);
					}
					}
					setState(806);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(809);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ServicesAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public ServicesAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_servicesAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterServicesAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitServicesAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitServicesAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ServicesAttrContext servicesAttr() throws RecognitionException {
		ServicesAttrContext _localctx = new ServicesAttrContext(_ctx, getState());
		enterRule(_localctx, 92, RULE_servicesAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(811);
			match(T__124);
			setState(812);
			match(EQUALS);
			setState(813);
			match(LBRACKET);
			setState(822);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(814);
				match(STRING_VALUE);
				setState(819);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(815);
					match(COMMA);
					setState(816);
					match(STRING_VALUE);
					}
					}
					setState(821);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(824);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DangerLevelAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public DangerLevelAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_dangerLevelAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDangerLevelAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDangerLevelAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDangerLevelAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DangerLevelAttrContext dangerLevelAttr() throws RecognitionException {
		DangerLevelAttrContext _localctx = new DangerLevelAttrContext(_ctx, getState());
		enterRule(_localctx, 94, RULE_dangerLevelAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(826);
			match(T__125);
			setState(827);
			match(EQUALS);
			setState(828);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class FactionControlAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public FactionControlAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_factionControlAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterFactionControlAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitFactionControlAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitFactionControlAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final FactionControlAttrContext factionControlAttr() throws RecognitionException {
		FactionControlAttrContext _localctx = new FactionControlAttrContext(_ctx, getState());
		enterRule(_localctx, 96, RULE_factionControlAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(830);
			match(T__126);
			setState(831);
			match(EQUALS);
			setState(832);
			match(IDENTIFIER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class AccessibilityAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public AccessibilityAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_accessibilityAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterAccessibilityAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitAccessibilityAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitAccessibilityAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final AccessibilityAttrContext accessibilityAttr() throws RecognitionException {
		AccessibilityAttrContext _localctx = new AccessibilityAttrContext(_ctx, getState());
		enterRule(_localctx, 98, RULE_accessibilityAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(834);
			match(T__127);
			setState(835);
			match(EQUALS);
			setState(836);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ResourcesAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public ResourcesAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_resourcesAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterResourcesAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitResourcesAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitResourcesAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ResourcesAttrContext resourcesAttr() throws RecognitionException {
		ResourcesAttrContext _localctx = new ResourcesAttrContext(_ctx, getState());
		enterRule(_localctx, 100, RULE_resourcesAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(838);
			match(T__128);
			setState(839);
			match(EQUALS);
			setState(840);
			match(LBRACKET);
			setState(849);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(841);
				match(STRING_VALUE);
				setState(846);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(842);
					match(COMMA);
					setState(843);
					match(STRING_VALUE);
					}
					}
					setState(848);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(851);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MagicalPropertiesAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public MagicalPropertiesAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_magicalPropertiesAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMagicalPropertiesAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMagicalPropertiesAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMagicalPropertiesAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MagicalPropertiesAttrContext magicalPropertiesAttr() throws RecognitionException {
		MagicalPropertiesAttrContext _localctx = new MagicalPropertiesAttrContext(_ctx, getState());
		enterRule(_localctx, 102, RULE_magicalPropertiesAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(853);
			match(T__129);
			setState(854);
			match(EQUALS);
			setState(855);
			match(LBRACKET);
			setState(864);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(856);
				match(STRING_VALUE);
				setState(861);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(857);
					match(COMMA);
					setState(858);
					match(STRING_VALUE);
					}
					}
					setState(863);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(866);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class HistoryAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public HistoryAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_historyAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterHistoryAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitHistoryAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitHistoryAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HistoryAttrContext historyAttr() throws RecognitionException {
		HistoryAttrContext _localctx = new HistoryAttrContext(_ctx, getState());
		enterRule(_localctx, 104, RULE_historyAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(868);
			match(T__130);
			setState(869);
			match(EQUALS);
			setState(870);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RumorAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public RumorAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_rumorAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterRumorAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitRumorAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitRumorAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RumorAttrContext rumorAttr() throws RecognitionException {
		RumorAttrContext _localctx = new RumorAttrContext(_ctx, getState());
		enterRule(_localctx, 106, RULE_rumorAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(872);
			match(T__131);
			setState(873);
			match(EQUALS);
			setState(874);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class BlockersContext extends ParserRuleContext {
		public TerminalNode BLOCKERS_MARKER() { return getToken(HexMapParser.BLOCKERS_MARKER, 0); }
		public List<BlockerEntryContext> blockerEntry() {
			return getRuleContexts(BlockerEntryContext.class);
		}
		public BlockerEntryContext blockerEntry(int i) {
			return getRuleContext(BlockerEntryContext.class,i);
		}
		public BlockersContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_blockers; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterBlockers(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitBlockers(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitBlockers(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BlockersContext blockers() throws RecognitionException {
		BlockersContext _localctx = new BlockersContext(_ctx, getState());
		enterRule(_localctx, 108, RULE_blockers);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(876);
			match(BLOCKERS_MARKER);
			setState(878); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(877);
				blockerEntry();
				}
				}
				setState(880); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class BlockerEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public BlockerAttributesContext blockerAttributes() {
			return getRuleContext(BlockerAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public BlockerEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_blockerEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterBlockerEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitBlockerEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitBlockerEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BlockerEntryContext blockerEntry() throws RecognitionException {
		BlockerEntryContext _localctx = new BlockerEntryContext(_ctx, getState());
		enterRule(_localctx, 110, RULE_blockerEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(882);
			match(IDENTIFIER);
			setState(883);
			match(COLON);
			setState(884);
			blockerAttributes();
			setState(885);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class BlockerAttributesContext extends ParserRuleContext {
		public List<BlockerAttributeContext> blockerAttribute() {
			return getRuleContexts(BlockerAttributeContext.class);
		}
		public BlockerAttributeContext blockerAttribute(int i) {
			return getRuleContext(BlockerAttributeContext.class,i);
		}
		public BlockerAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_blockerAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterBlockerAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitBlockerAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitBlockerAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BlockerAttributesContext blockerAttributes() throws RecognitionException {
		BlockerAttributesContext _localctx = new BlockerAttributesContext(_ctx, getState());
		enterRule(_localctx, 112, RULE_blockerAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(888); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(887);
				blockerAttribute();
				}
				}
				setState(890); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( ((((_la - 120)) & ~0x3f) == 0 && ((1L << (_la - 120)) & 18225642180976643L) != 0) || _la==T__400 );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class BlockerAttributeContext extends ParserRuleContext {
		public NameAttrContext nameAttr() {
			return getRuleContext(NameAttrContext.class,0);
		}
		public BlockerTypeAttrContext blockerTypeAttr() {
			return getRuleContext(BlockerTypeAttrContext.class,0);
		}
		public DescriptionAttrContext descriptionAttr() {
			return getRuleContext(DescriptionAttrContext.class,0);
		}
		public HexesAttrContext hexesAttr() {
			return getRuleContext(HexesAttrContext.class,0);
		}
		public DirectionsAttrContext directionsAttr() {
			return getRuleContext(DirectionsAttrContext.class,0);
		}
		public PassConditionsAttrContext passConditionsAttr() {
			return getRuleContext(PassConditionsAttrContext.class,0);
		}
		public SeverityAttrContext severityAttr() {
			return getRuleContext(SeverityAttrContext.class,0);
		}
		public BypassMethodsAttrContext bypassMethodsAttr() {
			return getRuleContext(BypassMethodsAttrContext.class,0);
		}
		public BlockerAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_blockerAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterBlockerAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitBlockerAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitBlockerAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BlockerAttributeContext blockerAttribute() throws RecognitionException {
		BlockerAttributeContext _localctx = new BlockerAttributeContext(_ctx, getState());
		enterRule(_localctx, 114, RULE_blockerAttribute);
		try {
			setState(900);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__119:
				enterOuterAlt(_localctx, 1);
				{
				setState(892);
				nameAttr();
				}
				break;
			case T__132:
				enterOuterAlt(_localctx, 2);
				{
				setState(893);
				blockerTypeAttr();
				}
				break;
			case T__120:
				enterOuterAlt(_localctx, 3);
				{
				setState(894);
				descriptionAttr();
				}
				break;
			case T__400:
				enterOuterAlt(_localctx, 4);
				{
				setState(895);
				hexesAttr();
				}
				break;
			case T__156:
				enterOuterAlt(_localctx, 5);
				{
				setState(896);
				directionsAttr();
				}
				break;
			case T__165:
				enterOuterAlt(_localctx, 6);
				{
				setState(897);
				passConditionsAttr();
				}
				break;
			case T__166:
				enterOuterAlt(_localctx, 7);
				{
				setState(898);
				severityAttr();
				}
				break;
			case T__173:
				enterOuterAlt(_localctx, 8);
				{
				setState(899);
				bypassMethodsAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class BlockerTypeAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public BlockerTypeContext blockerType() {
			return getRuleContext(BlockerTypeContext.class,0);
		}
		public BlockerTypeAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_blockerTypeAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterBlockerTypeAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitBlockerTypeAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitBlockerTypeAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BlockerTypeAttrContext blockerTypeAttr() throws RecognitionException {
		BlockerTypeAttrContext _localctx = new BlockerTypeAttrContext(_ctx, getState());
		enterRule(_localctx, 116, RULE_blockerTypeAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(902);
			match(T__132);
			setState(903);
			match(EQUALS);
			setState(904);
			blockerType();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class BlockerTypeContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public BlockerTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_blockerType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterBlockerType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitBlockerType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitBlockerType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BlockerTypeContext blockerType() throws RecognitionException {
		BlockerTypeContext _localctx = new BlockerTypeContext(_ctx, getState());
		enterRule(_localctx, 118, RULE_blockerType);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(906);
			_la = _input.LA(1);
			if ( !(((((_la - 134)) & ~0x3f) == 0 && ((1L << (_la - 134)) & 8388607L) != 0) || _la==IDENTIFIER) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DirectionsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<DirectionContext> direction() {
			return getRuleContexts(DirectionContext.class);
		}
		public DirectionContext direction(int i) {
			return getRuleContext(DirectionContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public DirectionsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_directionsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDirectionsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDirectionsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDirectionsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DirectionsAttrContext directionsAttr() throws RecognitionException {
		DirectionsAttrContext _localctx = new DirectionsAttrContext(_ctx, getState());
		enterRule(_localctx, 120, RULE_directionsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(908);
			match(T__156);
			setState(909);
			match(EQUALS);
			setState(910);
			match(LBRACKET);
			setState(911);
			direction();
			setState(916);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(912);
				match(COMMA);
				setState(913);
				direction();
				}
				}
				setState(918);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(919);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DirectionContext extends ParserRuleContext {
		public DirectionContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_direction; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDirection(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDirection(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDirection(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DirectionContext direction() throws RecognitionException {
		DirectionContext _localctx = new DirectionContext(_ctx, getState());
		enterRule(_localctx, 122, RULE_direction);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(921);
			_la = _input.LA(1);
			if ( !(((((_la - 158)) & ~0x3f) == 0 && ((1L << (_la - 158)) & 255L) != 0)) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class PassConditionsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<PassConditionContext> passCondition() {
			return getRuleContexts(PassConditionContext.class);
		}
		public PassConditionContext passCondition(int i) {
			return getRuleContext(PassConditionContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public PassConditionsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_passConditionsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterPassConditionsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitPassConditionsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitPassConditionsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PassConditionsAttrContext passConditionsAttr() throws RecognitionException {
		PassConditionsAttrContext _localctx = new PassConditionsAttrContext(_ctx, getState());
		enterRule(_localctx, 124, RULE_passConditionsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(923);
			match(T__165);
			setState(924);
			match(EQUALS);
			setState(925);
			match(LBRACKET);
			setState(926);
			passCondition();
			setState(931);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(927);
				match(COMMA);
				setState(928);
				passCondition();
				}
				}
				setState(933);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(934);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class PassConditionContext extends ParserRuleContext {
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public PassConditionContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_passCondition; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterPassCondition(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitPassCondition(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitPassCondition(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PassConditionContext passCondition() throws RecognitionException {
		PassConditionContext _localctx = new PassConditionContext(_ctx, getState());
		enterRule(_localctx, 126, RULE_passCondition);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(936);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SeverityAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public SeverityLevelContext severityLevel() {
			return getRuleContext(SeverityLevelContext.class,0);
		}
		public SeverityAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_severityAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSeverityAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSeverityAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSeverityAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SeverityAttrContext severityAttr() throws RecognitionException {
		SeverityAttrContext _localctx = new SeverityAttrContext(_ctx, getState());
		enterRule(_localctx, 128, RULE_severityAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(938);
			match(T__166);
			setState(939);
			match(EQUALS);
			setState(940);
			severityLevel();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SeverityLevelContext extends ParserRuleContext {
		public SeverityLevelContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_severityLevel; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSeverityLevel(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSeverityLevel(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSeverityLevel(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SeverityLevelContext severityLevel() throws RecognitionException {
		SeverityLevelContext _localctx = new SeverityLevelContext(_ctx, getState());
		enterRule(_localctx, 130, RULE_severityLevel);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(942);
			_la = _input.LA(1);
			if ( !(((((_la - 168)) & ~0x3f) == 0 && ((1L << (_la - 168)) & 63L) != 0)) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class BypassMethodsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public BypassMethodsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_bypassMethodsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterBypassMethodsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitBypassMethodsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitBypassMethodsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BypassMethodsAttrContext bypassMethodsAttr() throws RecognitionException {
		BypassMethodsAttrContext _localctx = new BypassMethodsAttrContext(_ctx, getState());
		enterRule(_localctx, 132, RULE_bypassMethodsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(944);
			match(T__173);
			setState(945);
			match(EQUALS);
			setState(946);
			match(LBRACKET);
			setState(955);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(947);
				match(STRING_VALUE);
				setState(952);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(948);
					match(COMMA);
					setState(949);
					match(STRING_VALUE);
					}
					}
					setState(954);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(957);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ConnectionsContext extends ParserRuleContext {
		public TerminalNode CONNECTIONS_MARKER() { return getToken(HexMapParser.CONNECTIONS_MARKER, 0); }
		public List<ConnectionEntryContext> connectionEntry() {
			return getRuleContexts(ConnectionEntryContext.class);
		}
		public ConnectionEntryContext connectionEntry(int i) {
			return getRuleContext(ConnectionEntryContext.class,i);
		}
		public ConnectionsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_connections; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterConnections(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitConnections(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitConnections(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ConnectionsContext connections() throws RecognitionException {
		ConnectionsContext _localctx = new ConnectionsContext(_ctx, getState());
		enterRule(_localctx, 134, RULE_connections);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(959);
			match(CONNECTIONS_MARKER);
			setState(961); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(960);
				connectionEntry();
				}
				}
				setState(963); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ConnectionEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public ConnectionAttributesContext connectionAttributes() {
			return getRuleContext(ConnectionAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public ConnectionEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_connectionEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterConnectionEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitConnectionEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitConnectionEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ConnectionEntryContext connectionEntry() throws RecognitionException {
		ConnectionEntryContext _localctx = new ConnectionEntryContext(_ctx, getState());
		enterRule(_localctx, 136, RULE_connectionEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(965);
			match(IDENTIFIER);
			setState(966);
			match(COLON);
			setState(967);
			connectionAttributes();
			setState(968);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ConnectionAttributesContext extends ParserRuleContext {
		public FromAttrContext fromAttr() {
			return getRuleContext(FromAttrContext.class,0);
		}
		public ToAttrContext toAttr() {
			return getRuleContext(ToAttrContext.class,0);
		}
		public List<ConnectionAttributeContext> connectionAttribute() {
			return getRuleContexts(ConnectionAttributeContext.class);
		}
		public ConnectionAttributeContext connectionAttribute(int i) {
			return getRuleContext(ConnectionAttributeContext.class,i);
		}
		public ConnectionAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_connectionAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterConnectionAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitConnectionAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitConnectionAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ConnectionAttributesContext connectionAttributes() throws RecognitionException {
		ConnectionAttributesContext _localctx = new ConnectionAttributesContext(_ctx, getState());
		enterRule(_localctx, 138, RULE_connectionAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(970);
			fromAttr();
			setState(971);
			toAttr();
			setState(975);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (((((_la - 177)) & ~0x3f) == 0 && ((1L << (_la - 177)) & 15L) != 0) || _la==T__408) {
				{
				{
				setState(972);
				connectionAttribute();
				}
				}
				setState(977);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class FromAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public CoordinateContext coordinate() {
			return getRuleContext(CoordinateContext.class,0);
		}
		public FromAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_fromAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterFromAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitFromAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitFromAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final FromAttrContext fromAttr() throws RecognitionException {
		FromAttrContext _localctx = new FromAttrContext(_ctx, getState());
		enterRule(_localctx, 140, RULE_fromAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(978);
			match(T__174);
			setState(979);
			match(EQUALS);
			setState(980);
			coordinate();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ToAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public CoordinateContext coordinate() {
			return getRuleContext(CoordinateContext.class,0);
		}
		public ToAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_toAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterToAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitToAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitToAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ToAttrContext toAttr() throws RecognitionException {
		ToAttrContext _localctx = new ToAttrContext(_ctx, getState());
		enterRule(_localctx, 142, RULE_toAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(982);
			match(T__175);
			setState(983);
			match(EQUALS);
			setState(984);
			coordinate();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ConnectionAttributeContext extends ParserRuleContext {
		public TypeAttrContext typeAttr() {
			return getRuleContext(TypeAttrContext.class,0);
		}
		public TravelTimeAttrContext travelTimeAttr() {
			return getRuleContext(TravelTimeAttrContext.class,0);
		}
		public DifficultyAttrContext difficultyAttr() {
			return getRuleContext(DifficultyAttrContext.class,0);
		}
		public ConditionAttrContext conditionAttr() {
			return getRuleContext(ConditionAttrContext.class,0);
		}
		public EncounterRateAttrContext encounterRateAttr() {
			return getRuleContext(EncounterRateAttrContext.class,0);
		}
		public ConnectionAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_connectionAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterConnectionAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitConnectionAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitConnectionAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ConnectionAttributeContext connectionAttribute() throws RecognitionException {
		ConnectionAttributeContext _localctx = new ConnectionAttributeContext(_ctx, getState());
		enterRule(_localctx, 144, RULE_connectionAttribute);
		try {
			setState(991);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__408:
				enterOuterAlt(_localctx, 1);
				{
				setState(986);
				typeAttr();
				}
				break;
			case T__176:
				enterOuterAlt(_localctx, 2);
				{
				setState(987);
				travelTimeAttr();
				}
				break;
			case T__177:
				enterOuterAlt(_localctx, 3);
				{
				setState(988);
				difficultyAttr();
				}
				break;
			case T__178:
				enterOuterAlt(_localctx, 4);
				{
				setState(989);
				conditionAttr();
				}
				break;
			case T__179:
				enterOuterAlt(_localctx, 5);
				{
				setState(990);
				encounterRateAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TravelTimeAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TravelTimeAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_travelTimeAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTravelTimeAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTravelTimeAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTravelTimeAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TravelTimeAttrContext travelTimeAttr() throws RecognitionException {
		TravelTimeAttrContext _localctx = new TravelTimeAttrContext(_ctx, getState());
		enterRule(_localctx, 146, RULE_travelTimeAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(993);
			match(T__176);
			setState(994);
			match(EQUALS);
			setState(995);
			match(INTEGER);
			setState(996);
			match(IDENTIFIER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DifficultyAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public DifficultyAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_difficultyAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDifficultyAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDifficultyAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDifficultyAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DifficultyAttrContext difficultyAttr() throws RecognitionException {
		DifficultyAttrContext _localctx = new DifficultyAttrContext(_ctx, getState());
		enterRule(_localctx, 148, RULE_difficultyAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(998);
			match(T__177);
			setState(999);
			match(EQUALS);
			setState(1000);
			match(IDENTIFIER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ConditionAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public ConditionAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_conditionAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterConditionAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitConditionAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitConditionAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ConditionAttrContext conditionAttr() throws RecognitionException {
		ConditionAttrContext _localctx = new ConditionAttrContext(_ctx, getState());
		enterRule(_localctx, 150, RULE_conditionAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1002);
			match(T__178);
			setState(1003);
			match(EQUALS);
			setState(1004);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EncounterRateAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public EncounterRateAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_encounterRateAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterEncounterRateAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitEncounterRateAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitEncounterRateAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EncounterRateAttrContext encounterRateAttr() throws RecognitionException {
		EncounterRateAttrContext _localctx = new EncounterRateAttrContext(_ctx, getState());
		enterRule(_localctx, 152, RULE_encounterRateAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1006);
			match(T__179);
			setState(1007);
			match(EQUALS);
			setState(1008);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EventsContext extends ParserRuleContext {
		public TerminalNode EVENTS_MARKER() { return getToken(HexMapParser.EVENTS_MARKER, 0); }
		public List<EventEntryContext> eventEntry() {
			return getRuleContexts(EventEntryContext.class);
		}
		public EventEntryContext eventEntry(int i) {
			return getRuleContext(EventEntryContext.class,i);
		}
		public EventsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_events; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterEvents(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitEvents(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitEvents(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EventsContext events() throws RecognitionException {
		EventsContext _localctx = new EventsContext(_ctx, getState());
		enterRule(_localctx, 154, RULE_events);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1010);
			match(EVENTS_MARKER);
			setState(1012); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1011);
				eventEntry();
				}
				}
				setState(1014); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EventEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public EventAttributesContext eventAttributes() {
			return getRuleContext(EventAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public EventEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_eventEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterEventEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitEventEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitEventEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EventEntryContext eventEntry() throws RecognitionException {
		EventEntryContext _localctx = new EventEntryContext(_ctx, getState());
		enterRule(_localctx, 156, RULE_eventEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1016);
			match(IDENTIFIER);
			setState(1017);
			match(COLON);
			setState(1018);
			eventAttributes();
			setState(1019);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EventAttributesContext extends ParserRuleContext {
		public List<EventAttributeContext> eventAttribute() {
			return getRuleContexts(EventAttributeContext.class);
		}
		public EventAttributeContext eventAttribute(int i) {
			return getRuleContext(EventAttributeContext.class,i);
		}
		public EventAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_eventAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterEventAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitEventAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitEventAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EventAttributesContext eventAttributes() throws RecognitionException {
		EventAttributesContext _localctx = new EventAttributesContext(_ctx, getState());
		enterRule(_localctx, 158, RULE_eventAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1022); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1021);
				eventAttribute();
				}
				}
				setState(1024); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( ((((_la - 120)) & ~0x3f) == 0 && ((1L << (_la - 120)) & 2305843009213693955L) != 0) || ((((_la - 221)) & ~0x3f) == 0 && ((1L << (_la - 221)) & 2093057L) != 0) || _la==T__400 );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EventAttributeContext extends ParserRuleContext {
		public NameAttrContext nameAttr() {
			return getRuleContext(NameAttrContext.class,0);
		}
		public EventTypeAttrContext eventTypeAttr() {
			return getRuleContext(EventTypeAttrContext.class,0);
		}
		public DescriptionAttrContext descriptionAttr() {
			return getRuleContext(DescriptionAttrContext.class,0);
		}
		public HexesAttrContext hexesAttr() {
			return getRuleContext(HexesAttrContext.class,0);
		}
		public TriggerAttrContext triggerAttr() {
			return getRuleContext(TriggerAttrContext.class,0);
		}
		public ScheduledTimeAttrContext scheduledTimeAttr() {
			return getRuleContext(ScheduledTimeAttrContext.class,0);
		}
		public DurationAttrContext durationAttr() {
			return getRuleContext(DurationAttrContext.class,0);
		}
		public FrequencyAttrContext frequencyAttr() {
			return getRuleContext(FrequencyAttrContext.class,0);
		}
		public ConditionsAttrContext conditionsAttr() {
			return getRuleContext(ConditionsAttrContext.class,0);
		}
		public EffectsAttrContext effectsAttr() {
			return getRuleContext(EffectsAttrContext.class,0);
		}
		public OutcomeAttrContext outcomeAttr() {
			return getRuleContext(OutcomeAttrContext.class,0);
		}
		public RepeatingAttrContext repeatingAttr() {
			return getRuleContext(RepeatingAttrContext.class,0);
		}
		public QuestRelatedAttrContext questRelatedAttr() {
			return getRuleContext(QuestRelatedAttrContext.class,0);
		}
		public ParticipantsAttrContext participantsAttr() {
			return getRuleContext(ParticipantsAttrContext.class,0);
		}
		public EventAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_eventAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterEventAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitEventAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitEventAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EventAttributeContext eventAttribute() throws RecognitionException {
		EventAttributeContext _localctx = new EventAttributeContext(_ctx, getState());
		enterRule(_localctx, 160, RULE_eventAttribute);
		try {
			setState(1040);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__119:
				enterOuterAlt(_localctx, 1);
				{
				setState(1026);
				nameAttr();
				}
				break;
			case T__180:
				enterOuterAlt(_localctx, 2);
				{
				setState(1027);
				eventTypeAttr();
				}
				break;
			case T__120:
				enterOuterAlt(_localctx, 3);
				{
				setState(1028);
				descriptionAttr();
				}
				break;
			case T__400:
				enterOuterAlt(_localctx, 4);
				{
				setState(1029);
				hexesAttr();
				}
				break;
			case T__220:
				enterOuterAlt(_localctx, 5);
				{
				setState(1030);
				triggerAttr();
				}
				break;
			case T__232:
				enterOuterAlt(_localctx, 6);
				{
				setState(1031);
				scheduledTimeAttr();
				}
				break;
			case T__233:
				enterOuterAlt(_localctx, 7);
				{
				setState(1032);
				durationAttr();
				}
				break;
			case T__234:
				enterOuterAlt(_localctx, 8);
				{
				setState(1033);
				frequencyAttr();
				}
				break;
			case T__235:
				enterOuterAlt(_localctx, 9);
				{
				setState(1034);
				conditionsAttr();
				}
				break;
			case T__236:
				enterOuterAlt(_localctx, 10);
				{
				setState(1035);
				effectsAttr();
				}
				break;
			case T__237:
				enterOuterAlt(_localctx, 11);
				{
				setState(1036);
				outcomeAttr();
				}
				break;
			case T__238:
				enterOuterAlt(_localctx, 12);
				{
				setState(1037);
				repeatingAttr();
				}
				break;
			case T__239:
				enterOuterAlt(_localctx, 13);
				{
				setState(1038);
				questRelatedAttr();
				}
				break;
			case T__240:
				enterOuterAlt(_localctx, 14);
				{
				setState(1039);
				participantsAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EventTypeAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public EventTypeContext eventType() {
			return getRuleContext(EventTypeContext.class,0);
		}
		public EventTypeAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_eventTypeAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterEventTypeAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitEventTypeAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitEventTypeAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EventTypeAttrContext eventTypeAttr() throws RecognitionException {
		EventTypeAttrContext _localctx = new EventTypeAttrContext(_ctx, getState());
		enterRule(_localctx, 162, RULE_eventTypeAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1042);
			match(T__180);
			setState(1043);
			match(EQUALS);
			setState(1044);
			eventType();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EventTypeContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public EventTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_eventType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterEventType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitEventType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitEventType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EventTypeContext eventType() throws RecognitionException {
		EventTypeContext _localctx = new EventTypeContext(_ctx, getState());
		enterRule(_localctx, 164, RULE_eventType);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1046);
			_la = _input.LA(1);
			if ( !(_la==T__96 || ((((_la - 182)) & ~0x3f) == 0 && ((1L << (_la - 182)) & 549755813887L) != 0) || _la==IDENTIFIER) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TriggerAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TriggerTypeContext triggerType() {
			return getRuleContext(TriggerTypeContext.class,0);
		}
		public TriggerAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_triggerAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTriggerAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTriggerAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTriggerAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TriggerAttrContext triggerAttr() throws RecognitionException {
		TriggerAttrContext _localctx = new TriggerAttrContext(_ctx, getState());
		enterRule(_localctx, 166, RULE_triggerAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1048);
			match(T__220);
			setState(1049);
			match(EQUALS);
			setState(1050);
			triggerType();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TriggerTypeContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TriggerTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_triggerType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTriggerType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTriggerType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTriggerType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TriggerTypeContext triggerType() throws RecognitionException {
		TriggerTypeContext _localctx = new TriggerTypeContext(_ctx, getState());
		enterRule(_localctx, 168, RULE_triggerType);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1052);
			_la = _input.LA(1);
			if ( !(((((_la - 222)) & ~0x3f) == 0 && ((1L << (_la - 222)) & 2047L) != 0) || _la==IDENTIFIER) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ScheduledTimeAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public ScheduledTimeAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_scheduledTimeAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterScheduledTimeAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitScheduledTimeAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitScheduledTimeAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ScheduledTimeAttrContext scheduledTimeAttr() throws RecognitionException {
		ScheduledTimeAttrContext _localctx = new ScheduledTimeAttrContext(_ctx, getState());
		enterRule(_localctx, 170, RULE_scheduledTimeAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1054);
			match(T__232);
			setState(1055);
			match(EQUALS);
			setState(1056);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DurationAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public DurationAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_durationAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDurationAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDurationAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDurationAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DurationAttrContext durationAttr() throws RecognitionException {
		DurationAttrContext _localctx = new DurationAttrContext(_ctx, getState());
		enterRule(_localctx, 172, RULE_durationAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1058);
			match(T__233);
			setState(1059);
			match(EQUALS);
			setState(1060);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class FrequencyAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public FrequencyAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_frequencyAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterFrequencyAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitFrequencyAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitFrequencyAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final FrequencyAttrContext frequencyAttr() throws RecognitionException {
		FrequencyAttrContext _localctx = new FrequencyAttrContext(_ctx, getState());
		enterRule(_localctx, 174, RULE_frequencyAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1062);
			match(T__234);
			setState(1063);
			match(EQUALS);
			setState(1064);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ConditionsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public ConditionsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_conditionsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterConditionsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitConditionsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitConditionsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ConditionsAttrContext conditionsAttr() throws RecognitionException {
		ConditionsAttrContext _localctx = new ConditionsAttrContext(_ctx, getState());
		enterRule(_localctx, 176, RULE_conditionsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1066);
			match(T__235);
			setState(1067);
			match(EQUALS);
			setState(1068);
			match(LBRACKET);
			setState(1077);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(1069);
				match(STRING_VALUE);
				setState(1074);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1070);
					match(COMMA);
					setState(1071);
					match(STRING_VALUE);
					}
					}
					setState(1076);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1079);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EffectsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public EffectsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_effectsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterEffectsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitEffectsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitEffectsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EffectsAttrContext effectsAttr() throws RecognitionException {
		EffectsAttrContext _localctx = new EffectsAttrContext(_ctx, getState());
		enterRule(_localctx, 178, RULE_effectsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1081);
			match(T__236);
			setState(1082);
			match(EQUALS);
			setState(1083);
			match(LBRACKET);
			setState(1092);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(1084);
				match(STRING_VALUE);
				setState(1089);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1085);
					match(COMMA);
					setState(1086);
					match(STRING_VALUE);
					}
					}
					setState(1091);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1094);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class OutcomeAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public OutcomeAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_outcomeAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterOutcomeAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitOutcomeAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitOutcomeAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final OutcomeAttrContext outcomeAttr() throws RecognitionException {
		OutcomeAttrContext _localctx = new OutcomeAttrContext(_ctx, getState());
		enterRule(_localctx, 180, RULE_outcomeAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1096);
			match(T__237);
			setState(1097);
			match(EQUALS);
			setState(1098);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RepeatingAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode BOOLEAN() { return getToken(HexMapParser.BOOLEAN, 0); }
		public RepeatingAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_repeatingAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterRepeatingAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitRepeatingAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitRepeatingAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RepeatingAttrContext repeatingAttr() throws RecognitionException {
		RepeatingAttrContext _localctx = new RepeatingAttrContext(_ctx, getState());
		enterRule(_localctx, 182, RULE_repeatingAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1100);
			match(T__238);
			setState(1101);
			match(EQUALS);
			setState(1102);
			match(BOOLEAN);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class QuestRelatedAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> IDENTIFIER() { return getTokens(HexMapParser.IDENTIFIER); }
		public TerminalNode IDENTIFIER(int i) {
			return getToken(HexMapParser.IDENTIFIER, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public QuestRelatedAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_questRelatedAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterQuestRelatedAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitQuestRelatedAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitQuestRelatedAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final QuestRelatedAttrContext questRelatedAttr() throws RecognitionException {
		QuestRelatedAttrContext _localctx = new QuestRelatedAttrContext(_ctx, getState());
		enterRule(_localctx, 184, RULE_questRelatedAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1104);
			match(T__239);
			setState(1105);
			match(EQUALS);
			setState(1106);
			match(LBRACKET);
			setState(1115);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==IDENTIFIER) {
				{
				setState(1107);
				match(IDENTIFIER);
				setState(1112);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1108);
					match(COMMA);
					setState(1109);
					match(IDENTIFIER);
					}
					}
					setState(1114);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1117);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ParticipantsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public ParticipantsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_participantsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterParticipantsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitParticipantsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitParticipantsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ParticipantsAttrContext participantsAttr() throws RecognitionException {
		ParticipantsAttrContext _localctx = new ParticipantsAttrContext(_ctx, getState());
		enterRule(_localctx, 186, RULE_participantsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1119);
			match(T__240);
			setState(1120);
			match(EQUALS);
			setState(1121);
			match(LBRACKET);
			setState(1130);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(1122);
				match(STRING_VALUE);
				setState(1127);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1123);
					match(COMMA);
					setState(1124);
					match(STRING_VALUE);
					}
					}
					setState(1129);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1132);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class WeatherContext extends ParserRuleContext {
		public TerminalNode WEATHER_MARKER() { return getToken(HexMapParser.WEATHER_MARKER, 0); }
		public List<WeatherEntryContext> weatherEntry() {
			return getRuleContexts(WeatherEntryContext.class);
		}
		public WeatherEntryContext weatherEntry(int i) {
			return getRuleContext(WeatherEntryContext.class,i);
		}
		public WeatherContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_weather; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterWeather(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitWeather(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitWeather(this);
			else return visitor.visitChildren(this);
		}
	}

	public final WeatherContext weather() throws RecognitionException {
		WeatherContext _localctx = new WeatherContext(_ctx, getState());
		enterRule(_localctx, 188, RULE_weather);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1134);
			match(WEATHER_MARKER);
			setState(1136); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1135);
				weatherEntry();
				}
				}
				setState(1138); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class WeatherEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public WeatherAttributesContext weatherAttributes() {
			return getRuleContext(WeatherAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public WeatherEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_weatherEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterWeatherEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitWeatherEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitWeatherEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final WeatherEntryContext weatherEntry() throws RecognitionException {
		WeatherEntryContext _localctx = new WeatherEntryContext(_ctx, getState());
		enterRule(_localctx, 190, RULE_weatherEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1140);
			match(IDENTIFIER);
			setState(1141);
			match(COLON);
			setState(1142);
			weatherAttributes();
			setState(1143);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class WeatherAttributesContext extends ParserRuleContext {
		public List<WeatherAttributeContext> weatherAttribute() {
			return getRuleContexts(WeatherAttributeContext.class);
		}
		public WeatherAttributeContext weatherAttribute(int i) {
			return getRuleContext(WeatherAttributeContext.class,i);
		}
		public WeatherAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_weatherAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterWeatherAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitWeatherAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitWeatherAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final WeatherAttributesContext weatherAttributes() throws RecognitionException {
		WeatherAttributesContext _localctx = new WeatherAttributesContext(_ctx, getState());
		enterRule(_localctx, 192, RULE_weatherAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1146); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1145);
				weatherAttribute();
				}
				}
				setState(1148); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==T__119 || ((((_la - 234)) & ~0x3f) == 0 && ((1L << (_la - 234)) & 2165737259265L) != 0) || _la==T__400 );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class WeatherAttributeContext extends ParserRuleContext {
		public NameAttrContext nameAttr() {
			return getRuleContext(NameAttrContext.class,0);
		}
		public WeatherTypeAttrContext weatherTypeAttr() {
			return getRuleContext(WeatherTypeAttrContext.class,0);
		}
		public HexesAttrContext hexesAttr() {
			return getRuleContext(HexesAttrContext.class,0);
		}
		public SeasonAttrContext seasonAttr() {
			return getRuleContext(SeasonAttrContext.class,0);
		}
		public DurationAttrContext durationAttr() {
			return getRuleContext(DurationAttrContext.class,0);
		}
		public IntensityAttrContext intensityAttr() {
			return getRuleContext(IntensityAttrContext.class,0);
		}
		public TravelImpactAttrContext travelImpactAttr() {
			return getRuleContext(TravelImpactAttrContext.class,0);
		}
		public VisibilityImpactAttrContext visibilityImpactAttr() {
			return getRuleContext(VisibilityImpactAttrContext.class,0);
		}
		public EncounterModifierAttrContext encounterModifierAttr() {
			return getRuleContext(EncounterModifierAttrContext.class,0);
		}
		public DamageAttrContext damageAttr() {
			return getRuleContext(DamageAttrContext.class,0);
		}
		public SpecialEffectsAttrContext specialEffectsAttr() {
			return getRuleContext(SpecialEffectsAttrContext.class,0);
		}
		public WeatherAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_weatherAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterWeatherAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitWeatherAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitWeatherAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final WeatherAttributeContext weatherAttribute() throws RecognitionException {
		WeatherAttributeContext _localctx = new WeatherAttributeContext(_ctx, getState());
		enterRule(_localctx, 194, RULE_weatherAttribute);
		try {
			setState(1161);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__119:
				enterOuterAlt(_localctx, 1);
				{
				setState(1150);
				nameAttr();
				}
				break;
			case T__241:
				enterOuterAlt(_localctx, 2);
				{
				setState(1151);
				weatherTypeAttr();
				}
				break;
			case T__400:
				enterOuterAlt(_localctx, 3);
				{
				setState(1152);
				hexesAttr();
				}
				break;
			case T__263:
				enterOuterAlt(_localctx, 4);
				{
				setState(1153);
				seasonAttr();
				}
				break;
			case T__233:
				enterOuterAlt(_localctx, 5);
				{
				setState(1154);
				durationAttr();
				}
				break;
			case T__268:
				enterOuterAlt(_localctx, 6);
				{
				setState(1155);
				intensityAttr();
				}
				break;
			case T__269:
				enterOuterAlt(_localctx, 7);
				{
				setState(1156);
				travelImpactAttr();
				}
				break;
			case T__270:
				enterOuterAlt(_localctx, 8);
				{
				setState(1157);
				visibilityImpactAttr();
				}
				break;
			case T__271:
				enterOuterAlt(_localctx, 9);
				{
				setState(1158);
				encounterModifierAttr();
				}
				break;
			case T__272:
				enterOuterAlt(_localctx, 10);
				{
				setState(1159);
				damageAttr();
				}
				break;
			case T__273:
				enterOuterAlt(_localctx, 11);
				{
				setState(1160);
				specialEffectsAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class WeatherTypeAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public WeatherTypeContext weatherType() {
			return getRuleContext(WeatherTypeContext.class,0);
		}
		public WeatherTypeAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_weatherTypeAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterWeatherTypeAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitWeatherTypeAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitWeatherTypeAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final WeatherTypeAttrContext weatherTypeAttr() throws RecognitionException {
		WeatherTypeAttrContext _localctx = new WeatherTypeAttrContext(_ctx, getState());
		enterRule(_localctx, 196, RULE_weatherTypeAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1163);
			match(T__241);
			setState(1164);
			match(EQUALS);
			setState(1165);
			weatherType();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class WeatherTypeContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public WeatherTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_weatherType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterWeatherType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitWeatherType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitWeatherType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final WeatherTypeContext weatherType() throws RecognitionException {
		WeatherTypeContext _localctx = new WeatherTypeContext(_ctx, getState());
		enterRule(_localctx, 198, RULE_weatherType);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1167);
			_la = _input.LA(1);
			if ( !(((((_la - 243)) & ~0x3f) == 0 && ((1L << (_la - 243)) & 2097151L) != 0) || _la==IDENTIFIER) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SeasonAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<SeasonContext> season() {
			return getRuleContexts(SeasonContext.class);
		}
		public SeasonContext season(int i) {
			return getRuleContext(SeasonContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public SeasonAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_seasonAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSeasonAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSeasonAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSeasonAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SeasonAttrContext seasonAttr() throws RecognitionException {
		SeasonAttrContext _localctx = new SeasonAttrContext(_ctx, getState());
		enterRule(_localctx, 200, RULE_seasonAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1169);
			match(T__263);
			setState(1170);
			match(EQUALS);
			setState(1171);
			match(LBRACKET);
			setState(1172);
			season();
			setState(1177);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(1173);
				match(COMMA);
				setState(1174);
				season();
				}
				}
				setState(1179);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(1180);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SeasonContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public SeasonContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_season; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSeason(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSeason(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSeason(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SeasonContext season() throws RecognitionException {
		SeasonContext _localctx = new SeasonContext(_ctx, getState());
		enterRule(_localctx, 202, RULE_season);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1182);
			_la = _input.LA(1);
			if ( !(_la==T__163 || ((((_la - 265)) & ~0x3f) == 0 && ((1L << (_la - 265)) & 15L) != 0) || _la==IDENTIFIER) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class IntensityAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public IntensityAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_intensityAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterIntensityAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitIntensityAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitIntensityAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final IntensityAttrContext intensityAttr() throws RecognitionException {
		IntensityAttrContext _localctx = new IntensityAttrContext(_ctx, getState());
		enterRule(_localctx, 204, RULE_intensityAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1184);
			match(T__268);
			setState(1185);
			match(EQUALS);
			setState(1186);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TravelImpactAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public TravelImpactAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_travelImpactAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTravelImpactAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTravelImpactAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTravelImpactAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TravelImpactAttrContext travelImpactAttr() throws RecognitionException {
		TravelImpactAttrContext _localctx = new TravelImpactAttrContext(_ctx, getState());
		enterRule(_localctx, 206, RULE_travelImpactAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1188);
			match(T__269);
			setState(1189);
			match(EQUALS);
			setState(1190);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class VisibilityImpactAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public VisibilityImpactAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_visibilityImpactAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterVisibilityImpactAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitVisibilityImpactAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitVisibilityImpactAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final VisibilityImpactAttrContext visibilityImpactAttr() throws RecognitionException {
		VisibilityImpactAttrContext _localctx = new VisibilityImpactAttrContext(_ctx, getState());
		enterRule(_localctx, 208, RULE_visibilityImpactAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1192);
			match(T__270);
			setState(1193);
			match(EQUALS);
			setState(1194);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EncounterModifierAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public EncounterModifierAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_encounterModifierAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterEncounterModifierAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitEncounterModifierAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitEncounterModifierAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EncounterModifierAttrContext encounterModifierAttr() throws RecognitionException {
		EncounterModifierAttrContext _localctx = new EncounterModifierAttrContext(_ctx, getState());
		enterRule(_localctx, 210, RULE_encounterModifierAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1196);
			match(T__271);
			setState(1197);
			match(EQUALS);
			setState(1198);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DamageAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public DamageAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_damageAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDamageAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDamageAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDamageAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DamageAttrContext damageAttr() throws RecognitionException {
		DamageAttrContext _localctx = new DamageAttrContext(_ctx, getState());
		enterRule(_localctx, 212, RULE_damageAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1200);
			match(T__272);
			setState(1201);
			match(EQUALS);
			setState(1202);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SpecialEffectsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public SpecialEffectsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_specialEffectsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSpecialEffectsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSpecialEffectsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSpecialEffectsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SpecialEffectsAttrContext specialEffectsAttr() throws RecognitionException {
		SpecialEffectsAttrContext _localctx = new SpecialEffectsAttrContext(_ctx, getState());
		enterRule(_localctx, 214, RULE_specialEffectsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1204);
			match(T__273);
			setState(1205);
			match(EQUALS);
			setState(1206);
			match(LBRACKET);
			setState(1215);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(1207);
				match(STRING_VALUE);
				setState(1212);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1208);
					match(COMMA);
					setState(1209);
					match(STRING_VALUE);
					}
					}
					setState(1214);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1217);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ResourcesContext extends ParserRuleContext {
		public TerminalNode RESOURCES_MARKER() { return getToken(HexMapParser.RESOURCES_MARKER, 0); }
		public List<ResourceEntryContext> resourceEntry() {
			return getRuleContexts(ResourceEntryContext.class);
		}
		public ResourceEntryContext resourceEntry(int i) {
			return getRuleContext(ResourceEntryContext.class,i);
		}
		public ResourcesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_resources; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterResources(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitResources(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitResources(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ResourcesContext resources() throws RecognitionException {
		ResourcesContext _localctx = new ResourcesContext(_ctx, getState());
		enterRule(_localctx, 216, RULE_resources);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1219);
			match(RESOURCES_MARKER);
			setState(1221); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1220);
				resourceEntry();
				}
				}
				setState(1223); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ResourceEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public ResourceAttributesContext resourceAttributes() {
			return getRuleContext(ResourceAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public ResourceEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_resourceEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterResourceEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitResourceEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitResourceEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ResourceEntryContext resourceEntry() throws RecognitionException {
		ResourceEntryContext _localctx = new ResourceEntryContext(_ctx, getState());
		enterRule(_localctx, 218, RULE_resourceEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1225);
			match(IDENTIFIER);
			setState(1226);
			match(COLON);
			setState(1227);
			resourceAttributes();
			setState(1228);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ResourceAttributesContext extends ParserRuleContext {
		public List<ResourceAttributeContext> resourceAttribute() {
			return getRuleContexts(ResourceAttributeContext.class);
		}
		public ResourceAttributeContext resourceAttribute(int i) {
			return getRuleContext(ResourceAttributeContext.class,i);
		}
		public ResourceAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_resourceAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterResourceAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitResourceAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitResourceAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ResourceAttributesContext resourceAttributes() throws RecognitionException {
		ResourceAttributesContext _localctx = new ResourceAttributesContext(_ctx, getState());
		enterRule(_localctx, 220, RULE_resourceAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1231); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1230);
				resourceAttribute();
				}
				}
				setState(1233); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==T__119 || ((((_la - 275)) & ~0x3f) == 0 && ((1L << (_la - 275)) & 34638944796673L) != 0) || _la==T__400 );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ResourceAttributeContext extends ParserRuleContext {
		public NameAttrContext nameAttr() {
			return getRuleContext(NameAttrContext.class,0);
		}
		public ResourceTypeAttrContext resourceTypeAttr() {
			return getRuleContext(ResourceTypeAttrContext.class,0);
		}
		public HexesAttrContext hexesAttr() {
			return getRuleContext(HexesAttrContext.class,0);
		}
		public AbundanceAttrContext abundanceAttr() {
			return getRuleContext(AbundanceAttrContext.class,0);
		}
		public QualityAttrContext qualityAttr() {
			return getRuleContext(QualityAttrContext.class,0);
		}
		public HarvestDCAttrContext harvestDCAttr() {
			return getRuleContext(HarvestDCAttrContext.class,0);
		}
		public BaseValueAttrContext baseValueAttr() {
			return getRuleContext(BaseValueAttrContext.class,0);
		}
		public RenewableAttrContext renewableAttr() {
			return getRuleContext(RenewableAttrContext.class,0);
		}
		public SeasonalAttrContext seasonalAttr() {
			return getRuleContext(SeasonalAttrContext.class,0);
		}
		public OwnershipAttrContext ownershipAttr() {
			return getRuleContext(OwnershipAttrContext.class,0);
		}
		public ExtractionMethodAttrContext extractionMethodAttr() {
			return getRuleContext(ExtractionMethodAttrContext.class,0);
		}
		public ResourceAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_resourceAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterResourceAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitResourceAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitResourceAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ResourceAttributeContext resourceAttribute() throws RecognitionException {
		ResourceAttributeContext _localctx = new ResourceAttributeContext(_ctx, getState());
		enterRule(_localctx, 222, RULE_resourceAttribute);
		try {
			setState(1246);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__119:
				enterOuterAlt(_localctx, 1);
				{
				setState(1235);
				nameAttr();
				}
				break;
			case T__274:
				enterOuterAlt(_localctx, 2);
				{
				setState(1236);
				resourceTypeAttr();
				}
				break;
			case T__400:
				enterOuterAlt(_localctx, 3);
				{
				setState(1237);
				hexesAttr();
				}
				break;
			case T__299:
				enterOuterAlt(_localctx, 4);
				{
				setState(1238);
				abundanceAttr();
				}
				break;
			case T__306:
				enterOuterAlt(_localctx, 5);
				{
				setState(1239);
				qualityAttr();
				}
				break;
			case T__313:
				enterOuterAlt(_localctx, 6);
				{
				setState(1240);
				harvestDCAttr();
				}
				break;
			case T__314:
				enterOuterAlt(_localctx, 7);
				{
				setState(1241);
				baseValueAttr();
				}
				break;
			case T__315:
				enterOuterAlt(_localctx, 8);
				{
				setState(1242);
				renewableAttr();
				}
				break;
			case T__316:
				enterOuterAlt(_localctx, 9);
				{
				setState(1243);
				seasonalAttr();
				}
				break;
			case T__317:
				enterOuterAlt(_localctx, 10);
				{
				setState(1244);
				ownershipAttr();
				}
				break;
			case T__318:
				enterOuterAlt(_localctx, 11);
				{
				setState(1245);
				extractionMethodAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ResourceTypeAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public ResourceTypeContext resourceType() {
			return getRuleContext(ResourceTypeContext.class,0);
		}
		public ResourceTypeAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_resourceTypeAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterResourceTypeAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitResourceTypeAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitResourceTypeAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ResourceTypeAttrContext resourceTypeAttr() throws RecognitionException {
		ResourceTypeAttrContext _localctx = new ResourceTypeAttrContext(_ctx, getState());
		enterRule(_localctx, 224, RULE_resourceTypeAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1248);
			match(T__274);
			setState(1249);
			match(EQUALS);
			setState(1250);
			resourceType();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ResourceTypeContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public ResourceTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_resourceType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterResourceType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitResourceType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitResourceType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ResourceTypeContext resourceType() throws RecognitionException {
		ResourceTypeContext _localctx = new ResourceTypeContext(_ctx, getState());
		enterRule(_localctx, 226, RULE_resourceType);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1252);
			_la = _input.LA(1);
			if ( !(((((_la - 276)) & ~0x3f) == 0 && ((1L << (_la - 276)) & 16777215L) != 0) || _la==IDENTIFIER) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class AbundanceAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public AbundanceLevelContext abundanceLevel() {
			return getRuleContext(AbundanceLevelContext.class,0);
		}
		public AbundanceAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_abundanceAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterAbundanceAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitAbundanceAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitAbundanceAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final AbundanceAttrContext abundanceAttr() throws RecognitionException {
		AbundanceAttrContext _localctx = new AbundanceAttrContext(_ctx, getState());
		enterRule(_localctx, 228, RULE_abundanceAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1254);
			match(T__299);
			setState(1255);
			match(EQUALS);
			setState(1256);
			abundanceLevel();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class AbundanceLevelContext extends ParserRuleContext {
		public AbundanceLevelContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_abundanceLevel; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterAbundanceLevel(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitAbundanceLevel(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitAbundanceLevel(this);
			else return visitor.visitChildren(this);
		}
	}

	public final AbundanceLevelContext abundanceLevel() throws RecognitionException {
		AbundanceLevelContext _localctx = new AbundanceLevelContext(_ctx, getState());
		enterRule(_localctx, 230, RULE_abundanceLevel);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1258);
			_la = _input.LA(1);
			if ( !(_la==T__170 || ((((_la - 301)) & ~0x3f) == 0 && ((1L << (_la - 301)) & 63L) != 0)) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class QualityAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public QualityLevelContext qualityLevel() {
			return getRuleContext(QualityLevelContext.class,0);
		}
		public QualityAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_qualityAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterQualityAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitQualityAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitQualityAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final QualityAttrContext qualityAttr() throws RecognitionException {
		QualityAttrContext _localctx = new QualityAttrContext(_ctx, getState());
		enterRule(_localctx, 232, RULE_qualityAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1260);
			match(T__306);
			setState(1261);
			match(EQUALS);
			setState(1262);
			qualityLevel();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class QualityLevelContext extends ParserRuleContext {
		public QualityLevelContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_qualityLevel; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterQualityLevel(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitQualityLevel(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitQualityLevel(this);
			else return visitor.visitChildren(this);
		}
	}

	public final QualityLevelContext qualityLevel() throws RecognitionException {
		QualityLevelContext _localctx = new QualityLevelContext(_ctx, getState());
		enterRule(_localctx, 234, RULE_qualityLevel);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1264);
			_la = _input.LA(1);
			if ( !(((((_la - 308)) & ~0x3f) == 0 && ((1L << (_la - 308)) & 63L) != 0)) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class HarvestDCAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public HarvestDCAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_harvestDCAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterHarvestDCAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitHarvestDCAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitHarvestDCAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HarvestDCAttrContext harvestDCAttr() throws RecognitionException {
		HarvestDCAttrContext _localctx = new HarvestDCAttrContext(_ctx, getState());
		enterRule(_localctx, 236, RULE_harvestDCAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1266);
			match(T__313);
			setState(1267);
			match(EQUALS);
			setState(1268);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class BaseValueAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public BaseValueAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_baseValueAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterBaseValueAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitBaseValueAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitBaseValueAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BaseValueAttrContext baseValueAttr() throws RecognitionException {
		BaseValueAttrContext _localctx = new BaseValueAttrContext(_ctx, getState());
		enterRule(_localctx, 238, RULE_baseValueAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1270);
			match(T__314);
			setState(1271);
			match(EQUALS);
			setState(1272);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RenewableAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode BOOLEAN() { return getToken(HexMapParser.BOOLEAN, 0); }
		public RenewableAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_renewableAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterRenewableAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitRenewableAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitRenewableAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RenewableAttrContext renewableAttr() throws RecognitionException {
		RenewableAttrContext _localctx = new RenewableAttrContext(_ctx, getState());
		enterRule(_localctx, 240, RULE_renewableAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1274);
			match(T__315);
			setState(1275);
			match(EQUALS);
			setState(1276);
			match(BOOLEAN);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SeasonalAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<SeasonContext> season() {
			return getRuleContexts(SeasonContext.class);
		}
		public SeasonContext season(int i) {
			return getRuleContext(SeasonContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public SeasonalAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_seasonalAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSeasonalAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSeasonalAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSeasonalAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SeasonalAttrContext seasonalAttr() throws RecognitionException {
		SeasonalAttrContext _localctx = new SeasonalAttrContext(_ctx, getState());
		enterRule(_localctx, 242, RULE_seasonalAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1278);
			match(T__316);
			setState(1279);
			match(EQUALS);
			setState(1280);
			match(LBRACKET);
			setState(1289);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==T__163 || ((((_la - 265)) & ~0x3f) == 0 && ((1L << (_la - 265)) & 15L) != 0) || _la==IDENTIFIER) {
				{
				setState(1281);
				season();
				setState(1286);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1282);
					match(COMMA);
					setState(1283);
					season();
					}
					}
					setState(1288);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1291);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class OwnershipAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public OwnershipAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_ownershipAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterOwnershipAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitOwnershipAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitOwnershipAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final OwnershipAttrContext ownershipAttr() throws RecognitionException {
		OwnershipAttrContext _localctx = new OwnershipAttrContext(_ctx, getState());
		enterRule(_localctx, 244, RULE_ownershipAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1293);
			match(T__317);
			setState(1294);
			match(EQUALS);
			setState(1295);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ExtractionMethodAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public ExtractionMethodAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_extractionMethodAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterExtractionMethodAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitExtractionMethodAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitExtractionMethodAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ExtractionMethodAttrContext extractionMethodAttr() throws RecognitionException {
		ExtractionMethodAttrContext _localctx = new ExtractionMethodAttrContext(_ctx, getState());
		enterRule(_localctx, 246, RULE_extractionMethodAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1297);
			match(T__318);
			setState(1298);
			match(EQUALS);
			setState(1299);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TimeCalendarContext extends ParserRuleContext {
		public TerminalNode TIME_CALENDAR_MARKER() { return getToken(HexMapParser.TIME_CALENDAR_MARKER, 0); }
		public List<TimeCalendarEntryContext> timeCalendarEntry() {
			return getRuleContexts(TimeCalendarEntryContext.class);
		}
		public TimeCalendarEntryContext timeCalendarEntry(int i) {
			return getRuleContext(TimeCalendarEntryContext.class,i);
		}
		public TimeCalendarContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_timeCalendar; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTimeCalendar(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTimeCalendar(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTimeCalendar(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TimeCalendarContext timeCalendar() throws RecognitionException {
		TimeCalendarContext _localctx = new TimeCalendarContext(_ctx, getState());
		enterRule(_localctx, 248, RULE_timeCalendar);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1301);
			match(TIME_CALENDAR_MARKER);
			setState(1303); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1302);
				timeCalendarEntry();
				}
				}
				setState(1305); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TimeCalendarEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public TimeCalendarAttributesContext timeCalendarAttributes() {
			return getRuleContext(TimeCalendarAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public TimeCalendarEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_timeCalendarEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTimeCalendarEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTimeCalendarEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTimeCalendarEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TimeCalendarEntryContext timeCalendarEntry() throws RecognitionException {
		TimeCalendarEntryContext _localctx = new TimeCalendarEntryContext(_ctx, getState());
		enterRule(_localctx, 250, RULE_timeCalendarEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1307);
			match(IDENTIFIER);
			setState(1308);
			match(COLON);
			setState(1309);
			timeCalendarAttributes();
			setState(1310);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TimeCalendarAttributesContext extends ParserRuleContext {
		public List<TimeCalendarAttributeContext> timeCalendarAttribute() {
			return getRuleContexts(TimeCalendarAttributeContext.class);
		}
		public TimeCalendarAttributeContext timeCalendarAttribute(int i) {
			return getRuleContext(TimeCalendarAttributeContext.class,i);
		}
		public TimeCalendarAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_timeCalendarAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTimeCalendarAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTimeCalendarAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTimeCalendarAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TimeCalendarAttributesContext timeCalendarAttributes() throws RecognitionException {
		TimeCalendarAttributesContext _localctx = new TimeCalendarAttributesContext(_ctx, getState());
		enterRule(_localctx, 252, RULE_timeCalendarAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1313); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1312);
				timeCalendarAttribute();
				}
				}
				setState(1315); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( ((((_la - 320)) & ~0x3f) == 0 && ((1L << (_la - 320)) & 2047L) != 0) );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TimeCalendarAttributeContext extends ParserRuleContext {
		public CurrentDateAttrContext currentDateAttr() {
			return getRuleContext(CurrentDateAttrContext.class,0);
		}
		public CurrentTimeAttrContext currentTimeAttr() {
			return getRuleContext(CurrentTimeAttrContext.class,0);
		}
		public CalendarSystemAttrContext calendarSystemAttr() {
			return getRuleContext(CalendarSystemAttrContext.class,0);
		}
		public MonthsAttrContext monthsAttr() {
			return getRuleContext(MonthsAttrContext.class,0);
		}
		public DaysPerMonthAttrContext daysPerMonthAttr() {
			return getRuleContext(DaysPerMonthAttrContext.class,0);
		}
		public DaysPerWeekAttrContext daysPerWeekAttr() {
			return getRuleContext(DaysPerWeekAttrContext.class,0);
		}
		public HoursPerDayAttrContext hoursPerDayAttr() {
			return getRuleContext(HoursPerDayAttrContext.class,0);
		}
		public MoonPhasesAttrContext moonPhasesAttr() {
			return getRuleContext(MoonPhasesAttrContext.class,0);
		}
		public SeasonLengthsAttrContext seasonLengthsAttr() {
			return getRuleContext(SeasonLengthsAttrContext.class,0);
		}
		public SpecialDatesAttrContext specialDatesAttr() {
			return getRuleContext(SpecialDatesAttrContext.class,0);
		}
		public TimeFlowRateAttrContext timeFlowRateAttr() {
			return getRuleContext(TimeFlowRateAttrContext.class,0);
		}
		public TimeCalendarAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_timeCalendarAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTimeCalendarAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTimeCalendarAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTimeCalendarAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TimeCalendarAttributeContext timeCalendarAttribute() throws RecognitionException {
		TimeCalendarAttributeContext _localctx = new TimeCalendarAttributeContext(_ctx, getState());
		enterRule(_localctx, 254, RULE_timeCalendarAttribute);
		try {
			setState(1328);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__319:
				enterOuterAlt(_localctx, 1);
				{
				setState(1317);
				currentDateAttr();
				}
				break;
			case T__320:
				enterOuterAlt(_localctx, 2);
				{
				setState(1318);
				currentTimeAttr();
				}
				break;
			case T__321:
				enterOuterAlt(_localctx, 3);
				{
				setState(1319);
				calendarSystemAttr();
				}
				break;
			case T__322:
				enterOuterAlt(_localctx, 4);
				{
				setState(1320);
				monthsAttr();
				}
				break;
			case T__323:
				enterOuterAlt(_localctx, 5);
				{
				setState(1321);
				daysPerMonthAttr();
				}
				break;
			case T__324:
				enterOuterAlt(_localctx, 6);
				{
				setState(1322);
				daysPerWeekAttr();
				}
				break;
			case T__325:
				enterOuterAlt(_localctx, 7);
				{
				setState(1323);
				hoursPerDayAttr();
				}
				break;
			case T__326:
				enterOuterAlt(_localctx, 8);
				{
				setState(1324);
				moonPhasesAttr();
				}
				break;
			case T__327:
				enterOuterAlt(_localctx, 9);
				{
				setState(1325);
				seasonLengthsAttr();
				}
				break;
			case T__328:
				enterOuterAlt(_localctx, 10);
				{
				setState(1326);
				specialDatesAttr();
				}
				break;
			case T__329:
				enterOuterAlt(_localctx, 11);
				{
				setState(1327);
				timeFlowRateAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class CurrentDateAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public CurrentDateAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_currentDateAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterCurrentDateAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitCurrentDateAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitCurrentDateAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final CurrentDateAttrContext currentDateAttr() throws RecognitionException {
		CurrentDateAttrContext _localctx = new CurrentDateAttrContext(_ctx, getState());
		enterRule(_localctx, 256, RULE_currentDateAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1330);
			match(T__319);
			setState(1331);
			match(EQUALS);
			setState(1332);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class CurrentTimeAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public CurrentTimeAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_currentTimeAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterCurrentTimeAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitCurrentTimeAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitCurrentTimeAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final CurrentTimeAttrContext currentTimeAttr() throws RecognitionException {
		CurrentTimeAttrContext _localctx = new CurrentTimeAttrContext(_ctx, getState());
		enterRule(_localctx, 258, RULE_currentTimeAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1334);
			match(T__320);
			setState(1335);
			match(EQUALS);
			setState(1336);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class CalendarSystemAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public CalendarSystemAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_calendarSystemAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterCalendarSystemAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitCalendarSystemAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitCalendarSystemAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final CalendarSystemAttrContext calendarSystemAttr() throws RecognitionException {
		CalendarSystemAttrContext _localctx = new CalendarSystemAttrContext(_ctx, getState());
		enterRule(_localctx, 260, RULE_calendarSystemAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1338);
			match(T__321);
			setState(1339);
			match(EQUALS);
			setState(1340);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MonthsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public MonthsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_monthsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMonthsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMonthsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMonthsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MonthsAttrContext monthsAttr() throws RecognitionException {
		MonthsAttrContext _localctx = new MonthsAttrContext(_ctx, getState());
		enterRule(_localctx, 262, RULE_monthsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1342);
			match(T__322);
			setState(1343);
			match(EQUALS);
			setState(1344);
			match(LBRACKET);
			setState(1353);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(1345);
				match(STRING_VALUE);
				setState(1350);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1346);
					match(COMMA);
					setState(1347);
					match(STRING_VALUE);
					}
					}
					setState(1352);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1355);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DaysPerMonthAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public DaysPerMonthAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_daysPerMonthAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDaysPerMonthAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDaysPerMonthAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDaysPerMonthAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DaysPerMonthAttrContext daysPerMonthAttr() throws RecognitionException {
		DaysPerMonthAttrContext _localctx = new DaysPerMonthAttrContext(_ctx, getState());
		enterRule(_localctx, 264, RULE_daysPerMonthAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1357);
			match(T__323);
			setState(1358);
			match(EQUALS);
			setState(1359);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DaysPerWeekAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public DaysPerWeekAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_daysPerWeekAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDaysPerWeekAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDaysPerWeekAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDaysPerWeekAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DaysPerWeekAttrContext daysPerWeekAttr() throws RecognitionException {
		DaysPerWeekAttrContext _localctx = new DaysPerWeekAttrContext(_ctx, getState());
		enterRule(_localctx, 266, RULE_daysPerWeekAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1361);
			match(T__324);
			setState(1362);
			match(EQUALS);
			setState(1363);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class HoursPerDayAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public HoursPerDayAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_hoursPerDayAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterHoursPerDayAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitHoursPerDayAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitHoursPerDayAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HoursPerDayAttrContext hoursPerDayAttr() throws RecognitionException {
		HoursPerDayAttrContext _localctx = new HoursPerDayAttrContext(_ctx, getState());
		enterRule(_localctx, 268, RULE_hoursPerDayAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1365);
			match(T__325);
			setState(1366);
			match(EQUALS);
			setState(1367);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MoonPhasesAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<MoonPhaseContext> moonPhase() {
			return getRuleContexts(MoonPhaseContext.class);
		}
		public MoonPhaseContext moonPhase(int i) {
			return getRuleContext(MoonPhaseContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public MoonPhasesAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_moonPhasesAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMoonPhasesAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMoonPhasesAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMoonPhasesAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MoonPhasesAttrContext moonPhasesAttr() throws RecognitionException {
		MoonPhasesAttrContext _localctx = new MoonPhasesAttrContext(_ctx, getState());
		enterRule(_localctx, 270, RULE_moonPhasesAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1369);
			match(T__326);
			setState(1370);
			match(EQUALS);
			setState(1371);
			match(LBRACKET);
			setState(1372);
			moonPhase();
			setState(1377);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(1373);
				match(COMMA);
				setState(1374);
				moonPhase();
				}
				}
				setState(1379);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(1380);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MoonPhaseContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public MoonPhaseContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_moonPhase; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMoonPhase(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMoonPhase(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMoonPhase(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MoonPhaseContext moonPhase() throws RecognitionException {
		MoonPhaseContext _localctx = new MoonPhaseContext(_ctx, getState());
		enterRule(_localctx, 272, RULE_moonPhase);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1382);
			match(IDENTIFIER);
			setState(1383);
			match(COLON);
			setState(1384);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SeasonLengthsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<SeasonLengthContext> seasonLength() {
			return getRuleContexts(SeasonLengthContext.class);
		}
		public SeasonLengthContext seasonLength(int i) {
			return getRuleContext(SeasonLengthContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public SeasonLengthsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_seasonLengthsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSeasonLengthsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSeasonLengthsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSeasonLengthsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SeasonLengthsAttrContext seasonLengthsAttr() throws RecognitionException {
		SeasonLengthsAttrContext _localctx = new SeasonLengthsAttrContext(_ctx, getState());
		enterRule(_localctx, 274, RULE_seasonLengthsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1386);
			match(T__327);
			setState(1387);
			match(EQUALS);
			setState(1388);
			match(LBRACKET);
			setState(1389);
			seasonLength();
			setState(1394);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(1390);
				match(COMMA);
				setState(1391);
				seasonLength();
				}
				}
				setState(1396);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(1397);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SeasonLengthContext extends ParserRuleContext {
		public SeasonContext season() {
			return getRuleContext(SeasonContext.class,0);
		}
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public SeasonLengthContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_seasonLength; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSeasonLength(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSeasonLength(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSeasonLength(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SeasonLengthContext seasonLength() throws RecognitionException {
		SeasonLengthContext _localctx = new SeasonLengthContext(_ctx, getState());
		enterRule(_localctx, 276, RULE_seasonLength);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1399);
			season();
			setState(1400);
			match(COLON);
			setState(1401);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SpecialDatesAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public SpecialDatesAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_specialDatesAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSpecialDatesAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSpecialDatesAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSpecialDatesAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SpecialDatesAttrContext specialDatesAttr() throws RecognitionException {
		SpecialDatesAttrContext _localctx = new SpecialDatesAttrContext(_ctx, getState());
		enterRule(_localctx, 278, RULE_specialDatesAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1403);
			match(T__328);
			setState(1404);
			match(EQUALS);
			setState(1405);
			match(LBRACKET);
			setState(1414);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(1406);
				match(STRING_VALUE);
				setState(1411);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1407);
					match(COMMA);
					setState(1408);
					match(STRING_VALUE);
					}
					}
					setState(1413);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1416);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TimeFlowRateAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public TimeFlowRateAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_timeFlowRateAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTimeFlowRateAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTimeFlowRateAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTimeFlowRateAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TimeFlowRateAttrContext timeFlowRateAttr() throws RecognitionException {
		TimeFlowRateAttrContext _localctx = new TimeFlowRateAttrContext(_ctx, getState());
		enterRule(_localctx, 280, RULE_timeFlowRateAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1418);
			match(T__329);
			setState(1419);
			match(EQUALS);
			setState(1420);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class VisibilityContext extends ParserRuleContext {
		public TerminalNode VISIBILITY_MARKER() { return getToken(HexMapParser.VISIBILITY_MARKER, 0); }
		public List<VisibilityEntryContext> visibilityEntry() {
			return getRuleContexts(VisibilityEntryContext.class);
		}
		public VisibilityEntryContext visibilityEntry(int i) {
			return getRuleContext(VisibilityEntryContext.class,i);
		}
		public VisibilityContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_visibility; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterVisibility(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitVisibility(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitVisibility(this);
			else return visitor.visitChildren(this);
		}
	}

	public final VisibilityContext visibility() throws RecognitionException {
		VisibilityContext _localctx = new VisibilityContext(_ctx, getState());
		enterRule(_localctx, 282, RULE_visibility);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1422);
			match(VISIBILITY_MARKER);
			setState(1424); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1423);
				visibilityEntry();
				}
				}
				setState(1426); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class VisibilityEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public VisibilityAttributesContext visibilityAttributes() {
			return getRuleContext(VisibilityAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public VisibilityEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_visibilityEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterVisibilityEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitVisibilityEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitVisibilityEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final VisibilityEntryContext visibilityEntry() throws RecognitionException {
		VisibilityEntryContext _localctx = new VisibilityEntryContext(_ctx, getState());
		enterRule(_localctx, 284, RULE_visibilityEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1428);
			match(IDENTIFIER);
			setState(1429);
			match(COLON);
			setState(1430);
			visibilityAttributes();
			setState(1431);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class VisibilityAttributesContext extends ParserRuleContext {
		public List<VisibilityAttributeContext> visibilityAttribute() {
			return getRuleContexts(VisibilityAttributeContext.class);
		}
		public VisibilityAttributeContext visibilityAttribute(int i) {
			return getRuleContext(VisibilityAttributeContext.class,i);
		}
		public VisibilityAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_visibilityAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterVisibilityAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitVisibilityAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitVisibilityAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final VisibilityAttributesContext visibilityAttributes() throws RecognitionException {
		VisibilityAttributesContext _localctx = new VisibilityAttributesContext(_ctx, getState());
		enterRule(_localctx, 286, RULE_visibilityAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1434); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1433);
				visibilityAttribute();
				}
				}
				setState(1436); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( ((((_la - 331)) & ~0x3f) == 0 && ((1L << (_la - 331)) & 7937L) != 0) || _la==T__400 );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class VisibilityAttributeContext extends ParserRuleContext {
		public HexesAttrContext hexesAttr() {
			return getRuleContext(HexesAttrContext.class,0);
		}
		public ExplorationStatusAttrContext explorationStatusAttr() {
			return getRuleContext(ExplorationStatusAttrContext.class,0);
		}
		public KnowledgeLevelAttrContext knowledgeLevelAttr() {
			return getRuleContext(KnowledgeLevelAttrContext.class,0);
		}
		public LastVisitedAttrContext lastVisitedAttr() {
			return getRuleContext(LastVisitedAttrContext.class,0);
		}
		public MapAccuracyAttrContext mapAccuracyAttr() {
			return getRuleContext(MapAccuracyAttrContext.class,0);
		}
		public RumorsKnownAttrContext rumorsKnownAttr() {
			return getRuleContext(RumorsKnownAttrContext.class,0);
		}
		public HiddenFeaturesAttrContext hiddenFeaturesAttr() {
			return getRuleContext(HiddenFeaturesAttrContext.class,0);
		}
		public VisibilityAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_visibilityAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterVisibilityAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitVisibilityAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitVisibilityAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final VisibilityAttributeContext visibilityAttribute() throws RecognitionException {
		VisibilityAttributeContext _localctx = new VisibilityAttributeContext(_ctx, getState());
		enterRule(_localctx, 288, RULE_visibilityAttribute);
		try {
			setState(1445);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__400:
				enterOuterAlt(_localctx, 1);
				{
				setState(1438);
				hexesAttr();
				}
				break;
			case T__330:
				enterOuterAlt(_localctx, 2);
				{
				setState(1439);
				explorationStatusAttr();
				}
				break;
			case T__338:
				enterOuterAlt(_localctx, 3);
				{
				setState(1440);
				knowledgeLevelAttr();
				}
				break;
			case T__339:
				enterOuterAlt(_localctx, 4);
				{
				setState(1441);
				lastVisitedAttr();
				}
				break;
			case T__340:
				enterOuterAlt(_localctx, 5);
				{
				setState(1442);
				mapAccuracyAttr();
				}
				break;
			case T__341:
				enterOuterAlt(_localctx, 6);
				{
				setState(1443);
				rumorsKnownAttr();
				}
				break;
			case T__342:
				enterOuterAlt(_localctx, 7);
				{
				setState(1444);
				hiddenFeaturesAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ExplorationStatusAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public ExplorationStatusContext explorationStatus() {
			return getRuleContext(ExplorationStatusContext.class,0);
		}
		public ExplorationStatusAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_explorationStatusAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterExplorationStatusAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitExplorationStatusAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitExplorationStatusAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ExplorationStatusAttrContext explorationStatusAttr() throws RecognitionException {
		ExplorationStatusAttrContext _localctx = new ExplorationStatusAttrContext(_ctx, getState());
		enterRule(_localctx, 290, RULE_explorationStatusAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1447);
			match(T__330);
			setState(1448);
			match(EQUALS);
			setState(1449);
			explorationStatus();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ExplorationStatusContext extends ParserRuleContext {
		public ExplorationStatusContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_explorationStatus; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterExplorationStatus(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitExplorationStatus(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitExplorationStatus(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ExplorationStatusContext explorationStatus() throws RecognitionException {
		ExplorationStatusContext _localctx = new ExplorationStatusContext(_ctx, getState());
		enterRule(_localctx, 292, RULE_explorationStatus);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1451);
			_la = _input.LA(1);
			if ( !(((((_la - 332)) & ~0x3f) == 0 && ((1L << (_la - 332)) & 127L) != 0)) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class KnowledgeLevelAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public KnowledgeLevelAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_knowledgeLevelAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterKnowledgeLevelAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitKnowledgeLevelAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitKnowledgeLevelAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final KnowledgeLevelAttrContext knowledgeLevelAttr() throws RecognitionException {
		KnowledgeLevelAttrContext _localctx = new KnowledgeLevelAttrContext(_ctx, getState());
		enterRule(_localctx, 294, RULE_knowledgeLevelAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1453);
			match(T__338);
			setState(1454);
			match(EQUALS);
			setState(1455);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class LastVisitedAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public LastVisitedAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_lastVisitedAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterLastVisitedAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitLastVisitedAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitLastVisitedAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LastVisitedAttrContext lastVisitedAttr() throws RecognitionException {
		LastVisitedAttrContext _localctx = new LastVisitedAttrContext(_ctx, getState());
		enterRule(_localctx, 296, RULE_lastVisitedAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1457);
			match(T__339);
			setState(1458);
			match(EQUALS);
			setState(1459);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MapAccuracyAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public MapAccuracyAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_mapAccuracyAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMapAccuracyAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMapAccuracyAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMapAccuracyAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MapAccuracyAttrContext mapAccuracyAttr() throws RecognitionException {
		MapAccuracyAttrContext _localctx = new MapAccuracyAttrContext(_ctx, getState());
		enterRule(_localctx, 298, RULE_mapAccuracyAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1461);
			match(T__340);
			setState(1462);
			match(EQUALS);
			setState(1463);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RumorsKnownAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public RumorsKnownAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_rumorsKnownAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterRumorsKnownAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitRumorsKnownAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitRumorsKnownAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RumorsKnownAttrContext rumorsKnownAttr() throws RecognitionException {
		RumorsKnownAttrContext _localctx = new RumorsKnownAttrContext(_ctx, getState());
		enterRule(_localctx, 300, RULE_rumorsKnownAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1465);
			match(T__341);
			setState(1466);
			match(EQUALS);
			setState(1467);
			match(LBRACKET);
			setState(1476);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(1468);
				match(STRING_VALUE);
				setState(1473);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1469);
					match(COMMA);
					setState(1470);
					match(STRING_VALUE);
					}
					}
					setState(1475);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1478);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class HiddenFeaturesAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public HiddenFeaturesAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_hiddenFeaturesAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterHiddenFeaturesAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitHiddenFeaturesAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitHiddenFeaturesAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HiddenFeaturesAttrContext hiddenFeaturesAttr() throws RecognitionException {
		HiddenFeaturesAttrContext _localctx = new HiddenFeaturesAttrContext(_ctx, getState());
		enterRule(_localctx, 302, RULE_hiddenFeaturesAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1480);
			match(T__342);
			setState(1481);
			match(EQUALS);
			setState(1482);
			match(LBRACKET);
			setState(1491);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(1483);
				match(STRING_VALUE);
				setState(1488);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1484);
					match(COMMA);
					setState(1485);
					match(STRING_VALUE);
					}
					}
					setState(1490);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1493);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TravelModifiersContext extends ParserRuleContext {
		public TerminalNode TRAVEL_MODIFIERS_MARKER() { return getToken(HexMapParser.TRAVEL_MODIFIERS_MARKER, 0); }
		public List<TravelModifierEntryContext> travelModifierEntry() {
			return getRuleContexts(TravelModifierEntryContext.class);
		}
		public TravelModifierEntryContext travelModifierEntry(int i) {
			return getRuleContext(TravelModifierEntryContext.class,i);
		}
		public TravelModifiersContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_travelModifiers; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTravelModifiers(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTravelModifiers(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTravelModifiers(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TravelModifiersContext travelModifiers() throws RecognitionException {
		TravelModifiersContext _localctx = new TravelModifiersContext(_ctx, getState());
		enterRule(_localctx, 304, RULE_travelModifiers);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1495);
			match(TRAVEL_MODIFIERS_MARKER);
			setState(1497); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1496);
				travelModifierEntry();
				}
				}
				setState(1499); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TravelModifierEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public TravelModifierAttributesContext travelModifierAttributes() {
			return getRuleContext(TravelModifierAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public TravelModifierEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_travelModifierEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTravelModifierEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTravelModifierEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTravelModifierEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TravelModifierEntryContext travelModifierEntry() throws RecognitionException {
		TravelModifierEntryContext _localctx = new TravelModifierEntryContext(_ctx, getState());
		enterRule(_localctx, 306, RULE_travelModifierEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1501);
			match(IDENTIFIER);
			setState(1502);
			match(COLON);
			setState(1503);
			travelModifierAttributes();
			setState(1504);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TravelModifierAttributesContext extends ParserRuleContext {
		public List<TravelModifierAttributeContext> travelModifierAttribute() {
			return getRuleContexts(TravelModifierAttributeContext.class);
		}
		public TravelModifierAttributeContext travelModifierAttribute(int i) {
			return getRuleContext(TravelModifierAttributeContext.class,i);
		}
		public TravelModifierAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_travelModifierAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTravelModifierAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTravelModifierAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTravelModifierAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TravelModifierAttributesContext travelModifierAttributes() throws RecognitionException {
		TravelModifierAttributesContext _localctx = new TravelModifierAttributesContext(_ctx, getState());
		enterRule(_localctx, 308, RULE_travelModifierAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1507); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1506);
				travelModifierAttribute();
				}
				}
				setState(1509); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( ((((_la - 344)) & ~0x3f) == 0 && ((1L << (_la - 344)) & 144115188075863555L) != 0) || _la==T__416 );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TravelModifierAttributeContext extends ParserRuleContext {
		public HexesAttrContext hexesAttr() {
			return getRuleContext(HexesAttrContext.class,0);
		}
		public TerrainTypeAttrContext terrainTypeAttr() {
			return getRuleContext(TerrainTypeAttrContext.class,0);
		}
		public MovementCostAttrContext movementCostAttr() {
			return getRuleContext(MovementCostAttrContext.class,0);
		}
		public RoadQualityAttrContext roadQualityAttr() {
			return getRuleContext(RoadQualityAttrContext.class,0);
		}
		public WeatherModifierAttrContext weatherModifierAttr() {
			return getRuleContext(WeatherModifierAttrContext.class,0);
		}
		public MountedModifierAttrContext mountedModifierAttr() {
			return getRuleContext(MountedModifierAttrContext.class,0);
		}
		public VehicleModifierAttrContext vehicleModifierAttr() {
			return getRuleContext(VehicleModifierAttrContext.class,0);
		}
		public MagicalModifierAttrContext magicalModifierAttr() {
			return getRuleContext(MagicalModifierAttrContext.class,0);
		}
		public TravelModifierAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_travelModifierAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTravelModifierAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTravelModifierAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTravelModifierAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TravelModifierAttributeContext travelModifierAttribute() throws RecognitionException {
		TravelModifierAttributeContext _localctx = new TravelModifierAttributeContext(_ctx, getState());
		enterRule(_localctx, 310, RULE_travelModifierAttribute);
		try {
			setState(1519);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__400:
				enterOuterAlt(_localctx, 1);
				{
				setState(1511);
				hexesAttr();
				}
				break;
			case T__416:
				enterOuterAlt(_localctx, 2);
				{
				setState(1512);
				terrainTypeAttr();
				}
				break;
			case T__343:
				enterOuterAlt(_localctx, 3);
				{
				setState(1513);
				movementCostAttr();
				}
				break;
			case T__344:
				enterOuterAlt(_localctx, 4);
				{
				setState(1514);
				roadQualityAttr();
				}
				break;
			case T__352:
				enterOuterAlt(_localctx, 5);
				{
				setState(1515);
				weatherModifierAttr();
				}
				break;
			case T__353:
				enterOuterAlt(_localctx, 6);
				{
				setState(1516);
				mountedModifierAttr();
				}
				break;
			case T__354:
				enterOuterAlt(_localctx, 7);
				{
				setState(1517);
				vehicleModifierAttr();
				}
				break;
			case T__355:
				enterOuterAlt(_localctx, 8);
				{
				setState(1518);
				magicalModifierAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MovementCostAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode FLOAT() { return getToken(HexMapParser.FLOAT, 0); }
		public MovementCostAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_movementCostAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMovementCostAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMovementCostAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMovementCostAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MovementCostAttrContext movementCostAttr() throws RecognitionException {
		MovementCostAttrContext _localctx = new MovementCostAttrContext(_ctx, getState());
		enterRule(_localctx, 312, RULE_movementCostAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1521);
			match(T__343);
			setState(1522);
			match(EQUALS);
			setState(1523);
			match(FLOAT);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RoadQualityAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public RoadQualityContext roadQuality() {
			return getRuleContext(RoadQualityContext.class,0);
		}
		public RoadQualityAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_roadQualityAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterRoadQualityAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitRoadQualityAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitRoadQualityAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RoadQualityAttrContext roadQualityAttr() throws RecognitionException {
		RoadQualityAttrContext _localctx = new RoadQualityAttrContext(_ctx, getState());
		enterRule(_localctx, 314, RULE_roadQualityAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1525);
			match(T__344);
			setState(1526);
			match(EQUALS);
			setState(1527);
			roadQuality();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RoadQualityContext extends ParserRuleContext {
		public RoadQualityContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_roadQuality; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterRoadQuality(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitRoadQuality(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitRoadQuality(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RoadQualityContext roadQuality() throws RecognitionException {
		RoadQualityContext _localctx = new RoadQualityContext(_ctx, getState());
		enterRule(_localctx, 316, RULE_roadQuality);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1529);
			_la = _input.LA(1);
			if ( !(_la==T__164 || ((((_la - 346)) & ~0x3f) == 0 && ((1L << (_la - 346)) & 127L) != 0)) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class WeatherModifierAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode FLOAT() { return getToken(HexMapParser.FLOAT, 0); }
		public WeatherModifierAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_weatherModifierAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterWeatherModifierAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitWeatherModifierAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitWeatherModifierAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final WeatherModifierAttrContext weatherModifierAttr() throws RecognitionException {
		WeatherModifierAttrContext _localctx = new WeatherModifierAttrContext(_ctx, getState());
		enterRule(_localctx, 318, RULE_weatherModifierAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1531);
			match(T__352);
			setState(1532);
			match(EQUALS);
			setState(1533);
			match(FLOAT);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MountedModifierAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode FLOAT() { return getToken(HexMapParser.FLOAT, 0); }
		public MountedModifierAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_mountedModifierAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMountedModifierAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMountedModifierAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMountedModifierAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MountedModifierAttrContext mountedModifierAttr() throws RecognitionException {
		MountedModifierAttrContext _localctx = new MountedModifierAttrContext(_ctx, getState());
		enterRule(_localctx, 320, RULE_mountedModifierAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1535);
			match(T__353);
			setState(1536);
			match(EQUALS);
			setState(1537);
			match(FLOAT);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class VehicleModifierAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode FLOAT() { return getToken(HexMapParser.FLOAT, 0); }
		public VehicleModifierAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_vehicleModifierAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterVehicleModifierAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitVehicleModifierAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitVehicleModifierAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final VehicleModifierAttrContext vehicleModifierAttr() throws RecognitionException {
		VehicleModifierAttrContext _localctx = new VehicleModifierAttrContext(_ctx, getState());
		enterRule(_localctx, 322, RULE_vehicleModifierAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1539);
			match(T__354);
			setState(1540);
			match(EQUALS);
			setState(1541);
			match(FLOAT);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MagicalModifierAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode FLOAT() { return getToken(HexMapParser.FLOAT, 0); }
		public MagicalModifierAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_magicalModifierAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMagicalModifierAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMagicalModifierAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMagicalModifierAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MagicalModifierAttrContext magicalModifierAttr() throws RecognitionException {
		MagicalModifierAttrContext _localctx = new MagicalModifierAttrContext(_ctx, getState());
		enterRule(_localctx, 324, RULE_magicalModifierAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1543);
			match(T__355);
			setState(1544);
			match(EQUALS);
			setState(1545);
			match(FLOAT);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TacticalInfoContext extends ParserRuleContext {
		public TerminalNode TACTICAL_INFO_MARKER() { return getToken(HexMapParser.TACTICAL_INFO_MARKER, 0); }
		public List<TacticalEntryContext> tacticalEntry() {
			return getRuleContexts(TacticalEntryContext.class);
		}
		public TacticalEntryContext tacticalEntry(int i) {
			return getRuleContext(TacticalEntryContext.class,i);
		}
		public TacticalInfoContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_tacticalInfo; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTacticalInfo(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTacticalInfo(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTacticalInfo(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TacticalInfoContext tacticalInfo() throws RecognitionException {
		TacticalInfoContext _localctx = new TacticalInfoContext(_ctx, getState());
		enterRule(_localctx, 326, RULE_tacticalInfo);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1547);
			match(TACTICAL_INFO_MARKER);
			setState(1549); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1548);
				tacticalEntry();
				}
				}
				setState(1551); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TacticalEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public TacticalAttributesContext tacticalAttributes() {
			return getRuleContext(TacticalAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public TacticalEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_tacticalEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTacticalEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTacticalEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTacticalEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TacticalEntryContext tacticalEntry() throws RecognitionException {
		TacticalEntryContext _localctx = new TacticalEntryContext(_ctx, getState());
		enterRule(_localctx, 328, RULE_tacticalEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1553);
			match(IDENTIFIER);
			setState(1554);
			match(COLON);
			setState(1555);
			tacticalAttributes();
			setState(1556);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TacticalAttributesContext extends ParserRuleContext {
		public List<TacticalAttributeContext> tacticalAttribute() {
			return getRuleContexts(TacticalAttributeContext.class);
		}
		public TacticalAttributeContext tacticalAttribute(int i) {
			return getRuleContext(TacticalAttributeContext.class,i);
		}
		public TacticalAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_tacticalAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTacticalAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTacticalAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTacticalAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TacticalAttributesContext tacticalAttributes() throws RecognitionException {
		TacticalAttributesContext _localctx = new TacticalAttributesContext(_ctx, getState());
		enterRule(_localctx, 330, RULE_tacticalAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1559); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1558);
				tacticalAttribute();
				}
				}
				setState(1561); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( ((((_la - 357)) & ~0x3f) == 0 && ((1L << (_la - 357)) & 17592186048387L) != 0) );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TacticalAttributeContext extends ParserRuleContext {
		public HexesAttrContext hexesAttr() {
			return getRuleContext(HexesAttrContext.class,0);
		}
		public ElevationAttrContext elevationAttr() {
			return getRuleContext(ElevationAttrContext.class,0);
		}
		public CoverTypeAttrContext coverTypeAttr() {
			return getRuleContext(CoverTypeAttrContext.class,0);
		}
		public ChokepointAttrContext chokepointAttr() {
			return getRuleContext(ChokepointAttrContext.class,0);
		}
		public DefensivePositionAttrContext defensivePositionAttr() {
			return getRuleContext(DefensivePositionAttrContext.class,0);
		}
		public LineOfSightAttrContext lineOfSightAttr() {
			return getRuleContext(LineOfSightAttrContext.class,0);
		}
		public AmbushSitesAttrContext ambushSitesAttr() {
			return getRuleContext(AmbushSitesAttrContext.class,0);
		}
		public StrategicValueAttrContext strategicValueAttr() {
			return getRuleContext(StrategicValueAttrContext.class,0);
		}
		public TacticalAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_tacticalAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTacticalAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTacticalAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTacticalAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TacticalAttributeContext tacticalAttribute() throws RecognitionException {
		TacticalAttributeContext _localctx = new TacticalAttributeContext(_ctx, getState());
		enterRule(_localctx, 332, RULE_tacticalAttribute);
		try {
			setState(1571);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__400:
				enterOuterAlt(_localctx, 1);
				{
				setState(1563);
				hexesAttr();
				}
				break;
			case T__356:
				enterOuterAlt(_localctx, 2);
				{
				setState(1564);
				elevationAttr();
				}
				break;
			case T__357:
				enterOuterAlt(_localctx, 3);
				{
				setState(1565);
				coverTypeAttr();
				}
				break;
			case T__363:
				enterOuterAlt(_localctx, 4);
				{
				setState(1566);
				chokepointAttr();
				}
				break;
			case T__364:
				enterOuterAlt(_localctx, 5);
				{
				setState(1567);
				defensivePositionAttr();
				}
				break;
			case T__365:
				enterOuterAlt(_localctx, 6);
				{
				setState(1568);
				lineOfSightAttr();
				}
				break;
			case T__366:
				enterOuterAlt(_localctx, 7);
				{
				setState(1569);
				ambushSitesAttr();
				}
				break;
			case T__367:
				enterOuterAlt(_localctx, 8);
				{
				setState(1570);
				strategicValueAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ElevationAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public ElevationAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_elevationAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterElevationAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitElevationAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitElevationAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ElevationAttrContext elevationAttr() throws RecognitionException {
		ElevationAttrContext _localctx = new ElevationAttrContext(_ctx, getState());
		enterRule(_localctx, 334, RULE_elevationAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1573);
			match(T__356);
			setState(1574);
			match(EQUALS);
			setState(1575);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class CoverTypeAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public CoverTypeContext coverType() {
			return getRuleContext(CoverTypeContext.class,0);
		}
		public CoverTypeAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_coverTypeAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterCoverTypeAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitCoverTypeAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitCoverTypeAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final CoverTypeAttrContext coverTypeAttr() throws RecognitionException {
		CoverTypeAttrContext _localctx = new CoverTypeAttrContext(_ctx, getState());
		enterRule(_localctx, 336, RULE_coverTypeAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1577);
			match(T__357);
			setState(1578);
			match(EQUALS);
			setState(1579);
			coverType();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class CoverTypeContext extends ParserRuleContext {
		public CoverTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_coverType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterCoverType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitCoverType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitCoverType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final CoverTypeContext coverType() throws RecognitionException {
		CoverTypeContext _localctx = new CoverTypeContext(_ctx, getState());
		enterRule(_localctx, 338, RULE_coverType);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1581);
			_la = _input.LA(1);
			if ( !(_la==T__164 || ((((_la - 359)) & ~0x3f) == 0 && ((1L << (_la - 359)) & 31L) != 0)) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ChokepointAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode BOOLEAN() { return getToken(HexMapParser.BOOLEAN, 0); }
		public ChokepointAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_chokepointAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterChokepointAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitChokepointAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitChokepointAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ChokepointAttrContext chokepointAttr() throws RecognitionException {
		ChokepointAttrContext _localctx = new ChokepointAttrContext(_ctx, getState());
		enterRule(_localctx, 340, RULE_chokepointAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1583);
			match(T__363);
			setState(1584);
			match(EQUALS);
			setState(1585);
			match(BOOLEAN);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DefensivePositionAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public DefensivePositionAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_defensivePositionAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDefensivePositionAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDefensivePositionAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDefensivePositionAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DefensivePositionAttrContext defensivePositionAttr() throws RecognitionException {
		DefensivePositionAttrContext _localctx = new DefensivePositionAttrContext(_ctx, getState());
		enterRule(_localctx, 342, RULE_defensivePositionAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1587);
			match(T__364);
			setState(1588);
			match(EQUALS);
			setState(1589);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class LineOfSightAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<CoordinateContext> coordinate() {
			return getRuleContexts(CoordinateContext.class);
		}
		public CoordinateContext coordinate(int i) {
			return getRuleContext(CoordinateContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public LineOfSightAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_lineOfSightAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterLineOfSightAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitLineOfSightAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitLineOfSightAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LineOfSightAttrContext lineOfSightAttr() throws RecognitionException {
		LineOfSightAttrContext _localctx = new LineOfSightAttrContext(_ctx, getState());
		enterRule(_localctx, 344, RULE_lineOfSightAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1591);
			match(T__365);
			setState(1592);
			match(EQUALS);
			setState(1593);
			match(LBRACKET);
			setState(1594);
			coordinate();
			setState(1599);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(1595);
				match(COMMA);
				setState(1596);
				coordinate();
				}
				}
				setState(1601);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(1602);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class AmbushSitesAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public AmbushSitesAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_ambushSitesAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterAmbushSitesAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitAmbushSitesAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitAmbushSitesAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final AmbushSitesAttrContext ambushSitesAttr() throws RecognitionException {
		AmbushSitesAttrContext _localctx = new AmbushSitesAttrContext(_ctx, getState());
		enterRule(_localctx, 346, RULE_ambushSitesAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1604);
			match(T__366);
			setState(1605);
			match(EQUALS);
			setState(1606);
			match(LBRACKET);
			setState(1615);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(1607);
				match(STRING_VALUE);
				setState(1612);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1608);
					match(COMMA);
					setState(1609);
					match(STRING_VALUE);
					}
					}
					setState(1614);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1617);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class StrategicValueAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public StrategicValueAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_strategicValueAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterStrategicValueAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitStrategicValueAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitStrategicValueAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final StrategicValueAttrContext strategicValueAttr() throws RecognitionException {
		StrategicValueAttrContext _localctx = new StrategicValueAttrContext(_ctx, getState());
		enterRule(_localctx, 348, RULE_strategicValueAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1619);
			match(T__367);
			setState(1620);
			match(EQUALS);
			setState(1621);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MagicalFeaturesContext extends ParserRuleContext {
		public TerminalNode MAGICAL_FEATURES_MARKER() { return getToken(HexMapParser.MAGICAL_FEATURES_MARKER, 0); }
		public List<MagicalFeatureEntryContext> magicalFeatureEntry() {
			return getRuleContexts(MagicalFeatureEntryContext.class);
		}
		public MagicalFeatureEntryContext magicalFeatureEntry(int i) {
			return getRuleContext(MagicalFeatureEntryContext.class,i);
		}
		public MagicalFeaturesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_magicalFeatures; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMagicalFeatures(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMagicalFeatures(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMagicalFeatures(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MagicalFeaturesContext magicalFeatures() throws RecognitionException {
		MagicalFeaturesContext _localctx = new MagicalFeaturesContext(_ctx, getState());
		enterRule(_localctx, 350, RULE_magicalFeatures);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1623);
			match(MAGICAL_FEATURES_MARKER);
			setState(1625); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1624);
				magicalFeatureEntry();
				}
				}
				setState(1627); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MagicalFeatureEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public MagicalFeatureAttributesContext magicalFeatureAttributes() {
			return getRuleContext(MagicalFeatureAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public MagicalFeatureEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_magicalFeatureEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMagicalFeatureEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMagicalFeatureEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMagicalFeatureEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MagicalFeatureEntryContext magicalFeatureEntry() throws RecognitionException {
		MagicalFeatureEntryContext _localctx = new MagicalFeatureEntryContext(_ctx, getState());
		enterRule(_localctx, 352, RULE_magicalFeatureEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1629);
			match(IDENTIFIER);
			setState(1630);
			match(COLON);
			setState(1631);
			magicalFeatureAttributes();
			setState(1632);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MagicalFeatureAttributesContext extends ParserRuleContext {
		public List<MagicalFeatureAttributeContext> magicalFeatureAttribute() {
			return getRuleContexts(MagicalFeatureAttributeContext.class);
		}
		public MagicalFeatureAttributeContext magicalFeatureAttribute(int i) {
			return getRuleContext(MagicalFeatureAttributeContext.class,i);
		}
		public MagicalFeatureAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_magicalFeatureAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMagicalFeatureAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMagicalFeatureAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMagicalFeatureAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MagicalFeatureAttributesContext magicalFeatureAttributes() throws RecognitionException {
		MagicalFeatureAttributesContext _localctx = new MagicalFeatureAttributesContext(_ctx, getState());
		enterRule(_localctx, 354, RULE_magicalFeatureAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1635); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1634);
				magicalFeatureAttribute();
				}
				}
				setState(1637); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==T__119 || _la==T__236 || ((((_la - 369)) & ~0x3f) == 0 && ((1L << (_la - 369)) & 4328390657L) != 0) );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MagicalFeatureAttributeContext extends ParserRuleContext {
		public NameAttrContext nameAttr() {
			return getRuleContext(NameAttrContext.class,0);
		}
		public MagicalFeatureTypeAttrContext magicalFeatureTypeAttr() {
			return getRuleContext(MagicalFeatureTypeAttrContext.class,0);
		}
		public HexesAttrContext hexesAttr() {
			return getRuleContext(HexesAttrContext.class,0);
		}
		public MagicIntensityAttrContext magicIntensityAttr() {
			return getRuleContext(MagicIntensityAttrContext.class,0);
		}
		public MagicSchoolAttrContext magicSchoolAttr() {
			return getRuleContext(MagicSchoolAttrContext.class,0);
		}
		public EffectsAttrContext effectsAttr() {
			return getRuleContext(EffectsAttrContext.class,0);
		}
		public LeyLineConnectionsAttrContext leyLineConnectionsAttr() {
			return getRuleContext(LeyLineConnectionsAttrContext.class,0);
		}
		public PlanarInfluenceAttrContext planarInfluenceAttr() {
			return getRuleContext(PlanarInfluenceAttrContext.class,0);
		}
		public DivinePresenceAttrContext divinePresenceAttr() {
			return getRuleContext(DivinePresenceAttrContext.class,0);
		}
		public ArcaneRadiationAttrContext arcaneRadiationAttr() {
			return getRuleContext(ArcaneRadiationAttrContext.class,0);
		}
		public DeadMagicAttrContext deadMagicAttr() {
			return getRuleContext(DeadMagicAttrContext.class,0);
		}
		public WildMagicAttrContext wildMagicAttr() {
			return getRuleContext(WildMagicAttrContext.class,0);
		}
		public MagicalFeatureAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_magicalFeatureAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMagicalFeatureAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMagicalFeatureAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMagicalFeatureAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MagicalFeatureAttributeContext magicalFeatureAttribute() throws RecognitionException {
		MagicalFeatureAttributeContext _localctx = new MagicalFeatureAttributeContext(_ctx, getState());
		enterRule(_localctx, 356, RULE_magicalFeatureAttribute);
		try {
			setState(1651);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__119:
				enterOuterAlt(_localctx, 1);
				{
				setState(1639);
				nameAttr();
				}
				break;
			case T__368:
				enterOuterAlt(_localctx, 2);
				{
				setState(1640);
				magicalFeatureTypeAttr();
				}
				break;
			case T__400:
				enterOuterAlt(_localctx, 3);
				{
				setState(1641);
				hexesAttr();
				}
				break;
			case T__385:
				enterOuterAlt(_localctx, 4);
				{
				setState(1642);
				magicIntensityAttr();
				}
				break;
			case T__386:
				enterOuterAlt(_localctx, 5);
				{
				setState(1643);
				magicSchoolAttr();
				}
				break;
			case T__236:
				enterOuterAlt(_localctx, 6);
				{
				setState(1644);
				effectsAttr();
				}
				break;
			case T__387:
				enterOuterAlt(_localctx, 7);
				{
				setState(1645);
				leyLineConnectionsAttr();
				}
				break;
			case T__388:
				enterOuterAlt(_localctx, 8);
				{
				setState(1646);
				planarInfluenceAttr();
				}
				break;
			case T__389:
				enterOuterAlt(_localctx, 9);
				{
				setState(1647);
				divinePresenceAttr();
				}
				break;
			case T__390:
				enterOuterAlt(_localctx, 10);
				{
				setState(1648);
				arcaneRadiationAttr();
				}
				break;
			case T__391:
				enterOuterAlt(_localctx, 11);
				{
				setState(1649);
				deadMagicAttr();
				}
				break;
			case T__392:
				enterOuterAlt(_localctx, 12);
				{
				setState(1650);
				wildMagicAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MagicalFeatureTypeAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public MagicalFeatureTypeContext magicalFeatureType() {
			return getRuleContext(MagicalFeatureTypeContext.class,0);
		}
		public MagicalFeatureTypeAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_magicalFeatureTypeAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMagicalFeatureTypeAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMagicalFeatureTypeAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMagicalFeatureTypeAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MagicalFeatureTypeAttrContext magicalFeatureTypeAttr() throws RecognitionException {
		MagicalFeatureTypeAttrContext _localctx = new MagicalFeatureTypeAttrContext(_ctx, getState());
		enterRule(_localctx, 358, RULE_magicalFeatureTypeAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1653);
			match(T__368);
			setState(1654);
			match(EQUALS);
			setState(1655);
			magicalFeatureType();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MagicalFeatureTypeContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public MagicalFeatureTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_magicalFeatureType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMagicalFeatureType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMagicalFeatureType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMagicalFeatureType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MagicalFeatureTypeContext magicalFeatureType() throws RecognitionException {
		MagicalFeatureTypeContext _localctx = new MagicalFeatureTypeContext(_ctx, getState());
		enterRule(_localctx, 360, RULE_magicalFeatureType);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1657);
			_la = _input.LA(1);
			if ( !(((((_la - 370)) & ~0x3f) == 0 && ((1L << (_la - 370)) & 65535L) != 0) || _la==IDENTIFIER) ) {
			_errHandler.recoverInline(this);
			}
			else {
				if ( _input.LA(1)==Token.EOF ) matchedEOF = true;
				_errHandler.reportMatch(this);
				consume();
			}
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MagicIntensityAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public MagicIntensityAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_magicIntensityAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMagicIntensityAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMagicIntensityAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMagicIntensityAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MagicIntensityAttrContext magicIntensityAttr() throws RecognitionException {
		MagicIntensityAttrContext _localctx = new MagicIntensityAttrContext(_ctx, getState());
		enterRule(_localctx, 362, RULE_magicIntensityAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1659);
			match(T__385);
			setState(1660);
			match(EQUALS);
			setState(1661);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MagicSchoolAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> IDENTIFIER() { return getTokens(HexMapParser.IDENTIFIER); }
		public TerminalNode IDENTIFIER(int i) {
			return getToken(HexMapParser.IDENTIFIER, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public MagicSchoolAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_magicSchoolAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMagicSchoolAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMagicSchoolAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMagicSchoolAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MagicSchoolAttrContext magicSchoolAttr() throws RecognitionException {
		MagicSchoolAttrContext _localctx = new MagicSchoolAttrContext(_ctx, getState());
		enterRule(_localctx, 364, RULE_magicSchoolAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1663);
			match(T__386);
			setState(1664);
			match(EQUALS);
			setState(1665);
			match(LBRACKET);
			setState(1674);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==IDENTIFIER) {
				{
				setState(1666);
				match(IDENTIFIER);
				setState(1671);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1667);
					match(COMMA);
					setState(1668);
					match(IDENTIFIER);
					}
					}
					setState(1673);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1676);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class LeyLineConnectionsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> IDENTIFIER() { return getTokens(HexMapParser.IDENTIFIER); }
		public TerminalNode IDENTIFIER(int i) {
			return getToken(HexMapParser.IDENTIFIER, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public LeyLineConnectionsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_leyLineConnectionsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterLeyLineConnectionsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitLeyLineConnectionsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitLeyLineConnectionsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LeyLineConnectionsAttrContext leyLineConnectionsAttr() throws RecognitionException {
		LeyLineConnectionsAttrContext _localctx = new LeyLineConnectionsAttrContext(_ctx, getState());
		enterRule(_localctx, 366, RULE_leyLineConnectionsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1678);
			match(T__387);
			setState(1679);
			match(EQUALS);
			setState(1680);
			match(LBRACKET);
			setState(1689);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==IDENTIFIER) {
				{
				setState(1681);
				match(IDENTIFIER);
				setState(1686);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1682);
					match(COMMA);
					setState(1683);
					match(IDENTIFIER);
					}
					}
					setState(1688);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1691);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class PlanarInfluenceAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public PlanarInfluenceAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_planarInfluenceAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterPlanarInfluenceAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitPlanarInfluenceAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitPlanarInfluenceAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PlanarInfluenceAttrContext planarInfluenceAttr() throws RecognitionException {
		PlanarInfluenceAttrContext _localctx = new PlanarInfluenceAttrContext(_ctx, getState());
		enterRule(_localctx, 368, RULE_planarInfluenceAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1693);
			match(T__388);
			setState(1694);
			match(EQUALS);
			setState(1695);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DivinePresenceAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public DivinePresenceAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_divinePresenceAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDivinePresenceAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDivinePresenceAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDivinePresenceAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DivinePresenceAttrContext divinePresenceAttr() throws RecognitionException {
		DivinePresenceAttrContext _localctx = new DivinePresenceAttrContext(_ctx, getState());
		enterRule(_localctx, 370, RULE_divinePresenceAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1697);
			match(T__389);
			setState(1698);
			match(EQUALS);
			setState(1699);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ArcaneRadiationAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public ArcaneRadiationAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_arcaneRadiationAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterArcaneRadiationAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitArcaneRadiationAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitArcaneRadiationAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ArcaneRadiationAttrContext arcaneRadiationAttr() throws RecognitionException {
		ArcaneRadiationAttrContext _localctx = new ArcaneRadiationAttrContext(_ctx, getState());
		enterRule(_localctx, 372, RULE_arcaneRadiationAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1701);
			match(T__390);
			setState(1702);
			match(EQUALS);
			setState(1703);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DeadMagicAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode BOOLEAN() { return getToken(HexMapParser.BOOLEAN, 0); }
		public DeadMagicAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_deadMagicAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDeadMagicAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDeadMagicAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDeadMagicAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DeadMagicAttrContext deadMagicAttr() throws RecognitionException {
		DeadMagicAttrContext _localctx = new DeadMagicAttrContext(_ctx, getState());
		enterRule(_localctx, 374, RULE_deadMagicAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1705);
			match(T__391);
			setState(1706);
			match(EQUALS);
			setState(1707);
			match(BOOLEAN);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class WildMagicAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode BOOLEAN() { return getToken(HexMapParser.BOOLEAN, 0); }
		public WildMagicAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_wildMagicAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterWildMagicAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitWildMagicAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitWildMagicAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final WildMagicAttrContext wildMagicAttr() throws RecognitionException {
		WildMagicAttrContext _localctx = new WildMagicAttrContext(_ctx, getState());
		enterRule(_localctx, 376, RULE_wildMagicAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1709);
			match(T__392);
			setState(1710);
			match(EQUALS);
			setState(1711);
			match(BOOLEAN);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MetadataContext extends ParserRuleContext {
		public TerminalNode METADATA_MARKER() { return getToken(HexMapParser.METADATA_MARKER, 0); }
		public List<MetadataEntryContext> metadataEntry() {
			return getRuleContexts(MetadataEntryContext.class);
		}
		public MetadataEntryContext metadataEntry(int i) {
			return getRuleContext(MetadataEntryContext.class,i);
		}
		public MetadataContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_metadata; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMetadata(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMetadata(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMetadata(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MetadataContext metadata() throws RecognitionException {
		MetadataContext _localctx = new MetadataContext(_ctx, getState());
		enterRule(_localctx, 378, RULE_metadata);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1713);
			match(METADATA_MARKER);
			setState(1715); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1714);
				metadataEntry();
				}
				}
				setState(1717); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MetadataEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public MetadataAttributesContext metadataAttributes() {
			return getRuleContext(MetadataAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public MetadataEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_metadataEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMetadataEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMetadataEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMetadataEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MetadataEntryContext metadataEntry() throws RecognitionException {
		MetadataEntryContext _localctx = new MetadataEntryContext(_ctx, getState());
		enterRule(_localctx, 380, RULE_metadataEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1719);
			match(IDENTIFIER);
			setState(1720);
			match(COLON);
			setState(1721);
			metadataAttributes();
			setState(1722);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MetadataAttributesContext extends ParserRuleContext {
		public List<MetadataAttributeContext> metadataAttribute() {
			return getRuleContexts(MetadataAttributeContext.class);
		}
		public MetadataAttributeContext metadataAttribute(int i) {
			return getRuleContext(MetadataAttributeContext.class,i);
		}
		public MetadataAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_metadataAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMetadataAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMetadataAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMetadataAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MetadataAttributesContext metadataAttributes() throws RecognitionException {
		MetadataAttributesContext _localctx = new MetadataAttributesContext(_ctx, getState());
		enterRule(_localctx, 382, RULE_metadataAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1725); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1724);
				metadataAttribute();
				}
				}
				setState(1727); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( ((((_la - 394)) & ~0x3f) == 0 && ((1L << (_la - 394)) & 255L) != 0) );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class MetadataAttributeContext extends ParserRuleContext {
		public HexesAttrContext hexesAttr() {
			return getRuleContext(HexesAttrContext.class,0);
		}
		public DmNotesAttrContext dmNotesAttr() {
			return getRuleContext(DmNotesAttrContext.class,0);
		}
		public SessionHistoryAttrContext sessionHistoryAttr() {
			return getRuleContext(SessionHistoryAttrContext.class,0);
		}
		public PlayerDiscoveriesAttrContext playerDiscoveriesAttr() {
			return getRuleContext(PlayerDiscoveriesAttrContext.class,0);
		}
		public UnresolvedPlotsAttrContext unresolvedPlotsAttr() {
			return getRuleContext(UnresolvedPlotsAttrContext.class,0);
		}
		public NpcsMetAttrContext npcsMetAttr() {
			return getRuleContext(NpcsMetAttrContext.class,0);
		}
		public ImportantDatesAttrContext importantDatesAttr() {
			return getRuleContext(ImportantDatesAttrContext.class,0);
		}
		public TagsAttrContext tagsAttr() {
			return getRuleContext(TagsAttrContext.class,0);
		}
		public MetadataAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_metadataAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterMetadataAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitMetadataAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitMetadataAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MetadataAttributeContext metadataAttribute() throws RecognitionException {
		MetadataAttributeContext _localctx = new MetadataAttributeContext(_ctx, getState());
		enterRule(_localctx, 384, RULE_metadataAttribute);
		try {
			setState(1737);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__400:
				enterOuterAlt(_localctx, 1);
				{
				setState(1729);
				hexesAttr();
				}
				break;
			case T__393:
				enterOuterAlt(_localctx, 2);
				{
				setState(1730);
				dmNotesAttr();
				}
				break;
			case T__394:
				enterOuterAlt(_localctx, 3);
				{
				setState(1731);
				sessionHistoryAttr();
				}
				break;
			case T__395:
				enterOuterAlt(_localctx, 4);
				{
				setState(1732);
				playerDiscoveriesAttr();
				}
				break;
			case T__396:
				enterOuterAlt(_localctx, 5);
				{
				setState(1733);
				unresolvedPlotsAttr();
				}
				break;
			case T__397:
				enterOuterAlt(_localctx, 6);
				{
				setState(1734);
				npcsMetAttr();
				}
				break;
			case T__398:
				enterOuterAlt(_localctx, 7);
				{
				setState(1735);
				importantDatesAttr();
				}
				break;
			case T__399:
				enterOuterAlt(_localctx, 8);
				{
				setState(1736);
				tagsAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DmNotesAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public DmNotesAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_dmNotesAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterDmNotesAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitDmNotesAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitDmNotesAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DmNotesAttrContext dmNotesAttr() throws RecognitionException {
		DmNotesAttrContext _localctx = new DmNotesAttrContext(_ctx, getState());
		enterRule(_localctx, 386, RULE_dmNotesAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1739);
			match(T__393);
			setState(1740);
			match(EQUALS);
			setState(1741);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SessionHistoryAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<SessionLogContext> sessionLog() {
			return getRuleContexts(SessionLogContext.class);
		}
		public SessionLogContext sessionLog(int i) {
			return getRuleContext(SessionLogContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public SessionHistoryAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_sessionHistoryAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSessionHistoryAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSessionHistoryAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSessionHistoryAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SessionHistoryAttrContext sessionHistoryAttr() throws RecognitionException {
		SessionHistoryAttrContext _localctx = new SessionHistoryAttrContext(_ctx, getState());
		enterRule(_localctx, 388, RULE_sessionHistoryAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1743);
			match(T__394);
			setState(1744);
			match(EQUALS);
			setState(1745);
			match(LBRACKET);
			setState(1746);
			sessionLog();
			setState(1751);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(1747);
				match(COMMA);
				setState(1748);
				sessionLog();
				}
				}
				setState(1753);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(1754);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SessionLogContext extends ParserRuleContext {
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public SessionLogContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_sessionLog; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSessionLog(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSessionLog(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSessionLog(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SessionLogContext sessionLog() throws RecognitionException {
		SessionLogContext _localctx = new SessionLogContext(_ctx, getState());
		enterRule(_localctx, 390, RULE_sessionLog);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1756);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class PlayerDiscoveriesAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public PlayerDiscoveriesAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_playerDiscoveriesAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterPlayerDiscoveriesAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitPlayerDiscoveriesAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitPlayerDiscoveriesAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PlayerDiscoveriesAttrContext playerDiscoveriesAttr() throws RecognitionException {
		PlayerDiscoveriesAttrContext _localctx = new PlayerDiscoveriesAttrContext(_ctx, getState());
		enterRule(_localctx, 392, RULE_playerDiscoveriesAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1758);
			match(T__395);
			setState(1759);
			match(EQUALS);
			setState(1760);
			match(LBRACKET);
			setState(1769);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(1761);
				match(STRING_VALUE);
				setState(1766);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1762);
					match(COMMA);
					setState(1763);
					match(STRING_VALUE);
					}
					}
					setState(1768);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1771);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class UnresolvedPlotsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public UnresolvedPlotsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_unresolvedPlotsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterUnresolvedPlotsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitUnresolvedPlotsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitUnresolvedPlotsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final UnresolvedPlotsAttrContext unresolvedPlotsAttr() throws RecognitionException {
		UnresolvedPlotsAttrContext _localctx = new UnresolvedPlotsAttrContext(_ctx, getState());
		enterRule(_localctx, 394, RULE_unresolvedPlotsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1773);
			match(T__396);
			setState(1774);
			match(EQUALS);
			setState(1775);
			match(LBRACKET);
			setState(1784);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(1776);
				match(STRING_VALUE);
				setState(1781);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1777);
					match(COMMA);
					setState(1778);
					match(STRING_VALUE);
					}
					}
					setState(1783);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1786);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class NpcsMetAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public NpcsMetAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_npcsMetAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterNpcsMetAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitNpcsMetAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitNpcsMetAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final NpcsMetAttrContext npcsMetAttr() throws RecognitionException {
		NpcsMetAttrContext _localctx = new NpcsMetAttrContext(_ctx, getState());
		enterRule(_localctx, 396, RULE_npcsMetAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1788);
			match(T__397);
			setState(1789);
			match(EQUALS);
			setState(1790);
			match(LBRACKET);
			setState(1799);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(1791);
				match(STRING_VALUE);
				setState(1796);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1792);
					match(COMMA);
					setState(1793);
					match(STRING_VALUE);
					}
					}
					setState(1798);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1801);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ImportantDatesAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public ImportantDatesAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_importantDatesAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterImportantDatesAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitImportantDatesAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitImportantDatesAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ImportantDatesAttrContext importantDatesAttr() throws RecognitionException {
		ImportantDatesAttrContext _localctx = new ImportantDatesAttrContext(_ctx, getState());
		enterRule(_localctx, 398, RULE_importantDatesAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1803);
			match(T__398);
			setState(1804);
			match(EQUALS);
			setState(1805);
			match(LBRACKET);
			setState(1814);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(1806);
				match(STRING_VALUE);
				setState(1811);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1807);
					match(COMMA);
					setState(1808);
					match(STRING_VALUE);
					}
					}
					setState(1813);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1816);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TagsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> IDENTIFIER() { return getTokens(HexMapParser.IDENTIFIER); }
		public TerminalNode IDENTIFIER(int i) {
			return getToken(HexMapParser.IDENTIFIER, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public TagsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_tagsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTagsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTagsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTagsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TagsAttrContext tagsAttr() throws RecognitionException {
		TagsAttrContext _localctx = new TagsAttrContext(_ctx, getState());
		enterRule(_localctx, 400, RULE_tagsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1818);
			match(T__399);
			setState(1819);
			match(EQUALS);
			setState(1820);
			match(LBRACKET);
			setState(1829);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==IDENTIFIER) {
				{
				setState(1821);
				match(IDENTIFIER);
				setState(1826);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1822);
					match(COMMA);
					setState(1823);
					match(IDENTIFIER);
					}
					}
					setState(1828);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1831);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EncountersContext extends ParserRuleContext {
		public TerminalNode ENCOUNTERS_MARKER() { return getToken(HexMapParser.ENCOUNTERS_MARKER, 0); }
		public List<EncounterTableContext> encounterTable() {
			return getRuleContexts(EncounterTableContext.class);
		}
		public EncounterTableContext encounterTable(int i) {
			return getRuleContext(EncounterTableContext.class,i);
		}
		public EncountersContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_encounters; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterEncounters(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitEncounters(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitEncounters(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EncountersContext encounters() throws RecognitionException {
		EncountersContext _localctx = new EncountersContext(_ctx, getState());
		enterRule(_localctx, 402, RULE_encounters);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1833);
			match(ENCOUNTERS_MARKER);
			setState(1835); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1834);
				encounterTable();
				}
				}
				setState(1837); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EncounterTableContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public EncounterAttributesContext encounterAttributes() {
			return getRuleContext(EncounterAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public EncounterTableContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_encounterTable; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterEncounterTable(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitEncounterTable(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitEncounterTable(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EncounterTableContext encounterTable() throws RecognitionException {
		EncounterTableContext _localctx = new EncounterTableContext(_ctx, getState());
		enterRule(_localctx, 404, RULE_encounterTable);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1839);
			match(IDENTIFIER);
			setState(1840);
			match(COLON);
			setState(1841);
			encounterAttributes();
			setState(1842);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EncounterAttributesContext extends ParserRuleContext {
		public HexesAttrContext hexesAttr() {
			return getRuleContext(HexesAttrContext.class,0);
		}
		public EncounterListContext encounterList() {
			return getRuleContext(EncounterListContext.class,0);
		}
		public EncounterAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_encounterAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterEncounterAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitEncounterAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitEncounterAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EncounterAttributesContext encounterAttributes() throws RecognitionException {
		EncounterAttributesContext _localctx = new EncounterAttributesContext(_ctx, getState());
		enterRule(_localctx, 406, RULE_encounterAttributes);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1844);
			hexesAttr();
			setState(1845);
			encounterList();
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class HexesAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<CoordinateContext> coordinate() {
			return getRuleContexts(CoordinateContext.class);
		}
		public CoordinateContext coordinate(int i) {
			return getRuleContext(CoordinateContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public HexesAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_hexesAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterHexesAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitHexesAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitHexesAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HexesAttrContext hexesAttr() throws RecognitionException {
		HexesAttrContext _localctx = new HexesAttrContext(_ctx, getState());
		enterRule(_localctx, 408, RULE_hexesAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1847);
			match(T__400);
			setState(1848);
			match(EQUALS);
			setState(1849);
			match(LBRACKET);
			setState(1850);
			coordinate();
			setState(1855);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(1851);
				match(COMMA);
				setState(1852);
				coordinate();
				}
				}
				setState(1857);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(1858);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EncounterListContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<EncounterEntryContext> encounterEntry() {
			return getRuleContexts(EncounterEntryContext.class);
		}
		public EncounterEntryContext encounterEntry(int i) {
			return getRuleContext(EncounterEntryContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public EncounterListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_encounterList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterEncounterList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitEncounterList(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitEncounterList(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EncounterListContext encounterList() throws RecognitionException {
		EncounterListContext _localctx = new EncounterListContext(_ctx, getState());
		enterRule(_localctx, 410, RULE_encounterList);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1860);
			match(T__401);
			setState(1861);
			match(EQUALS);
			setState(1862);
			match(LBRACKET);
			setState(1863);
			encounterEntry();
			setState(1868);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(1864);
				match(COMMA);
				setState(1865);
				encounterEntry();
				}
				}
				setState(1870);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(1871);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class EncounterEntryContext extends ParserRuleContext {
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public EncounterEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_encounterEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterEncounterEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitEncounterEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitEncounterEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EncounterEntryContext encounterEntry() throws RecognitionException {
		EncounterEntryContext _localctx = new EncounterEntryContext(_ctx, getState());
		enterRule(_localctx, 412, RULE_encounterEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1873);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class FactionsContext extends ParserRuleContext {
		public TerminalNode FACTIONS_MARKER() { return getToken(HexMapParser.FACTIONS_MARKER, 0); }
		public List<FactionEntryContext> factionEntry() {
			return getRuleContexts(FactionEntryContext.class);
		}
		public FactionEntryContext factionEntry(int i) {
			return getRuleContext(FactionEntryContext.class,i);
		}
		public FactionsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_factions; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterFactions(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitFactions(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitFactions(this);
			else return visitor.visitChildren(this);
		}
	}

	public final FactionsContext factions() throws RecognitionException {
		FactionsContext _localctx = new FactionsContext(_ctx, getState());
		enterRule(_localctx, 414, RULE_factions);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1875);
			match(FACTIONS_MARKER);
			setState(1877); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1876);
				factionEntry();
				}
				}
				setState(1879); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class FactionEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public FactionAttributesContext factionAttributes() {
			return getRuleContext(FactionAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public FactionEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_factionEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterFactionEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitFactionEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitFactionEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final FactionEntryContext factionEntry() throws RecognitionException {
		FactionEntryContext _localctx = new FactionEntryContext(_ctx, getState());
		enterRule(_localctx, 416, RULE_factionEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1881);
			match(IDENTIFIER);
			setState(1882);
			match(COLON);
			setState(1883);
			factionAttributes();
			setState(1884);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class FactionAttributesContext extends ParserRuleContext {
		public List<FactionAttributeContext> factionAttribute() {
			return getRuleContexts(FactionAttributeContext.class);
		}
		public FactionAttributeContext factionAttribute(int i) {
			return getRuleContext(FactionAttributeContext.class,i);
		}
		public FactionAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_factionAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterFactionAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitFactionAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitFactionAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final FactionAttributesContext factionAttributes() throws RecognitionException {
		FactionAttributesContext _localctx = new FactionAttributesContext(_ctx, getState());
		enterRule(_localctx, 418, RULE_factionAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1887); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1886);
				factionAttribute();
				}
				}
				setState(1889); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( ((((_la - 120)) & ~0x3f) == 0 && ((1L << (_la - 120)) & 515L) != 0) || ((((_la - 403)) & ~0x3f) == 0 && ((1L << (_la - 403)) & 31L) != 0) );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class FactionAttributeContext extends ParserRuleContext {
		public NameAttrContext nameAttr() {
			return getRuleContext(NameAttrContext.class,0);
		}
		public DescriptionAttrContext descriptionAttr() {
			return getRuleContext(DescriptionAttrContext.class,0);
		}
		public TerritoryAttrContext territoryAttr() {
			return getRuleContext(TerritoryAttrContext.class,0);
		}
		public AlignmentAttrContext alignmentAttr() {
			return getRuleContext(AlignmentAttrContext.class,0);
		}
		public RelationshipsAttrContext relationshipsAttr() {
			return getRuleContext(RelationshipsAttrContext.class,0);
		}
		public GoalsAttrContext goalsAttr() {
			return getRuleContext(GoalsAttrContext.class,0);
		}
		public ResourcesAttrContext resourcesAttr() {
			return getRuleContext(ResourcesAttrContext.class,0);
		}
		public InfluenceAttrContext influenceAttr() {
			return getRuleContext(InfluenceAttrContext.class,0);
		}
		public FactionAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_factionAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterFactionAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitFactionAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitFactionAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final FactionAttributeContext factionAttribute() throws RecognitionException {
		FactionAttributeContext _localctx = new FactionAttributeContext(_ctx, getState());
		enterRule(_localctx, 420, RULE_factionAttribute);
		try {
			setState(1899);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__119:
				enterOuterAlt(_localctx, 1);
				{
				setState(1891);
				nameAttr();
				}
				break;
			case T__120:
				enterOuterAlt(_localctx, 2);
				{
				setState(1892);
				descriptionAttr();
				}
				break;
			case T__402:
				enterOuterAlt(_localctx, 3);
				{
				setState(1893);
				territoryAttr();
				}
				break;
			case T__403:
				enterOuterAlt(_localctx, 4);
				{
				setState(1894);
				alignmentAttr();
				}
				break;
			case T__404:
				enterOuterAlt(_localctx, 5);
				{
				setState(1895);
				relationshipsAttr();
				}
				break;
			case T__405:
				enterOuterAlt(_localctx, 6);
				{
				setState(1896);
				goalsAttr();
				}
				break;
			case T__128:
				enterOuterAlt(_localctx, 7);
				{
				setState(1897);
				resourcesAttr();
				}
				break;
			case T__406:
				enterOuterAlt(_localctx, 8);
				{
				setState(1898);
				influenceAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TerritoryAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<CoordinateContext> coordinate() {
			return getRuleContexts(CoordinateContext.class);
		}
		public CoordinateContext coordinate(int i) {
			return getRuleContext(CoordinateContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public TerritoryAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_territoryAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTerritoryAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTerritoryAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTerritoryAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TerritoryAttrContext territoryAttr() throws RecognitionException {
		TerritoryAttrContext _localctx = new TerritoryAttrContext(_ctx, getState());
		enterRule(_localctx, 422, RULE_territoryAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1901);
			match(T__402);
			setState(1902);
			match(EQUALS);
			setState(1903);
			match(LBRACKET);
			setState(1904);
			coordinate();
			setState(1909);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(1905);
				match(COMMA);
				setState(1906);
				coordinate();
				}
				}
				setState(1911);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(1912);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class AlignmentAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public AlignmentAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_alignmentAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterAlignmentAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitAlignmentAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitAlignmentAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final AlignmentAttrContext alignmentAttr() throws RecognitionException {
		AlignmentAttrContext _localctx = new AlignmentAttrContext(_ctx, getState());
		enterRule(_localctx, 424, RULE_alignmentAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1914);
			match(T__403);
			setState(1915);
			match(EQUALS);
			setState(1916);
			match(IDENTIFIER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RelationshipsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<RelationshipContext> relationship() {
			return getRuleContexts(RelationshipContext.class);
		}
		public RelationshipContext relationship(int i) {
			return getRuleContext(RelationshipContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public RelationshipsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_relationshipsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterRelationshipsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitRelationshipsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitRelationshipsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RelationshipsAttrContext relationshipsAttr() throws RecognitionException {
		RelationshipsAttrContext _localctx = new RelationshipsAttrContext(_ctx, getState());
		enterRule(_localctx, 426, RULE_relationshipsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1918);
			match(T__404);
			setState(1919);
			match(EQUALS);
			setState(1920);
			match(LBRACKET);
			setState(1921);
			relationship();
			setState(1926);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(1922);
				match(COMMA);
				setState(1923);
				relationship();
				}
				}
				setState(1928);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(1929);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RelationshipContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public RelationshipContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_relationship; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterRelationship(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitRelationship(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitRelationship(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RelationshipContext relationship() throws RecognitionException {
		RelationshipContext _localctx = new RelationshipContext(_ctx, getState());
		enterRule(_localctx, 428, RULE_relationship);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1931);
			match(IDENTIFIER);
			setState(1932);
			match(COLON);
			setState(1933);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class GoalsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public GoalsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_goalsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterGoalsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitGoalsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitGoalsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final GoalsAttrContext goalsAttr() throws RecognitionException {
		GoalsAttrContext _localctx = new GoalsAttrContext(_ctx, getState());
		enterRule(_localctx, 430, RULE_goalsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1935);
			match(T__405);
			setState(1936);
			match(EQUALS);
			setState(1937);
			match(LBRACKET);
			setState(1946);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(1938);
				match(STRING_VALUE);
				setState(1943);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(1939);
					match(COMMA);
					setState(1940);
					match(STRING_VALUE);
					}
					}
					setState(1945);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(1948);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class InfluenceAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode INTEGER() { return getToken(HexMapParser.INTEGER, 0); }
		public InfluenceAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_influenceAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterInfluenceAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitInfluenceAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitInfluenceAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final InfluenceAttrContext influenceAttr() throws RecognitionException {
		InfluenceAttrContext _localctx = new InfluenceAttrContext(_ctx, getState());
		enterRule(_localctx, 432, RULE_influenceAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1950);
			match(T__406);
			setState(1951);
			match(EQUALS);
			setState(1952);
			match(INTEGER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RegionsContext extends ParserRuleContext {
		public TerminalNode REGIONS_MARKER() { return getToken(HexMapParser.REGIONS_MARKER, 0); }
		public List<RegionEntryContext> regionEntry() {
			return getRuleContexts(RegionEntryContext.class);
		}
		public RegionEntryContext regionEntry(int i) {
			return getRuleContext(RegionEntryContext.class,i);
		}
		public RegionsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_regions; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterRegions(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitRegions(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitRegions(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RegionsContext regions() throws RecognitionException {
		RegionsContext _localctx = new RegionsContext(_ctx, getState());
		enterRule(_localctx, 434, RULE_regions);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1954);
			match(REGIONS_MARKER);
			setState(1956); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1955);
				regionEntry();
				}
				}
				setState(1958); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==IDENTIFIER );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RegionEntryContext extends ParserRuleContext {
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public RegionAttributesContext regionAttributes() {
			return getRuleContext(RegionAttributesContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(HexMapParser.NEWLINE, 0); }
		public RegionEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_regionEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterRegionEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitRegionEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitRegionEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RegionEntryContext regionEntry() throws RecognitionException {
		RegionEntryContext _localctx = new RegionEntryContext(_ctx, getState());
		enterRule(_localctx, 436, RULE_regionEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1960);
			match(IDENTIFIER);
			setState(1961);
			match(COLON);
			setState(1962);
			regionAttributes();
			setState(1963);
			match(NEWLINE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RegionAttributesContext extends ParserRuleContext {
		public List<RegionAttributeContext> regionAttribute() {
			return getRuleContexts(RegionAttributeContext.class);
		}
		public RegionAttributeContext regionAttribute(int i) {
			return getRuleContext(RegionAttributeContext.class,i);
		}
		public RegionAttributesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_regionAttributes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterRegionAttributes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitRegionAttributes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitRegionAttributes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RegionAttributesContext regionAttributes() throws RecognitionException {
		RegionAttributesContext _localctx = new RegionAttributesContext(_ctx, getState());
		enterRule(_localctx, 438, RULE_regionAttributes);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1966); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1965);
				regionAttribute();
				}
				}
				setState(1968); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( ((((_la - 120)) & ~0x3f) == 0 && ((1L << (_la - 120)) & 67L) != 0) || ((((_la - 401)) & ~0x3f) == 0 && ((1L << (_la - 401)) & 1040513L) != 0) );
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RegionAttributeContext extends ParserRuleContext {
		public NameAttrContext nameAttr() {
			return getRuleContext(NameAttrContext.class,0);
		}
		public DescriptionAttrContext descriptionAttr() {
			return getRuleContext(DescriptionAttrContext.class,0);
		}
		public HexesAttrContext hexesAttr() {
			return getRuleContext(HexesAttrContext.class,0);
		}
		public BordersAttrContext bordersAttr() {
			return getRuleContext(BordersAttrContext.class,0);
		}
		public RegionGroupAttrContext regionGroupAttr() {
			return getRuleContext(RegionGroupAttrContext.class,0);
		}
		public ParentRegionAttrContext parentRegionAttr() {
			return getRuleContext(ParentRegionAttrContext.class,0);
		}
		public SubRegionsAttrContext subRegionsAttr() {
			return getRuleContext(SubRegionsAttrContext.class,0);
		}
		public TerrainTypeAttrContext terrainTypeAttr() {
			return getRuleContext(TerrainTypeAttrContext.class,0);
		}
		public ClimateAttrContext climateAttr() {
			return getRuleContext(ClimateAttrContext.class,0);
		}
		public DangerLevelAttrContext dangerLevelAttr() {
			return getRuleContext(DangerLevelAttrContext.class,0);
		}
		public RulerAttrContext rulerAttr() {
			return getRuleContext(RulerAttrContext.class,0);
		}
		public SpecialRulesAttrContext specialRulesAttr() {
			return getRuleContext(SpecialRulesAttrContext.class,0);
		}
		public RegionAttributeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_regionAttribute; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterRegionAttribute(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitRegionAttribute(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitRegionAttribute(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RegionAttributeContext regionAttribute() throws RecognitionException {
		RegionAttributeContext _localctx = new RegionAttributeContext(_ctx, getState());
		enterRule(_localctx, 440, RULE_regionAttribute);
		try {
			setState(1982);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__119:
				enterOuterAlt(_localctx, 1);
				{
				setState(1970);
				nameAttr();
				}
				break;
			case T__120:
				enterOuterAlt(_localctx, 2);
				{
				setState(1971);
				descriptionAttr();
				}
				break;
			case T__400:
				enterOuterAlt(_localctx, 3);
				{
				setState(1972);
				hexesAttr();
				}
				break;
			case T__407:
				enterOuterAlt(_localctx, 4);
				{
				setState(1973);
				bordersAttr();
				}
				break;
			case T__413:
				enterOuterAlt(_localctx, 5);
				{
				setState(1974);
				regionGroupAttr();
				}
				break;
			case T__414:
				enterOuterAlt(_localctx, 6);
				{
				setState(1975);
				parentRegionAttr();
				}
				break;
			case T__415:
				enterOuterAlt(_localctx, 7);
				{
				setState(1976);
				subRegionsAttr();
				}
				break;
			case T__416:
				enterOuterAlt(_localctx, 8);
				{
				setState(1977);
				terrainTypeAttr();
				}
				break;
			case T__417:
				enterOuterAlt(_localctx, 9);
				{
				setState(1978);
				climateAttr();
				}
				break;
			case T__125:
				enterOuterAlt(_localctx, 10);
				{
				setState(1979);
				dangerLevelAttr();
				}
				break;
			case T__418:
				enterOuterAlt(_localctx, 11);
				{
				setState(1980);
				rulerAttr();
				}
				break;
			case T__419:
				enterOuterAlt(_localctx, 12);
				{
				setState(1981);
				specialRulesAttr();
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class BordersAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<BorderDefinitionContext> borderDefinition() {
			return getRuleContexts(BorderDefinitionContext.class);
		}
		public BorderDefinitionContext borderDefinition(int i) {
			return getRuleContext(BorderDefinitionContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public BordersAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_bordersAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterBordersAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitBordersAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitBordersAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BordersAttrContext bordersAttr() throws RecognitionException {
		BordersAttrContext _localctx = new BordersAttrContext(_ctx, getState());
		enterRule(_localctx, 442, RULE_bordersAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1984);
			match(T__407);
			setState(1985);
			match(EQUALS);
			setState(1986);
			match(LBRACKET);
			setState(1987);
			borderDefinition();
			setState(1992);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(1988);
				match(COMMA);
				setState(1989);
				borderDefinition();
				}
				}
				setState(1994);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(1995);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class BorderDefinitionContext extends ParserRuleContext {
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<CoordinateContext> coordinate() {
			return getRuleContexts(CoordinateContext.class);
		}
		public CoordinateContext coordinate(int i) {
			return getRuleContext(CoordinateContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public BorderPropertiesContext borderProperties() {
			return getRuleContext(BorderPropertiesContext.class,0);
		}
		public BorderDefinitionContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_borderDefinition; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterBorderDefinition(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitBorderDefinition(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitBorderDefinition(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BorderDefinitionContext borderDefinition() throws RecognitionException {
		BorderDefinitionContext _localctx = new BorderDefinitionContext(_ctx, getState());
		enterRule(_localctx, 444, RULE_borderDefinition);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1997);
			match(LBRACKET);
			setState(1998);
			coordinate();
			setState(2001); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(1999);
				match(COMMA);
				setState(2000);
				coordinate();
				}
				}
				setState(2003); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( _la==COMMA );
			setState(2005);
			match(RBRACKET);
			setState(2007);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==COLON) {
				{
				setState(2006);
				borderProperties();
				}
			}

			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class BorderPropertiesContext extends ParserRuleContext {
		public TerminalNode COLON() { return getToken(HexMapParser.COLON, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public List<BorderPropertyContext> borderProperty() {
			return getRuleContexts(BorderPropertyContext.class);
		}
		public BorderPropertyContext borderProperty(int i) {
			return getRuleContext(BorderPropertyContext.class,i);
		}
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public BorderPropertiesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_borderProperties; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterBorderProperties(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitBorderProperties(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitBorderProperties(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BorderPropertiesContext borderProperties() throws RecognitionException {
		BorderPropertiesContext _localctx = new BorderPropertiesContext(_ctx, getState());
		enterRule(_localctx, 446, RULE_borderProperties);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(2009);
			match(COLON);
			setState(2010);
			match(LBRACKET);
			setState(2011);
			borderProperty();
			setState(2016);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(2012);
				match(COMMA);
				setState(2013);
				borderProperty();
				}
				}
				setState(2018);
				_errHandler.sync(this);
				_la = _input.LA(1);
			}
			setState(2019);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class BorderPropertyContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public TerminalNode BOOLEAN() { return getToken(HexMapParser.BOOLEAN, 0); }
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public BorderPropertyContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_borderProperty; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterBorderProperty(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitBorderProperty(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitBorderProperty(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BorderPropertyContext borderProperty() throws RecognitionException {
		BorderPropertyContext _localctx = new BorderPropertyContext(_ctx, getState());
		enterRule(_localctx, 448, RULE_borderProperty);
		int _la;
		try {
			setState(2047);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case T__408:
				enterOuterAlt(_localctx, 1);
				{
				setState(2021);
				match(T__408);
				setState(2022);
				match(EQUALS);
				setState(2023);
				match(STRING_VALUE);
				}
				break;
			case T__409:
				enterOuterAlt(_localctx, 2);
				{
				setState(2024);
				match(T__409);
				setState(2025);
				match(EQUALS);
				setState(2026);
				match(STRING_VALUE);
				}
				break;
			case T__410:
				enterOuterAlt(_localctx, 3);
				{
				setState(2027);
				match(T__410);
				setState(2028);
				match(EQUALS);
				setState(2029);
				match(BOOLEAN);
				}
				break;
			case T__411:
				enterOuterAlt(_localctx, 4);
				{
				setState(2030);
				match(T__411);
				setState(2031);
				match(EQUALS);
				setState(2032);
				match(IDENTIFIER);
				}
				break;
			case T__412:
				enterOuterAlt(_localctx, 5);
				{
				setState(2033);
				match(T__412);
				setState(2034);
				match(EQUALS);
				setState(2035);
				match(LBRACKET);
				setState(2044);
				_errHandler.sync(this);
				_la = _input.LA(1);
				if (_la==STRING_VALUE) {
					{
					setState(2036);
					match(STRING_VALUE);
					setState(2041);
					_errHandler.sync(this);
					_la = _input.LA(1);
					while (_la==COMMA) {
						{
						{
						setState(2037);
						match(COMMA);
						setState(2038);
						match(STRING_VALUE);
						}
						}
						setState(2043);
						_errHandler.sync(this);
						_la = _input.LA(1);
					}
					}
				}

				setState(2046);
				match(RBRACKET);
				}
				break;
			default:
				throw new NoViableAltException(this);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RegionGroupAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> IDENTIFIER() { return getTokens(HexMapParser.IDENTIFIER); }
		public TerminalNode IDENTIFIER(int i) {
			return getToken(HexMapParser.IDENTIFIER, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public RegionGroupAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_regionGroupAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterRegionGroupAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitRegionGroupAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitRegionGroupAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RegionGroupAttrContext regionGroupAttr() throws RecognitionException {
		RegionGroupAttrContext _localctx = new RegionGroupAttrContext(_ctx, getState());
		enterRule(_localctx, 450, RULE_regionGroupAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(2049);
			match(T__413);
			setState(2050);
			match(EQUALS);
			setState(2051);
			match(LBRACKET);
			setState(2060);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==IDENTIFIER) {
				{
				setState(2052);
				match(IDENTIFIER);
				setState(2057);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(2053);
					match(COMMA);
					setState(2054);
					match(IDENTIFIER);
					}
					}
					setState(2059);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(2062);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ParentRegionAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public ParentRegionAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_parentRegionAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterParentRegionAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitParentRegionAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitParentRegionAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ParentRegionAttrContext parentRegionAttr() throws RecognitionException {
		ParentRegionAttrContext _localctx = new ParentRegionAttrContext(_ctx, getState());
		enterRule(_localctx, 452, RULE_parentRegionAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(2064);
			match(T__414);
			setState(2065);
			match(EQUALS);
			setState(2066);
			match(IDENTIFIER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SubRegionsAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> IDENTIFIER() { return getTokens(HexMapParser.IDENTIFIER); }
		public TerminalNode IDENTIFIER(int i) {
			return getToken(HexMapParser.IDENTIFIER, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public SubRegionsAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_subRegionsAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSubRegionsAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSubRegionsAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSubRegionsAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SubRegionsAttrContext subRegionsAttr() throws RecognitionException {
		SubRegionsAttrContext _localctx = new SubRegionsAttrContext(_ctx, getState());
		enterRule(_localctx, 454, RULE_subRegionsAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(2068);
			match(T__415);
			setState(2069);
			match(EQUALS);
			setState(2070);
			match(LBRACKET);
			setState(2079);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==IDENTIFIER) {
				{
				setState(2071);
				match(IDENTIFIER);
				setState(2076);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(2072);
					match(COMMA);
					setState(2073);
					match(IDENTIFIER);
					}
					}
					setState(2078);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(2081);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TerrainTypeAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TerrainTypeAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_terrainTypeAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTerrainTypeAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTerrainTypeAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTerrainTypeAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TerrainTypeAttrContext terrainTypeAttr() throws RecognitionException {
		TerrainTypeAttrContext _localctx = new TerrainTypeAttrContext(_ctx, getState());
		enterRule(_localctx, 456, RULE_terrainTypeAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(2083);
			match(T__416);
			setState(2084);
			match(EQUALS);
			setState(2085);
			match(IDENTIFIER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class ClimateAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public ClimateAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_climateAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterClimateAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitClimateAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitClimateAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ClimateAttrContext climateAttr() throws RecognitionException {
		ClimateAttrContext _localctx = new ClimateAttrContext(_ctx, getState());
		enterRule(_localctx, 458, RULE_climateAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(2087);
			match(T__417);
			setState(2088);
			match(EQUALS);
			setState(2089);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class RulerAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode STRING_VALUE() { return getToken(HexMapParser.STRING_VALUE, 0); }
		public RulerAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_rulerAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterRulerAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitRulerAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitRulerAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RulerAttrContext rulerAttr() throws RecognitionException {
		RulerAttrContext _localctx = new RulerAttrContext(_ctx, getState());
		enterRule(_localctx, 460, RULE_rulerAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(2091);
			match(T__418);
			setState(2092);
			match(EQUALS);
			setState(2093);
			match(STRING_VALUE);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class SpecialRulesAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode LBRACKET() { return getToken(HexMapParser.LBRACKET, 0); }
		public TerminalNode RBRACKET() { return getToken(HexMapParser.RBRACKET, 0); }
		public List<TerminalNode> STRING_VALUE() { return getTokens(HexMapParser.STRING_VALUE); }
		public TerminalNode STRING_VALUE(int i) {
			return getToken(HexMapParser.STRING_VALUE, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public SpecialRulesAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_specialRulesAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterSpecialRulesAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitSpecialRulesAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitSpecialRulesAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SpecialRulesAttrContext specialRulesAttr() throws RecognitionException {
		SpecialRulesAttrContext _localctx = new SpecialRulesAttrContext(_ctx, getState());
		enterRule(_localctx, 462, RULE_specialRulesAttr);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(2095);
			match(T__419);
			setState(2096);
			match(EQUALS);
			setState(2097);
			match(LBRACKET);
			setState(2106);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (_la==STRING_VALUE) {
				{
				setState(2098);
				match(STRING_VALUE);
				setState(2103);
				_errHandler.sync(this);
				_la = _input.LA(1);
				while (_la==COMMA) {
					{
					{
					setState(2099);
					match(COMMA);
					setState(2100);
					match(STRING_VALUE);
					}
					}
					setState(2105);
					_errHandler.sync(this);
					_la = _input.LA(1);
				}
				}
			}

			setState(2108);
			match(RBRACKET);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class CoordinateContext extends ParserRuleContext {
		public List<TerminalNode> INTEGER() { return getTokens(HexMapParser.INTEGER); }
		public TerminalNode INTEGER(int i) {
			return getToken(HexMapParser.INTEGER, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(HexMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(HexMapParser.COMMA, i);
		}
		public CoordinateContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_coordinate; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterCoordinate(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitCoordinate(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitCoordinate(this);
			else return visitor.visitChildren(this);
		}
	}

	public final CoordinateContext coordinate() throws RecognitionException {
		CoordinateContext _localctx = new CoordinateContext(_ctx, getState());
		enterRule(_localctx, 464, RULE_coordinate);
		try {
			setState(2118);
			_errHandler.sync(this);
			switch ( getInterpreter().adaptivePredict(_input,150,_ctx) ) {
			case 1:
				enterOuterAlt(_localctx, 1);
				{
				setState(2110);
				match(INTEGER);
				setState(2111);
				match(COMMA);
				setState(2112);
				match(INTEGER);
				}
				break;
			case 2:
				enterOuterAlt(_localctx, 2);
				{
				setState(2113);
				match(INTEGER);
				setState(2114);
				match(COMMA);
				setState(2115);
				match(INTEGER);
				setState(2116);
				match(COMMA);
				setState(2117);
				match(INTEGER);
				}
				break;
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	@SuppressWarnings("CheckReturnValue")
	public static class TypeAttrContext extends ParserRuleContext {
		public TerminalNode EQUALS() { return getToken(HexMapParser.EQUALS, 0); }
		public TerminalNode IDENTIFIER() { return getToken(HexMapParser.IDENTIFIER, 0); }
		public TypeAttrContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_typeAttr; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).enterTypeAttr(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof HexMapListener ) ((HexMapListener)listener).exitTypeAttr(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof HexMapVisitor ) return ((HexMapVisitor<? extends T>)visitor).visitTypeAttr(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TypeAttrContext typeAttr() throws RecognitionException {
		TypeAttrContext _localctx = new TypeAttrContext(_ctx, getState());
		enterRule(_localctx, 466, RULE_typeAttr);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(2120);
			match(T__408);
			setState(2121);
			match(EQUALS);
			setState(2122);
			match(IDENTIFIER);
			}
		}
		catch (RecognitionException re) {
			_localctx.exception = re;
			_errHandler.reportError(this, re);
			_errHandler.recover(this, re);
		}
		finally {
			exitRule();
		}
		return _localctx;
	}

	public static final String _serializedATN =
		"\u0004\u0001\u01ca\u084d\u0002\u0000\u0007\u0000\u0002\u0001\u0007\u0001"+
		"\u0002\u0002\u0007\u0002\u0002\u0003\u0007\u0003\u0002\u0004\u0007\u0004"+
		"\u0002\u0005\u0007\u0005\u0002\u0006\u0007\u0006\u0002\u0007\u0007\u0007"+
		"\u0002\b\u0007\b\u0002\t\u0007\t\u0002\n\u0007\n\u0002\u000b\u0007\u000b"+
		"\u0002\f\u0007\f\u0002\r\u0007\r\u0002\u000e\u0007\u000e\u0002\u000f\u0007"+
		"\u000f\u0002\u0010\u0007\u0010\u0002\u0011\u0007\u0011\u0002\u0012\u0007"+
		"\u0012\u0002\u0013\u0007\u0013\u0002\u0014\u0007\u0014\u0002\u0015\u0007"+
		"\u0015\u0002\u0016\u0007\u0016\u0002\u0017\u0007\u0017\u0002\u0018\u0007"+
		"\u0018\u0002\u0019\u0007\u0019\u0002\u001a\u0007\u001a\u0002\u001b\u0007"+
		"\u001b\u0002\u001c\u0007\u001c\u0002\u001d\u0007\u001d\u0002\u001e\u0007"+
		"\u001e\u0002\u001f\u0007\u001f\u0002 \u0007 \u0002!\u0007!\u0002\"\u0007"+
		"\"\u0002#\u0007#\u0002$\u0007$\u0002%\u0007%\u0002&\u0007&\u0002\'\u0007"+
		"\'\u0002(\u0007(\u0002)\u0007)\u0002*\u0007*\u0002+\u0007+\u0002,\u0007"+
		",\u0002-\u0007-\u0002.\u0007.\u0002/\u0007/\u00020\u00070\u00021\u0007"+
		"1\u00022\u00072\u00023\u00073\u00024\u00074\u00025\u00075\u00026\u0007"+
		"6\u00027\u00077\u00028\u00078\u00029\u00079\u0002:\u0007:\u0002;\u0007"+
		";\u0002<\u0007<\u0002=\u0007=\u0002>\u0007>\u0002?\u0007?\u0002@\u0007"+
		"@\u0002A\u0007A\u0002B\u0007B\u0002C\u0007C\u0002D\u0007D\u0002E\u0007"+
		"E\u0002F\u0007F\u0002G\u0007G\u0002H\u0007H\u0002I\u0007I\u0002J\u0007"+
		"J\u0002K\u0007K\u0002L\u0007L\u0002M\u0007M\u0002N\u0007N\u0002O\u0007"+
		"O\u0002P\u0007P\u0002Q\u0007Q\u0002R\u0007R\u0002S\u0007S\u0002T\u0007"+
		"T\u0002U\u0007U\u0002V\u0007V\u0002W\u0007W\u0002X\u0007X\u0002Y\u0007"+
		"Y\u0002Z\u0007Z\u0002[\u0007[\u0002\\\u0007\\\u0002]\u0007]\u0002^\u0007"+
		"^\u0002_\u0007_\u0002`\u0007`\u0002a\u0007a\u0002b\u0007b\u0002c\u0007"+
		"c\u0002d\u0007d\u0002e\u0007e\u0002f\u0007f\u0002g\u0007g\u0002h\u0007"+
		"h\u0002i\u0007i\u0002j\u0007j\u0002k\u0007k\u0002l\u0007l\u0002m\u0007"+
		"m\u0002n\u0007n\u0002o\u0007o\u0002p\u0007p\u0002q\u0007q\u0002r\u0007"+
		"r\u0002s\u0007s\u0002t\u0007t\u0002u\u0007u\u0002v\u0007v\u0002w\u0007"+
		"w\u0002x\u0007x\u0002y\u0007y\u0002z\u0007z\u0002{\u0007{\u0002|\u0007"+
		"|\u0002}\u0007}\u0002~\u0007~\u0002\u007f\u0007\u007f\u0002\u0080\u0007"+
		"\u0080\u0002\u0081\u0007\u0081\u0002\u0082\u0007\u0082\u0002\u0083\u0007"+
		"\u0083\u0002\u0084\u0007\u0084\u0002\u0085\u0007\u0085\u0002\u0086\u0007"+
		"\u0086\u0002\u0087\u0007\u0087\u0002\u0088\u0007\u0088\u0002\u0089\u0007"+
		"\u0089\u0002\u008a\u0007\u008a\u0002\u008b\u0007\u008b\u0002\u008c\u0007"+
		"\u008c\u0002\u008d\u0007\u008d\u0002\u008e\u0007\u008e\u0002\u008f\u0007"+
		"\u008f\u0002\u0090\u0007\u0090\u0002\u0091\u0007\u0091\u0002\u0092\u0007"+
		"\u0092\u0002\u0093\u0007\u0093\u0002\u0094\u0007\u0094\u0002\u0095\u0007"+
		"\u0095\u0002\u0096\u0007\u0096\u0002\u0097\u0007\u0097\u0002\u0098\u0007"+
		"\u0098\u0002\u0099\u0007\u0099\u0002\u009a\u0007\u009a\u0002\u009b\u0007"+
		"\u009b\u0002\u009c\u0007\u009c\u0002\u009d\u0007\u009d\u0002\u009e\u0007"+
		"\u009e\u0002\u009f\u0007\u009f\u0002\u00a0\u0007\u00a0\u0002\u00a1\u0007"+
		"\u00a1\u0002\u00a2\u0007\u00a2\u0002\u00a3\u0007\u00a3\u0002\u00a4\u0007"+
		"\u00a4\u0002\u00a5\u0007\u00a5\u0002\u00a6\u0007\u00a6\u0002\u00a7\u0007"+
		"\u00a7\u0002\u00a8\u0007\u00a8\u0002\u00a9\u0007\u00a9\u0002\u00aa\u0007"+
		"\u00aa\u0002\u00ab\u0007\u00ab\u0002\u00ac\u0007\u00ac\u0002\u00ad\u0007"+
		"\u00ad\u0002\u00ae\u0007\u00ae\u0002\u00af\u0007\u00af\u0002\u00b0\u0007"+
		"\u00b0\u0002\u00b1\u0007\u00b1\u0002\u00b2\u0007\u00b2\u0002\u00b3\u0007"+
		"\u00b3\u0002\u00b4\u0007\u00b4\u0002\u00b5\u0007\u00b5\u0002\u00b6\u0007"+
		"\u00b6\u0002\u00b7\u0007\u00b7\u0002\u00b8\u0007\u00b8\u0002\u00b9\u0007"+
		"\u00b9\u0002\u00ba\u0007\u00ba\u0002\u00bb\u0007\u00bb\u0002\u00bc\u0007"+
		"\u00bc\u0002\u00bd\u0007\u00bd\u0002\u00be\u0007\u00be\u0002\u00bf\u0007"+
		"\u00bf\u0002\u00c0\u0007\u00c0\u0002\u00c1\u0007\u00c1\u0002\u00c2\u0007"+
		"\u00c2\u0002\u00c3\u0007\u00c3\u0002\u00c4\u0007\u00c4\u0002\u00c5\u0007"+
		"\u00c5\u0002\u00c6\u0007\u00c6\u0002\u00c7\u0007\u00c7\u0002\u00c8\u0007"+
		"\u00c8\u0002\u00c9\u0007\u00c9\u0002\u00ca\u0007\u00ca\u0002\u00cb\u0007"+
		"\u00cb\u0002\u00cc\u0007\u00cc\u0002\u00cd\u0007\u00cd\u0002\u00ce\u0007"+
		"\u00ce\u0002\u00cf\u0007\u00cf\u0002\u00d0\u0007\u00d0\u0002\u00d1\u0007"+
		"\u00d1\u0002\u00d2\u0007\u00d2\u0002\u00d3\u0007\u00d3\u0002\u00d4\u0007"+
		"\u00d4\u0002\u00d5\u0007\u00d5\u0002\u00d6\u0007\u00d6\u0002\u00d7\u0007"+
		"\u00d7\u0002\u00d8\u0007\u00d8\u0002\u00d9\u0007\u00d9\u0002\u00da\u0007"+
		"\u00da\u0002\u00db\u0007\u00db\u0002\u00dc\u0007\u00dc\u0002\u00dd\u0007"+
		"\u00dd\u0002\u00de\u0007\u00de\u0002\u00df\u0007\u00df\u0002\u00e0\u0007"+
		"\u00e0\u0002\u00e1\u0007\u00e1\u0002\u00e2\u0007\u00e2\u0002\u00e3\u0007"+
		"\u00e3\u0002\u00e4\u0007\u00e4\u0002\u00e5\u0007\u00e5\u0002\u00e6\u0007"+
		"\u00e6\u0002\u00e7\u0007\u00e7\u0002\u00e8\u0007\u00e8\u0002\u00e9\u0007"+
		"\u00e9\u0001\u0000\u0001\u0000\u0001\u0000\u0001\u0000\u0003\u0000\u01d9"+
		"\b\u0000\u0001\u0000\u0003\u0000\u01dc\b\u0000\u0001\u0000\u0003\u0000"+
		"\u01df\b\u0000\u0001\u0000\u0003\u0000\u01e2\b\u0000\u0001\u0000\u0003"+
		"\u0000\u01e5\b\u0000\u0001\u0000\u0003\u0000\u01e8\b\u0000\u0001\u0000"+
		"\u0003\u0000\u01eb\b\u0000\u0001\u0000\u0003\u0000\u01ee\b\u0000\u0001"+
		"\u0000\u0003\u0000\u01f1\b\u0000\u0001\u0000\u0003\u0000\u01f4\b\u0000"+
		"\u0001\u0000\u0003\u0000\u01f7\b\u0000\u0001\u0000\u0003\u0000\u01fa\b"+
		"\u0000\u0001\u0000\u0003\u0000\u01fd\b\u0000\u0001\u0000\u0003\u0000\u0200"+
		"\b\u0000\u0001\u0000\u0003\u0000\u0203\b\u0000\u0001\u0000\u0003\u0000"+
		"\u0206\b\u0000\u0001\u0000\u0001\u0000\u0001\u0001\u0001\u0001\u0004\u0001"+
		"\u020c\b\u0001\u000b\u0001\f\u0001\u020d\u0001\u0002\u0001\u0002\u0001"+
		"\u0002\u0001\u0002\u0001\u0002\u0001\u0002\u0003\u0002\u0216\b\u0002\u0001"+
		"\u0003\u0001\u0003\u0001\u0003\u0001\u0004\u0001\u0004\u0001\u0004\u0001"+
		"\u0005\u0001\u0005\u0001\u0005\u0001\u0006\u0001\u0006\u0001\u0006\u0001"+
		"\u0006\u0001\u0006\u0001\u0006\u0001\u0007\u0001\u0007\u0001\u0007\u0001"+
		"\b\u0001\b\u0001\b\u0001\t\u0001\t\u0001\t\u0001\t\u0001\t\u0001\n\u0001"+
		"\n\u0001\n\u0001\n\u0001\u000b\u0001\u000b\u0001\f\u0001\f\u0001\f\u0001"+
		"\f\u0001\r\u0001\r\u0001\r\u0001\r\u0001\u000e\u0001\u000e\u0004\u000e"+
		"\u0242\b\u000e\u000b\u000e\f\u000e\u0243\u0001\u000f\u0004\u000f\u0247"+
		"\b\u000f\u000b\u000f\f\u000f\u0248\u0001\u000f\u0001\u000f\u0001\u0010"+
		"\u0001\u0010\u0003\u0010\u024f\b\u0010\u0001\u0011\u0001\u0011\u0001\u0012"+
		"\u0001\u0012\u0004\u0012\u0255\b\u0012\u000b\u0012\f\u0012\u0256\u0001"+
		"\u0013\u0001\u0013\u0001\u0013\u0001\u0013\u0001\u0013\u0001\u0014\u0004"+
		"\u0014\u025f\b\u0014\u000b\u0014\f\u0014\u0260\u0001\u0015\u0001\u0015"+
		"\u0001\u0015\u0001\u0015\u0001\u0015\u0001\u0015\u0001\u0015\u0001\u0015"+
		"\u0001\u0015\u0001\u0015\u0001\u0015\u0001\u0015\u0001\u0015\u0001\u0015"+
		"\u0001\u0015\u0001\u0015\u0001\u0015\u0003\u0015\u0274\b\u0015\u0001\u0016"+
		"\u0001\u0016\u0001\u0016\u0001\u0016\u0001\u0017\u0001\u0017\u0001\u0018"+
		"\u0001\u0018\u0001\u0018\u0001\u0018\u0001\u0018\u0001\u0018\u0005\u0018"+
		"\u0282\b\u0018\n\u0018\f\u0018\u0285\t\u0018\u0001\u0018\u0001\u0018\u0001"+
		"\u0019\u0001\u0019\u0001\u001a\u0001\u001a\u0001\u001a\u0001\u001a\u0001"+
		"\u001b\u0001\u001b\u0001\u001b\u0001\u001b\u0001\u001c\u0001\u001c\u0001"+
		"\u001c\u0001\u001c\u0001\u001d\u0001\u001d\u0001\u001d\u0001\u001d\u0001"+
		"\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001f\u0001\u001f\u0001"+
		"\u001f\u0001\u001f\u0001\u001f\u0001\u001f\u0005\u001f\u02a5\b\u001f\n"+
		"\u001f\f\u001f\u02a8\t\u001f\u0003\u001f\u02aa\b\u001f\u0001\u001f\u0001"+
		"\u001f\u0001 \u0001 \u0001 \u0001 \u0001!\u0001!\u0001\"\u0001\"\u0001"+
		"\"\u0001\"\u0001\"\u0001\"\u0005\"\u02ba\b\"\n\"\f\"\u02bd\t\"\u0003\""+
		"\u02bf\b\"\u0001\"\u0001\"\u0001#\u0001#\u0001#\u0001#\u0001#\u0001#\u0005"+
		"#\u02c9\b#\n#\f#\u02cc\t#\u0003#\u02ce\b#\u0001#\u0001#\u0001$\u0001$"+
		"\u0001$\u0001$\u0001$\u0001$\u0005$\u02d8\b$\n$\f$\u02db\t$\u0003$\u02dd"+
		"\b$\u0001$\u0001$\u0001%\u0001%\u0004%\u02e3\b%\u000b%\f%\u02e4\u0001"+
		"&\u0001&\u0001&\u0001&\u0001&\u0001&\u0001\'\u0004\'\u02ee\b\'\u000b\'"+
		"\f\'\u02ef\u0001(\u0001(\u0001(\u0001(\u0001(\u0001(\u0001(\u0001(\u0001"+
		"(\u0001(\u0001(\u0001(\u0001(\u0001(\u0003(\u0300\b(\u0001)\u0001)\u0001"+
		")\u0001)\u0001*\u0001*\u0001*\u0001*\u0001+\u0001+\u0001+\u0001+\u0001"+
		",\u0001,\u0001,\u0001,\u0001,\u0001,\u0005,\u0314\b,\n,\f,\u0317\t,\u0003"+
		",\u0319\b,\u0001,\u0001,\u0001-\u0001-\u0001-\u0001-\u0001-\u0001-\u0005"+
		"-\u0323\b-\n-\f-\u0326\t-\u0003-\u0328\b-\u0001-\u0001-\u0001.\u0001."+
		"\u0001.\u0001.\u0001.\u0001.\u0005.\u0332\b.\n.\f.\u0335\t.\u0003.\u0337"+
		"\b.\u0001.\u0001.\u0001/\u0001/\u0001/\u0001/\u00010\u00010\u00010\u0001"+
		"0\u00011\u00011\u00011\u00011\u00012\u00012\u00012\u00012\u00012\u0001"+
		"2\u00052\u034d\b2\n2\f2\u0350\t2\u00032\u0352\b2\u00012\u00012\u00013"+
		"\u00013\u00013\u00013\u00013\u00013\u00053\u035c\b3\n3\f3\u035f\t3\u0003"+
		"3\u0361\b3\u00013\u00013\u00014\u00014\u00014\u00014\u00015\u00015\u0001"+
		"5\u00015\u00016\u00016\u00046\u036f\b6\u000b6\f6\u0370\u00017\u00017\u0001"+
		"7\u00017\u00017\u00018\u00048\u0379\b8\u000b8\f8\u037a\u00019\u00019\u0001"+
		"9\u00019\u00019\u00019\u00019\u00019\u00039\u0385\b9\u0001:\u0001:\u0001"+
		":\u0001:\u0001;\u0001;\u0001<\u0001<\u0001<\u0001<\u0001<\u0001<\u0005"+
		"<\u0393\b<\n<\f<\u0396\t<\u0001<\u0001<\u0001=\u0001=\u0001>\u0001>\u0001"+
		">\u0001>\u0001>\u0001>\u0005>\u03a2\b>\n>\f>\u03a5\t>\u0001>\u0001>\u0001"+
		"?\u0001?\u0001@\u0001@\u0001@\u0001@\u0001A\u0001A\u0001B\u0001B\u0001"+
		"B\u0001B\u0001B\u0001B\u0005B\u03b7\bB\nB\fB\u03ba\tB\u0003B\u03bc\bB"+
		"\u0001B\u0001B\u0001C\u0001C\u0004C\u03c2\bC\u000bC\fC\u03c3\u0001D\u0001"+
		"D\u0001D\u0001D\u0001D\u0001E\u0001E\u0001E\u0005E\u03ce\bE\nE\fE\u03d1"+
		"\tE\u0001F\u0001F\u0001F\u0001F\u0001G\u0001G\u0001G\u0001G\u0001H\u0001"+
		"H\u0001H\u0001H\u0001H\u0003H\u03e0\bH\u0001I\u0001I\u0001I\u0001I\u0001"+
		"I\u0001J\u0001J\u0001J\u0001J\u0001K\u0001K\u0001K\u0001K\u0001L\u0001"+
		"L\u0001L\u0001L\u0001M\u0001M\u0004M\u03f5\bM\u000bM\fM\u03f6\u0001N\u0001"+
		"N\u0001N\u0001N\u0001N\u0001O\u0004O\u03ff\bO\u000bO\fO\u0400\u0001P\u0001"+
		"P\u0001P\u0001P\u0001P\u0001P\u0001P\u0001P\u0001P\u0001P\u0001P\u0001"+
		"P\u0001P\u0001P\u0003P\u0411\bP\u0001Q\u0001Q\u0001Q\u0001Q\u0001R\u0001"+
		"R\u0001S\u0001S\u0001S\u0001S\u0001T\u0001T\u0001U\u0001U\u0001U\u0001"+
		"U\u0001V\u0001V\u0001V\u0001V\u0001W\u0001W\u0001W\u0001W\u0001X\u0001"+
		"X\u0001X\u0001X\u0001X\u0001X\u0005X\u0431\bX\nX\fX\u0434\tX\u0003X\u0436"+
		"\bX\u0001X\u0001X\u0001Y\u0001Y\u0001Y\u0001Y\u0001Y\u0001Y\u0005Y\u0440"+
		"\bY\nY\fY\u0443\tY\u0003Y\u0445\bY\u0001Y\u0001Y\u0001Z\u0001Z\u0001Z"+
		"\u0001Z\u0001[\u0001[\u0001[\u0001[\u0001\\\u0001\\\u0001\\\u0001\\\u0001"+
		"\\\u0001\\\u0005\\\u0457\b\\\n\\\f\\\u045a\t\\\u0003\\\u045c\b\\\u0001"+
		"\\\u0001\\\u0001]\u0001]\u0001]\u0001]\u0001]\u0001]\u0005]\u0466\b]\n"+
		"]\f]\u0469\t]\u0003]\u046b\b]\u0001]\u0001]\u0001^\u0001^\u0004^\u0471"+
		"\b^\u000b^\f^\u0472\u0001_\u0001_\u0001_\u0001_\u0001_\u0001`\u0004`\u047b"+
		"\b`\u000b`\f`\u047c\u0001a\u0001a\u0001a\u0001a\u0001a\u0001a\u0001a\u0001"+
		"a\u0001a\u0001a\u0001a\u0003a\u048a\ba\u0001b\u0001b\u0001b\u0001b\u0001"+
		"c\u0001c\u0001d\u0001d\u0001d\u0001d\u0001d\u0001d\u0005d\u0498\bd\nd"+
		"\fd\u049b\td\u0001d\u0001d\u0001e\u0001e\u0001f\u0001f\u0001f\u0001f\u0001"+
		"g\u0001g\u0001g\u0001g\u0001h\u0001h\u0001h\u0001h\u0001i\u0001i\u0001"+
		"i\u0001i\u0001j\u0001j\u0001j\u0001j\u0001k\u0001k\u0001k\u0001k\u0001"+
		"k\u0001k\u0005k\u04bb\bk\nk\fk\u04be\tk\u0003k\u04c0\bk\u0001k\u0001k"+
		"\u0001l\u0001l\u0004l\u04c6\bl\u000bl\fl\u04c7\u0001m\u0001m\u0001m\u0001"+
		"m\u0001m\u0001n\u0004n\u04d0\bn\u000bn\fn\u04d1\u0001o\u0001o\u0001o\u0001"+
		"o\u0001o\u0001o\u0001o\u0001o\u0001o\u0001o\u0001o\u0003o\u04df\bo\u0001"+
		"p\u0001p\u0001p\u0001p\u0001q\u0001q\u0001r\u0001r\u0001r\u0001r\u0001"+
		"s\u0001s\u0001t\u0001t\u0001t\u0001t\u0001u\u0001u\u0001v\u0001v\u0001"+
		"v\u0001v\u0001w\u0001w\u0001w\u0001w\u0001x\u0001x\u0001x\u0001x\u0001"+
		"y\u0001y\u0001y\u0001y\u0001y\u0001y\u0005y\u0505\by\ny\fy\u0508\ty\u0003"+
		"y\u050a\by\u0001y\u0001y\u0001z\u0001z\u0001z\u0001z\u0001{\u0001{\u0001"+
		"{\u0001{\u0001|\u0001|\u0004|\u0518\b|\u000b|\f|\u0519\u0001}\u0001}\u0001"+
		"}\u0001}\u0001}\u0001~\u0004~\u0522\b~\u000b~\f~\u0523\u0001\u007f\u0001"+
		"\u007f\u0001\u007f\u0001\u007f\u0001\u007f\u0001\u007f\u0001\u007f\u0001"+
		"\u007f\u0001\u007f\u0001\u007f\u0001\u007f\u0003\u007f\u0531\b\u007f\u0001"+
		"\u0080\u0001\u0080\u0001\u0080\u0001\u0080\u0001\u0081\u0001\u0081\u0001"+
		"\u0081\u0001\u0081\u0001\u0082\u0001\u0082\u0001\u0082\u0001\u0082\u0001"+
		"\u0083\u0001\u0083\u0001\u0083\u0001\u0083\u0001\u0083\u0001\u0083\u0005"+
		"\u0083\u0545\b\u0083\n\u0083\f\u0083\u0548\t\u0083\u0003\u0083\u054a\b"+
		"\u0083\u0001\u0083\u0001\u0083\u0001\u0084\u0001\u0084\u0001\u0084\u0001"+
		"\u0084\u0001\u0085\u0001\u0085\u0001\u0085\u0001\u0085\u0001\u0086\u0001"+
		"\u0086\u0001\u0086\u0001\u0086\u0001\u0087\u0001\u0087\u0001\u0087\u0001"+
		"\u0087\u0001\u0087\u0001\u0087\u0005\u0087\u0560\b\u0087\n\u0087\f\u0087"+
		"\u0563\t\u0087\u0001\u0087\u0001\u0087\u0001\u0088\u0001\u0088\u0001\u0088"+
		"\u0001\u0088\u0001\u0089\u0001\u0089\u0001\u0089\u0001\u0089\u0001\u0089"+
		"\u0001\u0089\u0005\u0089\u0571\b\u0089\n\u0089\f\u0089\u0574\t\u0089\u0001"+
		"\u0089\u0001\u0089\u0001\u008a\u0001\u008a\u0001\u008a\u0001\u008a\u0001"+
		"\u008b\u0001\u008b\u0001\u008b\u0001\u008b\u0001\u008b\u0001\u008b\u0005"+
		"\u008b\u0582\b\u008b\n\u008b\f\u008b\u0585\t\u008b\u0003\u008b\u0587\b"+
		"\u008b\u0001\u008b\u0001\u008b\u0001\u008c\u0001\u008c\u0001\u008c\u0001"+
		"\u008c\u0001\u008d\u0001\u008d\u0004\u008d\u0591\b\u008d\u000b\u008d\f"+
		"\u008d\u0592\u0001\u008e\u0001\u008e\u0001\u008e\u0001\u008e\u0001\u008e"+
		"\u0001\u008f\u0004\u008f\u059b\b\u008f\u000b\u008f\f\u008f\u059c\u0001"+
		"\u0090\u0001\u0090\u0001\u0090\u0001\u0090\u0001\u0090\u0001\u0090\u0001"+
		"\u0090\u0003\u0090\u05a6\b\u0090\u0001\u0091\u0001\u0091\u0001\u0091\u0001"+
		"\u0091\u0001\u0092\u0001\u0092\u0001\u0093\u0001\u0093\u0001\u0093\u0001"+
		"\u0093\u0001\u0094\u0001\u0094\u0001\u0094\u0001\u0094\u0001\u0095\u0001"+
		"\u0095\u0001\u0095\u0001\u0095\u0001\u0096\u0001\u0096\u0001\u0096\u0001"+
		"\u0096\u0001\u0096\u0001\u0096\u0005\u0096\u05c0\b\u0096\n\u0096\f\u0096"+
		"\u05c3\t\u0096\u0003\u0096\u05c5\b\u0096\u0001\u0096\u0001\u0096\u0001"+
		"\u0097\u0001\u0097\u0001\u0097\u0001\u0097\u0001\u0097\u0001\u0097\u0005"+
		"\u0097\u05cf\b\u0097\n\u0097\f\u0097\u05d2\t\u0097\u0003\u0097\u05d4\b"+
		"\u0097\u0001\u0097\u0001\u0097\u0001\u0098\u0001\u0098\u0004\u0098\u05da"+
		"\b\u0098\u000b\u0098\f\u0098\u05db\u0001\u0099\u0001\u0099\u0001\u0099"+
		"\u0001\u0099\u0001\u0099\u0001\u009a\u0004\u009a\u05e4\b\u009a\u000b\u009a"+
		"\f\u009a\u05e5\u0001\u009b\u0001\u009b\u0001\u009b\u0001\u009b\u0001\u009b"+
		"\u0001\u009b\u0001\u009b\u0001\u009b\u0003\u009b\u05f0\b\u009b\u0001\u009c"+
		"\u0001\u009c\u0001\u009c\u0001\u009c\u0001\u009d\u0001\u009d\u0001\u009d"+
		"\u0001\u009d\u0001\u009e\u0001\u009e\u0001\u009f\u0001\u009f\u0001\u009f"+
		"\u0001\u009f\u0001\u00a0\u0001\u00a0\u0001\u00a0\u0001\u00a0\u0001\u00a1"+
		"\u0001\u00a1\u0001\u00a1\u0001\u00a1\u0001\u00a2\u0001\u00a2\u0001\u00a2"+
		"\u0001\u00a2\u0001\u00a3\u0001\u00a3\u0004\u00a3\u060e\b\u00a3\u000b\u00a3"+
		"\f\u00a3\u060f\u0001\u00a4\u0001\u00a4\u0001\u00a4\u0001\u00a4\u0001\u00a4"+
		"\u0001\u00a5\u0004\u00a5\u0618\b\u00a5\u000b\u00a5\f\u00a5\u0619\u0001"+
		"\u00a6\u0001\u00a6\u0001\u00a6\u0001\u00a6\u0001\u00a6\u0001\u00a6\u0001"+
		"\u00a6\u0001\u00a6\u0003\u00a6\u0624\b\u00a6\u0001\u00a7\u0001\u00a7\u0001"+
		"\u00a7\u0001\u00a7\u0001\u00a8\u0001\u00a8\u0001\u00a8\u0001\u00a8\u0001"+
		"\u00a9\u0001\u00a9\u0001\u00aa\u0001\u00aa\u0001\u00aa\u0001\u00aa\u0001"+
		"\u00ab\u0001\u00ab\u0001\u00ab\u0001\u00ab\u0001\u00ac\u0001\u00ac\u0001"+
		"\u00ac\u0001\u00ac\u0001\u00ac\u0001\u00ac\u0005\u00ac\u063e\b\u00ac\n"+
		"\u00ac\f\u00ac\u0641\t\u00ac\u0001\u00ac\u0001\u00ac\u0001\u00ad\u0001"+
		"\u00ad\u0001\u00ad\u0001\u00ad\u0001\u00ad\u0001\u00ad\u0005\u00ad\u064b"+
		"\b\u00ad\n\u00ad\f\u00ad\u064e\t\u00ad\u0003\u00ad\u0650\b\u00ad\u0001"+
		"\u00ad\u0001\u00ad\u0001\u00ae\u0001\u00ae\u0001\u00ae\u0001\u00ae\u0001"+
		"\u00af\u0001\u00af\u0004\u00af\u065a\b\u00af\u000b\u00af\f\u00af\u065b"+
		"\u0001\u00b0\u0001\u00b0\u0001\u00b0\u0001\u00b0\u0001\u00b0\u0001\u00b1"+
		"\u0004\u00b1\u0664\b\u00b1\u000b\u00b1\f\u00b1\u0665\u0001\u00b2\u0001"+
		"\u00b2\u0001\u00b2\u0001\u00b2\u0001\u00b2\u0001\u00b2\u0001\u00b2\u0001"+
		"\u00b2\u0001\u00b2\u0001\u00b2\u0001\u00b2\u0001\u00b2\u0003\u00b2\u0674"+
		"\b\u00b2\u0001\u00b3\u0001\u00b3\u0001\u00b3\u0001\u00b3\u0001\u00b4\u0001"+
		"\u00b4\u0001\u00b5\u0001\u00b5\u0001\u00b5\u0001\u00b5\u0001\u00b6\u0001"+
		"\u00b6\u0001\u00b6\u0001\u00b6\u0001\u00b6\u0001\u00b6\u0005\u00b6\u0686"+
		"\b\u00b6\n\u00b6\f\u00b6\u0689\t\u00b6\u0003\u00b6\u068b\b\u00b6\u0001"+
		"\u00b6\u0001\u00b6\u0001\u00b7\u0001\u00b7\u0001\u00b7\u0001\u00b7\u0001"+
		"\u00b7\u0001\u00b7\u0005\u00b7\u0695\b\u00b7\n\u00b7\f\u00b7\u0698\t\u00b7"+
		"\u0003\u00b7\u069a\b\u00b7\u0001\u00b7\u0001\u00b7\u0001\u00b8\u0001\u00b8"+
		"\u0001\u00b8\u0001\u00b8\u0001\u00b9\u0001\u00b9\u0001\u00b9\u0001\u00b9"+
		"\u0001\u00ba\u0001\u00ba\u0001\u00ba\u0001\u00ba\u0001\u00bb\u0001\u00bb"+
		"\u0001\u00bb\u0001\u00bb\u0001\u00bc\u0001\u00bc\u0001\u00bc\u0001\u00bc"+
		"\u0001\u00bd\u0001\u00bd\u0004\u00bd\u06b4\b\u00bd\u000b\u00bd\f\u00bd"+
		"\u06b5\u0001\u00be\u0001\u00be\u0001\u00be\u0001\u00be\u0001\u00be\u0001"+
		"\u00bf\u0004\u00bf\u06be\b\u00bf\u000b\u00bf\f\u00bf\u06bf\u0001\u00c0"+
		"\u0001\u00c0\u0001\u00c0\u0001\u00c0\u0001\u00c0\u0001\u00c0\u0001\u00c0"+
		"\u0001\u00c0\u0003\u00c0\u06ca\b\u00c0\u0001\u00c1\u0001\u00c1\u0001\u00c1"+
		"\u0001\u00c1\u0001\u00c2\u0001\u00c2\u0001\u00c2\u0001\u00c2\u0001\u00c2"+
		"\u0001\u00c2\u0005\u00c2\u06d6\b\u00c2\n\u00c2\f\u00c2\u06d9\t\u00c2\u0001"+
		"\u00c2\u0001\u00c2\u0001\u00c3\u0001\u00c3\u0001\u00c4\u0001\u00c4\u0001"+
		"\u00c4\u0001\u00c4\u0001\u00c4\u0001\u00c4\u0005\u00c4\u06e5\b\u00c4\n"+
		"\u00c4\f\u00c4\u06e8\t\u00c4\u0003\u00c4\u06ea\b\u00c4\u0001\u00c4\u0001"+
		"\u00c4\u0001\u00c5\u0001\u00c5\u0001\u00c5\u0001\u00c5\u0001\u00c5\u0001"+
		"\u00c5\u0005\u00c5\u06f4\b\u00c5\n\u00c5\f\u00c5\u06f7\t\u00c5\u0003\u00c5"+
		"\u06f9\b\u00c5\u0001\u00c5\u0001\u00c5\u0001\u00c6\u0001\u00c6\u0001\u00c6"+
		"\u0001\u00c6\u0001\u00c6\u0001\u00c6\u0005\u00c6\u0703\b\u00c6\n\u00c6"+
		"\f\u00c6\u0706\t\u00c6\u0003\u00c6\u0708\b\u00c6\u0001\u00c6\u0001\u00c6"+
		"\u0001\u00c7\u0001\u00c7\u0001\u00c7\u0001\u00c7\u0001\u00c7\u0001\u00c7"+
		"\u0005\u00c7\u0712\b\u00c7\n\u00c7\f\u00c7\u0715\t\u00c7\u0003\u00c7\u0717"+
		"\b\u00c7\u0001\u00c7\u0001\u00c7\u0001\u00c8\u0001\u00c8\u0001\u00c8\u0001"+
		"\u00c8\u0001\u00c8\u0001\u00c8\u0005\u00c8\u0721\b\u00c8\n\u00c8\f\u00c8"+
		"\u0724\t\u00c8\u0003\u00c8\u0726\b\u00c8\u0001\u00c8\u0001\u00c8\u0001"+
		"\u00c9\u0001\u00c9\u0004\u00c9\u072c\b\u00c9\u000b\u00c9\f\u00c9\u072d"+
		"\u0001\u00ca\u0001\u00ca\u0001\u00ca\u0001\u00ca\u0001\u00ca\u0001\u00cb"+
		"\u0001\u00cb\u0001\u00cb\u0001\u00cc\u0001\u00cc\u0001\u00cc\u0001\u00cc"+
		"\u0001\u00cc\u0001\u00cc\u0005\u00cc\u073e\b\u00cc\n\u00cc\f\u00cc\u0741"+
		"\t\u00cc\u0001\u00cc\u0001\u00cc\u0001\u00cd\u0001\u00cd\u0001\u00cd\u0001"+
		"\u00cd\u0001\u00cd\u0001\u00cd\u0005\u00cd\u074b\b\u00cd\n\u00cd\f\u00cd"+
		"\u074e\t\u00cd\u0001\u00cd\u0001\u00cd\u0001\u00ce\u0001\u00ce\u0001\u00cf"+
		"\u0001\u00cf\u0004\u00cf\u0756\b\u00cf\u000b\u00cf\f\u00cf\u0757\u0001"+
		"\u00d0\u0001\u00d0\u0001\u00d0\u0001\u00d0\u0001\u00d0\u0001\u00d1\u0004"+
		"\u00d1\u0760\b\u00d1\u000b\u00d1\f\u00d1\u0761\u0001\u00d2\u0001\u00d2"+
		"\u0001\u00d2\u0001\u00d2\u0001\u00d2\u0001\u00d2\u0001\u00d2\u0001\u00d2"+
		"\u0003\u00d2\u076c\b\u00d2\u0001\u00d3\u0001\u00d3\u0001\u00d3\u0001\u00d3"+
		"\u0001\u00d3\u0001\u00d3\u0005\u00d3\u0774\b\u00d3\n\u00d3\f\u00d3\u0777"+
		"\t\u00d3\u0001\u00d3\u0001\u00d3\u0001\u00d4\u0001\u00d4\u0001\u00d4\u0001"+
		"\u00d4\u0001\u00d5\u0001\u00d5\u0001\u00d5\u0001\u00d5\u0001\u00d5\u0001"+
		"\u00d5\u0005\u00d5\u0785\b\u00d5\n\u00d5\f\u00d5\u0788\t\u00d5\u0001\u00d5"+
		"\u0001\u00d5\u0001\u00d6\u0001\u00d6\u0001\u00d6\u0001\u00d6\u0001\u00d7"+
		"\u0001\u00d7\u0001\u00d7\u0001\u00d7\u0001\u00d7\u0001\u00d7\u0005\u00d7"+
		"\u0796\b\u00d7\n\u00d7\f\u00d7\u0799\t\u00d7\u0003\u00d7\u079b\b\u00d7"+
		"\u0001\u00d7\u0001\u00d7\u0001\u00d8\u0001\u00d8\u0001\u00d8\u0001\u00d8"+
		"\u0001\u00d9\u0001\u00d9\u0004\u00d9\u07a5\b\u00d9\u000b\u00d9\f\u00d9"+
		"\u07a6\u0001\u00da\u0001\u00da\u0001\u00da\u0001\u00da\u0001\u00da\u0001"+
		"\u00db\u0004\u00db\u07af\b\u00db\u000b\u00db\f\u00db\u07b0\u0001\u00dc"+
		"\u0001\u00dc\u0001\u00dc\u0001\u00dc\u0001\u00dc\u0001\u00dc\u0001\u00dc"+
		"\u0001\u00dc\u0001\u00dc\u0001\u00dc\u0001\u00dc\u0001\u00dc\u0003\u00dc"+
		"\u07bf\b\u00dc\u0001\u00dd\u0001\u00dd\u0001\u00dd\u0001\u00dd\u0001\u00dd"+
		"\u0001\u00dd\u0005\u00dd\u07c7\b\u00dd\n\u00dd\f\u00dd\u07ca\t\u00dd\u0001"+
		"\u00dd\u0001\u00dd\u0001\u00de\u0001\u00de\u0001\u00de\u0001\u00de\u0004"+
		"\u00de\u07d2\b\u00de\u000b\u00de\f\u00de\u07d3\u0001\u00de\u0001\u00de"+
		"\u0003\u00de\u07d8\b\u00de\u0001\u00df\u0001\u00df\u0001\u00df\u0001\u00df"+
		"\u0001\u00df\u0005\u00df\u07df\b\u00df\n\u00df\f\u00df\u07e2\t\u00df\u0001"+
		"\u00df\u0001\u00df\u0001\u00e0\u0001\u00e0\u0001\u00e0\u0001\u00e0\u0001"+
		"\u00e0\u0001\u00e0\u0001\u00e0\u0001\u00e0\u0001\u00e0\u0001\u00e0\u0001"+
		"\u00e0\u0001\u00e0\u0001\u00e0\u0001\u00e0\u0001\u00e0\u0001\u00e0\u0001"+
		"\u00e0\u0001\u00e0\u0005\u00e0\u07f8\b\u00e0\n\u00e0\f\u00e0\u07fb\t\u00e0"+
		"\u0003\u00e0\u07fd\b\u00e0\u0001\u00e0\u0003\u00e0\u0800\b\u00e0\u0001"+
		"\u00e1\u0001\u00e1\u0001\u00e1\u0001\u00e1\u0001\u00e1\u0001\u00e1\u0005"+
		"\u00e1\u0808\b\u00e1\n\u00e1\f\u00e1\u080b\t\u00e1\u0003\u00e1\u080d\b"+
		"\u00e1\u0001\u00e1\u0001\u00e1\u0001\u00e2\u0001\u00e2\u0001\u00e2\u0001"+
		"\u00e2\u0001\u00e3\u0001\u00e3\u0001\u00e3\u0001\u00e3\u0001\u00e3\u0001"+
		"\u00e3\u0005\u00e3\u081b\b\u00e3\n\u00e3\f\u00e3\u081e\t\u00e3\u0003\u00e3"+
		"\u0820\b\u00e3\u0001\u00e3\u0001\u00e3\u0001\u00e4\u0001\u00e4\u0001\u00e4"+
		"\u0001\u00e4\u0001\u00e5\u0001\u00e5\u0001\u00e5\u0001\u00e5\u0001\u00e6"+
		"\u0001\u00e6\u0001\u00e6\u0001\u00e6\u0001\u00e7\u0001\u00e7\u0001\u00e7"+
		"\u0001\u00e7\u0001\u00e7\u0001\u00e7\u0005\u00e7\u0836\b\u00e7\n\u00e7"+
		"\f\u00e7\u0839\t\u00e7\u0003\u00e7\u083b\b\u00e7\u0001\u00e7\u0001\u00e7"+
		"\u0001\u00e8\u0001\u00e8\u0001\u00e8\u0001\u00e8\u0001\u00e8\u0001\u00e8"+
		"\u0001\u00e8\u0001\u00e8\u0003\u00e8\u0847\b\u00e8\u0001\u00e9\u0001\u00e9"+
		"\u0001\u00e9\u0001\u00e9\u0001\u00e9\u0000\u0000\u00ea\u0000\u0002\u0004"+
		"\u0006\b\n\f\u000e\u0010\u0012\u0014\u0016\u0018\u001a\u001c\u001e \""+
		"$&(*,.02468:<>@BDFHJLNPRTVXZ\\^`bdfhjlnprtvxz|~\u0080\u0082\u0084\u0086"+
		"\u0088\u008a\u008c\u008e\u0090\u0092\u0094\u0096\u0098\u009a\u009c\u009e"+
		"\u00a0\u00a2\u00a4\u00a6\u00a8\u00aa\u00ac\u00ae\u00b0\u00b2\u00b4\u00b6"+
		"\u00b8\u00ba\u00bc\u00be\u00c0\u00c2\u00c4\u00c6\u00c8\u00ca\u00cc\u00ce"+
		"\u00d0\u00d2\u00d4\u00d6\u00d8\u00da\u00dc\u00de\u00e0\u00e2\u00e4\u00e6"+
		"\u00e8\u00ea\u00ec\u00ee\u00f0\u00f2\u00f4\u00f6\u00f8\u00fa\u00fc\u00fe"+
		"\u0100\u0102\u0104\u0106\u0108\u010a\u010c\u010e\u0110\u0112\u0114\u0116"+
		"\u0118\u011a\u011c\u011e\u0120\u0122\u0124\u0126\u0128\u012a\u012c\u012e"+
		"\u0130\u0132\u0134\u0136\u0138\u013a\u013c\u013e\u0140\u0142\u0144\u0146"+
		"\u0148\u014a\u014c\u014e\u0150\u0152\u0154\u0156\u0158\u015a\u015c\u015e"+
		"\u0160\u0162\u0164\u0166\u0168\u016a\u016c\u016e\u0170\u0172\u0174\u0176"+
		"\u0178\u017a\u017c\u017e\u0180\u0182\u0184\u0186\u0188\u018a\u018c\u018e"+
		"\u0190\u0192\u0194\u0196\u0198\u019a\u019c\u019e\u01a0\u01a2\u01a4\u01a6"+
		"\u01a8\u01aa\u01ac\u01ae\u01b0\u01b2\u01b4\u01b6\u01b8\u01ba\u01bc\u01be"+
		"\u01c0\u01c2\u01c4\u01c6\u01c8\u01ca\u01cc\u01ce\u01d0\u01d2\u0000\u0013"+
		"\u0001\u0000\n\r\u0002\u0000\u0010\u001e\u01bb\u01bb\u0002\u0000 W\u01c4"+
		"\u01c4\u0002\u0000Yf\u01c4\u01c4\u0001\u0000nt\u0002\u0000\u0086\u009c"+
		"\u01c4\u01c4\u0001\u0000\u009e\u00a5\u0001\u0000\u00a8\u00ad\u0003\u0000"+
		"aa\u00b6\u00dc\u01c4\u01c4\u0002\u0000\u00de\u00e8\u01c4\u01c4\u0002\u0000"+
		"\u00f3\u0107\u01c4\u01c4\u0003\u0000\u00a4\u00a4\u0109\u010c\u01c4\u01c4"+
		"\u0002\u0000\u0114\u012b\u01c4\u01c4\u0002\u0000\u00ab\u00ab\u012d\u0132"+
		"\u0001\u0000\u0134\u0139\u0001\u0000\u014c\u0152\u0002\u0000\u00a5\u00a5"+
		"\u015a\u0160\u0002\u0000\u00a5\u00a5\u0167\u016b\u0002\u0000\u0172\u0181"+
		"\u01c4\u01c4\u087c\u0000\u01d4\u0001\u0000\u0000\u0000\u0002\u0209\u0001"+
		"\u0000\u0000\u0000\u0004\u0215\u0001\u0000\u0000\u0000\u0006\u0217\u0001"+
		"\u0000\u0000\u0000\b\u021a\u0001\u0000\u0000\u0000\n\u021d\u0001\u0000"+
		"\u0000\u0000\f\u0220\u0001\u0000\u0000\u0000\u000e\u0226\u0001\u0000\u0000"+
		"\u0000\u0010\u0229\u0001\u0000\u0000\u0000\u0012\u022c\u0001\u0000\u0000"+
		"\u0000\u0014\u0231\u0001\u0000\u0000\u0000\u0016\u0235\u0001\u0000\u0000"+
		"\u0000\u0018\u0237\u0001\u0000\u0000\u0000\u001a\u023b\u0001\u0000\u0000"+
		"\u0000\u001c\u023f\u0001\u0000\u0000\u0000\u001e\u0246\u0001\u0000\u0000"+
		"\u0000 \u024e\u0001\u0000\u0000\u0000\"\u0250\u0001\u0000\u0000\u0000"+
		"$\u0252\u0001\u0000\u0000\u0000&\u0258\u0001\u0000\u0000\u0000(\u025e"+
		"\u0001\u0000\u0000\u0000*\u0273\u0001\u0000\u0000\u0000,\u0275\u0001\u0000"+
		"\u0000\u0000.\u0279\u0001\u0000\u0000\u00000\u027b\u0001\u0000\u0000\u0000"+
		"2\u0288\u0001\u0000\u0000\u00004\u028a\u0001\u0000\u0000\u00006\u028e"+
		"\u0001\u0000\u0000\u00008\u0292\u0001\u0000\u0000\u0000:\u0296\u0001\u0000"+
		"\u0000\u0000<\u029a\u0001\u0000\u0000\u0000>\u029e\u0001\u0000\u0000\u0000"+
		"@\u02ad\u0001\u0000\u0000\u0000B\u02b1\u0001\u0000\u0000\u0000D\u02b3"+
		"\u0001\u0000\u0000\u0000F\u02c2\u0001\u0000\u0000\u0000H\u02d1\u0001\u0000"+
		"\u0000\u0000J\u02e0\u0001\u0000\u0000\u0000L\u02e6\u0001\u0000\u0000\u0000"+
		"N\u02ed\u0001\u0000\u0000\u0000P\u02ff\u0001\u0000\u0000\u0000R\u0301"+
		"\u0001\u0000\u0000\u0000T\u0305\u0001\u0000\u0000\u0000V\u0309\u0001\u0000"+
		"\u0000\u0000X\u030d\u0001\u0000\u0000\u0000Z\u031c\u0001\u0000\u0000\u0000"+
		"\\\u032b\u0001\u0000\u0000\u0000^\u033a\u0001\u0000\u0000\u0000`\u033e"+
		"\u0001\u0000\u0000\u0000b\u0342\u0001\u0000\u0000\u0000d\u0346\u0001\u0000"+
		"\u0000\u0000f\u0355\u0001\u0000\u0000\u0000h\u0364\u0001\u0000\u0000\u0000"+
		"j\u0368\u0001\u0000\u0000\u0000l\u036c\u0001\u0000\u0000\u0000n\u0372"+
		"\u0001\u0000\u0000\u0000p\u0378\u0001\u0000\u0000\u0000r\u0384\u0001\u0000"+
		"\u0000\u0000t\u0386\u0001\u0000\u0000\u0000v\u038a\u0001\u0000\u0000\u0000"+
		"x\u038c\u0001\u0000\u0000\u0000z\u0399\u0001\u0000\u0000\u0000|\u039b"+
		"\u0001\u0000\u0000\u0000~\u03a8\u0001\u0000\u0000\u0000\u0080\u03aa\u0001"+
		"\u0000\u0000\u0000\u0082\u03ae\u0001\u0000\u0000\u0000\u0084\u03b0\u0001"+
		"\u0000\u0000\u0000\u0086\u03bf\u0001\u0000\u0000\u0000\u0088\u03c5\u0001"+
		"\u0000\u0000\u0000\u008a\u03ca\u0001\u0000\u0000\u0000\u008c\u03d2\u0001"+
		"\u0000\u0000\u0000\u008e\u03d6\u0001\u0000\u0000\u0000\u0090\u03df\u0001"+
		"\u0000\u0000\u0000\u0092\u03e1\u0001\u0000\u0000\u0000\u0094\u03e6\u0001"+
		"\u0000\u0000\u0000\u0096\u03ea\u0001\u0000\u0000\u0000\u0098\u03ee\u0001"+
		"\u0000\u0000\u0000\u009a\u03f2\u0001\u0000\u0000\u0000\u009c\u03f8\u0001"+
		"\u0000\u0000\u0000\u009e\u03fe\u0001\u0000\u0000\u0000\u00a0\u0410\u0001"+
		"\u0000\u0000\u0000\u00a2\u0412\u0001\u0000\u0000\u0000\u00a4\u0416\u0001"+
		"\u0000\u0000\u0000\u00a6\u0418\u0001\u0000\u0000\u0000\u00a8\u041c\u0001"+
		"\u0000\u0000\u0000\u00aa\u041e\u0001\u0000\u0000\u0000\u00ac\u0422\u0001"+
		"\u0000\u0000\u0000\u00ae\u0426\u0001\u0000\u0000\u0000\u00b0\u042a\u0001"+
		"\u0000\u0000\u0000\u00b2\u0439\u0001\u0000\u0000\u0000\u00b4\u0448\u0001"+
		"\u0000\u0000\u0000\u00b6\u044c\u0001\u0000\u0000\u0000\u00b8\u0450\u0001"+
		"\u0000\u0000\u0000\u00ba\u045f\u0001\u0000\u0000\u0000\u00bc\u046e\u0001"+
		"\u0000\u0000\u0000\u00be\u0474\u0001\u0000\u0000\u0000\u00c0\u047a\u0001"+
		"\u0000\u0000\u0000\u00c2\u0489\u0001\u0000\u0000\u0000\u00c4\u048b\u0001"+
		"\u0000\u0000\u0000\u00c6\u048f\u0001\u0000\u0000\u0000\u00c8\u0491\u0001"+
		"\u0000\u0000\u0000\u00ca\u049e\u0001\u0000\u0000\u0000\u00cc\u04a0\u0001"+
		"\u0000\u0000\u0000\u00ce\u04a4\u0001\u0000\u0000\u0000\u00d0\u04a8\u0001"+
		"\u0000\u0000\u0000\u00d2\u04ac\u0001\u0000\u0000\u0000\u00d4\u04b0\u0001"+
		"\u0000\u0000\u0000\u00d6\u04b4\u0001\u0000\u0000\u0000\u00d8\u04c3\u0001"+
		"\u0000\u0000\u0000\u00da\u04c9\u0001\u0000\u0000\u0000\u00dc\u04cf\u0001"+
		"\u0000\u0000\u0000\u00de\u04de\u0001\u0000\u0000\u0000\u00e0\u04e0\u0001"+
		"\u0000\u0000\u0000\u00e2\u04e4\u0001\u0000\u0000\u0000\u00e4\u04e6\u0001"+
		"\u0000\u0000\u0000\u00e6\u04ea\u0001\u0000\u0000\u0000\u00e8\u04ec\u0001"+
		"\u0000\u0000\u0000\u00ea\u04f0\u0001\u0000\u0000\u0000\u00ec\u04f2\u0001"+
		"\u0000\u0000\u0000\u00ee\u04f6\u0001\u0000\u0000\u0000\u00f0\u04fa\u0001"+
		"\u0000\u0000\u0000\u00f2\u04fe\u0001\u0000\u0000\u0000\u00f4\u050d\u0001"+
		"\u0000\u0000\u0000\u00f6\u0511\u0001\u0000\u0000\u0000\u00f8\u0515\u0001"+
		"\u0000\u0000\u0000\u00fa\u051b\u0001\u0000\u0000\u0000\u00fc\u0521\u0001"+
		"\u0000\u0000\u0000\u00fe\u0530\u0001\u0000\u0000\u0000\u0100\u0532\u0001"+
		"\u0000\u0000\u0000\u0102\u0536\u0001\u0000\u0000\u0000\u0104\u053a\u0001"+
		"\u0000\u0000\u0000\u0106\u053e\u0001\u0000\u0000\u0000\u0108\u054d\u0001"+
		"\u0000\u0000\u0000\u010a\u0551\u0001\u0000\u0000\u0000\u010c\u0555\u0001"+
		"\u0000\u0000\u0000\u010e\u0559\u0001\u0000\u0000\u0000\u0110\u0566\u0001"+
		"\u0000\u0000\u0000\u0112\u056a\u0001\u0000\u0000\u0000\u0114\u0577\u0001"+
		"\u0000\u0000\u0000\u0116\u057b\u0001\u0000\u0000\u0000\u0118\u058a\u0001"+
		"\u0000\u0000\u0000\u011a\u058e\u0001\u0000\u0000\u0000\u011c\u0594\u0001"+
		"\u0000\u0000\u0000\u011e\u059a\u0001\u0000\u0000\u0000\u0120\u05a5\u0001"+
		"\u0000\u0000\u0000\u0122\u05a7\u0001\u0000\u0000\u0000\u0124\u05ab\u0001"+
		"\u0000\u0000\u0000\u0126\u05ad\u0001\u0000\u0000\u0000\u0128\u05b1\u0001"+
		"\u0000\u0000\u0000\u012a\u05b5\u0001\u0000\u0000\u0000\u012c\u05b9\u0001"+
		"\u0000\u0000\u0000\u012e\u05c8\u0001\u0000\u0000\u0000\u0130\u05d7\u0001"+
		"\u0000\u0000\u0000\u0132\u05dd\u0001\u0000\u0000\u0000\u0134\u05e3\u0001"+
		"\u0000\u0000\u0000\u0136\u05ef\u0001\u0000\u0000\u0000\u0138\u05f1\u0001"+
		"\u0000\u0000\u0000\u013a\u05f5\u0001\u0000\u0000\u0000\u013c\u05f9\u0001"+
		"\u0000\u0000\u0000\u013e\u05fb\u0001\u0000\u0000\u0000\u0140\u05ff\u0001"+
		"\u0000\u0000\u0000\u0142\u0603\u0001\u0000\u0000\u0000\u0144\u0607\u0001"+
		"\u0000\u0000\u0000\u0146\u060b\u0001\u0000\u0000\u0000\u0148\u0611\u0001"+
		"\u0000\u0000\u0000\u014a\u0617\u0001\u0000\u0000\u0000\u014c\u0623\u0001"+
		"\u0000\u0000\u0000\u014e\u0625\u0001\u0000\u0000\u0000\u0150\u0629\u0001"+
		"\u0000\u0000\u0000\u0152\u062d\u0001\u0000\u0000\u0000\u0154\u062f\u0001"+
		"\u0000\u0000\u0000\u0156\u0633\u0001\u0000\u0000\u0000\u0158\u0637\u0001"+
		"\u0000\u0000\u0000\u015a\u0644\u0001\u0000\u0000\u0000\u015c\u0653\u0001"+
		"\u0000\u0000\u0000\u015e\u0657\u0001\u0000\u0000\u0000\u0160\u065d\u0001"+
		"\u0000\u0000\u0000\u0162\u0663\u0001\u0000\u0000\u0000\u0164\u0673\u0001"+
		"\u0000\u0000\u0000\u0166\u0675\u0001\u0000\u0000\u0000\u0168\u0679\u0001"+
		"\u0000\u0000\u0000\u016a\u067b\u0001\u0000\u0000\u0000\u016c\u067f\u0001"+
		"\u0000\u0000\u0000\u016e\u068e\u0001\u0000\u0000\u0000\u0170\u069d\u0001"+
		"\u0000\u0000\u0000\u0172\u06a1\u0001\u0000\u0000\u0000\u0174\u06a5\u0001"+
		"\u0000\u0000\u0000\u0176\u06a9\u0001\u0000\u0000\u0000\u0178\u06ad\u0001"+
		"\u0000\u0000\u0000\u017a\u06b1\u0001\u0000\u0000\u0000\u017c\u06b7\u0001"+
		"\u0000\u0000\u0000\u017e\u06bd\u0001\u0000\u0000\u0000\u0180\u06c9\u0001"+
		"\u0000\u0000\u0000\u0182\u06cb\u0001\u0000\u0000\u0000\u0184\u06cf\u0001"+
		"\u0000\u0000\u0000\u0186\u06dc\u0001\u0000\u0000\u0000\u0188\u06de\u0001"+
		"\u0000\u0000\u0000\u018a\u06ed\u0001\u0000\u0000\u0000\u018c\u06fc\u0001"+
		"\u0000\u0000\u0000\u018e\u070b\u0001\u0000\u0000\u0000\u0190\u071a\u0001"+
		"\u0000\u0000\u0000\u0192\u0729\u0001\u0000\u0000\u0000\u0194\u072f\u0001"+
		"\u0000\u0000\u0000\u0196\u0734\u0001\u0000\u0000\u0000\u0198\u0737\u0001"+
		"\u0000\u0000\u0000\u019a\u0744\u0001\u0000\u0000\u0000\u019c\u0751\u0001"+
		"\u0000\u0000\u0000\u019e\u0753\u0001\u0000\u0000\u0000\u01a0\u0759\u0001"+
		"\u0000\u0000\u0000\u01a2\u075f\u0001\u0000\u0000\u0000\u01a4\u076b\u0001"+
		"\u0000\u0000\u0000\u01a6\u076d\u0001\u0000\u0000\u0000\u01a8\u077a\u0001"+
		"\u0000\u0000\u0000\u01aa\u077e\u0001\u0000\u0000\u0000\u01ac\u078b\u0001"+
		"\u0000\u0000\u0000\u01ae\u078f\u0001\u0000\u0000\u0000\u01b0\u079e\u0001"+
		"\u0000\u0000\u0000\u01b2\u07a2\u0001\u0000\u0000\u0000\u01b4\u07a8\u0001"+
		"\u0000\u0000\u0000\u01b6\u07ae\u0001\u0000\u0000\u0000\u01b8\u07be\u0001"+
		"\u0000\u0000\u0000\u01ba\u07c0\u0001\u0000\u0000\u0000\u01bc\u07cd\u0001"+
		"\u0000\u0000\u0000\u01be\u07d9\u0001\u0000\u0000\u0000\u01c0\u07ff\u0001"+
		"\u0000\u0000\u0000\u01c2\u0801\u0001\u0000\u0000\u0000\u01c4\u0810\u0001"+
		"\u0000\u0000\u0000\u01c6\u0814\u0001\u0000\u0000\u0000\u01c8\u0823\u0001"+
		"\u0000\u0000\u0000\u01ca\u0827\u0001\u0000\u0000\u0000\u01cc\u082b\u0001"+
		"\u0000\u0000\u0000\u01ce\u082f\u0001\u0000\u0000\u0000\u01d0\u0846\u0001"+
		"\u0000\u0000\u0000\u01d2\u0848\u0001\u0000\u0000\u0000\u01d4\u01d5\u0003"+
		"\u0002\u0001\u0000\u01d5\u01d6\u0003\u0012\t\u0000\u01d6\u01d8\u0003\u001c"+
		"\u000e\u0000\u01d7\u01d9\u0003J%\u0000\u01d8\u01d7\u0001\u0000\u0000\u0000"+
		"\u01d8\u01d9\u0001\u0000\u0000\u0000\u01d9\u01db\u0001\u0000\u0000\u0000"+
		"\u01da\u01dc\u0003$\u0012\u0000\u01db\u01da\u0001\u0000\u0000\u0000\u01db"+
		"\u01dc\u0001\u0000\u0000\u0000\u01dc\u01de\u0001\u0000\u0000\u0000\u01dd"+
		"\u01df\u0003\u0086C\u0000\u01de\u01dd\u0001\u0000\u0000\u0000\u01de\u01df"+
		"\u0001\u0000\u0000\u0000\u01df\u01e1\u0001\u0000\u0000\u0000\u01e0\u01e2"+
		"\u0003l6\u0000\u01e1\u01e0\u0001\u0000\u0000\u0000\u01e1\u01e2\u0001\u0000"+
		"\u0000\u0000\u01e2\u01e4\u0001\u0000\u0000\u0000\u01e3\u01e5\u0003\u009a"+
		"M\u0000\u01e4\u01e3\u0001\u0000\u0000\u0000\u01e4\u01e5\u0001\u0000\u0000"+
		"\u0000\u01e5\u01e7\u0001\u0000\u0000\u0000\u01e6\u01e8\u0003\u0192\u00c9"+
		"\u0000\u01e7\u01e6\u0001\u0000\u0000\u0000\u01e7\u01e8\u0001\u0000\u0000"+
		"\u0000\u01e8\u01ea\u0001\u0000\u0000\u0000\u01e9\u01eb\u0003\u00bc^\u0000"+
		"\u01ea\u01e9\u0001\u0000\u0000\u0000\u01ea\u01eb\u0001\u0000\u0000\u0000"+
		"\u01eb\u01ed\u0001\u0000\u0000\u0000\u01ec\u01ee\u0003\u00d8l\u0000\u01ed"+
		"\u01ec\u0001\u0000\u0000\u0000\u01ed\u01ee\u0001\u0000\u0000\u0000\u01ee"+
		"\u01f0\u0001\u0000\u0000\u0000\u01ef\u01f1\u0003\u00f8|\u0000\u01f0\u01ef"+
		"\u0001\u0000\u0000\u0000\u01f0\u01f1\u0001\u0000\u0000\u0000\u01f1\u01f3"+
		"\u0001\u0000\u0000\u0000\u01f2\u01f4\u0003\u011a\u008d\u0000\u01f3\u01f2"+
		"\u0001\u0000\u0000\u0000\u01f3\u01f4\u0001\u0000\u0000\u0000\u01f4\u01f6"+
		"\u0001\u0000\u0000\u0000\u01f5\u01f7\u0003\u0130\u0098\u0000\u01f6\u01f5"+
		"\u0001\u0000\u0000\u0000\u01f6\u01f7\u0001\u0000\u0000\u0000\u01f7\u01f9"+
		"\u0001\u0000\u0000\u0000\u01f8\u01fa\u0003\u0146\u00a3\u0000\u01f9\u01f8"+
		"\u0001\u0000\u0000\u0000\u01f9\u01fa\u0001\u0000\u0000\u0000\u01fa\u01fc"+
		"\u0001\u0000\u0000\u0000\u01fb\u01fd\u0003\u015e\u00af\u0000\u01fc\u01fb"+
		"\u0001\u0000\u0000\u0000\u01fc\u01fd\u0001\u0000\u0000\u0000\u01fd\u01ff"+
		"\u0001\u0000\u0000\u0000\u01fe\u0200\u0003\u019e\u00cf\u0000\u01ff\u01fe"+
		"\u0001\u0000\u0000\u0000\u01ff\u0200\u0001\u0000\u0000\u0000\u0200\u0202"+
		"\u0001\u0000\u0000\u0000\u0201\u0203\u0003\u01b2\u00d9\u0000\u0202\u0201"+
		"\u0001\u0000\u0000\u0000\u0202\u0203\u0001\u0000\u0000\u0000\u0203\u0205"+
		"\u0001\u0000\u0000\u0000\u0204\u0206\u0003\u017a\u00bd\u0000\u0205\u0204"+
		"\u0001\u0000\u0000\u0000\u0205\u0206\u0001\u0000\u0000\u0000\u0206\u0207"+
		"\u0001\u0000\u0000\u0000\u0207\u0208\u0005\u0000\u0000\u0001\u0208\u0001"+
		"\u0001\u0000\u0000\u0000\u0209\u020b\u0005\u01a5\u0000\u0000\u020a\u020c"+
		"\u0003\u0004\u0002\u0000\u020b\u020a\u0001\u0000\u0000\u0000\u020c\u020d"+
		"\u0001\u0000\u0000\u0000\u020d\u020b\u0001\u0000\u0000\u0000\u020d\u020e"+
		"\u0001\u0000\u0000\u0000\u020e\u0003\u0001\u0000\u0000\u0000\u020f\u0216"+
		"\u0003\u0006\u0003\u0000\u0210\u0216\u0003\b\u0004\u0000\u0211\u0216\u0003"+
		"\n\u0005\u0000\u0212\u0216\u0003\f\u0006\u0000\u0213\u0216\u0003\u000e"+
		"\u0007\u0000\u0214\u0216\u0003\u0010\b\u0000\u0215\u020f\u0001\u0000\u0000"+
		"\u0000\u0215\u0210\u0001\u0000\u0000\u0000\u0215\u0211\u0001\u0000\u0000"+
		"\u0000\u0215\u0212\u0001\u0000\u0000\u0000\u0215\u0213\u0001\u0000\u0000"+
		"\u0000\u0215\u0214\u0001\u0000\u0000\u0000\u0216\u0005\u0001\u0000\u0000"+
		"\u0000\u0217\u0218\u0005\u0001\u0000\u0000\u0218\u0219\u0005\u01c3\u0000"+
		"\u0000\u0219\u0007\u0001\u0000\u0000\u0000\u021a\u021b\u0005\u0002\u0000"+
		"\u0000\u021b\u021c\u0005\u01c2\u0000\u0000\u021c\t\u0001\u0000\u0000\u0000"+
		"\u021d\u021e\u0005\u0003\u0000\u0000\u021e\u021f\u0005\u01c3\u0000\u0000"+
		"\u021f\u000b\u0001\u0000\u0000\u0000\u0220\u0221\u0005\u0004\u0000\u0000"+
		"\u0221\u0222\u0005\u01c5\u0000\u0000\u0222\u0223\u0005\u01c4\u0000\u0000"+
		"\u0223\u0224\u0005\u0005\u0000\u0000\u0224\u0225\u0005\u0006\u0000\u0000"+
		"\u0225\r\u0001\u0000\u0000\u0000\u0226\u0227\u0005\u0007\u0000\u0000\u0227"+
		"\u0228\u0005\u01c4\u0000\u0000\u0228\u000f\u0001\u0000\u0000\u0000\u0229"+
		"\u022a\u0005\b\u0000\u0000\u022a\u022b\u0005\u01c3\u0000\u0000\u022b\u0011"+
		"\u0001\u0000\u0000\u0000\u022c\u022d\u0005\u01a6\u0000\u0000\u022d\u022e"+
		"\u0003\u0014\n\u0000\u022e\u022f\u0003\u0018\f\u0000\u022f\u0230\u0003"+
		"\u001a\r\u0000\u0230\u0013\u0001\u0000\u0000\u0000\u0231\u0232\u0005\t"+
		"\u0000\u0000\u0232\u0233\u0005\u01b8\u0000\u0000\u0233\u0234\u0003\u0016"+
		"\u000b\u0000\u0234\u0015\u0001\u0000\u0000\u0000\u0235\u0236\u0007\u0000"+
		"\u0000\u0000\u0236\u0017\u0001\u0000\u0000\u0000\u0237\u0238\u0005\u000e"+
		"\u0000\u0000\u0238\u0239\u0005\u01b8\u0000\u0000\u0239\u023a\u0005\u01c5"+
		"\u0000\u0000\u023a\u0019\u0001\u0000\u0000\u0000\u023b\u023c\u0005\u000f"+
		"\u0000\u0000\u023c\u023d\u0005\u01b8\u0000\u0000\u023d\u023e\u0005\u01c5"+
		"\u0000\u0000\u023e\u001b\u0001\u0000\u0000\u0000\u023f\u0241\u0005\u01a7"+
		"\u0000\u0000\u0240\u0242\u0003\u001e\u000f\u0000\u0241\u0240\u0001\u0000"+
		"\u0000\u0000\u0242\u0243\u0001\u0000\u0000\u0000\u0243\u0241\u0001\u0000"+
		"\u0000\u0000\u0243\u0244\u0001\u0000\u0000\u0000\u0244\u001d\u0001\u0000"+
		"\u0000\u0000\u0245\u0247\u0003 \u0010\u0000\u0246\u0245\u0001\u0000\u0000"+
		"\u0000\u0247\u0248\u0001\u0000\u0000\u0000\u0248\u0246\u0001\u0000\u0000"+
		"\u0000\u0248\u0249\u0001\u0000\u0000\u0000\u0249\u024a\u0001\u0000\u0000"+
		"\u0000\u024a\u024b\u0005\u01c8\u0000\u0000\u024b\u001f\u0001\u0000\u0000"+
		"\u0000\u024c\u024f\u0005\u01bc\u0000\u0000\u024d\u024f\u0003\"\u0011\u0000"+
		"\u024e\u024c\u0001\u0000\u0000\u0000\u024e\u024d\u0001\u0000\u0000\u0000"+
		"\u024f!\u0001\u0000\u0000\u0000\u0250\u0251\u0007\u0001\u0000\u0000\u0251"+
		"#\u0001\u0000\u0000\u0000\u0252\u0254\u0005\u01a9\u0000\u0000\u0253\u0255"+
		"\u0003&\u0013\u0000\u0254\u0253\u0001\u0000\u0000\u0000\u0255\u0256\u0001"+
		"\u0000\u0000\u0000\u0256\u0254\u0001\u0000\u0000\u0000\u0256\u0257\u0001"+
		"\u0000\u0000\u0000\u0257%\u0001\u0000\u0000\u0000\u0258\u0259\u0005\u01c4"+
		"\u0000\u0000\u0259\u025a\u0005\u01b9\u0000\u0000\u025a\u025b\u0003(\u0014"+
		"\u0000\u025b\u025c\u0005\u01c8\u0000\u0000\u025c\'\u0001\u0000\u0000\u0000"+
		"\u025d\u025f\u0003*\u0015\u0000\u025e\u025d\u0001\u0000\u0000\u0000\u025f"+
		"\u0260\u0001\u0000\u0000\u0000\u0260\u025e\u0001\u0000\u0000\u0000\u0260"+
		"\u0261\u0001\u0000\u0000\u0000\u0261)\u0001\u0000\u0000\u0000\u0262\u0274"+
		"\u0003R)\u0000\u0263\u0274\u0003,\u0016\u0000\u0264\u0274\u00030\u0018"+
		"\u0000\u0265\u0274\u0003T*\u0000\u0266\u0274\u0003\u01d0\u00e8\u0000\u0267"+
		"\u0274\u00034\u001a\u0000\u0268\u0274\u00036\u001b\u0000\u0269\u0274\u0003"+
		"8\u001c\u0000\u026a\u0274\u0003:\u001d\u0000\u026b\u0274\u0003<\u001e"+
		"\u0000\u026c\u0274\u0003>\u001f\u0000\u026d\u0274\u0003h4\u0000\u026e"+
		"\u0274\u0003\u0096K\u0000\u026f\u0274\u0003@ \u0000\u0270\u0274\u0003"+
		"D\"\u0000\u0271\u0274\u0003F#\u0000\u0272\u0274\u0003H$\u0000\u0273\u0262"+
		"\u0001\u0000\u0000\u0000\u0273\u0263\u0001\u0000\u0000\u0000\u0273\u0264"+
		"\u0001\u0000\u0000\u0000\u0273\u0265\u0001\u0000\u0000\u0000\u0273\u0266"+
		"\u0001\u0000\u0000\u0000\u0273\u0267\u0001\u0000\u0000\u0000\u0273\u0268"+
		"\u0001\u0000\u0000\u0000\u0273\u0269\u0001\u0000\u0000\u0000\u0273\u026a"+
		"\u0001\u0000\u0000\u0000\u0273\u026b\u0001\u0000\u0000\u0000\u0273\u026c"+
		"\u0001\u0000\u0000\u0000\u0273\u026d\u0001\u0000\u0000\u0000\u0273\u026e"+
		"\u0001\u0000\u0000\u0000\u0273\u026f\u0001\u0000\u0000\u0000\u0273\u0270"+
		"\u0001\u0000\u0000\u0000\u0273\u0271\u0001\u0000\u0000\u0000\u0273\u0272"+
		"\u0001\u0000\u0000\u0000\u0274+\u0001\u0000\u0000\u0000\u0275\u0276\u0005"+
		"\u001f\u0000\u0000\u0276\u0277\u0005\u01b8\u0000\u0000\u0277\u0278\u0003"+
		".\u0017\u0000\u0278-\u0001\u0000\u0000\u0000\u0279\u027a\u0007\u0002\u0000"+
		"\u0000\u027a/\u0001\u0000\u0000\u0000\u027b\u027c\u0005X\u0000\u0000\u027c"+
		"\u027d\u0005\u01b8\u0000\u0000\u027d\u027e\u0005\u01bd\u0000\u0000\u027e"+
		"\u0283\u00032\u0019\u0000\u027f\u0280\u0005\u01ba\u0000\u0000\u0280\u0282"+
		"\u00032\u0019\u0000\u0281\u027f\u0001\u0000\u0000\u0000\u0282\u0285\u0001"+
		"\u0000\u0000\u0000\u0283\u0281\u0001\u0000\u0000\u0000\u0283\u0284\u0001"+
		"\u0000\u0000\u0000\u0284\u0286\u0001\u0000\u0000\u0000\u0285\u0283\u0001"+
		"\u0000\u0000\u0000\u0286\u0287\u0005\u01be\u0000\u0000\u02871\u0001\u0000"+
		"\u0000\u0000\u0288\u0289\u0007\u0003\u0000\u0000\u02893\u0001\u0000\u0000"+
		"\u0000\u028a\u028b\u0005g\u0000\u0000\u028b\u028c\u0005\u01b8\u0000\u0000"+
		"\u028c\u028d\u0005\u01c3\u0000\u0000\u028d5\u0001\u0000\u0000\u0000\u028e"+
		"\u028f\u0005h\u0000\u0000\u028f\u0290\u0005\u01b8\u0000\u0000\u0290\u0291"+
		"\u0005\u01c1\u0000\u0000\u02917\u0001\u0000\u0000\u0000\u0292\u0293\u0005"+
		"i\u0000\u0000\u0293\u0294\u0005\u01b8\u0000\u0000\u0294\u0295\u0005\u01c5"+
		"\u0000\u0000\u02959\u0001\u0000\u0000\u0000\u0296\u0297\u0005j\u0000\u0000"+
		"\u0297\u0298\u0005\u01b8\u0000\u0000\u0298\u0299\u0005\u01c5\u0000\u0000"+
		"\u0299;\u0001\u0000\u0000\u0000\u029a\u029b\u0005k\u0000\u0000\u029b\u029c"+
		"\u0005\u01b8\u0000\u0000\u029c\u029d\u0005\u01c4\u0000\u0000\u029d=\u0001"+
		"\u0000\u0000\u0000\u029e\u029f\u0005l\u0000\u0000\u029f\u02a0\u0005\u01b8"+
		"\u0000\u0000\u02a0\u02a9\u0005\u01bd\u0000\u0000\u02a1\u02a6\u0005\u01c3"+
		"\u0000\u0000\u02a2\u02a3\u0005\u01ba\u0000\u0000\u02a3\u02a5\u0005\u01c3"+
		"\u0000\u0000\u02a4\u02a2\u0001\u0000\u0000\u0000\u02a5\u02a8\u0001\u0000"+
		"\u0000\u0000\u02a6\u02a4\u0001\u0000\u0000\u0000\u02a6\u02a7\u0001\u0000"+
		"\u0000\u0000\u02a7\u02aa\u0001\u0000\u0000\u0000\u02a8\u02a6\u0001\u0000"+
		"\u0000\u0000\u02a9\u02a1\u0001\u0000\u0000\u0000\u02a9\u02aa\u0001\u0000"+
		"\u0000\u0000\u02aa\u02ab\u0001\u0000\u0000\u0000\u02ab\u02ac\u0005\u01be"+
		"\u0000\u0000\u02ac?\u0001\u0000\u0000\u0000\u02ad\u02ae\u0005m\u0000\u0000"+
		"\u02ae\u02af\u0005\u01b8\u0000\u0000\u02af\u02b0\u0003B!\u0000\u02b0A"+
		"\u0001\u0000\u0000\u0000\u02b1\u02b2\u0007\u0004\u0000\u0000\u02b2C\u0001"+
		"\u0000\u0000\u0000\u02b3\u02b4\u0005u\u0000\u0000\u02b4\u02b5\u0005\u01b8"+
		"\u0000\u0000\u02b5\u02be\u0005\u01bd\u0000\u0000\u02b6\u02bb\u0005\u01c3"+
		"\u0000\u0000\u02b7\u02b8\u0005\u01ba\u0000\u0000\u02b8\u02ba\u0005\u01c3"+
		"\u0000\u0000\u02b9\u02b7\u0001\u0000\u0000\u0000\u02ba\u02bd\u0001\u0000"+
		"\u0000\u0000\u02bb\u02b9\u0001\u0000\u0000\u0000\u02bb\u02bc\u0001\u0000"+
		"\u0000\u0000\u02bc\u02bf\u0001\u0000\u0000\u0000\u02bd\u02bb\u0001\u0000"+
		"\u0000\u0000\u02be\u02b6\u0001\u0000\u0000\u0000\u02be\u02bf\u0001\u0000"+
		"\u0000\u0000\u02bf\u02c0\u0001\u0000\u0000\u0000\u02c0\u02c1\u0005\u01be"+
		"\u0000\u0000\u02c1E\u0001\u0000\u0000\u0000\u02c2\u02c3\u0005v\u0000\u0000"+
		"\u02c3\u02c4\u0005\u01b8\u0000\u0000\u02c4\u02cd\u0005\u01bd\u0000\u0000"+
		"\u02c5\u02ca\u0005\u01c3\u0000\u0000\u02c6\u02c7\u0005\u01ba\u0000\u0000"+
		"\u02c7\u02c9\u0005\u01c3\u0000\u0000\u02c8\u02c6\u0001\u0000\u0000\u0000"+
		"\u02c9\u02cc\u0001\u0000\u0000\u0000\u02ca\u02c8\u0001\u0000\u0000\u0000"+
		"\u02ca\u02cb\u0001\u0000\u0000\u0000\u02cb\u02ce\u0001\u0000\u0000\u0000"+
		"\u02cc\u02ca\u0001\u0000\u0000\u0000\u02cd\u02c5\u0001\u0000\u0000\u0000"+
		"\u02cd\u02ce\u0001\u0000\u0000\u0000\u02ce\u02cf\u0001\u0000\u0000\u0000"+
		"\u02cf\u02d0\u0005\u01be\u0000\u0000\u02d0G\u0001\u0000\u0000\u0000\u02d1"+
		"\u02d2\u0005w\u0000\u0000\u02d2\u02d3\u0005\u01b8\u0000\u0000\u02d3\u02dc"+
		"\u0005\u01bd\u0000\u0000\u02d4\u02d9\u0005\u01c3\u0000\u0000\u02d5\u02d6"+
		"\u0005\u01ba\u0000\u0000\u02d6\u02d8\u0005\u01c3\u0000\u0000\u02d7\u02d5"+
		"\u0001\u0000\u0000\u0000\u02d8\u02db\u0001\u0000\u0000\u0000\u02d9\u02d7"+
		"\u0001\u0000\u0000\u0000\u02d9\u02da\u0001\u0000\u0000\u0000\u02da\u02dd"+
		"\u0001\u0000\u0000\u0000\u02db\u02d9\u0001\u0000\u0000\u0000\u02dc\u02d4"+
		"\u0001\u0000\u0000\u0000\u02dc\u02dd\u0001\u0000\u0000\u0000\u02dd\u02de"+
		"\u0001\u0000\u0000\u0000\u02de\u02df\u0005\u01be\u0000\u0000\u02dfI\u0001"+
		"\u0000\u0000\u0000\u02e0\u02e2\u0005\u01a8\u0000\u0000\u02e1\u02e3\u0003"+
		"L&\u0000\u02e2\u02e1\u0001\u0000\u0000\u0000\u02e3\u02e4\u0001\u0000\u0000"+
		"\u0000\u02e4\u02e2\u0001\u0000\u0000\u0000\u02e4\u02e5\u0001\u0000\u0000"+
		"\u0000\u02e5K\u0001\u0000\u0000\u0000\u02e6\u02e7\u0005\u01c4\u0000\u0000"+
		"\u02e7\u02e8\u0005\u01b9\u0000\u0000\u02e8\u02e9\u0003\u01d0\u00e8\u0000"+
		"\u02e9\u02ea\u0003N\'\u0000\u02ea\u02eb\u0005\u01c8\u0000\u0000\u02eb"+
		"M\u0001\u0000\u0000\u0000\u02ec\u02ee\u0003P(\u0000\u02ed\u02ec\u0001"+
		"\u0000\u0000\u0000\u02ee\u02ef\u0001\u0000\u0000\u0000\u02ef\u02ed\u0001"+
		"\u0000\u0000\u0000\u02ef\u02f0\u0001\u0000\u0000\u0000\u02f0O\u0001\u0000"+
		"\u0000\u0000\u02f1\u0300\u0003R)\u0000\u02f2\u0300\u0003\u01d2\u00e9\u0000"+
		"\u02f3\u0300\u0003T*\u0000\u02f4\u0300\u0003V+\u0000\u02f5\u0300\u0003"+
		"X,\u0000\u02f6\u0300\u0003Z-\u0000\u02f7\u0300\u0003\\.\u0000\u02f8\u0300"+
		"\u0003^/\u0000\u02f9\u0300\u0003`0\u0000\u02fa\u0300\u0003b1\u0000\u02fb"+
		"\u0300\u0003d2\u0000\u02fc\u0300\u0003f3\u0000\u02fd\u0300\u0003h4\u0000"+
		"\u02fe\u0300\u0003j5\u0000\u02ff\u02f1\u0001\u0000\u0000\u0000\u02ff\u02f2"+
		"\u0001\u0000\u0000\u0000\u02ff\u02f3\u0001\u0000\u0000\u0000\u02ff\u02f4"+
		"\u0001\u0000\u0000\u0000\u02ff\u02f5\u0001\u0000\u0000\u0000\u02ff\u02f6"+
		"\u0001\u0000\u0000\u0000\u02ff\u02f7\u0001\u0000\u0000\u0000\u02ff\u02f8"+
		"\u0001\u0000\u0000\u0000\u02ff\u02f9\u0001\u0000\u0000\u0000\u02ff\u02fa"+
		"\u0001\u0000\u0000\u0000\u02ff\u02fb\u0001\u0000\u0000\u0000\u02ff\u02fc"+
		"\u0001\u0000\u0000\u0000\u02ff\u02fd\u0001\u0000\u0000\u0000\u02ff\u02fe"+
		"\u0001\u0000\u0000\u0000\u0300Q\u0001\u0000\u0000\u0000\u0301\u0302\u0005"+
		"x\u0000\u0000\u0302\u0303\u0005\u01b8\u0000\u0000\u0303\u0304\u0005\u01c3"+
		"\u0000\u0000\u0304S\u0001\u0000\u0000\u0000\u0305\u0306\u0005y\u0000\u0000"+
		"\u0306\u0307\u0005\u01b8\u0000\u0000\u0307\u0308\u0005\u01c3\u0000\u0000"+
		"\u0308U\u0001\u0000\u0000\u0000\u0309\u030a\u0005z\u0000\u0000\u030a\u030b"+
		"\u0005\u01b8\u0000\u0000\u030b\u030c\u0005\u01c5\u0000\u0000\u030cW\u0001"+
		"\u0000\u0000\u0000\u030d\u030e\u0005{\u0000\u0000\u030e\u030f\u0005\u01b8"+
		"\u0000\u0000\u030f\u0318\u0005\u01bd\u0000\u0000\u0310\u0315\u0005\u01c3"+
		"\u0000\u0000\u0311\u0312\u0005\u01ba\u0000\u0000\u0312\u0314\u0005\u01c3"+
		"\u0000\u0000\u0313\u0311\u0001\u0000\u0000\u0000\u0314\u0317\u0001\u0000"+
		"\u0000\u0000\u0315\u0313\u0001\u0000\u0000\u0000\u0315\u0316\u0001\u0000"+
		"\u0000\u0000\u0316\u0319\u0001\u0000\u0000\u0000\u0317\u0315\u0001\u0000"+
		"\u0000\u0000\u0318\u0310\u0001\u0000\u0000\u0000\u0318\u0319\u0001\u0000"+
		"\u0000\u0000\u0319\u031a\u0001\u0000\u0000\u0000\u031a\u031b\u0005\u01be"+
		"\u0000\u0000\u031bY\u0001\u0000\u0000\u0000\u031c\u031d\u0005|\u0000\u0000"+
		"\u031d\u031e\u0005\u01b8\u0000\u0000\u031e\u0327\u0005\u01bd\u0000\u0000"+
		"\u031f\u0324\u0005\u01c3\u0000\u0000\u0320\u0321\u0005\u01ba\u0000\u0000"+
		"\u0321\u0323\u0005\u01c3\u0000\u0000\u0322\u0320\u0001\u0000\u0000\u0000"+
		"\u0323\u0326\u0001\u0000\u0000\u0000\u0324\u0322\u0001\u0000\u0000\u0000"+
		"\u0324\u0325\u0001\u0000\u0000\u0000\u0325\u0328\u0001\u0000\u0000\u0000"+
		"\u0326\u0324\u0001\u0000\u0000\u0000\u0327\u031f\u0001\u0000\u0000\u0000"+
		"\u0327\u0328\u0001\u0000\u0000\u0000\u0328\u0329\u0001\u0000\u0000\u0000"+
		"\u0329\u032a\u0005\u01be\u0000\u0000\u032a[\u0001\u0000\u0000\u0000\u032b"+
		"\u032c\u0005}\u0000\u0000\u032c\u032d\u0005\u01b8\u0000\u0000\u032d\u0336"+
		"\u0005\u01bd\u0000\u0000\u032e\u0333\u0005\u01c3\u0000\u0000\u032f\u0330"+
		"\u0005\u01ba\u0000\u0000\u0330\u0332\u0005\u01c3\u0000\u0000\u0331\u032f"+
		"\u0001\u0000\u0000\u0000\u0332\u0335\u0001\u0000\u0000\u0000\u0333\u0331"+
		"\u0001\u0000\u0000\u0000\u0333\u0334\u0001\u0000\u0000\u0000\u0334\u0337"+
		"\u0001\u0000\u0000\u0000\u0335\u0333\u0001\u0000\u0000\u0000\u0336\u032e"+
		"\u0001\u0000\u0000\u0000\u0336\u0337\u0001\u0000\u0000\u0000\u0337\u0338"+
		"\u0001\u0000\u0000\u0000\u0338\u0339\u0005\u01be\u0000\u0000\u0339]\u0001"+
		"\u0000\u0000\u0000\u033a\u033b\u0005~\u0000\u0000\u033b\u033c\u0005\u01b8"+
		"\u0000\u0000\u033c\u033d\u0005\u01c5\u0000\u0000\u033d_\u0001\u0000\u0000"+
		"\u0000\u033e\u033f\u0005\u007f\u0000\u0000\u033f\u0340\u0005\u01b8\u0000"+
		"\u0000\u0340\u0341\u0005\u01c4\u0000\u0000\u0341a\u0001\u0000\u0000\u0000"+
		"\u0342\u0343\u0005\u0080\u0000\u0000\u0343\u0344\u0005\u01b8\u0000\u0000"+
		"\u0344\u0345\u0005\u01c3\u0000\u0000\u0345c\u0001\u0000\u0000\u0000\u0346"+
		"\u0347\u0005\u0081\u0000\u0000\u0347\u0348\u0005\u01b8\u0000\u0000\u0348"+
		"\u0351\u0005\u01bd\u0000\u0000\u0349\u034e\u0005\u01c3\u0000\u0000\u034a"+
		"\u034b\u0005\u01ba\u0000\u0000\u034b\u034d\u0005\u01c3\u0000\u0000\u034c"+
		"\u034a\u0001\u0000\u0000\u0000\u034d\u0350\u0001\u0000\u0000\u0000\u034e"+
		"\u034c\u0001\u0000\u0000\u0000\u034e\u034f\u0001\u0000\u0000\u0000\u034f"+
		"\u0352\u0001\u0000\u0000\u0000\u0350\u034e\u0001\u0000\u0000\u0000\u0351"+
		"\u0349\u0001\u0000\u0000\u0000\u0351\u0352\u0001\u0000\u0000\u0000\u0352"+
		"\u0353\u0001\u0000\u0000\u0000\u0353\u0354\u0005\u01be\u0000\u0000\u0354"+
		"e\u0001\u0000\u0000\u0000\u0355\u0356\u0005\u0082\u0000\u0000\u0356\u0357"+
		"\u0005\u01b8\u0000\u0000\u0357\u0360\u0005\u01bd\u0000\u0000\u0358\u035d"+
		"\u0005\u01c3\u0000\u0000\u0359\u035a\u0005\u01ba\u0000\u0000\u035a\u035c"+
		"\u0005\u01c3\u0000\u0000\u035b\u0359\u0001\u0000\u0000\u0000\u035c\u035f"+
		"\u0001\u0000\u0000\u0000\u035d\u035b\u0001\u0000\u0000\u0000\u035d\u035e"+
		"\u0001\u0000\u0000\u0000\u035e\u0361\u0001\u0000\u0000\u0000\u035f\u035d"+
		"\u0001\u0000\u0000\u0000\u0360\u0358\u0001\u0000\u0000\u0000\u0360\u0361"+
		"\u0001\u0000\u0000\u0000\u0361\u0362\u0001\u0000\u0000\u0000\u0362\u0363"+
		"\u0005\u01be\u0000\u0000\u0363g\u0001\u0000\u0000\u0000\u0364\u0365\u0005"+
		"\u0083\u0000\u0000\u0365\u0366\u0005\u01b8\u0000\u0000\u0366\u0367\u0005"+
		"\u01c3\u0000\u0000\u0367i\u0001\u0000\u0000\u0000\u0368\u0369\u0005\u0084"+
		"\u0000\u0000\u0369\u036a\u0005\u01b8\u0000\u0000\u036a\u036b\u0005\u01c3"+
		"\u0000\u0000\u036bk\u0001\u0000\u0000\u0000\u036c\u036e\u0005\u01ab\u0000"+
		"\u0000\u036d\u036f\u0003n7\u0000\u036e\u036d\u0001\u0000\u0000\u0000\u036f"+
		"\u0370\u0001\u0000\u0000\u0000\u0370\u036e\u0001\u0000\u0000\u0000\u0370"+
		"\u0371\u0001\u0000\u0000\u0000\u0371m\u0001\u0000\u0000\u0000\u0372\u0373"+
		"\u0005\u01c4\u0000\u0000\u0373\u0374\u0005\u01b9\u0000\u0000\u0374\u0375"+
		"\u0003p8\u0000\u0375\u0376\u0005\u01c8\u0000\u0000\u0376o\u0001\u0000"+
		"\u0000\u0000\u0377\u0379\u0003r9\u0000\u0378\u0377\u0001\u0000\u0000\u0000"+
		"\u0379\u037a\u0001\u0000\u0000\u0000\u037a\u0378\u0001\u0000\u0000\u0000"+
		"\u037a\u037b\u0001\u0000\u0000\u0000\u037bq\u0001\u0000\u0000\u0000\u037c"+
		"\u0385\u0003R)\u0000\u037d\u0385\u0003t:\u0000\u037e\u0385\u0003T*\u0000"+
		"\u037f\u0385\u0003\u0198\u00cc\u0000\u0380\u0385\u0003x<\u0000\u0381\u0385"+
		"\u0003|>\u0000\u0382\u0385\u0003\u0080@\u0000\u0383\u0385\u0003\u0084"+
		"B\u0000\u0384\u037c\u0001\u0000\u0000\u0000\u0384\u037d\u0001\u0000\u0000"+
		"\u0000\u0384\u037e\u0001\u0000\u0000\u0000\u0384\u037f\u0001\u0000\u0000"+
		"\u0000\u0384\u0380\u0001\u0000\u0000\u0000\u0384\u0381\u0001\u0000\u0000"+
		"\u0000\u0384\u0382\u0001\u0000\u0000\u0000\u0384\u0383\u0001\u0000\u0000"+
		"\u0000\u0385s\u0001\u0000\u0000\u0000\u0386\u0387\u0005\u0085\u0000\u0000"+
		"\u0387\u0388\u0005\u01b8\u0000\u0000\u0388\u0389\u0003v;\u0000\u0389u"+
		"\u0001\u0000\u0000\u0000\u038a\u038b\u0007\u0005\u0000\u0000\u038bw\u0001"+
		"\u0000\u0000\u0000\u038c\u038d\u0005\u009d\u0000\u0000\u038d\u038e\u0005"+
		"\u01b8\u0000\u0000\u038e\u038f\u0005\u01bd\u0000\u0000\u038f\u0394\u0003"+
		"z=\u0000\u0390\u0391\u0005\u01ba\u0000\u0000\u0391\u0393\u0003z=\u0000"+
		"\u0392\u0390\u0001\u0000\u0000\u0000\u0393\u0396\u0001\u0000\u0000\u0000"+
		"\u0394\u0392\u0001\u0000\u0000\u0000\u0394\u0395\u0001\u0000\u0000\u0000"+
		"\u0395\u0397\u0001\u0000\u0000\u0000\u0396\u0394\u0001\u0000\u0000\u0000"+
		"\u0397\u0398\u0005\u01be\u0000\u0000\u0398y\u0001\u0000\u0000\u0000\u0399"+
		"\u039a\u0007\u0006\u0000\u0000\u039a{\u0001\u0000\u0000\u0000\u039b\u039c"+
		"\u0005\u00a6\u0000\u0000\u039c\u039d\u0005\u01b8\u0000\u0000\u039d\u039e"+
		"\u0005\u01bd\u0000\u0000\u039e\u03a3\u0003~?\u0000\u039f\u03a0\u0005\u01ba"+
		"\u0000\u0000\u03a0\u03a2\u0003~?\u0000\u03a1\u039f\u0001\u0000\u0000\u0000"+
		"\u03a2\u03a5\u0001\u0000\u0000\u0000\u03a3\u03a1\u0001\u0000\u0000\u0000"+
		"\u03a3\u03a4\u0001\u0000\u0000\u0000\u03a4\u03a6\u0001\u0000\u0000\u0000"+
		"\u03a5\u03a3\u0001\u0000\u0000\u0000\u03a6\u03a7\u0005\u01be\u0000\u0000"+
		"\u03a7}\u0001\u0000\u0000\u0000\u03a8\u03a9\u0005\u01c3\u0000\u0000\u03a9"+
		"\u007f\u0001\u0000\u0000\u0000\u03aa\u03ab\u0005\u00a7\u0000\u0000\u03ab"+
		"\u03ac\u0005\u01b8\u0000\u0000\u03ac\u03ad\u0003\u0082A\u0000\u03ad\u0081"+
		"\u0001\u0000\u0000\u0000\u03ae\u03af\u0007\u0007\u0000\u0000\u03af\u0083"+
		"\u0001\u0000\u0000\u0000\u03b0\u03b1\u0005\u00ae\u0000\u0000\u03b1\u03b2"+
		"\u0005\u01b8\u0000\u0000\u03b2\u03bb\u0005\u01bd\u0000\u0000\u03b3\u03b8"+
		"\u0005\u01c3\u0000\u0000\u03b4\u03b5\u0005\u01ba\u0000\u0000\u03b5\u03b7"+
		"\u0005\u01c3\u0000\u0000\u03b6\u03b4\u0001\u0000\u0000\u0000\u03b7\u03ba"+
		"\u0001\u0000\u0000\u0000\u03b8\u03b6\u0001\u0000\u0000\u0000\u03b8\u03b9"+
		"\u0001\u0000\u0000\u0000\u03b9\u03bc\u0001\u0000\u0000\u0000\u03ba\u03b8"+
		"\u0001\u0000\u0000\u0000\u03bb\u03b3\u0001\u0000\u0000\u0000\u03bb\u03bc"+
		"\u0001\u0000\u0000\u0000\u03bc\u03bd\u0001\u0000\u0000\u0000\u03bd\u03be"+
		"\u0005\u01be\u0000\u0000\u03be\u0085\u0001\u0000\u0000\u0000\u03bf\u03c1"+
		"\u0005\u01aa\u0000\u0000\u03c0\u03c2\u0003\u0088D\u0000\u03c1\u03c0\u0001"+
		"\u0000\u0000\u0000\u03c2\u03c3\u0001\u0000\u0000\u0000\u03c3\u03c1\u0001"+
		"\u0000\u0000\u0000\u03c3\u03c4\u0001\u0000\u0000\u0000\u03c4\u0087\u0001"+
		"\u0000\u0000\u0000\u03c5\u03c6\u0005\u01c4\u0000\u0000\u03c6\u03c7\u0005"+
		"\u01b9\u0000\u0000\u03c7\u03c8\u0003\u008aE\u0000\u03c8\u03c9\u0005\u01c8"+
		"\u0000\u0000\u03c9\u0089\u0001\u0000\u0000\u0000\u03ca\u03cb\u0003\u008c"+
		"F\u0000\u03cb\u03cf\u0003\u008eG\u0000\u03cc\u03ce\u0003\u0090H\u0000"+
		"\u03cd\u03cc\u0001\u0000\u0000\u0000\u03ce\u03d1\u0001\u0000\u0000\u0000"+
		"\u03cf\u03cd\u0001\u0000\u0000\u0000\u03cf\u03d0\u0001\u0000\u0000\u0000"+
		"\u03d0\u008b\u0001\u0000\u0000\u0000\u03d1\u03cf\u0001\u0000\u0000\u0000"+
		"\u03d2\u03d3\u0005\u00af\u0000\u0000\u03d3\u03d4\u0005\u01b8\u0000\u0000"+
		"\u03d4\u03d5\u0003\u01d0\u00e8\u0000\u03d5\u008d\u0001\u0000\u0000\u0000"+
		"\u03d6\u03d7\u0005\u00b0\u0000\u0000\u03d7\u03d8\u0005\u01b8\u0000\u0000"+
		"\u03d8\u03d9\u0003\u01d0\u00e8\u0000\u03d9\u008f\u0001\u0000\u0000\u0000"+
		"\u03da\u03e0\u0003\u01d2\u00e9\u0000\u03db\u03e0\u0003\u0092I\u0000\u03dc"+
		"\u03e0\u0003\u0094J\u0000\u03dd\u03e0\u0003\u0096K\u0000\u03de\u03e0\u0003"+
		"\u0098L\u0000\u03df\u03da\u0001\u0000\u0000\u0000\u03df\u03db\u0001\u0000"+
		"\u0000\u0000\u03df\u03dc\u0001\u0000\u0000\u0000\u03df\u03dd\u0001\u0000"+
		"\u0000\u0000\u03df\u03de\u0001\u0000\u0000\u0000\u03e0\u0091\u0001\u0000"+
		"\u0000\u0000\u03e1\u03e2\u0005\u00b1\u0000\u0000\u03e2\u03e3\u0005\u01b8"+
		"\u0000\u0000\u03e3\u03e4\u0005\u01c5\u0000\u0000\u03e4\u03e5\u0005\u01c4"+
		"\u0000\u0000\u03e5\u0093\u0001\u0000\u0000\u0000\u03e6\u03e7\u0005\u00b2"+
		"\u0000\u0000\u03e7\u03e8\u0005\u01b8\u0000\u0000\u03e8\u03e9\u0005\u01c4"+
		"\u0000\u0000\u03e9\u0095\u0001\u0000\u0000\u0000\u03ea\u03eb\u0005\u00b3"+
		"\u0000\u0000\u03eb\u03ec\u0005\u01b8\u0000\u0000\u03ec\u03ed\u0005\u01c3"+
		"\u0000\u0000\u03ed\u0097\u0001\u0000\u0000\u0000\u03ee\u03ef\u0005\u00b4"+
		"\u0000\u0000\u03ef\u03f0\u0005\u01b8\u0000\u0000\u03f0\u03f1\u0005\u01c3"+
		"\u0000\u0000\u03f1\u0099\u0001\u0000\u0000\u0000\u03f2\u03f4\u0005\u01ac"+
		"\u0000\u0000\u03f3\u03f5\u0003\u009cN\u0000\u03f4\u03f3\u0001\u0000\u0000"+
		"\u0000\u03f5\u03f6\u0001\u0000\u0000\u0000\u03f6\u03f4\u0001\u0000\u0000"+
		"\u0000\u03f6\u03f7\u0001\u0000\u0000\u0000\u03f7\u009b\u0001\u0000\u0000"+
		"\u0000\u03f8\u03f9\u0005\u01c4\u0000\u0000\u03f9\u03fa\u0005\u01b9\u0000"+
		"\u0000\u03fa\u03fb\u0003\u009eO\u0000\u03fb\u03fc\u0005\u01c8\u0000\u0000"+
		"\u03fc\u009d\u0001\u0000\u0000\u0000\u03fd\u03ff\u0003\u00a0P\u0000\u03fe"+
		"\u03fd\u0001\u0000\u0000\u0000\u03ff\u0400\u0001\u0000\u0000\u0000\u0400"+
		"\u03fe\u0001\u0000\u0000\u0000\u0400\u0401\u0001\u0000\u0000\u0000\u0401"+
		"\u009f\u0001\u0000\u0000\u0000\u0402\u0411\u0003R)\u0000\u0403\u0411\u0003"+
		"\u00a2Q\u0000\u0404\u0411\u0003T*\u0000\u0405\u0411\u0003\u0198\u00cc"+
		"\u0000\u0406\u0411\u0003\u00a6S\u0000\u0407\u0411\u0003\u00aaU\u0000\u0408"+
		"\u0411\u0003\u00acV\u0000\u0409\u0411\u0003\u00aeW\u0000\u040a\u0411\u0003"+
		"\u00b0X\u0000\u040b\u0411\u0003\u00b2Y\u0000\u040c\u0411\u0003\u00b4Z"+
		"\u0000\u040d\u0411\u0003\u00b6[\u0000\u040e\u0411\u0003\u00b8\\\u0000"+
		"\u040f\u0411\u0003\u00ba]\u0000\u0410\u0402\u0001\u0000\u0000\u0000\u0410"+
		"\u0403\u0001\u0000\u0000\u0000\u0410\u0404\u0001\u0000\u0000\u0000\u0410"+
		"\u0405\u0001\u0000\u0000\u0000\u0410\u0406\u0001\u0000\u0000\u0000\u0410"+
		"\u0407\u0001\u0000\u0000\u0000\u0410\u0408\u0001\u0000\u0000\u0000\u0410"+
		"\u0409\u0001\u0000\u0000\u0000\u0410\u040a\u0001\u0000\u0000\u0000\u0410"+
		"\u040b\u0001\u0000\u0000\u0000\u0410\u040c\u0001\u0000\u0000\u0000\u0410"+
		"\u040d\u0001\u0000\u0000\u0000\u0410\u040e\u0001\u0000\u0000\u0000\u0410"+
		"\u040f\u0001\u0000\u0000\u0000\u0411\u00a1\u0001\u0000\u0000\u0000\u0412"+
		"\u0413\u0005\u00b5\u0000\u0000\u0413\u0414\u0005\u01b8\u0000\u0000\u0414"+
		"\u0415\u0003\u00a4R\u0000\u0415\u00a3\u0001\u0000\u0000\u0000\u0416\u0417"+
		"\u0007\b\u0000\u0000\u0417\u00a5\u0001\u0000\u0000\u0000\u0418\u0419\u0005"+
		"\u00dd\u0000\u0000\u0419\u041a\u0005\u01b8\u0000\u0000\u041a\u041b\u0003"+
		"\u00a8T\u0000\u041b\u00a7\u0001\u0000\u0000\u0000\u041c\u041d\u0007\t"+
		"\u0000\u0000\u041d\u00a9\u0001\u0000\u0000\u0000\u041e\u041f\u0005\u00e9"+
		"\u0000\u0000\u041f\u0420\u0005\u01b8\u0000\u0000\u0420\u0421\u0005\u01c3"+
		"\u0000\u0000\u0421\u00ab\u0001\u0000\u0000\u0000\u0422\u0423\u0005\u00ea"+
		"\u0000\u0000\u0423\u0424\u0005\u01b8\u0000\u0000\u0424\u0425\u0005\u01c3"+
		"\u0000\u0000\u0425\u00ad\u0001\u0000\u0000\u0000\u0426\u0427\u0005\u00eb"+
		"\u0000\u0000\u0427\u0428\u0005\u01b8\u0000\u0000\u0428\u0429\u0005\u01c3"+
		"\u0000\u0000\u0429\u00af\u0001\u0000\u0000\u0000\u042a\u042b\u0005\u00ec"+
		"\u0000\u0000\u042b\u042c\u0005\u01b8\u0000\u0000\u042c\u0435\u0005\u01bd"+
		"\u0000\u0000\u042d\u0432\u0005\u01c3\u0000\u0000\u042e\u042f\u0005\u01ba"+
		"\u0000\u0000\u042f\u0431\u0005\u01c3\u0000\u0000\u0430\u042e\u0001\u0000"+
		"\u0000\u0000\u0431\u0434\u0001\u0000\u0000\u0000\u0432\u0430\u0001\u0000"+
		"\u0000\u0000\u0432\u0433\u0001\u0000\u0000\u0000\u0433\u0436\u0001\u0000"+
		"\u0000\u0000\u0434\u0432\u0001\u0000\u0000\u0000\u0435\u042d\u0001\u0000"+
		"\u0000\u0000\u0435\u0436\u0001\u0000\u0000\u0000\u0436\u0437\u0001\u0000"+
		"\u0000\u0000\u0437\u0438\u0005\u01be\u0000\u0000\u0438\u00b1\u0001\u0000"+
		"\u0000\u0000\u0439\u043a\u0005\u00ed\u0000\u0000\u043a\u043b\u0005\u01b8"+
		"\u0000\u0000\u043b\u0444\u0005\u01bd\u0000\u0000\u043c\u0441\u0005\u01c3"+
		"\u0000\u0000\u043d\u043e\u0005\u01ba\u0000\u0000\u043e\u0440\u0005\u01c3"+
		"\u0000\u0000\u043f\u043d\u0001\u0000\u0000\u0000\u0440\u0443\u0001\u0000"+
		"\u0000\u0000\u0441\u043f\u0001\u0000\u0000\u0000\u0441\u0442\u0001\u0000"+
		"\u0000\u0000\u0442\u0445\u0001\u0000\u0000\u0000\u0443\u0441\u0001\u0000"+
		"\u0000\u0000\u0444\u043c\u0001\u0000\u0000\u0000\u0444\u0445\u0001\u0000"+
		"\u0000\u0000\u0445\u0446\u0001\u0000\u0000\u0000\u0446\u0447\u0005\u01be"+
		"\u0000\u0000\u0447\u00b3\u0001\u0000\u0000\u0000\u0448\u0449\u0005\u00ee"+
		"\u0000\u0000\u0449\u044a\u0005\u01b8\u0000\u0000\u044a\u044b\u0005\u01c3"+
		"\u0000\u0000\u044b\u00b5\u0001\u0000\u0000\u0000\u044c\u044d\u0005\u00ef"+
		"\u0000\u0000\u044d\u044e\u0005\u01b8\u0000\u0000\u044e\u044f\u0005\u01c1"+
		"\u0000\u0000\u044f\u00b7\u0001\u0000\u0000\u0000\u0450\u0451\u0005\u00f0"+
		"\u0000\u0000\u0451\u0452\u0005\u01b8\u0000\u0000\u0452\u045b\u0005\u01bd"+
		"\u0000\u0000\u0453\u0458\u0005\u01c4\u0000\u0000\u0454\u0455\u0005\u01ba"+
		"\u0000\u0000\u0455\u0457\u0005\u01c4\u0000\u0000\u0456\u0454\u0001\u0000"+
		"\u0000\u0000\u0457\u045a\u0001\u0000\u0000\u0000\u0458\u0456\u0001\u0000"+
		"\u0000\u0000\u0458\u0459\u0001\u0000\u0000\u0000\u0459\u045c\u0001\u0000"+
		"\u0000\u0000\u045a\u0458\u0001\u0000\u0000\u0000\u045b\u0453\u0001\u0000"+
		"\u0000\u0000\u045b\u045c\u0001\u0000\u0000\u0000\u045c\u045d\u0001\u0000"+
		"\u0000\u0000\u045d\u045e\u0005\u01be\u0000\u0000\u045e\u00b9\u0001\u0000"+
		"\u0000\u0000\u045f\u0460\u0005\u00f1\u0000\u0000\u0460\u0461\u0005\u01b8"+
		"\u0000\u0000\u0461\u046a\u0005\u01bd\u0000\u0000\u0462\u0467\u0005\u01c3"+
		"\u0000\u0000\u0463\u0464\u0005\u01ba\u0000\u0000\u0464\u0466\u0005\u01c3"+
		"\u0000\u0000\u0465\u0463\u0001\u0000\u0000\u0000\u0466\u0469\u0001\u0000"+
		"\u0000\u0000\u0467\u0465\u0001\u0000\u0000\u0000\u0467\u0468\u0001\u0000"+
		"\u0000\u0000\u0468\u046b\u0001\u0000\u0000\u0000\u0469\u0467\u0001\u0000"+
		"\u0000\u0000\u046a\u0462\u0001\u0000\u0000\u0000\u046a\u046b\u0001\u0000"+
		"\u0000\u0000\u046b\u046c\u0001\u0000\u0000\u0000\u046c\u046d\u0005\u01be"+
		"\u0000\u0000\u046d\u00bb\u0001\u0000\u0000\u0000\u046e\u0470\u0005\u01ae"+
		"\u0000\u0000\u046f\u0471\u0003\u00be_\u0000\u0470\u046f\u0001\u0000\u0000"+
		"\u0000\u0471\u0472\u0001\u0000\u0000\u0000\u0472\u0470\u0001\u0000\u0000"+
		"\u0000\u0472\u0473\u0001\u0000\u0000\u0000\u0473\u00bd\u0001\u0000\u0000"+
		"\u0000\u0474\u0475\u0005\u01c4\u0000\u0000\u0475\u0476\u0005\u01b9\u0000"+
		"\u0000\u0476\u0477\u0003\u00c0`\u0000\u0477\u0478\u0005\u01c8\u0000\u0000"+
		"\u0478\u00bf\u0001\u0000\u0000\u0000\u0479\u047b\u0003\u00c2a\u0000\u047a"+
		"\u0479\u0001\u0000\u0000\u0000\u047b\u047c\u0001\u0000\u0000\u0000\u047c"+
		"\u047a\u0001\u0000\u0000\u0000\u047c\u047d\u0001\u0000\u0000\u0000\u047d"+
		"\u00c1\u0001\u0000\u0000\u0000\u047e\u048a\u0003R)\u0000\u047f\u048a\u0003"+
		"\u00c4b\u0000\u0480\u048a\u0003\u0198\u00cc\u0000\u0481\u048a\u0003\u00c8"+
		"d\u0000\u0482\u048a\u0003\u00acV\u0000\u0483\u048a\u0003\u00ccf\u0000"+
		"\u0484\u048a\u0003\u00ceg\u0000\u0485\u048a\u0003\u00d0h\u0000\u0486\u048a"+
		"\u0003\u00d2i\u0000\u0487\u048a\u0003\u00d4j\u0000\u0488\u048a\u0003\u00d6"+
		"k\u0000\u0489\u047e\u0001\u0000\u0000\u0000\u0489\u047f\u0001\u0000\u0000"+
		"\u0000\u0489\u0480\u0001\u0000\u0000\u0000\u0489\u0481\u0001\u0000\u0000"+
		"\u0000\u0489\u0482\u0001\u0000\u0000\u0000\u0489\u0483\u0001\u0000\u0000"+
		"\u0000\u0489\u0484\u0001\u0000\u0000\u0000\u0489\u0485\u0001\u0000\u0000"+
		"\u0000\u0489\u0486\u0001\u0000\u0000\u0000\u0489\u0487\u0001\u0000\u0000"+
		"\u0000\u0489\u0488\u0001\u0000\u0000\u0000\u048a\u00c3\u0001\u0000\u0000"+
		"\u0000\u048b\u048c\u0005\u00f2\u0000\u0000\u048c\u048d\u0005\u01b8\u0000"+
		"\u0000\u048d\u048e\u0003\u00c6c\u0000\u048e\u00c5\u0001\u0000\u0000\u0000"+
		"\u048f\u0490\u0007\n\u0000\u0000\u0490\u00c7\u0001\u0000\u0000\u0000\u0491"+
		"\u0492\u0005\u0108\u0000\u0000\u0492\u0493\u0005\u01b8\u0000\u0000\u0493"+
		"\u0494\u0005\u01bd\u0000\u0000\u0494\u0499\u0003\u00cae\u0000\u0495\u0496"+
		"\u0005\u01ba\u0000\u0000\u0496\u0498\u0003\u00cae\u0000\u0497\u0495\u0001"+
		"\u0000\u0000\u0000\u0498\u049b\u0001\u0000\u0000\u0000\u0499\u0497\u0001"+
		"\u0000\u0000\u0000\u0499\u049a\u0001\u0000\u0000\u0000\u049a\u049c\u0001"+
		"\u0000\u0000\u0000\u049b\u0499\u0001\u0000\u0000\u0000\u049c\u049d\u0005"+
		"\u01be\u0000\u0000\u049d\u00c9\u0001\u0000\u0000\u0000\u049e\u049f\u0007"+
		"\u000b\u0000\u0000\u049f\u00cb\u0001\u0000\u0000\u0000\u04a0\u04a1\u0005"+
		"\u010d\u0000\u0000\u04a1\u04a2\u0005\u01b8\u0000\u0000\u04a2\u04a3\u0005"+
		"\u01c5\u0000\u0000\u04a3\u00cd\u0001\u0000\u0000\u0000\u04a4\u04a5\u0005"+
		"\u010e\u0000\u0000\u04a5\u04a6\u0005\u01b8\u0000\u0000\u04a6\u04a7\u0005"+
		"\u01c3\u0000\u0000\u04a7\u00cf\u0001\u0000\u0000\u0000\u04a8\u04a9\u0005"+
		"\u010f\u0000\u0000\u04a9\u04aa\u0005\u01b8\u0000\u0000\u04aa\u04ab\u0005"+
		"\u01c3\u0000\u0000\u04ab\u00d1\u0001\u0000\u0000\u0000\u04ac\u04ad\u0005"+
		"\u0110\u0000\u0000\u04ad\u04ae\u0005\u01b8\u0000\u0000\u04ae\u04af\u0005"+
		"\u01c3\u0000\u0000\u04af\u00d3\u0001\u0000\u0000\u0000\u04b0\u04b1\u0005"+
		"\u0111\u0000\u0000\u04b1\u04b2\u0005\u01b8\u0000\u0000\u04b2\u04b3\u0005"+
		"\u01c3\u0000\u0000\u04b3\u00d5\u0001\u0000\u0000\u0000\u04b4\u04b5\u0005"+
		"\u0112\u0000\u0000\u04b5\u04b6\u0005\u01b8\u0000\u0000\u04b6\u04bf\u0005"+
		"\u01bd\u0000\u0000\u04b7\u04bc\u0005\u01c3\u0000\u0000\u04b8\u04b9\u0005"+
		"\u01ba\u0000\u0000\u04b9\u04bb\u0005\u01c3\u0000\u0000\u04ba\u04b8\u0001"+
		"\u0000\u0000\u0000\u04bb\u04be\u0001\u0000\u0000\u0000\u04bc\u04ba\u0001"+
		"\u0000\u0000\u0000\u04bc\u04bd\u0001\u0000\u0000\u0000\u04bd\u04c0\u0001"+
		"\u0000\u0000\u0000\u04be\u04bc\u0001\u0000\u0000\u0000\u04bf\u04b7\u0001"+
		"\u0000\u0000\u0000\u04bf\u04c0\u0001\u0000\u0000\u0000\u04c0\u04c1\u0001"+
		"\u0000\u0000\u0000\u04c1\u04c2\u0005\u01be\u0000\u0000\u04c2\u00d7\u0001"+
		"\u0000\u0000\u0000\u04c3\u04c5\u0005\u01af\u0000\u0000\u04c4\u04c6\u0003"+
		"\u00dam\u0000\u04c5\u04c4\u0001\u0000\u0000\u0000\u04c6\u04c7\u0001\u0000"+
		"\u0000\u0000\u04c7\u04c5\u0001\u0000\u0000\u0000\u04c7\u04c8\u0001\u0000"+
		"\u0000\u0000\u04c8\u00d9\u0001\u0000\u0000\u0000\u04c9\u04ca\u0005\u01c4"+
		"\u0000\u0000\u04ca\u04cb\u0005\u01b9\u0000\u0000\u04cb\u04cc\u0003\u00dc"+
		"n\u0000\u04cc\u04cd\u0005\u01c8\u0000\u0000\u04cd\u00db\u0001\u0000\u0000"+
		"\u0000\u04ce\u04d0\u0003\u00deo\u0000\u04cf\u04ce\u0001\u0000\u0000\u0000"+
		"\u04d0\u04d1\u0001\u0000\u0000\u0000\u04d1\u04cf\u0001\u0000\u0000\u0000"+
		"\u04d1\u04d2\u0001\u0000\u0000\u0000\u04d2\u00dd\u0001\u0000\u0000\u0000"+
		"\u04d3\u04df\u0003R)\u0000\u04d4\u04df\u0003\u00e0p\u0000\u04d5\u04df"+
		"\u0003\u0198\u00cc\u0000\u04d6\u04df\u0003\u00e4r\u0000\u04d7\u04df\u0003"+
		"\u00e8t\u0000\u04d8\u04df\u0003\u00ecv\u0000\u04d9\u04df\u0003\u00eew"+
		"\u0000\u04da\u04df\u0003\u00f0x\u0000\u04db\u04df\u0003\u00f2y\u0000\u04dc"+
		"\u04df\u0003\u00f4z\u0000\u04dd\u04df\u0003\u00f6{\u0000\u04de\u04d3\u0001"+
		"\u0000\u0000\u0000\u04de\u04d4\u0001\u0000\u0000\u0000\u04de\u04d5\u0001"+
		"\u0000\u0000\u0000\u04de\u04d6\u0001\u0000\u0000\u0000\u04de\u04d7\u0001"+
		"\u0000\u0000\u0000\u04de\u04d8\u0001\u0000\u0000\u0000\u04de\u04d9\u0001"+
		"\u0000\u0000\u0000\u04de\u04da\u0001\u0000\u0000\u0000\u04de\u04db\u0001"+
		"\u0000\u0000\u0000\u04de\u04dc\u0001\u0000\u0000\u0000\u04de\u04dd\u0001"+
		"\u0000\u0000\u0000\u04df\u00df\u0001\u0000\u0000\u0000\u04e0\u04e1\u0005"+
		"\u0113\u0000\u0000\u04e1\u04e2\u0005\u01b8\u0000\u0000\u04e2\u04e3\u0003"+
		"\u00e2q\u0000\u04e3\u00e1\u0001\u0000\u0000\u0000\u04e4\u04e5\u0007\f"+
		"\u0000\u0000\u04e5\u00e3\u0001\u0000\u0000\u0000\u04e6\u04e7\u0005\u012c"+
		"\u0000\u0000\u04e7\u04e8\u0005\u01b8\u0000\u0000\u04e8\u04e9\u0003\u00e6"+
		"s\u0000\u04e9\u00e5\u0001\u0000\u0000\u0000\u04ea\u04eb\u0007\r\u0000"+
		"\u0000\u04eb\u00e7\u0001\u0000\u0000\u0000\u04ec\u04ed\u0005\u0133\u0000"+
		"\u0000\u04ed\u04ee\u0005\u01b8\u0000\u0000\u04ee\u04ef\u0003\u00eau\u0000"+
		"\u04ef\u00e9\u0001\u0000\u0000\u0000\u04f0\u04f1\u0007\u000e\u0000\u0000"+
		"\u04f1\u00eb\u0001\u0000\u0000\u0000\u04f2\u04f3\u0005\u013a\u0000\u0000"+
		"\u04f3\u04f4\u0005\u01b8\u0000\u0000\u04f4\u04f5\u0005\u01c5\u0000\u0000"+
		"\u04f5\u00ed\u0001\u0000\u0000\u0000\u04f6\u04f7\u0005\u013b\u0000\u0000"+
		"\u04f7\u04f8\u0005\u01b8\u0000\u0000\u04f8\u04f9\u0005\u01c3\u0000\u0000"+
		"\u04f9\u00ef\u0001\u0000\u0000\u0000\u04fa\u04fb\u0005\u013c\u0000\u0000"+
		"\u04fb\u04fc\u0005\u01b8\u0000\u0000\u04fc\u04fd\u0005\u01c1\u0000\u0000"+
		"\u04fd\u00f1\u0001\u0000\u0000\u0000\u04fe\u04ff\u0005\u013d\u0000\u0000"+
		"\u04ff\u0500\u0005\u01b8\u0000\u0000\u0500\u0509\u0005\u01bd\u0000\u0000"+
		"\u0501\u0506\u0003\u00cae\u0000\u0502\u0503\u0005\u01ba\u0000\u0000\u0503"+
		"\u0505\u0003\u00cae\u0000\u0504\u0502\u0001\u0000\u0000\u0000\u0505\u0508"+
		"\u0001\u0000\u0000\u0000\u0506\u0504\u0001\u0000\u0000\u0000\u0506\u0507"+
		"\u0001\u0000\u0000\u0000\u0507\u050a\u0001\u0000\u0000\u0000\u0508\u0506"+
		"\u0001\u0000\u0000\u0000\u0509\u0501\u0001\u0000\u0000\u0000\u0509\u050a"+
		"\u0001\u0000\u0000\u0000\u050a\u050b\u0001\u0000\u0000\u0000\u050b\u050c"+
		"\u0005\u01be\u0000\u0000\u050c\u00f3\u0001\u0000\u0000\u0000\u050d\u050e"+
		"\u0005\u013e\u0000\u0000\u050e\u050f\u0005\u01b8\u0000\u0000\u050f\u0510"+
		"\u0005\u01c3\u0000\u0000\u0510\u00f5\u0001\u0000\u0000\u0000\u0511\u0512"+
		"\u0005\u013f\u0000\u0000\u0512\u0513\u0005\u01b8\u0000\u0000\u0513\u0514"+
		"\u0005\u01c3\u0000\u0000\u0514\u00f7\u0001\u0000\u0000\u0000\u0515\u0517"+
		"\u0005\u01b0\u0000\u0000\u0516\u0518\u0003\u00fa}\u0000\u0517\u0516\u0001"+
		"\u0000\u0000\u0000\u0518\u0519\u0001\u0000\u0000\u0000\u0519\u0517\u0001"+
		"\u0000\u0000\u0000\u0519\u051a\u0001\u0000\u0000\u0000\u051a\u00f9\u0001"+
		"\u0000\u0000\u0000\u051b\u051c\u0005\u01c4\u0000\u0000\u051c\u051d\u0005"+
		"\u01b9\u0000\u0000\u051d\u051e\u0003\u00fc~\u0000\u051e\u051f\u0005\u01c8"+
		"\u0000\u0000\u051f\u00fb\u0001\u0000\u0000\u0000\u0520\u0522\u0003\u00fe"+
		"\u007f\u0000\u0521\u0520\u0001\u0000\u0000\u0000\u0522\u0523\u0001\u0000"+
		"\u0000\u0000\u0523\u0521\u0001\u0000\u0000\u0000\u0523\u0524\u0001\u0000"+
		"\u0000\u0000\u0524\u00fd\u0001\u0000\u0000\u0000\u0525\u0531\u0003\u0100"+
		"\u0080\u0000\u0526\u0531\u0003\u0102\u0081\u0000\u0527\u0531\u0003\u0104"+
		"\u0082\u0000\u0528\u0531\u0003\u0106\u0083\u0000\u0529\u0531\u0003\u0108"+
		"\u0084\u0000\u052a\u0531\u0003\u010a\u0085\u0000\u052b\u0531\u0003\u010c"+
		"\u0086\u0000\u052c\u0531\u0003\u010e\u0087\u0000\u052d\u0531\u0003\u0112"+
		"\u0089\u0000\u052e\u0531\u0003\u0116\u008b\u0000\u052f\u0531\u0003\u0118"+
		"\u008c\u0000\u0530\u0525\u0001\u0000\u0000\u0000\u0530\u0526\u0001\u0000"+
		"\u0000\u0000\u0530\u0527\u0001\u0000\u0000\u0000\u0530\u0528\u0001\u0000"+
		"\u0000\u0000\u0530\u0529\u0001\u0000\u0000\u0000\u0530\u052a\u0001\u0000"+
		"\u0000\u0000\u0530\u052b\u0001\u0000\u0000\u0000\u0530\u052c\u0001\u0000"+
		"\u0000\u0000\u0530\u052d\u0001\u0000\u0000\u0000\u0530\u052e\u0001\u0000"+
		"\u0000\u0000\u0530\u052f\u0001\u0000\u0000\u0000\u0531\u00ff\u0001\u0000"+
		"\u0000\u0000\u0532\u0533\u0005\u0140\u0000\u0000\u0533\u0534\u0005\u01b8"+
		"\u0000\u0000\u0534\u0535\u0005\u01c3\u0000\u0000\u0535\u0101\u0001\u0000"+
		"\u0000\u0000\u0536\u0537\u0005\u0141\u0000\u0000\u0537\u0538\u0005\u01b8"+
		"\u0000\u0000\u0538\u0539\u0005\u01c3\u0000\u0000\u0539\u0103\u0001\u0000"+
		"\u0000\u0000\u053a\u053b\u0005\u0142\u0000\u0000\u053b\u053c\u0005\u01b8"+
		"\u0000\u0000\u053c\u053d\u0005\u01c3\u0000\u0000\u053d\u0105\u0001\u0000"+
		"\u0000\u0000\u053e\u053f\u0005\u0143\u0000\u0000\u053f\u0540\u0005\u01b8"+
		"\u0000\u0000\u0540\u0549\u0005\u01bd\u0000\u0000\u0541\u0546\u0005\u01c3"+
		"\u0000\u0000\u0542\u0543\u0005\u01ba\u0000\u0000\u0543\u0545\u0005\u01c3"+
		"\u0000\u0000\u0544\u0542\u0001\u0000\u0000\u0000\u0545\u0548\u0001\u0000"+
		"\u0000\u0000\u0546\u0544\u0001\u0000\u0000\u0000\u0546\u0547\u0001\u0000"+
		"\u0000\u0000\u0547\u054a\u0001\u0000\u0000\u0000\u0548\u0546\u0001\u0000"+
		"\u0000\u0000\u0549\u0541\u0001\u0000\u0000\u0000\u0549\u054a\u0001\u0000"+
		"\u0000\u0000\u054a\u054b\u0001\u0000\u0000\u0000\u054b\u054c\u0005\u01be"+
		"\u0000\u0000\u054c\u0107\u0001\u0000\u0000\u0000\u054d\u054e\u0005\u0144"+
		"\u0000\u0000\u054e\u054f\u0005\u01b8\u0000\u0000\u054f\u0550\u0005\u01c5"+
		"\u0000\u0000\u0550\u0109\u0001\u0000\u0000\u0000\u0551\u0552\u0005\u0145"+
		"\u0000\u0000\u0552\u0553\u0005\u01b8\u0000\u0000\u0553\u0554\u0005\u01c5"+
		"\u0000\u0000\u0554\u010b\u0001\u0000\u0000\u0000\u0555\u0556\u0005\u0146"+
		"\u0000\u0000\u0556\u0557\u0005\u01b8\u0000\u0000\u0557\u0558\u0005\u01c5"+
		"\u0000\u0000\u0558\u010d\u0001\u0000\u0000\u0000\u0559\u055a\u0005\u0147"+
		"\u0000\u0000\u055a\u055b\u0005\u01b8\u0000\u0000\u055b\u055c\u0005\u01bd"+
		"\u0000\u0000\u055c\u0561\u0003\u0110\u0088\u0000\u055d\u055e\u0005\u01ba"+
		"\u0000\u0000\u055e\u0560\u0003\u0110\u0088\u0000\u055f\u055d\u0001\u0000"+
		"\u0000\u0000\u0560\u0563\u0001\u0000\u0000\u0000\u0561\u055f\u0001\u0000"+
		"\u0000\u0000\u0561\u0562\u0001\u0000\u0000\u0000\u0562\u0564\u0001\u0000"+
		"\u0000\u0000\u0563\u0561\u0001\u0000\u0000\u0000\u0564\u0565\u0005\u01be"+
		"\u0000\u0000\u0565\u010f\u0001\u0000\u0000\u0000\u0566\u0567\u0005\u01c4"+
		"\u0000\u0000\u0567\u0568\u0005\u01b9\u0000\u0000\u0568\u0569\u0005\u01c3"+
		"\u0000\u0000\u0569\u0111\u0001\u0000\u0000\u0000\u056a\u056b\u0005\u0148"+
		"\u0000\u0000\u056b\u056c\u0005\u01b8\u0000\u0000\u056c\u056d\u0005\u01bd"+
		"\u0000\u0000\u056d\u0572\u0003\u0114\u008a\u0000\u056e\u056f\u0005\u01ba"+
		"\u0000\u0000\u056f\u0571\u0003\u0114\u008a\u0000\u0570\u056e\u0001\u0000"+
		"\u0000\u0000\u0571\u0574\u0001\u0000\u0000\u0000\u0572\u0570\u0001\u0000"+
		"\u0000\u0000\u0572\u0573\u0001\u0000\u0000\u0000\u0573\u0575\u0001\u0000"+
		"\u0000\u0000\u0574\u0572\u0001\u0000\u0000\u0000\u0575\u0576\u0005\u01be"+
		"\u0000\u0000\u0576\u0113\u0001\u0000\u0000\u0000\u0577\u0578\u0003\u00ca"+
		"e\u0000\u0578\u0579\u0005\u01b9\u0000\u0000\u0579\u057a\u0005\u01c5\u0000"+
		"\u0000\u057a\u0115\u0001\u0000\u0000\u0000\u057b\u057c\u0005\u0149\u0000"+
		"\u0000\u057c\u057d\u0005\u01b8\u0000\u0000\u057d\u0586\u0005\u01bd\u0000"+
		"\u0000\u057e\u0583\u0005\u01c3\u0000\u0000\u057f\u0580\u0005\u01ba\u0000"+
		"\u0000\u0580\u0582\u0005\u01c3\u0000\u0000\u0581\u057f\u0001\u0000\u0000"+
		"\u0000\u0582\u0585\u0001\u0000\u0000\u0000\u0583\u0581\u0001\u0000\u0000"+
		"\u0000\u0583\u0584\u0001\u0000\u0000\u0000\u0584\u0587\u0001\u0000\u0000"+
		"\u0000\u0585\u0583\u0001\u0000\u0000\u0000\u0586\u057e\u0001\u0000\u0000"+
		"\u0000\u0586\u0587\u0001\u0000\u0000\u0000\u0587\u0588\u0001\u0000\u0000"+
		"\u0000\u0588\u0589\u0005\u01be\u0000\u0000\u0589\u0117\u0001\u0000\u0000"+
		"\u0000\u058a\u058b\u0005\u014a\u0000\u0000\u058b\u058c\u0005\u01b8\u0000"+
		"\u0000\u058c\u058d\u0005\u01c3\u0000\u0000\u058d\u0119\u0001\u0000\u0000"+
		"\u0000\u058e\u0590\u0005\u01b1\u0000\u0000\u058f\u0591\u0003\u011c\u008e"+
		"\u0000\u0590\u058f\u0001\u0000\u0000\u0000\u0591\u0592\u0001\u0000\u0000"+
		"\u0000\u0592\u0590\u0001\u0000\u0000\u0000\u0592\u0593\u0001\u0000\u0000"+
		"\u0000\u0593\u011b\u0001\u0000\u0000\u0000\u0594\u0595\u0005\u01c4\u0000"+
		"\u0000\u0595\u0596\u0005\u01b9\u0000\u0000\u0596\u0597\u0003\u011e\u008f"+
		"\u0000\u0597\u0598\u0005\u01c8\u0000\u0000\u0598\u011d\u0001\u0000\u0000"+
		"\u0000\u0599\u059b\u0003\u0120\u0090\u0000\u059a\u0599\u0001\u0000\u0000"+
		"\u0000\u059b\u059c\u0001\u0000\u0000\u0000\u059c\u059a\u0001\u0000\u0000"+
		"\u0000\u059c\u059d\u0001\u0000\u0000\u0000\u059d\u011f\u0001\u0000\u0000"+
		"\u0000\u059e\u05a6\u0003\u0198\u00cc\u0000\u059f\u05a6\u0003\u0122\u0091"+
		"\u0000\u05a0\u05a6\u0003\u0126\u0093\u0000\u05a1\u05a6\u0003\u0128\u0094"+
		"\u0000\u05a2\u05a6\u0003\u012a\u0095\u0000\u05a3\u05a6\u0003\u012c\u0096"+
		"\u0000\u05a4\u05a6\u0003\u012e\u0097\u0000\u05a5\u059e\u0001\u0000\u0000"+
		"\u0000\u05a5\u059f\u0001\u0000\u0000\u0000\u05a5\u05a0\u0001\u0000\u0000"+
		"\u0000\u05a5\u05a1\u0001\u0000\u0000\u0000\u05a5\u05a2\u0001\u0000\u0000"+
		"\u0000\u05a5\u05a3\u0001\u0000\u0000\u0000\u05a5\u05a4\u0001\u0000\u0000"+
		"\u0000\u05a6\u0121\u0001\u0000\u0000\u0000\u05a7\u05a8\u0005\u014b\u0000"+
		"\u0000\u05a8\u05a9\u0005\u01b8\u0000\u0000\u05a9\u05aa\u0003\u0124\u0092"+
		"\u0000\u05aa\u0123\u0001\u0000\u0000\u0000\u05ab\u05ac\u0007\u000f\u0000"+
		"\u0000\u05ac\u0125\u0001\u0000\u0000\u0000\u05ad\u05ae\u0005\u0153\u0000"+
		"\u0000\u05ae\u05af\u0005\u01b8\u0000\u0000\u05af\u05b0\u0005\u01c5\u0000"+
		"\u0000\u05b0\u0127\u0001\u0000\u0000\u0000\u05b1\u05b2\u0005\u0154\u0000"+
		"\u0000\u05b2\u05b3\u0005\u01b8\u0000\u0000\u05b3\u05b4\u0005\u01c3\u0000"+
		"\u0000\u05b4\u0129\u0001\u0000\u0000\u0000\u05b5\u05b6\u0005\u0155\u0000"+
		"\u0000\u05b6\u05b7\u0005\u01b8\u0000\u0000\u05b7\u05b8\u0005\u01c5\u0000"+
		"\u0000\u05b8\u012b\u0001\u0000\u0000\u0000\u05b9\u05ba\u0005\u0156\u0000"+
		"\u0000\u05ba\u05bb\u0005\u01b8\u0000\u0000\u05bb\u05c4\u0005\u01bd\u0000"+
		"\u0000\u05bc\u05c1\u0005\u01c3\u0000\u0000\u05bd\u05be\u0005\u01ba\u0000"+
		"\u0000\u05be\u05c0\u0005\u01c3\u0000\u0000\u05bf\u05bd\u0001\u0000\u0000"+
		"\u0000\u05c0\u05c3\u0001\u0000\u0000\u0000\u05c1\u05bf\u0001\u0000\u0000"+
		"\u0000\u05c1\u05c2\u0001\u0000\u0000\u0000\u05c2\u05c5\u0001\u0000\u0000"+
		"\u0000\u05c3\u05c1\u0001\u0000\u0000\u0000\u05c4\u05bc\u0001\u0000\u0000"+
		"\u0000\u05c4\u05c5\u0001\u0000\u0000\u0000\u05c5\u05c6\u0001\u0000\u0000"+
		"\u0000\u05c6\u05c7\u0005\u01be\u0000\u0000\u05c7\u012d\u0001\u0000\u0000"+
		"\u0000\u05c8\u05c9\u0005\u0157\u0000\u0000\u05c9\u05ca\u0005\u01b8\u0000"+
		"\u0000\u05ca\u05d3\u0005\u01bd\u0000\u0000\u05cb\u05d0\u0005\u01c3\u0000"+
		"\u0000\u05cc\u05cd\u0005\u01ba\u0000\u0000\u05cd\u05cf\u0005\u01c3\u0000"+
		"\u0000\u05ce\u05cc\u0001\u0000\u0000\u0000\u05cf\u05d2\u0001\u0000\u0000"+
		"\u0000\u05d0\u05ce\u0001\u0000\u0000\u0000\u05d0\u05d1\u0001\u0000\u0000"+
		"\u0000\u05d1\u05d4\u0001\u0000\u0000\u0000\u05d2\u05d0\u0001\u0000\u0000"+
		"\u0000\u05d3\u05cb\u0001\u0000\u0000\u0000\u05d3\u05d4\u0001\u0000\u0000"+
		"\u0000\u05d4\u05d5\u0001\u0000\u0000\u0000\u05d5\u05d6\u0005\u01be\u0000"+
		"\u0000\u05d6\u012f\u0001\u0000\u0000\u0000\u05d7\u05d9\u0005\u01b2\u0000"+
		"\u0000\u05d8\u05da\u0003\u0132\u0099\u0000\u05d9\u05d8\u0001\u0000\u0000"+
		"\u0000\u05da\u05db\u0001\u0000\u0000\u0000\u05db\u05d9\u0001\u0000\u0000"+
		"\u0000\u05db\u05dc\u0001\u0000\u0000\u0000\u05dc\u0131\u0001\u0000\u0000"+
		"\u0000\u05dd\u05de\u0005\u01c4\u0000\u0000\u05de\u05df\u0005\u01b9\u0000"+
		"\u0000\u05df\u05e0\u0003\u0134\u009a\u0000\u05e0\u05e1\u0005\u01c8\u0000"+
		"\u0000\u05e1\u0133\u0001\u0000\u0000\u0000\u05e2\u05e4\u0003\u0136\u009b"+
		"\u0000\u05e3\u05e2\u0001\u0000\u0000\u0000\u05e4\u05e5\u0001\u0000\u0000"+
		"\u0000\u05e5\u05e3\u0001\u0000\u0000\u0000\u05e5\u05e6\u0001\u0000\u0000"+
		"\u0000\u05e6\u0135\u0001\u0000\u0000\u0000\u05e7\u05f0\u0003\u0198\u00cc"+
		"\u0000\u05e8\u05f0\u0003\u01c8\u00e4\u0000\u05e9\u05f0\u0003\u0138\u009c"+
		"\u0000\u05ea\u05f0\u0003\u013a\u009d\u0000\u05eb\u05f0\u0003\u013e\u009f"+
		"\u0000\u05ec\u05f0\u0003\u0140\u00a0\u0000\u05ed\u05f0\u0003\u0142\u00a1"+
		"\u0000\u05ee\u05f0\u0003\u0144\u00a2\u0000\u05ef\u05e7\u0001\u0000\u0000"+
		"\u0000\u05ef\u05e8\u0001\u0000\u0000\u0000\u05ef\u05e9\u0001\u0000\u0000"+
		"\u0000\u05ef\u05ea\u0001\u0000\u0000\u0000\u05ef\u05eb\u0001\u0000\u0000"+
		"\u0000\u05ef\u05ec\u0001\u0000\u0000\u0000\u05ef\u05ed\u0001\u0000\u0000"+
		"\u0000\u05ef\u05ee\u0001\u0000\u0000\u0000\u05f0\u0137\u0001\u0000\u0000"+
		"\u0000\u05f1\u05f2\u0005\u0158\u0000\u0000\u05f2\u05f3\u0005\u01b8\u0000"+
		"\u0000\u05f3\u05f4\u0005\u01c6\u0000\u0000\u05f4\u0139\u0001\u0000\u0000"+
		"\u0000\u05f5\u05f6\u0005\u0159\u0000\u0000\u05f6\u05f7\u0005\u01b8\u0000"+
		"\u0000\u05f7\u05f8\u0003\u013c\u009e\u0000\u05f8\u013b\u0001\u0000\u0000"+
		"\u0000\u05f9\u05fa\u0007\u0010\u0000\u0000\u05fa\u013d\u0001\u0000\u0000"+
		"\u0000\u05fb\u05fc\u0005\u0161\u0000\u0000\u05fc\u05fd\u0005\u01b8\u0000"+
		"\u0000\u05fd\u05fe\u0005\u01c6\u0000\u0000\u05fe\u013f\u0001\u0000\u0000"+
		"\u0000\u05ff\u0600\u0005\u0162\u0000\u0000\u0600\u0601\u0005\u01b8\u0000"+
		"\u0000\u0601\u0602\u0005\u01c6\u0000\u0000\u0602\u0141\u0001\u0000\u0000"+
		"\u0000\u0603\u0604\u0005\u0163\u0000\u0000\u0604\u0605\u0005\u01b8\u0000"+
		"\u0000\u0605\u0606\u0005\u01c6\u0000\u0000\u0606\u0143\u0001\u0000\u0000"+
		"\u0000\u0607\u0608\u0005\u0164\u0000\u0000\u0608\u0609\u0005\u01b8\u0000"+
		"\u0000\u0609\u060a\u0005\u01c6\u0000\u0000\u060a\u0145\u0001\u0000\u0000"+
		"\u0000\u060b\u060d\u0005\u01b3\u0000\u0000\u060c\u060e\u0003\u0148\u00a4"+
		"\u0000\u060d\u060c\u0001\u0000\u0000\u0000\u060e\u060f\u0001\u0000\u0000"+
		"\u0000\u060f\u060d\u0001\u0000\u0000\u0000\u060f\u0610\u0001\u0000\u0000"+
		"\u0000\u0610\u0147\u0001\u0000\u0000\u0000\u0611\u0612\u0005\u01c4\u0000"+
		"\u0000\u0612\u0613\u0005\u01b9\u0000\u0000\u0613\u0614\u0003\u014a\u00a5"+
		"\u0000\u0614\u0615\u0005\u01c8\u0000\u0000\u0615\u0149\u0001\u0000\u0000"+
		"\u0000\u0616\u0618\u0003\u014c\u00a6\u0000\u0617\u0616\u0001\u0000\u0000"+
		"\u0000\u0618\u0619\u0001\u0000\u0000\u0000\u0619\u0617\u0001\u0000\u0000"+
		"\u0000\u0619\u061a\u0001\u0000\u0000\u0000\u061a\u014b\u0001\u0000\u0000"+
		"\u0000\u061b\u0624\u0003\u0198\u00cc\u0000\u061c\u0624\u0003\u014e\u00a7"+
		"\u0000\u061d\u0624\u0003\u0150\u00a8\u0000\u061e\u0624\u0003\u0154\u00aa"+
		"\u0000\u061f\u0624\u0003\u0156\u00ab\u0000\u0620\u0624\u0003\u0158\u00ac"+
		"\u0000\u0621\u0624\u0003\u015a\u00ad\u0000\u0622\u0624\u0003\u015c\u00ae"+
		"\u0000\u0623\u061b\u0001\u0000\u0000\u0000\u0623\u061c\u0001\u0000\u0000"+
		"\u0000\u0623\u061d\u0001\u0000\u0000\u0000\u0623\u061e\u0001\u0000\u0000"+
		"\u0000\u0623\u061f\u0001\u0000\u0000\u0000\u0623\u0620\u0001\u0000\u0000"+
		"\u0000\u0623\u0621\u0001\u0000\u0000\u0000\u0623\u0622\u0001\u0000\u0000"+
		"\u0000\u0624\u014d\u0001\u0000\u0000\u0000\u0625\u0626\u0005\u0165\u0000"+
		"\u0000\u0626\u0627\u0005\u01b8\u0000\u0000\u0627\u0628\u0005\u01c5\u0000"+
		"\u0000\u0628\u014f\u0001\u0000\u0000\u0000\u0629\u062a\u0005\u0166\u0000"+
		"\u0000\u062a\u062b\u0005\u01b8\u0000\u0000\u062b\u062c\u0003\u0152\u00a9"+
		"\u0000\u062c\u0151\u0001\u0000\u0000\u0000\u062d\u062e\u0007\u0011\u0000"+
		"\u0000\u062e\u0153\u0001\u0000\u0000\u0000\u062f\u0630\u0005\u016c\u0000"+
		"\u0000\u0630\u0631\u0005\u01b8\u0000\u0000\u0631\u0632\u0005\u01c1\u0000"+
		"\u0000\u0632\u0155\u0001\u0000\u0000\u0000\u0633\u0634\u0005\u016d\u0000"+
		"\u0000\u0634\u0635\u0005\u01b8\u0000\u0000\u0635\u0636\u0005\u01c5\u0000"+
		"\u0000\u0636\u0157\u0001\u0000\u0000\u0000\u0637\u0638\u0005\u016e\u0000"+
		"\u0000\u0638\u0639\u0005\u01b8\u0000\u0000\u0639\u063a\u0005\u01bd\u0000"+
		"\u0000\u063a\u063f\u0003\u01d0\u00e8\u0000\u063b\u063c\u0005\u01ba\u0000"+
		"\u0000\u063c\u063e\u0003\u01d0\u00e8\u0000\u063d\u063b\u0001\u0000\u0000"+
		"\u0000\u063e\u0641\u0001\u0000\u0000\u0000\u063f\u063d\u0001\u0000\u0000"+
		"\u0000\u063f\u0640\u0001\u0000\u0000\u0000\u0640\u0642\u0001\u0000\u0000"+
		"\u0000\u0641\u063f\u0001\u0000\u0000\u0000\u0642\u0643\u0005\u01be\u0000"+
		"\u0000\u0643\u0159\u0001\u0000\u0000\u0000\u0644\u0645\u0005\u016f\u0000"+
		"\u0000\u0645\u0646\u0005\u01b8\u0000\u0000\u0646\u064f\u0005\u01bd\u0000"+
		"\u0000\u0647\u064c\u0005\u01c3\u0000\u0000\u0648\u0649\u0005\u01ba\u0000"+
		"\u0000\u0649\u064b\u0005\u01c3\u0000\u0000\u064a\u0648\u0001\u0000\u0000"+
		"\u0000\u064b\u064e\u0001\u0000\u0000\u0000\u064c\u064a\u0001\u0000\u0000"+
		"\u0000\u064c\u064d\u0001\u0000\u0000\u0000\u064d\u0650\u0001\u0000\u0000"+
		"\u0000\u064e\u064c\u0001\u0000\u0000\u0000\u064f\u0647\u0001\u0000\u0000"+
		"\u0000\u064f\u0650\u0001\u0000\u0000\u0000\u0650\u0651\u0001\u0000\u0000"+
		"\u0000\u0651\u0652\u0005\u01be\u0000\u0000\u0652\u015b\u0001\u0000\u0000"+
		"\u0000\u0653\u0654\u0005\u0170\u0000\u0000\u0654\u0655\u0005\u01b8\u0000"+
		"\u0000\u0655\u0656\u0005\u01c5\u0000\u0000\u0656\u015d\u0001\u0000\u0000"+
		"\u0000\u0657\u0659\u0005\u01b4\u0000\u0000\u0658\u065a\u0003\u0160\u00b0"+
		"\u0000\u0659\u0658\u0001\u0000\u0000\u0000\u065a\u065b\u0001\u0000\u0000"+
		"\u0000\u065b\u0659\u0001\u0000\u0000\u0000\u065b\u065c\u0001\u0000\u0000"+
		"\u0000\u065c\u015f\u0001\u0000\u0000\u0000\u065d\u065e\u0005\u01c4\u0000"+
		"\u0000\u065e\u065f\u0005\u01b9\u0000\u0000\u065f\u0660\u0003\u0162\u00b1"+
		"\u0000\u0660\u0661\u0005\u01c8\u0000\u0000\u0661\u0161\u0001\u0000\u0000"+
		"\u0000\u0662\u0664\u0003\u0164\u00b2\u0000\u0663\u0662\u0001\u0000\u0000"+
		"\u0000\u0664\u0665\u0001\u0000\u0000\u0000\u0665\u0663\u0001\u0000\u0000"+
		"\u0000\u0665\u0666\u0001\u0000\u0000\u0000\u0666\u0163\u0001\u0000\u0000"+
		"\u0000\u0667\u0674\u0003R)\u0000\u0668\u0674\u0003\u0166\u00b3\u0000\u0669"+
		"\u0674\u0003\u0198\u00cc\u0000\u066a\u0674\u0003\u016a\u00b5\u0000\u066b"+
		"\u0674\u0003\u016c\u00b6\u0000\u066c\u0674\u0003\u00b2Y\u0000\u066d\u0674"+
		"\u0003\u016e\u00b7\u0000\u066e\u0674\u0003\u0170\u00b8\u0000\u066f\u0674"+
		"\u0003\u0172\u00b9\u0000\u0670\u0674\u0003\u0174\u00ba\u0000\u0671\u0674"+
		"\u0003\u0176\u00bb\u0000\u0672\u0674\u0003\u0178\u00bc\u0000\u0673\u0667"+
		"\u0001\u0000\u0000\u0000\u0673\u0668\u0001\u0000\u0000\u0000\u0673\u0669"+
		"\u0001\u0000\u0000\u0000\u0673\u066a\u0001\u0000\u0000\u0000\u0673\u066b"+
		"\u0001\u0000\u0000\u0000\u0673\u066c\u0001\u0000\u0000\u0000\u0673\u066d"+
		"\u0001\u0000\u0000\u0000\u0673\u066e\u0001\u0000\u0000\u0000\u0673\u066f"+
		"\u0001\u0000\u0000\u0000\u0673\u0670\u0001\u0000\u0000\u0000\u0673\u0671"+
		"\u0001\u0000\u0000\u0000\u0673\u0672\u0001\u0000\u0000\u0000\u0674\u0165"+
		"\u0001\u0000\u0000\u0000\u0675\u0676\u0005\u0171\u0000\u0000\u0676\u0677"+
		"\u0005\u01b8\u0000\u0000\u0677\u0678\u0003\u0168\u00b4\u0000\u0678\u0167"+
		"\u0001\u0000\u0000\u0000\u0679\u067a\u0007\u0012\u0000\u0000\u067a\u0169"+
		"\u0001\u0000\u0000\u0000\u067b\u067c\u0005\u0182\u0000\u0000\u067c\u067d"+
		"\u0005\u01b8\u0000\u0000\u067d\u067e\u0005\u01c5\u0000\u0000\u067e\u016b"+
		"\u0001\u0000\u0000\u0000\u067f\u0680\u0005\u0183\u0000\u0000\u0680\u0681"+
		"\u0005\u01b8\u0000\u0000\u0681\u068a\u0005\u01bd\u0000\u0000\u0682\u0687"+
		"\u0005\u01c4\u0000\u0000\u0683\u0684\u0005\u01ba\u0000\u0000\u0684\u0686"+
		"\u0005\u01c4\u0000\u0000\u0685\u0683\u0001\u0000\u0000\u0000\u0686\u0689"+
		"\u0001\u0000\u0000\u0000\u0687\u0685\u0001\u0000\u0000\u0000\u0687\u0688"+
		"\u0001\u0000\u0000\u0000\u0688\u068b\u0001\u0000\u0000\u0000\u0689\u0687"+
		"\u0001\u0000\u0000\u0000\u068a\u0682\u0001\u0000\u0000\u0000\u068a\u068b"+
		"\u0001\u0000\u0000\u0000\u068b\u068c\u0001\u0000\u0000\u0000\u068c\u068d"+
		"\u0005\u01be\u0000\u0000\u068d\u016d\u0001\u0000\u0000\u0000\u068e\u068f"+
		"\u0005\u0184\u0000\u0000\u068f\u0690\u0005\u01b8\u0000\u0000\u0690\u0699"+
		"\u0005\u01bd\u0000\u0000\u0691\u0696\u0005\u01c4\u0000\u0000\u0692\u0693"+
		"\u0005\u01ba\u0000\u0000\u0693\u0695\u0005\u01c4\u0000\u0000\u0694\u0692"+
		"\u0001\u0000\u0000\u0000\u0695\u0698\u0001\u0000\u0000\u0000\u0696\u0694"+
		"\u0001\u0000\u0000\u0000\u0696\u0697\u0001\u0000\u0000\u0000\u0697\u069a"+
		"\u0001\u0000\u0000\u0000\u0698\u0696\u0001\u0000\u0000\u0000\u0699\u0691"+
		"\u0001\u0000\u0000\u0000\u0699\u069a\u0001\u0000\u0000\u0000\u069a\u069b"+
		"\u0001\u0000\u0000\u0000\u069b\u069c\u0005\u01be\u0000\u0000\u069c\u016f"+
		"\u0001\u0000\u0000\u0000\u069d\u069e\u0005\u0185\u0000\u0000\u069e\u069f"+
		"\u0005\u01b8\u0000\u0000\u069f\u06a0\u0005\u01c3\u0000\u0000\u06a0\u0171"+
		"\u0001\u0000\u0000\u0000\u06a1\u06a2\u0005\u0186\u0000\u0000\u06a2\u06a3"+
		"\u0005\u01b8\u0000\u0000\u06a3\u06a4\u0005\u01c3\u0000\u0000\u06a4\u0173"+
		"\u0001\u0000\u0000\u0000\u06a5\u06a6\u0005\u0187\u0000\u0000\u06a6\u06a7"+
		"\u0005\u01b8\u0000\u0000\u06a7\u06a8\u0005\u01c5\u0000\u0000\u06a8\u0175"+
		"\u0001\u0000\u0000\u0000\u06a9\u06aa\u0005\u0188\u0000\u0000\u06aa\u06ab"+
		"\u0005\u01b8\u0000\u0000\u06ab\u06ac\u0005\u01c1\u0000\u0000\u06ac\u0177"+
		"\u0001\u0000\u0000\u0000\u06ad\u06ae\u0005\u0189\u0000\u0000\u06ae\u06af"+
		"\u0005\u01b8\u0000\u0000\u06af\u06b0\u0005\u01c1\u0000\u0000\u06b0\u0179"+
		"\u0001\u0000\u0000\u0000\u06b1\u06b3\u0005\u01b7\u0000\u0000\u06b2\u06b4"+
		"\u0003\u017c\u00be\u0000\u06b3\u06b2\u0001\u0000\u0000\u0000\u06b4\u06b5"+
		"\u0001\u0000\u0000\u0000\u06b5\u06b3\u0001\u0000\u0000\u0000\u06b5\u06b6"+
		"\u0001\u0000\u0000\u0000\u06b6\u017b\u0001\u0000\u0000\u0000\u06b7\u06b8"+
		"\u0005\u01c4\u0000\u0000\u06b8\u06b9\u0005\u01b9\u0000\u0000\u06b9\u06ba"+
		"\u0003\u017e\u00bf\u0000\u06ba\u06bb\u0005\u01c8\u0000\u0000\u06bb\u017d"+
		"\u0001\u0000\u0000\u0000\u06bc\u06be\u0003\u0180\u00c0\u0000\u06bd\u06bc"+
		"\u0001\u0000\u0000\u0000\u06be\u06bf\u0001\u0000\u0000\u0000\u06bf\u06bd"+
		"\u0001\u0000\u0000\u0000\u06bf\u06c0\u0001\u0000\u0000\u0000\u06c0\u017f"+
		"\u0001\u0000\u0000\u0000\u06c1\u06ca\u0003\u0198\u00cc\u0000\u06c2\u06ca"+
		"\u0003\u0182\u00c1\u0000\u06c3\u06ca\u0003\u0184\u00c2\u0000\u06c4\u06ca"+
		"\u0003\u0188\u00c4\u0000\u06c5\u06ca\u0003\u018a\u00c5\u0000\u06c6\u06ca"+
		"\u0003\u018c\u00c6\u0000\u06c7\u06ca\u0003\u018e\u00c7\u0000\u06c8\u06ca"+
		"\u0003\u0190\u00c8\u0000\u06c9\u06c1\u0001\u0000\u0000\u0000\u06c9\u06c2"+
		"\u0001\u0000\u0000\u0000\u06c9\u06c3\u0001\u0000\u0000\u0000\u06c9\u06c4"+
		"\u0001\u0000\u0000\u0000\u06c9\u06c5\u0001\u0000\u0000\u0000\u06c9\u06c6"+
		"\u0001\u0000\u0000\u0000\u06c9\u06c7\u0001\u0000\u0000\u0000\u06c9\u06c8"+
		"\u0001\u0000\u0000\u0000\u06ca\u0181\u0001\u0000\u0000\u0000\u06cb\u06cc"+
		"\u0005\u018a\u0000\u0000\u06cc\u06cd\u0005\u01b8\u0000\u0000\u06cd\u06ce"+
		"\u0005\u01c3\u0000\u0000\u06ce\u0183\u0001\u0000\u0000\u0000\u06cf\u06d0"+
		"\u0005\u018b\u0000\u0000\u06d0\u06d1\u0005\u01b8\u0000\u0000\u06d1\u06d2"+
		"\u0005\u01bd\u0000\u0000\u06d2\u06d7\u0003\u0186\u00c3\u0000\u06d3\u06d4"+
		"\u0005\u01ba\u0000\u0000\u06d4\u06d6\u0003\u0186\u00c3\u0000\u06d5\u06d3"+
		"\u0001\u0000\u0000\u0000\u06d6\u06d9\u0001\u0000\u0000\u0000\u06d7\u06d5"+
		"\u0001\u0000\u0000\u0000\u06d7\u06d8\u0001\u0000\u0000\u0000\u06d8\u06da"+
		"\u0001\u0000\u0000\u0000\u06d9\u06d7\u0001\u0000\u0000\u0000\u06da\u06db"+
		"\u0005\u01be\u0000\u0000\u06db\u0185\u0001\u0000\u0000\u0000\u06dc\u06dd"+
		"\u0005\u01c3\u0000\u0000\u06dd\u0187\u0001\u0000\u0000\u0000\u06de\u06df"+
		"\u0005\u018c\u0000\u0000\u06df\u06e0\u0005\u01b8\u0000\u0000\u06e0\u06e9"+
		"\u0005\u01bd\u0000\u0000\u06e1\u06e6\u0005\u01c3\u0000\u0000\u06e2\u06e3"+
		"\u0005\u01ba\u0000\u0000\u06e3\u06e5\u0005\u01c3\u0000\u0000\u06e4\u06e2"+
		"\u0001\u0000\u0000\u0000\u06e5\u06e8\u0001\u0000\u0000\u0000\u06e6\u06e4"+
		"\u0001\u0000\u0000\u0000\u06e6\u06e7\u0001\u0000\u0000\u0000\u06e7\u06ea"+
		"\u0001\u0000\u0000\u0000\u06e8\u06e6\u0001\u0000\u0000\u0000\u06e9\u06e1"+
		"\u0001\u0000\u0000\u0000\u06e9\u06ea\u0001\u0000\u0000\u0000\u06ea\u06eb"+
		"\u0001\u0000\u0000\u0000\u06eb\u06ec\u0005\u01be\u0000\u0000\u06ec\u0189"+
		"\u0001\u0000\u0000\u0000\u06ed\u06ee\u0005\u018d\u0000\u0000\u06ee\u06ef"+
		"\u0005\u01b8\u0000\u0000\u06ef\u06f8\u0005\u01bd\u0000\u0000\u06f0\u06f5"+
		"\u0005\u01c3\u0000\u0000\u06f1\u06f2\u0005\u01ba\u0000\u0000\u06f2\u06f4"+
		"\u0005\u01c3\u0000\u0000\u06f3\u06f1\u0001\u0000\u0000\u0000\u06f4\u06f7"+
		"\u0001\u0000\u0000\u0000\u06f5\u06f3\u0001\u0000\u0000\u0000\u06f5\u06f6"+
		"\u0001\u0000\u0000\u0000\u06f6\u06f9\u0001\u0000\u0000\u0000\u06f7\u06f5"+
		"\u0001\u0000\u0000\u0000\u06f8\u06f0\u0001\u0000\u0000\u0000\u06f8\u06f9"+
		"\u0001\u0000\u0000\u0000\u06f9\u06fa\u0001\u0000\u0000\u0000\u06fa\u06fb"+
		"\u0005\u01be\u0000\u0000\u06fb\u018b\u0001\u0000\u0000\u0000\u06fc\u06fd"+
		"\u0005\u018e\u0000\u0000\u06fd\u06fe\u0005\u01b8\u0000\u0000\u06fe\u0707"+
		"\u0005\u01bd\u0000\u0000\u06ff\u0704\u0005\u01c3\u0000\u0000\u0700\u0701"+
		"\u0005\u01ba\u0000\u0000\u0701\u0703\u0005\u01c3\u0000\u0000\u0702\u0700"+
		"\u0001\u0000\u0000\u0000\u0703\u0706\u0001\u0000\u0000\u0000\u0704\u0702"+
		"\u0001\u0000\u0000\u0000\u0704\u0705\u0001\u0000\u0000\u0000\u0705\u0708"+
		"\u0001\u0000\u0000\u0000\u0706\u0704\u0001\u0000\u0000\u0000\u0707\u06ff"+
		"\u0001\u0000\u0000\u0000\u0707\u0708\u0001\u0000\u0000\u0000\u0708\u0709"+
		"\u0001\u0000\u0000\u0000\u0709\u070a\u0005\u01be\u0000\u0000\u070a\u018d"+
		"\u0001\u0000\u0000\u0000\u070b\u070c\u0005\u018f\u0000\u0000\u070c\u070d"+
		"\u0005\u01b8\u0000\u0000\u070d\u0716\u0005\u01bd\u0000\u0000\u070e\u0713"+
		"\u0005\u01c3\u0000\u0000\u070f\u0710\u0005\u01ba\u0000\u0000\u0710\u0712"+
		"\u0005\u01c3\u0000\u0000\u0711\u070f\u0001\u0000\u0000\u0000\u0712\u0715"+
		"\u0001\u0000\u0000\u0000\u0713\u0711\u0001\u0000\u0000\u0000\u0713\u0714"+
		"\u0001\u0000\u0000\u0000\u0714\u0717\u0001\u0000\u0000\u0000\u0715\u0713"+
		"\u0001\u0000\u0000\u0000\u0716\u070e\u0001\u0000\u0000\u0000\u0716\u0717"+
		"\u0001\u0000\u0000\u0000\u0717\u0718\u0001\u0000\u0000\u0000\u0718\u0719"+
		"\u0005\u01be\u0000\u0000\u0719\u018f\u0001\u0000\u0000\u0000\u071a\u071b"+
		"\u0005\u0190\u0000\u0000\u071b\u071c\u0005\u01b8\u0000\u0000\u071c\u0725"+
		"\u0005\u01bd\u0000\u0000\u071d\u0722\u0005\u01c4\u0000\u0000\u071e\u071f"+
		"\u0005\u01ba\u0000\u0000\u071f\u0721\u0005\u01c4\u0000\u0000\u0720\u071e"+
		"\u0001\u0000\u0000\u0000\u0721\u0724\u0001\u0000\u0000\u0000\u0722\u0720"+
		"\u0001\u0000\u0000\u0000\u0722\u0723\u0001\u0000\u0000\u0000\u0723\u0726"+
		"\u0001\u0000\u0000\u0000\u0724\u0722\u0001\u0000\u0000\u0000\u0725\u071d"+
		"\u0001\u0000\u0000\u0000\u0725\u0726\u0001\u0000\u0000\u0000\u0726\u0727"+
		"\u0001\u0000\u0000\u0000\u0727\u0728\u0005\u01be\u0000\u0000\u0728\u0191"+
		"\u0001\u0000\u0000\u0000\u0729\u072b\u0005\u01ad\u0000\u0000\u072a\u072c"+
		"\u0003\u0194\u00ca\u0000\u072b\u072a\u0001\u0000\u0000\u0000\u072c\u072d"+
		"\u0001\u0000\u0000\u0000\u072d\u072b\u0001\u0000\u0000\u0000\u072d\u072e"+
		"\u0001\u0000\u0000\u0000\u072e\u0193\u0001\u0000\u0000\u0000\u072f\u0730"+
		"\u0005\u01c4\u0000\u0000\u0730\u0731\u0005\u01b9\u0000\u0000\u0731\u0732"+
		"\u0003\u0196\u00cb\u0000\u0732\u0733\u0005\u01c8\u0000\u0000\u0733\u0195"+
		"\u0001\u0000\u0000\u0000\u0734\u0735\u0003\u0198\u00cc\u0000\u0735\u0736"+
		"\u0003\u019a\u00cd\u0000\u0736\u0197\u0001\u0000\u0000\u0000\u0737\u0738"+
		"\u0005\u0191\u0000\u0000\u0738\u0739\u0005\u01b8\u0000\u0000\u0739\u073a"+
		"\u0005\u01bd\u0000\u0000\u073a\u073f\u0003\u01d0\u00e8\u0000\u073b\u073c"+
		"\u0005\u01ba\u0000\u0000\u073c\u073e\u0003\u01d0\u00e8\u0000\u073d\u073b"+
		"\u0001\u0000\u0000\u0000\u073e\u0741\u0001\u0000\u0000\u0000\u073f\u073d"+
		"\u0001\u0000\u0000\u0000\u073f\u0740\u0001\u0000\u0000\u0000\u0740\u0742"+
		"\u0001\u0000\u0000\u0000\u0741\u073f\u0001\u0000\u0000\u0000\u0742\u0743"+
		"\u0005\u01be\u0000\u0000\u0743\u0199\u0001\u0000\u0000\u0000\u0744\u0745"+
		"\u0005\u0192\u0000\u0000\u0745\u0746\u0005\u01b8\u0000\u0000\u0746\u0747"+
		"\u0005\u01bd\u0000\u0000\u0747\u074c\u0003\u019c\u00ce\u0000\u0748\u0749"+
		"\u0005\u01ba\u0000\u0000\u0749\u074b\u0003\u019c\u00ce\u0000\u074a\u0748"+
		"\u0001\u0000\u0000\u0000\u074b\u074e\u0001\u0000\u0000\u0000\u074c\u074a"+
		"\u0001\u0000\u0000\u0000\u074c\u074d\u0001\u0000\u0000\u0000\u074d\u074f"+
		"\u0001\u0000\u0000\u0000\u074e\u074c\u0001\u0000\u0000\u0000\u074f\u0750"+
		"\u0005\u01be\u0000\u0000\u0750\u019b\u0001\u0000\u0000\u0000\u0751\u0752"+
		"\u0005\u01c3\u0000\u0000\u0752\u019d\u0001\u0000\u0000\u0000\u0753\u0755"+
		"\u0005\u01b5\u0000\u0000\u0754\u0756\u0003\u01a0\u00d0\u0000\u0755\u0754"+
		"\u0001\u0000\u0000\u0000\u0756\u0757\u0001\u0000\u0000\u0000\u0757\u0755"+
		"\u0001\u0000\u0000\u0000\u0757\u0758\u0001\u0000\u0000\u0000\u0758\u019f"+
		"\u0001\u0000\u0000\u0000\u0759\u075a\u0005\u01c4\u0000\u0000\u075a\u075b"+
		"\u0005\u01b9\u0000\u0000\u075b\u075c\u0003\u01a2\u00d1\u0000\u075c\u075d"+
		"\u0005\u01c8\u0000\u0000\u075d\u01a1\u0001\u0000\u0000\u0000\u075e\u0760"+
		"\u0003\u01a4\u00d2\u0000\u075f\u075e\u0001\u0000\u0000\u0000\u0760\u0761"+
		"\u0001\u0000\u0000\u0000\u0761\u075f\u0001\u0000\u0000\u0000\u0761\u0762"+
		"\u0001\u0000\u0000\u0000\u0762\u01a3\u0001\u0000\u0000\u0000\u0763\u076c"+
		"\u0003R)\u0000\u0764\u076c\u0003T*\u0000\u0765\u076c\u0003\u01a6\u00d3"+
		"\u0000\u0766\u076c\u0003\u01a8\u00d4\u0000\u0767\u076c\u0003\u01aa\u00d5"+
		"\u0000\u0768\u076c\u0003\u01ae\u00d7\u0000\u0769\u076c\u0003d2\u0000\u076a"+
		"\u076c\u0003\u01b0\u00d8\u0000\u076b\u0763\u0001\u0000\u0000\u0000\u076b"+
		"\u0764\u0001\u0000\u0000\u0000\u076b\u0765\u0001\u0000\u0000\u0000\u076b"+
		"\u0766\u0001\u0000\u0000\u0000\u076b\u0767\u0001\u0000\u0000\u0000\u076b"+
		"\u0768\u0001\u0000\u0000\u0000\u076b\u0769\u0001\u0000\u0000\u0000\u076b"+
		"\u076a\u0001\u0000\u0000\u0000\u076c\u01a5\u0001\u0000\u0000\u0000\u076d"+
		"\u076e\u0005\u0193\u0000\u0000\u076e\u076f\u0005\u01b8\u0000\u0000\u076f"+
		"\u0770\u0005\u01bd\u0000\u0000\u0770\u0775\u0003\u01d0\u00e8\u0000\u0771"+
		"\u0772\u0005\u01ba\u0000\u0000\u0772\u0774\u0003\u01d0\u00e8\u0000\u0773"+
		"\u0771\u0001\u0000\u0000\u0000\u0774\u0777\u0001\u0000\u0000\u0000\u0775"+
		"\u0773\u0001\u0000\u0000\u0000\u0775\u0776\u0001\u0000\u0000\u0000\u0776"+
		"\u0778\u0001\u0000\u0000\u0000\u0777\u0775\u0001\u0000\u0000\u0000\u0778"+
		"\u0779\u0005\u01be\u0000\u0000\u0779\u01a7\u0001\u0000\u0000\u0000\u077a"+
		"\u077b\u0005\u0194\u0000\u0000\u077b\u077c\u0005\u01b8\u0000\u0000\u077c"+
		"\u077d\u0005\u01c4\u0000\u0000\u077d\u01a9\u0001\u0000\u0000\u0000\u077e"+
		"\u077f\u0005\u0195\u0000\u0000\u077f\u0780\u0005\u01b8\u0000\u0000\u0780"+
		"\u0781\u0005\u01bd\u0000\u0000\u0781\u0786\u0003\u01ac\u00d6\u0000\u0782"+
		"\u0783\u0005\u01ba\u0000\u0000\u0783\u0785\u0003\u01ac\u00d6\u0000\u0784"+
		"\u0782\u0001\u0000\u0000\u0000\u0785\u0788\u0001\u0000\u0000\u0000\u0786"+
		"\u0784\u0001\u0000\u0000\u0000\u0786\u0787\u0001\u0000\u0000\u0000\u0787"+
		"\u0789\u0001\u0000\u0000\u0000\u0788\u0786\u0001\u0000\u0000\u0000\u0789"+
		"\u078a\u0005\u01be\u0000\u0000\u078a\u01ab\u0001\u0000\u0000\u0000\u078b"+
		"\u078c\u0005\u01c4\u0000\u0000\u078c\u078d\u0005\u01b9\u0000\u0000\u078d"+
		"\u078e\u0005\u01c3\u0000\u0000\u078e\u01ad\u0001\u0000\u0000\u0000\u078f"+
		"\u0790\u0005\u0196\u0000\u0000\u0790\u0791\u0005\u01b8\u0000\u0000\u0791"+
		"\u079a\u0005\u01bd\u0000\u0000\u0792\u0797\u0005\u01c3\u0000\u0000\u0793"+
		"\u0794\u0005\u01ba\u0000\u0000\u0794\u0796\u0005\u01c3\u0000\u0000\u0795"+
		"\u0793\u0001\u0000\u0000\u0000\u0796\u0799\u0001\u0000\u0000\u0000\u0797"+
		"\u0795\u0001\u0000\u0000\u0000\u0797\u0798\u0001\u0000\u0000\u0000\u0798"+
		"\u079b\u0001\u0000\u0000\u0000\u0799\u0797\u0001\u0000\u0000\u0000\u079a"+
		"\u0792\u0001\u0000\u0000\u0000\u079a\u079b\u0001\u0000\u0000\u0000\u079b"+
		"\u079c\u0001\u0000\u0000\u0000\u079c\u079d\u0005\u01be\u0000\u0000\u079d"+
		"\u01af\u0001\u0000\u0000\u0000\u079e\u079f\u0005\u0197\u0000\u0000\u079f"+
		"\u07a0\u0005\u01b8\u0000\u0000\u07a0\u07a1\u0005\u01c5\u0000\u0000\u07a1"+
		"\u01b1\u0001\u0000\u0000\u0000\u07a2\u07a4\u0005\u01b6\u0000\u0000\u07a3"+
		"\u07a5\u0003\u01b4\u00da\u0000\u07a4\u07a3\u0001\u0000\u0000\u0000\u07a5"+
		"\u07a6\u0001\u0000\u0000\u0000\u07a6\u07a4\u0001\u0000\u0000\u0000\u07a6"+
		"\u07a7\u0001\u0000\u0000\u0000\u07a7\u01b3\u0001\u0000\u0000\u0000\u07a8"+
		"\u07a9\u0005\u01c4\u0000\u0000\u07a9\u07aa\u0005\u01b9\u0000\u0000\u07aa"+
		"\u07ab\u0003\u01b6\u00db\u0000\u07ab\u07ac\u0005\u01c8\u0000\u0000\u07ac"+
		"\u01b5\u0001\u0000\u0000\u0000\u07ad\u07af\u0003\u01b8\u00dc\u0000\u07ae"+
		"\u07ad\u0001\u0000\u0000\u0000\u07af\u07b0\u0001\u0000\u0000\u0000\u07b0"+
		"\u07ae\u0001\u0000\u0000\u0000\u07b0\u07b1\u0001\u0000\u0000\u0000\u07b1"+
		"\u01b7\u0001\u0000\u0000\u0000\u07b2\u07bf\u0003R)\u0000\u07b3\u07bf\u0003"+
		"T*\u0000\u07b4\u07bf\u0003\u0198\u00cc\u0000\u07b5\u07bf\u0003\u01ba\u00dd"+
		"\u0000\u07b6\u07bf\u0003\u01c2\u00e1\u0000\u07b7\u07bf\u0003\u01c4\u00e2"+
		"\u0000\u07b8\u07bf\u0003\u01c6\u00e3\u0000\u07b9\u07bf\u0003\u01c8\u00e4"+
		"\u0000\u07ba\u07bf\u0003\u01ca\u00e5\u0000\u07bb\u07bf\u0003^/\u0000\u07bc"+
		"\u07bf\u0003\u01cc\u00e6\u0000\u07bd\u07bf\u0003\u01ce\u00e7\u0000\u07be"+
		"\u07b2\u0001\u0000\u0000\u0000\u07be\u07b3\u0001\u0000\u0000\u0000\u07be"+
		"\u07b4\u0001\u0000\u0000\u0000\u07be\u07b5\u0001\u0000\u0000\u0000\u07be"+
		"\u07b6\u0001\u0000\u0000\u0000\u07be\u07b7\u0001\u0000\u0000\u0000\u07be"+
		"\u07b8\u0001\u0000\u0000\u0000\u07be\u07b9\u0001\u0000\u0000\u0000\u07be"+
		"\u07ba\u0001\u0000\u0000\u0000\u07be\u07bb\u0001\u0000\u0000\u0000\u07be"+
		"\u07bc\u0001\u0000\u0000\u0000\u07be\u07bd\u0001\u0000\u0000\u0000\u07bf"+
		"\u01b9\u0001\u0000\u0000\u0000\u07c0\u07c1\u0005\u0198\u0000\u0000\u07c1"+
		"\u07c2\u0005\u01b8\u0000\u0000\u07c2\u07c3\u0005\u01bd\u0000\u0000\u07c3"+
		"\u07c8\u0003\u01bc\u00de\u0000\u07c4\u07c5\u0005\u01ba\u0000\u0000\u07c5"+
		"\u07c7\u0003\u01bc\u00de\u0000\u07c6\u07c4\u0001\u0000\u0000\u0000\u07c7"+
		"\u07ca\u0001\u0000\u0000\u0000\u07c8\u07c6\u0001\u0000\u0000\u0000\u07c8"+
		"\u07c9\u0001\u0000\u0000\u0000\u07c9\u07cb\u0001\u0000\u0000\u0000\u07ca"+
		"\u07c8\u0001\u0000\u0000\u0000\u07cb\u07cc\u0005\u01be\u0000\u0000\u07cc"+
		"\u01bb\u0001\u0000\u0000\u0000\u07cd\u07ce\u0005\u01bd\u0000\u0000\u07ce"+
		"\u07d1\u0003\u01d0\u00e8\u0000\u07cf\u07d0\u0005\u01ba\u0000\u0000\u07d0"+
		"\u07d2\u0003\u01d0\u00e8\u0000\u07d1\u07cf\u0001\u0000\u0000\u0000\u07d2"+
		"\u07d3\u0001\u0000\u0000\u0000\u07d3\u07d1\u0001\u0000\u0000\u0000\u07d3"+
		"\u07d4\u0001\u0000\u0000\u0000\u07d4\u07d5\u0001\u0000\u0000\u0000\u07d5"+
		"\u07d7\u0005\u01be\u0000\u0000\u07d6\u07d8\u0003\u01be\u00df\u0000\u07d7"+
		"\u07d6\u0001\u0000\u0000\u0000\u07d7\u07d8\u0001\u0000\u0000\u0000\u07d8"+
		"\u01bd\u0001\u0000\u0000\u0000\u07d9\u07da\u0005\u01b9\u0000\u0000\u07da"+
		"\u07db\u0005\u01bd\u0000\u0000\u07db\u07e0\u0003\u01c0\u00e0\u0000\u07dc"+
		"\u07dd\u0005\u01ba\u0000\u0000\u07dd\u07df\u0003\u01c0\u00e0\u0000\u07de"+
		"\u07dc\u0001\u0000\u0000\u0000\u07df\u07e2\u0001\u0000\u0000\u0000\u07e0"+
		"\u07de\u0001\u0000\u0000\u0000\u07e0\u07e1\u0001\u0000\u0000\u0000\u07e1"+
		"\u07e3\u0001\u0000\u0000\u0000\u07e2\u07e0\u0001\u0000\u0000\u0000\u07e3"+
		"\u07e4\u0005\u01be\u0000\u0000\u07e4\u01bf\u0001\u0000\u0000\u0000\u07e5"+
		"\u07e6\u0005\u0199\u0000\u0000\u07e6\u07e7\u0005\u01b8\u0000\u0000\u07e7"+
		"\u0800\u0005\u01c3\u0000\u0000\u07e8\u07e9\u0005\u019a\u0000\u0000\u07e9"+
		"\u07ea\u0005\u01b8\u0000\u0000\u07ea\u0800\u0005\u01c3\u0000\u0000\u07eb"+
		"\u07ec\u0005\u019b\u0000\u0000\u07ec\u07ed\u0005\u01b8\u0000\u0000\u07ed"+
		"\u0800\u0005\u01c1\u0000\u0000\u07ee\u07ef\u0005\u019c\u0000\u0000\u07ef"+
		"\u07f0\u0005\u01b8\u0000\u0000\u07f0\u0800\u0005\u01c4\u0000\u0000\u07f1"+
		"\u07f2\u0005\u019d\u0000\u0000\u07f2\u07f3\u0005\u01b8\u0000\u0000\u07f3"+
		"\u07fc\u0005\u01bd\u0000\u0000\u07f4\u07f9\u0005\u01c3\u0000\u0000\u07f5"+
		"\u07f6\u0005\u01ba\u0000\u0000\u07f6\u07f8\u0005\u01c3\u0000\u0000\u07f7"+
		"\u07f5\u0001\u0000\u0000\u0000\u07f8\u07fb\u0001\u0000\u0000\u0000\u07f9"+
		"\u07f7\u0001\u0000\u0000\u0000\u07f9\u07fa\u0001\u0000\u0000\u0000\u07fa"+
		"\u07fd\u0001\u0000\u0000\u0000\u07fb\u07f9\u0001\u0000\u0000\u0000\u07fc"+
		"\u07f4\u0001\u0000\u0000\u0000\u07fc\u07fd\u0001\u0000\u0000\u0000\u07fd"+
		"\u07fe\u0001\u0000\u0000\u0000\u07fe\u0800\u0005\u01be\u0000\u0000\u07ff"+
		"\u07e5\u0001\u0000\u0000\u0000\u07ff\u07e8\u0001\u0000\u0000\u0000\u07ff"+
		"\u07eb\u0001\u0000\u0000\u0000\u07ff\u07ee\u0001\u0000\u0000\u0000\u07ff"+
		"\u07f1\u0001\u0000\u0000\u0000\u0800\u01c1\u0001\u0000\u0000\u0000\u0801"+
		"\u0802\u0005\u019e\u0000\u0000\u0802\u0803\u0005\u01b8\u0000\u0000\u0803"+
		"\u080c\u0005\u01bd\u0000\u0000\u0804\u0809\u0005\u01c4\u0000\u0000\u0805"+
		"\u0806\u0005\u01ba\u0000\u0000\u0806\u0808\u0005\u01c4\u0000\u0000\u0807"+
		"\u0805\u0001\u0000\u0000\u0000\u0808\u080b\u0001\u0000\u0000\u0000\u0809"+
		"\u0807\u0001\u0000\u0000\u0000\u0809\u080a\u0001\u0000\u0000\u0000\u080a"+
		"\u080d\u0001\u0000\u0000\u0000\u080b\u0809\u0001\u0000\u0000\u0000\u080c"+
		"\u0804\u0001\u0000\u0000\u0000\u080c\u080d\u0001\u0000\u0000\u0000\u080d"+
		"\u080e\u0001\u0000\u0000\u0000\u080e\u080f\u0005\u01be\u0000\u0000\u080f"+
		"\u01c3\u0001\u0000\u0000\u0000\u0810\u0811\u0005\u019f\u0000\u0000\u0811"+
		"\u0812\u0005\u01b8\u0000\u0000\u0812\u0813\u0005\u01c4\u0000\u0000\u0813"+
		"\u01c5\u0001\u0000\u0000\u0000\u0814\u0815\u0005\u01a0\u0000\u0000\u0815"+
		"\u0816\u0005\u01b8\u0000\u0000\u0816\u081f\u0005\u01bd\u0000\u0000\u0817"+
		"\u081c\u0005\u01c4\u0000\u0000\u0818\u0819\u0005\u01ba\u0000\u0000\u0819"+
		"\u081b\u0005\u01c4\u0000\u0000\u081a\u0818\u0001\u0000\u0000\u0000\u081b"+
		"\u081e\u0001\u0000\u0000\u0000\u081c\u081a\u0001\u0000\u0000\u0000\u081c"+
		"\u081d\u0001\u0000\u0000\u0000\u081d\u0820\u0001\u0000\u0000\u0000\u081e"+
		"\u081c\u0001\u0000\u0000\u0000\u081f\u0817\u0001\u0000\u0000\u0000\u081f"+
		"\u0820\u0001\u0000\u0000\u0000\u0820\u0821\u0001\u0000\u0000\u0000\u0821"+
		"\u0822\u0005\u01be\u0000\u0000\u0822\u01c7\u0001\u0000\u0000\u0000\u0823"+
		"\u0824\u0005\u01a1\u0000\u0000\u0824\u0825\u0005\u01b8\u0000\u0000\u0825"+
		"\u0826\u0005\u01c4\u0000\u0000\u0826\u01c9\u0001\u0000\u0000\u0000\u0827"+
		"\u0828\u0005\u01a2\u0000\u0000\u0828\u0829\u0005\u01b8\u0000\u0000\u0829"+
		"\u082a\u0005\u01c3\u0000\u0000\u082a\u01cb\u0001\u0000\u0000\u0000\u082b"+
		"\u082c\u0005\u01a3\u0000\u0000\u082c\u082d\u0005\u01b8\u0000\u0000\u082d"+
		"\u082e\u0005\u01c3\u0000\u0000\u082e\u01cd\u0001\u0000\u0000\u0000\u082f"+
		"\u0830\u0005\u01a4\u0000\u0000\u0830\u0831\u0005\u01b8\u0000\u0000\u0831"+
		"\u083a\u0005\u01bd\u0000\u0000\u0832\u0837\u0005\u01c3\u0000\u0000\u0833"+
		"\u0834\u0005\u01ba\u0000\u0000\u0834\u0836\u0005\u01c3\u0000\u0000\u0835"+
		"\u0833\u0001\u0000\u0000\u0000\u0836\u0839\u0001\u0000\u0000\u0000\u0837"+
		"\u0835\u0001\u0000\u0000\u0000\u0837\u0838\u0001\u0000\u0000\u0000\u0838"+
		"\u083b\u0001\u0000\u0000\u0000\u0839\u0837\u0001\u0000\u0000\u0000\u083a"+
		"\u0832\u0001\u0000\u0000\u0000\u083a\u083b\u0001\u0000\u0000\u0000\u083b"+
		"\u083c\u0001\u0000\u0000\u0000\u083c\u083d\u0005\u01be\u0000\u0000\u083d"+
		"\u01cf\u0001\u0000\u0000\u0000\u083e\u083f\u0005\u01c5\u0000\u0000\u083f"+
		"\u0840\u0005\u01ba\u0000\u0000\u0840\u0847\u0005\u01c5\u0000\u0000\u0841"+
		"\u0842\u0005\u01c5\u0000\u0000\u0842\u0843\u0005\u01ba\u0000\u0000\u0843"+
		"\u0844\u0005\u01c5\u0000\u0000\u0844\u0845\u0005\u01ba\u0000\u0000\u0845"+
		"\u0847\u0005\u01c5\u0000\u0000\u0846\u083e\u0001\u0000\u0000\u0000\u0846"+
		"\u0841\u0001\u0000\u0000\u0000\u0847\u01d1\u0001\u0000\u0000\u0000\u0848"+
		"\u0849\u0005\u0199\u0000\u0000\u0849\u084a\u0005\u01b8\u0000\u0000\u084a"+
		"\u084b\u0005\u01c4\u0000\u0000\u084b\u01d3\u0001\u0000\u0000\u0000\u0097"+
		"\u01d8\u01db\u01de\u01e1\u01e4\u01e7\u01ea\u01ed\u01f0\u01f3\u01f6\u01f9"+
		"\u01fc\u01ff\u0202\u0205\u020d\u0215\u0243\u0248\u024e\u0256\u0260\u0273"+
		"\u0283\u02a6\u02a9\u02bb\u02be\u02ca\u02cd\u02d9\u02dc\u02e4\u02ef\u02ff"+
		"\u0315\u0318\u0324\u0327\u0333\u0336\u034e\u0351\u035d\u0360\u0370\u037a"+
		"\u0384\u0394\u03a3\u03b8\u03bb\u03c3\u03cf\u03df\u03f6\u0400\u0410\u0432"+
		"\u0435\u0441\u0444\u0458\u045b\u0467\u046a\u0472\u047c\u0489\u0499\u04bc"+
		"\u04bf\u04c7\u04d1\u04de\u0506\u0509\u0519\u0523\u0530\u0546\u0549\u0561"+
		"\u0572\u0583\u0586\u0592\u059c\u05a5\u05c1\u05c4\u05d0\u05d3\u05db\u05e5"+
		"\u05ef\u060f\u0619\u0623\u063f\u064c\u064f\u065b\u0665\u0673\u0687\u068a"+
		"\u0696\u0699\u06b5\u06bf\u06c9\u06d7\u06e6\u06e9\u06f5\u06f8\u0704\u0707"+
		"\u0713\u0716\u0722\u0725\u072d\u073f\u074c\u0757\u0761\u076b\u0775\u0786"+
		"\u0797\u079a\u07a6\u07b0\u07be\u07c8\u07d3\u07d7\u07e0\u07f9\u07fc\u07ff"+
		"\u0809\u080c\u081c\u081f\u0837\u083a\u0846";
	public static final ATN _ATN =
		new ATNDeserializer().deserialize(_serializedATN.toCharArray());
	static {
		_decisionToDFA = new DFA[_ATN.getNumberOfDecisions()];
		for (int i = 0; i < _ATN.getNumberOfDecisions(); i++) {
			_decisionToDFA[i] = new DFA(_ATN.getDecisionState(i), i);
		}
	}
}