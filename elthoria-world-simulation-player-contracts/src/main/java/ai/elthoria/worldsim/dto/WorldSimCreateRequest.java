package ai.elthoria.worldsim.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorldSimCreateRequest {

    private String name;

    private String seed;

    /** StoryFirst | Balanced | HostileWorld | CruelWorld */
    @Builder.Default
    private String difficultyPreset = "Balanced";

    @Builder.Default
    private int maxAgents = 60;

    @Builder.Default
    private boolean writeJournal = true;

    /** Generate a world map through the existing generator when the game has none. */
    @Builder.Default
    private boolean generateWorldMap = true;

    /**
     * Start with an empty world: no map seeding, no campaign overlay, no generated
     * fill — just the polity shell and the party. Everything else is added manually
     * (Builder tab, /entities API, or MCP tools).
     */
    @Builder.Default
    private boolean blankCanvas = false;

    /** Maintain a campaign-scoped "Living World" lorebook refreshed after every advance. */
    @Builder.Default
    private boolean writeLore = true;

    /**
     * Auto-promote the campaign's story NPCs into sim agents without requiring
     * NpcAgent registration: NPCs with an NPC_BACKGROUND journal entry (backstory
     * NPCs), a world status earned in this game, or a companion/character-sheet
     * flag plus journal presence blend into the seeded world; plain bestiary
     * statblocks stay out.
     */
    @Builder.Default
    private boolean includeStoryNpcs = true;

    /** PEACEFUL | BALANCED | WAR_TORN | EXPLORATION | POST_APOCALYPTIC | MYTHIC | GRIM_DARK | FRONTIER */
    private String worldTheme;

    @Builder.Default
    private int mapWidth = 30;

    @Builder.Default
    private int mapHeight = 20;

    /** Optional partial GameSettings values merged over the preset. */
    private Map<String, Object> settingsOverrides;
}
