package ai.elthoria.services;

import ai.elthoria.models.npc.NPC;
import ai.elthoria.models.Location;
import ai.elthoria.models.Thread;
import ai.elthoria.repositories.LocationRepository;
import ai.elthoria.repositories.ThreadRepository;
import ai.elthoria.repositories.NPCRepository;
import ai.elthoria.worldsim.event.LocationWorldStatusChangedEvent;
import ai.elthoria.worldsim.event.NpcWorldStatusChangedEvent;
import ai.elthoria.worldsim.event.ThreadStatusChangedEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class WorldStateService {
    @Autowired
    private NPCRepository npcRepository;

    @Autowired
    private LocationRepository locationRepository;

    @Autowired
    private ThreadRepository threadRepository;

    // Status changes must reach running world sims and the journal; every update method below
    // publishes its status event so all callers (REST, MCP tools, combat cascade) trigger the flow.
    @Autowired
    private ApplicationEventPublisher eventPublisher;

    public Map<String, Object> getWorldState() {
        Map<String, Object> state = new LinkedHashMap<>();

        List<Map<String, Object>> npcStates = npcRepository.findAll().stream()
                .filter(npc -> npc.getWorldStatus() != null && !npc.getWorldStatus().isEmpty())
                .map(npc -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", npc.getId());
                    m.put("name", npc.getName());
                    m.put("worldStatus", npc.getWorldStatus());
                    m.put("type", npc.getType());
                    return m;
                })
                .collect(Collectors.toList());
        state.put("npcs", npcStates);

        List<Map<String, Object>> locationStates = locationRepository.findAll().stream()
                .filter(loc -> loc.getWorldStatus() != null && !loc.getWorldStatus().isEmpty())
                .map(loc -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", loc.getId());
                    m.put("name", loc.getName());
                    m.put("worldStatus", loc.getWorldStatus());
                    m.put("type", loc.getType());
                    return m;
                })
                .collect(Collectors.toList());
        state.put("locations", locationStates);

        List<Map<String, Object>> threadStates = threadRepository.findAll().stream()
                .map(thread -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", thread.getId());
                    m.put("name", thread.getName());
                    m.put("status", thread.getStatus());
                    m.put("description", thread.getDescription());
                    return m;
                })
                .collect(Collectors.toList());
        state.put("threads", threadStates);

        return state;
    }

    public NPC updateNPCWorldStatus(Long npcId, String status) {
        NPC npc = npcRepository.findById(npcId).orElse(null);
        if (npc != null) {
            npc.setWorldStatus(status);
            NPC saved = npcRepository.save(npc);
            eventPublisher.publishEvent(new NpcWorldStatusChangedEvent(npcId, status));
            return saved;
        }
        return null;
    }

    public Location updateLocationWorldStatus(Long locationId, String status) {
        Location location = locationRepository.findById(locationId).orElse(null);
        if (location != null) {
            location.setWorldStatus(status);
            Location saved = locationRepository.save(location);
            eventPublisher.publishEvent(new LocationWorldStatusChangedEvent(locationId, location.getName(), status));
            return saved;
        }
        return null;
    }

    public Thread updateThreadStatus(Long threadId, String status) {
        Thread thread = threadRepository.findById(threadId).orElse(null);
        if (thread != null) {
            thread.setStatus(status);
            Thread saved = threadRepository.save(thread);
            eventPublisher.publishEvent(new ThreadStatusChangedEvent(threadId, thread.getName(), status, thread.getGameId()));
            return saved;
        }
        return null;
    }

    public String formatWorldStateForContext() {
        Map<String, Object> state = getWorldState();
        StringBuilder sb = new StringBuilder();
        sb.append("## Current World State\n\n");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> npcs = (List<Map<String, Object>>) state.get("npcs");
        if (!npcs.isEmpty()) {
            sb.append("### NPC Status\n");
            for (Map<String, Object> npc : npcs) {
                sb.append("- **").append(npc.get("name")).append("**: ")
                  .append(npc.get("worldStatus")).append("\n");
            }
            sb.append("\n");
        }

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> locations = (List<Map<String, Object>>) state.get("locations");
        if (!locations.isEmpty()) {
            sb.append("### Location Status\n");
            for (Map<String, Object> loc : locations) {
                sb.append("- **").append(loc.get("name")).append("**: ")
                  .append(loc.get("worldStatus")).append("\n");
            }
            sb.append("\n");
        }

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> threads = (List<Map<String, Object>>) state.get("threads");
        if (!threads.isEmpty()) {
            sb.append("### Active Threads & Quests\n");
            for (Map<String, Object> thread : threads) {
                sb.append("- **").append(thread.get("name")).append("** (")
                  .append(thread.get("status")).append("): ")
                  .append(thread.get("description")).append("\n");
            }
            sb.append("\n");
        }

        return sb.toString();
    }
}
