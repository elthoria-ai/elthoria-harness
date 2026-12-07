package ai.elthoria.services.agent;

import org.springframework.stereotype.Service;
import java.util.List;

/** Service for activating lorebook entries based on context. */
@Service
public class LorebookActivationService {

    public static class ActivatedEntry {
        public Long lorebookId;
        public String lorebookName;
        public Long entryId;
        public String entryKeys;
        public String keys;
        public String content;
        public String position;
        public int insertionOrder;

        public ActivatedEntry(String keys, String content, int insertionOrder) {
            this.keys = keys;
            this.content = content;
            this.insertionOrder = insertionOrder;
        }

        public Long getLorebookId() { return lorebookId; }
        public String getLorebookName() { return lorebookName; }
        public Long getEntryId() { return entryId; }
        public String getEntryKeys() { return entryKeys; }
        public String getContent() { return content; }
        public String getPosition() { return position; }
        public int getInsertionOrder() { return insertionOrder; }
    }

    public List<ActivatedEntry> activateEntries(Long campaignId, Long characterId,
                                                 Long chatSessionId, List<?> messages,
                                                 int messageIndex) {
        return List.of();
    }
}
