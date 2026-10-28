package ai.elthoria.models.dto.npc;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DefenseDTO {
    private int ac;  // Base AC (parsed from CSV string)
    private int touchAc;
    private int flatFootedAc;
    private String hp;
    private int fortitudeSave;  // Integer save value
    private int reflexSave;  // Integer save value
    private int willSave;  // Integer save value

    @Builder.Default
    private String damageReduction = "";

    @Builder.Default
    private String immunities = "";

    @Builder.Default
    private String resistances = "";

    @Builder.Default
    private String vulnerabilities = "";
}