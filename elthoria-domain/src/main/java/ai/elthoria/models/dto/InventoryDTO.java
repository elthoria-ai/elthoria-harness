package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InventoryDTO {
    private long id;
    @JsonManagedReference("inventory-item")
    private List<InventoryItemDTO> items;
    private double totalWeight;
    private int silverPieces;
    private int copperPieces;
    private int maxWeight;
    private int gold;


    public ai.elthoria.models.items.Inventory mapToEntity(boolean includeIds) {
        return InventoryMapper.toEntity(this, includeIds);
    }

    public ai.elthoria.models.items.Inventory mapToEntity() {
        return InventoryMapper.toEntity(this, true);
    }
}
