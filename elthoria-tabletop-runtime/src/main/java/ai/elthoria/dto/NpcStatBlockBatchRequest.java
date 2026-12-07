package ai.elthoria.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * Batch request for parsing multiple NPC stat blocks.
 */
public class NpcStatBlockBatchRequest {
    private List<NpcStatBlockInput> statBlocks = new ArrayList<>();

    public List<NpcStatBlockInput> getStatBlocks() {
        return statBlocks;
    }

    public void setStatBlocks(List<NpcStatBlockInput> statBlocks) {
        this.statBlocks = statBlocks;
    }

    public static class NpcStatBlockInput {
        private String name;
        private String statBlockText;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getStatBlockText() {
            return statBlockText;
        }

        public void setStatBlockText(String statBlockText) {
            this.statBlockText = statBlockText;
        }
    }
}
