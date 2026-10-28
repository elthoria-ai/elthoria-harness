package ai.elthoria.models.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ScaleNPCRequest {
    private int targetCR;
    private boolean isPrimaryCaster;
    private String primaryAttribute;
    private int hitDieSize;
    private Double hpPerHitDie;
}