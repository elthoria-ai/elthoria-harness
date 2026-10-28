package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.*;
import ai.elthoria.models.Buff;
import ai.elthoria.models.BuffType;
import ai.elthoria.models.UnifiedBonus;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode
public class BuffDTO {
    private long id;
    private String name;
    private String description;
    @JsonManagedReference("buff-effects")
    private List<UnifiedBonusDTO> effects;
    private int duration;
    private BuffType buffType;
    
    public Buff mapToEntity(boolean includeIds) {
        // First create the Buff entity
        Buff buff = Buff.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .description(this.description)
                .duration(this.duration)
                .buffType(this.buffType != null ? this.buffType : BuffType.UNSPECIFIED)
                .build();
        
        // Then map effects and set parent reference to avoid circular reference
        if (this.effects != null) {
            List<UnifiedBonus> mappedEffects = new ArrayList<>();
            for (UnifiedBonusDTO effectDTO : this.effects) {
                UnifiedBonus effect = effectDTO.mapToEntity(includeIds);
                // Set the parent buff reference after mapping
                effect.setBuff(buff);
                mappedEffects.add(effect);
            }
            buff.setEffects(mappedEffects);
        } else {
            buff.setEffects(new ArrayList<>());
        }
        
        buff.updateRelationships();
        return buff;
    }

    public Buff mapToEntity() {
        return mapToEntity(true);
    }

    public void updateRelationships() {
        if(this.effects != null) {
            this.effects.forEach(effect -> effect.setBuff(this));
        }
    }

    /**
     * Returns true if this is a debuff/negative effect based on its type.
     */
    public boolean isDebuff() {
        return buffType != null && buffType.isNegative();
    }

    /**
     * Returns true if this is a buff/positive effect based on its type.
     */
    public boolean isBuff() {
        return buffType != null && buffType.isPositive();
    }
}
