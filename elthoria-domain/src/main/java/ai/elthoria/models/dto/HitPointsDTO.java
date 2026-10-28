package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HitPointsDTO {
    private int currentHp;
    private Integer maxHp;

    public HitPointsDTO(int currentHp) {
        this.currentHp = currentHp;
    }
}
