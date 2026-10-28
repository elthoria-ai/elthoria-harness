package ai.elthoria.models.dto.npc;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OffenseDTO {
    private int speed;

    @Builder.Default
    private List<AttackDTO> meleeAttacks = new ArrayList<>();

    @Builder.Default
    private List<AttackDTO> rangedAttacks = new ArrayList<>();

    @Builder.Default
    private List<SpellDTO> spells = new ArrayList<>();

    @Builder.Default
    private List<String> specialAttacks = new ArrayList<>();
}