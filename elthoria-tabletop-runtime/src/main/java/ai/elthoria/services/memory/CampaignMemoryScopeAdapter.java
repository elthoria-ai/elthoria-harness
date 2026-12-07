package ai.elthoria.services.memory;

import ai.elthoria.config.KompileProperties;
import ai.elthoria.memory.CampaignMemoryScopePort;
import ai.elthoria.models.Game;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.services.KompileClientService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

/** Resolves and, when configured, lazily provisions one Kompile fact sheet per campaign. */
@Slf4j
@Service
public class CampaignMemoryScopeAdapter implements CampaignMemoryScopePort {

    private final GameRepository games;
    private final KompileClientService client;
    private final KompileProperties properties;
    private final Object[] campaignLocks = createLocks(64);

    public CampaignMemoryScopeAdapter(
            GameRepository games,
            KompileClientService client,
            KompileProperties properties) {
        this.games = games;
        this.client = client;
        this.properties = properties;
    }

    @Override
    public OptionalLong factSheetIdForCampaign(long campaignId) {
        if (!properties.isMemoryEnabled() || !client.isAvailable()) {
            return OptionalLong.empty();
        }
        // Remote provisioning is serialized only within one campaign. Other campaigns do not
        // wait, and no database transaction remains open across network calls.
        synchronized (lockFor(campaignId)) {
            Game game = games.findById(campaignId).orElse(null);
            if (game == null) {
                return OptionalLong.empty();
            }
            if (game.getKompileFactSheetId() != null && game.getKompileFactSheetId() > 0) {
                return OptionalLong.of(game.getKompileFactSheetId());
            }
            if (game.getKompileFactSheetId() != null) {
                log.warn("Ignoring invalid global Kompile memory scope {} for campaign {}",
                        game.getKompileFactSheetId(), campaignId);
            }
            if (!properties.isMemoryAutoCreateFactSheet()) {
                return OptionalLong.empty();
            }

            String scopeName = scopeName(campaignId);
            Long factSheetId = findExistingScope(scopeName);
            if (factSheetId == null) {
                Map<String, Object> created = client.createFactSheet(
                        scopeName,
                        "AI game-master memory for Elthoria campaign " + campaignId
                                + " (" + game.getName() + ")");
                factSheetId = extractId(created);
                if (factSheetId == null) {
                    // Another process may have created the stable name concurrently, or the
                    // response may have been lost after a successful remote commit.
                    factSheetId = findExistingScope(scopeName);
                }
            }
            if (factSheetId == null) {
                log.warn("Unable to provision Kompile memory for campaign {}", campaignId);
                return OptionalLong.empty();
            }

            game.setKompileFactSheetId(factSheetId);
            games.save(game);
            log.info("Linked campaign {} to Kompile fact sheet {}", campaignId, factSheetId);
            return OptionalLong.of(factSheetId);
        }
    }

    private Long findExistingScope(String scopeName) {
        List<Map<String, Object>> factSheets = client.listFactSheets();
        for (Map<String, Object> factSheet : factSheets) {
            Object name = factSheet.get("name");
            if (name != null && scopeName.equals(String.valueOf(name))) {
                Long id = extractId(factSheet);
                if (id != null) {
                    return id;
                }
            }
        }
        return null;
    }

    private Long extractId(Map<String, Object> response) {
        if (response == null) {
            return null;
        }
        Object id = response.get("id");
        if (!(id instanceof Number)) {
            id = response.get("factSheetId");
        }
        if (id instanceof Number number && number.longValue() > 0) {
            return number.longValue();
        }
        if (id instanceof String text) {
            try {
                long parsed = Long.parseLong(text);
                return parsed > 0 ? parsed : null;
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String scopeName(long campaignId) {
        return "elthoria-campaign-" + campaignId;
    }

    private Object lockFor(long campaignId) {
        return campaignLocks[Math.floorMod(Long.hashCode(campaignId), campaignLocks.length)];
    }

    private static Object[] createLocks(int count) {
        Object[] locks = new Object[count];
        java.util.Arrays.setAll(locks, ignored -> new Object());
        return locks;
    }
}
