package ai.elthoria.worldsim.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Free-text lore submitted for extraction into world-sim entities and relations. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoreIntakeRequest {
    private String text;
}
