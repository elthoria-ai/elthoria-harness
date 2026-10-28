package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Objects;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InventoryItemDTO {
    private long id;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InventoryItemDTO that = (InventoryItemDTO) o;
        return id == that.id && quantity == that.quantity && equipped == that.equipped && Objects.equals(item, that.item);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, item, quantity, equipped);
    }

    @JsonSubTypes({
            @JsonSubTypes.Type(value = WeaponDTO.class, name = "WEAPON"),
            @JsonSubTypes.Type(value = ArmorDTO.class, name = "ARMOR"),
            @JsonSubTypes.Type(value = AccessoryDTO.class, name = "ACCESSORY")
    })
    @JsonBackReference("item-inventory")
    private ItemDTO item;
    private int quantity;
    private boolean equipped;
    @JsonBackReference("inventory-item")
    private InventoryDTO inventory;


    public ai.elthoria.models.items.InventoryItem mapToEntity(boolean includeIds) {
        return InventoryMapper.toEntity(this, includeIds);
    }

    public ai.elthoria.models.items.InventoryItem mapToEntity() {
        return InventoryMapper.toEntity(this, true);
    }
}