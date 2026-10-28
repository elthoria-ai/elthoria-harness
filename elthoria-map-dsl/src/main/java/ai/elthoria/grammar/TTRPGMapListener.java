// Generated from TTRPGMap.g4 by ANTLR 4.13.1
package ai.elthoria.grammar;
import org.antlr.v4.runtime.tree.ParseTreeListener;

/**
 * This interface defines a complete listener for a parse tree produced by
 * {@link TTRPGMapParser}.
 */
public interface TTRPGMapListener extends ParseTreeListener {
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#dungeon}.
	 * @param ctx the parse tree
	 */
	void enterDungeon(TTRPGMapParser.DungeonContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#dungeon}.
	 * @param ctx the parse tree
	 */
	void exitDungeon(TTRPGMapParser.DungeonContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#section}.
	 * @param ctx the parse tree
	 */
	void enterSection(TTRPGMapParser.SectionContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#section}.
	 * @param ctx the parse tree
	 */
	void exitSection(TTRPGMapParser.SectionContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#header}.
	 * @param ctx the parse tree
	 */
	void enterHeader(TTRPGMapParser.HeaderContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#header}.
	 * @param ctx the parse tree
	 */
	void exitHeader(TTRPGMapParser.HeaderContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#headerLine}.
	 * @param ctx the parse tree
	 */
	void enterHeaderLine(TTRPGMapParser.HeaderLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#headerLine}.
	 * @param ctx the parse tree
	 */
	void exitHeaderLine(TTRPGMapParser.HeaderLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#gridDef}.
	 * @param ctx the parse tree
	 */
	void enterGridDef(TTRPGMapParser.GridDefContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#gridDef}.
	 * @param ctx the parse tree
	 */
	void exitGridDef(TTRPGMapParser.GridDefContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#gridDefLine}.
	 * @param ctx the parse tree
	 */
	void enterGridDefLine(TTRPGMapParser.GridDefLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#gridDefLine}.
	 * @param ctx the parse tree
	 */
	void exitGridDefLine(TTRPGMapParser.GridDefLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#grid}.
	 * @param ctx the parse tree
	 */
	void enterGrid(TTRPGMapParser.GridContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#grid}.
	 * @param ctx the parse tree
	 */
	void exitGrid(TTRPGMapParser.GridContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#gridLine}.
	 * @param ctx the parse tree
	 */
	void enterGridLine(TTRPGMapParser.GridLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#gridLine}.
	 * @param ctx the parse tree
	 */
	void exitGridLine(TTRPGMapParser.GridLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#party}.
	 * @param ctx the parse tree
	 */
	void enterParty(TTRPGMapParser.PartyContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#party}.
	 * @param ctx the parse tree
	 */
	void exitParty(TTRPGMapParser.PartyContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#partyLine}.
	 * @param ctx the parse tree
	 */
	void enterPartyLine(TTRPGMapParser.PartyLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#partyLine}.
	 * @param ctx the parse tree
	 */
	void exitPartyLine(TTRPGMapParser.PartyLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#partyProps}.
	 * @param ctx the parse tree
	 */
	void enterPartyProps(TTRPGMapParser.PartyPropsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#partyProps}.
	 * @param ctx the parse tree
	 */
	void exitPartyProps(TTRPGMapParser.PartyPropsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#partyProp}.
	 * @param ctx the parse tree
	 */
	void enterPartyProp(TTRPGMapParser.PartyPropContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#partyProp}.
	 * @param ctx the parse tree
	 */
	void exitPartyProp(TTRPGMapParser.PartyPropContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#difficulty}.
	 * @param ctx the parse tree
	 */
	void enterDifficulty(TTRPGMapParser.DifficultyContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#difficulty}.
	 * @param ctx the parse tree
	 */
	void exitDifficulty(TTRPGMapParser.DifficultyContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#restStatus}.
	 * @param ctx the parse tree
	 */
	void enterRestStatus(TTRPGMapParser.RestStatusContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#restStatus}.
	 * @param ctx the parse tree
	 */
	void exitRestStatus(TTRPGMapParser.RestStatusContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityStats}.
	 * @param ctx the parse tree
	 */
	void enterEntityStats(TTRPGMapParser.EntityStatsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityStats}.
	 * @param ctx the parse tree
	 */
	void exitEntityStats(TTRPGMapParser.EntityStatsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityStatLine}.
	 * @param ctx the parse tree
	 */
	void enterEntityStatLine(TTRPGMapParser.EntityStatLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityStatLine}.
	 * @param ctx the parse tree
	 */
	void exitEntityStatLine(TTRPGMapParser.EntityStatLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityStatId}.
	 * @param ctx the parse tree
	 */
	void enterEntityStatId(TTRPGMapParser.EntityStatIdContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityStatId}.
	 * @param ctx the parse tree
	 */
	void exitEntityStatId(TTRPGMapParser.EntityStatIdContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityStatDef}.
	 * @param ctx the parse tree
	 */
	void enterEntityStatDef(TTRPGMapParser.EntityStatDefContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityStatDef}.
	 * @param ctx the parse tree
	 */
	void exitEntityStatDef(TTRPGMapParser.EntityStatDefContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityName}.
	 * @param ctx the parse tree
	 */
	void enterEntityName(TTRPGMapParser.EntityNameContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityName}.
	 * @param ctx the parse tree
	 */
	void exitEntityName(TTRPGMapParser.EntityNameContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#challengeRating}.
	 * @param ctx the parse tree
	 */
	void enterChallengeRating(TTRPGMapParser.ChallengeRatingContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#challengeRating}.
	 * @param ctx the parse tree
	 */
	void exitChallengeRating(TTRPGMapParser.ChallengeRatingContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#crValue}.
	 * @param ctx the parse tree
	 */
	void enterCrValue(TTRPGMapParser.CrValueContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#crValue}.
	 * @param ctx the parse tree
	 */
	void exitCrValue(TTRPGMapParser.CrValueContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#hitPoints}.
	 * @param ctx the parse tree
	 */
	void enterHitPoints(TTRPGMapParser.HitPointsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#hitPoints}.
	 * @param ctx the parse tree
	 */
	void exitHitPoints(TTRPGMapParser.HitPointsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#armorClass}.
	 * @param ctx the parse tree
	 */
	void enterArmorClass(TTRPGMapParser.ArmorClassContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#armorClass}.
	 * @param ctx the parse tree
	 */
	void exitArmorClass(TTRPGMapParser.ArmorClassContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#creatureSize}.
	 * @param ctx the parse tree
	 */
	void enterCreatureSize(TTRPGMapParser.CreatureSizeContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#creatureSize}.
	 * @param ctx the parse tree
	 */
	void exitCreatureSize(TTRPGMapParser.CreatureSizeContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#sizeValue}.
	 * @param ctx the parse tree
	 */
	void enterSizeValue(TTRPGMapParser.SizeValueContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#sizeValue}.
	 * @param ctx the parse tree
	 */
	void exitSizeValue(TTRPGMapParser.SizeValueContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#creatureType}.
	 * @param ctx the parse tree
	 */
	void enterCreatureType(TTRPGMapParser.CreatureTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#creatureType}.
	 * @param ctx the parse tree
	 */
	void exitCreatureType(TTRPGMapParser.CreatureTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#typeValue}.
	 * @param ctx the parse tree
	 */
	void enterTypeValue(TTRPGMapParser.TypeValueContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#typeValue}.
	 * @param ctx the parse tree
	 */
	void exitTypeValue(TTRPGMapParser.TypeValueContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#creatureAlignment}.
	 * @param ctx the parse tree
	 */
	void enterCreatureAlignment(TTRPGMapParser.CreatureAlignmentContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#creatureAlignment}.
	 * @param ctx the parse tree
	 */
	void exitCreatureAlignment(TTRPGMapParser.CreatureAlignmentContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#alignmentValue}.
	 * @param ctx the parse tree
	 */
	void enterAlignmentValue(TTRPGMapParser.AlignmentValueContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#alignmentValue}.
	 * @param ctx the parse tree
	 */
	void exitAlignmentValue(TTRPGMapParser.AlignmentValueContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityStatProps}.
	 * @param ctx the parse tree
	 */
	void enterEntityStatProps(TTRPGMapParser.EntityStatPropsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityStatProps}.
	 * @param ctx the parse tree
	 */
	void exitEntityStatProps(TTRPGMapParser.EntityStatPropsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityStatProp}.
	 * @param ctx the parse tree
	 */
	void enterEntityStatProp(TTRPGMapParser.EntityStatPropContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityStatProp}.
	 * @param ctx the parse tree
	 */
	void exitEntityStatProp(TTRPGMapParser.EntityStatPropContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#abilityScores}.
	 * @param ctx the parse tree
	 */
	void enterAbilityScores(TTRPGMapParser.AbilityScoresContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#abilityScores}.
	 * @param ctx the parse tree
	 */
	void exitAbilityScores(TTRPGMapParser.AbilityScoresContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#abilityList}.
	 * @param ctx the parse tree
	 */
	void enterAbilityList(TTRPGMapParser.AbilityListContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#abilityList}.
	 * @param ctx the parse tree
	 */
	void exitAbilityList(TTRPGMapParser.AbilityListContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#ability}.
	 * @param ctx the parse tree
	 */
	void enterAbility(TTRPGMapParser.AbilityContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#ability}.
	 * @param ctx the parse tree
	 */
	void exitAbility(TTRPGMapParser.AbilityContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#abilityName}.
	 * @param ctx the parse tree
	 */
	void enterAbilityName(TTRPGMapParser.AbilityNameContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#abilityName}.
	 * @param ctx the parse tree
	 */
	void exitAbilityName(TTRPGMapParser.AbilityNameContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#saves}.
	 * @param ctx the parse tree
	 */
	void enterSaves(TTRPGMapParser.SavesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#saves}.
	 * @param ctx the parse tree
	 */
	void exitSaves(TTRPGMapParser.SavesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#saveList}.
	 * @param ctx the parse tree
	 */
	void enterSaveList(TTRPGMapParser.SaveListContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#saveList}.
	 * @param ctx the parse tree
	 */
	void exitSaveList(TTRPGMapParser.SaveListContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#save}.
	 * @param ctx the parse tree
	 */
	void enterSave(TTRPGMapParser.SaveContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#save}.
	 * @param ctx the parse tree
	 */
	void exitSave(TTRPGMapParser.SaveContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#saveType}.
	 * @param ctx the parse tree
	 */
	void enterSaveType(TTRPGMapParser.SaveTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#saveType}.
	 * @param ctx the parse tree
	 */
	void exitSaveType(TTRPGMapParser.SaveTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#speed}.
	 * @param ctx the parse tree
	 */
	void enterSpeed(TTRPGMapParser.SpeedContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#speed}.
	 * @param ctx the parse tree
	 */
	void exitSpeed(TTRPGMapParser.SpeedContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#speedList}.
	 * @param ctx the parse tree
	 */
	void enterSpeedList(TTRPGMapParser.SpeedListContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#speedList}.
	 * @param ctx the parse tree
	 */
	void exitSpeedList(TTRPGMapParser.SpeedListContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#speedEntry}.
	 * @param ctx the parse tree
	 */
	void enterSpeedEntry(TTRPGMapParser.SpeedEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#speedEntry}.
	 * @param ctx the parse tree
	 */
	void exitSpeedEntry(TTRPGMapParser.SpeedEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#speedType}.
	 * @param ctx the parse tree
	 */
	void enterSpeedType(TTRPGMapParser.SpeedTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#speedType}.
	 * @param ctx the parse tree
	 */
	void exitSpeedType(TTRPGMapParser.SpeedTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#hitDice}.
	 * @param ctx the parse tree
	 */
	void enterHitDice(TTRPGMapParser.HitDiceContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#hitDice}.
	 * @param ctx the parse tree
	 */
	void exitHitDice(TTRPGMapParser.HitDiceContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#hdList}.
	 * @param ctx the parse tree
	 */
	void enterHdList(TTRPGMapParser.HdListContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#hdList}.
	 * @param ctx the parse tree
	 */
	void exitHdList(TTRPGMapParser.HdListContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#hdEntry}.
	 * @param ctx the parse tree
	 */
	void enterHdEntry(TTRPGMapParser.HdEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#hdEntry}.
	 * @param ctx the parse tree
	 */
	void exitHdEntry(TTRPGMapParser.HdEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#skills}.
	 * @param ctx the parse tree
	 */
	void enterSkills(TTRPGMapParser.SkillsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#skills}.
	 * @param ctx the parse tree
	 */
	void exitSkills(TTRPGMapParser.SkillsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#skillList}.
	 * @param ctx the parse tree
	 */
	void enterSkillList(TTRPGMapParser.SkillListContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#skillList}.
	 * @param ctx the parse tree
	 */
	void exitSkillList(TTRPGMapParser.SkillListContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#skillEntry}.
	 * @param ctx the parse tree
	 */
	void enterSkillEntry(TTRPGMapParser.SkillEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#skillEntry}.
	 * @param ctx the parse tree
	 */
	void exitSkillEntry(TTRPGMapParser.SkillEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#senses}.
	 * @param ctx the parse tree
	 */
	void enterSenses(TTRPGMapParser.SensesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#senses}.
	 * @param ctx the parse tree
	 */
	void exitSenses(TTRPGMapParser.SensesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#languages}.
	 * @param ctx the parse tree
	 */
	void enterLanguages(TTRPGMapParser.LanguagesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#languages}.
	 * @param ctx the parse tree
	 */
	void exitLanguages(TTRPGMapParser.LanguagesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#langList}.
	 * @param ctx the parse tree
	 */
	void enterLangList(TTRPGMapParser.LangListContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#langList}.
	 * @param ctx the parse tree
	 */
	void exitLangList(TTRPGMapParser.LangListContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#immunities}.
	 * @param ctx the parse tree
	 */
	void enterImmunities(TTRPGMapParser.ImmunitiesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#immunities}.
	 * @param ctx the parse tree
	 */
	void exitImmunities(TTRPGMapParser.ImmunitiesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#resistances}.
	 * @param ctx the parse tree
	 */
	void enterResistances(TTRPGMapParser.ResistancesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#resistances}.
	 * @param ctx the parse tree
	 */
	void exitResistances(TTRPGMapParser.ResistancesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#vulnerabilities}.
	 * @param ctx the parse tree
	 */
	void enterVulnerabilities(TTRPGMapParser.VulnerabilitiesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#vulnerabilities}.
	 * @param ctx the parse tree
	 */
	void exitVulnerabilities(TTRPGMapParser.VulnerabilitiesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#damageTypeList}.
	 * @param ctx the parse tree
	 */
	void enterDamageTypeList(TTRPGMapParser.DamageTypeListContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#damageTypeList}.
	 * @param ctx the parse tree
	 */
	void exitDamageTypeList(TTRPGMapParser.DamageTypeListContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#damageType}.
	 * @param ctx the parse tree
	 */
	void enterDamageType(TTRPGMapParser.DamageTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#damageType}.
	 * @param ctx the parse tree
	 */
	void exitDamageType(TTRPGMapParser.DamageTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#traits}.
	 * @param ctx the parse tree
	 */
	void enterTraits(TTRPGMapParser.TraitsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#traits}.
	 * @param ctx the parse tree
	 */
	void exitTraits(TTRPGMapParser.TraitsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#traitList}.
	 * @param ctx the parse tree
	 */
	void enterTraitList(TTRPGMapParser.TraitListContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#traitList}.
	 * @param ctx the parse tree
	 */
	void exitTraitList(TTRPGMapParser.TraitListContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#actions}.
	 * @param ctx the parse tree
	 */
	void enterActions(TTRPGMapParser.ActionsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#actions}.
	 * @param ctx the parse tree
	 */
	void exitActions(TTRPGMapParser.ActionsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#actionList}.
	 * @param ctx the parse tree
	 */
	void enterActionList(TTRPGMapParser.ActionListContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#actionList}.
	 * @param ctx the parse tree
	 */
	void exitActionList(TTRPGMapParser.ActionListContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#reactions}.
	 * @param ctx the parse tree
	 */
	void enterReactions(TTRPGMapParser.ReactionsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#reactions}.
	 * @param ctx the parse tree
	 */
	void exitReactions(TTRPGMapParser.ReactionsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#reactionList}.
	 * @param ctx the parse tree
	 */
	void enterReactionList(TTRPGMapParser.ReactionListContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#reactionList}.
	 * @param ctx the parse tree
	 */
	void exitReactionList(TTRPGMapParser.ReactionListContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#legendaryActions}.
	 * @param ctx the parse tree
	 */
	void enterLegendaryActions(TTRPGMapParser.LegendaryActionsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#legendaryActions}.
	 * @param ctx the parse tree
	 */
	void exitLegendaryActions(TTRPGMapParser.LegendaryActionsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#bonuses}.
	 * @param ctx the parse tree
	 */
	void enterBonuses(TTRPGMapParser.BonusesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#bonuses}.
	 * @param ctx the parse tree
	 */
	void exitBonuses(TTRPGMapParser.BonusesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#bonusList}.
	 * @param ctx the parse tree
	 */
	void enterBonusList(TTRPGMapParser.BonusListContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#bonusList}.
	 * @param ctx the parse tree
	 */
	void exitBonusList(TTRPGMapParser.BonusListContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#bonusEntry}.
	 * @param ctx the parse tree
	 */
	void enterBonusEntry(TTRPGMapParser.BonusEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#bonusEntry}.
	 * @param ctx the parse tree
	 */
	void exitBonusEntry(TTRPGMapParser.BonusEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#bonusType}.
	 * @param ctx the parse tree
	 */
	void enterBonusType(TTRPGMapParser.BonusTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#bonusType}.
	 * @param ctx the parse tree
	 */
	void exitBonusType(TTRPGMapParser.BonusTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#initiative}.
	 * @param ctx the parse tree
	 */
	void enterInitiative(TTRPGMapParser.InitiativeContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#initiative}.
	 * @param ctx the parse tree
	 */
	void exitInitiative(TTRPGMapParser.InitiativeContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entities}.
	 * @param ctx the parse tree
	 */
	void enterEntities(TTRPGMapParser.EntitiesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entities}.
	 * @param ctx the parse tree
	 */
	void exitEntities(TTRPGMapParser.EntitiesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityLine}.
	 * @param ctx the parse tree
	 */
	void enterEntityLine(TTRPGMapParser.EntityLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityLine}.
	 * @param ctx the parse tree
	 */
	void exitEntityLine(TTRPGMapParser.EntityLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityPlacementSimple}.
	 * @param ctx the parse tree
	 */
	void enterEntityPlacementSimple(TTRPGMapParser.EntityPlacementSimpleContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityPlacementSimple}.
	 * @param ctx the parse tree
	 */
	void exitEntityPlacementSimple(TTRPGMapParser.EntityPlacementSimpleContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityPlacementDetailed}.
	 * @param ctx the parse tree
	 */
	void enterEntityPlacementDetailed(TTRPGMapParser.EntityPlacementDetailedContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityPlacementDetailed}.
	 * @param ctx the parse tree
	 */
	void exitEntityPlacementDetailed(TTRPGMapParser.EntityPlacementDetailedContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityId}.
	 * @param ctx the parse tree
	 */
	void enterEntityId(TTRPGMapParser.EntityIdContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityId}.
	 * @param ctx the parse tree
	 */
	void exitEntityId(TTRPGMapParser.EntityIdContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#position}.
	 * @param ctx the parse tree
	 */
	void enterPosition(TTRPGMapParser.PositionContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#position}.
	 * @param ctx the parse tree
	 */
	void exitPosition(TTRPGMapParser.PositionContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityRef}.
	 * @param ctx the parse tree
	 */
	void enterEntityRef(TTRPGMapParser.EntityRefContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityRef}.
	 * @param ctx the parse tree
	 */
	void exitEntityRef(TTRPGMapParser.EntityRefContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityInstanceProps}.
	 * @param ctx the parse tree
	 */
	void enterEntityInstanceProps(TTRPGMapParser.EntityInstancePropsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityInstanceProps}.
	 * @param ctx the parse tree
	 */
	void exitEntityInstanceProps(TTRPGMapParser.EntityInstancePropsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityInstanceProp}.
	 * @param ctx the parse tree
	 */
	void enterEntityInstanceProp(TTRPGMapParser.EntityInstancePropContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityInstanceProp}.
	 * @param ctx the parse tree
	 */
	void exitEntityInstanceProp(TTRPGMapParser.EntityInstancePropContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityStatus}.
	 * @param ctx the parse tree
	 */
	void enterEntityStatus(TTRPGMapParser.EntityStatusContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityStatus}.
	 * @param ctx the parse tree
	 */
	void exitEntityStatus(TTRPGMapParser.EntityStatusContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#attitude}.
	 * @param ctx the parse tree
	 */
	void enterAttitude(TTRPGMapParser.AttitudeContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#attitude}.
	 * @param ctx the parse tree
	 */
	void exitAttitude(TTRPGMapParser.AttitudeContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#encounters}.
	 * @param ctx the parse tree
	 */
	void enterEncounters(TTRPGMapParser.EncountersContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#encounters}.
	 * @param ctx the parse tree
	 */
	void exitEncounters(TTRPGMapParser.EncountersContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#encounterLine}.
	 * @param ctx the parse tree
	 */
	void enterEncounterLine(TTRPGMapParser.EncounterLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#encounterLine}.
	 * @param ctx the parse tree
	 */
	void exitEncounterLine(TTRPGMapParser.EncounterLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#encounterId}.
	 * @param ctx the parse tree
	 */
	void enterEncounterId(TTRPGMapParser.EncounterIdContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#encounterId}.
	 * @param ctx the parse tree
	 */
	void exitEncounterId(TTRPGMapParser.EncounterIdContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#encounterDef}.
	 * @param ctx the parse tree
	 */
	void enterEncounterDef(TTRPGMapParser.EncounterDefContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#encounterDef}.
	 * @param ctx the parse tree
	 */
	void exitEncounterDef(TTRPGMapParser.EncounterDefContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#encounterName}.
	 * @param ctx the parse tree
	 */
	void enterEncounterName(TTRPGMapParser.EncounterNameContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#encounterName}.
	 * @param ctx the parse tree
	 */
	void exitEncounterName(TTRPGMapParser.EncounterNameContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#entityIdList}.
	 * @param ctx the parse tree
	 */
	void enterEntityIdList(TTRPGMapParser.EntityIdListContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#entityIdList}.
	 * @param ctx the parse tree
	 */
	void exitEntityIdList(TTRPGMapParser.EntityIdListContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#encounterProps}.
	 * @param ctx the parse tree
	 */
	void enterEncounterProps(TTRPGMapParser.EncounterPropsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#encounterProps}.
	 * @param ctx the parse tree
	 */
	void exitEncounterProps(TTRPGMapParser.EncounterPropsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#encounterProp}.
	 * @param ctx the parse tree
	 */
	void enterEncounterProp(TTRPGMapParser.EncounterPropContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#encounterProp}.
	 * @param ctx the parse tree
	 */
	void exitEncounterProp(TTRPGMapParser.EncounterPropContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#triggerType}.
	 * @param ctx the parse tree
	 */
	void enterTriggerType(TTRPGMapParser.TriggerTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#triggerType}.
	 * @param ctx the parse tree
	 */
	void exitTriggerType(TTRPGMapParser.TriggerTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#traps}.
	 * @param ctx the parse tree
	 */
	void enterTraps(TTRPGMapParser.TrapsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#traps}.
	 * @param ctx the parse tree
	 */
	void exitTraps(TTRPGMapParser.TrapsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#trapLine}.
	 * @param ctx the parse tree
	 */
	void enterTrapLine(TTRPGMapParser.TrapLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#trapLine}.
	 * @param ctx the parse tree
	 */
	void exitTrapLine(TTRPGMapParser.TrapLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#puzzles}.
	 * @param ctx the parse tree
	 */
	void enterPuzzles(TTRPGMapParser.PuzzlesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#puzzles}.
	 * @param ctx the parse tree
	 */
	void exitPuzzles(TTRPGMapParser.PuzzlesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#puzzleLine}.
	 * @param ctx the parse tree
	 */
	void enterPuzzleLine(TTRPGMapParser.PuzzleLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#puzzleLine}.
	 * @param ctx the parse tree
	 */
	void exitPuzzleLine(TTRPGMapParser.PuzzleLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#loot}.
	 * @param ctx the parse tree
	 */
	void enterLoot(TTRPGMapParser.LootContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#loot}.
	 * @param ctx the parse tree
	 */
	void exitLoot(TTRPGMapParser.LootContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#lootLine}.
	 * @param ctx the parse tree
	 */
	void enterLootLine(TTRPGMapParser.LootLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#lootLine}.
	 * @param ctx the parse tree
	 */
	void exitLootLine(TTRPGMapParser.LootLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#npcs}.
	 * @param ctx the parse tree
	 */
	void enterNpcs(TTRPGMapParser.NpcsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#npcs}.
	 * @param ctx the parse tree
	 */
	void exitNpcs(TTRPGMapParser.NpcsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#npcLine}.
	 * @param ctx the parse tree
	 */
	void enterNpcLine(TTRPGMapParser.NpcLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#npcLine}.
	 * @param ctx the parse tree
	 */
	void exitNpcLine(TTRPGMapParser.NpcLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#obstacles}.
	 * @param ctx the parse tree
	 */
	void enterObstacles(TTRPGMapParser.ObstaclesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#obstacles}.
	 * @param ctx the parse tree
	 */
	void exitObstacles(TTRPGMapParser.ObstaclesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#obstacleLine}.
	 * @param ctx the parse tree
	 */
	void enterObstacleLine(TTRPGMapParser.ObstacleLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#obstacleLine}.
	 * @param ctx the parse tree
	 */
	void exitObstacleLine(TTRPGMapParser.ObstacleLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#rooms}.
	 * @param ctx the parse tree
	 */
	void enterRooms(TTRPGMapParser.RoomsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#rooms}.
	 * @param ctx the parse tree
	 */
	void exitRooms(TTRPGMapParser.RoomsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#roomLine}.
	 * @param ctx the parse tree
	 */
	void enterRoomLine(TTRPGMapParser.RoomLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#roomLine}.
	 * @param ctx the parse tree
	 */
	void exitRoomLine(TTRPGMapParser.RoomLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#passages}.
	 * @param ctx the parse tree
	 */
	void enterPassages(TTRPGMapParser.PassagesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#passages}.
	 * @param ctx the parse tree
	 */
	void exitPassages(TTRPGMapParser.PassagesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#passageLine}.
	 * @param ctx the parse tree
	 */
	void enterPassageLine(TTRPGMapParser.PassageLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#passageLine}.
	 * @param ctx the parse tree
	 */
	void exitPassageLine(TTRPGMapParser.PassageLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#markers}.
	 * @param ctx the parse tree
	 */
	void enterMarkers(TTRPGMapParser.MarkersContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#markers}.
	 * @param ctx the parse tree
	 */
	void exitMarkers(TTRPGMapParser.MarkersContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#terrain}.
	 * @param ctx the parse tree
	 */
	void enterTerrain(TTRPGMapParser.TerrainContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#terrain}.
	 * @param ctx the parse tree
	 */
	void exitTerrain(TTRPGMapParser.TerrainContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#terrainLine}.
	 * @param ctx the parse tree
	 */
	void enterTerrainLine(TTRPGMapParser.TerrainLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#terrainLine}.
	 * @param ctx the parse tree
	 */
	void exitTerrainLine(TTRPGMapParser.TerrainLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#terrainDef}.
	 * @param ctx the parse tree
	 */
	void enterTerrainDef(TTRPGMapParser.TerrainDefContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#terrainDef}.
	 * @param ctx the parse tree
	 */
	void exitTerrainDef(TTRPGMapParser.TerrainDefContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#symbol}.
	 * @param ctx the parse tree
	 */
	void enterSymbol(TTRPGMapParser.SymbolContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#symbol}.
	 * @param ctx the parse tree
	 */
	void exitSymbol(TTRPGMapParser.SymbolContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#name}.
	 * @param ctx the parse tree
	 */
	void enterName(TTRPGMapParser.NameContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#name}.
	 * @param ctx the parse tree
	 */
	void exitName(TTRPGMapParser.NameContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#walkable}.
	 * @param ctx the parse tree
	 */
	void enterWalkable(TTRPGMapParser.WalkableContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#walkable}.
	 * @param ctx the parse tree
	 */
	void exitWalkable(TTRPGMapParser.WalkableContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#transparent}.
	 * @param ctx the parse tree
	 */
	void enterTransparent(TTRPGMapParser.TransparentContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#transparent}.
	 * @param ctx the parse tree
	 */
	void exitTransparent(TTRPGMapParser.TransparentContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#terrainProps}.
	 * @param ctx the parse tree
	 */
	void enterTerrainProps(TTRPGMapParser.TerrainPropsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#terrainProps}.
	 * @param ctx the parse tree
	 */
	void exitTerrainProps(TTRPGMapParser.TerrainPropsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#terrainProp}.
	 * @param ctx the parse tree
	 */
	void enterTerrainProp(TTRPGMapParser.TerrainPropContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#terrainProp}.
	 * @param ctx the parse tree
	 */
	void exitTerrainProp(TTRPGMapParser.TerrainPropContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#terrainMap}.
	 * @param ctx the parse tree
	 */
	void enterTerrainMap(TTRPGMapParser.TerrainMapContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#terrainMap}.
	 * @param ctx the parse tree
	 */
	void exitTerrainMap(TTRPGMapParser.TerrainMapContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#terrainMapLine}.
	 * @param ctx the parse tree
	 */
	void enterTerrainMapLine(TTRPGMapParser.TerrainMapLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#terrainMapLine}.
	 * @param ctx the parse tree
	 */
	void exitTerrainMapLine(TTRPGMapParser.TerrainMapLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#biome}.
	 * @param ctx the parse tree
	 */
	void enterBiome(TTRPGMapParser.BiomeContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#biome}.
	 * @param ctx the parse tree
	 */
	void exitBiome(TTRPGMapParser.BiomeContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#biomeLine}.
	 * @param ctx the parse tree
	 */
	void enterBiomeLine(TTRPGMapParser.BiomeLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#biomeLine}.
	 * @param ctx the parse tree
	 */
	void exitBiomeLine(TTRPGMapParser.BiomeLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#biomeType}.
	 * @param ctx the parse tree
	 */
	void enterBiomeType(TTRPGMapParser.BiomeTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#biomeType}.
	 * @param ctx the parse tree
	 */
	void exitBiomeType(TTRPGMapParser.BiomeTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#biomeProps}.
	 * @param ctx the parse tree
	 */
	void enterBiomeProps(TTRPGMapParser.BiomePropsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#biomeProps}.
	 * @param ctx the parse tree
	 */
	void exitBiomeProps(TTRPGMapParser.BiomePropsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#biomeProp}.
	 * @param ctx the parse tree
	 */
	void enterBiomeProp(TTRPGMapParser.BiomePropContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#biomeProp}.
	 * @param ctx the parse tree
	 */
	void exitBiomeProp(TTRPGMapParser.BiomePropContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#roomTemplate}.
	 * @param ctx the parse tree
	 */
	void enterRoomTemplate(TTRPGMapParser.RoomTemplateContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#roomTemplate}.
	 * @param ctx the parse tree
	 */
	void exitRoomTemplate(TTRPGMapParser.RoomTemplateContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#roomTemplateLine}.
	 * @param ctx the parse tree
	 */
	void enterRoomTemplateLine(TTRPGMapParser.RoomTemplateLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#roomTemplateLine}.
	 * @param ctx the parse tree
	 */
	void exitRoomTemplateLine(TTRPGMapParser.RoomTemplateLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#templateName}.
	 * @param ctx the parse tree
	 */
	void enterTemplateName(TTRPGMapParser.TemplateNameContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#templateName}.
	 * @param ctx the parse tree
	 */
	void exitTemplateName(TTRPGMapParser.TemplateNameContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#templateProps}.
	 * @param ctx the parse tree
	 */
	void enterTemplateProps(TTRPGMapParser.TemplatePropsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#templateProps}.
	 * @param ctx the parse tree
	 */
	void exitTemplateProps(TTRPGMapParser.TemplatePropsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#templateProp}.
	 * @param ctx the parse tree
	 */
	void enterTemplateProp(TTRPGMapParser.TemplatePropContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#templateProp}.
	 * @param ctx the parse tree
	 */
	void exitTemplateProp(TTRPGMapParser.TemplatePropContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#resourceNodes}.
	 * @param ctx the parse tree
	 */
	void enterResourceNodes(TTRPGMapParser.ResourceNodesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#resourceNodes}.
	 * @param ctx the parse tree
	 */
	void exitResourceNodes(TTRPGMapParser.ResourceNodesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#resourceLine}.
	 * @param ctx the parse tree
	 */
	void enterResourceLine(TTRPGMapParser.ResourceLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#resourceLine}.
	 * @param ctx the parse tree
	 */
	void exitResourceLine(TTRPGMapParser.ResourceLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#magicalFeatures}.
	 * @param ctx the parse tree
	 */
	void enterMagicalFeatures(TTRPGMapParser.MagicalFeaturesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#magicalFeatures}.
	 * @param ctx the parse tree
	 */
	void exitMagicalFeatures(TTRPGMapParser.MagicalFeaturesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#magicalFeatureLine}.
	 * @param ctx the parse tree
	 */
	void enterMagicalFeatureLine(TTRPGMapParser.MagicalFeatureLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#magicalFeatureLine}.
	 * @param ctx the parse tree
	 */
	void exitMagicalFeatureLine(TTRPGMapParser.MagicalFeatureLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#naturalFeatures}.
	 * @param ctx the parse tree
	 */
	void enterNaturalFeatures(TTRPGMapParser.NaturalFeaturesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#naturalFeatures}.
	 * @param ctx the parse tree
	 */
	void exitNaturalFeatures(TTRPGMapParser.NaturalFeaturesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#naturalFeatureLine}.
	 * @param ctx the parse tree
	 */
	void enterNaturalFeatureLine(TTRPGMapParser.NaturalFeatureLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#naturalFeatureLine}.
	 * @param ctx the parse tree
	 */
	void exitNaturalFeatureLine(TTRPGMapParser.NaturalFeatureLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#metaStatus}.
	 * @param ctx the parse tree
	 */
	void enterMetaStatus(TTRPGMapParser.MetaStatusContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#metaStatus}.
	 * @param ctx the parse tree
	 */
	void exitMetaStatus(TTRPGMapParser.MetaStatusContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#metaStatusLine}.
	 * @param ctx the parse tree
	 */
	void enterMetaStatusLine(TTRPGMapParser.MetaStatusLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#metaStatusLine}.
	 * @param ctx the parse tree
	 */
	void exitMetaStatusLine(TTRPGMapParser.MetaStatusLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#quests}.
	 * @param ctx the parse tree
	 */
	void enterQuests(TTRPGMapParser.QuestsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#quests}.
	 * @param ctx the parse tree
	 */
	void exitQuests(TTRPGMapParser.QuestsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#questLine}.
	 * @param ctx the parse tree
	 */
	void enterQuestLine(TTRPGMapParser.QuestLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#questLine}.
	 * @param ctx the parse tree
	 */
	void exitQuestLine(TTRPGMapParser.QuestLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#questObjectives}.
	 * @param ctx the parse tree
	 */
	void enterQuestObjectives(TTRPGMapParser.QuestObjectivesContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#questObjectives}.
	 * @param ctx the parse tree
	 */
	void exitQuestObjectives(TTRPGMapParser.QuestObjectivesContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#questObjectiveLine}.
	 * @param ctx the parse tree
	 */
	void enterQuestObjectiveLine(TTRPGMapParser.QuestObjectiveLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#questObjectiveLine}.
	 * @param ctx the parse tree
	 */
	void exitQuestObjectiveLine(TTRPGMapParser.QuestObjectiveLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#story}.
	 * @param ctx the parse tree
	 */
	void enterStory(TTRPGMapParser.StoryContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#story}.
	 * @param ctx the parse tree
	 */
	void exitStory(TTRPGMapParser.StoryContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#storyLine}.
	 * @param ctx the parse tree
	 */
	void enterStoryLine(TTRPGMapParser.StoryLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#storyLine}.
	 * @param ctx the parse tree
	 */
	void exitStoryLine(TTRPGMapParser.StoryLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#storyElements}.
	 * @param ctx the parse tree
	 */
	void enterStoryElements(TTRPGMapParser.StoryElementsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#storyElements}.
	 * @param ctx the parse tree
	 */
	void exitStoryElements(TTRPGMapParser.StoryElementsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#storyElementLine}.
	 * @param ctx the parse tree
	 */
	void enterStoryElementLine(TTRPGMapParser.StoryElementLineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#storyElementLine}.
	 * @param ctx the parse tree
	 */
	void exitStoryElementLine(TTRPGMapParser.StoryElementLineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#legends}.
	 * @param ctx the parse tree
	 */
	void enterLegends(TTRPGMapParser.LegendsContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#legends}.
	 * @param ctx the parse tree
	 */
	void exitLegends(TTRPGMapParser.LegendsContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#line}.
	 * @param ctx the parse tree
	 */
	void enterLine(TTRPGMapParser.LineContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#line}.
	 * @param ctx the parse tree
	 */
	void exitLine(TTRPGMapParser.LineContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#propName}.
	 * @param ctx the parse tree
	 */
	void enterPropName(TTRPGMapParser.PropNameContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#propName}.
	 * @param ctx the parse tree
	 */
	void exitPropName(TTRPGMapParser.PropNameContext ctx);
	/**
	 * Enter a parse tree produced by {@link TTRPGMapParser#propValue}.
	 * @param ctx the parse tree
	 */
	void enterPropValue(TTRPGMapParser.PropValueContext ctx);
	/**
	 * Exit a parse tree produced by {@link TTRPGMapParser#propValue}.
	 * @param ctx the parse tree
	 */
	void exitPropValue(TTRPGMapParser.PropValueContext ctx);
}