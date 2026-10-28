// Generated from TTRPGMap.g4 by ANTLR 4.13.1
package ai.elthoria.grammar;
import org.antlr.v4.runtime.atn.*;
import org.antlr.v4.runtime.dfa.DFA;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.*;
import java.util.List;

@SuppressWarnings({"all", "warnings", "unchecked", "unused", "cast", "CheckReturnValue"})
public class TTRPGMapParser extends Parser {
	static { RuntimeMetaData.checkVersion("4.13.1", RuntimeMetaData.VERSION); }

	protected static final DFA[] _decisionToDFA;
	protected static final PredictionContextCache _sharedContextCache =
		new PredictionContextCache();
	public static final int
		HEADER_SECTION=1, GRID_DEF_SECTION=2, GRID_SECTION=3, PARTY_SECTION=4, 
		ENTITY_STATS_SECTION=5, ENTITIES_SECTION=6, ENCOUNTERS_SECTION=7, TRAPS_SECTION=8, 
		PUZZLES_SECTION=9, LOOT_SECTION=10, NPCS_SECTION=11, OBSTACLES_SECTION=12, 
		ROOMS_SECTION=13, PASSAGES_SECTION=14, MARKERS_SECTION=15, TERRAIN_TYPES_SECTION=16, 
		TERRAIN_MAP_SECTION=17, BIOME_SECTION=18, ROOM_TEMPLATES_SECTION=19, RESOURCE_NODES_SECTION=20, 
		MAGICAL_FEATURES_SECTION=21, NATURAL_FEATURES_SECTION=22, META_STATUS_SECTION=23, 
		QUESTS_SECTION=24, QUEST_OBJECTIVES_SECTION=25, STORY_SECTION=26, STORY_ELEMENTS_SECTION=27, 
		LEGENDS_SECTION=28, SIZE_LITERAL=29, LEVEL_LITERAL=30, POSITION_LITERAL=31, 
		REST_STATUS_LITERAL=32, DIFFICULTY_LITERAL=33, CR_LITERAL=34, HP_LITERAL=35, 
		AC_LITERAL=36, TYPE_LITERAL=37, ALIGNMENT_LITERAL=38, WALKABLE_LITERAL=39, 
		TRANSPARENT_LITERAL=40, ABILITIES_LITERAL=41, SAVES_LITERAL=42, SPEED_LITERAL=43, 
		HD_LITERAL=44, SKILLS_LITERAL=45, SENSES_LITERAL=46, LANGUAGES_LITERAL=47, 
		IMMUNE_LITERAL=48, RESIST_LITERAL=49, VULNERABLE_LITERAL=50, TRAITS_LITERAL=51, 
		ACTIONS_LITERAL=52, REACTIONS_LITERAL=53, LEGENDARY_LITERAL=54, BONUSES_LITERAL=55, 
		INIT_LITERAL=56, STAT_LITERAL=57, NPC_LITERAL=58, NAME_LITERAL=59, MAX_HP_LITERAL=60, 
		STATUS_LITERAL=61, FACTION_LITERAL=62, ATTITUDE_LITERAL=63, ENTITIES_LITERAL=64, 
		TRIGGER_LITERAL=65, XP_OVERRIDE_LITERAL=66, TREASURE_LITERAL=67, EFFECT=68, 
		COLOR=69, MOVEMENT_COST=70, LIQUID=71, CATEGORY=72, EASY=73, MEDIUM=74, 
		HARD=75, DEADLY=76, FRESH=77, SHORT_REST=78, LONG_REST=79, EXHAUSTED=80, 
		TINY=81, SMALL=82, LARGE=83, HUGE=84, GARGANTUAN=85, HUMANOID=86, BEAST=87, 
		UNDEAD=88, DRAGON=89, ELEMENTAL=90, CONSTRUCT=91, ABERRATION=92, MONSTROSITY=93, 
		FEY=94, FIEND=95, CELESTIAL=96, PLANT=97, OOZE=98, GIANT=99, LG=100, NG=101, 
		CG=102, LN=103, N=104, CN=105, LE=106, NE=107, CE=108, ANY=109, STR=110, 
		DEX=111, CON=112, INT=113, WIS=114, CHA=115, FORT=116, REF=117, WILL=118, 
		FT=119, FLY=120, SWIM=121, BURROW=122, CLIMB=123, SLASHING=124, PIERCING=125, 
		BLUDGEONING=126, FIRE=127, COLD=128, LIGHTNING=129, THUNDER=130, POISON=131, 
		ACID=132, PSYCHIC=133, NECROTIC=134, RADIANT=135, FORCE=136, ATTACK=137, 
		DAMAGE=138, INITIATIVE=139, NATURAL_ARMOR=140, HEALTHY=141, WOUNDED=142, 
		BLOODIED=143, UNCONSCIOUS=144, DEAD=145, HOSTILE=146, UNFRIENDLY=147, 
		NEUTRAL=148, FRIENDLY=149, HELPFUL=150, PROXIMITY=151, TIME=152, EVENT=153, 
		ALWAYS=154, COLON=155, COMMA=156, EQUALS=157, LBRACK=158, RBRACK=159, 
		PLUS=160, MINUS=161, D=162, NUM=163, NUMBER=164, FRACTION=165, BOOL=166, 
		CHAR=167, STRING=168, TERRAINID=169, TEMPLATEID=170, ID=171, NEWLINE=172, 
		WS=173, TEXT=174;
	public static final int
		RULE_dungeon = 0, RULE_section = 1, RULE_header = 2, RULE_headerLine = 3, 
		RULE_gridDef = 4, RULE_gridDefLine = 5, RULE_grid = 6, RULE_gridLine = 7, 
		RULE_party = 8, RULE_partyLine = 9, RULE_partyProps = 10, RULE_partyProp = 11, 
		RULE_difficulty = 12, RULE_restStatus = 13, RULE_entityStats = 14, RULE_entityStatLine = 15, 
		RULE_entityStatId = 16, RULE_entityStatDef = 17, RULE_entityName = 18, 
		RULE_challengeRating = 19, RULE_crValue = 20, RULE_hitPoints = 21, RULE_armorClass = 22, 
		RULE_creatureSize = 23, RULE_sizeValue = 24, RULE_creatureType = 25, RULE_typeValue = 26, 
		RULE_creatureAlignment = 27, RULE_alignmentValue = 28, RULE_entityStatProps = 29, 
		RULE_entityStatProp = 30, RULE_abilityScores = 31, RULE_abilityList = 32, 
		RULE_ability = 33, RULE_abilityName = 34, RULE_saves = 35, RULE_saveList = 36, 
		RULE_save = 37, RULE_saveType = 38, RULE_speed = 39, RULE_speedList = 40, 
		RULE_speedEntry = 41, RULE_speedType = 42, RULE_hitDice = 43, RULE_hdList = 44, 
		RULE_hdEntry = 45, RULE_skills = 46, RULE_skillList = 47, RULE_skillEntry = 48, 
		RULE_senses = 49, RULE_languages = 50, RULE_langList = 51, RULE_immunities = 52, 
		RULE_resistances = 53, RULE_vulnerabilities = 54, RULE_damageTypeList = 55, 
		RULE_damageType = 56, RULE_traits = 57, RULE_traitList = 58, RULE_actions = 59, 
		RULE_actionList = 60, RULE_reactions = 61, RULE_reactionList = 62, RULE_legendaryActions = 63, 
		RULE_bonuses = 64, RULE_bonusList = 65, RULE_bonusEntry = 66, RULE_bonusType = 67, 
		RULE_initiative = 68, RULE_entities = 69, RULE_entityLine = 70, RULE_entityPlacementSimple = 71, 
		RULE_entityPlacementDetailed = 72, RULE_entityId = 73, RULE_position = 74, 
		RULE_entityRef = 75, RULE_entityInstanceProps = 76, RULE_entityInstanceProp = 77, 
		RULE_entityStatus = 78, RULE_attitude = 79, RULE_encounters = 80, RULE_encounterLine = 81, 
		RULE_encounterId = 82, RULE_encounterDef = 83, RULE_encounterName = 84, 
		RULE_entityIdList = 85, RULE_encounterProps = 86, RULE_encounterProp = 87, 
		RULE_triggerType = 88, RULE_traps = 89, RULE_trapLine = 90, RULE_puzzles = 91, 
		RULE_puzzleLine = 92, RULE_loot = 93, RULE_lootLine = 94, RULE_npcs = 95, 
		RULE_npcLine = 96, RULE_obstacles = 97, RULE_obstacleLine = 98, RULE_rooms = 99, 
		RULE_roomLine = 100, RULE_passages = 101, RULE_passageLine = 102, RULE_markers = 103, 
		RULE_terrain = 104, RULE_terrainLine = 105, RULE_terrainDef = 106, RULE_symbol = 107, 
		RULE_name = 108, RULE_walkable = 109, RULE_transparent = 110, RULE_terrainProps = 111, 
		RULE_terrainProp = 112, RULE_terrainMap = 113, RULE_terrainMapLine = 114, 
		RULE_biome = 115, RULE_biomeLine = 116, RULE_biomeType = 117, RULE_biomeProps = 118, 
		RULE_biomeProp = 119, RULE_roomTemplate = 120, RULE_roomTemplateLine = 121, 
		RULE_templateName = 122, RULE_templateProps = 123, RULE_templateProp = 124, 
		RULE_resourceNodes = 125, RULE_resourceLine = 126, RULE_magicalFeatures = 127, 
		RULE_magicalFeatureLine = 128, RULE_naturalFeatures = 129, RULE_naturalFeatureLine = 130, 
		RULE_metaStatus = 131, RULE_metaStatusLine = 132, RULE_quests = 133, RULE_questLine = 134, 
		RULE_questObjectives = 135, RULE_questObjectiveLine = 136, RULE_story = 137, 
		RULE_storyLine = 138, RULE_storyElements = 139, RULE_storyElementLine = 140, 
		RULE_legends = 141, RULE_line = 142, RULE_propName = 143, RULE_propValue = 144;
	private static String[] makeRuleNames() {
		return new String[] {
			"dungeon", "section", "header", "headerLine", "gridDef", "gridDefLine", 
			"grid", "gridLine", "party", "partyLine", "partyProps", "partyProp", 
			"difficulty", "restStatus", "entityStats", "entityStatLine", "entityStatId", 
			"entityStatDef", "entityName", "challengeRating", "crValue", "hitPoints", 
			"armorClass", "creatureSize", "sizeValue", "creatureType", "typeValue", 
			"creatureAlignment", "alignmentValue", "entityStatProps", "entityStatProp", 
			"abilityScores", "abilityList", "ability", "abilityName", "saves", "saveList", 
			"save", "saveType", "speed", "speedList", "speedEntry", "speedType", 
			"hitDice", "hdList", "hdEntry", "skills", "skillList", "skillEntry", 
			"senses", "languages", "langList", "immunities", "resistances", "vulnerabilities", 
			"damageTypeList", "damageType", "traits", "traitList", "actions", "actionList", 
			"reactions", "reactionList", "legendaryActions", "bonuses", "bonusList", 
			"bonusEntry", "bonusType", "initiative", "entities", "entityLine", "entityPlacementSimple", 
			"entityPlacementDetailed", "entityId", "position", "entityRef", "entityInstanceProps", 
			"entityInstanceProp", "entityStatus", "attitude", "encounters", "encounterLine", 
			"encounterId", "encounterDef", "encounterName", "entityIdList", "encounterProps", 
			"encounterProp", "triggerType", "traps", "trapLine", "puzzles", "puzzleLine", 
			"loot", "lootLine", "npcs", "npcLine", "obstacles", "obstacleLine", "rooms", 
			"roomLine", "passages", "passageLine", "markers", "terrain", "terrainLine", 
			"terrainDef", "symbol", "name", "walkable", "transparent", "terrainProps", 
			"terrainProp", "terrainMap", "terrainMapLine", "biome", "biomeLine", 
			"biomeType", "biomeProps", "biomeProp", "roomTemplate", "roomTemplateLine", 
			"templateName", "templateProps", "templateProp", "resourceNodes", "resourceLine", 
			"magicalFeatures", "magicalFeatureLine", "naturalFeatures", "naturalFeatureLine", 
			"metaStatus", "metaStatusLine", "quests", "questLine", "questObjectives", 
			"questObjectiveLine", "story", "storyLine", "storyElements", "storyElementLine", 
			"legends", "line", "propName", "propValue"
		};
	}
	public static final String[] ruleNames = makeRuleNames();

	private static String[] makeLiteralNames() {
		return new String[] {
			null, "'## HEADER'", "'## GRID_DEFINITION'", "'## GRID'", "'## PARTY'", 
			"'## ENTITY_STATS'", "'## ENTITIES'", "'## ENCOUNTERS'", "'## TRAPS'", 
			"'## PUZZLES'", "'## LOOT'", "'## NPCS'", "'## OBSTACLES'", "'## ROOMS'", 
			"'## PASSAGES'", "'## MARKERS'", "'## TERRAIN_TYPES'", "'## TERRAIN_MAP'", 
			"'## BIOME'", "'## ROOM_TEMPLATES'", "'## RESOURCE_NODES'", "'## MAGICAL_FEATURES'", 
			"'## NATURAL_FEATURES'", "'## META_STATUS'", "'## QUESTS'", "'## QUEST_OBJECTIVES'", 
			"'## STORY'", "'## STORY_ELEMENTS'", "'## LEGENDS'", "'size='", "'level='", 
			"'position='", "'rest_status='", "'difficulty='", "'cr='", "'hp='", "'ac='", 
			"'type='", "'alignment='", "'walkable='", "'transparent='", "'abilities='", 
			"'saves='", "'speed='", "'hd='", "'skills='", "'senses='", "'languages='", 
			"'immune='", "'resist='", "'vulnerable='", "'traits='", "'actions='", 
			"'reactions='", "'legendary='", "'bonuses='", "'init='", "'stat='", "'npc='", 
			"'name='", "'max_hp='", "'status='", "'faction='", "'attitude='", "'entities='", 
			"'trigger='", "'xp_override='", "'treasure='", "'effect'", "'color'", 
			"'movement_cost'", "'liquid'", "'category'", "'easy'", "'medium'", "'hard'", 
			"'deadly'", "'fresh'", "'short_rest'", "'long_rest'", "'exhausted'", 
			"'tiny'", "'small'", "'large'", "'huge'", "'gargantuan'", "'humanoid'", 
			"'beast'", "'undead'", "'dragon'", "'elemental'", "'construct'", "'aberration'", 
			"'monstrosity'", "'fey'", "'fiend'", "'celestial'", "'plant'", "'ooze'", 
			"'giant'", "'lg'", "'ng'", "'cg'", "'ln'", "'n'", "'cn'", "'le'", "'ne'", 
			"'ce'", "'any'", "'STR'", "'DEX'", "'CON'", "'INT'", "'WIS'", "'CHA'", 
			"'fort'", "'ref'", "'will'", "'ft'", "'fly'", "'swim'", "'burrow'", "'climb'", 
			"'slashing'", "'piercing'", "'bludgeoning'", "'fire'", "'cold'", "'lightning'", 
			"'thunder'", "'poison'", "'acid'", "'psychic'", "'necrotic'", "'radiant'", 
			"'force'", "'attack'", "'damage'", "'initiative'", "'natural_armor'", 
			"'healthy'", "'wounded'", "'bloodied'", "'unconscious'", "'dead'", "'hostile'", 
			"'unfriendly'", "'neutral'", "'friendly'", "'helpful'", "'proximity'", 
			"'time'", "'event'", "'always'", "':'", "','", "'='", "'['", "']'", "'+'", 
			"'-'", "'d'"
		};
	}
	private static final String[] _LITERAL_NAMES = makeLiteralNames();
	private static String[] makeSymbolicNames() {
		return new String[] {
			null, "HEADER_SECTION", "GRID_DEF_SECTION", "GRID_SECTION", "PARTY_SECTION", 
			"ENTITY_STATS_SECTION", "ENTITIES_SECTION", "ENCOUNTERS_SECTION", "TRAPS_SECTION", 
			"PUZZLES_SECTION", "LOOT_SECTION", "NPCS_SECTION", "OBSTACLES_SECTION", 
			"ROOMS_SECTION", "PASSAGES_SECTION", "MARKERS_SECTION", "TERRAIN_TYPES_SECTION", 
			"TERRAIN_MAP_SECTION", "BIOME_SECTION", "ROOM_TEMPLATES_SECTION", "RESOURCE_NODES_SECTION", 
			"MAGICAL_FEATURES_SECTION", "NATURAL_FEATURES_SECTION", "META_STATUS_SECTION", 
			"QUESTS_SECTION", "QUEST_OBJECTIVES_SECTION", "STORY_SECTION", "STORY_ELEMENTS_SECTION", 
			"LEGENDS_SECTION", "SIZE_LITERAL", "LEVEL_LITERAL", "POSITION_LITERAL", 
			"REST_STATUS_LITERAL", "DIFFICULTY_LITERAL", "CR_LITERAL", "HP_LITERAL", 
			"AC_LITERAL", "TYPE_LITERAL", "ALIGNMENT_LITERAL", "WALKABLE_LITERAL", 
			"TRANSPARENT_LITERAL", "ABILITIES_LITERAL", "SAVES_LITERAL", "SPEED_LITERAL", 
			"HD_LITERAL", "SKILLS_LITERAL", "SENSES_LITERAL", "LANGUAGES_LITERAL", 
			"IMMUNE_LITERAL", "RESIST_LITERAL", "VULNERABLE_LITERAL", "TRAITS_LITERAL", 
			"ACTIONS_LITERAL", "REACTIONS_LITERAL", "LEGENDARY_LITERAL", "BONUSES_LITERAL", 
			"INIT_LITERAL", "STAT_LITERAL", "NPC_LITERAL", "NAME_LITERAL", "MAX_HP_LITERAL", 
			"STATUS_LITERAL", "FACTION_LITERAL", "ATTITUDE_LITERAL", "ENTITIES_LITERAL", 
			"TRIGGER_LITERAL", "XP_OVERRIDE_LITERAL", "TREASURE_LITERAL", "EFFECT", 
			"COLOR", "MOVEMENT_COST", "LIQUID", "CATEGORY", "EASY", "MEDIUM", "HARD", 
			"DEADLY", "FRESH", "SHORT_REST", "LONG_REST", "EXHAUSTED", "TINY", "SMALL", 
			"LARGE", "HUGE", "GARGANTUAN", "HUMANOID", "BEAST", "UNDEAD", "DRAGON", 
			"ELEMENTAL", "CONSTRUCT", "ABERRATION", "MONSTROSITY", "FEY", "FIEND", 
			"CELESTIAL", "PLANT", "OOZE", "GIANT", "LG", "NG", "CG", "LN", "N", "CN", 
			"LE", "NE", "CE", "ANY", "STR", "DEX", "CON", "INT", "WIS", "CHA", "FORT", 
			"REF", "WILL", "FT", "FLY", "SWIM", "BURROW", "CLIMB", "SLASHING", "PIERCING", 
			"BLUDGEONING", "FIRE", "COLD", "LIGHTNING", "THUNDER", "POISON", "ACID", 
			"PSYCHIC", "NECROTIC", "RADIANT", "FORCE", "ATTACK", "DAMAGE", "INITIATIVE", 
			"NATURAL_ARMOR", "HEALTHY", "WOUNDED", "BLOODIED", "UNCONSCIOUS", "DEAD", 
			"HOSTILE", "UNFRIENDLY", "NEUTRAL", "FRIENDLY", "HELPFUL", "PROXIMITY", 
			"TIME", "EVENT", "ALWAYS", "COLON", "COMMA", "EQUALS", "LBRACK", "RBRACK", 
			"PLUS", "MINUS", "D", "NUM", "NUMBER", "FRACTION", "BOOL", "CHAR", "STRING", 
			"TERRAINID", "TEMPLATEID", "ID", "NEWLINE", "WS", "TEXT"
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
	public String getGrammarFileName() { return "TTRPGMap.g4"; }

	@Override
	public String[] getRuleNames() { return ruleNames; }

	@Override
	public String getSerializedATN() { return _serializedATN; }

	@Override
	public ATN getATN() { return _ATN; }

	public TTRPGMapParser(TokenStream input) {
		super(input);
		_interp = new ParserATNSimulator(this,_ATN,_decisionToDFA,_sharedContextCache);
	}

	@SuppressWarnings("CheckReturnValue")
	public static class DungeonContext extends ParserRuleContext {
		public List<SectionContext> section() {
			return getRuleContexts(SectionContext.class);
		}
		public SectionContext section(int i) {
			return getRuleContext(SectionContext.class,i);
		}
		public DungeonContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_dungeon; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterDungeon(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitDungeon(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitDungeon(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DungeonContext dungeon() throws RecognitionException {
		DungeonContext _localctx = new DungeonContext(_ctx, getState());
		enterRule(_localctx, 0, RULE_dungeon);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(291); 
			_errHandler.sync(this);
			_la = _input.LA(1);
			do {
				{
				{
				setState(290);
				section();
				}
				}
				setState(293); 
				_errHandler.sync(this);
				_la = _input.LA(1);
			} while ( (((_la) & ~0x3f) == 0 && ((1L << _la) & 536870910L) != 0) || _la==TEXT );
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
	public static class SectionContext extends ParserRuleContext {
		public HeaderContext header() {
			return getRuleContext(HeaderContext.class,0);
		}
		public GridDefContext gridDef() {
			return getRuleContext(GridDefContext.class,0);
		}
		public GridContext grid() {
			return getRuleContext(GridContext.class,0);
		}
		public PartyContext party() {
			return getRuleContext(PartyContext.class,0);
		}
		public EntityStatsContext entityStats() {
			return getRuleContext(EntityStatsContext.class,0);
		}
		public EntitiesContext entities() {
			return getRuleContext(EntitiesContext.class,0);
		}
		public EncountersContext encounters() {
			return getRuleContext(EncountersContext.class,0);
		}
		public TrapsContext traps() {
			return getRuleContext(TrapsContext.class,0);
		}
		public PuzzlesContext puzzles() {
			return getRuleContext(PuzzlesContext.class,0);
		}
		public LootContext loot() {
			return getRuleContext(LootContext.class,0);
		}
		public NpcsContext npcs() {
			return getRuleContext(NpcsContext.class,0);
		}
		public ObstaclesContext obstacles() {
			return getRuleContext(ObstaclesContext.class,0);
		}
		public RoomsContext rooms() {
			return getRuleContext(RoomsContext.class,0);
		}
		public PassagesContext passages() {
			return getRuleContext(PassagesContext.class,0);
		}
		public MarkersContext markers() {
			return getRuleContext(MarkersContext.class,0);
		}
		public TerrainContext terrain() {
			return getRuleContext(TerrainContext.class,0);
		}
		public TerrainMapContext terrainMap() {
			return getRuleContext(TerrainMapContext.class,0);
		}
		public BiomeContext biome() {
			return getRuleContext(BiomeContext.class,0);
		}
		public RoomTemplateContext roomTemplate() {
			return getRuleContext(RoomTemplateContext.class,0);
		}
		public ResourceNodesContext resourceNodes() {
			return getRuleContext(ResourceNodesContext.class,0);
		}
		public MagicalFeaturesContext magicalFeatures() {
			return getRuleContext(MagicalFeaturesContext.class,0);
		}
		public NaturalFeaturesContext naturalFeatures() {
			return getRuleContext(NaturalFeaturesContext.class,0);
		}
		public MetaStatusContext metaStatus() {
			return getRuleContext(MetaStatusContext.class,0);
		}
		public QuestsContext quests() {
			return getRuleContext(QuestsContext.class,0);
		}
		public QuestObjectivesContext questObjectives() {
			return getRuleContext(QuestObjectivesContext.class,0);
		}
		public StoryContext story() {
			return getRuleContext(StoryContext.class,0);
		}
		public StoryElementsContext storyElements() {
			return getRuleContext(StoryElementsContext.class,0);
		}
		public LegendsContext legends() {
			return getRuleContext(LegendsContext.class,0);
		}
		public LineContext line() {
			return getRuleContext(LineContext.class,0);
		}
		public SectionContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_section; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSection(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSection(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSection(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SectionContext section() throws RecognitionException {
		SectionContext _localctx = new SectionContext(_ctx, getState());
		enterRule(_localctx, 2, RULE_section);
		try {
			setState(324);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case HEADER_SECTION:
				enterOuterAlt(_localctx, 1);
				{
				setState(295);
				header();
				}
				break;
			case GRID_DEF_SECTION:
				enterOuterAlt(_localctx, 2);
				{
				setState(296);
				gridDef();
				}
				break;
			case GRID_SECTION:
				enterOuterAlt(_localctx, 3);
				{
				setState(297);
				grid();
				}
				break;
			case PARTY_SECTION:
				enterOuterAlt(_localctx, 4);
				{
				setState(298);
				party();
				}
				break;
			case ENTITY_STATS_SECTION:
				enterOuterAlt(_localctx, 5);
				{
				setState(299);
				entityStats();
				}
				break;
			case ENTITIES_SECTION:
				enterOuterAlt(_localctx, 6);
				{
				setState(300);
				entities();
				}
				break;
			case ENCOUNTERS_SECTION:
				enterOuterAlt(_localctx, 7);
				{
				setState(301);
				encounters();
				}
				break;
			case TRAPS_SECTION:
				enterOuterAlt(_localctx, 8);
				{
				setState(302);
				traps();
				}
				break;
			case PUZZLES_SECTION:
				enterOuterAlt(_localctx, 9);
				{
				setState(303);
				puzzles();
				}
				break;
			case LOOT_SECTION:
				enterOuterAlt(_localctx, 10);
				{
				setState(304);
				loot();
				}
				break;
			case NPCS_SECTION:
				enterOuterAlt(_localctx, 11);
				{
				setState(305);
				npcs();
				}
				break;
			case OBSTACLES_SECTION:
				enterOuterAlt(_localctx, 12);
				{
				setState(306);
				obstacles();
				}
				break;
			case ROOMS_SECTION:
				enterOuterAlt(_localctx, 13);
				{
				setState(307);
				rooms();
				}
				break;
			case PASSAGES_SECTION:
				enterOuterAlt(_localctx, 14);
				{
				setState(308);
				passages();
				}
				break;
			case MARKERS_SECTION:
				enterOuterAlt(_localctx, 15);
				{
				setState(309);
				markers();
				}
				break;
			case TERRAIN_TYPES_SECTION:
				enterOuterAlt(_localctx, 16);
				{
				setState(310);
				terrain();
				}
				break;
			case TERRAIN_MAP_SECTION:
				enterOuterAlt(_localctx, 17);
				{
				setState(311);
				terrainMap();
				}
				break;
			case BIOME_SECTION:
				enterOuterAlt(_localctx, 18);
				{
				setState(312);
				biome();
				}
				break;
			case ROOM_TEMPLATES_SECTION:
				enterOuterAlt(_localctx, 19);
				{
				setState(313);
				roomTemplate();
				}
				break;
			case RESOURCE_NODES_SECTION:
				enterOuterAlt(_localctx, 20);
				{
				setState(314);
				resourceNodes();
				}
				break;
			case MAGICAL_FEATURES_SECTION:
				enterOuterAlt(_localctx, 21);
				{
				setState(315);
				magicalFeatures();
				}
				break;
			case NATURAL_FEATURES_SECTION:
				enterOuterAlt(_localctx, 22);
				{
				setState(316);
				naturalFeatures();
				}
				break;
			case META_STATUS_SECTION:
				enterOuterAlt(_localctx, 23);
				{
				setState(317);
				metaStatus();
				}
				break;
			case QUESTS_SECTION:
				enterOuterAlt(_localctx, 24);
				{
				setState(318);
				quests();
				}
				break;
			case QUEST_OBJECTIVES_SECTION:
				enterOuterAlt(_localctx, 25);
				{
				setState(319);
				questObjectives();
				}
				break;
			case STORY_SECTION:
				enterOuterAlt(_localctx, 26);
				{
				setState(320);
				story();
				}
				break;
			case STORY_ELEMENTS_SECTION:
				enterOuterAlt(_localctx, 27);
				{
				setState(321);
				storyElements();
				}
				break;
			case LEGENDS_SECTION:
				enterOuterAlt(_localctx, 28);
				{
				setState(322);
				legends();
				}
				break;
			case TEXT:
				enterOuterAlt(_localctx, 29);
				{
				setState(323);
				line();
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
	public static class HeaderContext extends ParserRuleContext {
		public TerminalNode HEADER_SECTION() { return getToken(TTRPGMapParser.HEADER_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<HeaderLineContext> headerLine() {
			return getRuleContexts(HeaderLineContext.class);
		}
		public HeaderLineContext headerLine(int i) {
			return getRuleContext(HeaderLineContext.class,i);
		}
		public HeaderContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_header; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterHeader(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitHeader(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitHeader(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HeaderContext header() throws RecognitionException {
		HeaderContext _localctx = new HeaderContext(_ctx, getState());
		enterRule(_localctx, 4, RULE_header);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(326);
			match(HEADER_SECTION);
			setState(327);
			match(NEWLINE);
			setState(331);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,2,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(328);
					headerLine();
					}
					} 
				}
				setState(333);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,2,_ctx);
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
	public static class HeaderLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public HeaderLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_headerLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterHeaderLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitHeaderLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitHeaderLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HeaderLineContext headerLine() throws RecognitionException {
		HeaderLineContext _localctx = new HeaderLineContext(_ctx, getState());
		enterRule(_localctx, 6, RULE_headerLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(334);
			match(TEXT);
			setState(335);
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
	public static class GridDefContext extends ParserRuleContext {
		public TerminalNode GRID_DEF_SECTION() { return getToken(TTRPGMapParser.GRID_DEF_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<GridDefLineContext> gridDefLine() {
			return getRuleContexts(GridDefLineContext.class);
		}
		public GridDefLineContext gridDefLine(int i) {
			return getRuleContext(GridDefLineContext.class,i);
		}
		public GridDefContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_gridDef; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterGridDef(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitGridDef(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitGridDef(this);
			else return visitor.visitChildren(this);
		}
	}

	public final GridDefContext gridDef() throws RecognitionException {
		GridDefContext _localctx = new GridDefContext(_ctx, getState());
		enterRule(_localctx, 8, RULE_gridDef);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(337);
			match(GRID_DEF_SECTION);
			setState(338);
			match(NEWLINE);
			setState(342);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,3,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(339);
					gridDefLine();
					}
					} 
				}
				setState(344);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,3,_ctx);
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
	public static class GridDefLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public GridDefLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_gridDefLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterGridDefLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitGridDefLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitGridDefLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final GridDefLineContext gridDefLine() throws RecognitionException {
		GridDefLineContext _localctx = new GridDefLineContext(_ctx, getState());
		enterRule(_localctx, 10, RULE_gridDefLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(345);
			match(TEXT);
			setState(346);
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
	public static class GridContext extends ParserRuleContext {
		public TerminalNode GRID_SECTION() { return getToken(TTRPGMapParser.GRID_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<GridLineContext> gridLine() {
			return getRuleContexts(GridLineContext.class);
		}
		public GridLineContext gridLine(int i) {
			return getRuleContext(GridLineContext.class,i);
		}
		public GridContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_grid; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterGrid(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitGrid(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitGrid(this);
			else return visitor.visitChildren(this);
		}
	}

	public final GridContext grid() throws RecognitionException {
		GridContext _localctx = new GridContext(_ctx, getState());
		enterRule(_localctx, 12, RULE_grid);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(348);
			match(GRID_SECTION);
			setState(349);
			match(NEWLINE);
			setState(353);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,4,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(350);
					gridLine();
					}
					} 
				}
				setState(355);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,4,_ctx);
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
	public static class GridLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public GridLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_gridLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterGridLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitGridLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitGridLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final GridLineContext gridLine() throws RecognitionException {
		GridLineContext _localctx = new GridLineContext(_ctx, getState());
		enterRule(_localctx, 14, RULE_gridLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(356);
			match(TEXT);
			setState(357);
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
	public static class PartyContext extends ParserRuleContext {
		public TerminalNode PARTY_SECTION() { return getToken(TTRPGMapParser.PARTY_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public PartyLineContext partyLine() {
			return getRuleContext(PartyLineContext.class,0);
		}
		public PartyContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_party; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterParty(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitParty(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitParty(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PartyContext party() throws RecognitionException {
		PartyContext _localctx = new PartyContext(_ctx, getState());
		enterRule(_localctx, 16, RULE_party);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(359);
			match(PARTY_SECTION);
			setState(360);
			match(NEWLINE);
			setState(361);
			partyLine();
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
	public static class PartyLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public PartyLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_partyLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterPartyLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitPartyLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitPartyLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PartyLineContext partyLine() throws RecognitionException {
		PartyLineContext _localctx = new PartyLineContext(_ctx, getState());
		enterRule(_localctx, 18, RULE_partyLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(363);
			match(TEXT);
			setState(364);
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
	public static class PartyPropsContext extends ParserRuleContext {
		public List<PartyPropContext> partyProp() {
			return getRuleContexts(PartyPropContext.class);
		}
		public PartyPropContext partyProp(int i) {
			return getRuleContext(PartyPropContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public PartyPropsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_partyProps; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterPartyProps(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitPartyProps(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitPartyProps(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PartyPropsContext partyProps() throws RecognitionException {
		PartyPropsContext _localctx = new PartyPropsContext(_ctx, getState());
		enterRule(_localctx, 20, RULE_partyProps);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			{
			setState(366);
			partyProp();
			setState(371);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(367);
				match(COMMA);
				setState(368);
				partyProp();
				}
				}
				setState(373);
				_errHandler.sync(this);
				_la = _input.LA(1);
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
	public static class PartyPropContext extends ParserRuleContext {
		public TerminalNode DIFFICULTY_LITERAL() { return getToken(TTRPGMapParser.DIFFICULTY_LITERAL, 0); }
		public DifficultyContext difficulty() {
			return getRuleContext(DifficultyContext.class,0);
		}
		public TerminalNode POSITION_LITERAL() { return getToken(TTRPGMapParser.POSITION_LITERAL, 0); }
		public PositionContext position() {
			return getRuleContext(PositionContext.class,0);
		}
		public TerminalNode REST_STATUS_LITERAL() { return getToken(TTRPGMapParser.REST_STATUS_LITERAL, 0); }
		public RestStatusContext restStatus() {
			return getRuleContext(RestStatusContext.class,0);
		}
		public PartyPropContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_partyProp; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterPartyProp(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitPartyProp(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitPartyProp(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PartyPropContext partyProp() throws RecognitionException {
		PartyPropContext _localctx = new PartyPropContext(_ctx, getState());
		enterRule(_localctx, 22, RULE_partyProp);
		try {
			setState(380);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case DIFFICULTY_LITERAL:
				enterOuterAlt(_localctx, 1);
				{
				setState(374);
				match(DIFFICULTY_LITERAL);
				setState(375);
				difficulty();
				}
				break;
			case POSITION_LITERAL:
				enterOuterAlt(_localctx, 2);
				{
				setState(376);
				match(POSITION_LITERAL);
				setState(377);
				position();
				}
				break;
			case REST_STATUS_LITERAL:
				enterOuterAlt(_localctx, 3);
				{
				setState(378);
				match(REST_STATUS_LITERAL);
				setState(379);
				restStatus();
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
	public static class DifficultyContext extends ParserRuleContext {
		public TerminalNode EASY() { return getToken(TTRPGMapParser.EASY, 0); }
		public TerminalNode MEDIUM() { return getToken(TTRPGMapParser.MEDIUM, 0); }
		public TerminalNode HARD() { return getToken(TTRPGMapParser.HARD, 0); }
		public TerminalNode DEADLY() { return getToken(TTRPGMapParser.DEADLY, 0); }
		public DifficultyContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_difficulty; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterDifficulty(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitDifficulty(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitDifficulty(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DifficultyContext difficulty() throws RecognitionException {
		DifficultyContext _localctx = new DifficultyContext(_ctx, getState());
		enterRule(_localctx, 24, RULE_difficulty);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(382);
			_la = _input.LA(1);
			if ( !(((((_la - 73)) & ~0x3f) == 0 && ((1L << (_la - 73)) & 15L) != 0)) ) {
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
	public static class RestStatusContext extends ParserRuleContext {
		public TerminalNode FRESH() { return getToken(TTRPGMapParser.FRESH, 0); }
		public TerminalNode SHORT_REST() { return getToken(TTRPGMapParser.SHORT_REST, 0); }
		public TerminalNode LONG_REST() { return getToken(TTRPGMapParser.LONG_REST, 0); }
		public TerminalNode EXHAUSTED() { return getToken(TTRPGMapParser.EXHAUSTED, 0); }
		public RestStatusContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_restStatus; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterRestStatus(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitRestStatus(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitRestStatus(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RestStatusContext restStatus() throws RecognitionException {
		RestStatusContext _localctx = new RestStatusContext(_ctx, getState());
		enterRule(_localctx, 26, RULE_restStatus);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(384);
			_la = _input.LA(1);
			if ( !(((((_la - 77)) & ~0x3f) == 0 && ((1L << (_la - 77)) & 15L) != 0)) ) {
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
	public static class EntityStatsContext extends ParserRuleContext {
		public TerminalNode ENTITY_STATS_SECTION() { return getToken(TTRPGMapParser.ENTITY_STATS_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<EntityStatLineContext> entityStatLine() {
			return getRuleContexts(EntityStatLineContext.class);
		}
		public EntityStatLineContext entityStatLine(int i) {
			return getRuleContext(EntityStatLineContext.class,i);
		}
		public EntityStatsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityStats; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityStats(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityStats(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityStats(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityStatsContext entityStats() throws RecognitionException {
		EntityStatsContext _localctx = new EntityStatsContext(_ctx, getState());
		enterRule(_localctx, 28, RULE_entityStats);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(386);
			match(ENTITY_STATS_SECTION);
			setState(387);
			match(NEWLINE);
			setState(391);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==ID) {
				{
				{
				setState(388);
				entityStatLine();
				}
				}
				setState(393);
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
	public static class EntityStatLineContext extends ParserRuleContext {
		public EntityStatIdContext entityStatId() {
			return getRuleContext(EntityStatIdContext.class,0);
		}
		public TerminalNode COLON() { return getToken(TTRPGMapParser.COLON, 0); }
		public EntityStatDefContext entityStatDef() {
			return getRuleContext(EntityStatDefContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public EntityStatLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityStatLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityStatLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityStatLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityStatLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityStatLineContext entityStatLine() throws RecognitionException {
		EntityStatLineContext _localctx = new EntityStatLineContext(_ctx, getState());
		enterRule(_localctx, 30, RULE_entityStatLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(394);
			entityStatId();
			setState(395);
			match(COLON);
			setState(396);
			entityStatDef();
			setState(397);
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
	public static class EntityStatIdContext extends ParserRuleContext {
		public TerminalNode ID() { return getToken(TTRPGMapParser.ID, 0); }
		public EntityStatIdContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityStatId; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityStatId(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityStatId(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityStatId(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityStatIdContext entityStatId() throws RecognitionException {
		EntityStatIdContext _localctx = new EntityStatIdContext(_ctx, getState());
		enterRule(_localctx, 32, RULE_entityStatId);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(399);
			match(ID);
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
	public static class EntityStatDefContext extends ParserRuleContext {
		public ChallengeRatingContext cr;
		public HitPointsContext hp;
		public ArmorClassContext ac;
		public CreatureSizeContext size;
		public CreatureTypeContext type;
		public CreatureAlignmentContext alignment;
		public EntityNameContext entityName() {
			return getRuleContext(EntityNameContext.class,0);
		}
		public ChallengeRatingContext challengeRating() {
			return getRuleContext(ChallengeRatingContext.class,0);
		}
		public HitPointsContext hitPoints() {
			return getRuleContext(HitPointsContext.class,0);
		}
		public ArmorClassContext armorClass() {
			return getRuleContext(ArmorClassContext.class,0);
		}
		public CreatureSizeContext creatureSize() {
			return getRuleContext(CreatureSizeContext.class,0);
		}
		public CreatureTypeContext creatureType() {
			return getRuleContext(CreatureTypeContext.class,0);
		}
		public CreatureAlignmentContext creatureAlignment() {
			return getRuleContext(CreatureAlignmentContext.class,0);
		}
		public EntityStatPropsContext entityStatProps() {
			return getRuleContext(EntityStatPropsContext.class,0);
		}
		public EntityStatDefContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityStatDef; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityStatDef(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityStatDef(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityStatDef(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityStatDefContext entityStatDef() throws RecognitionException {
		EntityStatDefContext _localctx = new EntityStatDefContext(_ctx, getState());
		enterRule(_localctx, 34, RULE_entityStatDef);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(401);
			entityName();
			setState(402);
			((EntityStatDefContext)_localctx).cr = challengeRating();
			setState(403);
			((EntityStatDefContext)_localctx).hp = hitPoints();
			setState(404);
			((EntityStatDefContext)_localctx).ac = armorClass();
			setState(405);
			((EntityStatDefContext)_localctx).size = creatureSize();
			setState(406);
			((EntityStatDefContext)_localctx).type = creatureType();
			setState(407);
			((EntityStatDefContext)_localctx).alignment = creatureAlignment();
			setState(409);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if ((((_la) & ~0x3f) == 0 && ((1L << _la) & 144112989052600320L) != 0)) {
				{
				setState(408);
				entityStatProps();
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
	public static class EntityNameContext extends ParserRuleContext {
		public TerminalNode STRING() { return getToken(TTRPGMapParser.STRING, 0); }
		public EntityNameContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityName; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityName(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityName(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityName(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityNameContext entityName() throws RecognitionException {
		EntityNameContext _localctx = new EntityNameContext(_ctx, getState());
		enterRule(_localctx, 36, RULE_entityName);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(411);
			match(STRING);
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
	public static class ChallengeRatingContext extends ParserRuleContext {
		public TerminalNode CR_LITERAL() { return getToken(TTRPGMapParser.CR_LITERAL, 0); }
		public CrValueContext crValue() {
			return getRuleContext(CrValueContext.class,0);
		}
		public ChallengeRatingContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_challengeRating; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterChallengeRating(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitChallengeRating(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitChallengeRating(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ChallengeRatingContext challengeRating() throws RecognitionException {
		ChallengeRatingContext _localctx = new ChallengeRatingContext(_ctx, getState());
		enterRule(_localctx, 38, RULE_challengeRating);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(413);
			match(CR_LITERAL);
			setState(414);
			crValue();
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
	public static class CrValueContext extends ParserRuleContext {
		public TerminalNode NUMBER() { return getToken(TTRPGMapParser.NUMBER, 0); }
		public TerminalNode FRACTION() { return getToken(TTRPGMapParser.FRACTION, 0); }
		public CrValueContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_crValue; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterCrValue(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitCrValue(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitCrValue(this);
			else return visitor.visitChildren(this);
		}
	}

	public final CrValueContext crValue() throws RecognitionException {
		CrValueContext _localctx = new CrValueContext(_ctx, getState());
		enterRule(_localctx, 40, RULE_crValue);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(416);
			_la = _input.LA(1);
			if ( !(_la==NUMBER || _la==FRACTION) ) {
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
	public static class HitPointsContext extends ParserRuleContext {
		public TerminalNode HP_LITERAL() { return getToken(TTRPGMapParser.HP_LITERAL, 0); }
		public TerminalNode NUMBER() { return getToken(TTRPGMapParser.NUMBER, 0); }
		public HitPointsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_hitPoints; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterHitPoints(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitHitPoints(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitHitPoints(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HitPointsContext hitPoints() throws RecognitionException {
		HitPointsContext _localctx = new HitPointsContext(_ctx, getState());
		enterRule(_localctx, 42, RULE_hitPoints);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(418);
			match(HP_LITERAL);
			setState(419);
			match(NUMBER);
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
	public static class ArmorClassContext extends ParserRuleContext {
		public TerminalNode AC_LITERAL() { return getToken(TTRPGMapParser.AC_LITERAL, 0); }
		public TerminalNode NUMBER() { return getToken(TTRPGMapParser.NUMBER, 0); }
		public ArmorClassContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_armorClass; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterArmorClass(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitArmorClass(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitArmorClass(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ArmorClassContext armorClass() throws RecognitionException {
		ArmorClassContext _localctx = new ArmorClassContext(_ctx, getState());
		enterRule(_localctx, 44, RULE_armorClass);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(421);
			match(AC_LITERAL);
			setState(422);
			match(NUMBER);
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
	public static class CreatureSizeContext extends ParserRuleContext {
		public TerminalNode SIZE_LITERAL() { return getToken(TTRPGMapParser.SIZE_LITERAL, 0); }
		public SizeValueContext sizeValue() {
			return getRuleContext(SizeValueContext.class,0);
		}
		public CreatureSizeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_creatureSize; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterCreatureSize(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitCreatureSize(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitCreatureSize(this);
			else return visitor.visitChildren(this);
		}
	}

	public final CreatureSizeContext creatureSize() throws RecognitionException {
		CreatureSizeContext _localctx = new CreatureSizeContext(_ctx, getState());
		enterRule(_localctx, 46, RULE_creatureSize);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(424);
			match(SIZE_LITERAL);
			setState(425);
			sizeValue();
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
	public static class SizeValueContext extends ParserRuleContext {
		public TerminalNode TINY() { return getToken(TTRPGMapParser.TINY, 0); }
		public TerminalNode SMALL() { return getToken(TTRPGMapParser.SMALL, 0); }
		public TerminalNode MEDIUM() { return getToken(TTRPGMapParser.MEDIUM, 0); }
		public TerminalNode LARGE() { return getToken(TTRPGMapParser.LARGE, 0); }
		public TerminalNode HUGE() { return getToken(TTRPGMapParser.HUGE, 0); }
		public TerminalNode GARGANTUAN() { return getToken(TTRPGMapParser.GARGANTUAN, 0); }
		public SizeValueContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_sizeValue; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSizeValue(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSizeValue(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSizeValue(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SizeValueContext sizeValue() throws RecognitionException {
		SizeValueContext _localctx = new SizeValueContext(_ctx, getState());
		enterRule(_localctx, 48, RULE_sizeValue);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(427);
			_la = _input.LA(1);
			if ( !(((((_la - 74)) & ~0x3f) == 0 && ((1L << (_la - 74)) & 3969L) != 0)) ) {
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
	public static class CreatureTypeContext extends ParserRuleContext {
		public TerminalNode TYPE_LITERAL() { return getToken(TTRPGMapParser.TYPE_LITERAL, 0); }
		public TypeValueContext typeValue() {
			return getRuleContext(TypeValueContext.class,0);
		}
		public CreatureTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_creatureType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterCreatureType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitCreatureType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitCreatureType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final CreatureTypeContext creatureType() throws RecognitionException {
		CreatureTypeContext _localctx = new CreatureTypeContext(_ctx, getState());
		enterRule(_localctx, 50, RULE_creatureType);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(429);
			match(TYPE_LITERAL);
			setState(430);
			typeValue();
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
	public static class TypeValueContext extends ParserRuleContext {
		public TerminalNode HUMANOID() { return getToken(TTRPGMapParser.HUMANOID, 0); }
		public TerminalNode BEAST() { return getToken(TTRPGMapParser.BEAST, 0); }
		public TerminalNode UNDEAD() { return getToken(TTRPGMapParser.UNDEAD, 0); }
		public TerminalNode DRAGON() { return getToken(TTRPGMapParser.DRAGON, 0); }
		public TerminalNode ELEMENTAL() { return getToken(TTRPGMapParser.ELEMENTAL, 0); }
		public TerminalNode CONSTRUCT() { return getToken(TTRPGMapParser.CONSTRUCT, 0); }
		public TerminalNode ABERRATION() { return getToken(TTRPGMapParser.ABERRATION, 0); }
		public TerminalNode MONSTROSITY() { return getToken(TTRPGMapParser.MONSTROSITY, 0); }
		public TerminalNode FEY() { return getToken(TTRPGMapParser.FEY, 0); }
		public TerminalNode FIEND() { return getToken(TTRPGMapParser.FIEND, 0); }
		public TerminalNode CELESTIAL() { return getToken(TTRPGMapParser.CELESTIAL, 0); }
		public TerminalNode PLANT() { return getToken(TTRPGMapParser.PLANT, 0); }
		public TerminalNode OOZE() { return getToken(TTRPGMapParser.OOZE, 0); }
		public TerminalNode GIANT() { return getToken(TTRPGMapParser.GIANT, 0); }
		public TypeValueContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_typeValue; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTypeValue(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTypeValue(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTypeValue(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TypeValueContext typeValue() throws RecognitionException {
		TypeValueContext _localctx = new TypeValueContext(_ctx, getState());
		enterRule(_localctx, 52, RULE_typeValue);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(432);
			_la = _input.LA(1);
			if ( !(((((_la - 86)) & ~0x3f) == 0 && ((1L << (_la - 86)) & 16383L) != 0)) ) {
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
	public static class CreatureAlignmentContext extends ParserRuleContext {
		public TerminalNode ALIGNMENT_LITERAL() { return getToken(TTRPGMapParser.ALIGNMENT_LITERAL, 0); }
		public AlignmentValueContext alignmentValue() {
			return getRuleContext(AlignmentValueContext.class,0);
		}
		public CreatureAlignmentContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_creatureAlignment; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterCreatureAlignment(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitCreatureAlignment(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitCreatureAlignment(this);
			else return visitor.visitChildren(this);
		}
	}

	public final CreatureAlignmentContext creatureAlignment() throws RecognitionException {
		CreatureAlignmentContext _localctx = new CreatureAlignmentContext(_ctx, getState());
		enterRule(_localctx, 54, RULE_creatureAlignment);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(434);
			match(ALIGNMENT_LITERAL);
			setState(435);
			alignmentValue();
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
	public static class AlignmentValueContext extends ParserRuleContext {
		public TerminalNode LG() { return getToken(TTRPGMapParser.LG, 0); }
		public TerminalNode NG() { return getToken(TTRPGMapParser.NG, 0); }
		public TerminalNode CG() { return getToken(TTRPGMapParser.CG, 0); }
		public TerminalNode LN() { return getToken(TTRPGMapParser.LN, 0); }
		public TerminalNode N() { return getToken(TTRPGMapParser.N, 0); }
		public TerminalNode CN() { return getToken(TTRPGMapParser.CN, 0); }
		public TerminalNode LE() { return getToken(TTRPGMapParser.LE, 0); }
		public TerminalNode NE() { return getToken(TTRPGMapParser.NE, 0); }
		public TerminalNode CE() { return getToken(TTRPGMapParser.CE, 0); }
		public TerminalNode ANY() { return getToken(TTRPGMapParser.ANY, 0); }
		public AlignmentValueContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_alignmentValue; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterAlignmentValue(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitAlignmentValue(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitAlignmentValue(this);
			else return visitor.visitChildren(this);
		}
	}

	public final AlignmentValueContext alignmentValue() throws RecognitionException {
		AlignmentValueContext _localctx = new AlignmentValueContext(_ctx, getState());
		enterRule(_localctx, 56, RULE_alignmentValue);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(437);
			_la = _input.LA(1);
			if ( !(((((_la - 100)) & ~0x3f) == 0 && ((1L << (_la - 100)) & 1023L) != 0)) ) {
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
	public static class EntityStatPropsContext extends ParserRuleContext {
		public List<EntityStatPropContext> entityStatProp() {
			return getRuleContexts(EntityStatPropContext.class);
		}
		public EntityStatPropContext entityStatProp(int i) {
			return getRuleContext(EntityStatPropContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public EntityStatPropsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityStatProps; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityStatProps(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityStatProps(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityStatProps(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityStatPropsContext entityStatProps() throws RecognitionException {
		EntityStatPropsContext _localctx = new EntityStatPropsContext(_ctx, getState());
		enterRule(_localctx, 58, RULE_entityStatProps);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			{
			setState(439);
			entityStatProp();
			setState(444);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(440);
				match(COMMA);
				setState(441);
				entityStatProp();
				}
				}
				setState(446);
				_errHandler.sync(this);
				_la = _input.LA(1);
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
	public static class EntityStatPropContext extends ParserRuleContext {
		public AbilityScoresContext abilityScores() {
			return getRuleContext(AbilityScoresContext.class,0);
		}
		public SavesContext saves() {
			return getRuleContext(SavesContext.class,0);
		}
		public SpeedContext speed() {
			return getRuleContext(SpeedContext.class,0);
		}
		public HitDiceContext hitDice() {
			return getRuleContext(HitDiceContext.class,0);
		}
		public SkillsContext skills() {
			return getRuleContext(SkillsContext.class,0);
		}
		public SensesContext senses() {
			return getRuleContext(SensesContext.class,0);
		}
		public LanguagesContext languages() {
			return getRuleContext(LanguagesContext.class,0);
		}
		public ImmunitiesContext immunities() {
			return getRuleContext(ImmunitiesContext.class,0);
		}
		public ResistancesContext resistances() {
			return getRuleContext(ResistancesContext.class,0);
		}
		public VulnerabilitiesContext vulnerabilities() {
			return getRuleContext(VulnerabilitiesContext.class,0);
		}
		public TraitsContext traits() {
			return getRuleContext(TraitsContext.class,0);
		}
		public ActionsContext actions() {
			return getRuleContext(ActionsContext.class,0);
		}
		public ReactionsContext reactions() {
			return getRuleContext(ReactionsContext.class,0);
		}
		public LegendaryActionsContext legendaryActions() {
			return getRuleContext(LegendaryActionsContext.class,0);
		}
		public BonusesContext bonuses() {
			return getRuleContext(BonusesContext.class,0);
		}
		public InitiativeContext initiative() {
			return getRuleContext(InitiativeContext.class,0);
		}
		public EntityStatPropContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityStatProp; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityStatProp(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityStatProp(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityStatProp(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityStatPropContext entityStatProp() throws RecognitionException {
		EntityStatPropContext _localctx = new EntityStatPropContext(_ctx, getState());
		enterRule(_localctx, 60, RULE_entityStatProp);
		try {
			setState(463);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case ABILITIES_LITERAL:
				enterOuterAlt(_localctx, 1);
				{
				setState(447);
				abilityScores();
				}
				break;
			case SAVES_LITERAL:
				enterOuterAlt(_localctx, 2);
				{
				setState(448);
				saves();
				}
				break;
			case SPEED_LITERAL:
				enterOuterAlt(_localctx, 3);
				{
				setState(449);
				speed();
				}
				break;
			case HD_LITERAL:
				enterOuterAlt(_localctx, 4);
				{
				setState(450);
				hitDice();
				}
				break;
			case SKILLS_LITERAL:
				enterOuterAlt(_localctx, 5);
				{
				setState(451);
				skills();
				}
				break;
			case SENSES_LITERAL:
				enterOuterAlt(_localctx, 6);
				{
				setState(452);
				senses();
				}
				break;
			case LANGUAGES_LITERAL:
				enterOuterAlt(_localctx, 7);
				{
				setState(453);
				languages();
				}
				break;
			case IMMUNE_LITERAL:
				enterOuterAlt(_localctx, 8);
				{
				setState(454);
				immunities();
				}
				break;
			case RESIST_LITERAL:
				enterOuterAlt(_localctx, 9);
				{
				setState(455);
				resistances();
				}
				break;
			case VULNERABLE_LITERAL:
				enterOuterAlt(_localctx, 10);
				{
				setState(456);
				vulnerabilities();
				}
				break;
			case TRAITS_LITERAL:
				enterOuterAlt(_localctx, 11);
				{
				setState(457);
				traits();
				}
				break;
			case ACTIONS_LITERAL:
				enterOuterAlt(_localctx, 12);
				{
				setState(458);
				actions();
				}
				break;
			case REACTIONS_LITERAL:
				enterOuterAlt(_localctx, 13);
				{
				setState(459);
				reactions();
				}
				break;
			case LEGENDARY_LITERAL:
				enterOuterAlt(_localctx, 14);
				{
				setState(460);
				legendaryActions();
				}
				break;
			case BONUSES_LITERAL:
				enterOuterAlt(_localctx, 15);
				{
				setState(461);
				bonuses();
				}
				break;
			case INIT_LITERAL:
				enterOuterAlt(_localctx, 16);
				{
				setState(462);
				initiative();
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
	public static class AbilityScoresContext extends ParserRuleContext {
		public TerminalNode ABILITIES_LITERAL() { return getToken(TTRPGMapParser.ABILITIES_LITERAL, 0); }
		public TerminalNode LBRACK() { return getToken(TTRPGMapParser.LBRACK, 0); }
		public AbilityListContext abilityList() {
			return getRuleContext(AbilityListContext.class,0);
		}
		public TerminalNode RBRACK() { return getToken(TTRPGMapParser.RBRACK, 0); }
		public AbilityScoresContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_abilityScores; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterAbilityScores(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitAbilityScores(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitAbilityScores(this);
			else return visitor.visitChildren(this);
		}
	}

	public final AbilityScoresContext abilityScores() throws RecognitionException {
		AbilityScoresContext _localctx = new AbilityScoresContext(_ctx, getState());
		enterRule(_localctx, 62, RULE_abilityScores);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(465);
			match(ABILITIES_LITERAL);
			setState(466);
			match(LBRACK);
			setState(467);
			abilityList();
			setState(468);
			match(RBRACK);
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
	public static class AbilityListContext extends ParserRuleContext {
		public List<AbilityContext> ability() {
			return getRuleContexts(AbilityContext.class);
		}
		public AbilityContext ability(int i) {
			return getRuleContext(AbilityContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public AbilityListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_abilityList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterAbilityList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitAbilityList(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitAbilityList(this);
			else return visitor.visitChildren(this);
		}
	}

	public final AbilityListContext abilityList() throws RecognitionException {
		AbilityListContext _localctx = new AbilityListContext(_ctx, getState());
		enterRule(_localctx, 64, RULE_abilityList);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(470);
			ability();
			setState(475);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(471);
				match(COMMA);
				setState(472);
				ability();
				}
				}
				setState(477);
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
	public static class AbilityContext extends ParserRuleContext {
		public AbilityNameContext abilityName() {
			return getRuleContext(AbilityNameContext.class,0);
		}
		public TerminalNode EQUALS() { return getToken(TTRPGMapParser.EQUALS, 0); }
		public TerminalNode NUMBER() { return getToken(TTRPGMapParser.NUMBER, 0); }
		public AbilityContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_ability; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterAbility(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitAbility(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitAbility(this);
			else return visitor.visitChildren(this);
		}
	}

	public final AbilityContext ability() throws RecognitionException {
		AbilityContext _localctx = new AbilityContext(_ctx, getState());
		enterRule(_localctx, 66, RULE_ability);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(478);
			abilityName();
			setState(479);
			match(EQUALS);
			setState(480);
			match(NUMBER);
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
	public static class AbilityNameContext extends ParserRuleContext {
		public TerminalNode STR() { return getToken(TTRPGMapParser.STR, 0); }
		public TerminalNode DEX() { return getToken(TTRPGMapParser.DEX, 0); }
		public TerminalNode CON() { return getToken(TTRPGMapParser.CON, 0); }
		public TerminalNode INT() { return getToken(TTRPGMapParser.INT, 0); }
		public TerminalNode WIS() { return getToken(TTRPGMapParser.WIS, 0); }
		public TerminalNode CHA() { return getToken(TTRPGMapParser.CHA, 0); }
		public AbilityNameContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_abilityName; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterAbilityName(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitAbilityName(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitAbilityName(this);
			else return visitor.visitChildren(this);
		}
	}

	public final AbilityNameContext abilityName() throws RecognitionException {
		AbilityNameContext _localctx = new AbilityNameContext(_ctx, getState());
		enterRule(_localctx, 68, RULE_abilityName);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(482);
			_la = _input.LA(1);
			if ( !(((((_la - 110)) & ~0x3f) == 0 && ((1L << (_la - 110)) & 63L) != 0)) ) {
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
	public static class SavesContext extends ParserRuleContext {
		public TerminalNode SAVES_LITERAL() { return getToken(TTRPGMapParser.SAVES_LITERAL, 0); }
		public TerminalNode LBRACK() { return getToken(TTRPGMapParser.LBRACK, 0); }
		public SaveListContext saveList() {
			return getRuleContext(SaveListContext.class,0);
		}
		public TerminalNode RBRACK() { return getToken(TTRPGMapParser.RBRACK, 0); }
		public SavesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_saves; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSaves(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSaves(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSaves(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SavesContext saves() throws RecognitionException {
		SavesContext _localctx = new SavesContext(_ctx, getState());
		enterRule(_localctx, 70, RULE_saves);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(484);
			match(SAVES_LITERAL);
			setState(485);
			match(LBRACK);
			setState(486);
			saveList();
			setState(487);
			match(RBRACK);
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
	public static class SaveListContext extends ParserRuleContext {
		public List<SaveContext> save() {
			return getRuleContexts(SaveContext.class);
		}
		public SaveContext save(int i) {
			return getRuleContext(SaveContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public SaveListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_saveList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSaveList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSaveList(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSaveList(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SaveListContext saveList() throws RecognitionException {
		SaveListContext _localctx = new SaveListContext(_ctx, getState());
		enterRule(_localctx, 72, RULE_saveList);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(489);
			save();
			setState(494);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(490);
				match(COMMA);
				setState(491);
				save();
				}
				}
				setState(496);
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
	public static class SaveContext extends ParserRuleContext {
		public SaveTypeContext saveType() {
			return getRuleContext(SaveTypeContext.class,0);
		}
		public TerminalNode PLUS() { return getToken(TTRPGMapParser.PLUS, 0); }
		public TerminalNode NUMBER() { return getToken(TTRPGMapParser.NUMBER, 0); }
		public SaveContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_save; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSave(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSave(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSave(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SaveContext save() throws RecognitionException {
		SaveContext _localctx = new SaveContext(_ctx, getState());
		enterRule(_localctx, 74, RULE_save);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(497);
			saveType();
			setState(498);
			match(PLUS);
			setState(499);
			match(NUMBER);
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
	public static class SaveTypeContext extends ParserRuleContext {
		public TerminalNode FORT() { return getToken(TTRPGMapParser.FORT, 0); }
		public TerminalNode REF() { return getToken(TTRPGMapParser.REF, 0); }
		public TerminalNode WILL() { return getToken(TTRPGMapParser.WILL, 0); }
		public SaveTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_saveType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSaveType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSaveType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSaveType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SaveTypeContext saveType() throws RecognitionException {
		SaveTypeContext _localctx = new SaveTypeContext(_ctx, getState());
		enterRule(_localctx, 76, RULE_saveType);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(501);
			_la = _input.LA(1);
			if ( !(((((_la - 116)) & ~0x3f) == 0 && ((1L << (_la - 116)) & 7L) != 0)) ) {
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
	public static class SpeedContext extends ParserRuleContext {
		public TerminalNode SPEED_LITERAL() { return getToken(TTRPGMapParser.SPEED_LITERAL, 0); }
		public SpeedListContext speedList() {
			return getRuleContext(SpeedListContext.class,0);
		}
		public SpeedContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_speed; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSpeed(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSpeed(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSpeed(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SpeedContext speed() throws RecognitionException {
		SpeedContext _localctx = new SpeedContext(_ctx, getState());
		enterRule(_localctx, 78, RULE_speed);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(503);
			match(SPEED_LITERAL);
			setState(504);
			speedList();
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
	public static class SpeedListContext extends ParserRuleContext {
		public List<SpeedEntryContext> speedEntry() {
			return getRuleContexts(SpeedEntryContext.class);
		}
		public SpeedEntryContext speedEntry(int i) {
			return getRuleContext(SpeedEntryContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public SpeedListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_speedList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSpeedList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSpeedList(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSpeedList(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SpeedListContext speedList() throws RecognitionException {
		SpeedListContext _localctx = new SpeedListContext(_ctx, getState());
		enterRule(_localctx, 80, RULE_speedList);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(506);
			speedEntry();
			setState(511);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,13,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(507);
					match(COMMA);
					setState(508);
					speedEntry();
					}
					} 
				}
				setState(513);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,13,_ctx);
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
	public static class SpeedEntryContext extends ParserRuleContext {
		public TerminalNode NUMBER() { return getToken(TTRPGMapParser.NUMBER, 0); }
		public SpeedTypeContext speedType() {
			return getRuleContext(SpeedTypeContext.class,0);
		}
		public SpeedEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_speedEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSpeedEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSpeedEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSpeedEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SpeedEntryContext speedEntry() throws RecognitionException {
		SpeedEntryContext _localctx = new SpeedEntryContext(_ctx, getState());
		enterRule(_localctx, 82, RULE_speedEntry);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(514);
			match(NUMBER);
			setState(516);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (((((_la - 119)) & ~0x3f) == 0 && ((1L << (_la - 119)) & 31L) != 0)) {
				{
				setState(515);
				speedType();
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
	public static class SpeedTypeContext extends ParserRuleContext {
		public TerminalNode FT() { return getToken(TTRPGMapParser.FT, 0); }
		public TerminalNode FLY() { return getToken(TTRPGMapParser.FLY, 0); }
		public TerminalNode SWIM() { return getToken(TTRPGMapParser.SWIM, 0); }
		public TerminalNode BURROW() { return getToken(TTRPGMapParser.BURROW, 0); }
		public TerminalNode CLIMB() { return getToken(TTRPGMapParser.CLIMB, 0); }
		public SpeedTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_speedType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSpeedType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSpeedType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSpeedType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SpeedTypeContext speedType() throws RecognitionException {
		SpeedTypeContext _localctx = new SpeedTypeContext(_ctx, getState());
		enterRule(_localctx, 84, RULE_speedType);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(518);
			_la = _input.LA(1);
			if ( !(((((_la - 119)) & ~0x3f) == 0 && ((1L << (_la - 119)) & 31L) != 0)) ) {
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
	public static class HitDiceContext extends ParserRuleContext {
		public TerminalNode HD_LITERAL() { return getToken(TTRPGMapParser.HD_LITERAL, 0); }
		public HdListContext hdList() {
			return getRuleContext(HdListContext.class,0);
		}
		public HitDiceContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_hitDice; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterHitDice(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitHitDice(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitHitDice(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HitDiceContext hitDice() throws RecognitionException {
		HitDiceContext _localctx = new HitDiceContext(_ctx, getState());
		enterRule(_localctx, 86, RULE_hitDice);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(520);
			match(HD_LITERAL);
			setState(521);
			hdList();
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
	public static class HdListContext extends ParserRuleContext {
		public List<HdEntryContext> hdEntry() {
			return getRuleContexts(HdEntryContext.class);
		}
		public HdEntryContext hdEntry(int i) {
			return getRuleContext(HdEntryContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public HdListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_hdList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterHdList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitHdList(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitHdList(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HdListContext hdList() throws RecognitionException {
		HdListContext _localctx = new HdListContext(_ctx, getState());
		enterRule(_localctx, 88, RULE_hdList);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(523);
			hdEntry();
			setState(528);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,15,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(524);
					match(COMMA);
					setState(525);
					hdEntry();
					}
					} 
				}
				setState(530);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,15,_ctx);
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
	public static class HdEntryContext extends ParserRuleContext {
		public List<TerminalNode> NUMBER() { return getTokens(TTRPGMapParser.NUMBER); }
		public TerminalNode NUMBER(int i) {
			return getToken(TTRPGMapParser.NUMBER, i);
		}
		public TerminalNode D() { return getToken(TTRPGMapParser.D, 0); }
		public TerminalNode PLUS() { return getToken(TTRPGMapParser.PLUS, 0); }
		public TerminalNode MINUS() { return getToken(TTRPGMapParser.MINUS, 0); }
		public HdEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_hdEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterHdEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitHdEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitHdEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final HdEntryContext hdEntry() throws RecognitionException {
		HdEntryContext _localctx = new HdEntryContext(_ctx, getState());
		enterRule(_localctx, 90, RULE_hdEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(531);
			match(NUMBER);
			setState(532);
			match(D);
			setState(533);
			match(NUMBER);
			setState(538);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case PLUS:
				{
				setState(534);
				match(PLUS);
				setState(535);
				match(NUMBER);
				}
				break;
			case MINUS:
				{
				setState(536);
				match(MINUS);
				setState(537);
				match(NUMBER);
				}
				break;
			case COMMA:
			case NEWLINE:
				break;
			default:
				break;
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
	public static class SkillsContext extends ParserRuleContext {
		public TerminalNode SKILLS_LITERAL() { return getToken(TTRPGMapParser.SKILLS_LITERAL, 0); }
		public TerminalNode LBRACK() { return getToken(TTRPGMapParser.LBRACK, 0); }
		public SkillListContext skillList() {
			return getRuleContext(SkillListContext.class,0);
		}
		public TerminalNode RBRACK() { return getToken(TTRPGMapParser.RBRACK, 0); }
		public SkillsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_skills; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSkills(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSkills(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSkills(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SkillsContext skills() throws RecognitionException {
		SkillsContext _localctx = new SkillsContext(_ctx, getState());
		enterRule(_localctx, 92, RULE_skills);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(540);
			match(SKILLS_LITERAL);
			setState(541);
			match(LBRACK);
			setState(542);
			skillList();
			setState(543);
			match(RBRACK);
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
	public static class SkillListContext extends ParserRuleContext {
		public List<SkillEntryContext> skillEntry() {
			return getRuleContexts(SkillEntryContext.class);
		}
		public SkillEntryContext skillEntry(int i) {
			return getRuleContext(SkillEntryContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public SkillListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_skillList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSkillList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSkillList(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSkillList(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SkillListContext skillList() throws RecognitionException {
		SkillListContext _localctx = new SkillListContext(_ctx, getState());
		enterRule(_localctx, 94, RULE_skillList);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(545);
			skillEntry();
			setState(550);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(546);
				match(COMMA);
				setState(547);
				skillEntry();
				}
				}
				setState(552);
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
	public static class SkillEntryContext extends ParserRuleContext {
		public TerminalNode STRING() { return getToken(TTRPGMapParser.STRING, 0); }
		public TerminalNode PLUS() { return getToken(TTRPGMapParser.PLUS, 0); }
		public TerminalNode NUMBER() { return getToken(TTRPGMapParser.NUMBER, 0); }
		public SkillEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_skillEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSkillEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSkillEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSkillEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SkillEntryContext skillEntry() throws RecognitionException {
		SkillEntryContext _localctx = new SkillEntryContext(_ctx, getState());
		enterRule(_localctx, 96, RULE_skillEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(553);
			match(STRING);
			setState(554);
			match(PLUS);
			setState(555);
			match(NUMBER);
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
	public static class SensesContext extends ParserRuleContext {
		public TerminalNode SENSES_LITERAL() { return getToken(TTRPGMapParser.SENSES_LITERAL, 0); }
		public TerminalNode STRING() { return getToken(TTRPGMapParser.STRING, 0); }
		public SensesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_senses; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSenses(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSenses(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSenses(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SensesContext senses() throws RecognitionException {
		SensesContext _localctx = new SensesContext(_ctx, getState());
		enterRule(_localctx, 98, RULE_senses);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(557);
			match(SENSES_LITERAL);
			setState(558);
			match(STRING);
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
	public static class LanguagesContext extends ParserRuleContext {
		public TerminalNode LANGUAGES_LITERAL() { return getToken(TTRPGMapParser.LANGUAGES_LITERAL, 0); }
		public TerminalNode LBRACK() { return getToken(TTRPGMapParser.LBRACK, 0); }
		public LangListContext langList() {
			return getRuleContext(LangListContext.class,0);
		}
		public TerminalNode RBRACK() { return getToken(TTRPGMapParser.RBRACK, 0); }
		public LanguagesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_languages; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterLanguages(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitLanguages(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitLanguages(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LanguagesContext languages() throws RecognitionException {
		LanguagesContext _localctx = new LanguagesContext(_ctx, getState());
		enterRule(_localctx, 100, RULE_languages);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(560);
			match(LANGUAGES_LITERAL);
			setState(561);
			match(LBRACK);
			setState(562);
			langList();
			setState(563);
			match(RBRACK);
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
	public static class LangListContext extends ParserRuleContext {
		public List<TerminalNode> STRING() { return getTokens(TTRPGMapParser.STRING); }
		public TerminalNode STRING(int i) {
			return getToken(TTRPGMapParser.STRING, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public LangListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_langList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterLangList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitLangList(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitLangList(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LangListContext langList() throws RecognitionException {
		LangListContext _localctx = new LangListContext(_ctx, getState());
		enterRule(_localctx, 102, RULE_langList);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(565);
			match(STRING);
			setState(570);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(566);
				match(COMMA);
				setState(567);
				match(STRING);
				}
				}
				setState(572);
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
	public static class ImmunitiesContext extends ParserRuleContext {
		public TerminalNode IMMUNE_LITERAL() { return getToken(TTRPGMapParser.IMMUNE_LITERAL, 0); }
		public TerminalNode LBRACK() { return getToken(TTRPGMapParser.LBRACK, 0); }
		public DamageTypeListContext damageTypeList() {
			return getRuleContext(DamageTypeListContext.class,0);
		}
		public TerminalNode RBRACK() { return getToken(TTRPGMapParser.RBRACK, 0); }
		public ImmunitiesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_immunities; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterImmunities(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitImmunities(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitImmunities(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ImmunitiesContext immunities() throws RecognitionException {
		ImmunitiesContext _localctx = new ImmunitiesContext(_ctx, getState());
		enterRule(_localctx, 104, RULE_immunities);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(573);
			match(IMMUNE_LITERAL);
			setState(574);
			match(LBRACK);
			setState(575);
			damageTypeList();
			setState(576);
			match(RBRACK);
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
	public static class ResistancesContext extends ParserRuleContext {
		public TerminalNode RESIST_LITERAL() { return getToken(TTRPGMapParser.RESIST_LITERAL, 0); }
		public TerminalNode LBRACK() { return getToken(TTRPGMapParser.LBRACK, 0); }
		public DamageTypeListContext damageTypeList() {
			return getRuleContext(DamageTypeListContext.class,0);
		}
		public TerminalNode RBRACK() { return getToken(TTRPGMapParser.RBRACK, 0); }
		public ResistancesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_resistances; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterResistances(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitResistances(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitResistances(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ResistancesContext resistances() throws RecognitionException {
		ResistancesContext _localctx = new ResistancesContext(_ctx, getState());
		enterRule(_localctx, 106, RULE_resistances);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(578);
			match(RESIST_LITERAL);
			setState(579);
			match(LBRACK);
			setState(580);
			damageTypeList();
			setState(581);
			match(RBRACK);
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
	public static class VulnerabilitiesContext extends ParserRuleContext {
		public TerminalNode VULNERABLE_LITERAL() { return getToken(TTRPGMapParser.VULNERABLE_LITERAL, 0); }
		public TerminalNode LBRACK() { return getToken(TTRPGMapParser.LBRACK, 0); }
		public DamageTypeListContext damageTypeList() {
			return getRuleContext(DamageTypeListContext.class,0);
		}
		public TerminalNode RBRACK() { return getToken(TTRPGMapParser.RBRACK, 0); }
		public VulnerabilitiesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_vulnerabilities; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterVulnerabilities(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitVulnerabilities(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitVulnerabilities(this);
			else return visitor.visitChildren(this);
		}
	}

	public final VulnerabilitiesContext vulnerabilities() throws RecognitionException {
		VulnerabilitiesContext _localctx = new VulnerabilitiesContext(_ctx, getState());
		enterRule(_localctx, 108, RULE_vulnerabilities);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(583);
			match(VULNERABLE_LITERAL);
			setState(584);
			match(LBRACK);
			setState(585);
			damageTypeList();
			setState(586);
			match(RBRACK);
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
	public static class DamageTypeListContext extends ParserRuleContext {
		public List<DamageTypeContext> damageType() {
			return getRuleContexts(DamageTypeContext.class);
		}
		public DamageTypeContext damageType(int i) {
			return getRuleContext(DamageTypeContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public DamageTypeListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_damageTypeList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterDamageTypeList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitDamageTypeList(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitDamageTypeList(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DamageTypeListContext damageTypeList() throws RecognitionException {
		DamageTypeListContext _localctx = new DamageTypeListContext(_ctx, getState());
		enterRule(_localctx, 110, RULE_damageTypeList);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(588);
			damageType();
			setState(593);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(589);
				match(COMMA);
				setState(590);
				damageType();
				}
				}
				setState(595);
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
	public static class DamageTypeContext extends ParserRuleContext {
		public TerminalNode SLASHING() { return getToken(TTRPGMapParser.SLASHING, 0); }
		public TerminalNode PIERCING() { return getToken(TTRPGMapParser.PIERCING, 0); }
		public TerminalNode BLUDGEONING() { return getToken(TTRPGMapParser.BLUDGEONING, 0); }
		public TerminalNode FIRE() { return getToken(TTRPGMapParser.FIRE, 0); }
		public TerminalNode COLD() { return getToken(TTRPGMapParser.COLD, 0); }
		public TerminalNode LIGHTNING() { return getToken(TTRPGMapParser.LIGHTNING, 0); }
		public TerminalNode THUNDER() { return getToken(TTRPGMapParser.THUNDER, 0); }
		public TerminalNode POISON() { return getToken(TTRPGMapParser.POISON, 0); }
		public TerminalNode ACID() { return getToken(TTRPGMapParser.ACID, 0); }
		public TerminalNode PSYCHIC() { return getToken(TTRPGMapParser.PSYCHIC, 0); }
		public TerminalNode NECROTIC() { return getToken(TTRPGMapParser.NECROTIC, 0); }
		public TerminalNode RADIANT() { return getToken(TTRPGMapParser.RADIANT, 0); }
		public TerminalNode FORCE() { return getToken(TTRPGMapParser.FORCE, 0); }
		public DamageTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_damageType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterDamageType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitDamageType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitDamageType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final DamageTypeContext damageType() throws RecognitionException {
		DamageTypeContext _localctx = new DamageTypeContext(_ctx, getState());
		enterRule(_localctx, 112, RULE_damageType);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(596);
			_la = _input.LA(1);
			if ( !(((((_la - 124)) & ~0x3f) == 0 && ((1L << (_la - 124)) & 8191L) != 0)) ) {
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
	public static class TraitsContext extends ParserRuleContext {
		public TerminalNode TRAITS_LITERAL() { return getToken(TTRPGMapParser.TRAITS_LITERAL, 0); }
		public TerminalNode LBRACK() { return getToken(TTRPGMapParser.LBRACK, 0); }
		public TraitListContext traitList() {
			return getRuleContext(TraitListContext.class,0);
		}
		public TerminalNode RBRACK() { return getToken(TTRPGMapParser.RBRACK, 0); }
		public TraitsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_traits; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTraits(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTraits(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTraits(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TraitsContext traits() throws RecognitionException {
		TraitsContext _localctx = new TraitsContext(_ctx, getState());
		enterRule(_localctx, 114, RULE_traits);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(598);
			match(TRAITS_LITERAL);
			setState(599);
			match(LBRACK);
			setState(600);
			traitList();
			setState(601);
			match(RBRACK);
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
	public static class TraitListContext extends ParserRuleContext {
		public List<TerminalNode> STRING() { return getTokens(TTRPGMapParser.STRING); }
		public TerminalNode STRING(int i) {
			return getToken(TTRPGMapParser.STRING, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public TraitListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_traitList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTraitList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTraitList(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTraitList(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TraitListContext traitList() throws RecognitionException {
		TraitListContext _localctx = new TraitListContext(_ctx, getState());
		enterRule(_localctx, 116, RULE_traitList);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(603);
			match(STRING);
			setState(608);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(604);
				match(COMMA);
				setState(605);
				match(STRING);
				}
				}
				setState(610);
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
	public static class ActionsContext extends ParserRuleContext {
		public TerminalNode ACTIONS_LITERAL() { return getToken(TTRPGMapParser.ACTIONS_LITERAL, 0); }
		public TerminalNode LBRACK() { return getToken(TTRPGMapParser.LBRACK, 0); }
		public ActionListContext actionList() {
			return getRuleContext(ActionListContext.class,0);
		}
		public TerminalNode RBRACK() { return getToken(TTRPGMapParser.RBRACK, 0); }
		public ActionsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_actions; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterActions(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitActions(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitActions(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ActionsContext actions() throws RecognitionException {
		ActionsContext _localctx = new ActionsContext(_ctx, getState());
		enterRule(_localctx, 118, RULE_actions);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(611);
			match(ACTIONS_LITERAL);
			setState(612);
			match(LBRACK);
			setState(613);
			actionList();
			setState(614);
			match(RBRACK);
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
	public static class ActionListContext extends ParserRuleContext {
		public List<TerminalNode> STRING() { return getTokens(TTRPGMapParser.STRING); }
		public TerminalNode STRING(int i) {
			return getToken(TTRPGMapParser.STRING, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public ActionListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_actionList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterActionList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitActionList(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitActionList(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ActionListContext actionList() throws RecognitionException {
		ActionListContext _localctx = new ActionListContext(_ctx, getState());
		enterRule(_localctx, 120, RULE_actionList);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(616);
			match(STRING);
			setState(621);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(617);
				match(COMMA);
				setState(618);
				match(STRING);
				}
				}
				setState(623);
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
	public static class ReactionsContext extends ParserRuleContext {
		public TerminalNode REACTIONS_LITERAL() { return getToken(TTRPGMapParser.REACTIONS_LITERAL, 0); }
		public TerminalNode LBRACK() { return getToken(TTRPGMapParser.LBRACK, 0); }
		public ReactionListContext reactionList() {
			return getRuleContext(ReactionListContext.class,0);
		}
		public TerminalNode RBRACK() { return getToken(TTRPGMapParser.RBRACK, 0); }
		public ReactionsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_reactions; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterReactions(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitReactions(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitReactions(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ReactionsContext reactions() throws RecognitionException {
		ReactionsContext _localctx = new ReactionsContext(_ctx, getState());
		enterRule(_localctx, 122, RULE_reactions);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(624);
			match(REACTIONS_LITERAL);
			setState(625);
			match(LBRACK);
			setState(626);
			reactionList();
			setState(627);
			match(RBRACK);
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
	public static class ReactionListContext extends ParserRuleContext {
		public List<TerminalNode> STRING() { return getTokens(TTRPGMapParser.STRING); }
		public TerminalNode STRING(int i) {
			return getToken(TTRPGMapParser.STRING, i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public ReactionListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_reactionList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterReactionList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitReactionList(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitReactionList(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ReactionListContext reactionList() throws RecognitionException {
		ReactionListContext _localctx = new ReactionListContext(_ctx, getState());
		enterRule(_localctx, 124, RULE_reactionList);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(629);
			match(STRING);
			setState(634);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(630);
				match(COMMA);
				setState(631);
				match(STRING);
				}
				}
				setState(636);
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
	public static class LegendaryActionsContext extends ParserRuleContext {
		public TerminalNode LEGENDARY_LITERAL() { return getToken(TTRPGMapParser.LEGENDARY_LITERAL, 0); }
		public TerminalNode NUMBER() { return getToken(TTRPGMapParser.NUMBER, 0); }
		public LegendaryActionsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_legendaryActions; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterLegendaryActions(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitLegendaryActions(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitLegendaryActions(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LegendaryActionsContext legendaryActions() throws RecognitionException {
		LegendaryActionsContext _localctx = new LegendaryActionsContext(_ctx, getState());
		enterRule(_localctx, 126, RULE_legendaryActions);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(637);
			match(LEGENDARY_LITERAL);
			setState(638);
			match(NUMBER);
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
	public static class BonusesContext extends ParserRuleContext {
		public TerminalNode BONUSES_LITERAL() { return getToken(TTRPGMapParser.BONUSES_LITERAL, 0); }
		public TerminalNode LBRACK() { return getToken(TTRPGMapParser.LBRACK, 0); }
		public BonusListContext bonusList() {
			return getRuleContext(BonusListContext.class,0);
		}
		public TerminalNode RBRACK() { return getToken(TTRPGMapParser.RBRACK, 0); }
		public BonusesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_bonuses; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterBonuses(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitBonuses(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitBonuses(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BonusesContext bonuses() throws RecognitionException {
		BonusesContext _localctx = new BonusesContext(_ctx, getState());
		enterRule(_localctx, 128, RULE_bonuses);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(640);
			match(BONUSES_LITERAL);
			setState(641);
			match(LBRACK);
			setState(642);
			bonusList();
			setState(643);
			match(RBRACK);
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
	public static class BonusListContext extends ParserRuleContext {
		public List<BonusEntryContext> bonusEntry() {
			return getRuleContexts(BonusEntryContext.class);
		}
		public BonusEntryContext bonusEntry(int i) {
			return getRuleContext(BonusEntryContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public BonusListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_bonusList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterBonusList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitBonusList(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitBonusList(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BonusListContext bonusList() throws RecognitionException {
		BonusListContext _localctx = new BonusListContext(_ctx, getState());
		enterRule(_localctx, 130, RULE_bonusList);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(645);
			bonusEntry();
			setState(650);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(646);
				match(COMMA);
				setState(647);
				bonusEntry();
				}
				}
				setState(652);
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
	public static class BonusEntryContext extends ParserRuleContext {
		public BonusTypeContext bonusType() {
			return getRuleContext(BonusTypeContext.class,0);
		}
		public TerminalNode EQUALS() { return getToken(TTRPGMapParser.EQUALS, 0); }
		public TerminalNode NUMBER() { return getToken(TTRPGMapParser.NUMBER, 0); }
		public BonusEntryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_bonusEntry; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterBonusEntry(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitBonusEntry(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitBonusEntry(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BonusEntryContext bonusEntry() throws RecognitionException {
		BonusEntryContext _localctx = new BonusEntryContext(_ctx, getState());
		enterRule(_localctx, 132, RULE_bonusEntry);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(653);
			bonusType();
			setState(654);
			match(EQUALS);
			setState(655);
			match(NUMBER);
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
	public static class BonusTypeContext extends ParserRuleContext {
		public TerminalNode ATTACK() { return getToken(TTRPGMapParser.ATTACK, 0); }
		public TerminalNode DAMAGE() { return getToken(TTRPGMapParser.DAMAGE, 0); }
		public TerminalNode INITIATIVE() { return getToken(TTRPGMapParser.INITIATIVE, 0); }
		public TerminalNode NATURAL_ARMOR() { return getToken(TTRPGMapParser.NATURAL_ARMOR, 0); }
		public BonusTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_bonusType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterBonusType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitBonusType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitBonusType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BonusTypeContext bonusType() throws RecognitionException {
		BonusTypeContext _localctx = new BonusTypeContext(_ctx, getState());
		enterRule(_localctx, 134, RULE_bonusType);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(657);
			_la = _input.LA(1);
			if ( !(((((_la - 137)) & ~0x3f) == 0 && ((1L << (_la - 137)) & 15L) != 0)) ) {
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
	public static class InitiativeContext extends ParserRuleContext {
		public TerminalNode INIT_LITERAL() { return getToken(TTRPGMapParser.INIT_LITERAL, 0); }
		public TerminalNode NUMBER() { return getToken(TTRPGMapParser.NUMBER, 0); }
		public InitiativeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_initiative; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterInitiative(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitInitiative(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitInitiative(this);
			else return visitor.visitChildren(this);
		}
	}

	public final InitiativeContext initiative() throws RecognitionException {
		InitiativeContext _localctx = new InitiativeContext(_ctx, getState());
		enterRule(_localctx, 136, RULE_initiative);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(659);
			match(INIT_LITERAL);
			setState(660);
			match(NUMBER);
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
	public static class EntitiesContext extends ParserRuleContext {
		public TerminalNode ENTITIES_SECTION() { return getToken(TTRPGMapParser.ENTITIES_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<EntityLineContext> entityLine() {
			return getRuleContexts(EntityLineContext.class);
		}
		public EntityLineContext entityLine(int i) {
			return getRuleContext(EntityLineContext.class,i);
		}
		public EntitiesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entities; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntities(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntities(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntities(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntitiesContext entities() throws RecognitionException {
		EntitiesContext _localctx = new EntitiesContext(_ctx, getState());
		enterRule(_localctx, 138, RULE_entities);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(662);
			match(ENTITIES_SECTION);
			setState(663);
			match(NEWLINE);
			setState(667);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==ID) {
				{
				{
				setState(664);
				entityLine();
				}
				}
				setState(669);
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
	public static class EntityLineContext extends ParserRuleContext {
		public EntityPlacementSimpleContext entityPlacementSimple() {
			return getRuleContext(EntityPlacementSimpleContext.class,0);
		}
		public EntityPlacementDetailedContext entityPlacementDetailed() {
			return getRuleContext(EntityPlacementDetailedContext.class,0);
		}
		public EntityLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityLineContext entityLine() throws RecognitionException {
		EntityLineContext _localctx = new EntityLineContext(_ctx, getState());
		enterRule(_localctx, 140, RULE_entityLine);
		try {
			setState(672);
			_errHandler.sync(this);
			switch ( getInterpreter().adaptivePredict(_input,25,_ctx) ) {
			case 1:
				enterOuterAlt(_localctx, 1);
				{
				setState(670);
				entityPlacementSimple();
				}
				break;
			case 2:
				enterOuterAlt(_localctx, 2);
				{
				setState(671);
				entityPlacementDetailed();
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
	public static class EntityPlacementSimpleContext extends ParserRuleContext {
		public EntityIdContext entityId() {
			return getRuleContext(EntityIdContext.class,0);
		}
		public TerminalNode COLON() { return getToken(TTRPGMapParser.COLON, 0); }
		public PositionContext position() {
			return getRuleContext(PositionContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public EntityPlacementSimpleContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityPlacementSimple; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityPlacementSimple(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityPlacementSimple(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityPlacementSimple(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityPlacementSimpleContext entityPlacementSimple() throws RecognitionException {
		EntityPlacementSimpleContext _localctx = new EntityPlacementSimpleContext(_ctx, getState());
		enterRule(_localctx, 142, RULE_entityPlacementSimple);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(674);
			entityId();
			setState(675);
			match(COLON);
			setState(676);
			position();
			setState(677);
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
	public static class EntityPlacementDetailedContext extends ParserRuleContext {
		public EntityIdContext entityId() {
			return getRuleContext(EntityIdContext.class,0);
		}
		public TerminalNode COLON() { return getToken(TTRPGMapParser.COLON, 0); }
		public PositionContext position() {
			return getRuleContext(PositionContext.class,0);
		}
		public EntityRefContext entityRef() {
			return getRuleContext(EntityRefContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public EntityInstancePropsContext entityInstanceProps() {
			return getRuleContext(EntityInstancePropsContext.class,0);
		}
		public EntityPlacementDetailedContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityPlacementDetailed; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityPlacementDetailed(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityPlacementDetailed(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityPlacementDetailed(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityPlacementDetailedContext entityPlacementDetailed() throws RecognitionException {
		EntityPlacementDetailedContext _localctx = new EntityPlacementDetailedContext(_ctx, getState());
		enterRule(_localctx, 144, RULE_entityPlacementDetailed);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(679);
			entityId();
			setState(680);
			match(COLON);
			setState(681);
			position();
			setState(682);
			entityRef();
			setState(684);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (((((_la - 35)) & ~0x3f) == 0 && ((1L << (_la - 35)) & 266808066049L) != 0) || _la==ID) {
				{
				setState(683);
				entityInstanceProps();
				}
			}

			setState(686);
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
	public static class EntityIdContext extends ParserRuleContext {
		public TerminalNode ID() { return getToken(TTRPGMapParser.ID, 0); }
		public EntityIdContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityId; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityId(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityId(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityId(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityIdContext entityId() throws RecognitionException {
		EntityIdContext _localctx = new EntityIdContext(_ctx, getState());
		enterRule(_localctx, 146, RULE_entityId);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(688);
			match(ID);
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
	public static class PositionContext extends ParserRuleContext {
		public List<TerminalNode> NUM() { return getTokens(TTRPGMapParser.NUM); }
		public TerminalNode NUM(int i) {
			return getToken(TTRPGMapParser.NUM, i);
		}
		public TerminalNode COMMA() { return getToken(TTRPGMapParser.COMMA, 0); }
		public PositionContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_position; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterPosition(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitPosition(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitPosition(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PositionContext position() throws RecognitionException {
		PositionContext _localctx = new PositionContext(_ctx, getState());
		enterRule(_localctx, 148, RULE_position);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(690);
			match(NUM);
			setState(691);
			match(COMMA);
			setState(692);
			match(NUM);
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
	public static class EntityRefContext extends ParserRuleContext {
		public TerminalNode STAT_LITERAL() { return getToken(TTRPGMapParser.STAT_LITERAL, 0); }
		public EntityStatIdContext entityStatId() {
			return getRuleContext(EntityStatIdContext.class,0);
		}
		public TerminalNode CR_LITERAL() { return getToken(TTRPGMapParser.CR_LITERAL, 0); }
		public CrValueContext crValue() {
			return getRuleContext(CrValueContext.class,0);
		}
		public TerminalNode NPC_LITERAL() { return getToken(TTRPGMapParser.NPC_LITERAL, 0); }
		public TerminalNode NUMBER() { return getToken(TTRPGMapParser.NUMBER, 0); }
		public EntityRefContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityRef; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityRef(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityRef(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityRef(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityRefContext entityRef() throws RecognitionException {
		EntityRefContext _localctx = new EntityRefContext(_ctx, getState());
		enterRule(_localctx, 150, RULE_entityRef);
		try {
			setState(700);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case STAT_LITERAL:
				enterOuterAlt(_localctx, 1);
				{
				setState(694);
				match(STAT_LITERAL);
				setState(695);
				entityStatId();
				}
				break;
			case CR_LITERAL:
				enterOuterAlt(_localctx, 2);
				{
				setState(696);
				match(CR_LITERAL);
				setState(697);
				crValue();
				}
				break;
			case NPC_LITERAL:
				enterOuterAlt(_localctx, 3);
				{
				setState(698);
				match(NPC_LITERAL);
				setState(699);
				match(NUMBER);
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
	public static class EntityInstancePropsContext extends ParserRuleContext {
		public List<EntityInstancePropContext> entityInstanceProp() {
			return getRuleContexts(EntityInstancePropContext.class);
		}
		public EntityInstancePropContext entityInstanceProp(int i) {
			return getRuleContext(EntityInstancePropContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public EntityInstancePropsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityInstanceProps; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityInstanceProps(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityInstanceProps(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityInstanceProps(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityInstancePropsContext entityInstanceProps() throws RecognitionException {
		EntityInstancePropsContext _localctx = new EntityInstancePropsContext(_ctx, getState());
		enterRule(_localctx, 152, RULE_entityInstanceProps);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			{
			setState(702);
			entityInstanceProp();
			setState(707);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(703);
				match(COMMA);
				setState(704);
				entityInstanceProp();
				}
				}
				setState(709);
				_errHandler.sync(this);
				_la = _input.LA(1);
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
	public static class EntityInstancePropContext extends ParserRuleContext {
		public TerminalNode NAME_LITERAL() { return getToken(TTRPGMapParser.NAME_LITERAL, 0); }
		public TerminalNode STRING() { return getToken(TTRPGMapParser.STRING, 0); }
		public TerminalNode HP_LITERAL() { return getToken(TTRPGMapParser.HP_LITERAL, 0); }
		public TerminalNode NUMBER() { return getToken(TTRPGMapParser.NUMBER, 0); }
		public TerminalNode MAX_HP_LITERAL() { return getToken(TTRPGMapParser.MAX_HP_LITERAL, 0); }
		public TerminalNode STATUS_LITERAL() { return getToken(TTRPGMapParser.STATUS_LITERAL, 0); }
		public EntityStatusContext entityStatus() {
			return getRuleContext(EntityStatusContext.class,0);
		}
		public TerminalNode FACTION_LITERAL() { return getToken(TTRPGMapParser.FACTION_LITERAL, 0); }
		public TerminalNode ATTITUDE_LITERAL() { return getToken(TTRPGMapParser.ATTITUDE_LITERAL, 0); }
		public AttitudeContext attitude() {
			return getRuleContext(AttitudeContext.class,0);
		}
		public PropNameContext propName() {
			return getRuleContext(PropNameContext.class,0);
		}
		public TerminalNode EQUALS() { return getToken(TTRPGMapParser.EQUALS, 0); }
		public PropValueContext propValue() {
			return getRuleContext(PropValueContext.class,0);
		}
		public EntityInstancePropContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityInstanceProp; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityInstanceProp(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityInstanceProp(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityInstanceProp(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityInstancePropContext entityInstanceProp() throws RecognitionException {
		EntityInstancePropContext _localctx = new EntityInstancePropContext(_ctx, getState());
		enterRule(_localctx, 154, RULE_entityInstanceProp);
		try {
			setState(726);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case NAME_LITERAL:
				enterOuterAlt(_localctx, 1);
				{
				setState(710);
				match(NAME_LITERAL);
				setState(711);
				match(STRING);
				}
				break;
			case HP_LITERAL:
				enterOuterAlt(_localctx, 2);
				{
				setState(712);
				match(HP_LITERAL);
				setState(713);
				match(NUMBER);
				}
				break;
			case MAX_HP_LITERAL:
				enterOuterAlt(_localctx, 3);
				{
				setState(714);
				match(MAX_HP_LITERAL);
				setState(715);
				match(NUMBER);
				}
				break;
			case STATUS_LITERAL:
				enterOuterAlt(_localctx, 4);
				{
				setState(716);
				match(STATUS_LITERAL);
				setState(717);
				entityStatus();
				}
				break;
			case FACTION_LITERAL:
				enterOuterAlt(_localctx, 5);
				{
				setState(718);
				match(FACTION_LITERAL);
				setState(719);
				match(STRING);
				}
				break;
			case ATTITUDE_LITERAL:
				enterOuterAlt(_localctx, 6);
				{
				setState(720);
				match(ATTITUDE_LITERAL);
				setState(721);
				attitude();
				}
				break;
			case EFFECT:
			case COLOR:
			case MOVEMENT_COST:
			case LIQUID:
			case CATEGORY:
			case ID:
				enterOuterAlt(_localctx, 7);
				{
				setState(722);
				propName();
				setState(723);
				match(EQUALS);
				setState(724);
				propValue();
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
	public static class EntityStatusContext extends ParserRuleContext {
		public TerminalNode HEALTHY() { return getToken(TTRPGMapParser.HEALTHY, 0); }
		public TerminalNode WOUNDED() { return getToken(TTRPGMapParser.WOUNDED, 0); }
		public TerminalNode BLOODIED() { return getToken(TTRPGMapParser.BLOODIED, 0); }
		public TerminalNode UNCONSCIOUS() { return getToken(TTRPGMapParser.UNCONSCIOUS, 0); }
		public TerminalNode DEAD() { return getToken(TTRPGMapParser.DEAD, 0); }
		public EntityStatusContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityStatus; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityStatus(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityStatus(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityStatus(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityStatusContext entityStatus() throws RecognitionException {
		EntityStatusContext _localctx = new EntityStatusContext(_ctx, getState());
		enterRule(_localctx, 156, RULE_entityStatus);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(728);
			_la = _input.LA(1);
			if ( !(((((_la - 141)) & ~0x3f) == 0 && ((1L << (_la - 141)) & 31L) != 0)) ) {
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
	public static class AttitudeContext extends ParserRuleContext {
		public TerminalNode HOSTILE() { return getToken(TTRPGMapParser.HOSTILE, 0); }
		public TerminalNode UNFRIENDLY() { return getToken(TTRPGMapParser.UNFRIENDLY, 0); }
		public TerminalNode NEUTRAL() { return getToken(TTRPGMapParser.NEUTRAL, 0); }
		public TerminalNode FRIENDLY() { return getToken(TTRPGMapParser.FRIENDLY, 0); }
		public TerminalNode HELPFUL() { return getToken(TTRPGMapParser.HELPFUL, 0); }
		public AttitudeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_attitude; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterAttitude(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitAttitude(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitAttitude(this);
			else return visitor.visitChildren(this);
		}
	}

	public final AttitudeContext attitude() throws RecognitionException {
		AttitudeContext _localctx = new AttitudeContext(_ctx, getState());
		enterRule(_localctx, 158, RULE_attitude);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(730);
			_la = _input.LA(1);
			if ( !(((((_la - 146)) & ~0x3f) == 0 && ((1L << (_la - 146)) & 31L) != 0)) ) {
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
	public static class EncountersContext extends ParserRuleContext {
		public TerminalNode ENCOUNTERS_SECTION() { return getToken(TTRPGMapParser.ENCOUNTERS_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<EncounterLineContext> encounterLine() {
			return getRuleContexts(EncounterLineContext.class);
		}
		public EncounterLineContext encounterLine(int i) {
			return getRuleContext(EncounterLineContext.class,i);
		}
		public EncountersContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_encounters; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEncounters(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEncounters(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEncounters(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EncountersContext encounters() throws RecognitionException {
		EncountersContext _localctx = new EncountersContext(_ctx, getState());
		enterRule(_localctx, 160, RULE_encounters);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(732);
			match(ENCOUNTERS_SECTION);
			setState(733);
			match(NEWLINE);
			setState(737);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==ID) {
				{
				{
				setState(734);
				encounterLine();
				}
				}
				setState(739);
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
	public static class EncounterLineContext extends ParserRuleContext {
		public EncounterIdContext encounterId() {
			return getRuleContext(EncounterIdContext.class,0);
		}
		public TerminalNode COLON() { return getToken(TTRPGMapParser.COLON, 0); }
		public EncounterDefContext encounterDef() {
			return getRuleContext(EncounterDefContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public EncounterLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_encounterLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEncounterLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEncounterLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEncounterLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EncounterLineContext encounterLine() throws RecognitionException {
		EncounterLineContext _localctx = new EncounterLineContext(_ctx, getState());
		enterRule(_localctx, 162, RULE_encounterLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(740);
			encounterId();
			setState(741);
			match(COLON);
			setState(742);
			encounterDef();
			setState(743);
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
	public static class EncounterIdContext extends ParserRuleContext {
		public TerminalNode ID() { return getToken(TTRPGMapParser.ID, 0); }
		public EncounterIdContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_encounterId; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEncounterId(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEncounterId(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEncounterId(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EncounterIdContext encounterId() throws RecognitionException {
		EncounterIdContext _localctx = new EncounterIdContext(_ctx, getState());
		enterRule(_localctx, 164, RULE_encounterId);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(745);
			match(ID);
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
	public static class EncounterDefContext extends ParserRuleContext {
		public EncounterNameContext encounterName() {
			return getRuleContext(EncounterNameContext.class,0);
		}
		public TerminalNode ENTITIES_LITERAL() { return getToken(TTRPGMapParser.ENTITIES_LITERAL, 0); }
		public TerminalNode LBRACK() { return getToken(TTRPGMapParser.LBRACK, 0); }
		public EntityIdListContext entityIdList() {
			return getRuleContext(EntityIdListContext.class,0);
		}
		public TerminalNode RBRACK() { return getToken(TTRPGMapParser.RBRACK, 0); }
		public EncounterPropsContext encounterProps() {
			return getRuleContext(EncounterPropsContext.class,0);
		}
		public EncounterDefContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_encounterDef; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEncounterDef(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEncounterDef(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEncounterDef(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EncounterDefContext encounterDef() throws RecognitionException {
		EncounterDefContext _localctx = new EncounterDefContext(_ctx, getState());
		enterRule(_localctx, 166, RULE_encounterDef);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(747);
			encounterName();
			setState(748);
			match(ENTITIES_LITERAL);
			setState(749);
			match(LBRACK);
			setState(750);
			entityIdList();
			setState(751);
			match(RBRACK);
			setState(753);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (((((_la - 65)) & ~0x3f) == 0 && ((1L << (_la - 65)) & 7L) != 0)) {
				{
				setState(752);
				encounterProps();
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
	public static class EncounterNameContext extends ParserRuleContext {
		public TerminalNode STRING() { return getToken(TTRPGMapParser.STRING, 0); }
		public EncounterNameContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_encounterName; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEncounterName(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEncounterName(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEncounterName(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EncounterNameContext encounterName() throws RecognitionException {
		EncounterNameContext _localctx = new EncounterNameContext(_ctx, getState());
		enterRule(_localctx, 168, RULE_encounterName);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(755);
			match(STRING);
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
	public static class EntityIdListContext extends ParserRuleContext {
		public List<EntityIdContext> entityId() {
			return getRuleContexts(EntityIdContext.class);
		}
		public EntityIdContext entityId(int i) {
			return getRuleContext(EntityIdContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public EntityIdListContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_entityIdList; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEntityIdList(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEntityIdList(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEntityIdList(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EntityIdListContext entityIdList() throws RecognitionException {
		EntityIdListContext _localctx = new EntityIdListContext(_ctx, getState());
		enterRule(_localctx, 170, RULE_entityIdList);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(757);
			entityId();
			setState(762);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(758);
				match(COMMA);
				setState(759);
				entityId();
				}
				}
				setState(764);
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
	public static class EncounterPropsContext extends ParserRuleContext {
		public List<EncounterPropContext> encounterProp() {
			return getRuleContexts(EncounterPropContext.class);
		}
		public EncounterPropContext encounterProp(int i) {
			return getRuleContext(EncounterPropContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public EncounterPropsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_encounterProps; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEncounterProps(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEncounterProps(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEncounterProps(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EncounterPropsContext encounterProps() throws RecognitionException {
		EncounterPropsContext _localctx = new EncounterPropsContext(_ctx, getState());
		enterRule(_localctx, 172, RULE_encounterProps);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			{
			setState(765);
			encounterProp();
			setState(770);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(766);
				match(COMMA);
				setState(767);
				encounterProp();
				}
				}
				setState(772);
				_errHandler.sync(this);
				_la = _input.LA(1);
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
	public static class EncounterPropContext extends ParserRuleContext {
		public TerminalNode TRIGGER_LITERAL() { return getToken(TTRPGMapParser.TRIGGER_LITERAL, 0); }
		public TriggerTypeContext triggerType() {
			return getRuleContext(TriggerTypeContext.class,0);
		}
		public TerminalNode XP_OVERRIDE_LITERAL() { return getToken(TTRPGMapParser.XP_OVERRIDE_LITERAL, 0); }
		public TerminalNode NUMBER() { return getToken(TTRPGMapParser.NUMBER, 0); }
		public TerminalNode TREASURE_LITERAL() { return getToken(TTRPGMapParser.TREASURE_LITERAL, 0); }
		public TerminalNode STRING() { return getToken(TTRPGMapParser.STRING, 0); }
		public EncounterPropContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_encounterProp; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterEncounterProp(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitEncounterProp(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitEncounterProp(this);
			else return visitor.visitChildren(this);
		}
	}

	public final EncounterPropContext encounterProp() throws RecognitionException {
		EncounterPropContext _localctx = new EncounterPropContext(_ctx, getState());
		enterRule(_localctx, 174, RULE_encounterProp);
		try {
			setState(779);
			_errHandler.sync(this);
			switch (_input.LA(1)) {
			case TRIGGER_LITERAL:
				enterOuterAlt(_localctx, 1);
				{
				setState(773);
				match(TRIGGER_LITERAL);
				setState(774);
				triggerType();
				}
				break;
			case XP_OVERRIDE_LITERAL:
				enterOuterAlt(_localctx, 2);
				{
				setState(775);
				match(XP_OVERRIDE_LITERAL);
				setState(776);
				match(NUMBER);
				}
				break;
			case TREASURE_LITERAL:
				enterOuterAlt(_localctx, 3);
				{
				setState(777);
				match(TREASURE_LITERAL);
				setState(778);
				match(STRING);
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
	public static class TriggerTypeContext extends ParserRuleContext {
		public TerminalNode PROXIMITY() { return getToken(TTRPGMapParser.PROXIMITY, 0); }
		public TerminalNode TIME() { return getToken(TTRPGMapParser.TIME, 0); }
		public TerminalNode EVENT() { return getToken(TTRPGMapParser.EVENT, 0); }
		public TerminalNode ALWAYS() { return getToken(TTRPGMapParser.ALWAYS, 0); }
		public TriggerTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_triggerType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTriggerType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTriggerType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTriggerType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TriggerTypeContext triggerType() throws RecognitionException {
		TriggerTypeContext _localctx = new TriggerTypeContext(_ctx, getState());
		enterRule(_localctx, 176, RULE_triggerType);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(781);
			_la = _input.LA(1);
			if ( !(((((_la - 151)) & ~0x3f) == 0 && ((1L << (_la - 151)) & 15L) != 0)) ) {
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
	public static class TrapsContext extends ParserRuleContext {
		public TerminalNode TRAPS_SECTION() { return getToken(TTRPGMapParser.TRAPS_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<TrapLineContext> trapLine() {
			return getRuleContexts(TrapLineContext.class);
		}
		public TrapLineContext trapLine(int i) {
			return getRuleContext(TrapLineContext.class,i);
		}
		public TrapsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_traps; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTraps(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTraps(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTraps(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TrapsContext traps() throws RecognitionException {
		TrapsContext _localctx = new TrapsContext(_ctx, getState());
		enterRule(_localctx, 178, RULE_traps);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(783);
			match(TRAPS_SECTION);
			setState(784);
			match(NEWLINE);
			setState(788);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,35,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(785);
					trapLine();
					}
					} 
				}
				setState(790);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,35,_ctx);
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
	public static class TrapLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public TrapLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_trapLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTrapLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTrapLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTrapLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TrapLineContext trapLine() throws RecognitionException {
		TrapLineContext _localctx = new TrapLineContext(_ctx, getState());
		enterRule(_localctx, 180, RULE_trapLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(791);
			match(TEXT);
			setState(792);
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
	public static class PuzzlesContext extends ParserRuleContext {
		public TerminalNode PUZZLES_SECTION() { return getToken(TTRPGMapParser.PUZZLES_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<PuzzleLineContext> puzzleLine() {
			return getRuleContexts(PuzzleLineContext.class);
		}
		public PuzzleLineContext puzzleLine(int i) {
			return getRuleContext(PuzzleLineContext.class,i);
		}
		public PuzzlesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_puzzles; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterPuzzles(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitPuzzles(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitPuzzles(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PuzzlesContext puzzles() throws RecognitionException {
		PuzzlesContext _localctx = new PuzzlesContext(_ctx, getState());
		enterRule(_localctx, 182, RULE_puzzles);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(794);
			match(PUZZLES_SECTION);
			setState(795);
			match(NEWLINE);
			setState(799);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,36,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(796);
					puzzleLine();
					}
					} 
				}
				setState(801);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,36,_ctx);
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
	public static class PuzzleLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public PuzzleLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_puzzleLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterPuzzleLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitPuzzleLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitPuzzleLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PuzzleLineContext puzzleLine() throws RecognitionException {
		PuzzleLineContext _localctx = new PuzzleLineContext(_ctx, getState());
		enterRule(_localctx, 184, RULE_puzzleLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(802);
			match(TEXT);
			setState(803);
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
	public static class LootContext extends ParserRuleContext {
		public TerminalNode LOOT_SECTION() { return getToken(TTRPGMapParser.LOOT_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<LootLineContext> lootLine() {
			return getRuleContexts(LootLineContext.class);
		}
		public LootLineContext lootLine(int i) {
			return getRuleContext(LootLineContext.class,i);
		}
		public LootContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_loot; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterLoot(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitLoot(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitLoot(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LootContext loot() throws RecognitionException {
		LootContext _localctx = new LootContext(_ctx, getState());
		enterRule(_localctx, 186, RULE_loot);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(805);
			match(LOOT_SECTION);
			setState(806);
			match(NEWLINE);
			setState(810);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,37,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(807);
					lootLine();
					}
					} 
				}
				setState(812);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,37,_ctx);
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
	public static class LootLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public LootLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_lootLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterLootLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitLootLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitLootLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LootLineContext lootLine() throws RecognitionException {
		LootLineContext _localctx = new LootLineContext(_ctx, getState());
		enterRule(_localctx, 188, RULE_lootLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(813);
			match(TEXT);
			setState(814);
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
	public static class NpcsContext extends ParserRuleContext {
		public TerminalNode NPCS_SECTION() { return getToken(TTRPGMapParser.NPCS_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<NpcLineContext> npcLine() {
			return getRuleContexts(NpcLineContext.class);
		}
		public NpcLineContext npcLine(int i) {
			return getRuleContext(NpcLineContext.class,i);
		}
		public NpcsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_npcs; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterNpcs(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitNpcs(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitNpcs(this);
			else return visitor.visitChildren(this);
		}
	}

	public final NpcsContext npcs() throws RecognitionException {
		NpcsContext _localctx = new NpcsContext(_ctx, getState());
		enterRule(_localctx, 190, RULE_npcs);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(816);
			match(NPCS_SECTION);
			setState(817);
			match(NEWLINE);
			setState(821);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,38,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(818);
					npcLine();
					}
					} 
				}
				setState(823);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,38,_ctx);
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
	public static class NpcLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public NpcLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_npcLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterNpcLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitNpcLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitNpcLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final NpcLineContext npcLine() throws RecognitionException {
		NpcLineContext _localctx = new NpcLineContext(_ctx, getState());
		enterRule(_localctx, 192, RULE_npcLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(824);
			match(TEXT);
			setState(825);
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
	public static class ObstaclesContext extends ParserRuleContext {
		public TerminalNode OBSTACLES_SECTION() { return getToken(TTRPGMapParser.OBSTACLES_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<ObstacleLineContext> obstacleLine() {
			return getRuleContexts(ObstacleLineContext.class);
		}
		public ObstacleLineContext obstacleLine(int i) {
			return getRuleContext(ObstacleLineContext.class,i);
		}
		public ObstaclesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_obstacles; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterObstacles(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitObstacles(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitObstacles(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ObstaclesContext obstacles() throws RecognitionException {
		ObstaclesContext _localctx = new ObstaclesContext(_ctx, getState());
		enterRule(_localctx, 194, RULE_obstacles);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(827);
			match(OBSTACLES_SECTION);
			setState(828);
			match(NEWLINE);
			setState(832);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,39,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(829);
					obstacleLine();
					}
					} 
				}
				setState(834);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,39,_ctx);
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
	public static class ObstacleLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public ObstacleLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_obstacleLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterObstacleLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitObstacleLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitObstacleLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ObstacleLineContext obstacleLine() throws RecognitionException {
		ObstacleLineContext _localctx = new ObstacleLineContext(_ctx, getState());
		enterRule(_localctx, 196, RULE_obstacleLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(835);
			match(TEXT);
			setState(836);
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
	public static class RoomsContext extends ParserRuleContext {
		public TerminalNode ROOMS_SECTION() { return getToken(TTRPGMapParser.ROOMS_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<RoomLineContext> roomLine() {
			return getRuleContexts(RoomLineContext.class);
		}
		public RoomLineContext roomLine(int i) {
			return getRuleContext(RoomLineContext.class,i);
		}
		public RoomsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_rooms; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterRooms(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitRooms(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitRooms(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RoomsContext rooms() throws RecognitionException {
		RoomsContext _localctx = new RoomsContext(_ctx, getState());
		enterRule(_localctx, 198, RULE_rooms);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(838);
			match(ROOMS_SECTION);
			setState(839);
			match(NEWLINE);
			setState(843);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,40,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(840);
					roomLine();
					}
					} 
				}
				setState(845);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,40,_ctx);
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
	public static class RoomLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public RoomLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_roomLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterRoomLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitRoomLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitRoomLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RoomLineContext roomLine() throws RecognitionException {
		RoomLineContext _localctx = new RoomLineContext(_ctx, getState());
		enterRule(_localctx, 200, RULE_roomLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(846);
			match(TEXT);
			setState(847);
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
	public static class PassagesContext extends ParserRuleContext {
		public TerminalNode PASSAGES_SECTION() { return getToken(TTRPGMapParser.PASSAGES_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<PassageLineContext> passageLine() {
			return getRuleContexts(PassageLineContext.class);
		}
		public PassageLineContext passageLine(int i) {
			return getRuleContext(PassageLineContext.class,i);
		}
		public PassagesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_passages; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterPassages(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitPassages(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitPassages(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PassagesContext passages() throws RecognitionException {
		PassagesContext _localctx = new PassagesContext(_ctx, getState());
		enterRule(_localctx, 202, RULE_passages);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(849);
			match(PASSAGES_SECTION);
			setState(850);
			match(NEWLINE);
			setState(854);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,41,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(851);
					passageLine();
					}
					} 
				}
				setState(856);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,41,_ctx);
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
	public static class PassageLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public PassageLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_passageLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterPassageLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitPassageLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitPassageLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PassageLineContext passageLine() throws RecognitionException {
		PassageLineContext _localctx = new PassageLineContext(_ctx, getState());
		enterRule(_localctx, 204, RULE_passageLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(857);
			match(TEXT);
			setState(858);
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
	public static class MarkersContext extends ParserRuleContext {
		public TerminalNode MARKERS_SECTION() { return getToken(TTRPGMapParser.MARKERS_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<LineContext> line() {
			return getRuleContexts(LineContext.class);
		}
		public LineContext line(int i) {
			return getRuleContext(LineContext.class,i);
		}
		public MarkersContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_markers; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterMarkers(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitMarkers(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitMarkers(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MarkersContext markers() throws RecognitionException {
		MarkersContext _localctx = new MarkersContext(_ctx, getState());
		enterRule(_localctx, 206, RULE_markers);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(860);
			match(MARKERS_SECTION);
			setState(861);
			match(NEWLINE);
			setState(865);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,42,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(862);
					line();
					}
					} 
				}
				setState(867);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,42,_ctx);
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
	public static class TerrainContext extends ParserRuleContext {
		public TerminalNode TERRAIN_TYPES_SECTION() { return getToken(TTRPGMapParser.TERRAIN_TYPES_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<TerrainLineContext> terrainLine() {
			return getRuleContexts(TerrainLineContext.class);
		}
		public TerrainLineContext terrainLine(int i) {
			return getRuleContext(TerrainLineContext.class,i);
		}
		public TerrainContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_terrain; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTerrain(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTerrain(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTerrain(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TerrainContext terrain() throws RecognitionException {
		TerrainContext _localctx = new TerrainContext(_ctx, getState());
		enterRule(_localctx, 208, RULE_terrain);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(868);
			match(TERRAIN_TYPES_SECTION);
			setState(869);
			match(NEWLINE);
			setState(873);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==TERRAINID) {
				{
				{
				setState(870);
				terrainLine();
				}
				}
				setState(875);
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
	public static class TerrainLineContext extends ParserRuleContext {
		public TerminalNode TERRAINID() { return getToken(TTRPGMapParser.TERRAINID, 0); }
		public TerminalNode COLON() { return getToken(TTRPGMapParser.COLON, 0); }
		public TerrainDefContext terrainDef() {
			return getRuleContext(TerrainDefContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public TerrainLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_terrainLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTerrainLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTerrainLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTerrainLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TerrainLineContext terrainLine() throws RecognitionException {
		TerrainLineContext _localctx = new TerrainLineContext(_ctx, getState());
		enterRule(_localctx, 210, RULE_terrainLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(876);
			match(TERRAINID);
			setState(877);
			match(COLON);
			setState(878);
			terrainDef();
			setState(879);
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
	public static class TerrainDefContext extends ParserRuleContext {
		public SymbolContext symbol() {
			return getRuleContext(SymbolContext.class,0);
		}
		public NameContext name() {
			return getRuleContext(NameContext.class,0);
		}
		public WalkableContext walkable() {
			return getRuleContext(WalkableContext.class,0);
		}
		public TransparentContext transparent() {
			return getRuleContext(TransparentContext.class,0);
		}
		public TerrainPropsContext terrainProps() {
			return getRuleContext(TerrainPropsContext.class,0);
		}
		public TerrainDefContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_terrainDef; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTerrainDef(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTerrainDef(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTerrainDef(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TerrainDefContext terrainDef() throws RecognitionException {
		TerrainDefContext _localctx = new TerrainDefContext(_ctx, getState());
		enterRule(_localctx, 212, RULE_terrainDef);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(881);
			symbol();
			setState(882);
			name();
			setState(883);
			walkable();
			setState(884);
			transparent();
			setState(886);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (((((_la - 68)) & ~0x3f) == 0 && ((1L << (_la - 68)) & 31L) != 0) || _la==ID) {
				{
				setState(885);
				terrainProps();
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
	public static class SymbolContext extends ParserRuleContext {
		public TerminalNode CHAR() { return getToken(TTRPGMapParser.CHAR, 0); }
		public SymbolContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_symbol; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterSymbol(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitSymbol(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitSymbol(this);
			else return visitor.visitChildren(this);
		}
	}

	public final SymbolContext symbol() throws RecognitionException {
		SymbolContext _localctx = new SymbolContext(_ctx, getState());
		enterRule(_localctx, 214, RULE_symbol);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(888);
			match(CHAR);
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
	public static class NameContext extends ParserRuleContext {
		public TerminalNode STRING() { return getToken(TTRPGMapParser.STRING, 0); }
		public NameContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_name; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterName(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitName(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitName(this);
			else return visitor.visitChildren(this);
		}
	}

	public final NameContext name() throws RecognitionException {
		NameContext _localctx = new NameContext(_ctx, getState());
		enterRule(_localctx, 216, RULE_name);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(890);
			match(STRING);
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
	public static class WalkableContext extends ParserRuleContext {
		public TerminalNode WALKABLE_LITERAL() { return getToken(TTRPGMapParser.WALKABLE_LITERAL, 0); }
		public TerminalNode BOOL() { return getToken(TTRPGMapParser.BOOL, 0); }
		public WalkableContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_walkable; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterWalkable(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitWalkable(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitWalkable(this);
			else return visitor.visitChildren(this);
		}
	}

	public final WalkableContext walkable() throws RecognitionException {
		WalkableContext _localctx = new WalkableContext(_ctx, getState());
		enterRule(_localctx, 218, RULE_walkable);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(892);
			match(WALKABLE_LITERAL);
			setState(893);
			match(BOOL);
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
	public static class TransparentContext extends ParserRuleContext {
		public TerminalNode TRANSPARENT_LITERAL() { return getToken(TTRPGMapParser.TRANSPARENT_LITERAL, 0); }
		public TerminalNode BOOL() { return getToken(TTRPGMapParser.BOOL, 0); }
		public TransparentContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_transparent; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTransparent(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTransparent(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTransparent(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TransparentContext transparent() throws RecognitionException {
		TransparentContext _localctx = new TransparentContext(_ctx, getState());
		enterRule(_localctx, 220, RULE_transparent);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(895);
			match(TRANSPARENT_LITERAL);
			setState(896);
			match(BOOL);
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
	public static class TerrainPropsContext extends ParserRuleContext {
		public List<TerrainPropContext> terrainProp() {
			return getRuleContexts(TerrainPropContext.class);
		}
		public TerrainPropContext terrainProp(int i) {
			return getRuleContext(TerrainPropContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public TerrainPropsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_terrainProps; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTerrainProps(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTerrainProps(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTerrainProps(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TerrainPropsContext terrainProps() throws RecognitionException {
		TerrainPropsContext _localctx = new TerrainPropsContext(_ctx, getState());
		enterRule(_localctx, 222, RULE_terrainProps);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			{
			setState(898);
			terrainProp();
			setState(903);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(899);
				match(COMMA);
				setState(900);
				terrainProp();
				}
				}
				setState(905);
				_errHandler.sync(this);
				_la = _input.LA(1);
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
	public static class TerrainPropContext extends ParserRuleContext {
		public PropNameContext propName() {
			return getRuleContext(PropNameContext.class,0);
		}
		public TerminalNode EQUALS() { return getToken(TTRPGMapParser.EQUALS, 0); }
		public PropValueContext propValue() {
			return getRuleContext(PropValueContext.class,0);
		}
		public TerrainPropContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_terrainProp; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTerrainProp(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTerrainProp(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTerrainProp(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TerrainPropContext terrainProp() throws RecognitionException {
		TerrainPropContext _localctx = new TerrainPropContext(_ctx, getState());
		enterRule(_localctx, 224, RULE_terrainProp);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(906);
			propName();
			setState(907);
			match(EQUALS);
			setState(908);
			propValue();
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
	public static class TerrainMapContext extends ParserRuleContext {
		public TerminalNode TERRAIN_MAP_SECTION() { return getToken(TTRPGMapParser.TERRAIN_MAP_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<TerrainMapLineContext> terrainMapLine() {
			return getRuleContexts(TerrainMapLineContext.class);
		}
		public TerrainMapLineContext terrainMapLine(int i) {
			return getRuleContext(TerrainMapLineContext.class,i);
		}
		public TerrainMapContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_terrainMap; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTerrainMap(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTerrainMap(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTerrainMap(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TerrainMapContext terrainMap() throws RecognitionException {
		TerrainMapContext _localctx = new TerrainMapContext(_ctx, getState());
		enterRule(_localctx, 226, RULE_terrainMap);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(910);
			match(TERRAIN_MAP_SECTION);
			setState(911);
			match(NEWLINE);
			setState(915);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==NUM) {
				{
				{
				setState(912);
				terrainMapLine();
				}
				}
				setState(917);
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
	public static class TerrainMapLineContext extends ParserRuleContext {
		public PositionContext position() {
			return getRuleContext(PositionContext.class,0);
		}
		public TerminalNode COLON() { return getToken(TTRPGMapParser.COLON, 0); }
		public TerminalNode TERRAINID() { return getToken(TTRPGMapParser.TERRAINID, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public TerrainMapLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_terrainMapLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTerrainMapLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTerrainMapLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTerrainMapLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TerrainMapLineContext terrainMapLine() throws RecognitionException {
		TerrainMapLineContext _localctx = new TerrainMapLineContext(_ctx, getState());
		enterRule(_localctx, 228, RULE_terrainMapLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(918);
			position();
			setState(919);
			match(COLON);
			setState(920);
			match(TERRAINID);
			setState(921);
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
	public static class BiomeContext extends ParserRuleContext {
		public TerminalNode BIOME_SECTION() { return getToken(TTRPGMapParser.BIOME_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<BiomeLineContext> biomeLine() {
			return getRuleContexts(BiomeLineContext.class);
		}
		public BiomeLineContext biomeLine(int i) {
			return getRuleContext(BiomeLineContext.class,i);
		}
		public BiomeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_biome; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterBiome(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitBiome(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitBiome(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BiomeContext biome() throws RecognitionException {
		BiomeContext _localctx = new BiomeContext(_ctx, getState());
		enterRule(_localctx, 230, RULE_biome);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(923);
			match(BIOME_SECTION);
			setState(924);
			match(NEWLINE);
			setState(928);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==TYPE_LITERAL) {
				{
				{
				setState(925);
				biomeLine();
				}
				}
				setState(930);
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
	public static class BiomeLineContext extends ParserRuleContext {
		public BiomeTypeContext biomeType() {
			return getRuleContext(BiomeTypeContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public BiomePropsContext biomeProps() {
			return getRuleContext(BiomePropsContext.class,0);
		}
		public BiomeLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_biomeLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterBiomeLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitBiomeLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitBiomeLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BiomeLineContext biomeLine() throws RecognitionException {
		BiomeLineContext _localctx = new BiomeLineContext(_ctx, getState());
		enterRule(_localctx, 232, RULE_biomeLine);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(931);
			biomeType();
			setState(933);
			_errHandler.sync(this);
			_la = _input.LA(1);
			if (((((_la - 68)) & ~0x3f) == 0 && ((1L << (_la - 68)) & 31L) != 0) || _la==ID) {
				{
				setState(932);
				biomeProps();
				}
			}

			setState(935);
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
	public static class BiomeTypeContext extends ParserRuleContext {
		public TerminalNode TYPE_LITERAL() { return getToken(TTRPGMapParser.TYPE_LITERAL, 0); }
		public TerminalNode STRING() { return getToken(TTRPGMapParser.STRING, 0); }
		public BiomeTypeContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_biomeType; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterBiomeType(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitBiomeType(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitBiomeType(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BiomeTypeContext biomeType() throws RecognitionException {
		BiomeTypeContext _localctx = new BiomeTypeContext(_ctx, getState());
		enterRule(_localctx, 234, RULE_biomeType);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(937);
			match(TYPE_LITERAL);
			setState(938);
			match(STRING);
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
	public static class BiomePropsContext extends ParserRuleContext {
		public List<BiomePropContext> biomeProp() {
			return getRuleContexts(BiomePropContext.class);
		}
		public BiomePropContext biomeProp(int i) {
			return getRuleContext(BiomePropContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public BiomePropsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_biomeProps; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterBiomeProps(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitBiomeProps(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitBiomeProps(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BiomePropsContext biomeProps() throws RecognitionException {
		BiomePropsContext _localctx = new BiomePropsContext(_ctx, getState());
		enterRule(_localctx, 236, RULE_biomeProps);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			{
			setState(940);
			biomeProp();
			setState(945);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(941);
				match(COMMA);
				setState(942);
				biomeProp();
				}
				}
				setState(947);
				_errHandler.sync(this);
				_la = _input.LA(1);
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
	public static class BiomePropContext extends ParserRuleContext {
		public PropNameContext propName() {
			return getRuleContext(PropNameContext.class,0);
		}
		public TerminalNode EQUALS() { return getToken(TTRPGMapParser.EQUALS, 0); }
		public PropValueContext propValue() {
			return getRuleContext(PropValueContext.class,0);
		}
		public BiomePropContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_biomeProp; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterBiomeProp(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitBiomeProp(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitBiomeProp(this);
			else return visitor.visitChildren(this);
		}
	}

	public final BiomePropContext biomeProp() throws RecognitionException {
		BiomePropContext _localctx = new BiomePropContext(_ctx, getState());
		enterRule(_localctx, 238, RULE_biomeProp);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(948);
			propName();
			setState(949);
			match(EQUALS);
			setState(950);
			propValue();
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
	public static class RoomTemplateContext extends ParserRuleContext {
		public TerminalNode ROOM_TEMPLATES_SECTION() { return getToken(TTRPGMapParser.ROOM_TEMPLATES_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<RoomTemplateLineContext> roomTemplateLine() {
			return getRuleContexts(RoomTemplateLineContext.class);
		}
		public RoomTemplateLineContext roomTemplateLine(int i) {
			return getRuleContext(RoomTemplateLineContext.class,i);
		}
		public RoomTemplateContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_roomTemplate; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterRoomTemplate(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitRoomTemplate(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitRoomTemplate(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RoomTemplateContext roomTemplate() throws RecognitionException {
		RoomTemplateContext _localctx = new RoomTemplateContext(_ctx, getState());
		enterRule(_localctx, 240, RULE_roomTemplate);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(952);
			match(ROOM_TEMPLATES_SECTION);
			setState(953);
			match(NEWLINE);
			setState(957);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==TEMPLATEID) {
				{
				{
				setState(954);
				roomTemplateLine();
				}
				}
				setState(959);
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
	public static class RoomTemplateLineContext extends ParserRuleContext {
		public TerminalNode TEMPLATEID() { return getToken(TTRPGMapParser.TEMPLATEID, 0); }
		public TerminalNode COLON() { return getToken(TTRPGMapParser.COLON, 0); }
		public TemplateNameContext templateName() {
			return getRuleContext(TemplateNameContext.class,0);
		}
		public TemplatePropsContext templateProps() {
			return getRuleContext(TemplatePropsContext.class,0);
		}
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public RoomTemplateLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_roomTemplateLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterRoomTemplateLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitRoomTemplateLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitRoomTemplateLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final RoomTemplateLineContext roomTemplateLine() throws RecognitionException {
		RoomTemplateLineContext _localctx = new RoomTemplateLineContext(_ctx, getState());
		enterRule(_localctx, 242, RULE_roomTemplateLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(960);
			match(TEMPLATEID);
			setState(961);
			match(COLON);
			setState(962);
			templateName();
			setState(963);
			templateProps();
			setState(964);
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
	public static class TemplateNameContext extends ParserRuleContext {
		public TerminalNode STRING() { return getToken(TTRPGMapParser.STRING, 0); }
		public TemplateNameContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_templateName; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTemplateName(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTemplateName(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTemplateName(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TemplateNameContext templateName() throws RecognitionException {
		TemplateNameContext _localctx = new TemplateNameContext(_ctx, getState());
		enterRule(_localctx, 244, RULE_templateName);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(966);
			match(STRING);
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
	public static class TemplatePropsContext extends ParserRuleContext {
		public List<TemplatePropContext> templateProp() {
			return getRuleContexts(TemplatePropContext.class);
		}
		public TemplatePropContext templateProp(int i) {
			return getRuleContext(TemplatePropContext.class,i);
		}
		public List<TerminalNode> COMMA() { return getTokens(TTRPGMapParser.COMMA); }
		public TerminalNode COMMA(int i) {
			return getToken(TTRPGMapParser.COMMA, i);
		}
		public TemplatePropsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_templateProps; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTemplateProps(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTemplateProps(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTemplateProps(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TemplatePropsContext templateProps() throws RecognitionException {
		TemplatePropsContext _localctx = new TemplatePropsContext(_ctx, getState());
		enterRule(_localctx, 246, RULE_templateProps);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			{
			setState(968);
			templateProp();
			setState(973);
			_errHandler.sync(this);
			_la = _input.LA(1);
			while (_la==COMMA) {
				{
				{
				setState(969);
				match(COMMA);
				setState(970);
				templateProp();
				}
				}
				setState(975);
				_errHandler.sync(this);
				_la = _input.LA(1);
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
	public static class TemplatePropContext extends ParserRuleContext {
		public PropNameContext propName() {
			return getRuleContext(PropNameContext.class,0);
		}
		public TerminalNode EQUALS() { return getToken(TTRPGMapParser.EQUALS, 0); }
		public PropValueContext propValue() {
			return getRuleContext(PropValueContext.class,0);
		}
		public TemplatePropContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_templateProp; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterTemplateProp(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitTemplateProp(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitTemplateProp(this);
			else return visitor.visitChildren(this);
		}
	}

	public final TemplatePropContext templateProp() throws RecognitionException {
		TemplatePropContext _localctx = new TemplatePropContext(_ctx, getState());
		enterRule(_localctx, 248, RULE_templateProp);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(976);
			propName();
			setState(977);
			match(EQUALS);
			setState(978);
			propValue();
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
	public static class ResourceNodesContext extends ParserRuleContext {
		public TerminalNode RESOURCE_NODES_SECTION() { return getToken(TTRPGMapParser.RESOURCE_NODES_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<ResourceLineContext> resourceLine() {
			return getRuleContexts(ResourceLineContext.class);
		}
		public ResourceLineContext resourceLine(int i) {
			return getRuleContext(ResourceLineContext.class,i);
		}
		public ResourceNodesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_resourceNodes; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterResourceNodes(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitResourceNodes(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitResourceNodes(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ResourceNodesContext resourceNodes() throws RecognitionException {
		ResourceNodesContext _localctx = new ResourceNodesContext(_ctx, getState());
		enterRule(_localctx, 250, RULE_resourceNodes);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(980);
			match(RESOURCE_NODES_SECTION);
			setState(981);
			match(NEWLINE);
			setState(985);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,52,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(982);
					resourceLine();
					}
					} 
				}
				setState(987);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,52,_ctx);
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
	public static class ResourceLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public ResourceLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_resourceLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterResourceLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitResourceLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitResourceLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final ResourceLineContext resourceLine() throws RecognitionException {
		ResourceLineContext _localctx = new ResourceLineContext(_ctx, getState());
		enterRule(_localctx, 252, RULE_resourceLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(988);
			match(TEXT);
			setState(989);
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
	public static class MagicalFeaturesContext extends ParserRuleContext {
		public TerminalNode MAGICAL_FEATURES_SECTION() { return getToken(TTRPGMapParser.MAGICAL_FEATURES_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<MagicalFeatureLineContext> magicalFeatureLine() {
			return getRuleContexts(MagicalFeatureLineContext.class);
		}
		public MagicalFeatureLineContext magicalFeatureLine(int i) {
			return getRuleContext(MagicalFeatureLineContext.class,i);
		}
		public MagicalFeaturesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_magicalFeatures; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterMagicalFeatures(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitMagicalFeatures(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitMagicalFeatures(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MagicalFeaturesContext magicalFeatures() throws RecognitionException {
		MagicalFeaturesContext _localctx = new MagicalFeaturesContext(_ctx, getState());
		enterRule(_localctx, 254, RULE_magicalFeatures);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(991);
			match(MAGICAL_FEATURES_SECTION);
			setState(992);
			match(NEWLINE);
			setState(996);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,53,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(993);
					magicalFeatureLine();
					}
					} 
				}
				setState(998);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,53,_ctx);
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
	public static class MagicalFeatureLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public MagicalFeatureLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_magicalFeatureLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterMagicalFeatureLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitMagicalFeatureLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitMagicalFeatureLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MagicalFeatureLineContext magicalFeatureLine() throws RecognitionException {
		MagicalFeatureLineContext _localctx = new MagicalFeatureLineContext(_ctx, getState());
		enterRule(_localctx, 256, RULE_magicalFeatureLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(999);
			match(TEXT);
			setState(1000);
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
	public static class NaturalFeaturesContext extends ParserRuleContext {
		public TerminalNode NATURAL_FEATURES_SECTION() { return getToken(TTRPGMapParser.NATURAL_FEATURES_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<NaturalFeatureLineContext> naturalFeatureLine() {
			return getRuleContexts(NaturalFeatureLineContext.class);
		}
		public NaturalFeatureLineContext naturalFeatureLine(int i) {
			return getRuleContext(NaturalFeatureLineContext.class,i);
		}
		public NaturalFeaturesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_naturalFeatures; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterNaturalFeatures(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitNaturalFeatures(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitNaturalFeatures(this);
			else return visitor.visitChildren(this);
		}
	}

	public final NaturalFeaturesContext naturalFeatures() throws RecognitionException {
		NaturalFeaturesContext _localctx = new NaturalFeaturesContext(_ctx, getState());
		enterRule(_localctx, 258, RULE_naturalFeatures);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(1002);
			match(NATURAL_FEATURES_SECTION);
			setState(1003);
			match(NEWLINE);
			setState(1007);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,54,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(1004);
					naturalFeatureLine();
					}
					} 
				}
				setState(1009);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,54,_ctx);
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
	public static class NaturalFeatureLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public NaturalFeatureLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_naturalFeatureLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterNaturalFeatureLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitNaturalFeatureLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitNaturalFeatureLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final NaturalFeatureLineContext naturalFeatureLine() throws RecognitionException {
		NaturalFeatureLineContext _localctx = new NaturalFeatureLineContext(_ctx, getState());
		enterRule(_localctx, 260, RULE_naturalFeatureLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1010);
			match(TEXT);
			setState(1011);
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
	public static class MetaStatusContext extends ParserRuleContext {
		public TerminalNode META_STATUS_SECTION() { return getToken(TTRPGMapParser.META_STATUS_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<MetaStatusLineContext> metaStatusLine() {
			return getRuleContexts(MetaStatusLineContext.class);
		}
		public MetaStatusLineContext metaStatusLine(int i) {
			return getRuleContext(MetaStatusLineContext.class,i);
		}
		public MetaStatusContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_metaStatus; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterMetaStatus(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitMetaStatus(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitMetaStatus(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MetaStatusContext metaStatus() throws RecognitionException {
		MetaStatusContext _localctx = new MetaStatusContext(_ctx, getState());
		enterRule(_localctx, 262, RULE_metaStatus);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(1013);
			match(META_STATUS_SECTION);
			setState(1014);
			match(NEWLINE);
			setState(1018);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,55,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(1015);
					metaStatusLine();
					}
					} 
				}
				setState(1020);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,55,_ctx);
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
	public static class MetaStatusLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public MetaStatusLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_metaStatusLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterMetaStatusLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitMetaStatusLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitMetaStatusLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final MetaStatusLineContext metaStatusLine() throws RecognitionException {
		MetaStatusLineContext _localctx = new MetaStatusLineContext(_ctx, getState());
		enterRule(_localctx, 264, RULE_metaStatusLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1021);
			match(TEXT);
			setState(1022);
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
	public static class QuestsContext extends ParserRuleContext {
		public TerminalNode QUESTS_SECTION() { return getToken(TTRPGMapParser.QUESTS_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<QuestLineContext> questLine() {
			return getRuleContexts(QuestLineContext.class);
		}
		public QuestLineContext questLine(int i) {
			return getRuleContext(QuestLineContext.class,i);
		}
		public QuestsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_quests; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterQuests(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitQuests(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitQuests(this);
			else return visitor.visitChildren(this);
		}
	}

	public final QuestsContext quests() throws RecognitionException {
		QuestsContext _localctx = new QuestsContext(_ctx, getState());
		enterRule(_localctx, 266, RULE_quests);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(1024);
			match(QUESTS_SECTION);
			setState(1025);
			match(NEWLINE);
			setState(1029);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,56,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(1026);
					questLine();
					}
					} 
				}
				setState(1031);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,56,_ctx);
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
	public static class QuestLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public QuestLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_questLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterQuestLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitQuestLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitQuestLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final QuestLineContext questLine() throws RecognitionException {
		QuestLineContext _localctx = new QuestLineContext(_ctx, getState());
		enterRule(_localctx, 268, RULE_questLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1032);
			match(TEXT);
			setState(1033);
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
	public static class QuestObjectivesContext extends ParserRuleContext {
		public TerminalNode QUEST_OBJECTIVES_SECTION() { return getToken(TTRPGMapParser.QUEST_OBJECTIVES_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<QuestObjectiveLineContext> questObjectiveLine() {
			return getRuleContexts(QuestObjectiveLineContext.class);
		}
		public QuestObjectiveLineContext questObjectiveLine(int i) {
			return getRuleContext(QuestObjectiveLineContext.class,i);
		}
		public QuestObjectivesContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_questObjectives; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterQuestObjectives(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitQuestObjectives(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitQuestObjectives(this);
			else return visitor.visitChildren(this);
		}
	}

	public final QuestObjectivesContext questObjectives() throws RecognitionException {
		QuestObjectivesContext _localctx = new QuestObjectivesContext(_ctx, getState());
		enterRule(_localctx, 270, RULE_questObjectives);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(1035);
			match(QUEST_OBJECTIVES_SECTION);
			setState(1036);
			match(NEWLINE);
			setState(1040);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,57,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(1037);
					questObjectiveLine();
					}
					} 
				}
				setState(1042);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,57,_ctx);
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
	public static class QuestObjectiveLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public QuestObjectiveLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_questObjectiveLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterQuestObjectiveLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitQuestObjectiveLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitQuestObjectiveLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final QuestObjectiveLineContext questObjectiveLine() throws RecognitionException {
		QuestObjectiveLineContext _localctx = new QuestObjectiveLineContext(_ctx, getState());
		enterRule(_localctx, 272, RULE_questObjectiveLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1043);
			match(TEXT);
			setState(1044);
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
	public static class StoryContext extends ParserRuleContext {
		public TerminalNode STORY_SECTION() { return getToken(TTRPGMapParser.STORY_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<StoryLineContext> storyLine() {
			return getRuleContexts(StoryLineContext.class);
		}
		public StoryLineContext storyLine(int i) {
			return getRuleContext(StoryLineContext.class,i);
		}
		public StoryContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_story; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterStory(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitStory(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitStory(this);
			else return visitor.visitChildren(this);
		}
	}

	public final StoryContext story() throws RecognitionException {
		StoryContext _localctx = new StoryContext(_ctx, getState());
		enterRule(_localctx, 274, RULE_story);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(1046);
			match(STORY_SECTION);
			setState(1047);
			match(NEWLINE);
			setState(1051);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,58,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(1048);
					storyLine();
					}
					} 
				}
				setState(1053);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,58,_ctx);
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
	public static class StoryLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public StoryLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_storyLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterStoryLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitStoryLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitStoryLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final StoryLineContext storyLine() throws RecognitionException {
		StoryLineContext _localctx = new StoryLineContext(_ctx, getState());
		enterRule(_localctx, 276, RULE_storyLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1054);
			match(TEXT);
			setState(1055);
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
	public static class StoryElementsContext extends ParserRuleContext {
		public TerminalNode STORY_ELEMENTS_SECTION() { return getToken(TTRPGMapParser.STORY_ELEMENTS_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<StoryElementLineContext> storyElementLine() {
			return getRuleContexts(StoryElementLineContext.class);
		}
		public StoryElementLineContext storyElementLine(int i) {
			return getRuleContext(StoryElementLineContext.class,i);
		}
		public StoryElementsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_storyElements; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterStoryElements(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitStoryElements(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitStoryElements(this);
			else return visitor.visitChildren(this);
		}
	}

	public final StoryElementsContext storyElements() throws RecognitionException {
		StoryElementsContext _localctx = new StoryElementsContext(_ctx, getState());
		enterRule(_localctx, 278, RULE_storyElements);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(1057);
			match(STORY_ELEMENTS_SECTION);
			setState(1058);
			match(NEWLINE);
			setState(1062);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,59,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(1059);
					storyElementLine();
					}
					} 
				}
				setState(1064);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,59,_ctx);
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
	public static class StoryElementLineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public StoryElementLineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_storyElementLine; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterStoryElementLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitStoryElementLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitStoryElementLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final StoryElementLineContext storyElementLine() throws RecognitionException {
		StoryElementLineContext _localctx = new StoryElementLineContext(_ctx, getState());
		enterRule(_localctx, 280, RULE_storyElementLine);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1065);
			match(TEXT);
			setState(1066);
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
	public static class LegendsContext extends ParserRuleContext {
		public TerminalNode LEGENDS_SECTION() { return getToken(TTRPGMapParser.LEGENDS_SECTION, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public List<LineContext> line() {
			return getRuleContexts(LineContext.class);
		}
		public LineContext line(int i) {
			return getRuleContext(LineContext.class,i);
		}
		public LegendsContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_legends; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterLegends(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitLegends(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitLegends(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LegendsContext legends() throws RecognitionException {
		LegendsContext _localctx = new LegendsContext(_ctx, getState());
		enterRule(_localctx, 282, RULE_legends);
		try {
			int _alt;
			enterOuterAlt(_localctx, 1);
			{
			setState(1068);
			match(LEGENDS_SECTION);
			setState(1069);
			match(NEWLINE);
			setState(1073);
			_errHandler.sync(this);
			_alt = getInterpreter().adaptivePredict(_input,60,_ctx);
			while ( _alt!=2 && _alt!=org.antlr.v4.runtime.atn.ATN.INVALID_ALT_NUMBER ) {
				if ( _alt==1 ) {
					{
					{
					setState(1070);
					line();
					}
					} 
				}
				setState(1075);
				_errHandler.sync(this);
				_alt = getInterpreter().adaptivePredict(_input,60,_ctx);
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
	public static class LineContext extends ParserRuleContext {
		public TerminalNode TEXT() { return getToken(TTRPGMapParser.TEXT, 0); }
		public TerminalNode NEWLINE() { return getToken(TTRPGMapParser.NEWLINE, 0); }
		public LineContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_line; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterLine(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitLine(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitLine(this);
			else return visitor.visitChildren(this);
		}
	}

	public final LineContext line() throws RecognitionException {
		LineContext _localctx = new LineContext(_ctx, getState());
		enterRule(_localctx, 284, RULE_line);
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1076);
			match(TEXT);
			setState(1077);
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
	public static class PropNameContext extends ParserRuleContext {
		public TerminalNode EFFECT() { return getToken(TTRPGMapParser.EFFECT, 0); }
		public TerminalNode COLOR() { return getToken(TTRPGMapParser.COLOR, 0); }
		public TerminalNode MOVEMENT_COST() { return getToken(TTRPGMapParser.MOVEMENT_COST, 0); }
		public TerminalNode LIQUID() { return getToken(TTRPGMapParser.LIQUID, 0); }
		public TerminalNode CATEGORY() { return getToken(TTRPGMapParser.CATEGORY, 0); }
		public TerminalNode ID() { return getToken(TTRPGMapParser.ID, 0); }
		public PropNameContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_propName; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterPropName(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitPropName(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitPropName(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PropNameContext propName() throws RecognitionException {
		PropNameContext _localctx = new PropNameContext(_ctx, getState());
		enterRule(_localctx, 286, RULE_propName);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1079);
			_la = _input.LA(1);
			if ( !(((((_la - 68)) & ~0x3f) == 0 && ((1L << (_la - 68)) & 31L) != 0) || _la==ID) ) {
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
	public static class PropValueContext extends ParserRuleContext {
		public TerminalNode STRING() { return getToken(TTRPGMapParser.STRING, 0); }
		public TerminalNode NUMBER() { return getToken(TTRPGMapParser.NUMBER, 0); }
		public TerminalNode BOOL() { return getToken(TTRPGMapParser.BOOL, 0); }
		public PropValueContext(ParserRuleContext parent, int invokingState) {
			super(parent, invokingState);
		}
		@Override public int getRuleIndex() { return RULE_propValue; }
		@Override
		public void enterRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).enterPropValue(this);
		}
		@Override
		public void exitRule(ParseTreeListener listener) {
			if ( listener instanceof TTRPGMapListener ) ((TTRPGMapListener)listener).exitPropValue(this);
		}
		@Override
		public <T> T accept(ParseTreeVisitor<? extends T> visitor) {
			if ( visitor instanceof TTRPGMapVisitor ) return ((TTRPGMapVisitor<? extends T>)visitor).visitPropValue(this);
			else return visitor.visitChildren(this);
		}
	}

	public final PropValueContext propValue() throws RecognitionException {
		PropValueContext _localctx = new PropValueContext(_ctx, getState());
		enterRule(_localctx, 288, RULE_propValue);
		int _la;
		try {
			enterOuterAlt(_localctx, 1);
			{
			setState(1081);
			_la = _input.LA(1);
			if ( !(((((_la - 164)) & ~0x3f) == 0 && ((1L << (_la - 164)) & 21L) != 0)) ) {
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

	public static final String _serializedATN =
		"\u0004\u0001\u00ae\u043c\u0002\u0000\u0007\u0000\u0002\u0001\u0007\u0001"+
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
		"\u008f\u0002\u0090\u0007\u0090\u0001\u0000\u0004\u0000\u0124\b\u0000\u000b"+
		"\u0000\f\u0000\u0125\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001"+
		"\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001"+
		"\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001"+
		"\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001"+
		"\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001\u0001"+
		"\u0001\u0003\u0001\u0145\b\u0001\u0001\u0002\u0001\u0002\u0001\u0002\u0005"+
		"\u0002\u014a\b\u0002\n\u0002\f\u0002\u014d\t\u0002\u0001\u0003\u0001\u0003"+
		"\u0001\u0003\u0001\u0004\u0001\u0004\u0001\u0004\u0005\u0004\u0155\b\u0004"+
		"\n\u0004\f\u0004\u0158\t\u0004\u0001\u0005\u0001\u0005\u0001\u0005\u0001"+
		"\u0006\u0001\u0006\u0001\u0006\u0005\u0006\u0160\b\u0006\n\u0006\f\u0006"+
		"\u0163\t\u0006\u0001\u0007\u0001\u0007\u0001\u0007\u0001\b\u0001\b\u0001"+
		"\b\u0001\b\u0001\t\u0001\t\u0001\t\u0001\n\u0001\n\u0001\n\u0005\n\u0172"+
		"\b\n\n\n\f\n\u0175\t\n\u0001\u000b\u0001\u000b\u0001\u000b\u0001\u000b"+
		"\u0001\u000b\u0001\u000b\u0003\u000b\u017d\b\u000b\u0001\f\u0001\f\u0001"+
		"\r\u0001\r\u0001\u000e\u0001\u000e\u0001\u000e\u0005\u000e\u0186\b\u000e"+
		"\n\u000e\f\u000e\u0189\t\u000e\u0001\u000f\u0001\u000f\u0001\u000f\u0001"+
		"\u000f\u0001\u000f\u0001\u0010\u0001\u0010\u0001\u0011\u0001\u0011\u0001"+
		"\u0011\u0001\u0011\u0001\u0011\u0001\u0011\u0001\u0011\u0001\u0011\u0003"+
		"\u0011\u019a\b\u0011\u0001\u0012\u0001\u0012\u0001\u0013\u0001\u0013\u0001"+
		"\u0013\u0001\u0014\u0001\u0014\u0001\u0015\u0001\u0015\u0001\u0015\u0001"+
		"\u0016\u0001\u0016\u0001\u0016\u0001\u0017\u0001\u0017\u0001\u0017\u0001"+
		"\u0018\u0001\u0018\u0001\u0019\u0001\u0019\u0001\u0019\u0001\u001a\u0001"+
		"\u001a\u0001\u001b\u0001\u001b\u0001\u001b\u0001\u001c\u0001\u001c\u0001"+
		"\u001d\u0001\u001d\u0001\u001d\u0005\u001d\u01bb\b\u001d\n\u001d\f\u001d"+
		"\u01be\t\u001d\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e"+
		"\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e"+
		"\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0001\u001e\u0003\u001e"+
		"\u01d0\b\u001e\u0001\u001f\u0001\u001f\u0001\u001f\u0001\u001f\u0001\u001f"+
		"\u0001 \u0001 \u0001 \u0005 \u01da\b \n \f \u01dd\t \u0001!\u0001!\u0001"+
		"!\u0001!\u0001\"\u0001\"\u0001#\u0001#\u0001#\u0001#\u0001#\u0001$\u0001"+
		"$\u0001$\u0005$\u01ed\b$\n$\f$\u01f0\t$\u0001%\u0001%\u0001%\u0001%\u0001"+
		"&\u0001&\u0001\'\u0001\'\u0001\'\u0001(\u0001(\u0001(\u0005(\u01fe\b("+
		"\n(\f(\u0201\t(\u0001)\u0001)\u0003)\u0205\b)\u0001*\u0001*\u0001+\u0001"+
		"+\u0001+\u0001,\u0001,\u0001,\u0005,\u020f\b,\n,\f,\u0212\t,\u0001-\u0001"+
		"-\u0001-\u0001-\u0001-\u0001-\u0001-\u0003-\u021b\b-\u0001.\u0001.\u0001"+
		".\u0001.\u0001.\u0001/\u0001/\u0001/\u0005/\u0225\b/\n/\f/\u0228\t/\u0001"+
		"0\u00010\u00010\u00010\u00011\u00011\u00011\u00012\u00012\u00012\u0001"+
		"2\u00012\u00013\u00013\u00013\u00053\u0239\b3\n3\f3\u023c\t3\u00014\u0001"+
		"4\u00014\u00014\u00014\u00015\u00015\u00015\u00015\u00015\u00016\u0001"+
		"6\u00016\u00016\u00016\u00017\u00017\u00017\u00057\u0250\b7\n7\f7\u0253"+
		"\t7\u00018\u00018\u00019\u00019\u00019\u00019\u00019\u0001:\u0001:\u0001"+
		":\u0005:\u025f\b:\n:\f:\u0262\t:\u0001;\u0001;\u0001;\u0001;\u0001;\u0001"+
		"<\u0001<\u0001<\u0005<\u026c\b<\n<\f<\u026f\t<\u0001=\u0001=\u0001=\u0001"+
		"=\u0001=\u0001>\u0001>\u0001>\u0005>\u0279\b>\n>\f>\u027c\t>\u0001?\u0001"+
		"?\u0001?\u0001@\u0001@\u0001@\u0001@\u0001@\u0001A\u0001A\u0001A\u0005"+
		"A\u0289\bA\nA\fA\u028c\tA\u0001B\u0001B\u0001B\u0001B\u0001C\u0001C\u0001"+
		"D\u0001D\u0001D\u0001E\u0001E\u0001E\u0005E\u029a\bE\nE\fE\u029d\tE\u0001"+
		"F\u0001F\u0003F\u02a1\bF\u0001G\u0001G\u0001G\u0001G\u0001G\u0001H\u0001"+
		"H\u0001H\u0001H\u0001H\u0003H\u02ad\bH\u0001H\u0001H\u0001I\u0001I\u0001"+
		"J\u0001J\u0001J\u0001J\u0001K\u0001K\u0001K\u0001K\u0001K\u0001K\u0003"+
		"K\u02bd\bK\u0001L\u0001L\u0001L\u0005L\u02c2\bL\nL\fL\u02c5\tL\u0001M"+
		"\u0001M\u0001M\u0001M\u0001M\u0001M\u0001M\u0001M\u0001M\u0001M\u0001"+
		"M\u0001M\u0001M\u0001M\u0001M\u0001M\u0003M\u02d7\bM\u0001N\u0001N\u0001"+
		"O\u0001O\u0001P\u0001P\u0001P\u0005P\u02e0\bP\nP\fP\u02e3\tP\u0001Q\u0001"+
		"Q\u0001Q\u0001Q\u0001Q\u0001R\u0001R\u0001S\u0001S\u0001S\u0001S\u0001"+
		"S\u0001S\u0003S\u02f2\bS\u0001T\u0001T\u0001U\u0001U\u0001U\u0005U\u02f9"+
		"\bU\nU\fU\u02fc\tU\u0001V\u0001V\u0001V\u0005V\u0301\bV\nV\fV\u0304\t"+
		"V\u0001W\u0001W\u0001W\u0001W\u0001W\u0001W\u0003W\u030c\bW\u0001X\u0001"+
		"X\u0001Y\u0001Y\u0001Y\u0005Y\u0313\bY\nY\fY\u0316\tY\u0001Z\u0001Z\u0001"+
		"Z\u0001[\u0001[\u0001[\u0005[\u031e\b[\n[\f[\u0321\t[\u0001\\\u0001\\"+
		"\u0001\\\u0001]\u0001]\u0001]\u0005]\u0329\b]\n]\f]\u032c\t]\u0001^\u0001"+
		"^\u0001^\u0001_\u0001_\u0001_\u0005_\u0334\b_\n_\f_\u0337\t_\u0001`\u0001"+
		"`\u0001`\u0001a\u0001a\u0001a\u0005a\u033f\ba\na\fa\u0342\ta\u0001b\u0001"+
		"b\u0001b\u0001c\u0001c\u0001c\u0005c\u034a\bc\nc\fc\u034d\tc\u0001d\u0001"+
		"d\u0001d\u0001e\u0001e\u0001e\u0005e\u0355\be\ne\fe\u0358\te\u0001f\u0001"+
		"f\u0001f\u0001g\u0001g\u0001g\u0005g\u0360\bg\ng\fg\u0363\tg\u0001h\u0001"+
		"h\u0001h\u0005h\u0368\bh\nh\fh\u036b\th\u0001i\u0001i\u0001i\u0001i\u0001"+
		"i\u0001j\u0001j\u0001j\u0001j\u0001j\u0003j\u0377\bj\u0001k\u0001k\u0001"+
		"l\u0001l\u0001m\u0001m\u0001m\u0001n\u0001n\u0001n\u0001o\u0001o\u0001"+
		"o\u0005o\u0386\bo\no\fo\u0389\to\u0001p\u0001p\u0001p\u0001p\u0001q\u0001"+
		"q\u0001q\u0005q\u0392\bq\nq\fq\u0395\tq\u0001r\u0001r\u0001r\u0001r\u0001"+
		"r\u0001s\u0001s\u0001s\u0005s\u039f\bs\ns\fs\u03a2\ts\u0001t\u0001t\u0003"+
		"t\u03a6\bt\u0001t\u0001t\u0001u\u0001u\u0001u\u0001v\u0001v\u0001v\u0005"+
		"v\u03b0\bv\nv\fv\u03b3\tv\u0001w\u0001w\u0001w\u0001w\u0001x\u0001x\u0001"+
		"x\u0005x\u03bc\bx\nx\fx\u03bf\tx\u0001y\u0001y\u0001y\u0001y\u0001y\u0001"+
		"y\u0001z\u0001z\u0001{\u0001{\u0001{\u0005{\u03cc\b{\n{\f{\u03cf\t{\u0001"+
		"|\u0001|\u0001|\u0001|\u0001}\u0001}\u0001}\u0005}\u03d8\b}\n}\f}\u03db"+
		"\t}\u0001~\u0001~\u0001~\u0001\u007f\u0001\u007f\u0001\u007f\u0005\u007f"+
		"\u03e3\b\u007f\n\u007f\f\u007f\u03e6\t\u007f\u0001\u0080\u0001\u0080\u0001"+
		"\u0080\u0001\u0081\u0001\u0081\u0001\u0081\u0005\u0081\u03ee\b\u0081\n"+
		"\u0081\f\u0081\u03f1\t\u0081\u0001\u0082\u0001\u0082\u0001\u0082\u0001"+
		"\u0083\u0001\u0083\u0001\u0083\u0005\u0083\u03f9\b\u0083\n\u0083\f\u0083"+
		"\u03fc\t\u0083\u0001\u0084\u0001\u0084\u0001\u0084\u0001\u0085\u0001\u0085"+
		"\u0001\u0085\u0005\u0085\u0404\b\u0085\n\u0085\f\u0085\u0407\t\u0085\u0001"+
		"\u0086\u0001\u0086\u0001\u0086\u0001\u0087\u0001\u0087\u0001\u0087\u0005"+
		"\u0087\u040f\b\u0087\n\u0087\f\u0087\u0412\t\u0087\u0001\u0088\u0001\u0088"+
		"\u0001\u0088\u0001\u0089\u0001\u0089\u0001\u0089\u0005\u0089\u041a\b\u0089"+
		"\n\u0089\f\u0089\u041d\t\u0089\u0001\u008a\u0001\u008a\u0001\u008a\u0001"+
		"\u008b\u0001\u008b\u0001\u008b\u0005\u008b\u0425\b\u008b\n\u008b\f\u008b"+
		"\u0428\t\u008b\u0001\u008c\u0001\u008c\u0001\u008c\u0001\u008d\u0001\u008d"+
		"\u0001\u008d\u0005\u008d\u0430\b\u008d\n\u008d\f\u008d\u0433\t\u008d\u0001"+
		"\u008e\u0001\u008e\u0001\u008e\u0001\u008f\u0001\u008f\u0001\u0090\u0001"+
		"\u0090\u0001\u0090\u0000\u0000\u0091\u0000\u0002\u0004\u0006\b\n\f\u000e"+
		"\u0010\u0012\u0014\u0016\u0018\u001a\u001c\u001e \"$&(*,.02468:<>@BDF"+
		"HJLNPRTVXZ\\^`bdfhjlnprtvxz|~\u0080\u0082\u0084\u0086\u0088\u008a\u008c"+
		"\u008e\u0090\u0092\u0094\u0096\u0098\u009a\u009c\u009e\u00a0\u00a2\u00a4"+
		"\u00a6\u00a8\u00aa\u00ac\u00ae\u00b0\u00b2\u00b4\u00b6\u00b8\u00ba\u00bc"+
		"\u00be\u00c0\u00c2\u00c4\u00c6\u00c8\u00ca\u00cc\u00ce\u00d0\u00d2\u00d4"+
		"\u00d6\u00d8\u00da\u00dc\u00de\u00e0\u00e2\u00e4\u00e6\u00e8\u00ea\u00ec"+
		"\u00ee\u00f0\u00f2\u00f4\u00f6\u00f8\u00fa\u00fc\u00fe\u0100\u0102\u0104"+
		"\u0106\u0108\u010a\u010c\u010e\u0110\u0112\u0114\u0116\u0118\u011a\u011c"+
		"\u011e\u0120\u0000\u0010\u0001\u0000IL\u0001\u0000MP\u0001\u0000\u00a4"+
		"\u00a5\u0002\u0000JJQU\u0001\u0000Vc\u0001\u0000dm\u0001\u0000ns\u0001"+
		"\u0000tv\u0001\u0000w{\u0001\u0000|\u0088\u0001\u0000\u0089\u008c\u0001"+
		"\u0000\u008d\u0091\u0001\u0000\u0092\u0096\u0001\u0000\u0097\u009a\u0002"+
		"\u0000DH\u00ab\u00ab\u0003\u0000\u00a4\u00a4\u00a6\u00a6\u00a8\u00a8\u0419"+
		"\u0000\u0123\u0001\u0000\u0000\u0000\u0002\u0144\u0001\u0000\u0000\u0000"+
		"\u0004\u0146\u0001\u0000\u0000\u0000\u0006\u014e\u0001\u0000\u0000\u0000"+
		"\b\u0151\u0001\u0000\u0000\u0000\n\u0159\u0001\u0000\u0000\u0000\f\u015c"+
		"\u0001\u0000\u0000\u0000\u000e\u0164\u0001\u0000\u0000\u0000\u0010\u0167"+
		"\u0001\u0000\u0000\u0000\u0012\u016b\u0001\u0000\u0000\u0000\u0014\u016e"+
		"\u0001\u0000\u0000\u0000\u0016\u017c\u0001\u0000\u0000\u0000\u0018\u017e"+
		"\u0001\u0000\u0000\u0000\u001a\u0180\u0001\u0000\u0000\u0000\u001c\u0182"+
		"\u0001\u0000\u0000\u0000\u001e\u018a\u0001\u0000\u0000\u0000 \u018f\u0001"+
		"\u0000\u0000\u0000\"\u0191\u0001\u0000\u0000\u0000$\u019b\u0001\u0000"+
		"\u0000\u0000&\u019d\u0001\u0000\u0000\u0000(\u01a0\u0001\u0000\u0000\u0000"+
		"*\u01a2\u0001\u0000\u0000\u0000,\u01a5\u0001\u0000\u0000\u0000.\u01a8"+
		"\u0001\u0000\u0000\u00000\u01ab\u0001\u0000\u0000\u00002\u01ad\u0001\u0000"+
		"\u0000\u00004\u01b0\u0001\u0000\u0000\u00006\u01b2\u0001\u0000\u0000\u0000"+
		"8\u01b5\u0001\u0000\u0000\u0000:\u01b7\u0001\u0000\u0000\u0000<\u01cf"+
		"\u0001\u0000\u0000\u0000>\u01d1\u0001\u0000\u0000\u0000@\u01d6\u0001\u0000"+
		"\u0000\u0000B\u01de\u0001\u0000\u0000\u0000D\u01e2\u0001\u0000\u0000\u0000"+
		"F\u01e4\u0001\u0000\u0000\u0000H\u01e9\u0001\u0000\u0000\u0000J\u01f1"+
		"\u0001\u0000\u0000\u0000L\u01f5\u0001\u0000\u0000\u0000N\u01f7\u0001\u0000"+
		"\u0000\u0000P\u01fa\u0001\u0000\u0000\u0000R\u0202\u0001\u0000\u0000\u0000"+
		"T\u0206\u0001\u0000\u0000\u0000V\u0208\u0001\u0000\u0000\u0000X\u020b"+
		"\u0001\u0000\u0000\u0000Z\u0213\u0001\u0000\u0000\u0000\\\u021c\u0001"+
		"\u0000\u0000\u0000^\u0221\u0001\u0000\u0000\u0000`\u0229\u0001\u0000\u0000"+
		"\u0000b\u022d\u0001\u0000\u0000\u0000d\u0230\u0001\u0000\u0000\u0000f"+
		"\u0235\u0001\u0000\u0000\u0000h\u023d\u0001\u0000\u0000\u0000j\u0242\u0001"+
		"\u0000\u0000\u0000l\u0247\u0001\u0000\u0000\u0000n\u024c\u0001\u0000\u0000"+
		"\u0000p\u0254\u0001\u0000\u0000\u0000r\u0256\u0001\u0000\u0000\u0000t"+
		"\u025b\u0001\u0000\u0000\u0000v\u0263\u0001\u0000\u0000\u0000x\u0268\u0001"+
		"\u0000\u0000\u0000z\u0270\u0001\u0000\u0000\u0000|\u0275\u0001\u0000\u0000"+
		"\u0000~\u027d\u0001\u0000\u0000\u0000\u0080\u0280\u0001\u0000\u0000\u0000"+
		"\u0082\u0285\u0001\u0000\u0000\u0000\u0084\u028d\u0001\u0000\u0000\u0000"+
		"\u0086\u0291\u0001\u0000\u0000\u0000\u0088\u0293\u0001\u0000\u0000\u0000"+
		"\u008a\u0296\u0001\u0000\u0000\u0000\u008c\u02a0\u0001\u0000\u0000\u0000"+
		"\u008e\u02a2\u0001\u0000\u0000\u0000\u0090\u02a7\u0001\u0000\u0000\u0000"+
		"\u0092\u02b0\u0001\u0000\u0000\u0000\u0094\u02b2\u0001\u0000\u0000\u0000"+
		"\u0096\u02bc\u0001\u0000\u0000\u0000\u0098\u02be\u0001\u0000\u0000\u0000"+
		"\u009a\u02d6\u0001\u0000\u0000\u0000\u009c\u02d8\u0001\u0000\u0000\u0000"+
		"\u009e\u02da\u0001\u0000\u0000\u0000\u00a0\u02dc\u0001\u0000\u0000\u0000"+
		"\u00a2\u02e4\u0001\u0000\u0000\u0000\u00a4\u02e9\u0001\u0000\u0000\u0000"+
		"\u00a6\u02eb\u0001\u0000\u0000\u0000\u00a8\u02f3\u0001\u0000\u0000\u0000"+
		"\u00aa\u02f5\u0001\u0000\u0000\u0000\u00ac\u02fd\u0001\u0000\u0000\u0000"+
		"\u00ae\u030b\u0001\u0000\u0000\u0000\u00b0\u030d\u0001\u0000\u0000\u0000"+
		"\u00b2\u030f\u0001\u0000\u0000\u0000\u00b4\u0317\u0001\u0000\u0000\u0000"+
		"\u00b6\u031a\u0001\u0000\u0000\u0000\u00b8\u0322\u0001\u0000\u0000\u0000"+
		"\u00ba\u0325\u0001\u0000\u0000\u0000\u00bc\u032d\u0001\u0000\u0000\u0000"+
		"\u00be\u0330\u0001\u0000\u0000\u0000\u00c0\u0338\u0001\u0000\u0000\u0000"+
		"\u00c2\u033b\u0001\u0000\u0000\u0000\u00c4\u0343\u0001\u0000\u0000\u0000"+
		"\u00c6\u0346\u0001\u0000\u0000\u0000\u00c8\u034e\u0001\u0000\u0000\u0000"+
		"\u00ca\u0351\u0001\u0000\u0000\u0000\u00cc\u0359\u0001\u0000\u0000\u0000"+
		"\u00ce\u035c\u0001\u0000\u0000\u0000\u00d0\u0364\u0001\u0000\u0000\u0000"+
		"\u00d2\u036c\u0001\u0000\u0000\u0000\u00d4\u0371\u0001\u0000\u0000\u0000"+
		"\u00d6\u0378\u0001\u0000\u0000\u0000\u00d8\u037a\u0001\u0000\u0000\u0000"+
		"\u00da\u037c\u0001\u0000\u0000\u0000\u00dc\u037f\u0001\u0000\u0000\u0000"+
		"\u00de\u0382\u0001\u0000\u0000\u0000\u00e0\u038a\u0001\u0000\u0000\u0000"+
		"\u00e2\u038e\u0001\u0000\u0000\u0000\u00e4\u0396\u0001\u0000\u0000\u0000"+
		"\u00e6\u039b\u0001\u0000\u0000\u0000\u00e8\u03a3\u0001\u0000\u0000\u0000"+
		"\u00ea\u03a9\u0001\u0000\u0000\u0000\u00ec\u03ac\u0001\u0000\u0000\u0000"+
		"\u00ee\u03b4\u0001\u0000\u0000\u0000\u00f0\u03b8\u0001\u0000\u0000\u0000"+
		"\u00f2\u03c0\u0001\u0000\u0000\u0000\u00f4\u03c6\u0001\u0000\u0000\u0000"+
		"\u00f6\u03c8\u0001\u0000\u0000\u0000\u00f8\u03d0\u0001\u0000\u0000\u0000"+
		"\u00fa\u03d4\u0001\u0000\u0000\u0000\u00fc\u03dc\u0001\u0000\u0000\u0000"+
		"\u00fe\u03df\u0001\u0000\u0000\u0000\u0100\u03e7\u0001\u0000\u0000\u0000"+
		"\u0102\u03ea\u0001\u0000\u0000\u0000\u0104\u03f2\u0001\u0000\u0000\u0000"+
		"\u0106\u03f5\u0001\u0000\u0000\u0000\u0108\u03fd\u0001\u0000\u0000\u0000"+
		"\u010a\u0400\u0001\u0000\u0000\u0000\u010c\u0408\u0001\u0000\u0000\u0000"+
		"\u010e\u040b\u0001\u0000\u0000\u0000\u0110\u0413\u0001\u0000\u0000\u0000"+
		"\u0112\u0416\u0001\u0000\u0000\u0000\u0114\u041e\u0001\u0000\u0000\u0000"+
		"\u0116\u0421\u0001\u0000\u0000\u0000\u0118\u0429\u0001\u0000\u0000\u0000"+
		"\u011a\u042c\u0001\u0000\u0000\u0000\u011c\u0434\u0001\u0000\u0000\u0000"+
		"\u011e\u0437\u0001\u0000\u0000\u0000\u0120\u0439\u0001\u0000\u0000\u0000"+
		"\u0122\u0124\u0003\u0002\u0001\u0000\u0123\u0122\u0001\u0000\u0000\u0000"+
		"\u0124\u0125\u0001\u0000\u0000\u0000\u0125\u0123\u0001\u0000\u0000\u0000"+
		"\u0125\u0126\u0001\u0000\u0000\u0000\u0126\u0001\u0001\u0000\u0000\u0000"+
		"\u0127\u0145\u0003\u0004\u0002\u0000\u0128\u0145\u0003\b\u0004\u0000\u0129"+
		"\u0145\u0003\f\u0006\u0000\u012a\u0145\u0003\u0010\b\u0000\u012b\u0145"+
		"\u0003\u001c\u000e\u0000\u012c\u0145\u0003\u008aE\u0000\u012d\u0145\u0003"+
		"\u00a0P\u0000\u012e\u0145\u0003\u00b2Y\u0000\u012f\u0145\u0003\u00b6["+
		"\u0000\u0130\u0145\u0003\u00ba]\u0000\u0131\u0145\u0003\u00be_\u0000\u0132"+
		"\u0145\u0003\u00c2a\u0000\u0133\u0145\u0003\u00c6c\u0000\u0134\u0145\u0003"+
		"\u00cae\u0000\u0135\u0145\u0003\u00ceg\u0000\u0136\u0145\u0003\u00d0h"+
		"\u0000\u0137\u0145\u0003\u00e2q\u0000\u0138\u0145\u0003\u00e6s\u0000\u0139"+
		"\u0145\u0003\u00f0x\u0000\u013a\u0145\u0003\u00fa}\u0000\u013b\u0145\u0003"+
		"\u00fe\u007f\u0000\u013c\u0145\u0003\u0102\u0081\u0000\u013d\u0145\u0003"+
		"\u0106\u0083\u0000\u013e\u0145\u0003\u010a\u0085\u0000\u013f\u0145\u0003"+
		"\u010e\u0087\u0000\u0140\u0145\u0003\u0112\u0089\u0000\u0141\u0145\u0003"+
		"\u0116\u008b\u0000\u0142\u0145\u0003\u011a\u008d\u0000\u0143\u0145\u0003"+
		"\u011c\u008e\u0000\u0144\u0127\u0001\u0000\u0000\u0000\u0144\u0128\u0001"+
		"\u0000\u0000\u0000\u0144\u0129\u0001\u0000\u0000\u0000\u0144\u012a\u0001"+
		"\u0000\u0000\u0000\u0144\u012b\u0001\u0000\u0000\u0000\u0144\u012c\u0001"+
		"\u0000\u0000\u0000\u0144\u012d\u0001\u0000\u0000\u0000\u0144\u012e\u0001"+
		"\u0000\u0000\u0000\u0144\u012f\u0001\u0000\u0000\u0000\u0144\u0130\u0001"+
		"\u0000\u0000\u0000\u0144\u0131\u0001\u0000\u0000\u0000\u0144\u0132\u0001"+
		"\u0000\u0000\u0000\u0144\u0133\u0001\u0000\u0000\u0000\u0144\u0134\u0001"+
		"\u0000\u0000\u0000\u0144\u0135\u0001\u0000\u0000\u0000\u0144\u0136\u0001"+
		"\u0000\u0000\u0000\u0144\u0137\u0001\u0000\u0000\u0000\u0144\u0138\u0001"+
		"\u0000\u0000\u0000\u0144\u0139\u0001\u0000\u0000\u0000\u0144\u013a\u0001"+
		"\u0000\u0000\u0000\u0144\u013b\u0001\u0000\u0000\u0000\u0144\u013c\u0001"+
		"\u0000\u0000\u0000\u0144\u013d\u0001\u0000\u0000\u0000\u0144\u013e\u0001"+
		"\u0000\u0000\u0000\u0144\u013f\u0001\u0000\u0000\u0000\u0144\u0140\u0001"+
		"\u0000\u0000\u0000\u0144\u0141\u0001\u0000\u0000\u0000\u0144\u0142\u0001"+
		"\u0000\u0000\u0000\u0144\u0143\u0001\u0000\u0000\u0000\u0145\u0003\u0001"+
		"\u0000\u0000\u0000\u0146\u0147\u0005\u0001\u0000\u0000\u0147\u014b\u0005"+
		"\u00ac\u0000\u0000\u0148\u014a\u0003\u0006\u0003\u0000\u0149\u0148\u0001"+
		"\u0000\u0000\u0000\u014a\u014d\u0001\u0000\u0000\u0000\u014b\u0149\u0001"+
		"\u0000\u0000\u0000\u014b\u014c\u0001\u0000\u0000\u0000\u014c\u0005\u0001"+
		"\u0000\u0000\u0000\u014d\u014b\u0001\u0000\u0000\u0000\u014e\u014f\u0005"+
		"\u00ae\u0000\u0000\u014f\u0150\u0005\u00ac\u0000\u0000\u0150\u0007\u0001"+
		"\u0000\u0000\u0000\u0151\u0152\u0005\u0002\u0000\u0000\u0152\u0156\u0005"+
		"\u00ac\u0000\u0000\u0153\u0155\u0003\n\u0005\u0000\u0154\u0153\u0001\u0000"+
		"\u0000\u0000\u0155\u0158\u0001\u0000\u0000\u0000\u0156\u0154\u0001\u0000"+
		"\u0000\u0000\u0156\u0157\u0001\u0000\u0000\u0000\u0157\t\u0001\u0000\u0000"+
		"\u0000\u0158\u0156\u0001\u0000\u0000\u0000\u0159\u015a\u0005\u00ae\u0000"+
		"\u0000\u015a\u015b\u0005\u00ac\u0000\u0000\u015b\u000b\u0001\u0000\u0000"+
		"\u0000\u015c\u015d\u0005\u0003\u0000\u0000\u015d\u0161\u0005\u00ac\u0000"+
		"\u0000\u015e\u0160\u0003\u000e\u0007\u0000\u015f\u015e\u0001\u0000\u0000"+
		"\u0000\u0160\u0163\u0001\u0000\u0000\u0000\u0161\u015f\u0001\u0000\u0000"+
		"\u0000\u0161\u0162\u0001\u0000\u0000\u0000\u0162\r\u0001\u0000\u0000\u0000"+
		"\u0163\u0161\u0001\u0000\u0000\u0000\u0164\u0165\u0005\u00ae\u0000\u0000"+
		"\u0165\u0166\u0005\u00ac\u0000\u0000\u0166\u000f\u0001\u0000\u0000\u0000"+
		"\u0167\u0168\u0005\u0004\u0000\u0000\u0168\u0169\u0005\u00ac\u0000\u0000"+
		"\u0169\u016a\u0003\u0012\t\u0000\u016a\u0011\u0001\u0000\u0000\u0000\u016b"+
		"\u016c\u0005\u00ae\u0000\u0000\u016c\u016d\u0005\u00ac\u0000\u0000\u016d"+
		"\u0013\u0001\u0000\u0000\u0000\u016e\u0173\u0003\u0016\u000b\u0000\u016f"+
		"\u0170\u0005\u009c\u0000\u0000\u0170\u0172\u0003\u0016\u000b\u0000\u0171"+
		"\u016f\u0001\u0000\u0000\u0000\u0172\u0175\u0001\u0000\u0000\u0000\u0173"+
		"\u0171\u0001\u0000\u0000\u0000\u0173\u0174\u0001\u0000\u0000\u0000\u0174"+
		"\u0015\u0001\u0000\u0000\u0000\u0175\u0173\u0001\u0000\u0000\u0000\u0176"+
		"\u0177\u0005!\u0000\u0000\u0177\u017d\u0003\u0018\f\u0000\u0178\u0179"+
		"\u0005\u001f\u0000\u0000\u0179\u017d\u0003\u0094J\u0000\u017a\u017b\u0005"+
		" \u0000\u0000\u017b\u017d\u0003\u001a\r\u0000\u017c\u0176\u0001\u0000"+
		"\u0000\u0000\u017c\u0178\u0001\u0000\u0000\u0000\u017c\u017a\u0001\u0000"+
		"\u0000\u0000\u017d\u0017\u0001\u0000\u0000\u0000\u017e\u017f\u0007\u0000"+
		"\u0000\u0000\u017f\u0019\u0001\u0000\u0000\u0000\u0180\u0181\u0007\u0001"+
		"\u0000\u0000\u0181\u001b\u0001\u0000\u0000\u0000\u0182\u0183\u0005\u0005"+
		"\u0000\u0000\u0183\u0187\u0005\u00ac\u0000\u0000\u0184\u0186\u0003\u001e"+
		"\u000f\u0000\u0185\u0184\u0001\u0000\u0000\u0000\u0186\u0189\u0001\u0000"+
		"\u0000\u0000\u0187\u0185\u0001\u0000\u0000\u0000\u0187\u0188\u0001\u0000"+
		"\u0000\u0000\u0188\u001d\u0001\u0000\u0000\u0000\u0189\u0187\u0001\u0000"+
		"\u0000\u0000\u018a\u018b\u0003 \u0010\u0000\u018b\u018c\u0005\u009b\u0000"+
		"\u0000\u018c\u018d\u0003\"\u0011\u0000\u018d\u018e\u0005\u00ac\u0000\u0000"+
		"\u018e\u001f\u0001\u0000\u0000\u0000\u018f\u0190\u0005\u00ab\u0000\u0000"+
		"\u0190!\u0001\u0000\u0000\u0000\u0191\u0192\u0003$\u0012\u0000\u0192\u0193"+
		"\u0003&\u0013\u0000\u0193\u0194\u0003*\u0015\u0000\u0194\u0195\u0003,"+
		"\u0016\u0000\u0195\u0196\u0003.\u0017\u0000\u0196\u0197\u00032\u0019\u0000"+
		"\u0197\u0199\u00036\u001b\u0000\u0198\u019a\u0003:\u001d\u0000\u0199\u0198"+
		"\u0001\u0000\u0000\u0000\u0199\u019a\u0001\u0000\u0000\u0000\u019a#\u0001"+
		"\u0000\u0000\u0000\u019b\u019c\u0005\u00a8\u0000\u0000\u019c%\u0001\u0000"+
		"\u0000\u0000\u019d\u019e\u0005\"\u0000\u0000\u019e\u019f\u0003(\u0014"+
		"\u0000\u019f\'\u0001\u0000\u0000\u0000\u01a0\u01a1\u0007\u0002\u0000\u0000"+
		"\u01a1)\u0001\u0000\u0000\u0000\u01a2\u01a3\u0005#\u0000\u0000\u01a3\u01a4"+
		"\u0005\u00a4\u0000\u0000\u01a4+\u0001\u0000\u0000\u0000\u01a5\u01a6\u0005"+
		"$\u0000\u0000\u01a6\u01a7\u0005\u00a4\u0000\u0000\u01a7-\u0001\u0000\u0000"+
		"\u0000\u01a8\u01a9\u0005\u001d\u0000\u0000\u01a9\u01aa\u00030\u0018\u0000"+
		"\u01aa/\u0001\u0000\u0000\u0000\u01ab\u01ac\u0007\u0003\u0000\u0000\u01ac"+
		"1\u0001\u0000\u0000\u0000\u01ad\u01ae\u0005%\u0000\u0000\u01ae\u01af\u0003"+
		"4\u001a\u0000\u01af3\u0001\u0000\u0000\u0000\u01b0\u01b1\u0007\u0004\u0000"+
		"\u0000\u01b15\u0001\u0000\u0000\u0000\u01b2\u01b3\u0005&\u0000\u0000\u01b3"+
		"\u01b4\u00038\u001c\u0000\u01b47\u0001\u0000\u0000\u0000\u01b5\u01b6\u0007"+
		"\u0005\u0000\u0000\u01b69\u0001\u0000\u0000\u0000\u01b7\u01bc\u0003<\u001e"+
		"\u0000\u01b8\u01b9\u0005\u009c\u0000\u0000\u01b9\u01bb\u0003<\u001e\u0000"+
		"\u01ba\u01b8\u0001\u0000\u0000\u0000\u01bb\u01be\u0001\u0000\u0000\u0000"+
		"\u01bc\u01ba\u0001\u0000\u0000\u0000\u01bc\u01bd\u0001\u0000\u0000\u0000"+
		"\u01bd;\u0001\u0000\u0000\u0000\u01be\u01bc\u0001\u0000\u0000\u0000\u01bf"+
		"\u01d0\u0003>\u001f\u0000\u01c0\u01d0\u0003F#\u0000\u01c1\u01d0\u0003"+
		"N\'\u0000\u01c2\u01d0\u0003V+\u0000\u01c3\u01d0\u0003\\.\u0000\u01c4\u01d0"+
		"\u0003b1\u0000\u01c5\u01d0\u0003d2\u0000\u01c6\u01d0\u0003h4\u0000\u01c7"+
		"\u01d0\u0003j5\u0000\u01c8\u01d0\u0003l6\u0000\u01c9\u01d0\u0003r9\u0000"+
		"\u01ca\u01d0\u0003v;\u0000\u01cb\u01d0\u0003z=\u0000\u01cc\u01d0\u0003"+
		"~?\u0000\u01cd\u01d0\u0003\u0080@\u0000\u01ce\u01d0\u0003\u0088D\u0000"+
		"\u01cf\u01bf\u0001\u0000\u0000\u0000\u01cf\u01c0\u0001\u0000\u0000\u0000"+
		"\u01cf\u01c1\u0001\u0000\u0000\u0000\u01cf\u01c2\u0001\u0000\u0000\u0000"+
		"\u01cf\u01c3\u0001\u0000\u0000\u0000\u01cf\u01c4\u0001\u0000\u0000\u0000"+
		"\u01cf\u01c5\u0001\u0000\u0000\u0000\u01cf\u01c6\u0001\u0000\u0000\u0000"+
		"\u01cf\u01c7\u0001\u0000\u0000\u0000\u01cf\u01c8\u0001\u0000\u0000\u0000"+
		"\u01cf\u01c9\u0001\u0000\u0000\u0000\u01cf\u01ca\u0001\u0000\u0000\u0000"+
		"\u01cf\u01cb\u0001\u0000\u0000\u0000\u01cf\u01cc\u0001\u0000\u0000\u0000"+
		"\u01cf\u01cd\u0001\u0000\u0000\u0000\u01cf\u01ce\u0001\u0000\u0000\u0000"+
		"\u01d0=\u0001\u0000\u0000\u0000\u01d1\u01d2\u0005)\u0000\u0000\u01d2\u01d3"+
		"\u0005\u009e\u0000\u0000\u01d3\u01d4\u0003@ \u0000\u01d4\u01d5\u0005\u009f"+
		"\u0000\u0000\u01d5?\u0001\u0000\u0000\u0000\u01d6\u01db\u0003B!\u0000"+
		"\u01d7\u01d8\u0005\u009c\u0000\u0000\u01d8\u01da\u0003B!\u0000\u01d9\u01d7"+
		"\u0001\u0000\u0000\u0000\u01da\u01dd\u0001\u0000\u0000\u0000\u01db\u01d9"+
		"\u0001\u0000\u0000\u0000\u01db\u01dc\u0001\u0000\u0000\u0000\u01dcA\u0001"+
		"\u0000\u0000\u0000\u01dd\u01db\u0001\u0000\u0000\u0000\u01de\u01df\u0003"+
		"D\"\u0000\u01df\u01e0\u0005\u009d\u0000\u0000\u01e0\u01e1\u0005\u00a4"+
		"\u0000\u0000\u01e1C\u0001\u0000\u0000\u0000\u01e2\u01e3\u0007\u0006\u0000"+
		"\u0000\u01e3E\u0001\u0000\u0000\u0000\u01e4\u01e5\u0005*\u0000\u0000\u01e5"+
		"\u01e6\u0005\u009e\u0000\u0000\u01e6\u01e7\u0003H$\u0000\u01e7\u01e8\u0005"+
		"\u009f\u0000\u0000\u01e8G\u0001\u0000\u0000\u0000\u01e9\u01ee\u0003J%"+
		"\u0000\u01ea\u01eb\u0005\u009c\u0000\u0000\u01eb\u01ed\u0003J%\u0000\u01ec"+
		"\u01ea\u0001\u0000\u0000\u0000\u01ed\u01f0\u0001\u0000\u0000\u0000\u01ee"+
		"\u01ec\u0001\u0000\u0000\u0000\u01ee\u01ef\u0001\u0000\u0000\u0000\u01ef"+
		"I\u0001\u0000\u0000\u0000\u01f0\u01ee\u0001\u0000\u0000\u0000\u01f1\u01f2"+
		"\u0003L&\u0000\u01f2\u01f3\u0005\u00a0\u0000\u0000\u01f3\u01f4\u0005\u00a4"+
		"\u0000\u0000\u01f4K\u0001\u0000\u0000\u0000\u01f5\u01f6\u0007\u0007\u0000"+
		"\u0000\u01f6M\u0001\u0000\u0000\u0000\u01f7\u01f8\u0005+\u0000\u0000\u01f8"+
		"\u01f9\u0003P(\u0000\u01f9O\u0001\u0000\u0000\u0000\u01fa\u01ff\u0003"+
		"R)\u0000\u01fb\u01fc\u0005\u009c\u0000\u0000\u01fc\u01fe\u0003R)\u0000"+
		"\u01fd\u01fb\u0001\u0000\u0000\u0000\u01fe\u0201\u0001\u0000\u0000\u0000"+
		"\u01ff\u01fd\u0001\u0000\u0000\u0000\u01ff\u0200\u0001\u0000\u0000\u0000"+
		"\u0200Q\u0001\u0000\u0000\u0000\u0201\u01ff\u0001\u0000\u0000\u0000\u0202"+
		"\u0204\u0005\u00a4\u0000\u0000\u0203\u0205\u0003T*\u0000\u0204\u0203\u0001"+
		"\u0000\u0000\u0000\u0204\u0205\u0001\u0000\u0000\u0000\u0205S\u0001\u0000"+
		"\u0000\u0000\u0206\u0207\u0007\b\u0000\u0000\u0207U\u0001\u0000\u0000"+
		"\u0000\u0208\u0209\u0005,\u0000\u0000\u0209\u020a\u0003X,\u0000\u020a"+
		"W\u0001\u0000\u0000\u0000\u020b\u0210\u0003Z-\u0000\u020c\u020d\u0005"+
		"\u009c\u0000\u0000\u020d\u020f\u0003Z-\u0000\u020e\u020c\u0001\u0000\u0000"+
		"\u0000\u020f\u0212\u0001\u0000\u0000\u0000\u0210\u020e\u0001\u0000\u0000"+
		"\u0000\u0210\u0211\u0001\u0000\u0000\u0000\u0211Y\u0001\u0000\u0000\u0000"+
		"\u0212\u0210\u0001\u0000\u0000\u0000\u0213\u0214\u0005\u00a4\u0000\u0000"+
		"\u0214\u0215\u0005\u00a2\u0000\u0000\u0215\u021a\u0005\u00a4\u0000\u0000"+
		"\u0216\u0217\u0005\u00a0\u0000\u0000\u0217\u021b\u0005\u00a4\u0000\u0000"+
		"\u0218\u0219\u0005\u00a1\u0000\u0000\u0219\u021b\u0005\u00a4\u0000\u0000"+
		"\u021a\u0216\u0001\u0000\u0000\u0000\u021a\u0218\u0001\u0000\u0000\u0000"+
		"\u021a\u021b\u0001\u0000\u0000\u0000\u021b[\u0001\u0000\u0000\u0000\u021c"+
		"\u021d\u0005-\u0000\u0000\u021d\u021e\u0005\u009e\u0000\u0000\u021e\u021f"+
		"\u0003^/\u0000\u021f\u0220\u0005\u009f\u0000\u0000\u0220]\u0001\u0000"+
		"\u0000\u0000\u0221\u0226\u0003`0\u0000\u0222\u0223\u0005\u009c\u0000\u0000"+
		"\u0223\u0225\u0003`0\u0000\u0224\u0222\u0001\u0000\u0000\u0000\u0225\u0228"+
		"\u0001\u0000\u0000\u0000\u0226\u0224\u0001\u0000\u0000\u0000\u0226\u0227"+
		"\u0001\u0000\u0000\u0000\u0227_\u0001\u0000\u0000\u0000\u0228\u0226\u0001"+
		"\u0000\u0000\u0000\u0229\u022a\u0005\u00a8\u0000\u0000\u022a\u022b\u0005"+
		"\u00a0\u0000\u0000\u022b\u022c\u0005\u00a4\u0000\u0000\u022ca\u0001\u0000"+
		"\u0000\u0000\u022d\u022e\u0005.\u0000\u0000\u022e\u022f\u0005\u00a8\u0000"+
		"\u0000\u022fc\u0001\u0000\u0000\u0000\u0230\u0231\u0005/\u0000\u0000\u0231"+
		"\u0232\u0005\u009e\u0000\u0000\u0232\u0233\u0003f3\u0000\u0233\u0234\u0005"+
		"\u009f\u0000\u0000\u0234e\u0001\u0000\u0000\u0000\u0235\u023a\u0005\u00a8"+
		"\u0000\u0000\u0236\u0237\u0005\u009c\u0000\u0000\u0237\u0239\u0005\u00a8"+
		"\u0000\u0000\u0238\u0236\u0001\u0000\u0000\u0000\u0239\u023c\u0001\u0000"+
		"\u0000\u0000\u023a\u0238\u0001\u0000\u0000\u0000\u023a\u023b\u0001\u0000"+
		"\u0000\u0000\u023bg\u0001\u0000\u0000\u0000\u023c\u023a\u0001\u0000\u0000"+
		"\u0000\u023d\u023e\u00050\u0000\u0000\u023e\u023f\u0005\u009e\u0000\u0000"+
		"\u023f\u0240\u0003n7\u0000\u0240\u0241\u0005\u009f\u0000\u0000\u0241i"+
		"\u0001\u0000\u0000\u0000\u0242\u0243\u00051\u0000\u0000\u0243\u0244\u0005"+
		"\u009e\u0000\u0000\u0244\u0245\u0003n7\u0000\u0245\u0246\u0005\u009f\u0000"+
		"\u0000\u0246k\u0001\u0000\u0000\u0000\u0247\u0248\u00052\u0000\u0000\u0248"+
		"\u0249\u0005\u009e\u0000\u0000\u0249\u024a\u0003n7\u0000\u024a\u024b\u0005"+
		"\u009f\u0000\u0000\u024bm\u0001\u0000\u0000\u0000\u024c\u0251\u0003p8"+
		"\u0000\u024d\u024e\u0005\u009c\u0000\u0000\u024e\u0250\u0003p8\u0000\u024f"+
		"\u024d\u0001\u0000\u0000\u0000\u0250\u0253\u0001\u0000\u0000\u0000\u0251"+
		"\u024f\u0001\u0000\u0000\u0000\u0251\u0252\u0001\u0000\u0000\u0000\u0252"+
		"o\u0001\u0000\u0000\u0000\u0253\u0251\u0001\u0000\u0000\u0000\u0254\u0255"+
		"\u0007\t\u0000\u0000\u0255q\u0001\u0000\u0000\u0000\u0256\u0257\u0005"+
		"3\u0000\u0000\u0257\u0258\u0005\u009e\u0000\u0000\u0258\u0259\u0003t:"+
		"\u0000\u0259\u025a\u0005\u009f\u0000\u0000\u025as\u0001\u0000\u0000\u0000"+
		"\u025b\u0260\u0005\u00a8\u0000\u0000\u025c\u025d\u0005\u009c\u0000\u0000"+
		"\u025d\u025f\u0005\u00a8\u0000\u0000\u025e\u025c\u0001\u0000\u0000\u0000"+
		"\u025f\u0262\u0001\u0000\u0000\u0000\u0260\u025e\u0001\u0000\u0000\u0000"+
		"\u0260\u0261\u0001\u0000\u0000\u0000\u0261u\u0001\u0000\u0000\u0000\u0262"+
		"\u0260\u0001\u0000\u0000\u0000\u0263\u0264\u00054\u0000\u0000\u0264\u0265"+
		"\u0005\u009e\u0000\u0000\u0265\u0266\u0003x<\u0000\u0266\u0267\u0005\u009f"+
		"\u0000\u0000\u0267w\u0001\u0000\u0000\u0000\u0268\u026d\u0005\u00a8\u0000"+
		"\u0000\u0269\u026a\u0005\u009c\u0000\u0000\u026a\u026c\u0005\u00a8\u0000"+
		"\u0000\u026b\u0269\u0001\u0000\u0000\u0000\u026c\u026f\u0001\u0000\u0000"+
		"\u0000\u026d\u026b\u0001\u0000\u0000\u0000\u026d\u026e\u0001\u0000\u0000"+
		"\u0000\u026ey\u0001\u0000\u0000\u0000\u026f\u026d\u0001\u0000\u0000\u0000"+
		"\u0270\u0271\u00055\u0000\u0000\u0271\u0272\u0005\u009e\u0000\u0000\u0272"+
		"\u0273\u0003|>\u0000\u0273\u0274\u0005\u009f\u0000\u0000\u0274{\u0001"+
		"\u0000\u0000\u0000\u0275\u027a\u0005\u00a8\u0000\u0000\u0276\u0277\u0005"+
		"\u009c\u0000\u0000\u0277\u0279\u0005\u00a8\u0000\u0000\u0278\u0276\u0001"+
		"\u0000\u0000\u0000\u0279\u027c\u0001\u0000\u0000\u0000\u027a\u0278\u0001"+
		"\u0000\u0000\u0000\u027a\u027b\u0001\u0000\u0000\u0000\u027b}\u0001\u0000"+
		"\u0000\u0000\u027c\u027a\u0001\u0000\u0000\u0000\u027d\u027e\u00056\u0000"+
		"\u0000\u027e\u027f\u0005\u00a4\u0000\u0000\u027f\u007f\u0001\u0000\u0000"+
		"\u0000\u0280\u0281\u00057\u0000\u0000\u0281\u0282\u0005\u009e\u0000\u0000"+
		"\u0282\u0283\u0003\u0082A\u0000\u0283\u0284\u0005\u009f\u0000\u0000\u0284"+
		"\u0081\u0001\u0000\u0000\u0000\u0285\u028a\u0003\u0084B\u0000\u0286\u0287"+
		"\u0005\u009c\u0000\u0000\u0287\u0289\u0003\u0084B\u0000\u0288\u0286\u0001"+
		"\u0000\u0000\u0000\u0289\u028c\u0001\u0000\u0000\u0000\u028a\u0288\u0001"+
		"\u0000\u0000\u0000\u028a\u028b\u0001\u0000\u0000\u0000\u028b\u0083\u0001"+
		"\u0000\u0000\u0000\u028c\u028a\u0001\u0000\u0000\u0000\u028d\u028e\u0003"+
		"\u0086C\u0000\u028e\u028f\u0005\u009d\u0000\u0000\u028f\u0290\u0005\u00a4"+
		"\u0000\u0000\u0290\u0085\u0001\u0000\u0000\u0000\u0291\u0292\u0007\n\u0000"+
		"\u0000\u0292\u0087\u0001\u0000\u0000\u0000\u0293\u0294\u00058\u0000\u0000"+
		"\u0294\u0295\u0005\u00a4\u0000\u0000\u0295\u0089\u0001\u0000\u0000\u0000"+
		"\u0296\u0297\u0005\u0006\u0000\u0000\u0297\u029b\u0005\u00ac\u0000\u0000"+
		"\u0298\u029a\u0003\u008cF\u0000\u0299\u0298\u0001\u0000\u0000\u0000\u029a"+
		"\u029d\u0001\u0000\u0000\u0000\u029b\u0299\u0001\u0000\u0000\u0000\u029b"+
		"\u029c\u0001\u0000\u0000\u0000\u029c\u008b\u0001\u0000\u0000\u0000\u029d"+
		"\u029b\u0001\u0000\u0000\u0000\u029e\u02a1\u0003\u008eG\u0000\u029f\u02a1"+
		"\u0003\u0090H\u0000\u02a0\u029e\u0001\u0000\u0000\u0000\u02a0\u029f\u0001"+
		"\u0000\u0000\u0000\u02a1\u008d\u0001\u0000\u0000\u0000\u02a2\u02a3\u0003"+
		"\u0092I\u0000\u02a3\u02a4\u0005\u009b\u0000\u0000\u02a4\u02a5\u0003\u0094"+
		"J\u0000\u02a5\u02a6\u0005\u00ac\u0000\u0000\u02a6\u008f\u0001\u0000\u0000"+
		"\u0000\u02a7\u02a8\u0003\u0092I\u0000\u02a8\u02a9\u0005\u009b\u0000\u0000"+
		"\u02a9\u02aa\u0003\u0094J\u0000\u02aa\u02ac\u0003\u0096K\u0000\u02ab\u02ad"+
		"\u0003\u0098L\u0000\u02ac\u02ab\u0001\u0000\u0000\u0000\u02ac\u02ad\u0001"+
		"\u0000\u0000\u0000\u02ad\u02ae\u0001\u0000\u0000\u0000\u02ae\u02af\u0005"+
		"\u00ac\u0000\u0000\u02af\u0091\u0001\u0000\u0000\u0000\u02b0\u02b1\u0005"+
		"\u00ab\u0000\u0000\u02b1\u0093\u0001\u0000\u0000\u0000\u02b2\u02b3\u0005"+
		"\u00a3\u0000\u0000\u02b3\u02b4\u0005\u009c\u0000\u0000\u02b4\u02b5\u0005"+
		"\u00a3\u0000\u0000\u02b5\u0095\u0001\u0000\u0000\u0000\u02b6\u02b7\u0005"+
		"9\u0000\u0000\u02b7\u02bd\u0003 \u0010\u0000\u02b8\u02b9\u0005\"\u0000"+
		"\u0000\u02b9\u02bd\u0003(\u0014\u0000\u02ba\u02bb\u0005:\u0000\u0000\u02bb"+
		"\u02bd\u0005\u00a4\u0000\u0000\u02bc\u02b6\u0001\u0000\u0000\u0000\u02bc"+
		"\u02b8\u0001\u0000\u0000\u0000\u02bc\u02ba\u0001\u0000\u0000\u0000\u02bd"+
		"\u0097\u0001\u0000\u0000\u0000\u02be\u02c3\u0003\u009aM\u0000\u02bf\u02c0"+
		"\u0005\u009c\u0000\u0000\u02c0\u02c2\u0003\u009aM\u0000\u02c1\u02bf\u0001"+
		"\u0000\u0000\u0000\u02c2\u02c5\u0001\u0000\u0000\u0000\u02c3\u02c1\u0001"+
		"\u0000\u0000\u0000\u02c3\u02c4\u0001\u0000\u0000\u0000\u02c4\u0099\u0001"+
		"\u0000\u0000\u0000\u02c5\u02c3\u0001\u0000\u0000\u0000\u02c6\u02c7\u0005"+
		";\u0000\u0000\u02c7\u02d7\u0005\u00a8\u0000\u0000\u02c8\u02c9\u0005#\u0000"+
		"\u0000\u02c9\u02d7\u0005\u00a4\u0000\u0000\u02ca\u02cb\u0005<\u0000\u0000"+
		"\u02cb\u02d7\u0005\u00a4\u0000\u0000\u02cc\u02cd\u0005=\u0000\u0000\u02cd"+
		"\u02d7\u0003\u009cN\u0000\u02ce\u02cf\u0005>\u0000\u0000\u02cf\u02d7\u0005"+
		"\u00a8\u0000\u0000\u02d0\u02d1\u0005?\u0000\u0000\u02d1\u02d7\u0003\u009e"+
		"O\u0000\u02d2\u02d3\u0003\u011e\u008f\u0000\u02d3\u02d4\u0005\u009d\u0000"+
		"\u0000\u02d4\u02d5\u0003\u0120\u0090\u0000\u02d5\u02d7\u0001\u0000\u0000"+
		"\u0000\u02d6\u02c6\u0001\u0000\u0000\u0000\u02d6\u02c8\u0001\u0000\u0000"+
		"\u0000\u02d6\u02ca\u0001\u0000\u0000\u0000\u02d6\u02cc\u0001\u0000\u0000"+
		"\u0000\u02d6\u02ce\u0001\u0000\u0000\u0000\u02d6\u02d0\u0001\u0000\u0000"+
		"\u0000\u02d6\u02d2\u0001\u0000\u0000\u0000\u02d7\u009b\u0001\u0000\u0000"+
		"\u0000\u02d8\u02d9\u0007\u000b\u0000\u0000\u02d9\u009d\u0001\u0000\u0000"+
		"\u0000\u02da\u02db\u0007\f\u0000\u0000\u02db\u009f\u0001\u0000\u0000\u0000"+
		"\u02dc\u02dd\u0005\u0007\u0000\u0000\u02dd\u02e1\u0005\u00ac\u0000\u0000"+
		"\u02de\u02e0\u0003\u00a2Q\u0000\u02df\u02de\u0001\u0000\u0000\u0000\u02e0"+
		"\u02e3\u0001\u0000\u0000\u0000\u02e1\u02df\u0001\u0000\u0000\u0000\u02e1"+
		"\u02e2\u0001\u0000\u0000\u0000\u02e2\u00a1\u0001\u0000\u0000\u0000\u02e3"+
		"\u02e1\u0001\u0000\u0000\u0000\u02e4\u02e5\u0003\u00a4R\u0000\u02e5\u02e6"+
		"\u0005\u009b\u0000\u0000\u02e6\u02e7\u0003\u00a6S\u0000\u02e7\u02e8\u0005"+
		"\u00ac\u0000\u0000\u02e8\u00a3\u0001\u0000\u0000\u0000\u02e9\u02ea\u0005"+
		"\u00ab\u0000\u0000\u02ea\u00a5\u0001\u0000\u0000\u0000\u02eb\u02ec\u0003"+
		"\u00a8T\u0000\u02ec\u02ed\u0005@\u0000\u0000\u02ed\u02ee\u0005\u009e\u0000"+
		"\u0000\u02ee\u02ef\u0003\u00aaU\u0000\u02ef\u02f1\u0005\u009f\u0000\u0000"+
		"\u02f0\u02f2\u0003\u00acV\u0000\u02f1\u02f0\u0001\u0000\u0000\u0000\u02f1"+
		"\u02f2\u0001\u0000\u0000\u0000\u02f2\u00a7\u0001\u0000\u0000\u0000\u02f3"+
		"\u02f4\u0005\u00a8\u0000\u0000\u02f4\u00a9\u0001\u0000\u0000\u0000\u02f5"+
		"\u02fa\u0003\u0092I\u0000\u02f6\u02f7\u0005\u009c\u0000\u0000\u02f7\u02f9"+
		"\u0003\u0092I\u0000\u02f8\u02f6\u0001\u0000\u0000\u0000\u02f9\u02fc\u0001"+
		"\u0000\u0000\u0000\u02fa\u02f8\u0001\u0000\u0000\u0000\u02fa\u02fb\u0001"+
		"\u0000\u0000\u0000\u02fb\u00ab\u0001\u0000\u0000\u0000\u02fc\u02fa\u0001"+
		"\u0000\u0000\u0000\u02fd\u0302\u0003\u00aeW\u0000\u02fe\u02ff\u0005\u009c"+
		"\u0000\u0000\u02ff\u0301\u0003\u00aeW\u0000\u0300\u02fe\u0001\u0000\u0000"+
		"\u0000\u0301\u0304\u0001\u0000\u0000\u0000\u0302\u0300\u0001\u0000\u0000"+
		"\u0000\u0302\u0303\u0001\u0000\u0000\u0000\u0303\u00ad\u0001\u0000\u0000"+
		"\u0000\u0304\u0302\u0001\u0000\u0000\u0000\u0305\u0306\u0005A\u0000\u0000"+
		"\u0306\u030c\u0003\u00b0X\u0000\u0307\u0308\u0005B\u0000\u0000\u0308\u030c"+
		"\u0005\u00a4\u0000\u0000\u0309\u030a\u0005C\u0000\u0000\u030a\u030c\u0005"+
		"\u00a8\u0000\u0000\u030b\u0305\u0001\u0000\u0000\u0000\u030b\u0307\u0001"+
		"\u0000\u0000\u0000\u030b\u0309\u0001\u0000\u0000\u0000\u030c\u00af\u0001"+
		"\u0000\u0000\u0000\u030d\u030e\u0007\r\u0000\u0000\u030e\u00b1\u0001\u0000"+
		"\u0000\u0000\u030f\u0310\u0005\b\u0000\u0000\u0310\u0314\u0005\u00ac\u0000"+
		"\u0000\u0311\u0313\u0003\u00b4Z\u0000\u0312\u0311\u0001\u0000\u0000\u0000"+
		"\u0313\u0316\u0001\u0000\u0000\u0000\u0314\u0312\u0001\u0000\u0000\u0000"+
		"\u0314\u0315\u0001\u0000\u0000\u0000\u0315\u00b3\u0001\u0000\u0000\u0000"+
		"\u0316\u0314\u0001\u0000\u0000\u0000\u0317\u0318\u0005\u00ae\u0000\u0000"+
		"\u0318\u0319\u0005\u00ac\u0000\u0000\u0319\u00b5\u0001\u0000\u0000\u0000"+
		"\u031a\u031b\u0005\t\u0000\u0000\u031b\u031f\u0005\u00ac\u0000\u0000\u031c"+
		"\u031e\u0003\u00b8\\\u0000\u031d\u031c\u0001\u0000\u0000\u0000\u031e\u0321"+
		"\u0001\u0000\u0000\u0000\u031f\u031d\u0001\u0000\u0000\u0000\u031f\u0320"+
		"\u0001\u0000\u0000\u0000\u0320\u00b7\u0001\u0000\u0000\u0000\u0321\u031f"+
		"\u0001\u0000\u0000\u0000\u0322\u0323\u0005\u00ae\u0000\u0000\u0323\u0324"+
		"\u0005\u00ac\u0000\u0000\u0324\u00b9\u0001\u0000\u0000\u0000\u0325\u0326"+
		"\u0005\n\u0000\u0000\u0326\u032a\u0005\u00ac\u0000\u0000\u0327\u0329\u0003"+
		"\u00bc^\u0000\u0328\u0327\u0001\u0000\u0000\u0000\u0329\u032c\u0001\u0000"+
		"\u0000\u0000\u032a\u0328\u0001\u0000\u0000\u0000\u032a\u032b\u0001\u0000"+
		"\u0000\u0000\u032b\u00bb\u0001\u0000\u0000\u0000\u032c\u032a\u0001\u0000"+
		"\u0000\u0000\u032d\u032e\u0005\u00ae\u0000\u0000\u032e\u032f\u0005\u00ac"+
		"\u0000\u0000\u032f\u00bd\u0001\u0000\u0000\u0000\u0330\u0331\u0005\u000b"+
		"\u0000\u0000\u0331\u0335\u0005\u00ac\u0000\u0000\u0332\u0334\u0003\u00c0"+
		"`\u0000\u0333\u0332\u0001\u0000\u0000\u0000\u0334\u0337\u0001\u0000\u0000"+
		"\u0000\u0335\u0333\u0001\u0000\u0000\u0000\u0335\u0336\u0001\u0000\u0000"+
		"\u0000\u0336\u00bf\u0001\u0000\u0000\u0000\u0337\u0335\u0001\u0000\u0000"+
		"\u0000\u0338\u0339\u0005\u00ae\u0000\u0000\u0339\u033a\u0005\u00ac\u0000"+
		"\u0000\u033a\u00c1\u0001\u0000\u0000\u0000\u033b\u033c\u0005\f\u0000\u0000"+
		"\u033c\u0340\u0005\u00ac\u0000\u0000\u033d\u033f\u0003\u00c4b\u0000\u033e"+
		"\u033d\u0001\u0000\u0000\u0000\u033f\u0342\u0001\u0000\u0000\u0000\u0340"+
		"\u033e\u0001\u0000\u0000\u0000\u0340\u0341\u0001\u0000\u0000\u0000\u0341"+
		"\u00c3\u0001\u0000\u0000\u0000\u0342\u0340\u0001\u0000\u0000\u0000\u0343"+
		"\u0344\u0005\u00ae\u0000\u0000\u0344\u0345\u0005\u00ac\u0000\u0000\u0345"+
		"\u00c5\u0001\u0000\u0000\u0000\u0346\u0347\u0005\r\u0000\u0000\u0347\u034b"+
		"\u0005\u00ac\u0000\u0000\u0348\u034a\u0003\u00c8d\u0000\u0349\u0348\u0001"+
		"\u0000\u0000\u0000\u034a\u034d\u0001\u0000\u0000\u0000\u034b\u0349\u0001"+
		"\u0000\u0000\u0000\u034b\u034c\u0001\u0000\u0000\u0000\u034c\u00c7\u0001"+
		"\u0000\u0000\u0000\u034d\u034b\u0001\u0000\u0000\u0000\u034e\u034f\u0005"+
		"\u00ae\u0000\u0000\u034f\u0350\u0005\u00ac\u0000\u0000\u0350\u00c9\u0001"+
		"\u0000\u0000\u0000\u0351\u0352\u0005\u000e\u0000\u0000\u0352\u0356\u0005"+
		"\u00ac\u0000\u0000\u0353\u0355\u0003\u00ccf\u0000\u0354\u0353\u0001\u0000"+
		"\u0000\u0000\u0355\u0358\u0001\u0000\u0000\u0000\u0356\u0354\u0001\u0000"+
		"\u0000\u0000\u0356\u0357\u0001\u0000\u0000\u0000\u0357\u00cb\u0001\u0000"+
		"\u0000\u0000\u0358\u0356\u0001\u0000\u0000\u0000\u0359\u035a\u0005\u00ae"+
		"\u0000\u0000\u035a\u035b\u0005\u00ac\u0000\u0000\u035b\u00cd\u0001\u0000"+
		"\u0000\u0000\u035c\u035d\u0005\u000f\u0000\u0000\u035d\u0361\u0005\u00ac"+
		"\u0000\u0000\u035e\u0360\u0003\u011c\u008e\u0000\u035f\u035e\u0001\u0000"+
		"\u0000\u0000\u0360\u0363\u0001\u0000\u0000\u0000\u0361\u035f\u0001\u0000"+
		"\u0000\u0000\u0361\u0362\u0001\u0000\u0000\u0000\u0362\u00cf\u0001\u0000"+
		"\u0000\u0000\u0363\u0361\u0001\u0000\u0000\u0000\u0364\u0365\u0005\u0010"+
		"\u0000\u0000\u0365\u0369\u0005\u00ac\u0000\u0000\u0366\u0368\u0003\u00d2"+
		"i\u0000\u0367\u0366\u0001\u0000\u0000\u0000\u0368\u036b\u0001\u0000\u0000"+
		"\u0000\u0369\u0367\u0001\u0000\u0000\u0000\u0369\u036a\u0001\u0000\u0000"+
		"\u0000\u036a\u00d1\u0001\u0000\u0000\u0000\u036b\u0369\u0001\u0000\u0000"+
		"\u0000\u036c\u036d\u0005\u00a9\u0000\u0000\u036d\u036e\u0005\u009b\u0000"+
		"\u0000\u036e\u036f\u0003\u00d4j\u0000\u036f\u0370\u0005\u00ac\u0000\u0000"+
		"\u0370\u00d3\u0001\u0000\u0000\u0000\u0371\u0372\u0003\u00d6k\u0000\u0372"+
		"\u0373\u0003\u00d8l\u0000\u0373\u0374\u0003\u00dam\u0000\u0374\u0376\u0003"+
		"\u00dcn\u0000\u0375\u0377\u0003\u00deo\u0000\u0376\u0375\u0001\u0000\u0000"+
		"\u0000\u0376\u0377\u0001\u0000\u0000\u0000\u0377\u00d5\u0001\u0000\u0000"+
		"\u0000\u0378\u0379\u0005\u00a7\u0000\u0000\u0379\u00d7\u0001\u0000\u0000"+
		"\u0000\u037a\u037b\u0005\u00a8\u0000\u0000\u037b\u00d9\u0001\u0000\u0000"+
		"\u0000\u037c\u037d\u0005\'\u0000\u0000\u037d\u037e\u0005\u00a6\u0000\u0000"+
		"\u037e\u00db\u0001\u0000\u0000\u0000\u037f\u0380\u0005(\u0000\u0000\u0380"+
		"\u0381\u0005\u00a6\u0000\u0000\u0381\u00dd\u0001\u0000\u0000\u0000\u0382"+
		"\u0387\u0003\u00e0p\u0000\u0383\u0384\u0005\u009c\u0000\u0000\u0384\u0386"+
		"\u0003\u00e0p\u0000\u0385\u0383\u0001\u0000\u0000\u0000\u0386\u0389\u0001"+
		"\u0000\u0000\u0000\u0387\u0385\u0001\u0000\u0000\u0000\u0387\u0388\u0001"+
		"\u0000\u0000\u0000\u0388\u00df\u0001\u0000\u0000\u0000\u0389\u0387\u0001"+
		"\u0000\u0000\u0000\u038a\u038b\u0003\u011e\u008f\u0000\u038b\u038c\u0005"+
		"\u009d\u0000\u0000\u038c\u038d\u0003\u0120\u0090\u0000\u038d\u00e1\u0001"+
		"\u0000\u0000\u0000\u038e\u038f\u0005\u0011\u0000\u0000\u038f\u0393\u0005"+
		"\u00ac\u0000\u0000\u0390\u0392\u0003\u00e4r\u0000\u0391\u0390\u0001\u0000"+
		"\u0000\u0000\u0392\u0395\u0001\u0000\u0000\u0000\u0393\u0391\u0001\u0000"+
		"\u0000\u0000\u0393\u0394\u0001\u0000\u0000\u0000\u0394\u00e3\u0001\u0000"+
		"\u0000\u0000\u0395\u0393\u0001\u0000\u0000\u0000\u0396\u0397\u0003\u0094"+
		"J\u0000\u0397\u0398\u0005\u009b\u0000\u0000\u0398\u0399\u0005\u00a9\u0000"+
		"\u0000\u0399\u039a\u0005\u00ac\u0000\u0000\u039a\u00e5\u0001\u0000\u0000"+
		"\u0000\u039b\u039c\u0005\u0012\u0000\u0000\u039c\u03a0\u0005\u00ac\u0000"+
		"\u0000\u039d\u039f\u0003\u00e8t\u0000\u039e\u039d\u0001\u0000\u0000\u0000"+
		"\u039f\u03a2\u0001\u0000\u0000\u0000\u03a0\u039e\u0001\u0000\u0000\u0000"+
		"\u03a0\u03a1\u0001\u0000\u0000\u0000\u03a1\u00e7\u0001\u0000\u0000\u0000"+
		"\u03a2\u03a0\u0001\u0000\u0000\u0000\u03a3\u03a5\u0003\u00eau\u0000\u03a4"+
		"\u03a6\u0003\u00ecv\u0000\u03a5\u03a4\u0001\u0000\u0000\u0000\u03a5\u03a6"+
		"\u0001\u0000\u0000\u0000\u03a6\u03a7\u0001\u0000\u0000\u0000\u03a7\u03a8"+
		"\u0005\u00ac\u0000\u0000\u03a8\u00e9\u0001\u0000\u0000\u0000\u03a9\u03aa"+
		"\u0005%\u0000\u0000\u03aa\u03ab\u0005\u00a8\u0000\u0000\u03ab\u00eb\u0001"+
		"\u0000\u0000\u0000\u03ac\u03b1\u0003\u00eew\u0000\u03ad\u03ae\u0005\u009c"+
		"\u0000\u0000\u03ae\u03b0\u0003\u00eew\u0000\u03af\u03ad\u0001\u0000\u0000"+
		"\u0000\u03b0\u03b3\u0001\u0000\u0000\u0000\u03b1\u03af\u0001\u0000\u0000"+
		"\u0000\u03b1\u03b2\u0001\u0000\u0000\u0000\u03b2\u00ed\u0001\u0000\u0000"+
		"\u0000\u03b3\u03b1\u0001\u0000\u0000\u0000\u03b4\u03b5\u0003\u011e\u008f"+
		"\u0000\u03b5\u03b6\u0005\u009d\u0000\u0000\u03b6\u03b7\u0003\u0120\u0090"+
		"\u0000\u03b7\u00ef\u0001\u0000\u0000\u0000\u03b8\u03b9\u0005\u0013\u0000"+
		"\u0000\u03b9\u03bd\u0005\u00ac\u0000\u0000\u03ba\u03bc\u0003\u00f2y\u0000"+
		"\u03bb\u03ba\u0001\u0000\u0000\u0000\u03bc\u03bf\u0001\u0000\u0000\u0000"+
		"\u03bd\u03bb\u0001\u0000\u0000\u0000\u03bd\u03be\u0001\u0000\u0000\u0000"+
		"\u03be\u00f1\u0001\u0000\u0000\u0000\u03bf\u03bd\u0001\u0000\u0000\u0000"+
		"\u03c0\u03c1\u0005\u00aa\u0000\u0000\u03c1\u03c2\u0005\u009b\u0000\u0000"+
		"\u03c2\u03c3\u0003\u00f4z\u0000\u03c3\u03c4\u0003\u00f6{\u0000\u03c4\u03c5"+
		"\u0005\u00ac\u0000\u0000\u03c5\u00f3\u0001\u0000\u0000\u0000\u03c6\u03c7"+
		"\u0005\u00a8\u0000\u0000\u03c7\u00f5\u0001\u0000\u0000\u0000\u03c8\u03cd"+
		"\u0003\u00f8|\u0000\u03c9\u03ca\u0005\u009c\u0000\u0000\u03ca\u03cc\u0003"+
		"\u00f8|\u0000\u03cb\u03c9\u0001\u0000\u0000\u0000\u03cc\u03cf\u0001\u0000"+
		"\u0000\u0000\u03cd\u03cb\u0001\u0000\u0000\u0000\u03cd\u03ce\u0001\u0000"+
		"\u0000\u0000\u03ce\u00f7\u0001\u0000\u0000\u0000\u03cf\u03cd\u0001\u0000"+
		"\u0000\u0000\u03d0\u03d1\u0003\u011e\u008f\u0000\u03d1\u03d2\u0005\u009d"+
		"\u0000\u0000\u03d2\u03d3\u0003\u0120\u0090\u0000\u03d3\u00f9\u0001\u0000"+
		"\u0000\u0000\u03d4\u03d5\u0005\u0014\u0000\u0000\u03d5\u03d9\u0005\u00ac"+
		"\u0000\u0000\u03d6\u03d8\u0003\u00fc~\u0000\u03d7\u03d6\u0001\u0000\u0000"+
		"\u0000\u03d8\u03db\u0001\u0000\u0000\u0000\u03d9\u03d7\u0001\u0000\u0000"+
		"\u0000\u03d9\u03da\u0001\u0000\u0000\u0000\u03da\u00fb\u0001\u0000\u0000"+
		"\u0000\u03db\u03d9\u0001\u0000\u0000\u0000\u03dc\u03dd\u0005\u00ae\u0000"+
		"\u0000\u03dd\u03de\u0005\u00ac\u0000\u0000\u03de\u00fd\u0001\u0000\u0000"+
		"\u0000\u03df\u03e0\u0005\u0015\u0000\u0000\u03e0\u03e4\u0005\u00ac\u0000"+
		"\u0000\u03e1\u03e3\u0003\u0100\u0080\u0000\u03e2\u03e1\u0001\u0000\u0000"+
		"\u0000\u03e3\u03e6\u0001\u0000\u0000\u0000\u03e4\u03e2\u0001\u0000\u0000"+
		"\u0000\u03e4\u03e5\u0001\u0000\u0000\u0000\u03e5\u00ff\u0001\u0000\u0000"+
		"\u0000\u03e6\u03e4\u0001\u0000\u0000\u0000\u03e7\u03e8\u0005\u00ae\u0000"+
		"\u0000\u03e8\u03e9\u0005\u00ac\u0000\u0000\u03e9\u0101\u0001\u0000\u0000"+
		"\u0000\u03ea\u03eb\u0005\u0016\u0000\u0000\u03eb\u03ef\u0005\u00ac\u0000"+
		"\u0000\u03ec\u03ee\u0003\u0104\u0082\u0000\u03ed\u03ec\u0001\u0000\u0000"+
		"\u0000\u03ee\u03f1\u0001\u0000\u0000\u0000\u03ef\u03ed\u0001\u0000\u0000"+
		"\u0000\u03ef\u03f0\u0001\u0000\u0000\u0000\u03f0\u0103\u0001\u0000\u0000"+
		"\u0000\u03f1\u03ef\u0001\u0000\u0000\u0000\u03f2\u03f3\u0005\u00ae\u0000"+
		"\u0000\u03f3\u03f4\u0005\u00ac\u0000\u0000\u03f4\u0105\u0001\u0000\u0000"+
		"\u0000\u03f5\u03f6\u0005\u0017\u0000\u0000\u03f6\u03fa\u0005\u00ac\u0000"+
		"\u0000\u03f7\u03f9\u0003\u0108\u0084\u0000\u03f8\u03f7\u0001\u0000\u0000"+
		"\u0000\u03f9\u03fc\u0001\u0000\u0000\u0000\u03fa\u03f8\u0001\u0000\u0000"+
		"\u0000\u03fa\u03fb\u0001\u0000\u0000\u0000\u03fb\u0107\u0001\u0000\u0000"+
		"\u0000\u03fc\u03fa\u0001\u0000\u0000\u0000\u03fd\u03fe\u0005\u00ae\u0000"+
		"\u0000\u03fe\u03ff\u0005\u00ac\u0000\u0000\u03ff\u0109\u0001\u0000\u0000"+
		"\u0000\u0400\u0401\u0005\u0018\u0000\u0000\u0401\u0405\u0005\u00ac\u0000"+
		"\u0000\u0402\u0404\u0003\u010c\u0086\u0000\u0403\u0402\u0001\u0000\u0000"+
		"\u0000\u0404\u0407\u0001\u0000\u0000\u0000\u0405\u0403\u0001\u0000\u0000"+
		"\u0000\u0405\u0406\u0001\u0000\u0000\u0000\u0406\u010b\u0001\u0000\u0000"+
		"\u0000\u0407\u0405\u0001\u0000\u0000\u0000\u0408\u0409\u0005\u00ae\u0000"+
		"\u0000\u0409\u040a\u0005\u00ac\u0000\u0000\u040a\u010d\u0001\u0000\u0000"+
		"\u0000\u040b\u040c\u0005\u0019\u0000\u0000\u040c\u0410\u0005\u00ac\u0000"+
		"\u0000\u040d\u040f\u0003\u0110\u0088\u0000\u040e\u040d\u0001\u0000\u0000"+
		"\u0000\u040f\u0412\u0001\u0000\u0000\u0000\u0410\u040e\u0001\u0000\u0000"+
		"\u0000\u0410\u0411\u0001\u0000\u0000\u0000\u0411\u010f\u0001\u0000\u0000"+
		"\u0000\u0412\u0410\u0001\u0000\u0000\u0000\u0413\u0414\u0005\u00ae\u0000"+
		"\u0000\u0414\u0415\u0005\u00ac\u0000\u0000\u0415\u0111\u0001\u0000\u0000"+
		"\u0000\u0416\u0417\u0005\u001a\u0000\u0000\u0417\u041b\u0005\u00ac\u0000"+
		"\u0000\u0418\u041a\u0003\u0114\u008a\u0000\u0419\u0418\u0001\u0000\u0000"+
		"\u0000\u041a\u041d\u0001\u0000\u0000\u0000\u041b\u0419\u0001\u0000\u0000"+
		"\u0000\u041b\u041c\u0001\u0000\u0000\u0000\u041c\u0113\u0001\u0000\u0000"+
		"\u0000\u041d\u041b\u0001\u0000\u0000\u0000\u041e\u041f\u0005\u00ae\u0000"+
		"\u0000\u041f\u0420\u0005\u00ac\u0000\u0000\u0420\u0115\u0001\u0000\u0000"+
		"\u0000\u0421\u0422\u0005\u001b\u0000\u0000\u0422\u0426\u0005\u00ac\u0000"+
		"\u0000\u0423\u0425\u0003\u0118\u008c\u0000\u0424\u0423\u0001\u0000\u0000"+
		"\u0000\u0425\u0428\u0001\u0000\u0000\u0000\u0426\u0424\u0001\u0000\u0000"+
		"\u0000\u0426\u0427\u0001\u0000\u0000\u0000\u0427\u0117\u0001\u0000\u0000"+
		"\u0000\u0428\u0426\u0001\u0000\u0000\u0000\u0429\u042a\u0005\u00ae\u0000"+
		"\u0000\u042a\u042b\u0005\u00ac\u0000\u0000\u042b\u0119\u0001\u0000\u0000"+
		"\u0000\u042c\u042d\u0005\u001c\u0000\u0000\u042d\u0431\u0005\u00ac\u0000"+
		"\u0000\u042e\u0430\u0003\u011c\u008e\u0000\u042f\u042e\u0001\u0000\u0000"+
		"\u0000\u0430\u0433\u0001\u0000\u0000\u0000\u0431\u042f\u0001\u0000\u0000"+
		"\u0000\u0431\u0432\u0001\u0000\u0000\u0000\u0432\u011b\u0001\u0000\u0000"+
		"\u0000\u0433\u0431\u0001\u0000\u0000\u0000\u0434\u0435\u0005\u00ae\u0000"+
		"\u0000\u0435\u0436\u0005\u00ac\u0000\u0000\u0436\u011d\u0001\u0000\u0000"+
		"\u0000\u0437\u0438\u0007\u000e\u0000\u0000\u0438\u011f\u0001\u0000\u0000"+
		"\u0000\u0439\u043a\u0007\u000f\u0000\u0000\u043a\u0121\u0001\u0000\u0000"+
		"\u0000=\u0125\u0144\u014b\u0156\u0161\u0173\u017c\u0187\u0199\u01bc\u01cf"+
		"\u01db\u01ee\u01ff\u0204\u0210\u021a\u0226\u023a\u0251\u0260\u026d\u027a"+
		"\u028a\u029b\u02a0\u02ac\u02bc\u02c3\u02d6\u02e1\u02f1\u02fa\u0302\u030b"+
		"\u0314\u031f\u032a\u0335\u0340\u034b\u0356\u0361\u0369\u0376\u0387\u0393"+
		"\u03a0\u03a5\u03b1\u03bd\u03cd\u03d9\u03e4\u03ef\u03fa\u0405\u0410\u041b"+
		"\u0426\u0431";
	public static final ATN _ATN =
		new ATNDeserializer().deserialize(_serializedATN.toCharArray());
	static {
		_decisionToDFA = new DFA[_ATN.getNumberOfDecisions()];
		for (int i = 0; i < _ATN.getNumberOfDecisions(); i++) {
			_decisionToDFA[i] = new DFA(_ATN.getDecisionState(i), i);
		}
	}
}