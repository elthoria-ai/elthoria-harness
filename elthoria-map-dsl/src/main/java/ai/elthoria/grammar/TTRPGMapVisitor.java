// Generated from TTRPGMap.g4 by ANTLR 4.13.1
package ai.elthoria.grammar;
import org.antlr.v4.runtime.tree.ParseTreeVisitor;

/**
 * This interface defines a complete generic visitor for a parse tree produced
 * by {@link TTRPGMapParser}.
 *
 * @param <T> The return type of the visit operation. Use {@link Void} for
 * operations with no return type.
 */
public interface TTRPGMapVisitor<T> extends ParseTreeVisitor<T> {
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#dungeon}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDungeon(TTRPGMapParser.DungeonContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#section}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSection(TTRPGMapParser.SectionContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#header}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHeader(TTRPGMapParser.HeaderContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#headerLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHeaderLine(TTRPGMapParser.HeaderLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#gridDef}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitGridDef(TTRPGMapParser.GridDefContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#gridDefLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitGridDefLine(TTRPGMapParser.GridDefLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#grid}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitGrid(TTRPGMapParser.GridContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#gridLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitGridLine(TTRPGMapParser.GridLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#party}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitParty(TTRPGMapParser.PartyContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#partyLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPartyLine(TTRPGMapParser.PartyLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#partyProps}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPartyProps(TTRPGMapParser.PartyPropsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#partyProp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPartyProp(TTRPGMapParser.PartyPropContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#difficulty}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDifficulty(TTRPGMapParser.DifficultyContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#restStatus}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRestStatus(TTRPGMapParser.RestStatusContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityStats}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityStats(TTRPGMapParser.EntityStatsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityStatLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityStatLine(TTRPGMapParser.EntityStatLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityStatId}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityStatId(TTRPGMapParser.EntityStatIdContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityStatDef}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityStatDef(TTRPGMapParser.EntityStatDefContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityName}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityName(TTRPGMapParser.EntityNameContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#challengeRating}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitChallengeRating(TTRPGMapParser.ChallengeRatingContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#crValue}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCrValue(TTRPGMapParser.CrValueContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#hitPoints}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHitPoints(TTRPGMapParser.HitPointsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#armorClass}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitArmorClass(TTRPGMapParser.ArmorClassContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#creatureSize}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCreatureSize(TTRPGMapParser.CreatureSizeContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#sizeValue}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSizeValue(TTRPGMapParser.SizeValueContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#creatureType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCreatureType(TTRPGMapParser.CreatureTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#typeValue}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTypeValue(TTRPGMapParser.TypeValueContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#creatureAlignment}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCreatureAlignment(TTRPGMapParser.CreatureAlignmentContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#alignmentValue}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAlignmentValue(TTRPGMapParser.AlignmentValueContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityStatProps}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityStatProps(TTRPGMapParser.EntityStatPropsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityStatProp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityStatProp(TTRPGMapParser.EntityStatPropContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#abilityScores}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAbilityScores(TTRPGMapParser.AbilityScoresContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#abilityList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAbilityList(TTRPGMapParser.AbilityListContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#ability}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAbility(TTRPGMapParser.AbilityContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#abilityName}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAbilityName(TTRPGMapParser.AbilityNameContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#saves}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSaves(TTRPGMapParser.SavesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#saveList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSaveList(TTRPGMapParser.SaveListContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#save}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSave(TTRPGMapParser.SaveContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#saveType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSaveType(TTRPGMapParser.SaveTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#speed}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSpeed(TTRPGMapParser.SpeedContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#speedList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSpeedList(TTRPGMapParser.SpeedListContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#speedEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSpeedEntry(TTRPGMapParser.SpeedEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#speedType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSpeedType(TTRPGMapParser.SpeedTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#hitDice}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHitDice(TTRPGMapParser.HitDiceContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#hdList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHdList(TTRPGMapParser.HdListContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#hdEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHdEntry(TTRPGMapParser.HdEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#skills}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSkills(TTRPGMapParser.SkillsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#skillList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSkillList(TTRPGMapParser.SkillListContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#skillEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSkillEntry(TTRPGMapParser.SkillEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#senses}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSenses(TTRPGMapParser.SensesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#languages}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLanguages(TTRPGMapParser.LanguagesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#langList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLangList(TTRPGMapParser.LangListContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#immunities}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitImmunities(TTRPGMapParser.ImmunitiesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#resistances}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitResistances(TTRPGMapParser.ResistancesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#vulnerabilities}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitVulnerabilities(TTRPGMapParser.VulnerabilitiesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#damageTypeList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDamageTypeList(TTRPGMapParser.DamageTypeListContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#damageType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDamageType(TTRPGMapParser.DamageTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#traits}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTraits(TTRPGMapParser.TraitsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#traitList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTraitList(TTRPGMapParser.TraitListContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#actions}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitActions(TTRPGMapParser.ActionsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#actionList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitActionList(TTRPGMapParser.ActionListContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#reactions}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitReactions(TTRPGMapParser.ReactionsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#reactionList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitReactionList(TTRPGMapParser.ReactionListContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#legendaryActions}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLegendaryActions(TTRPGMapParser.LegendaryActionsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#bonuses}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBonuses(TTRPGMapParser.BonusesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#bonusList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBonusList(TTRPGMapParser.BonusListContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#bonusEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBonusEntry(TTRPGMapParser.BonusEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#bonusType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBonusType(TTRPGMapParser.BonusTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#initiative}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInitiative(TTRPGMapParser.InitiativeContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entities}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntities(TTRPGMapParser.EntitiesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityLine(TTRPGMapParser.EntityLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityPlacementSimple}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityPlacementSimple(TTRPGMapParser.EntityPlacementSimpleContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityPlacementDetailed}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityPlacementDetailed(TTRPGMapParser.EntityPlacementDetailedContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityId}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityId(TTRPGMapParser.EntityIdContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#position}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPosition(TTRPGMapParser.PositionContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityRef}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityRef(TTRPGMapParser.EntityRefContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityInstanceProps}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityInstanceProps(TTRPGMapParser.EntityInstancePropsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityInstanceProp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityInstanceProp(TTRPGMapParser.EntityInstancePropContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityStatus}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityStatus(TTRPGMapParser.EntityStatusContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#attitude}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAttitude(TTRPGMapParser.AttitudeContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#encounters}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEncounters(TTRPGMapParser.EncountersContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#encounterLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEncounterLine(TTRPGMapParser.EncounterLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#encounterId}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEncounterId(TTRPGMapParser.EncounterIdContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#encounterDef}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEncounterDef(TTRPGMapParser.EncounterDefContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#encounterName}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEncounterName(TTRPGMapParser.EncounterNameContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#entityIdList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEntityIdList(TTRPGMapParser.EntityIdListContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#encounterProps}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEncounterProps(TTRPGMapParser.EncounterPropsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#encounterProp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEncounterProp(TTRPGMapParser.EncounterPropContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#triggerType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTriggerType(TTRPGMapParser.TriggerTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#traps}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTraps(TTRPGMapParser.TrapsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#trapLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTrapLine(TTRPGMapParser.TrapLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#puzzles}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPuzzles(TTRPGMapParser.PuzzlesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#puzzleLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPuzzleLine(TTRPGMapParser.PuzzleLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#loot}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLoot(TTRPGMapParser.LootContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#lootLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLootLine(TTRPGMapParser.LootLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#npcs}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitNpcs(TTRPGMapParser.NpcsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#npcLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitNpcLine(TTRPGMapParser.NpcLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#obstacles}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitObstacles(TTRPGMapParser.ObstaclesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#obstacleLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitObstacleLine(TTRPGMapParser.ObstacleLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#rooms}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRooms(TTRPGMapParser.RoomsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#roomLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRoomLine(TTRPGMapParser.RoomLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#passages}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPassages(TTRPGMapParser.PassagesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#passageLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPassageLine(TTRPGMapParser.PassageLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#markers}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMarkers(TTRPGMapParser.MarkersContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#terrain}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTerrain(TTRPGMapParser.TerrainContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#terrainLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTerrainLine(TTRPGMapParser.TerrainLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#terrainDef}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTerrainDef(TTRPGMapParser.TerrainDefContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#symbol}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSymbol(TTRPGMapParser.SymbolContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#name}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitName(TTRPGMapParser.NameContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#walkable}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitWalkable(TTRPGMapParser.WalkableContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#transparent}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTransparent(TTRPGMapParser.TransparentContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#terrainProps}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTerrainProps(TTRPGMapParser.TerrainPropsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#terrainProp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTerrainProp(TTRPGMapParser.TerrainPropContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#terrainMap}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTerrainMap(TTRPGMapParser.TerrainMapContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#terrainMapLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTerrainMapLine(TTRPGMapParser.TerrainMapLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#biome}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBiome(TTRPGMapParser.BiomeContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#biomeLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBiomeLine(TTRPGMapParser.BiomeLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#biomeType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBiomeType(TTRPGMapParser.BiomeTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#biomeProps}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBiomeProps(TTRPGMapParser.BiomePropsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#biomeProp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBiomeProp(TTRPGMapParser.BiomePropContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#roomTemplate}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRoomTemplate(TTRPGMapParser.RoomTemplateContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#roomTemplateLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRoomTemplateLine(TTRPGMapParser.RoomTemplateLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#templateName}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTemplateName(TTRPGMapParser.TemplateNameContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#templateProps}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTemplateProps(TTRPGMapParser.TemplatePropsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#templateProp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTemplateProp(TTRPGMapParser.TemplatePropContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#resourceNodes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitResourceNodes(TTRPGMapParser.ResourceNodesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#resourceLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitResourceLine(TTRPGMapParser.ResourceLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#magicalFeatures}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMagicalFeatures(TTRPGMapParser.MagicalFeaturesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#magicalFeatureLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMagicalFeatureLine(TTRPGMapParser.MagicalFeatureLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#naturalFeatures}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitNaturalFeatures(TTRPGMapParser.NaturalFeaturesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#naturalFeatureLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitNaturalFeatureLine(TTRPGMapParser.NaturalFeatureLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#metaStatus}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMetaStatus(TTRPGMapParser.MetaStatusContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#metaStatusLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMetaStatusLine(TTRPGMapParser.MetaStatusLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#quests}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitQuests(TTRPGMapParser.QuestsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#questLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitQuestLine(TTRPGMapParser.QuestLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#questObjectives}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitQuestObjectives(TTRPGMapParser.QuestObjectivesContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#questObjectiveLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitQuestObjectiveLine(TTRPGMapParser.QuestObjectiveLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#story}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitStory(TTRPGMapParser.StoryContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#storyLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitStoryLine(TTRPGMapParser.StoryLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#storyElements}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitStoryElements(TTRPGMapParser.StoryElementsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#storyElementLine}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitStoryElementLine(TTRPGMapParser.StoryElementLineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#legends}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLegends(TTRPGMapParser.LegendsContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#line}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLine(TTRPGMapParser.LineContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#propName}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPropName(TTRPGMapParser.PropNameContext ctx);
	/**
	 * Visit a parse tree produced by {@link TTRPGMapParser#propValue}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPropValue(TTRPGMapParser.PropValueContext ctx);
}