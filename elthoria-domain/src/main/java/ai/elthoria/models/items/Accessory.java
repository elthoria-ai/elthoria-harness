package ai.elthoria.models.items;

import lombok.*;
import lombok.experimental.SuperBuilder;
import ai.elthoria.models.dto.AccessoryDTO;
import ai.elthoria.models.dto.UnifiedBonusDTO;

import javax.persistence.*;
import java.util.HashSet;
import java.util.stream.Collectors;

@Entity
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@DiscriminatorValue("ACCESSORY")
public class Accessory extends Item {
    @Enumerated(EnumType.STRING)
    private AccessoryType accessoryType;



    public AccessoryDTO mapToDTO(boolean includeIds) {
        AccessoryDTO ret = AccessoryDTO.builder()
                .id( includeIds ? this.getId() : 0)
                .name(this.getName())
                .dtype("ACCESSORY")
                .bonuses(this.bonuses != null ? this.bonuses.stream()
                        .map(input -> input.mapToDTO(includeIds))
                        .collect(Collectors.toSet()) : new HashSet<>())
                .description(this.getDescription())
                .accessoryType(this.getAccessoryType())
                .weight(this.getWeight())
                .build();
        for(UnifiedBonusDTO bonus : ret.getBonuses()) {
            bonus.setItem(ret);
        }
        return ret;
    }

    public AccessoryDTO mapToDTO() {
        return mapToDTO(true);
    }
}