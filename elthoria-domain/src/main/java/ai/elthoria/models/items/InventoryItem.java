package ai.elthoria.models.items;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.dto.InventoryItemDTO;

import javax.persistence.*;
import java.util.Objects;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class InventoryItem {
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch = FetchType.EAGER, cascade = {CascadeType.MERGE})
    @JoinColumn(name = "item_id")
    private Item item;

    @Column(name = "quantity")
    private int quantity;

    @Column(name = "equipped")
    private boolean equipped;

    @ManyToOne(fetch = FetchType.EAGER, cascade = {CascadeType.MERGE})
    @JoinColumn(name = "inventory_id")
    private Inventory inventory;

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;

    }

    public void setItem(Item item) {
        this.item = item;
    }


    public InventoryItemDTO mapToDTO() {
        return mapToDTO(true);
    }

    public InventoryItemDTO mapToDTO(boolean includeIds) {
        return InventoryItemDTO.builder()
                .id(includeIds ? this.id : 0)
                .item(this.item != null ? this.item.mapToDTO(includeIds) : null)
                .quantity(this.quantity)
                .equipped(this.equipped)
                .build();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InventoryItem that = (InventoryItem) o;
        return id == that.id && 
               quantity == that.quantity && 
               equipped == that.equipped && 
               Objects.equals(item, that.item);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, item, quantity, equipped);
    }
}
