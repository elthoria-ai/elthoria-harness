package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.*;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.items.Accessory;
import ai.elthoria.models.items.Armor;
import ai.elthoria.models.items.Item;
import ai.elthoria.models.items.Weapon;

import java.util.*;
import java.util.stream.Collectors;

@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "dtype"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = WeaponDTO.class, name = "WEAPON"),
        @JsonSubTypes.Type(value = ArmorDTO.class, name = "ARMOR"),
        @JsonSubTypes.Type(value = AccessoryDTO.class, name = "ACCESSORY"),
        @JsonSubTypes.Type(value = ItemDTO.class, name = "Item"),
        @JsonSubTypes.Type(value = ItemDTO.class, name = "ITEM")
})
public class ItemDTO {
    private long id;
    private String name;
    private String description;
    private int weight;
    private int itemValue;
    private String rarity;
    @JsonManagedReference("item-bonus")
    private Set<UnifiedBonusDTO> bonuses;
    private String type;
    private String dtype;
    @JsonManagedReference("item-inventory")
    private Set<InventoryItemDTO> inventoryItems;

    public String getDtype() {
        return dtype;
    }

    public void setDtype(String dtype) {
        this.dtype = dtype;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getWeight() { return weight; }
    public void setWeight(int weight) { this.weight = weight; }
    public int getItemValue() { return itemValue; }
    public void setItemValue(int itemValue) { this.itemValue = itemValue; }
    public String getRarity() { return rarity; }
    public void setRarity(String rarity) { this.rarity = rarity; }
    public Set<UnifiedBonusDTO> getBonuses() { return bonuses; }
    public void setBonuses(Set<UnifiedBonusDTO> bonuses) { this.bonuses = bonuses; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public void updateTypeForSerialization() {
        //note we update dtype here which isn't saved normally
        //we also update type simultaneously for consistency
        if(this instanceof WeaponDTO) {
            this.dtype = "WEAPON";
            this.type = "WEAPON";
        } else if(this instanceof ArmorDTO) {
            this.dtype = "ARMOR";
            this.type = "ARMOR";
        } else if(this instanceof AccessoryDTO) {
            this.dtype = "ACCESSORY";
            this.type = "ACCESSORY";
        } else {
            this.dtype = "ITEM";
            this.type = "ITEM";
        }
        if(bonuses != null) {
            for(UnifiedBonusDTO bonus : bonuses) {
                bonus.setItem(this);
            }
        }
    }

    public Item mapToEntity() {
        return mapToEntity(true);
    }

    public Item mapToEntity(boolean includeIds) {
        if(this.dtype == null) {
            if(this instanceof ArmorDTO) {
                this.dtype = "ARMOR";
            } else if(this instanceof WeaponDTO) {
                this.dtype = "WEAPON";
            } else if(this instanceof AccessoryDTO) {
                this.dtype = "ACCESSORY";
            } else {
                this.dtype = "ITEM";
            }
        }
        
        Item item;
        
        // Create the appropriate item type
        if (this.getDtype() == null) {
            item = Item.builder()
                    .id(includeIds ? this.getId() : 0)
                    .name(this.getName())
                    .description(this.getDescription())
                    .weight(this.getWeight())
                    .itemValue(this.getItemValue())
                    .rarity(this.getRarity())
                    .dtype(this.getDtype())
                    .build();
        } else {
            switch (this.getDtype()) {
                case "WEAPON":
                    return ((WeaponDTO) this).mapToEntity(includeIds);
                case "ARMOR":
                    return ((ArmorDTO) this).mapToEntity(includeIds);
                case "ACCESSORY":
                    return ((AccessoryDTO) this).mapToEntity(includeIds);
                default:
                    item = Item.builder()
                            .id(includeIds ? this.getId() : 0)
                            .name(this.getName())
                            .description(this.getDescription())
                            .weight(this.getWeight())
                            .itemValue(this.getItemValue())
                            .rarity(this.getRarity())
                            .dtype(this.getDtype())
                            .build();
            }
        }
        
        // Map bonuses and set parent reference to avoid circular reference
        if (this.getBonuses() != null) {
            Set<UnifiedBonus> mappedBonuses = new HashSet<>();
            for (UnifiedBonusDTO bonusDTO : this.getBonuses()) {
                UnifiedBonus bonus = bonusDTO.mapToEntity(includeIds);
                // Set the parent item reference after mapping
                bonus.setItem(item);
                mappedBonuses.add(bonus);
            }
            item.setBonuses(mappedBonuses);
        } else {
            item.setBonuses(new HashSet<>());
        }
        
        return item;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ItemDTO itemDTO = (ItemDTO) o;
        return weight == itemDTO.weight &&
                itemValue == itemDTO.itemValue &&
                Objects.equals(id, itemDTO.id) &&
                Objects.equals(name, itemDTO.name) &&
                Objects.equals(description, itemDTO.description) &&
                Objects.equals(rarity, itemDTO.rarity) &&
                Objects.equals(type, itemDTO.type) &&
                Objects.equals(dtype, itemDTO.dtype);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, description, weight, itemValue, rarity, type, dtype);
    }

    @Override
    public String toString() {
        return "ItemDTO{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", weight=" + weight +
                ", itemValue=" + itemValue +
                ", rarity='" + rarity + '\'' +
                ", type='" + type + '\'' +
                ", dtype='" + dtype + '\'' +
                '}';
    }
}
