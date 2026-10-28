package ai.elthoria.services;

import org.antlr.v4.runtime.ANTLRInputStream;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.ParseTreeWalker;
import ai.elthoria.grammar.HexMapLexer;
import ai.elthoria.grammar.HexMapParser;
import ai.elthoria.grammar.HexMapBaseListener;
import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.models.dto.ParsedHexMapData.*;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service for parsing hex campaign maps using ANTLR grammar.
 * Follows the pattern established in AntlrParserService for dungeon maps.
 */
@Service
public class HexMapParserService {

    public ParsedHexMapData parseHexMapText(String hexMapText) {
        ParsedHexMapData result = new ParsedHexMapData();
        
        if (hexMapText == null || hexMapText.trim().isEmpty()) {
            return result;
        }

        try {
            // Create ANTLR input stream
            ANTLRInputStream input = new ANTLRInputStream(hexMapText);
            
            // Create lexer
            HexMapLexer lexer = new HexMapLexer(input);
            CommonTokenStream tokens = new CommonTokenStream(lexer);
            
            // Create parser
            HexMapParser parser = new HexMapParser(tokens);
            
            // Parse starting from the hexCampaignMap rule
            ParseTree tree = parser.hexCampaignMap();
            
            // Create listener to extract data
            HexMapDataExtractor extractor = new HexMapDataExtractor(result);
            
            // Walk the tree
            ParseTreeWalker walker = new ParseTreeWalker();
            walker.walk(extractor, tree);
            
        } catch (Exception e) {
            // Log error but return partial result
            System.err.println("Error parsing hex map text: " + e.getMessage());
            e.printStackTrace();
        }
        
        return result;
    }

    /**
     * Inner class to extract data from the parse tree using listener pattern
     */
    private static class HexMapDataExtractor extends HexMapBaseListener {
        private final ParsedHexMapData data;
        
        // Current context tracking
        private HexLocation currentLocation = null;
        private PointOfInterest currentPoi = null;
        private Connection currentConnection = null;
        private Blocker currentBlocker = null;
        private Event currentEvent = null;
        private Weather currentWeather = null;
        private Resource currentResource = null;
        private TimeCalendar currentTimeCalendar = null;
        private Visibility currentVisibility = null;
        private TravelModifier currentTravelModifier = null;
        private TacticalInfo currentTacticalInfo = null;
        private MagicalFeature currentMagicalFeature = null;
        private Faction currentFaction = null;
        private Region currentRegion = null;
        private Metadata currentMetadata = null;
        private EncounterTable currentEncounterTable = null;

        public HexMapDataExtractor(ParsedHexMapData data) {
            this.data = data;
        }

        // ============================================================================
        // HEADER SECTION
        // ============================================================================
        
        @Override
        public void enterHeader(HexMapParser.HeaderContext ctx) {
            // Header parsing begins
        }

        @Override
        public void enterTitleField(HexMapParser.TitleFieldContext ctx) {
            String title = stripQuotes(ctx.STRING_VALUE().getText());
            data.getHeader().setTitle(title);
        }

        @Override
        public void enterCreatedField(HexMapParser.CreatedFieldContext ctx) {
            String created = ctx.ISO_DATETIME().getText();
            data.getHeader().setCreated(created);
        }

        @Override
        public void enterCampaignField(HexMapParser.CampaignFieldContext ctx) {
            String campaign = stripQuotes(ctx.STRING_VALUE().getText());
            data.getHeader().setCampaign(campaign);
        }

        @Override
        public void enterScaleField(HexMapParser.ScaleFieldContext ctx) {
            Integer value = Integer.parseInt(ctx.INTEGER().getText());
            String unit = ctx.IDENTIFIER().getText();
            data.getHeader().setScale(new ScaleInfo(value, unit));
        }

        @Override
        public void enterSeasonField(HexMapParser.SeasonFieldContext ctx) {
            String season = ctx.IDENTIFIER().getText();
            data.getHeader().setSeason(season);
        }

        @Override
        public void enterDateField(HexMapParser.DateFieldContext ctx) {
            String date = stripQuotes(ctx.STRING_VALUE().getText());
            data.getHeader().setDate(date);
        }

        // ============================================================================
        // MAP DEFINITION SECTION
        // ============================================================================
        
        @Override
        public void enterCoordinateSystemDef(HexMapParser.CoordinateSystemDefContext ctx) {
            String coordSystem = ctx.coordinateType().getText();
            data.getMapDefinition().setCoordinateSystem(coordSystem);
        }

        @Override
        public void enterWidthDef(HexMapParser.WidthDefContext ctx) {
            Integer width = Integer.parseInt(ctx.INTEGER().getText());
            data.getMapDefinition().setWidth(width);
        }

        @Override
        public void enterHeightDef(HexMapParser.HeightDefContext ctx) {
            Integer height = Integer.parseInt(ctx.INTEGER().getText());
            data.getMapDefinition().setHeight(height);
        }

        // ============================================================================
        // HEX GRID SECTION
        // ============================================================================
        
        @Override
        public void enterHexGrid(HexMapParser.HexGridContext ctx) {
            // Grid parsing begins
        }

        @Override
        public void enterHexRow(HexMapParser.HexRowContext ctx) {
            List<String> row = new ArrayList<>();
            for (HexMapParser.HexCellContext cellCtx : ctx.hexCell()) {
                row.add(cellCtx.getText());
            }
            data.getHexGrid().add(row);
        }

        // ============================================================================
        // LOCATIONS SECTION
        // ============================================================================
        
        @Override
        public void enterLocationEntry(HexMapParser.LocationEntryContext ctx) {
            currentLocation = new HexLocation();
            String id = ctx.IDENTIFIER().getText();
            currentLocation.setId(id);
            currentLocation.setCoordinate(ctx.coordinate().getText());
        }

        @Override
        public void exitLocationEntry(HexMapParser.LocationEntryContext ctx) {
            if (currentLocation != null && currentLocation.getId() != null) {
                data.getLocations().put(currentLocation.getId(), currentLocation);
            }
            currentLocation = null;
        }

        @Override
        public void enterNameAttr(HexMapParser.NameAttrContext ctx) {
            String name = stripQuotes(ctx.STRING_VALUE().getText());
            if (currentLocation != null) {
                currentLocation.setName(name);
            } else if (currentPoi != null) {
                currentPoi.setName(name);
            } else if (currentBlocker != null) {
                currentBlocker.setName(name);
            } else if (currentEvent != null) {
                currentEvent.setName(name);
            } else if (currentWeather != null) {
                currentWeather.setName(name);
            } else if (currentResource != null) {
                currentResource.setName(name);
            } else if (currentMagicalFeature != null) {
                currentMagicalFeature.setName(name);
            } else if (currentFaction != null) {
                currentFaction.setName(name);
            } else if (currentRegion != null) {
                currentRegion.setName(name);
            }
        }

        @Override
        public void enterDescriptionAttr(HexMapParser.DescriptionAttrContext ctx) {
            String description = stripQuotes(ctx.STRING_VALUE().getText());
            if (currentLocation != null) {
                currentLocation.setDescription(description);
            } else if (currentPoi != null) {
                currentPoi.setDescription(description);
            } else if (currentBlocker != null) {
                currentBlocker.setDescription(description);
            } else if (currentEvent != null) {
                currentEvent.setDescription(description);
            } else if (currentFaction != null) {
                currentFaction.setDescription(description);
            } else if (currentRegion != null) {
                currentRegion.setDescription(description);
            }
        }

        @Override
        public void enterTypeAttr(HexMapParser.TypeAttrContext ctx) {
            String type = ctx.IDENTIFIER().getText();
            if (currentLocation != null) {
                currentLocation.setType(type);
            } else if (currentConnection != null) {
                currentConnection.setType(type);
            }
        }

        @Override
        public void enterPopulationAttr(HexMapParser.PopulationAttrContext ctx) {
            if (currentLocation != null) {
                Integer population = Integer.parseInt(ctx.INTEGER().getText());
                currentLocation.setPopulation(population);
            }
        }

        @Override
        public void enterNotableNPCsAttr(HexMapParser.NotableNPCsAttrContext ctx) {
            if (currentLocation != null) {
                List<String> npcs = parseStringList(ctx.getText());
                currentLocation.setNotableNpcs(npcs);
            }
        }

        @Override
        public void enterQuestsAttr(HexMapParser.QuestsAttrContext ctx) {
            if (currentLocation != null) {
                List<String> quests = parseStringList(ctx.getText());
                currentLocation.setQuests(quests);
            }
        }

        @Override
        public void enterServicesAttr(HexMapParser.ServicesAttrContext ctx) {
            if (currentLocation != null) {
                List<String> services = parseStringList(ctx.getText());
                currentLocation.setServices(services);
            }
        }

        @Override
        public void enterDangerLevelAttr(HexMapParser.DangerLevelAttrContext ctx) {
            Integer dangerLevel = Integer.parseInt(ctx.INTEGER().getText());
            if (currentLocation != null) {
                currentLocation.setDangerLevel(dangerLevel);
            } else if (currentRegion != null) {
                currentRegion.setDangerLevel(dangerLevel);
            }
        }

        @Override
        public void enterFactionControlAttr(HexMapParser.FactionControlAttrContext ctx) {
            if (currentLocation != null) {
                String factionControl = ctx.IDENTIFIER().getText();
                currentLocation.setFactionControl(factionControl);
            }
        }

        @Override
        public void enterAccessibilityAttr(HexMapParser.AccessibilityAttrContext ctx) {
            if (currentLocation != null) {
                String accessibility = stripQuotes(ctx.STRING_VALUE().getText());
                currentLocation.setAccessibility(accessibility);
            }
        }

        @Override
        public void enterResourcesAttr(HexMapParser.ResourcesAttrContext ctx) {
            List<String> resources = parseStringList(ctx.getText());
            if (currentLocation != null) {
                currentLocation.setResources(resources);
            } else if (currentFaction != null) {
                currentFaction.setResources(resources);
            }
        }

        @Override
        public void enterMagicalPropertiesAttr(HexMapParser.MagicalPropertiesAttrContext ctx) {
            if (currentLocation != null) {
                List<String> magicalProps = parseStringList(ctx.getText());
                currentLocation.setMagicalProperties(magicalProps);
            }
        }

        @Override
        public void enterHistoryAttr(HexMapParser.HistoryAttrContext ctx) {
            if (currentLocation != null) {
                String history = stripQuotes(ctx.STRING_VALUE().getText());
                currentLocation.setHistory(history);
            }
        }

        @Override
        public void enterRumorAttr(HexMapParser.RumorAttrContext ctx) {
            if (currentLocation != null) {
                String rumor = stripQuotes(ctx.STRING_VALUE().getText());
                currentLocation.setRumor(rumor);
            }
        }

        // ============================================================================
        // POINTS OF INTEREST SECTION
        // ============================================================================
        
        @Override
        public void enterPoiEntry(HexMapParser.PoiEntryContext ctx) {
            currentPoi = new PointOfInterest();
            String id = ctx.IDENTIFIER().getText();
            currentPoi.setId(id);
        }

        @Override
        public void exitPoiEntry(HexMapParser.PoiEntryContext ctx) {
            if (currentPoi != null && currentPoi.getId() != null) {
                data.getPointsOfInterest().put(currentPoi.getId(), currentPoi);
            }
            currentPoi = null;
        }

        @Override
        public void enterPoiTypeAttr(HexMapParser.PoiTypeAttrContext ctx) {
            if (currentPoi != null) {
                String poiType = ctx.poiType().getText();
                currentPoi.setPoiType(poiType);
            }
        }

        @Override
        public void enterPoiCategoryAttr(HexMapParser.PoiCategoryAttrContext ctx) {
            if (currentPoi != null) {
                List<String> categories = new ArrayList<>();
                for (HexMapParser.PoiCategoryContext catCtx : ctx.poiCategory()) {
                    categories.add(catCtx.getText());
                }
                currentPoi.setCategories(categories);
            }
        }

        // ============================================================================
        // CONNECTIONS SECTION
        // ============================================================================
        
        @Override
        public void enterConnectionEntry(HexMapParser.ConnectionEntryContext ctx) {
            currentConnection = new Connection();
            String id = ctx.IDENTIFIER().getText();
            currentConnection.setId(id);
        }

        @Override
        public void exitConnectionEntry(HexMapParser.ConnectionEntryContext ctx) {
            if (currentConnection != null && currentConnection.getId() != null) {
                data.getConnections().put(currentConnection.getId(), currentConnection);
            }
            currentConnection = null;
        }

        @Override
        public void enterFromAttr(HexMapParser.FromAttrContext ctx) {
            if (currentConnection != null) {
                String from = ctx.coordinate().getText();
                currentConnection.setFrom(from);
            }
        }

        @Override
        public void enterToAttr(HexMapParser.ToAttrContext ctx) {
            if (currentConnection != null) {
                String to = ctx.coordinate().getText();
                currentConnection.setTo(to);
            }
        }

        @Override
        public void enterTravelTimeAttr(HexMapParser.TravelTimeAttrContext ctx) {
            if (currentConnection != null) {
                String travelTime = ctx.INTEGER().getText() + " " + ctx.IDENTIFIER().getText();
                currentConnection.setTravelTime(travelTime);
            }
        }

        @Override
        public void enterDifficultyAttr(HexMapParser.DifficultyAttrContext ctx) {
            if (currentConnection != null) {
                String difficulty = ctx.IDENTIFIER().getText();
                currentConnection.setDifficulty(difficulty);
            }
        }

        @Override
        public void enterConditionAttr(HexMapParser.ConditionAttrContext ctx) {
            if (currentConnection != null) {
                String condition = stripQuotes(ctx.STRING_VALUE().getText());
                currentConnection.setCondition(condition);
            }
        }

        @Override
        public void enterEncounterRateAttr(HexMapParser.EncounterRateAttrContext ctx) {
            if (currentConnection != null) {
                String encounterRate = stripQuotes(ctx.STRING_VALUE().getText());
                currentConnection.setEncounterRate(encounterRate);
            }
        }

        // ============================================================================
        // BLOCKERS SECTION
        // ============================================================================
        
        @Override
        public void enterBlockerEntry(HexMapParser.BlockerEntryContext ctx) {
            currentBlocker = new Blocker();
            String id = ctx.IDENTIFIER().getText();
            currentBlocker.setId(id);
        }

        @Override
        public void exitBlockerEntry(HexMapParser.BlockerEntryContext ctx) {
            if (currentBlocker != null && currentBlocker.getId() != null) {
                data.getBlockers().put(currentBlocker.getId(), currentBlocker);
            }
            currentBlocker = null;
        }

        @Override
        public void enterBlockerTypeAttr(HexMapParser.BlockerTypeAttrContext ctx) {
            if (currentBlocker != null) {
                String blockerType = ctx.blockerType().getText();
                currentBlocker.setBlockerType(blockerType);
            }
        }

        @Override
        public void enterDirectionsAttr(HexMapParser.DirectionsAttrContext ctx) {
            if (currentBlocker != null) {
                List<String> directions = new ArrayList<>();
                for (HexMapParser.DirectionContext dirCtx : ctx.direction()) {
                    directions.add(dirCtx.getText());
                }
                currentBlocker.setDirections(directions);
            }
        }

        @Override
        public void enterPassConditionsAttr(HexMapParser.PassConditionsAttrContext ctx) {
            if (currentBlocker != null) {
                List<String> conditions = parseStringList(ctx.getText());
                currentBlocker.setPassConditions(conditions);
            }
        }

        @Override
        public void enterSeverityAttr(HexMapParser.SeverityAttrContext ctx) {
            if (currentBlocker != null) {
                String severity = ctx.severityLevel().getText();
                currentBlocker.setSeverity(severity);
            }
        }

        @Override
        public void enterBypassMethodsAttr(HexMapParser.BypassMethodsAttrContext ctx) {
            if (currentBlocker != null) {
                List<String> methods = parseStringList(ctx.getText());
                currentBlocker.setBypassMethods(methods);
            }
        }

        // ============================================================================
        // EVENTS SECTION
        // ============================================================================
        
        @Override
        public void enterEventEntry(HexMapParser.EventEntryContext ctx) {
            currentEvent = new Event();
            String id = ctx.IDENTIFIER().getText();
            currentEvent.setId(id);
        }

        @Override
        public void exitEventEntry(HexMapParser.EventEntryContext ctx) {
            if (currentEvent != null && currentEvent.getId() != null) {
                data.getEvents().put(currentEvent.getId(), currentEvent);
            }
            currentEvent = null;
        }

        @Override
        public void enterEventTypeAttr(HexMapParser.EventTypeAttrContext ctx) {
            if (currentEvent != null) {
                String eventType = ctx.eventType().getText();
                currentEvent.setEventType(eventType);
            }
        }

        @Override
        public void enterTriggerAttr(HexMapParser.TriggerAttrContext ctx) {
            if (currentEvent != null) {
                String trigger = ctx.triggerType().getText();
                currentEvent.setTrigger(trigger);
            }
        }

        @Override
        public void enterScheduledTimeAttr(HexMapParser.ScheduledTimeAttrContext ctx) {
            if (currentEvent != null) {
                String scheduledTime = stripQuotes(ctx.STRING_VALUE().getText());
                currentEvent.setScheduledTime(scheduledTime);
            }
        }

        @Override
        public void enterDurationAttr(HexMapParser.DurationAttrContext ctx) {
            String duration = stripQuotes(ctx.STRING_VALUE().getText());
            if (currentEvent != null) {
                currentEvent.setDuration(duration);
            } else if (currentWeather != null) {
                currentWeather.setDuration(duration);
            }
        }

        @Override
        public void enterFrequencyAttr(HexMapParser.FrequencyAttrContext ctx) {
            if (currentEvent != null) {
                String frequency = stripQuotes(ctx.STRING_VALUE().getText());
                currentEvent.setFrequency(frequency);
            }
        }

        @Override
        public void enterConditionsAttr(HexMapParser.ConditionsAttrContext ctx) {
            if (currentEvent != null) {
                List<String> conditions = parseStringList(ctx.getText());
                currentEvent.setConditions(conditions);
            }
        }

        @Override
        public void enterEffectsAttr(HexMapParser.EffectsAttrContext ctx) {
            List<String> effects = parseStringList(ctx.getText());
            if (currentEvent != null) {
                currentEvent.setEffects(effects);
            } else if (currentMagicalFeature != null) {
                currentMagicalFeature.setEffects(effects);
            }
        }

        @Override
        public void enterOutcomeAttr(HexMapParser.OutcomeAttrContext ctx) {
            if (currentEvent != null) {
                String outcome = stripQuotes(ctx.STRING_VALUE().getText());
                currentEvent.setOutcome(outcome);
            }
        }

        @Override
        public void enterRepeatingAttr(HexMapParser.RepeatingAttrContext ctx) {
            if (currentEvent != null) {
                Boolean repeating = Boolean.parseBoolean(ctx.BOOLEAN().getText());
                currentEvent.setRepeating(repeating);
            }
        }

        @Override
        public void enterQuestRelatedAttr(HexMapParser.QuestRelatedAttrContext ctx) {
            if (currentEvent != null) {
                List<String> questRelated = new ArrayList<>();
                for (int i = 0; i < ctx.IDENTIFIER().size(); i++) {
                    questRelated.add(ctx.IDENTIFIER(i).getText());
                }
                currentEvent.setQuestRelated(questRelated);
            }
        }

        @Override
        public void enterParticipantsAttr(HexMapParser.ParticipantsAttrContext ctx) {
            if (currentEvent != null) {
                List<String> participants = parseStringList(ctx.getText());
                currentEvent.setParticipants(participants);
            }
        }

        // ============================================================================
        // ENCOUNTERS SECTION
        // ============================================================================
        
        @Override
        public void enterEncounterTable(HexMapParser.EncounterTableContext ctx) {
            currentEncounterTable = new EncounterTable();
            String id = ctx.IDENTIFIER().getText();
            currentEncounterTable.setId(id);
        }

        @Override
        public void exitEncounterTable(HexMapParser.EncounterTableContext ctx) {
            if (currentEncounterTable != null && currentEncounterTable.getId() != null) {
                data.getEncounters().put(currentEncounterTable.getId(), currentEncounterTable);
            }
            currentEncounterTable = null;
        }

        @Override
        public void enterHexesAttr(HexMapParser.HexesAttrContext ctx) {
            List<String> hexes = new ArrayList<>();
            for (HexMapParser.CoordinateContext coordCtx : ctx.coordinate()) {
                hexes.add(coordCtx.getText());
            }
            
            if (currentEncounterTable != null) {
                currentEncounterTable.setHexes(hexes);
            } else if (currentEvent != null) {
                currentEvent.setHexes(hexes);
            } else if (currentBlocker != null) {
                currentBlocker.setHexes(hexes);
            } else if (currentWeather != null) {
                currentWeather.setHexes(hexes);
            } else if (currentResource != null) {
                currentResource.setHexes(hexes);
            } else if (currentVisibility != null) {
                currentVisibility.setHexes(hexes);
            } else if (currentTravelModifier != null) {
                currentTravelModifier.setHexes(hexes);
            } else if (currentTacticalInfo != null) {
                currentTacticalInfo.setHexes(hexes);
            } else if (currentMagicalFeature != null) {
                currentMagicalFeature.setHexes(hexes);
            } else if (currentRegion != null) {
                currentRegion.setHexes(hexes);
            } else if (currentMetadata != null) {
                currentMetadata.setHexes(hexes);
            }
        }

        @Override
        public void enterEncounterList(HexMapParser.EncounterListContext ctx) {
            if (currentEncounterTable != null) {
                List<String> encounters = new ArrayList<>();
                for (HexMapParser.EncounterEntryContext encCtx : ctx.encounterEntry()) {
                    encounters.add(stripQuotes(encCtx.STRING_VALUE().getText()));
                }
                currentEncounterTable.setEncounters(encounters);
            }
        }

        // ============================================================================
        // WEATHER SECTION
        // ============================================================================
        
        @Override
        public void enterWeatherEntry(HexMapParser.WeatherEntryContext ctx) {
            currentWeather = new Weather();
            String id = ctx.IDENTIFIER().getText();
            currentWeather.setId(id);
        }

        @Override
        public void exitWeatherEntry(HexMapParser.WeatherEntryContext ctx) {
            if (currentWeather != null && currentWeather.getId() != null) {
                data.getWeather().put(currentWeather.getId(), currentWeather);
            }
            currentWeather = null;
        }

        @Override
        public void enterWeatherTypeAttr(HexMapParser.WeatherTypeAttrContext ctx) {
            if (currentWeather != null) {
                String weatherType = ctx.weatherType().getText();
                currentWeather.setWeatherType(weatherType);
            }
        }

        @Override
        public void enterSeasonAttr(HexMapParser.SeasonAttrContext ctx) {
            if (currentWeather != null) {
                List<String> seasons = new ArrayList<>();
                for (HexMapParser.SeasonContext seasonCtx : ctx.season()) {
                    seasons.add(seasonCtx.getText());
                }
                currentWeather.setSeasons(seasons);
            }
        }

        @Override
        public void enterIntensityAttr(HexMapParser.IntensityAttrContext ctx) {
            if (currentWeather != null) {
                Integer intensity = Integer.parseInt(ctx.INTEGER().getText());
                currentWeather.setIntensity(intensity);
            }
        }

        @Override
        public void enterTravelImpactAttr(HexMapParser.TravelImpactAttrContext ctx) {
            if (currentWeather != null) {
                String travelImpact = stripQuotes(ctx.STRING_VALUE().getText());
                currentWeather.setTravelImpact(travelImpact);
            }
        }

        @Override
        public void enterVisibilityImpactAttr(HexMapParser.VisibilityImpactAttrContext ctx) {
            if (currentWeather != null) {
                String visibilityImpact = stripQuotes(ctx.STRING_VALUE().getText());
                currentWeather.setVisibilityImpact(visibilityImpact);
            }
        }

        @Override
        public void enterEncounterModifierAttr(HexMapParser.EncounterModifierAttrContext ctx) {
            if (currentWeather != null) {
                String encounterModifier = stripQuotes(ctx.STRING_VALUE().getText());
                currentWeather.setEncounterModifier(encounterModifier);
            }
        }

        @Override
        public void enterDamageAttr(HexMapParser.DamageAttrContext ctx) {
            if (currentWeather != null) {
                String damage = stripQuotes(ctx.STRING_VALUE().getText());
                currentWeather.setDamage(damage);
            }
        }

        @Override
        public void enterSpecialEffectsAttr(HexMapParser.SpecialEffectsAttrContext ctx) {
            if (currentWeather != null) {
                List<String> effects = parseStringList(ctx.getText());
                currentWeather.setSpecialEffects(effects);
            }
        }

        // ============================================================================
        // RESOURCES SECTION
        // ============================================================================
        
        @Override
        public void enterResourceEntry(HexMapParser.ResourceEntryContext ctx) {
            currentResource = new Resource();
            String id = ctx.IDENTIFIER().getText();
            currentResource.setId(id);
        }

        @Override
        public void exitResourceEntry(HexMapParser.ResourceEntryContext ctx) {
            if (currentResource != null && currentResource.getId() != null) {
                data.getResources().put(currentResource.getId(), currentResource);
            }
            currentResource = null;
        }

        @Override
        public void enterResourceTypeAttr(HexMapParser.ResourceTypeAttrContext ctx) {
            if (currentResource != null) {
                String resourceType = ctx.resourceType().getText();
                currentResource.setResourceType(resourceType);
            }
        }

        @Override
        public void enterAbundanceAttr(HexMapParser.AbundanceAttrContext ctx) {
            if (currentResource != null) {
                String abundance = ctx.abundanceLevel().getText();
                currentResource.setAbundance(abundance);
            }
        }

        @Override
        public void enterQualityAttr(HexMapParser.QualityAttrContext ctx) {
            if (currentResource != null) {
                String quality = ctx.qualityLevel().getText();
                currentResource.setQuality(quality);
            }
        }

        @Override
        public void enterHarvestDCAttr(HexMapParser.HarvestDCAttrContext ctx) {
            if (currentResource != null) {
                Integer harvestDc = Integer.parseInt(ctx.INTEGER().getText());
                currentResource.setHarvestDc(harvestDc);
            }
        }

        @Override
        public void enterBaseValueAttr(HexMapParser.BaseValueAttrContext ctx) {
            if (currentResource != null) {
                String baseValue = stripQuotes(ctx.STRING_VALUE().getText());
                currentResource.setBaseValue(baseValue);
            }
        }

        @Override
        public void enterRenewableAttr(HexMapParser.RenewableAttrContext ctx) {
            if (currentResource != null) {
                Boolean renewable = Boolean.parseBoolean(ctx.BOOLEAN().getText());
                currentResource.setRenewable(renewable);
            }
        }

        @Override
        public void enterSeasonalAttr(HexMapParser.SeasonalAttrContext ctx) {
            if (currentResource != null) {
                List<String> seasons = new ArrayList<>();
                for (HexMapParser.SeasonContext seasonCtx : ctx.season()) {
                    seasons.add(seasonCtx.getText());
                }
                currentResource.setSeasonal(seasons);
            }
        }

        @Override
        public void enterOwnershipAttr(HexMapParser.OwnershipAttrContext ctx) {
            if (currentResource != null) {
                String ownership = stripQuotes(ctx.STRING_VALUE().getText());
                currentResource.setOwnership(ownership);
            }
        }

        @Override
        public void enterExtractionMethodAttr(HexMapParser.ExtractionMethodAttrContext ctx) {
            if (currentResource != null) {
                String extractionMethod = stripQuotes(ctx.STRING_VALUE().getText());
                currentResource.setExtractionMethod(extractionMethod);
            }
        }

        // ============================================================================
        // FACTIONS SECTION
        // ============================================================================
        
        @Override
        public void enterFactionEntry(HexMapParser.FactionEntryContext ctx) {
            currentFaction = new Faction();
            String id = ctx.IDENTIFIER().getText();
            currentFaction.setId(id);
        }

        @Override
        public void exitFactionEntry(HexMapParser.FactionEntryContext ctx) {
            if (currentFaction != null && currentFaction.getId() != null) {
                data.getFactions().put(currentFaction.getId(), currentFaction);
            }
            currentFaction = null;
        }

        @Override
        public void enterTerritoryAttr(HexMapParser.TerritoryAttrContext ctx) {
            if (currentFaction != null) {
                List<String> territory = new ArrayList<>();
                for (HexMapParser.CoordinateContext coordCtx : ctx.coordinate()) {
                    territory.add(coordCtx.getText());
                }
                currentFaction.setTerritory(territory);
            }
        }

        @Override
        public void enterAlignmentAttr(HexMapParser.AlignmentAttrContext ctx) {
            if (currentFaction != null) {
                String alignment = ctx.IDENTIFIER().getText();
                currentFaction.setAlignment(alignment);
            }
        }

        @Override
        public void enterRelationshipsAttr(HexMapParser.RelationshipsAttrContext ctx) {
            if (currentFaction != null) {
                Map<String, String> relationships = new HashMap<>();
                for (HexMapParser.RelationshipContext relCtx : ctx.relationship()) {
                    String factionId = relCtx.IDENTIFIER().getText();
                    String status = stripQuotes(relCtx.STRING_VALUE().getText());
                    relationships.put(factionId, status);
                }
                currentFaction.setRelationships(relationships);
            }
        }

        @Override
        public void enterGoalsAttr(HexMapParser.GoalsAttrContext ctx) {
            if (currentFaction != null) {
                List<String> goals = parseStringList(ctx.getText());
                currentFaction.setGoals(goals);
            }
        }

        @Override
        public void enterInfluenceAttr(HexMapParser.InfluenceAttrContext ctx) {
            if (currentFaction != null) {
                Integer influence = Integer.parseInt(ctx.INTEGER().getText());
                currentFaction.setInfluence(influence);
            }
        }

        // ============================================================================
        // REGIONS SECTION
        // ============================================================================
        
        @Override
        public void enterRegionEntry(HexMapParser.RegionEntryContext ctx) {
            currentRegion = new Region();
            String id = ctx.IDENTIFIER().getText();
            currentRegion.setId(id);
        }

        @Override
        public void exitRegionEntry(HexMapParser.RegionEntryContext ctx) {
            if (currentRegion != null && currentRegion.getId() != null) {
                data.getRegions().put(currentRegion.getId(), currentRegion);
            }
            currentRegion = null;
        }

        @Override
        public void enterTerrainTypeAttr(HexMapParser.TerrainTypeAttrContext ctx) {
            if (currentRegion != null) {
                String terrainType = ctx.IDENTIFIER().getText();
                currentRegion.setTerrainType(terrainType);
            } else if (currentTravelModifier != null) {
                String terrainType = ctx.IDENTIFIER().getText();
                currentTravelModifier.setTerrainType(terrainType);
            }
        }

        @Override
        public void enterClimateAttr(HexMapParser.ClimateAttrContext ctx) {
            if (currentRegion != null) {
                String climate = stripQuotes(ctx.STRING_VALUE().getText());
                currentRegion.setClimate(climate);
            }
        }

        @Override
        public void enterRulerAttr(HexMapParser.RulerAttrContext ctx) {
            if (currentRegion != null) {
                String ruler = stripQuotes(ctx.STRING_VALUE().getText());
                currentRegion.setRuler(ruler);
            }
        }

        @Override
        public void enterSpecialRulesAttr(HexMapParser.SpecialRulesAttrContext ctx) {
            if (currentRegion != null) {
                List<String> specialRules = parseStringList(ctx.getText());
                currentRegion.setSpecialRules(specialRules);
            }
        }

        // ============================================================================
        // HELPER METHODS
        // ============================================================================
        
        private String stripQuotes(String str) {
            if (str != null && str.length() >= 2 && str.startsWith("\"") && str.endsWith("\"")) {
                return str.substring(1, str.length() - 1);
            }
            return str;
        }

        private List<String> parseStringList(String text) {
            List<String> result = new ArrayList<>();
            if (text == null || text.isEmpty()) {
                return result;
            }
            
            // Match pattern: [...] or =[...]
            Pattern pattern = Pattern.compile("\\[([^\\]]*)\\]");
            Matcher matcher = pattern.matcher(text);
            
            if (matcher.find()) {
                String content = matcher.group(1);
                if (!content.trim().isEmpty()) {
                    // Split by comma and extract strings
                    String[] items = content.split(",");
                    for (String item : items) {
                        String trimmed = item.trim();
                        if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
                            result.add(trimmed.substring(1, trimmed.length() - 1));
                        } else {
                            result.add(trimmed);
                        }
                    }
                }
            }
            
            return result;
        }
    }
}
