package ai.elthoria.models.dto;

import java.util.List;

/** Result of a Mythic GME scene start roll, extended with scene-test outcome fields. */
public class SceneStartResult {
    public final List<String> locationDescriptors;
    public final List<String> smells;
    public final List<String> sounds;
    public final List<String> terrainDescriptors;
    public final List<String> dungeonDescriptors;
    public final List<String> scavengingResults;

    // Scene test result fields (Mythic GME scene test)
    public final boolean sceneAltered;
    public final boolean sceneInterrupted;
    public final String sceneAlteration;   // non-null when sceneAltered=true
    public final String eventFocus;        // non-null when sceneInterrupted=true
    public final String eventAction;       // non-null when sceneInterrupted=true
    public final String eventSubject;      // non-null when sceneInterrupted=true

    /** Legacy constructor — scene test fields default to false/null. */
    public SceneStartResult(List<String> locationDescriptors, List<String> smells,
                             List<String> sounds, List<String> terrainDescriptors,
                             List<String> dungeonDescriptors, List<String> scavengingResults) {
        this(locationDescriptors, smells, sounds, terrainDescriptors, dungeonDescriptors,
                scavengingResults, false, false, null, null, null, null);
    }

    /** Full constructor including Mythic scene-test outcome. */
    public SceneStartResult(List<String> locationDescriptors, List<String> smells,
                             List<String> sounds, List<String> terrainDescriptors,
                             List<String> dungeonDescriptors, List<String> scavengingResults,
                             boolean sceneAltered, boolean sceneInterrupted,
                             String sceneAlteration,
                             String eventFocus, String eventAction, String eventSubject) {
        this.locationDescriptors = locationDescriptors;
        this.smells = smells;
        this.sounds = sounds;
        this.terrainDescriptors = terrainDescriptors;
        this.dungeonDescriptors = dungeonDescriptors;
        this.scavengingResults = scavengingResults;
        this.sceneAltered = sceneAltered;
        this.sceneInterrupted = sceneInterrupted;
        this.sceneAlteration = sceneAlteration;
        this.eventFocus = eventFocus;
        this.eventAction = eventAction;
        this.eventSubject = eventSubject;
    }
}
