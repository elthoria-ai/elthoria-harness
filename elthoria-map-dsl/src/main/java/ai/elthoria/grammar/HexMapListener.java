// Generated from HexMap.g4 by ANTLR 4.13.1
package ai.elthoria.grammar;
import org.antlr.v4.runtime.tree.ParseTreeListener;

/**
 * This interface defines a complete listener for a parse tree produced by
 * {@link HexMapParser}.
 */
public interface HexMapListener extends ParseTreeListener {
	/**
	 * Enter a parse tree produced by {@link HexMapParser#hexCampaignMap}.
	 * @param ctx the parse tree
	 */
	void enterHexCampaignMap(HexMapParser.HexCampaignMapContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#hexCampaignMap}.
	 * @param ctx the parse tree
	 */
	void exitHexCampaignMap(HexMapParser.HexCampaignMapContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#header}.
	 * @param ctx the parse tree
	 */
	void enterHeader(HexMapParser.HeaderContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#header}.
	 * @param ctx the parse tree
	 */
	void exitHeader(HexMapParser.HeaderContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#headerField}.
	 * @param ctx the parse tree
	 */
	void enterHeaderField(HexMapParser.HeaderFieldContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#headerField}.
	 * @param ctx the parse tree
	 */
	void exitHeaderField(HexMapParser.HeaderFieldContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#titleField}.
	 * @param ctx the parse tree
	 */
	void enterTitleField(HexMapParser.TitleFieldContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#titleField}.
	 * @param ctx the parse tree
	 */
	void exitTitleField(HexMapParser.TitleFieldContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#createdField}.
	 * @param ctx the parse tree
	 */
	void enterCreatedField(HexMapParser.CreatedFieldContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#createdField}.
	 * @param ctx the parse tree
	 */
	void exitCreatedField(HexMapParser.CreatedFieldContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#campaignField}.
	 * @param ctx the parse tree
	 */
	void enterCampaignField(HexMapParser.CampaignFieldContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#campaignField}.
	 * @param ctx the parse tree
	 */
	void exitCampaignField(HexMapParser.CampaignFieldContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#scaleField}.
	 * @param ctx the parse tree
	 */
	void enterScaleField(HexMapParser.ScaleFieldContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#scaleField}.
	 * @param ctx the parse tree
	 */
	void exitScaleField(HexMapParser.ScaleFieldContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#seasonField}.
	 * @param ctx the parse tree
	 */
	void enterSeasonField(HexMapParser.SeasonFieldContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#seasonField}.
	 * @param ctx the parse tree
	 */
	void exitSeasonField(HexMapParser.SeasonFieldContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#dateField}.
	 * @param ctx the parse tree
	 */
	void enterDateField(HexMapParser.DateFieldContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#dateField}.
	 * @param ctx the parse tree
	 */
	void exitDateField(HexMapParser.DateFieldContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#mapDefinition}.
	 * @param ctx the parse tree
	 */
	void enterMapDefinition(HexMapParser.MapDefinitionContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#mapDefinition}.
	 * @param ctx the parse tree
	 */
	void exitMapDefinition(HexMapParser.MapDefinitionContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#coordinateSystemDef}.
	 * @param ctx the parse tree
	 */
	void enterCoordinateSystemDef(HexMapParser.CoordinateSystemDefContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#coordinateSystemDef}.
	 * @param ctx the parse tree
	 */
	void exitCoordinateSystemDef(HexMapParser.CoordinateSystemDefContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#coordinateType}.
	 * @param ctx the parse tree
	 */
	void enterCoordinateType(HexMapParser.CoordinateTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#coordinateType}.
	 * @param ctx the parse tree
	 */
	void exitCoordinateType(HexMapParser.CoordinateTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#widthDef}.
	 * @param ctx the parse tree
	 */
	void enterWidthDef(HexMapParser.WidthDefContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#widthDef}.
	 * @param ctx the parse tree
	 */
	void exitWidthDef(HexMapParser.WidthDefContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#heightDef}.
	 * @param ctx the parse tree
	 */
	void enterHeightDef(HexMapParser.HeightDefContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#heightDef}.
	 * @param ctx the parse tree
	 */
	void exitHeightDef(HexMapParser.HeightDefContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#hexGrid}.
	 * @param ctx the parse tree
	 */
	void enterHexGrid(HexMapParser.HexGridContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#hexGrid}.
	 * @param ctx the parse tree
	 */
	void exitHexGrid(HexMapParser.HexGridContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#hexRow}.
	 * @param ctx the parse tree
	 */
	void enterHexRow(HexMapParser.HexRowContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#hexRow}.
	 * @param ctx the parse tree
	 */
	void exitHexRow(HexMapParser.HexRowContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#hexCell}.
	 * @param ctx the parse tree
	 */
	void enterHexCell(HexMapParser.HexCellContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#hexCell}.
	 * @param ctx the parse tree
	 */
	void exitHexCell(HexMapParser.HexCellContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#terrainCode}.
	 * @param ctx the parse tree
	 */
	void enterTerrainCode(HexMapParser.TerrainCodeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#terrainCode}.
	 * @param ctx the parse tree
	 */
	void exitTerrainCode(HexMapParser.TerrainCodeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#pointsOfInterest}.
	 * @param ctx the parse tree
	 */
	void enterPointsOfInterest(HexMapParser.PointsOfInterestContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#pointsOfInterest}.
	 * @param ctx the parse tree
	 */
	void exitPointsOfInterest(HexMapParser.PointsOfInterestContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#poiEntry}.
	 * @param ctx the parse tree
	 */
	void enterPoiEntry(HexMapParser.PoiEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#poiEntry}.
	 * @param ctx the parse tree
	 */
	void exitPoiEntry(HexMapParser.PoiEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#poiAttributes}.
	 * @param ctx the parse tree
	 */
	void enterPoiAttributes(HexMapParser.PoiAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#poiAttributes}.
	 * @param ctx the parse tree
	 */
	void exitPoiAttributes(HexMapParser.PoiAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#poiAttribute}.
	 * @param ctx the parse tree
	 */
	void enterPoiAttribute(HexMapParser.PoiAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#poiAttribute}.
	 * @param ctx the parse tree
	 */
	void exitPoiAttribute(HexMapParser.PoiAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#poiTypeAttr}.
	 * @param ctx the parse tree
	 */
	void enterPoiTypeAttr(HexMapParser.PoiTypeAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#poiTypeAttr}.
	 * @param ctx the parse tree
	 */
	void exitPoiTypeAttr(HexMapParser.PoiTypeAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#poiType}.
	 * @param ctx the parse tree
	 */
	void enterPoiType(HexMapParser.PoiTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#poiType}.
	 * @param ctx the parse tree
	 */
	void exitPoiType(HexMapParser.PoiTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#poiCategoryAttr}.
	 * @param ctx the parse tree
	 */
	void enterPoiCategoryAttr(HexMapParser.PoiCategoryAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#poiCategoryAttr}.
	 * @param ctx the parse tree
	 */
	void exitPoiCategoryAttr(HexMapParser.PoiCategoryAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#poiCategory}.
	 * @param ctx the parse tree
	 */
	void enterPoiCategory(HexMapParser.PoiCategoryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#poiCategory}.
	 * @param ctx the parse tree
	 */
	void exitPoiCategory(HexMapParser.PoiCategoryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#visibilityDistanceAttr}.
	 * @param ctx the parse tree
	 */
	void enterVisibilityDistanceAttr(HexMapParser.VisibilityDistanceAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#visibilityDistanceAttr}.
	 * @param ctx the parse tree
	 */
	void exitVisibilityDistanceAttr(HexMapParser.VisibilityDistanceAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#interactableAttr}.
	 * @param ctx the parse tree
	 */
	void enterInteractableAttr(HexMapParser.InteractableAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#interactableAttr}.
	 * @param ctx the parse tree
	 */
	void exitInteractableAttr(HexMapParser.InteractableAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#dangerRatingAttr}.
	 * @param ctx the parse tree
	 */
	void enterDangerRatingAttr(HexMapParser.DangerRatingAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#dangerRatingAttr}.
	 * @param ctx the parse tree
	 */
	void exitDangerRatingAttr(HexMapParser.DangerRatingAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#discoveryDCAttr}.
	 * @param ctx the parse tree
	 */
	void enterDiscoveryDCAttr(HexMapParser.DiscoveryDCAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#discoveryDCAttr}.
	 * @param ctx the parse tree
	 */
	void exitDiscoveryDCAttr(HexMapParser.DiscoveryDCAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#lootTableAttr}.
	 * @param ctx the parse tree
	 */
	void enterLootTableAttr(HexMapParser.LootTableAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#lootTableAttr}.
	 * @param ctx the parse tree
	 */
	void exitLootTableAttr(HexMapParser.LootTableAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#inhabitantsAttr}.
	 * @param ctx the parse tree
	 */
	void enterInhabitantsAttr(HexMapParser.InhabitantsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#inhabitantsAttr}.
	 * @param ctx the parse tree
	 */
	void exitInhabitantsAttr(HexMapParser.InhabitantsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#sizeScaleAttr}.
	 * @param ctx the parse tree
	 */
	void enterSizeScaleAttr(HexMapParser.SizeScaleAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#sizeScaleAttr}.
	 * @param ctx the parse tree
	 */
	void exitSizeScaleAttr(HexMapParser.SizeScaleAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#sizeScale}.
	 * @param ctx the parse tree
	 */
	void enterSizeScale(HexMapParser.SizeScaleContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#sizeScale}.
	 * @param ctx the parse tree
	 */
	void exitSizeScale(HexMapParser.SizeScaleContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#notableFeatureAttr}.
	 * @param ctx the parse tree
	 */
	void enterNotableFeatureAttr(HexMapParser.NotableFeatureAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#notableFeatureAttr}.
	 * @param ctx the parse tree
	 */
	void exitNotableFeatureAttr(HexMapParser.NotableFeatureAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#questHooksAttr}.
	 * @param ctx the parse tree
	 */
	void enterQuestHooksAttr(HexMapParser.QuestHooksAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#questHooksAttr}.
	 * @param ctx the parse tree
	 */
	void exitQuestHooksAttr(HexMapParser.QuestHooksAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#secretsAttr}.
	 * @param ctx the parse tree
	 */
	void enterSecretsAttr(HexMapParser.SecretsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#secretsAttr}.
	 * @param ctx the parse tree
	 */
	void exitSecretsAttr(HexMapParser.SecretsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#locations}.
	 * @param ctx the parse tree
	 */
	void enterLocations(HexMapParser.LocationsContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#locations}.
	 * @param ctx the parse tree
	 */
	void exitLocations(HexMapParser.LocationsContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#locationEntry}.
	 * @param ctx the parse tree
	 */
	void enterLocationEntry(HexMapParser.LocationEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#locationEntry}.
	 * @param ctx the parse tree
	 */
	void exitLocationEntry(HexMapParser.LocationEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#locationAttributes}.
	 * @param ctx the parse tree
	 */
	void enterLocationAttributes(HexMapParser.LocationAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#locationAttributes}.
	 * @param ctx the parse tree
	 */
	void exitLocationAttributes(HexMapParser.LocationAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#locationAttribute}.
	 * @param ctx the parse tree
	 */
	void enterLocationAttribute(HexMapParser.LocationAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#locationAttribute}.
	 * @param ctx the parse tree
	 */
	void exitLocationAttribute(HexMapParser.LocationAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#nameAttr}.
	 * @param ctx the parse tree
	 */
	void enterNameAttr(HexMapParser.NameAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#nameAttr}.
	 * @param ctx the parse tree
	 */
	void exitNameAttr(HexMapParser.NameAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#descriptionAttr}.
	 * @param ctx the parse tree
	 */
	void enterDescriptionAttr(HexMapParser.DescriptionAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#descriptionAttr}.
	 * @param ctx the parse tree
	 */
	void exitDescriptionAttr(HexMapParser.DescriptionAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#populationAttr}.
	 * @param ctx the parse tree
	 */
	void enterPopulationAttr(HexMapParser.PopulationAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#populationAttr}.
	 * @param ctx the parse tree
	 */
	void exitPopulationAttr(HexMapParser.PopulationAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#notableNPCsAttr}.
	 * @param ctx the parse tree
	 */
	void enterNotableNPCsAttr(HexMapParser.NotableNPCsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#notableNPCsAttr}.
	 * @param ctx the parse tree
	 */
	void exitNotableNPCsAttr(HexMapParser.NotableNPCsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#questsAttr}.
	 * @param ctx the parse tree
	 */
	void enterQuestsAttr(HexMapParser.QuestsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#questsAttr}.
	 * @param ctx the parse tree
	 */
	void exitQuestsAttr(HexMapParser.QuestsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#servicesAttr}.
	 * @param ctx the parse tree
	 */
	void enterServicesAttr(HexMapParser.ServicesAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#servicesAttr}.
	 * @param ctx the parse tree
	 */
	void exitServicesAttr(HexMapParser.ServicesAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#dangerLevelAttr}.
	 * @param ctx the parse tree
	 */
	void enterDangerLevelAttr(HexMapParser.DangerLevelAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#dangerLevelAttr}.
	 * @param ctx the parse tree
	 */
	void exitDangerLevelAttr(HexMapParser.DangerLevelAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#factionControlAttr}.
	 * @param ctx the parse tree
	 */
	void enterFactionControlAttr(HexMapParser.FactionControlAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#factionControlAttr}.
	 * @param ctx the parse tree
	 */
	void exitFactionControlAttr(HexMapParser.FactionControlAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#accessibilityAttr}.
	 * @param ctx the parse tree
	 */
	void enterAccessibilityAttr(HexMapParser.AccessibilityAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#accessibilityAttr}.
	 * @param ctx the parse tree
	 */
	void exitAccessibilityAttr(HexMapParser.AccessibilityAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#resourcesAttr}.
	 * @param ctx the parse tree
	 */
	void enterResourcesAttr(HexMapParser.ResourcesAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#resourcesAttr}.
	 * @param ctx the parse tree
	 */
	void exitResourcesAttr(HexMapParser.ResourcesAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#magicalPropertiesAttr}.
	 * @param ctx the parse tree
	 */
	void enterMagicalPropertiesAttr(HexMapParser.MagicalPropertiesAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#magicalPropertiesAttr}.
	 * @param ctx the parse tree
	 */
	void exitMagicalPropertiesAttr(HexMapParser.MagicalPropertiesAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#historyAttr}.
	 * @param ctx the parse tree
	 */
	void enterHistoryAttr(HexMapParser.HistoryAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#historyAttr}.
	 * @param ctx the parse tree
	 */
	void exitHistoryAttr(HexMapParser.HistoryAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#rumorAttr}.
	 * @param ctx the parse tree
	 */
	void enterRumorAttr(HexMapParser.RumorAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#rumorAttr}.
	 * @param ctx the parse tree
	 */
	void exitRumorAttr(HexMapParser.RumorAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#blockers}.
	 * @param ctx the parse tree
	 */
	void enterBlockers(HexMapParser.BlockersContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#blockers}.
	 * @param ctx the parse tree
	 */
	void exitBlockers(HexMapParser.BlockersContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#blockerEntry}.
	 * @param ctx the parse tree
	 */
	void enterBlockerEntry(HexMapParser.BlockerEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#blockerEntry}.
	 * @param ctx the parse tree
	 */
	void exitBlockerEntry(HexMapParser.BlockerEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#blockerAttributes}.
	 * @param ctx the parse tree
	 */
	void enterBlockerAttributes(HexMapParser.BlockerAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#blockerAttributes}.
	 * @param ctx the parse tree
	 */
	void exitBlockerAttributes(HexMapParser.BlockerAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#blockerAttribute}.
	 * @param ctx the parse tree
	 */
	void enterBlockerAttribute(HexMapParser.BlockerAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#blockerAttribute}.
	 * @param ctx the parse tree
	 */
	void exitBlockerAttribute(HexMapParser.BlockerAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#blockerTypeAttr}.
	 * @param ctx the parse tree
	 */
	void enterBlockerTypeAttr(HexMapParser.BlockerTypeAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#blockerTypeAttr}.
	 * @param ctx the parse tree
	 */
	void exitBlockerTypeAttr(HexMapParser.BlockerTypeAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#blockerType}.
	 * @param ctx the parse tree
	 */
	void enterBlockerType(HexMapParser.BlockerTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#blockerType}.
	 * @param ctx the parse tree
	 */
	void exitBlockerType(HexMapParser.BlockerTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#directionsAttr}.
	 * @param ctx the parse tree
	 */
	void enterDirectionsAttr(HexMapParser.DirectionsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#directionsAttr}.
	 * @param ctx the parse tree
	 */
	void exitDirectionsAttr(HexMapParser.DirectionsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#direction}.
	 * @param ctx the parse tree
	 */
	void enterDirection(HexMapParser.DirectionContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#direction}.
	 * @param ctx the parse tree
	 */
	void exitDirection(HexMapParser.DirectionContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#passConditionsAttr}.
	 * @param ctx the parse tree
	 */
	void enterPassConditionsAttr(HexMapParser.PassConditionsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#passConditionsAttr}.
	 * @param ctx the parse tree
	 */
	void exitPassConditionsAttr(HexMapParser.PassConditionsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#passCondition}.
	 * @param ctx the parse tree
	 */
	void enterPassCondition(HexMapParser.PassConditionContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#passCondition}.
	 * @param ctx the parse tree
	 */
	void exitPassCondition(HexMapParser.PassConditionContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#severityAttr}.
	 * @param ctx the parse tree
	 */
	void enterSeverityAttr(HexMapParser.SeverityAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#severityAttr}.
	 * @param ctx the parse tree
	 */
	void exitSeverityAttr(HexMapParser.SeverityAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#severityLevel}.
	 * @param ctx the parse tree
	 */
	void enterSeverityLevel(HexMapParser.SeverityLevelContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#severityLevel}.
	 * @param ctx the parse tree
	 */
	void exitSeverityLevel(HexMapParser.SeverityLevelContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#bypassMethodsAttr}.
	 * @param ctx the parse tree
	 */
	void enterBypassMethodsAttr(HexMapParser.BypassMethodsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#bypassMethodsAttr}.
	 * @param ctx the parse tree
	 */
	void exitBypassMethodsAttr(HexMapParser.BypassMethodsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#connections}.
	 * @param ctx the parse tree
	 */
	void enterConnections(HexMapParser.ConnectionsContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#connections}.
	 * @param ctx the parse tree
	 */
	void exitConnections(HexMapParser.ConnectionsContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#connectionEntry}.
	 * @param ctx the parse tree
	 */
	void enterConnectionEntry(HexMapParser.ConnectionEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#connectionEntry}.
	 * @param ctx the parse tree
	 */
	void exitConnectionEntry(HexMapParser.ConnectionEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#connectionAttributes}.
	 * @param ctx the parse tree
	 */
	void enterConnectionAttributes(HexMapParser.ConnectionAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#connectionAttributes}.
	 * @param ctx the parse tree
	 */
	void exitConnectionAttributes(HexMapParser.ConnectionAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#fromAttr}.
	 * @param ctx the parse tree
	 */
	void enterFromAttr(HexMapParser.FromAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#fromAttr}.
	 * @param ctx the parse tree
	 */
	void exitFromAttr(HexMapParser.FromAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#toAttr}.
	 * @param ctx the parse tree
	 */
	void enterToAttr(HexMapParser.ToAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#toAttr}.
	 * @param ctx the parse tree
	 */
	void exitToAttr(HexMapParser.ToAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#connectionAttribute}.
	 * @param ctx the parse tree
	 */
	void enterConnectionAttribute(HexMapParser.ConnectionAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#connectionAttribute}.
	 * @param ctx the parse tree
	 */
	void exitConnectionAttribute(HexMapParser.ConnectionAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#travelTimeAttr}.
	 * @param ctx the parse tree
	 */
	void enterTravelTimeAttr(HexMapParser.TravelTimeAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#travelTimeAttr}.
	 * @param ctx the parse tree
	 */
	void exitTravelTimeAttr(HexMapParser.TravelTimeAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#difficultyAttr}.
	 * @param ctx the parse tree
	 */
	void enterDifficultyAttr(HexMapParser.DifficultyAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#difficultyAttr}.
	 * @param ctx the parse tree
	 */
	void exitDifficultyAttr(HexMapParser.DifficultyAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#conditionAttr}.
	 * @param ctx the parse tree
	 */
	void enterConditionAttr(HexMapParser.ConditionAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#conditionAttr}.
	 * @param ctx the parse tree
	 */
	void exitConditionAttr(HexMapParser.ConditionAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#encounterRateAttr}.
	 * @param ctx the parse tree
	 */
	void enterEncounterRateAttr(HexMapParser.EncounterRateAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#encounterRateAttr}.
	 * @param ctx the parse tree
	 */
	void exitEncounterRateAttr(HexMapParser.EncounterRateAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#events}.
	 * @param ctx the parse tree
	 */
	void enterEvents(HexMapParser.EventsContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#events}.
	 * @param ctx the parse tree
	 */
	void exitEvents(HexMapParser.EventsContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#eventEntry}.
	 * @param ctx the parse tree
	 */
	void enterEventEntry(HexMapParser.EventEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#eventEntry}.
	 * @param ctx the parse tree
	 */
	void exitEventEntry(HexMapParser.EventEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#eventAttributes}.
	 * @param ctx the parse tree
	 */
	void enterEventAttributes(HexMapParser.EventAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#eventAttributes}.
	 * @param ctx the parse tree
	 */
	void exitEventAttributes(HexMapParser.EventAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#eventAttribute}.
	 * @param ctx the parse tree
	 */
	void enterEventAttribute(HexMapParser.EventAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#eventAttribute}.
	 * @param ctx the parse tree
	 */
	void exitEventAttribute(HexMapParser.EventAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#eventTypeAttr}.
	 * @param ctx the parse tree
	 */
	void enterEventTypeAttr(HexMapParser.EventTypeAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#eventTypeAttr}.
	 * @param ctx the parse tree
	 */
	void exitEventTypeAttr(HexMapParser.EventTypeAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#eventType}.
	 * @param ctx the parse tree
	 */
	void enterEventType(HexMapParser.EventTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#eventType}.
	 * @param ctx the parse tree
	 */
	void exitEventType(HexMapParser.EventTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#triggerAttr}.
	 * @param ctx the parse tree
	 */
	void enterTriggerAttr(HexMapParser.TriggerAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#triggerAttr}.
	 * @param ctx the parse tree
	 */
	void exitTriggerAttr(HexMapParser.TriggerAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#triggerType}.
	 * @param ctx the parse tree
	 */
	void enterTriggerType(HexMapParser.TriggerTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#triggerType}.
	 * @param ctx the parse tree
	 */
	void exitTriggerType(HexMapParser.TriggerTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#scheduledTimeAttr}.
	 * @param ctx the parse tree
	 */
	void enterScheduledTimeAttr(HexMapParser.ScheduledTimeAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#scheduledTimeAttr}.
	 * @param ctx the parse tree
	 */
	void exitScheduledTimeAttr(HexMapParser.ScheduledTimeAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#durationAttr}.
	 * @param ctx the parse tree
	 */
	void enterDurationAttr(HexMapParser.DurationAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#durationAttr}.
	 * @param ctx the parse tree
	 */
	void exitDurationAttr(HexMapParser.DurationAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#frequencyAttr}.
	 * @param ctx the parse tree
	 */
	void enterFrequencyAttr(HexMapParser.FrequencyAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#frequencyAttr}.
	 * @param ctx the parse tree
	 */
	void exitFrequencyAttr(HexMapParser.FrequencyAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#conditionsAttr}.
	 * @param ctx the parse tree
	 */
	void enterConditionsAttr(HexMapParser.ConditionsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#conditionsAttr}.
	 * @param ctx the parse tree
	 */
	void exitConditionsAttr(HexMapParser.ConditionsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#effectsAttr}.
	 * @param ctx the parse tree
	 */
	void enterEffectsAttr(HexMapParser.EffectsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#effectsAttr}.
	 * @param ctx the parse tree
	 */
	void exitEffectsAttr(HexMapParser.EffectsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#outcomeAttr}.
	 * @param ctx the parse tree
	 */
	void enterOutcomeAttr(HexMapParser.OutcomeAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#outcomeAttr}.
	 * @param ctx the parse tree
	 */
	void exitOutcomeAttr(HexMapParser.OutcomeAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#repeatingAttr}.
	 * @param ctx the parse tree
	 */
	void enterRepeatingAttr(HexMapParser.RepeatingAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#repeatingAttr}.
	 * @param ctx the parse tree
	 */
	void exitRepeatingAttr(HexMapParser.RepeatingAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#questRelatedAttr}.
	 * @param ctx the parse tree
	 */
	void enterQuestRelatedAttr(HexMapParser.QuestRelatedAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#questRelatedAttr}.
	 * @param ctx the parse tree
	 */
	void exitQuestRelatedAttr(HexMapParser.QuestRelatedAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#participantsAttr}.
	 * @param ctx the parse tree
	 */
	void enterParticipantsAttr(HexMapParser.ParticipantsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#participantsAttr}.
	 * @param ctx the parse tree
	 */
	void exitParticipantsAttr(HexMapParser.ParticipantsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#weather}.
	 * @param ctx the parse tree
	 */
	void enterWeather(HexMapParser.WeatherContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#weather}.
	 * @param ctx the parse tree
	 */
	void exitWeather(HexMapParser.WeatherContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#weatherEntry}.
	 * @param ctx the parse tree
	 */
	void enterWeatherEntry(HexMapParser.WeatherEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#weatherEntry}.
	 * @param ctx the parse tree
	 */
	void exitWeatherEntry(HexMapParser.WeatherEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#weatherAttributes}.
	 * @param ctx the parse tree
	 */
	void enterWeatherAttributes(HexMapParser.WeatherAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#weatherAttributes}.
	 * @param ctx the parse tree
	 */
	void exitWeatherAttributes(HexMapParser.WeatherAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#weatherAttribute}.
	 * @param ctx the parse tree
	 */
	void enterWeatherAttribute(HexMapParser.WeatherAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#weatherAttribute}.
	 * @param ctx the parse tree
	 */
	void exitWeatherAttribute(HexMapParser.WeatherAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#weatherTypeAttr}.
	 * @param ctx the parse tree
	 */
	void enterWeatherTypeAttr(HexMapParser.WeatherTypeAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#weatherTypeAttr}.
	 * @param ctx the parse tree
	 */
	void exitWeatherTypeAttr(HexMapParser.WeatherTypeAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#weatherType}.
	 * @param ctx the parse tree
	 */
	void enterWeatherType(HexMapParser.WeatherTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#weatherType}.
	 * @param ctx the parse tree
	 */
	void exitWeatherType(HexMapParser.WeatherTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#seasonAttr}.
	 * @param ctx the parse tree
	 */
	void enterSeasonAttr(HexMapParser.SeasonAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#seasonAttr}.
	 * @param ctx the parse tree
	 */
	void exitSeasonAttr(HexMapParser.SeasonAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#season}.
	 * @param ctx the parse tree
	 */
	void enterSeason(HexMapParser.SeasonContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#season}.
	 * @param ctx the parse tree
	 */
	void exitSeason(HexMapParser.SeasonContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#intensityAttr}.
	 * @param ctx the parse tree
	 */
	void enterIntensityAttr(HexMapParser.IntensityAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#intensityAttr}.
	 * @param ctx the parse tree
	 */
	void exitIntensityAttr(HexMapParser.IntensityAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#travelImpactAttr}.
	 * @param ctx the parse tree
	 */
	void enterTravelImpactAttr(HexMapParser.TravelImpactAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#travelImpactAttr}.
	 * @param ctx the parse tree
	 */
	void exitTravelImpactAttr(HexMapParser.TravelImpactAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#visibilityImpactAttr}.
	 * @param ctx the parse tree
	 */
	void enterVisibilityImpactAttr(HexMapParser.VisibilityImpactAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#visibilityImpactAttr}.
	 * @param ctx the parse tree
	 */
	void exitVisibilityImpactAttr(HexMapParser.VisibilityImpactAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#encounterModifierAttr}.
	 * @param ctx the parse tree
	 */
	void enterEncounterModifierAttr(HexMapParser.EncounterModifierAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#encounterModifierAttr}.
	 * @param ctx the parse tree
	 */
	void exitEncounterModifierAttr(HexMapParser.EncounterModifierAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#damageAttr}.
	 * @param ctx the parse tree
	 */
	void enterDamageAttr(HexMapParser.DamageAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#damageAttr}.
	 * @param ctx the parse tree
	 */
	void exitDamageAttr(HexMapParser.DamageAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#specialEffectsAttr}.
	 * @param ctx the parse tree
	 */
	void enterSpecialEffectsAttr(HexMapParser.SpecialEffectsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#specialEffectsAttr}.
	 * @param ctx the parse tree
	 */
	void exitSpecialEffectsAttr(HexMapParser.SpecialEffectsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#resources}.
	 * @param ctx the parse tree
	 */
	void enterResources(HexMapParser.ResourcesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#resources}.
	 * @param ctx the parse tree
	 */
	void exitResources(HexMapParser.ResourcesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#resourceEntry}.
	 * @param ctx the parse tree
	 */
	void enterResourceEntry(HexMapParser.ResourceEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#resourceEntry}.
	 * @param ctx the parse tree
	 */
	void exitResourceEntry(HexMapParser.ResourceEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#resourceAttributes}.
	 * @param ctx the parse tree
	 */
	void enterResourceAttributes(HexMapParser.ResourceAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#resourceAttributes}.
	 * @param ctx the parse tree
	 */
	void exitResourceAttributes(HexMapParser.ResourceAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#resourceAttribute}.
	 * @param ctx the parse tree
	 */
	void enterResourceAttribute(HexMapParser.ResourceAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#resourceAttribute}.
	 * @param ctx the parse tree
	 */
	void exitResourceAttribute(HexMapParser.ResourceAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#resourceTypeAttr}.
	 * @param ctx the parse tree
	 */
	void enterResourceTypeAttr(HexMapParser.ResourceTypeAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#resourceTypeAttr}.
	 * @param ctx the parse tree
	 */
	void exitResourceTypeAttr(HexMapParser.ResourceTypeAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#resourceType}.
	 * @param ctx the parse tree
	 */
	void enterResourceType(HexMapParser.ResourceTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#resourceType}.
	 * @param ctx the parse tree
	 */
	void exitResourceType(HexMapParser.ResourceTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#abundanceAttr}.
	 * @param ctx the parse tree
	 */
	void enterAbundanceAttr(HexMapParser.AbundanceAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#abundanceAttr}.
	 * @param ctx the parse tree
	 */
	void exitAbundanceAttr(HexMapParser.AbundanceAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#abundanceLevel}.
	 * @param ctx the parse tree
	 */
	void enterAbundanceLevel(HexMapParser.AbundanceLevelContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#abundanceLevel}.
	 * @param ctx the parse tree
	 */
	void exitAbundanceLevel(HexMapParser.AbundanceLevelContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#qualityAttr}.
	 * @param ctx the parse tree
	 */
	void enterQualityAttr(HexMapParser.QualityAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#qualityAttr}.
	 * @param ctx the parse tree
	 */
	void exitQualityAttr(HexMapParser.QualityAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#qualityLevel}.
	 * @param ctx the parse tree
	 */
	void enterQualityLevel(HexMapParser.QualityLevelContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#qualityLevel}.
	 * @param ctx the parse tree
	 */
	void exitQualityLevel(HexMapParser.QualityLevelContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#harvestDCAttr}.
	 * @param ctx the parse tree
	 */
	void enterHarvestDCAttr(HexMapParser.HarvestDCAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#harvestDCAttr}.
	 * @param ctx the parse tree
	 */
	void exitHarvestDCAttr(HexMapParser.HarvestDCAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#baseValueAttr}.
	 * @param ctx the parse tree
	 */
	void enterBaseValueAttr(HexMapParser.BaseValueAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#baseValueAttr}.
	 * @param ctx the parse tree
	 */
	void exitBaseValueAttr(HexMapParser.BaseValueAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#renewableAttr}.
	 * @param ctx the parse tree
	 */
	void enterRenewableAttr(HexMapParser.RenewableAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#renewableAttr}.
	 * @param ctx the parse tree
	 */
	void exitRenewableAttr(HexMapParser.RenewableAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#seasonalAttr}.
	 * @param ctx the parse tree
	 */
	void enterSeasonalAttr(HexMapParser.SeasonalAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#seasonalAttr}.
	 * @param ctx the parse tree
	 */
	void exitSeasonalAttr(HexMapParser.SeasonalAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#ownershipAttr}.
	 * @param ctx the parse tree
	 */
	void enterOwnershipAttr(HexMapParser.OwnershipAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#ownershipAttr}.
	 * @param ctx the parse tree
	 */
	void exitOwnershipAttr(HexMapParser.OwnershipAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#extractionMethodAttr}.
	 * @param ctx the parse tree
	 */
	void enterExtractionMethodAttr(HexMapParser.ExtractionMethodAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#extractionMethodAttr}.
	 * @param ctx the parse tree
	 */
	void exitExtractionMethodAttr(HexMapParser.ExtractionMethodAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#timeCalendar}.
	 * @param ctx the parse tree
	 */
	void enterTimeCalendar(HexMapParser.TimeCalendarContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#timeCalendar}.
	 * @param ctx the parse tree
	 */
	void exitTimeCalendar(HexMapParser.TimeCalendarContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#timeCalendarEntry}.
	 * @param ctx the parse tree
	 */
	void enterTimeCalendarEntry(HexMapParser.TimeCalendarEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#timeCalendarEntry}.
	 * @param ctx the parse tree
	 */
	void exitTimeCalendarEntry(HexMapParser.TimeCalendarEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#timeCalendarAttributes}.
	 * @param ctx the parse tree
	 */
	void enterTimeCalendarAttributes(HexMapParser.TimeCalendarAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#timeCalendarAttributes}.
	 * @param ctx the parse tree
	 */
	void exitTimeCalendarAttributes(HexMapParser.TimeCalendarAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#timeCalendarAttribute}.
	 * @param ctx the parse tree
	 */
	void enterTimeCalendarAttribute(HexMapParser.TimeCalendarAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#timeCalendarAttribute}.
	 * @param ctx the parse tree
	 */
	void exitTimeCalendarAttribute(HexMapParser.TimeCalendarAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#currentDateAttr}.
	 * @param ctx the parse tree
	 */
	void enterCurrentDateAttr(HexMapParser.CurrentDateAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#currentDateAttr}.
	 * @param ctx the parse tree
	 */
	void exitCurrentDateAttr(HexMapParser.CurrentDateAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#currentTimeAttr}.
	 * @param ctx the parse tree
	 */
	void enterCurrentTimeAttr(HexMapParser.CurrentTimeAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#currentTimeAttr}.
	 * @param ctx the parse tree
	 */
	void exitCurrentTimeAttr(HexMapParser.CurrentTimeAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#calendarSystemAttr}.
	 * @param ctx the parse tree
	 */
	void enterCalendarSystemAttr(HexMapParser.CalendarSystemAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#calendarSystemAttr}.
	 * @param ctx the parse tree
	 */
	void exitCalendarSystemAttr(HexMapParser.CalendarSystemAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#monthsAttr}.
	 * @param ctx the parse tree
	 */
	void enterMonthsAttr(HexMapParser.MonthsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#monthsAttr}.
	 * @param ctx the parse tree
	 */
	void exitMonthsAttr(HexMapParser.MonthsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#daysPerMonthAttr}.
	 * @param ctx the parse tree
	 */
	void enterDaysPerMonthAttr(HexMapParser.DaysPerMonthAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#daysPerMonthAttr}.
	 * @param ctx the parse tree
	 */
	void exitDaysPerMonthAttr(HexMapParser.DaysPerMonthAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#daysPerWeekAttr}.
	 * @param ctx the parse tree
	 */
	void enterDaysPerWeekAttr(HexMapParser.DaysPerWeekAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#daysPerWeekAttr}.
	 * @param ctx the parse tree
	 */
	void exitDaysPerWeekAttr(HexMapParser.DaysPerWeekAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#hoursPerDayAttr}.
	 * @param ctx the parse tree
	 */
	void enterHoursPerDayAttr(HexMapParser.HoursPerDayAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#hoursPerDayAttr}.
	 * @param ctx the parse tree
	 */
	void exitHoursPerDayAttr(HexMapParser.HoursPerDayAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#moonPhasesAttr}.
	 * @param ctx the parse tree
	 */
	void enterMoonPhasesAttr(HexMapParser.MoonPhasesAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#moonPhasesAttr}.
	 * @param ctx the parse tree
	 */
	void exitMoonPhasesAttr(HexMapParser.MoonPhasesAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#moonPhase}.
	 * @param ctx the parse tree
	 */
	void enterMoonPhase(HexMapParser.MoonPhaseContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#moonPhase}.
	 * @param ctx the parse tree
	 */
	void exitMoonPhase(HexMapParser.MoonPhaseContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#seasonLengthsAttr}.
	 * @param ctx the parse tree
	 */
	void enterSeasonLengthsAttr(HexMapParser.SeasonLengthsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#seasonLengthsAttr}.
	 * @param ctx the parse tree
	 */
	void exitSeasonLengthsAttr(HexMapParser.SeasonLengthsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#seasonLength}.
	 * @param ctx the parse tree
	 */
	void enterSeasonLength(HexMapParser.SeasonLengthContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#seasonLength}.
	 * @param ctx the parse tree
	 */
	void exitSeasonLength(HexMapParser.SeasonLengthContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#specialDatesAttr}.
	 * @param ctx the parse tree
	 */
	void enterSpecialDatesAttr(HexMapParser.SpecialDatesAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#specialDatesAttr}.
	 * @param ctx the parse tree
	 */
	void exitSpecialDatesAttr(HexMapParser.SpecialDatesAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#timeFlowRateAttr}.
	 * @param ctx the parse tree
	 */
	void enterTimeFlowRateAttr(HexMapParser.TimeFlowRateAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#timeFlowRateAttr}.
	 * @param ctx the parse tree
	 */
	void exitTimeFlowRateAttr(HexMapParser.TimeFlowRateAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#visibility}.
	 * @param ctx the parse tree
	 */
	void enterVisibility(HexMapParser.VisibilityContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#visibility}.
	 * @param ctx the parse tree
	 */
	void exitVisibility(HexMapParser.VisibilityContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#visibilityEntry}.
	 * @param ctx the parse tree
	 */
	void enterVisibilityEntry(HexMapParser.VisibilityEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#visibilityEntry}.
	 * @param ctx the parse tree
	 */
	void exitVisibilityEntry(HexMapParser.VisibilityEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#visibilityAttributes}.
	 * @param ctx the parse tree
	 */
	void enterVisibilityAttributes(HexMapParser.VisibilityAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#visibilityAttributes}.
	 * @param ctx the parse tree
	 */
	void exitVisibilityAttributes(HexMapParser.VisibilityAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#visibilityAttribute}.
	 * @param ctx the parse tree
	 */
	void enterVisibilityAttribute(HexMapParser.VisibilityAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#visibilityAttribute}.
	 * @param ctx the parse tree
	 */
	void exitVisibilityAttribute(HexMapParser.VisibilityAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#explorationStatusAttr}.
	 * @param ctx the parse tree
	 */
	void enterExplorationStatusAttr(HexMapParser.ExplorationStatusAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#explorationStatusAttr}.
	 * @param ctx the parse tree
	 */
	void exitExplorationStatusAttr(HexMapParser.ExplorationStatusAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#explorationStatus}.
	 * @param ctx the parse tree
	 */
	void enterExplorationStatus(HexMapParser.ExplorationStatusContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#explorationStatus}.
	 * @param ctx the parse tree
	 */
	void exitExplorationStatus(HexMapParser.ExplorationStatusContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#knowledgeLevelAttr}.
	 * @param ctx the parse tree
	 */
	void enterKnowledgeLevelAttr(HexMapParser.KnowledgeLevelAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#knowledgeLevelAttr}.
	 * @param ctx the parse tree
	 */
	void exitKnowledgeLevelAttr(HexMapParser.KnowledgeLevelAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#lastVisitedAttr}.
	 * @param ctx the parse tree
	 */
	void enterLastVisitedAttr(HexMapParser.LastVisitedAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#lastVisitedAttr}.
	 * @param ctx the parse tree
	 */
	void exitLastVisitedAttr(HexMapParser.LastVisitedAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#mapAccuracyAttr}.
	 * @param ctx the parse tree
	 */
	void enterMapAccuracyAttr(HexMapParser.MapAccuracyAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#mapAccuracyAttr}.
	 * @param ctx the parse tree
	 */
	void exitMapAccuracyAttr(HexMapParser.MapAccuracyAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#rumorsKnownAttr}.
	 * @param ctx the parse tree
	 */
	void enterRumorsKnownAttr(HexMapParser.RumorsKnownAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#rumorsKnownAttr}.
	 * @param ctx the parse tree
	 */
	void exitRumorsKnownAttr(HexMapParser.RumorsKnownAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#hiddenFeaturesAttr}.
	 * @param ctx the parse tree
	 */
	void enterHiddenFeaturesAttr(HexMapParser.HiddenFeaturesAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#hiddenFeaturesAttr}.
	 * @param ctx the parse tree
	 */
	void exitHiddenFeaturesAttr(HexMapParser.HiddenFeaturesAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#travelModifiers}.
	 * @param ctx the parse tree
	 */
	void enterTravelModifiers(HexMapParser.TravelModifiersContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#travelModifiers}.
	 * @param ctx the parse tree
	 */
	void exitTravelModifiers(HexMapParser.TravelModifiersContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#travelModifierEntry}.
	 * @param ctx the parse tree
	 */
	void enterTravelModifierEntry(HexMapParser.TravelModifierEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#travelModifierEntry}.
	 * @param ctx the parse tree
	 */
	void exitTravelModifierEntry(HexMapParser.TravelModifierEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#travelModifierAttributes}.
	 * @param ctx the parse tree
	 */
	void enterTravelModifierAttributes(HexMapParser.TravelModifierAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#travelModifierAttributes}.
	 * @param ctx the parse tree
	 */
	void exitTravelModifierAttributes(HexMapParser.TravelModifierAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#travelModifierAttribute}.
	 * @param ctx the parse tree
	 */
	void enterTravelModifierAttribute(HexMapParser.TravelModifierAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#travelModifierAttribute}.
	 * @param ctx the parse tree
	 */
	void exitTravelModifierAttribute(HexMapParser.TravelModifierAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#movementCostAttr}.
	 * @param ctx the parse tree
	 */
	void enterMovementCostAttr(HexMapParser.MovementCostAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#movementCostAttr}.
	 * @param ctx the parse tree
	 */
	void exitMovementCostAttr(HexMapParser.MovementCostAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#roadQualityAttr}.
	 * @param ctx the parse tree
	 */
	void enterRoadQualityAttr(HexMapParser.RoadQualityAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#roadQualityAttr}.
	 * @param ctx the parse tree
	 */
	void exitRoadQualityAttr(HexMapParser.RoadQualityAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#roadQuality}.
	 * @param ctx the parse tree
	 */
	void enterRoadQuality(HexMapParser.RoadQualityContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#roadQuality}.
	 * @param ctx the parse tree
	 */
	void exitRoadQuality(HexMapParser.RoadQualityContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#weatherModifierAttr}.
	 * @param ctx the parse tree
	 */
	void enterWeatherModifierAttr(HexMapParser.WeatherModifierAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#weatherModifierAttr}.
	 * @param ctx the parse tree
	 */
	void exitWeatherModifierAttr(HexMapParser.WeatherModifierAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#mountedModifierAttr}.
	 * @param ctx the parse tree
	 */
	void enterMountedModifierAttr(HexMapParser.MountedModifierAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#mountedModifierAttr}.
	 * @param ctx the parse tree
	 */
	void exitMountedModifierAttr(HexMapParser.MountedModifierAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#vehicleModifierAttr}.
	 * @param ctx the parse tree
	 */
	void enterVehicleModifierAttr(HexMapParser.VehicleModifierAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#vehicleModifierAttr}.
	 * @param ctx the parse tree
	 */
	void exitVehicleModifierAttr(HexMapParser.VehicleModifierAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#magicalModifierAttr}.
	 * @param ctx the parse tree
	 */
	void enterMagicalModifierAttr(HexMapParser.MagicalModifierAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#magicalModifierAttr}.
	 * @param ctx the parse tree
	 */
	void exitMagicalModifierAttr(HexMapParser.MagicalModifierAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#tacticalInfo}.
	 * @param ctx the parse tree
	 */
	void enterTacticalInfo(HexMapParser.TacticalInfoContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#tacticalInfo}.
	 * @param ctx the parse tree
	 */
	void exitTacticalInfo(HexMapParser.TacticalInfoContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#tacticalEntry}.
	 * @param ctx the parse tree
	 */
	void enterTacticalEntry(HexMapParser.TacticalEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#tacticalEntry}.
	 * @param ctx the parse tree
	 */
	void exitTacticalEntry(HexMapParser.TacticalEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#tacticalAttributes}.
	 * @param ctx the parse tree
	 */
	void enterTacticalAttributes(HexMapParser.TacticalAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#tacticalAttributes}.
	 * @param ctx the parse tree
	 */
	void exitTacticalAttributes(HexMapParser.TacticalAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#tacticalAttribute}.
	 * @param ctx the parse tree
	 */
	void enterTacticalAttribute(HexMapParser.TacticalAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#tacticalAttribute}.
	 * @param ctx the parse tree
	 */
	void exitTacticalAttribute(HexMapParser.TacticalAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#elevationAttr}.
	 * @param ctx the parse tree
	 */
	void enterElevationAttr(HexMapParser.ElevationAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#elevationAttr}.
	 * @param ctx the parse tree
	 */
	void exitElevationAttr(HexMapParser.ElevationAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#coverTypeAttr}.
	 * @param ctx the parse tree
	 */
	void enterCoverTypeAttr(HexMapParser.CoverTypeAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#coverTypeAttr}.
	 * @param ctx the parse tree
	 */
	void exitCoverTypeAttr(HexMapParser.CoverTypeAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#coverType}.
	 * @param ctx the parse tree
	 */
	void enterCoverType(HexMapParser.CoverTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#coverType}.
	 * @param ctx the parse tree
	 */
	void exitCoverType(HexMapParser.CoverTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#chokepointAttr}.
	 * @param ctx the parse tree
	 */
	void enterChokepointAttr(HexMapParser.ChokepointAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#chokepointAttr}.
	 * @param ctx the parse tree
	 */
	void exitChokepointAttr(HexMapParser.ChokepointAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#defensivePositionAttr}.
	 * @param ctx the parse tree
	 */
	void enterDefensivePositionAttr(HexMapParser.DefensivePositionAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#defensivePositionAttr}.
	 * @param ctx the parse tree
	 */
	void exitDefensivePositionAttr(HexMapParser.DefensivePositionAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#lineOfSightAttr}.
	 * @param ctx the parse tree
	 */
	void enterLineOfSightAttr(HexMapParser.LineOfSightAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#lineOfSightAttr}.
	 * @param ctx the parse tree
	 */
	void exitLineOfSightAttr(HexMapParser.LineOfSightAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#ambushSitesAttr}.
	 * @param ctx the parse tree
	 */
	void enterAmbushSitesAttr(HexMapParser.AmbushSitesAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#ambushSitesAttr}.
	 * @param ctx the parse tree
	 */
	void exitAmbushSitesAttr(HexMapParser.AmbushSitesAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#strategicValueAttr}.
	 * @param ctx the parse tree
	 */
	void enterStrategicValueAttr(HexMapParser.StrategicValueAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#strategicValueAttr}.
	 * @param ctx the parse tree
	 */
	void exitStrategicValueAttr(HexMapParser.StrategicValueAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#magicalFeatures}.
	 * @param ctx the parse tree
	 */
	void enterMagicalFeatures(HexMapParser.MagicalFeaturesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#magicalFeatures}.
	 * @param ctx the parse tree
	 */
	void exitMagicalFeatures(HexMapParser.MagicalFeaturesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#magicalFeatureEntry}.
	 * @param ctx the parse tree
	 */
	void enterMagicalFeatureEntry(HexMapParser.MagicalFeatureEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#magicalFeatureEntry}.
	 * @param ctx the parse tree
	 */
	void exitMagicalFeatureEntry(HexMapParser.MagicalFeatureEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#magicalFeatureAttributes}.
	 * @param ctx the parse tree
	 */
	void enterMagicalFeatureAttributes(HexMapParser.MagicalFeatureAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#magicalFeatureAttributes}.
	 * @param ctx the parse tree
	 */
	void exitMagicalFeatureAttributes(HexMapParser.MagicalFeatureAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#magicalFeatureAttribute}.
	 * @param ctx the parse tree
	 */
	void enterMagicalFeatureAttribute(HexMapParser.MagicalFeatureAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#magicalFeatureAttribute}.
	 * @param ctx the parse tree
	 */
	void exitMagicalFeatureAttribute(HexMapParser.MagicalFeatureAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#magicalFeatureTypeAttr}.
	 * @param ctx the parse tree
	 */
	void enterMagicalFeatureTypeAttr(HexMapParser.MagicalFeatureTypeAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#magicalFeatureTypeAttr}.
	 * @param ctx the parse tree
	 */
	void exitMagicalFeatureTypeAttr(HexMapParser.MagicalFeatureTypeAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#magicalFeatureType}.
	 * @param ctx the parse tree
	 */
	void enterMagicalFeatureType(HexMapParser.MagicalFeatureTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#magicalFeatureType}.
	 * @param ctx the parse tree
	 */
	void exitMagicalFeatureType(HexMapParser.MagicalFeatureTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#magicIntensityAttr}.
	 * @param ctx the parse tree
	 */
	void enterMagicIntensityAttr(HexMapParser.MagicIntensityAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#magicIntensityAttr}.
	 * @param ctx the parse tree
	 */
	void exitMagicIntensityAttr(HexMapParser.MagicIntensityAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#magicSchoolAttr}.
	 * @param ctx the parse tree
	 */
	void enterMagicSchoolAttr(HexMapParser.MagicSchoolAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#magicSchoolAttr}.
	 * @param ctx the parse tree
	 */
	void exitMagicSchoolAttr(HexMapParser.MagicSchoolAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#leyLineConnectionsAttr}.
	 * @param ctx the parse tree
	 */
	void enterLeyLineConnectionsAttr(HexMapParser.LeyLineConnectionsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#leyLineConnectionsAttr}.
	 * @param ctx the parse tree
	 */
	void exitLeyLineConnectionsAttr(HexMapParser.LeyLineConnectionsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#planarInfluenceAttr}.
	 * @param ctx the parse tree
	 */
	void enterPlanarInfluenceAttr(HexMapParser.PlanarInfluenceAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#planarInfluenceAttr}.
	 * @param ctx the parse tree
	 */
	void exitPlanarInfluenceAttr(HexMapParser.PlanarInfluenceAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#divinePresenceAttr}.
	 * @param ctx the parse tree
	 */
	void enterDivinePresenceAttr(HexMapParser.DivinePresenceAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#divinePresenceAttr}.
	 * @param ctx the parse tree
	 */
	void exitDivinePresenceAttr(HexMapParser.DivinePresenceAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#arcaneRadiationAttr}.
	 * @param ctx the parse tree
	 */
	void enterArcaneRadiationAttr(HexMapParser.ArcaneRadiationAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#arcaneRadiationAttr}.
	 * @param ctx the parse tree
	 */
	void exitArcaneRadiationAttr(HexMapParser.ArcaneRadiationAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#deadMagicAttr}.
	 * @param ctx the parse tree
	 */
	void enterDeadMagicAttr(HexMapParser.DeadMagicAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#deadMagicAttr}.
	 * @param ctx the parse tree
	 */
	void exitDeadMagicAttr(HexMapParser.DeadMagicAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#wildMagicAttr}.
	 * @param ctx the parse tree
	 */
	void enterWildMagicAttr(HexMapParser.WildMagicAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#wildMagicAttr}.
	 * @param ctx the parse tree
	 */
	void exitWildMagicAttr(HexMapParser.WildMagicAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#metadata}.
	 * @param ctx the parse tree
	 */
	void enterMetadata(HexMapParser.MetadataContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#metadata}.
	 * @param ctx the parse tree
	 */
	void exitMetadata(HexMapParser.MetadataContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#metadataEntry}.
	 * @param ctx the parse tree
	 */
	void enterMetadataEntry(HexMapParser.MetadataEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#metadataEntry}.
	 * @param ctx the parse tree
	 */
	void exitMetadataEntry(HexMapParser.MetadataEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#metadataAttributes}.
	 * @param ctx the parse tree
	 */
	void enterMetadataAttributes(HexMapParser.MetadataAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#metadataAttributes}.
	 * @param ctx the parse tree
	 */
	void exitMetadataAttributes(HexMapParser.MetadataAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#metadataAttribute}.
	 * @param ctx the parse tree
	 */
	void enterMetadataAttribute(HexMapParser.MetadataAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#metadataAttribute}.
	 * @param ctx the parse tree
	 */
	void exitMetadataAttribute(HexMapParser.MetadataAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#dmNotesAttr}.
	 * @param ctx the parse tree
	 */
	void enterDmNotesAttr(HexMapParser.DmNotesAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#dmNotesAttr}.
	 * @param ctx the parse tree
	 */
	void exitDmNotesAttr(HexMapParser.DmNotesAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#sessionHistoryAttr}.
	 * @param ctx the parse tree
	 */
	void enterSessionHistoryAttr(HexMapParser.SessionHistoryAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#sessionHistoryAttr}.
	 * @param ctx the parse tree
	 */
	void exitSessionHistoryAttr(HexMapParser.SessionHistoryAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#sessionLog}.
	 * @param ctx the parse tree
	 */
	void enterSessionLog(HexMapParser.SessionLogContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#sessionLog}.
	 * @param ctx the parse tree
	 */
	void exitSessionLog(HexMapParser.SessionLogContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#playerDiscoveriesAttr}.
	 * @param ctx the parse tree
	 */
	void enterPlayerDiscoveriesAttr(HexMapParser.PlayerDiscoveriesAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#playerDiscoveriesAttr}.
	 * @param ctx the parse tree
	 */
	void exitPlayerDiscoveriesAttr(HexMapParser.PlayerDiscoveriesAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#unresolvedPlotsAttr}.
	 * @param ctx the parse tree
	 */
	void enterUnresolvedPlotsAttr(HexMapParser.UnresolvedPlotsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#unresolvedPlotsAttr}.
	 * @param ctx the parse tree
	 */
	void exitUnresolvedPlotsAttr(HexMapParser.UnresolvedPlotsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#npcsMetAttr}.
	 * @param ctx the parse tree
	 */
	void enterNpcsMetAttr(HexMapParser.NpcsMetAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#npcsMetAttr}.
	 * @param ctx the parse tree
	 */
	void exitNpcsMetAttr(HexMapParser.NpcsMetAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#importantDatesAttr}.
	 * @param ctx the parse tree
	 */
	void enterImportantDatesAttr(HexMapParser.ImportantDatesAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#importantDatesAttr}.
	 * @param ctx the parse tree
	 */
	void exitImportantDatesAttr(HexMapParser.ImportantDatesAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#tagsAttr}.
	 * @param ctx the parse tree
	 */
	void enterTagsAttr(HexMapParser.TagsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#tagsAttr}.
	 * @param ctx the parse tree
	 */
	void exitTagsAttr(HexMapParser.TagsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#encounters}.
	 * @param ctx the parse tree
	 */
	void enterEncounters(HexMapParser.EncountersContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#encounters}.
	 * @param ctx the parse tree
	 */
	void exitEncounters(HexMapParser.EncountersContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#encounterTable}.
	 * @param ctx the parse tree
	 */
	void enterEncounterTable(HexMapParser.EncounterTableContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#encounterTable}.
	 * @param ctx the parse tree
	 */
	void exitEncounterTable(HexMapParser.EncounterTableContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#encounterAttributes}.
	 * @param ctx the parse tree
	 */
	void enterEncounterAttributes(HexMapParser.EncounterAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#encounterAttributes}.
	 * @param ctx the parse tree
	 */
	void exitEncounterAttributes(HexMapParser.EncounterAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#hexesAttr}.
	 * @param ctx the parse tree
	 */
	void enterHexesAttr(HexMapParser.HexesAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#hexesAttr}.
	 * @param ctx the parse tree
	 */
	void exitHexesAttr(HexMapParser.HexesAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#encounterList}.
	 * @param ctx the parse tree
	 */
	void enterEncounterList(HexMapParser.EncounterListContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#encounterList}.
	 * @param ctx the parse tree
	 */
	void exitEncounterList(HexMapParser.EncounterListContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#encounterEntry}.
	 * @param ctx the parse tree
	 */
	void enterEncounterEntry(HexMapParser.EncounterEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#encounterEntry}.
	 * @param ctx the parse tree
	 */
	void exitEncounterEntry(HexMapParser.EncounterEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#factions}.
	 * @param ctx the parse tree
	 */
	void enterFactions(HexMapParser.FactionsContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#factions}.
	 * @param ctx the parse tree
	 */
	void exitFactions(HexMapParser.FactionsContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#factionEntry}.
	 * @param ctx the parse tree
	 */
	void enterFactionEntry(HexMapParser.FactionEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#factionEntry}.
	 * @param ctx the parse tree
	 */
	void exitFactionEntry(HexMapParser.FactionEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#factionAttributes}.
	 * @param ctx the parse tree
	 */
	void enterFactionAttributes(HexMapParser.FactionAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#factionAttributes}.
	 * @param ctx the parse tree
	 */
	void exitFactionAttributes(HexMapParser.FactionAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#factionAttribute}.
	 * @param ctx the parse tree
	 */
	void enterFactionAttribute(HexMapParser.FactionAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#factionAttribute}.
	 * @param ctx the parse tree
	 */
	void exitFactionAttribute(HexMapParser.FactionAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#territoryAttr}.
	 * @param ctx the parse tree
	 */
	void enterTerritoryAttr(HexMapParser.TerritoryAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#territoryAttr}.
	 * @param ctx the parse tree
	 */
	void exitTerritoryAttr(HexMapParser.TerritoryAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#alignmentAttr}.
	 * @param ctx the parse tree
	 */
	void enterAlignmentAttr(HexMapParser.AlignmentAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#alignmentAttr}.
	 * @param ctx the parse tree
	 */
	void exitAlignmentAttr(HexMapParser.AlignmentAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#relationshipsAttr}.
	 * @param ctx the parse tree
	 */
	void enterRelationshipsAttr(HexMapParser.RelationshipsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#relationshipsAttr}.
	 * @param ctx the parse tree
	 */
	void exitRelationshipsAttr(HexMapParser.RelationshipsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#relationship}.
	 * @param ctx the parse tree
	 */
	void enterRelationship(HexMapParser.RelationshipContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#relationship}.
	 * @param ctx the parse tree
	 */
	void exitRelationship(HexMapParser.RelationshipContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#goalsAttr}.
	 * @param ctx the parse tree
	 */
	void enterGoalsAttr(HexMapParser.GoalsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#goalsAttr}.
	 * @param ctx the parse tree
	 */
	void exitGoalsAttr(HexMapParser.GoalsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#influenceAttr}.
	 * @param ctx the parse tree
	 */
	void enterInfluenceAttr(HexMapParser.InfluenceAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#influenceAttr}.
	 * @param ctx the parse tree
	 */
	void exitInfluenceAttr(HexMapParser.InfluenceAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#regions}.
	 * @param ctx the parse tree
	 */
	void enterRegions(HexMapParser.RegionsContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#regions}.
	 * @param ctx the parse tree
	 */
	void exitRegions(HexMapParser.RegionsContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#regionEntry}.
	 * @param ctx the parse tree
	 */
	void enterRegionEntry(HexMapParser.RegionEntryContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#regionEntry}.
	 * @param ctx the parse tree
	 */
	void exitRegionEntry(HexMapParser.RegionEntryContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#regionAttributes}.
	 * @param ctx the parse tree
	 */
	void enterRegionAttributes(HexMapParser.RegionAttributesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#regionAttributes}.
	 * @param ctx the parse tree
	 */
	void exitRegionAttributes(HexMapParser.RegionAttributesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#regionAttribute}.
	 * @param ctx the parse tree
	 */
	void enterRegionAttribute(HexMapParser.RegionAttributeContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#regionAttribute}.
	 * @param ctx the parse tree
	 */
	void exitRegionAttribute(HexMapParser.RegionAttributeContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#bordersAttr}.
	 * @param ctx the parse tree
	 */
	void enterBordersAttr(HexMapParser.BordersAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#bordersAttr}.
	 * @param ctx the parse tree
	 */
	void exitBordersAttr(HexMapParser.BordersAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#borderDefinition}.
	 * @param ctx the parse tree
	 */
	void enterBorderDefinition(HexMapParser.BorderDefinitionContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#borderDefinition}.
	 * @param ctx the parse tree
	 */
	void exitBorderDefinition(HexMapParser.BorderDefinitionContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#borderProperties}.
	 * @param ctx the parse tree
	 */
	void enterBorderProperties(HexMapParser.BorderPropertiesContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#borderProperties}.
	 * @param ctx the parse tree
	 */
	void exitBorderProperties(HexMapParser.BorderPropertiesContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#borderProperty}.
	 * @param ctx the parse tree
	 */
	void enterBorderProperty(HexMapParser.BorderPropertyContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#borderProperty}.
	 * @param ctx the parse tree
	 */
	void exitBorderProperty(HexMapParser.BorderPropertyContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#regionGroupAttr}.
	 * @param ctx the parse tree
	 */
	void enterRegionGroupAttr(HexMapParser.RegionGroupAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#regionGroupAttr}.
	 * @param ctx the parse tree
	 */
	void exitRegionGroupAttr(HexMapParser.RegionGroupAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#parentRegionAttr}.
	 * @param ctx the parse tree
	 */
	void enterParentRegionAttr(HexMapParser.ParentRegionAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#parentRegionAttr}.
	 * @param ctx the parse tree
	 */
	void exitParentRegionAttr(HexMapParser.ParentRegionAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#subRegionsAttr}.
	 * @param ctx the parse tree
	 */
	void enterSubRegionsAttr(HexMapParser.SubRegionsAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#subRegionsAttr}.
	 * @param ctx the parse tree
	 */
	void exitSubRegionsAttr(HexMapParser.SubRegionsAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#terrainTypeAttr}.
	 * @param ctx the parse tree
	 */
	void enterTerrainTypeAttr(HexMapParser.TerrainTypeAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#terrainTypeAttr}.
	 * @param ctx the parse tree
	 */
	void exitTerrainTypeAttr(HexMapParser.TerrainTypeAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#climateAttr}.
	 * @param ctx the parse tree
	 */
	void enterClimateAttr(HexMapParser.ClimateAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#climateAttr}.
	 * @param ctx the parse tree
	 */
	void exitClimateAttr(HexMapParser.ClimateAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#rulerAttr}.
	 * @param ctx the parse tree
	 */
	void enterRulerAttr(HexMapParser.RulerAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#rulerAttr}.
	 * @param ctx the parse tree
	 */
	void exitRulerAttr(HexMapParser.RulerAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#specialRulesAttr}.
	 * @param ctx the parse tree
	 */
	void enterSpecialRulesAttr(HexMapParser.SpecialRulesAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#specialRulesAttr}.
	 * @param ctx the parse tree
	 */
	void exitSpecialRulesAttr(HexMapParser.SpecialRulesAttrContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#coordinate}.
	 * @param ctx the parse tree
	 */
	void enterCoordinate(HexMapParser.CoordinateContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#coordinate}.
	 * @param ctx the parse tree
	 */
	void exitCoordinate(HexMapParser.CoordinateContext ctx);
	/**
	 * Enter a parse tree produced by {@link HexMapParser#typeAttr}.
	 * @param ctx the parse tree
	 */
	void enterTypeAttr(HexMapParser.TypeAttrContext ctx);
	/**
	 * Exit a parse tree produced by {@link HexMapParser#typeAttr}.
	 * @param ctx the parse tree
	 */
	void exitTypeAttr(HexMapParser.TypeAttrContext ctx);
}