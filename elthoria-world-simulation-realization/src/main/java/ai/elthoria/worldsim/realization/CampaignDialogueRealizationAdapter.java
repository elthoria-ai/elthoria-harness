package ai.elthoria.worldsim.realization;

import ai.elthoria.worldsim.model.*;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Stateless adapter that builds a {@link DialogueRealizationRequest} from
 * {@link WorldSimState} + {@link CampaignDialogueContext}.
 *
 * Not a Spring component — instantiate directly for testability.
 */
public class CampaignDialogueRealizationAdapter {

    private static final double EPS = 0.001;

    // neutral defaults from RelationshipVector
    private static final double DEFAULT_AFFINITY    = 0.5;
    private static final double DEFAULT_ATTRACTION  = 0.0;
    private static final double DEFAULT_ENVY        = 0.0;
    private static final double DEFAULT_FEAR        = 0.0;
    private static final double DEFAULT_OBLIGATION  = 0.0;
    private static final double DEFAULT_RESPECT     = 0.5;
    private static final double DEFAULT_SUSPICION   = 0.0;
    private static final double DEFAULT_TRUST       = 0.5;

    // size caps
    private static final int MAX_TRAITS         = 6;
    private static final int MAX_GOALS          = 4;
    private static final int MAX_CONTINUITY     = 4;
    private static final int MAX_TERRAIN        = 6;
    private static final int MAX_NEARBY         = 8;
    private static final int MAX_SOURCE_TAGS    = 8;
    private static final int MAX_SOURCE_IDS     = 8;
    private static final int MAX_REQUIRED_FACTS = 6;
    private static final int MAX_FORBIDDEN_FACTS= 6;
    private static final int MAX_SEMANTIC_TAGS  = 16;
    private static final int MAX_RECENT_DIALOGUE= 8;

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    public DialogueRealizationRequest createRequest(WorldSimState state, CampaignDialogueContext ctx) {
        validate(state, ctx);

        SimAgent speaker  = state.getAgents().get(ctx.getSpeakerId());
        SimAgent listener = state.getAgents().get(ctx.getListenerId());

        // Resolve optional anchors
        CharacterSituation situation = resolveSituation(state, ctx);
        ObservableIncident  incident  = resolveIncident(state, ctx);
        PressurePacket      pressure  = resolvePressure(state, ctx);
        Rumor               rumor     = resolveRumor(state, ctx);
        RumorBelief         rumorBelief = resolveRumorBelief(state, ctx, speaker.getId());

        // Build directed relationship vector (speaker → listener)
        RelationshipVector rv = state.relationship(speaker.getId(), listener.getId());
        if (rv == null) rv = RelationshipVector.neutral();

        // ---- Assemble DTO ----
        DialogueRealizationRequest req = new DialogueRealizationRequest();
        req.schemaVersion = "fantasy-dialogue-v1";
        req.requestId     = buildRequestId(state, speaker, ctx);
        req.domain        = "campaign";

        req.speaker  = buildProfile(state, speaker);
        req.listener = buildProfile(state, listener);

        req.relationship = buildRelationship(rv);

        req.scene       = buildScene(state, speaker, listener, incident);
        req.causalFrame = buildCausalFrame(state, ctx, situation, incident, pressure, rumor, rumorBelief);

        req.magnitudes = buildMagnitudes(rv, situation, incident, pressure, rumorBelief);

        req.requiredFacts  = buildRequiredFacts(state, ctx, situation, rumor, speaker, listener);
        req.forbiddenFacts = buildForbiddenFacts(state, ctx, speaker);

        req.semanticTags   = buildSemanticTags(ctx, req.scene.publicness, req.magnitudes, speaker, situation);

        req.recentDialogue = trimToLast(new ArrayList<>(ctx.getRecentDialogue()), MAX_RECENT_DIALOGUE);

        req.constraints = buildConstraints(ctx);

        return req;
    }

    // -----------------------------------------------------------------------
    // Validation
    // -----------------------------------------------------------------------

    private void validate(WorldSimState state, CampaignDialogueContext ctx) {
        if (ctx.getSpeakerId() == null || ctx.getSpeakerId().isBlank()) {
            throw new IllegalArgumentException("CampaignDialogueContext.speakerId must be non-null and non-empty");
        }
        if (ctx.getListenerId() == null || ctx.getListenerId().isBlank()) {
            throw new IllegalArgumentException("CampaignDialogueContext.listenerId must be non-null and non-empty");
        }
        if (ctx.getMove() == null || ctx.getMove().isBlank()) {
            throw new IllegalArgumentException("CampaignDialogueContext.move must be non-null and non-empty");
        }
        SimAgent speaker = state.getAgents().get(ctx.getSpeakerId());
        if (speaker == null) {
            throw new IllegalArgumentException("Speaker agent not found: " + ctx.getSpeakerId());
        }
        if (!speaker.isActive()) {
            throw new IllegalArgumentException("Speaker agent is not active: " + ctx.getSpeakerId());
        }
        SimAgent listener = state.getAgents().get(ctx.getListenerId());
        if (listener == null) {
            throw new IllegalArgumentException("Listener agent not found: " + ctx.getListenerId());
        }

        // Check for conflicting facts
        if (ctx.getAdditionalRequiredFacts() != null && ctx.getAdditionalForbiddenFacts() != null) {
            Set<String> required = new HashSet<>(ctx.getAdditionalRequiredFacts());
            for (String f : ctx.getAdditionalForbiddenFacts()) {
                if (required.contains(f)) {
                    throw new IllegalArgumentException(
                        "Fact appears in both requiredFacts and forbiddenFacts: \"" + f + "\"");
                }
            }
        }
    }

    // -----------------------------------------------------------------------
    // Profile building
    // -----------------------------------------------------------------------

    private DialogueRealizationRequest.CharacterProfileDto buildProfile(WorldSimState state, SimAgent agent) {
        DialogueRealizationRequest.CharacterProfileDto dto = new DialogueRealizationRequest.CharacterProfileDto();
        dto.id       = agent.getId();
        dto.name     = agent.getName();
        dto.role     = agent.getRole().name().toLowerCase(Locale.ROOT).replace("_", " ");
        // Prefer the human-readable faction name; fall back to factionId only when no SimFaction record exists
        String factionId = agent.getFactionId();
        if (factionId != null) {
            SimFaction faction = state.getFactions().get(factionId);
            dto.faction = (faction != null && faction.getName() != null) ? faction.getName() : factionId;
        } // else null → omitted by NON_NULL
        dto.location = resolveLocationName(state, agent.getLocationId());

        // traits: top 6 by value, then sort keys alphabetically
        dto.traits = agent.getTraits().entrySet().stream()
            .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder())
                .thenComparing(Map.Entry.comparingByKey()))
            .limit(MAX_TRAITS)
            .map(Map.Entry::getKey)
            .sorted()
            .collect(Collectors.toList());

        // goals: top 4 by priority, then sort goalIds alphabetically
        dto.goals = agent.getGoals().stream()
            .sorted(Comparator.comparingDouble(AgentGoal::getPriority).reversed())
            .limit(MAX_GOALS)
            .map(AgentGoal::getGoalId)
            .filter(Objects::nonNull)
            .sorted()
            .collect(Collectors.toList());

        // continuity: up to 4 continuity tags sorted alphabetically
        AgentContinuity cont = agent.getContinuity();
        List<String> contTags = new ArrayList<>();
        if (cont != null && cont.getContinuityTags() != null) {
            contTags.addAll(cont.getContinuityTags());
        }
        Collections.sort(contTags);
        dto.continuity = contTags.stream().limit(MAX_CONTINUITY).collect(Collectors.toList());

        return dto;
    }

    // -----------------------------------------------------------------------
    // Relationship
    // -----------------------------------------------------------------------

    private Map<String, String> buildRelationship(RelationshipVector rv) {
        TreeMap<String, String> map = new TreeMap<>();
        if (Math.abs(rv.getAffinity()    - DEFAULT_AFFINITY)   > EPS) map.put("affinity",    BandPolicy.toBand(rv.getAffinity()));
        if (Math.abs(rv.getAttraction()  - DEFAULT_ATTRACTION) > EPS) map.put("attraction",  BandPolicy.toBand(rv.getAttraction()));
        if (Math.abs(rv.getEnvy()        - DEFAULT_ENVY)       > EPS) map.put("envy",        BandPolicy.toBand(rv.getEnvy()));
        if (Math.abs(rv.getFear()        - DEFAULT_FEAR)       > EPS) map.put("fear",        BandPolicy.toBand(rv.getFear()));
        if (Math.abs(rv.getObligation()  - DEFAULT_OBLIGATION) > EPS) map.put("obligation",  BandPolicy.toBand(rv.getObligation()));
        if (Math.abs(rv.getRespect()     - DEFAULT_RESPECT)    > EPS) map.put("respect",     BandPolicy.toBand(rv.getRespect()));
        if (Math.abs(rv.getSuspicion()   - DEFAULT_SUSPICION)  > EPS) map.put("suspicion",   BandPolicy.toBand(rv.getSuspicion()));
        if (Math.abs(rv.getTrust()       - DEFAULT_TRUST)      > EPS) map.put("trust",       BandPolicy.toBand(rv.getTrust()));
        // Always include trust/suspicion if they deviate (covered above).
        // If everything is neutral, still include trust so the map is non-empty.
        if (map.isEmpty()) {
            map.put("trust", BandPolicy.toBand(rv.getTrust()));
        }
        return map;
    }

    // -----------------------------------------------------------------------
    // Scene
    // -----------------------------------------------------------------------

    private DialogueRealizationRequest.SceneContextDto buildScene(
            WorldSimState state, SimAgent speaker, SimAgent listener, ObservableIncident incident) {
        DialogueRealizationRequest.SceneContextDto dto = new DialogueRealizationRequest.SceneContextDto();

        dto.location = resolveLocationName(state, speaker.getLocationId());

        // time: "week N, SEASON"
        dto.time = "week " + state.getWeek() + ", " + state.getSeason().name().toLowerCase(Locale.ROOT);

        // weather from macro
        dto.weather = deriveWeather(state);

        // publicness from incident presentation mode
        dto.publicness = derivePublicness(incident);

        // terrain from region
        SimRegion region = resolveRegion(state, speaker.getLocationId());
        List<String> terrain = new ArrayList<>();
        if (region != null) {
            if (region.getTerrainType() != null) terrain.add(region.getTerrainType());
            if (region.getClimate() != null) terrain.add(region.getClimate());
        }
        Collections.sort(terrain);
        dto.terrain = terrain.stream().limit(MAX_TERRAIN).collect(Collectors.toList());

        // nearbyEntities: incident participants EXCLUDING the two conversants (speaker and listener)
        Set<String> conversantIds = new HashSet<>(Arrays.asList(speaker.getId(), listener.getId()));
        List<String> nearby = new ArrayList<>();
        if (incident != null && incident.getParticipants() != null) {
            for (String participantId : incident.getParticipants()) {
                if (conversantIds.contains(participantId)) continue; // exclude speaker and listener
                SimAgent a = state.getAgents().get(participantId);
                nearby.add(a != null ? a.getName() : participantId);
            }
        }
        Collections.sort(nearby);
        dto.nearbyEntities = nearby.stream().limit(MAX_NEARBY).collect(Collectors.toList());

        return dto;
    }

    private String deriveWeather(WorldSimState state) {
        MacroWorldState macro = state.getMacro();
        if (macro != null) {
            if (macro.getWarPrevalence() > 0.5) return "unsettled";
            if (macro.getFaminePressure() > 0.3) return "harsh";
        }
        switch (state.getSeason()) {
            case SPRING: return "mild";
            case SUMMER: return "clear";
            case AUTUMN: return "overcast";
            case WINTER: return "cold";
            default:     return "mild";
        }
    }

    private String derivePublicness(ObservableIncident incident) {
        if (incident == null) return "Private";
        ObservableIncident.PresentationMode mode = incident.getPresentationMode();
        if (mode == null) return "Private";
        switch (mode) {
            case Hidden:
            case DistantTrace: return "Private";
            case Trace:
            case SecondhandRumor: return "Witnessed";
            case Report:
            case Direct: return "Public";
            default: return "Private";
        }
    }

    // -----------------------------------------------------------------------
    // Causal Frame
    // -----------------------------------------------------------------------

    private DialogueRealizationRequest.CausalFrameDto buildCausalFrame(
            WorldSimState state, CampaignDialogueContext ctx,
            CharacterSituation situation, ObservableIncident incident,
            PressurePacket pressure, Rumor rumor, RumorBelief rumorBelief) {

        DialogueRealizationRequest.CausalFrameDto dto = new DialogueRealizationRequest.CausalFrameDto();

        // topic — human-readable display phrase (spaces, not snake_case)
        if (situation != null) {
            dto.topic = toDisplayPhrase(situation.getSource().name());
        } else if (incident != null && incident.getType() != null) {
            dto.topic = toDisplayPhrase(incident.getType());
        } else if (rumor != null) {
            dto.topic = rumor.getClaimType() != null ? toDisplayPhrase(rumor.getClaimType().name()) : "rumor";
        } else {
            dto.topic = "general";
        }

        // pressure — human-readable display phrase
        if (pressure != null) {
            dto.pressure = toDisplayPhrase(pressure.getSource().name());
        } else if (situation != null) {
            dto.pressure = situation.getTitle();
        } else {
            dto.pressure = "social";
        }

        // situation description — free text (human-readable)
        if (situation != null) {
            dto.situation = situation.getSummary() != null ? situation.getSummary() : situation.getTitle();
        } else if (incident != null) {
            dto.situation = toDisplayPhrase(incident.getType());
        } else {
            dto.situation = "ongoing scene";
        }

        dto.move = ctx.getMove();

        // intensity: average of available signals
        double intensityVal = computeIntensity(situation, incident, pressure);
        dto.intensity = BandPolicy.toIntensityBand(intensityVal);

        // objective: construct from stakes + move semantics
        dto.objective = buildObjective(ctx.getMove(), situation);

        // informationQuality
        if (rumorBelief != null) {
            dto.informationQuality = BandPolicy.toInfoQuality(rumorBelief.getCertainty());
        } else {
            dto.informationQuality = "Known";
        }

        // sourceTags
        Set<String> sourceTags = new LinkedHashSet<>();
        if (situation != null && situation.getSourcePressureTags() != null) {
            sourceTags.addAll(situation.getSourcePressureTags());
        }
        if (incident != null && incident.getSourcePressureTags() != null) {
            sourceTags.addAll(incident.getSourcePressureTags());
        }
        if (pressure != null && pressure.getTags() != null) {
            sourceTags.addAll(pressure.getTags());
        }
        List<String> sortedTags = new ArrayList<>(sourceTags);
        Collections.sort(sortedTags);
        dto.sourceTags = sortedTags.stream().limit(MAX_SOURCE_TAGS).collect(Collectors.toList());

        // sourceIds
        List<String> sourceIds = new ArrayList<>();
        if (situation != null && situation.getId() != null) sourceIds.add("situation." + situation.getId());
        if (incident != null && incident.getId() != null)   sourceIds.add("incident."  + incident.getId());
        if (pressure != null && pressure.getId() != null)   sourceIds.add("pressure."  + pressure.getId());
        if (rumor != null && rumor.getId() != null)          sourceIds.add("rumor."     + rumor.getId());
        Collections.sort(sourceIds);
        dto.sourceIds = sourceIds.stream().limit(MAX_SOURCE_IDS).collect(Collectors.toList());

        return dto;
    }

    private double computeIntensity(CharacterSituation situation, ObservableIncident incident, PressurePacket pressure) {
        double sum = 0.0;
        int count = 0;
        if (situation != null) { sum += situation.getIntensity(); count++; }
        if (incident != null)  { sum += incident.getSeverity();   count++; }
        if (pressure != null)  { sum += pressure.getMagnitude();  count++; }
        return count == 0 ? 0.35 : sum / count;
    }

    private String buildObjective(String move, CharacterSituation situation) {
        String stakesSuffix = (situation != null && situation.getStakes() != null)
            ? " regarding " + situation.getStakes()
            : "";
        switch (move) {
            case "PartialReveal":   return "disclose selected information" + stakesSuffix;
            case "Accuse":          return "hold target accountable" + stakesSuffix;
            case "Probe":           return "gather information" + stakesSuffix;
            case "Reassure":        return "reduce listener fear or suspicion" + stakesSuffix;
            case "Bargain":         return "negotiate terms" + stakesSuffix;
            case "TestLoyalty":     return "verify listener allegiance" + stakesSuffix;
            case "Bluff":           return "mislead listener" + stakesSuffix;
            case "ExposeLeverage":  return "demonstrate leverage" + stakesSuffix;
            case "DemandAudit":     return "demand accountability" + stakesSuffix;
            case "CallWitness":     return "invoke third-party testimony" + stakesSuffix;
            case "EmergencyCommand":return "compel immediate action" + stakesSuffix;
            case "PublicReveal":    return "expose truth to audience" + stakesSuffix;
            case "SacrificeResource": return "offer resource as concession" + stakesSuffix;
            case "ForceChoice":     return "force binary decision" + stakesSuffix;
            case "Observe":         return "observe without revealing intent" + stakesSuffix;
            case "Delay":           return "buy time without commitment" + stakesSuffix;
            case "AskProof":        return "request evidence" + stakesSuffix;
            default:                return "advance scene objective" + stakesSuffix;
        }
    }

    // -----------------------------------------------------------------------
    // Magnitudes
    // -----------------------------------------------------------------------

    private Map<String, String> buildMagnitudes(
            RelationshipVector rv, CharacterSituation situation,
            ObservableIncident incident, PressurePacket pressure, RumorBelief rumorBelief) {

        TreeMap<String, String> map = new TreeMap<>();

        // evidenceStrength
        double evidenceVal = 0.3;
        if (incident != null)  evidenceVal = incident.getSeverity();
        else if (situation != null) evidenceVal = situation.getIntensity();
        map.put("evidenceStrength", BandPolicy.toBand(evidenceVal));

        // informationCertainty
        double certaintyVal = (rumorBelief != null) ? rumorBelief.getCertainty() : 0.8;
        map.put("informationCertainty", BandPolicy.toBand(certaintyVal));

        // listenerResistance: high if suspicion>0.5 or trust<0.4
        double resistanceVal = 0.25;
        if (rv.getSuspicion() > 0.5 || rv.getTrust() < 0.4) {
            resistanceVal = 0.65;
        }
        map.put("listenerResistance", BandPolicy.toBand(resistanceVal));

        // pressure
        double pressureVal = 0.3;
        if (pressure != null)       pressureVal = pressure.getMagnitude();
        else if (situation != null) pressureVal = situation.getIntensity();
        map.put("pressure", BandPolicy.toBand(pressureVal));

        // relationshipSuspicion
        map.put("relationshipSuspicion", BandPolicy.toBand(rv.getSuspicion()));

        // relationshipTrust
        map.put("relationshipTrust", BandPolicy.toBand(rv.getTrust()));

        // urgency
        double urgencyVal = 0.3;
        if (situation != null)  urgencyVal = situation.getUrgency();
        else if (incident != null) urgencyVal = incident.getUrgency();
        map.put("urgency", BandPolicy.toBand(urgencyVal));

        // visibility
        double visibilityVal = 0.5;
        if (situation != null)  visibilityVal = situation.getVisibility();
        else if (incident != null) visibilityVal = incident.getVisibility();
        map.put("visibility", BandPolicy.toBand(visibilityVal));

        return map;
    }

    // -----------------------------------------------------------------------
    // Required / Forbidden Facts
    // -----------------------------------------------------------------------

    private List<String> buildRequiredFacts(
            WorldSimState state, CampaignDialogueContext ctx,
            CharacterSituation situation, Rumor rumor,
            SimAgent speaker, SimAgent listener) {

        Set<String> facts = new LinkedHashSet<>();

        // From situation stakes — natural language phrases, never truncated (substring match downstream)
        if (situation != null) {
            String stakes = toFactPhrase(situation.getStakes());
            if (!stakes.isEmpty()) facts.add(stakes);
        }

        // From caller additions
        if (ctx.getAdditionalRequiredFacts() != null) {
            for (String fact : ctx.getAdditionalRequiredFacts()) {
                String phrase = toFactPhrase(fact);
                if (!phrase.isEmpty()) facts.add(phrase);
            }
        }

        // From rumor summary — include the full summary phrase (never truncate; downstream does substring match)
        if (rumor != null) {
            String summary = toFactPhrase(rumor.getSummary());
            if (!summary.isEmpty()) facts.add(summary);
        }

        // NOTE: WorldFact atomKeys (e.g. "agent-elara.knows.succession_threat") are machine identifiers
        // and must NOT appear in requiredFacts — the downstream consumer does substring matching against
        // natural dialogue, and a dotted agent-id can never appear in spoken utterances.
        // ProvenanceIds belong in causalFrame.sourceIds, not here.

        List<String> sorted = new ArrayList<>(facts);
        Collections.sort(sorted);
        return sorted.stream().limit(MAX_REQUIRED_FACTS).collect(Collectors.toList());
    }

    private List<String> buildForbiddenFacts(WorldSimState state, CampaignDialogueContext ctx, SimAgent speaker) {
        Set<String> forbidden = new LinkedHashSet<>();

        // PublicReveal: speaker lays everything bare — no forbidden constraints apply from secrets.
        // All other moves (including PartialReveal, ExposeLeverage, non-reveal): apply restrictions.
        boolean isFullReveal = isFullRevealMove(ctx.getMove());

        if (!isFullReveal) {
            for (IntrigueSecret secret : state.getIntrigueSecrets().values()) {
                // Speaker holds it: must NOT disclose it in this exchange (PartialReveal = selective
                // disclosure; only the intended fragment is revealed, not every secret held).
                // Speaker does not hold it: must not accidentally disclose what they don't know.
                String truth = toFactPhrase(secret.getTruth());
                if (!truth.isEmpty()) forbidden.add(truth);
            }
        }

        // Caller additions
        if (ctx.getAdditionalForbiddenFacts() != null) {
            for (String fact : ctx.getAdditionalForbiddenFacts()) {
                String phrase = toFactPhrase(fact);
                if (!phrase.isEmpty()) forbidden.add(phrase);
            }
        }

        List<String> sorted = new ArrayList<>(forbidden);
        Collections.sort(sorted);
        return sorted.stream().limit(MAX_FORBIDDEN_FACTS).collect(Collectors.toList());
    }

    /** True only for PublicReveal — speaker lays everything bare, so no forbidden secret constraints apply. */
    private boolean isFullRevealMove(String move) {
        return "PublicReveal".equals(move);
    }

    /**
     * Facts are substring-matched case-insensitively against the generated utterance downstream;
     * trailing sentence punctuation would force the utterance to end a sentence at exactly that
     * point, so it is stripped (the reference requests carry unpunctuated fact phrases).
     */
    private static String toFactPhrase(String raw) {
        if (raw == null) return "";
        String phrase = raw.replace('\r', ' ').replace('\n', ' ').trim();
        return phrase.replaceAll("[.!?]+$", "").trim();
    }

    // -----------------------------------------------------------------------
    // Semantic Tags
    // -----------------------------------------------------------------------

    private List<String> buildSemanticTags(
            CampaignDialogueContext ctx, String publicness,
            Map<String, String> magnitudes, SimAgent speaker, CharacterSituation situation) {

        Set<String> tags = new LinkedHashSet<>();

        // Domain
        tags.add("quip.domain.campaign");

        // Publicness
        if (publicness != null) {
            tags.add("quip.frame.publicness." + publicness.toLowerCase(Locale.ROOT));
        }

        // Move
        tags.add("quip.template.move." + convertMoveToTag(ctx.getMove()));

        // Magnitudes >= moderate
        for (Map.Entry<String, String> entry : magnitudes.entrySet()) {
            String band = entry.getValue();
            if ("moderate".equals(band) || "high".equals(band) || "critical".equals(band)) {
                tags.add("quip.magnitude." + toSnakeCase(entry.getKey()) + "." + band);
            }
        }

        // Situation source
        if (situation != null) {
            tags.add("quip.situation.source." + situation.getSource().name());
        }

        // Speaker faction
        if (speaker.getFactionId() != null) {
            String factionSlug = speaker.getFactionId().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
            tags.add("quip.agent.speaker.faction." + factionSlug);
        }

        List<String> sorted = new ArrayList<>(tags);
        Collections.sort(sorted);
        return sorted.stream().limit(MAX_SEMANTIC_TAGS).collect(Collectors.toList());
    }

    /** Converts PascalCase QuipMove to snake_case tag suffix. "PartialReveal" → "partial_reveal". */
    private static String convertMoveToTag(String move) {
        return move.replaceAll("([A-Z])", "_$1")
                   .toLowerCase(Locale.ROOT)
                   .replaceFirst("^_", "");
    }

    /** Converts lowerCamelCase magnitude key to snake_case. */
    private static String toSnakeCase(String camel) {
        return camel.replaceAll("([A-Z])", "_$1").toLowerCase(Locale.ROOT);
    }

    /**
     * Converts an UPPER_SNAKE_CASE, lower_snake_case, or CamelCase string to a human-readable
     * display phrase with spaces and lowercase letters, e.g.
     * "court_scandal" -&gt; "court scandal", "TavernRumor" -&gt; "tavern rumor".
     */
    private static String toDisplayPhrase(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        // Split on underscores and CamelCase word boundaries
        String spaced = raw
            .replaceAll("([A-Z])([A-Z][a-z])", "$1 $2") // e.g. "ABCDef" → "AB Cdef"
            .replaceAll("([a-z])([A-Z])", "$1 $2")       // e.g. "TavernRumor" → "Tavern Rumor"
            .replace('_', ' ');
        return spaced.toLowerCase(Locale.ROOT).trim();
    }

    // -----------------------------------------------------------------------
    // Constraints
    // -----------------------------------------------------------------------

    private Map<String, Object> buildConstraints(CampaignDialogueContext ctx) {
        // Use TreeMap so keys come out sorted alphabetically
        TreeMap<String, Object> map = new TreeMap<>();
        map.put("maxSentences", ctx.getMaxSentences());
        map.put("output", "spoken dialogue only");
        List<String> style = new ArrayList<>(ctx.getStyleHints() != null ? ctx.getStyleHints() : List.of());
        Collections.sort(style);
        map.put("style", style);
        return map;
    }

    // -----------------------------------------------------------------------
    // Request ID
    // -----------------------------------------------------------------------

    private String buildRequestId(WorldSimState state, SimAgent speaker, CampaignDialogueContext ctx) {
        // scopeSlug
        String scopeSlug = ctx.getScopeSlug();
        if (scopeSlug == null || scopeSlug.isBlank()) {
            String locationName = resolveLocationName(state, speaker.getLocationId());
            scopeSlug = locationName.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
            if (scopeSlug.length() > 20) scopeSlug = scopeSlug.substring(0, 20);
            if (scopeSlug.isBlank()) scopeSlug = "unknown";
        }

        // move-kebab: "PartialReveal" → "partial-reveal"
        String moveKebab = ctx.getMove().replaceAll("([A-Z])", "-$1")
                                        .toLowerCase(Locale.ROOT)
                                        .replaceFirst("^-", "");

        String suffix = ctx.getRequestSuffix();
        if (suffix == null || suffix.isBlank()) {
            suffix = deterministicSuffix(ctx);
        }

        return "campaign." + scopeSlug + "." + moveKebab + "." + suffix;
    }

    private String deterministicSuffix(CampaignDialogueContext ctx) {
        String material = String.join("\u001f",
                String.valueOf(ctx.getSpeakerId()), String.valueOf(ctx.getListenerId()),
                String.valueOf(ctx.getMove()), String.valueOf(ctx.getSituationId()),
                String.valueOf(ctx.getIncidentId()), String.valueOf(ctx.getPressureId()),
                String.valueOf(ctx.getRumorId()), String.valueOf(ctx.getRecentDialogue()),
                String.valueOf(ctx.getAdditionalRequiredFacts()),
                String.valueOf(ctx.getAdditionalForbiddenFacts()));
        return UUID.nameUUIDFromBytes(material.getBytes(StandardCharsets.UTF_8))
                .toString().replace("-", "").substring(0, 12);
    }

    // -----------------------------------------------------------------------
    // Location resolution
    // -----------------------------------------------------------------------

    private String resolveLocationName(WorldSimState state, String locationId) {
        if (locationId == null) return "unknown";
        // Check settlements first
        SimSettlement settlement = state.getSettlements().get(locationId);
        if (settlement != null && settlement.getName() != null) return settlement.getName();
        // Try resolving by region
        SimRegion region = state.getRegions().get(locationId);
        if (region != null && region.getName() != null) return region.getName();
        // Fallback
        return locationId;
    }

    private SimRegion resolveRegion(WorldSimState state, String locationId) {
        if (locationId == null) return null;
        // Direct region lookup
        SimRegion region = state.getRegions().get(locationId);
        if (region != null) return region;
        // Check if locationId is a settlement, and get its region
        SimSettlement settlement = state.getSettlements().get(locationId);
        if (settlement != null && settlement.getRegionId() != null) {
            return state.getRegions().get(settlement.getRegionId());
        }
        return null;
    }

    // -----------------------------------------------------------------------
    // Anchor resolution
    // -----------------------------------------------------------------------

    private CharacterSituation resolveSituation(WorldSimState state, CampaignDialogueContext ctx) {
        if (ctx.getSituationId() != null) {
            return state.getActiveSituations().stream()
                .filter(s -> ctx.getSituationId().equals(s.getId()))
                .findFirst().orElse(null);
        }
        return null;
    }

    private ObservableIncident resolveIncident(WorldSimState state, CampaignDialogueContext ctx) {
        if (ctx.getIncidentId() != null) {
            return state.getActiveIncidents().stream()
                .filter(i -> ctx.getIncidentId().equals(i.getId()))
                .findFirst().orElse(null);
        }
        return null;
    }

    private PressurePacket resolvePressure(WorldSimState state, CampaignDialogueContext ctx) {
        if (ctx.getPressureId() != null) {
            return state.getPressurePackets().stream()
                .filter(p -> ctx.getPressureId().equals(p.getId()))
                .findFirst().orElse(null);
        }
        return null;
    }

    private Rumor resolveRumor(WorldSimState state, CampaignDialogueContext ctx) {
        if (ctx.getRumorId() != null) {
            return state.getRumors().get(ctx.getRumorId());
        }
        return null;
    }

    private RumorBelief resolveRumorBelief(WorldSimState state, CampaignDialogueContext ctx, String speakerId) {
        if (ctx.getRumorId() == null) return null;
        Map<String, RumorBelief> beliefs = state.getRumorBeliefs().get(speakerId);
        if (beliefs == null) return null;
        return beliefs.get(ctx.getRumorId());
    }

    // -----------------------------------------------------------------------
    // Utility
    // -----------------------------------------------------------------------

    private <T> List<T> trimToLast(List<T> list, int max) {
        if (list.size() <= max) return list;
        return list.subList(list.size() - max, list.size());
    }

    // toDisplayPhrase is defined above near line 591
}
