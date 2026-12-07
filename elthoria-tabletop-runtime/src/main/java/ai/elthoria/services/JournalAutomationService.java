package ai.elthoria.services;

import ai.elthoria.models.JournalEntry;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.repositories.JournalEntryRepository;
import ai.elthoria.repositories.NPCRepository;
import ai.elthoria.worldsim.event.NpcWorldStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Listens for world-state change events and automatically creates {@code [Fact]} journal
 * entries so GMs have a narrative record of significant in-world events.
 *
 * <p>Deduplication: if an identical-title entry for the same NPC was created within the
 * last 5 minutes, the entry is skipped to prevent double-firing (e.g., in retried requests
 * or event replays).</p>
 *
 * <p>Title format: {@code [Fact] <npcName> — <status>}</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JournalAutomationService {

    /** Deduplication window: entries with the same title within this duration are skipped. */
    static final int DEDUP_WINDOW_MINUTES = 5;

    private final NPCRepository npcRepository;
    private final JournalEntryRepository journalEntryRepository;

    /**
     * Reacts to an NPC world-status change by creating a {@code [Fact]} journal entry.
     *
     * @param event the status-change event carrying the NPC id and new status
     */
    @EventListener
    @Transactional
    public void onNpcStatusChanged(NpcWorldStatusChangedEvent event) {
        try {
            NPC npc = npcRepository.findById(event.npcId()).orElse(null);
            if (npc == null) {
                log.warn("JournalAutomationService: NPC {} not found — skipping journal entry", event.npcId());
                return;
            }

            String title = buildTitle(npc.getName(), event.status());

            // Deduplication: skip if we already created the same entry in the last DEDUP_WINDOW_MINUTES
            LocalDateTime cutoff = LocalDateTime.now().minusMinutes(DEDUP_WINDOW_MINUTES);
            List<JournalEntry> recent = journalEntryRepository
                    .findByNpcIdAndTitleAndCreatedAtAfter(event.npcId(), title, cutoff);
            if (!recent.isEmpty()) {
                log.debug("JournalAutomationService: duplicate [Fact] entry for NPC {} ('{}') — skipping",
                        event.npcId(), title);
                return;
            }

            JournalEntry entry = JournalEntry.builder()
                    .title(title)
                    .content(buildContent(npc.getName(), event.status()))
                    .entryType(JournalEntry.EntryType.NPC_NOTES)
                    .npcId(event.npcId())
                    .build();

            journalEntryRepository.save(entry);
            log.info("JournalAutomationService: created [Fact] journal entry for NPC {} — '{}'",
                    event.npcId(), title);

        } catch (RuntimeException e) {
            log.warn("JournalAutomationService: failed to create journal entry for NPC {}: {}",
                    event.npcId(), e.getMessage());
        }
    }

    /**
     * Builds the standardised {@code [Fact]} title.
     *
     * @param npcName the NPC's name
     * @param status  the new world status (e.g., "dead")
     * @return title string in the form {@code [Fact] <npcName> — <status>}
     */
    static String buildTitle(String npcName, String status) {
        return "[Fact] " + npcName + " — " + status;
    }

    private static String buildContent(String npcName, String status) {
        return npcName + " is now " + status + ".";
    }
}
