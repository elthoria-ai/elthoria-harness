// Generated from HexMap.g4 by ANTLR 4.13.1
package ai.elthoria.grammar;
import org.antlr.v4.runtime.tree.ParseTreeVisitor;

/**
 * This interface defines a complete generic visitor for a parse tree produced
 * by {@link HexMapParser}.
 *
 * @param <T> The return type of the visit operation. Use {@link Void} for
 * operations with no return type.
 */
public interface HexMapVisitor<T> extends ParseTreeVisitor<T> {
	/**
	 * Visit a parse tree produced by {@link HexMapParser#hexCampaignMap}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHexCampaignMap(HexMapParser.HexCampaignMapContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#header}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHeader(HexMapParser.HeaderContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#headerField}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHeaderField(HexMapParser.HeaderFieldContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#titleField}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTitleField(HexMapParser.TitleFieldContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#createdField}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCreatedField(HexMapParser.CreatedFieldContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#campaignField}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCampaignField(HexMapParser.CampaignFieldContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#scaleField}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitScaleField(HexMapParser.ScaleFieldContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#seasonField}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSeasonField(HexMapParser.SeasonFieldContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#dateField}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDateField(HexMapParser.DateFieldContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#mapDefinition}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMapDefinition(HexMapParser.MapDefinitionContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#coordinateSystemDef}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCoordinateSystemDef(HexMapParser.CoordinateSystemDefContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#coordinateType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCoordinateType(HexMapParser.CoordinateTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#widthDef}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitWidthDef(HexMapParser.WidthDefContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#heightDef}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHeightDef(HexMapParser.HeightDefContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#hexGrid}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHexGrid(HexMapParser.HexGridContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#hexRow}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHexRow(HexMapParser.HexRowContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#hexCell}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHexCell(HexMapParser.HexCellContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#terrainCode}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTerrainCode(HexMapParser.TerrainCodeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#pointsOfInterest}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPointsOfInterest(HexMapParser.PointsOfInterestContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#poiEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPoiEntry(HexMapParser.PoiEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#poiAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPoiAttributes(HexMapParser.PoiAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#poiAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPoiAttribute(HexMapParser.PoiAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#poiTypeAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPoiTypeAttr(HexMapParser.PoiTypeAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#poiType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPoiType(HexMapParser.PoiTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#poiCategoryAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPoiCategoryAttr(HexMapParser.PoiCategoryAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#poiCategory}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPoiCategory(HexMapParser.PoiCategoryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#visibilityDistanceAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitVisibilityDistanceAttr(HexMapParser.VisibilityDistanceAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#interactableAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInteractableAttr(HexMapParser.InteractableAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#dangerRatingAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDangerRatingAttr(HexMapParser.DangerRatingAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#discoveryDCAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDiscoveryDCAttr(HexMapParser.DiscoveryDCAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#lootTableAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLootTableAttr(HexMapParser.LootTableAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#inhabitantsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInhabitantsAttr(HexMapParser.InhabitantsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#sizeScaleAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSizeScaleAttr(HexMapParser.SizeScaleAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#sizeScale}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSizeScale(HexMapParser.SizeScaleContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#notableFeatureAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitNotableFeatureAttr(HexMapParser.NotableFeatureAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#questHooksAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitQuestHooksAttr(HexMapParser.QuestHooksAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#secretsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSecretsAttr(HexMapParser.SecretsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#locations}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLocations(HexMapParser.LocationsContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#locationEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLocationEntry(HexMapParser.LocationEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#locationAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLocationAttributes(HexMapParser.LocationAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#locationAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLocationAttribute(HexMapParser.LocationAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#nameAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitNameAttr(HexMapParser.NameAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#descriptionAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDescriptionAttr(HexMapParser.DescriptionAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#populationAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPopulationAttr(HexMapParser.PopulationAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#notableNPCsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitNotableNPCsAttr(HexMapParser.NotableNPCsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#questsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitQuestsAttr(HexMapParser.QuestsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#servicesAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitServicesAttr(HexMapParser.ServicesAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#dangerLevelAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDangerLevelAttr(HexMapParser.DangerLevelAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#factionControlAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFactionControlAttr(HexMapParser.FactionControlAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#accessibilityAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAccessibilityAttr(HexMapParser.AccessibilityAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#resourcesAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitResourcesAttr(HexMapParser.ResourcesAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#magicalPropertiesAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMagicalPropertiesAttr(HexMapParser.MagicalPropertiesAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#historyAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHistoryAttr(HexMapParser.HistoryAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#rumorAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRumorAttr(HexMapParser.RumorAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#blockers}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBlockers(HexMapParser.BlockersContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#blockerEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBlockerEntry(HexMapParser.BlockerEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#blockerAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBlockerAttributes(HexMapParser.BlockerAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#blockerAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBlockerAttribute(HexMapParser.BlockerAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#blockerTypeAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBlockerTypeAttr(HexMapParser.BlockerTypeAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#blockerType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBlockerType(HexMapParser.BlockerTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#directionsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDirectionsAttr(HexMapParser.DirectionsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#direction}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDirection(HexMapParser.DirectionContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#passConditionsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPassConditionsAttr(HexMapParser.PassConditionsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#passCondition}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPassCondition(HexMapParser.PassConditionContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#severityAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSeverityAttr(HexMapParser.SeverityAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#severityLevel}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSeverityLevel(HexMapParser.SeverityLevelContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#bypassMethodsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBypassMethodsAttr(HexMapParser.BypassMethodsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#connections}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitConnections(HexMapParser.ConnectionsContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#connectionEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitConnectionEntry(HexMapParser.ConnectionEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#connectionAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitConnectionAttributes(HexMapParser.ConnectionAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#fromAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFromAttr(HexMapParser.FromAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#toAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitToAttr(HexMapParser.ToAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#connectionAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitConnectionAttribute(HexMapParser.ConnectionAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#travelTimeAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTravelTimeAttr(HexMapParser.TravelTimeAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#difficultyAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDifficultyAttr(HexMapParser.DifficultyAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#conditionAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitConditionAttr(HexMapParser.ConditionAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#encounterRateAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEncounterRateAttr(HexMapParser.EncounterRateAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#events}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEvents(HexMapParser.EventsContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#eventEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEventEntry(HexMapParser.EventEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#eventAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEventAttributes(HexMapParser.EventAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#eventAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEventAttribute(HexMapParser.EventAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#eventTypeAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEventTypeAttr(HexMapParser.EventTypeAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#eventType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEventType(HexMapParser.EventTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#triggerAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTriggerAttr(HexMapParser.TriggerAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#triggerType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTriggerType(HexMapParser.TriggerTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#scheduledTimeAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitScheduledTimeAttr(HexMapParser.ScheduledTimeAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#durationAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDurationAttr(HexMapParser.DurationAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#frequencyAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFrequencyAttr(HexMapParser.FrequencyAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#conditionsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitConditionsAttr(HexMapParser.ConditionsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#effectsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEffectsAttr(HexMapParser.EffectsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#outcomeAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitOutcomeAttr(HexMapParser.OutcomeAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#repeatingAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRepeatingAttr(HexMapParser.RepeatingAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#questRelatedAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitQuestRelatedAttr(HexMapParser.QuestRelatedAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#participantsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitParticipantsAttr(HexMapParser.ParticipantsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#weather}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitWeather(HexMapParser.WeatherContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#weatherEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitWeatherEntry(HexMapParser.WeatherEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#weatherAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitWeatherAttributes(HexMapParser.WeatherAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#weatherAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitWeatherAttribute(HexMapParser.WeatherAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#weatherTypeAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitWeatherTypeAttr(HexMapParser.WeatherTypeAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#weatherType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitWeatherType(HexMapParser.WeatherTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#seasonAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSeasonAttr(HexMapParser.SeasonAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#season}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSeason(HexMapParser.SeasonContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#intensityAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitIntensityAttr(HexMapParser.IntensityAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#travelImpactAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTravelImpactAttr(HexMapParser.TravelImpactAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#visibilityImpactAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitVisibilityImpactAttr(HexMapParser.VisibilityImpactAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#encounterModifierAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEncounterModifierAttr(HexMapParser.EncounterModifierAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#damageAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDamageAttr(HexMapParser.DamageAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#specialEffectsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSpecialEffectsAttr(HexMapParser.SpecialEffectsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#resources}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitResources(HexMapParser.ResourcesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#resourceEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitResourceEntry(HexMapParser.ResourceEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#resourceAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitResourceAttributes(HexMapParser.ResourceAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#resourceAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitResourceAttribute(HexMapParser.ResourceAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#resourceTypeAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitResourceTypeAttr(HexMapParser.ResourceTypeAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#resourceType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitResourceType(HexMapParser.ResourceTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#abundanceAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAbundanceAttr(HexMapParser.AbundanceAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#abundanceLevel}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAbundanceLevel(HexMapParser.AbundanceLevelContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#qualityAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitQualityAttr(HexMapParser.QualityAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#qualityLevel}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitQualityLevel(HexMapParser.QualityLevelContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#harvestDCAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHarvestDCAttr(HexMapParser.HarvestDCAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#baseValueAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBaseValueAttr(HexMapParser.BaseValueAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#renewableAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRenewableAttr(HexMapParser.RenewableAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#seasonalAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSeasonalAttr(HexMapParser.SeasonalAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#ownershipAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitOwnershipAttr(HexMapParser.OwnershipAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#extractionMethodAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExtractionMethodAttr(HexMapParser.ExtractionMethodAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#timeCalendar}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTimeCalendar(HexMapParser.TimeCalendarContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#timeCalendarEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTimeCalendarEntry(HexMapParser.TimeCalendarEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#timeCalendarAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTimeCalendarAttributes(HexMapParser.TimeCalendarAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#timeCalendarAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTimeCalendarAttribute(HexMapParser.TimeCalendarAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#currentDateAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCurrentDateAttr(HexMapParser.CurrentDateAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#currentTimeAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCurrentTimeAttr(HexMapParser.CurrentTimeAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#calendarSystemAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCalendarSystemAttr(HexMapParser.CalendarSystemAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#monthsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMonthsAttr(HexMapParser.MonthsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#daysPerMonthAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDaysPerMonthAttr(HexMapParser.DaysPerMonthAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#daysPerWeekAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDaysPerWeekAttr(HexMapParser.DaysPerWeekAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#hoursPerDayAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHoursPerDayAttr(HexMapParser.HoursPerDayAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#moonPhasesAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMoonPhasesAttr(HexMapParser.MoonPhasesAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#moonPhase}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMoonPhase(HexMapParser.MoonPhaseContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#seasonLengthsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSeasonLengthsAttr(HexMapParser.SeasonLengthsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#seasonLength}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSeasonLength(HexMapParser.SeasonLengthContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#specialDatesAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSpecialDatesAttr(HexMapParser.SpecialDatesAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#timeFlowRateAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTimeFlowRateAttr(HexMapParser.TimeFlowRateAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#visibility}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitVisibility(HexMapParser.VisibilityContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#visibilityEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitVisibilityEntry(HexMapParser.VisibilityEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#visibilityAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitVisibilityAttributes(HexMapParser.VisibilityAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#visibilityAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitVisibilityAttribute(HexMapParser.VisibilityAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#explorationStatusAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExplorationStatusAttr(HexMapParser.ExplorationStatusAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#explorationStatus}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExplorationStatus(HexMapParser.ExplorationStatusContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#knowledgeLevelAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitKnowledgeLevelAttr(HexMapParser.KnowledgeLevelAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#lastVisitedAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLastVisitedAttr(HexMapParser.LastVisitedAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#mapAccuracyAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMapAccuracyAttr(HexMapParser.MapAccuracyAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#rumorsKnownAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRumorsKnownAttr(HexMapParser.RumorsKnownAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#hiddenFeaturesAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHiddenFeaturesAttr(HexMapParser.HiddenFeaturesAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#travelModifiers}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTravelModifiers(HexMapParser.TravelModifiersContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#travelModifierEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTravelModifierEntry(HexMapParser.TravelModifierEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#travelModifierAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTravelModifierAttributes(HexMapParser.TravelModifierAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#travelModifierAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTravelModifierAttribute(HexMapParser.TravelModifierAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#movementCostAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMovementCostAttr(HexMapParser.MovementCostAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#roadQualityAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRoadQualityAttr(HexMapParser.RoadQualityAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#roadQuality}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRoadQuality(HexMapParser.RoadQualityContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#weatherModifierAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitWeatherModifierAttr(HexMapParser.WeatherModifierAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#mountedModifierAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMountedModifierAttr(HexMapParser.MountedModifierAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#vehicleModifierAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitVehicleModifierAttr(HexMapParser.VehicleModifierAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#magicalModifierAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMagicalModifierAttr(HexMapParser.MagicalModifierAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#tacticalInfo}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTacticalInfo(HexMapParser.TacticalInfoContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#tacticalEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTacticalEntry(HexMapParser.TacticalEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#tacticalAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTacticalAttributes(HexMapParser.TacticalAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#tacticalAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTacticalAttribute(HexMapParser.TacticalAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#elevationAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitElevationAttr(HexMapParser.ElevationAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#coverTypeAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCoverTypeAttr(HexMapParser.CoverTypeAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#coverType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCoverType(HexMapParser.CoverTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#chokepointAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitChokepointAttr(HexMapParser.ChokepointAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#defensivePositionAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDefensivePositionAttr(HexMapParser.DefensivePositionAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#lineOfSightAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLineOfSightAttr(HexMapParser.LineOfSightAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#ambushSitesAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAmbushSitesAttr(HexMapParser.AmbushSitesAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#strategicValueAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitStrategicValueAttr(HexMapParser.StrategicValueAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#magicalFeatures}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMagicalFeatures(HexMapParser.MagicalFeaturesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#magicalFeatureEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMagicalFeatureEntry(HexMapParser.MagicalFeatureEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#magicalFeatureAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMagicalFeatureAttributes(HexMapParser.MagicalFeatureAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#magicalFeatureAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMagicalFeatureAttribute(HexMapParser.MagicalFeatureAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#magicalFeatureTypeAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMagicalFeatureTypeAttr(HexMapParser.MagicalFeatureTypeAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#magicalFeatureType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMagicalFeatureType(HexMapParser.MagicalFeatureTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#magicIntensityAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMagicIntensityAttr(HexMapParser.MagicIntensityAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#magicSchoolAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMagicSchoolAttr(HexMapParser.MagicSchoolAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#leyLineConnectionsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLeyLineConnectionsAttr(HexMapParser.LeyLineConnectionsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#planarInfluenceAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPlanarInfluenceAttr(HexMapParser.PlanarInfluenceAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#divinePresenceAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDivinePresenceAttr(HexMapParser.DivinePresenceAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#arcaneRadiationAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitArcaneRadiationAttr(HexMapParser.ArcaneRadiationAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#deadMagicAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDeadMagicAttr(HexMapParser.DeadMagicAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#wildMagicAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitWildMagicAttr(HexMapParser.WildMagicAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#metadata}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMetadata(HexMapParser.MetadataContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#metadataEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMetadataEntry(HexMapParser.MetadataEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#metadataAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMetadataAttributes(HexMapParser.MetadataAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#metadataAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMetadataAttribute(HexMapParser.MetadataAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#dmNotesAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDmNotesAttr(HexMapParser.DmNotesAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#sessionHistoryAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSessionHistoryAttr(HexMapParser.SessionHistoryAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#sessionLog}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSessionLog(HexMapParser.SessionLogContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#playerDiscoveriesAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPlayerDiscoveriesAttr(HexMapParser.PlayerDiscoveriesAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#unresolvedPlotsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitUnresolvedPlotsAttr(HexMapParser.UnresolvedPlotsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#npcsMetAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitNpcsMetAttr(HexMapParser.NpcsMetAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#importantDatesAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitImportantDatesAttr(HexMapParser.ImportantDatesAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#tagsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTagsAttr(HexMapParser.TagsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#encounters}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEncounters(HexMapParser.EncountersContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#encounterTable}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEncounterTable(HexMapParser.EncounterTableContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#encounterAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEncounterAttributes(HexMapParser.EncounterAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#hexesAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitHexesAttr(HexMapParser.HexesAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#encounterList}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEncounterList(HexMapParser.EncounterListContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#encounterEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEncounterEntry(HexMapParser.EncounterEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#factions}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFactions(HexMapParser.FactionsContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#factionEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFactionEntry(HexMapParser.FactionEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#factionAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFactionAttributes(HexMapParser.FactionAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#factionAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFactionAttribute(HexMapParser.FactionAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#territoryAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTerritoryAttr(HexMapParser.TerritoryAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#alignmentAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAlignmentAttr(HexMapParser.AlignmentAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#relationshipsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRelationshipsAttr(HexMapParser.RelationshipsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#relationship}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRelationship(HexMapParser.RelationshipContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#goalsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitGoalsAttr(HexMapParser.GoalsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#influenceAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInfluenceAttr(HexMapParser.InfluenceAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#regions}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRegions(HexMapParser.RegionsContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#regionEntry}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRegionEntry(HexMapParser.RegionEntryContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#regionAttributes}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRegionAttributes(HexMapParser.RegionAttributesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#regionAttribute}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRegionAttribute(HexMapParser.RegionAttributeContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#bordersAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBordersAttr(HexMapParser.BordersAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#borderDefinition}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBorderDefinition(HexMapParser.BorderDefinitionContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#borderProperties}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBorderProperties(HexMapParser.BorderPropertiesContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#borderProperty}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBorderProperty(HexMapParser.BorderPropertyContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#regionGroupAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRegionGroupAttr(HexMapParser.RegionGroupAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#parentRegionAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitParentRegionAttr(HexMapParser.ParentRegionAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#subRegionsAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSubRegionsAttr(HexMapParser.SubRegionsAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#terrainTypeAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTerrainTypeAttr(HexMapParser.TerrainTypeAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#climateAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitClimateAttr(HexMapParser.ClimateAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#rulerAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRulerAttr(HexMapParser.RulerAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#specialRulesAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitSpecialRulesAttr(HexMapParser.SpecialRulesAttrContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#coordinate}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCoordinate(HexMapParser.CoordinateContext ctx);
	/**
	 * Visit a parse tree produced by {@link HexMapParser#typeAttr}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTypeAttr(HexMapParser.TypeAttrContext ctx);
}