package ai.elthoria.models.items;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.*;
import lombok.experimental.SuperBuilder;
import ai.elthoria.models.BonusDice;
import ai.elthoria.models.Game;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.dto.ItemDTO;

import javax.persistence.*;
import org.hibernate.annotations.BatchSize;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "dtype")
@EqualsAndHashCode(exclude = {"bonuses", "inventoryItems"})
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "dtype",
    defaultImpl = Item.class
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = Weapon.class, name = "WEAPON"),
    @JsonSubTypes.Type(value = Armor.class, name = "ARMOR"),
    @JsonSubTypes.Type(value = Shield.class, name = "SHIELD"),
    @JsonSubTypes.Type(value = Accessory.class, name = "ACCESSORY"),
    @JsonSubTypes.Type(value = Item.class, name = "ITEM")
})
public class Item {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    protected Game game;

    protected String name;

    @Column(columnDefinition = "TEXT")
    protected String description;
    protected int weight;
    protected int itemValue;
    protected String rarity;
    @Column(name = "dtype", insertable = false, updatable = false)
    protected String dtype;

    @Builder.Default
    @OneToMany(mappedBy = "item", orphanRemoval = true, cascade = CascadeType.ALL)
    @BatchSize(size = 50)
    protected Set<UnifiedBonus> bonuses = new HashSet<>();

    @OneToMany(mappedBy = "item", cascade = CascadeType.REMOVE, orphanRemoval = true, fetch = FetchType.LAZY)
    protected Set<InventoryItem> inventoryItems = new HashSet<>();

    public void updateReferences() {
        if(bonuses != null) {
            // Create a new list to avoid ConcurrentModificationException
            List<UnifiedBonus> bonusList = new ArrayList<>(bonuses);
            for (UnifiedBonus bonus : bonusList) {
                if(bonus != null) {
                    bonus.setItem(this);
                }

                if(bonus.getBonusDice() != null) {
                    for (BonusDice dice : bonus.getBonusDice()) {
                        dice.updateRelationships();
                    }
                }
            }
        }

        if(inventoryItems != null) {
            // Create a new list for inventory items too, to be safe
            List<InventoryItem> inventoryList = new ArrayList<>(inventoryItems);
            for (InventoryItem inventoryItem : inventoryList) {
                if(inventoryItem != null) {
                    inventoryItem.setItem(this);
                }
            }
        }
    }

    public ItemDTO mapToDTO() {
        return mapToDTO(true);
    }

    public ItemDTO mapToDTO(boolean includeIds) {
        if(this.dtype == null) {
            if(this instanceof Shield) {
                this.dtype = "SHIELD";
            } else if(this instanceof Armor) {
                this.dtype = "ARMOR";
            } else if(this instanceof Weapon) {
                this.dtype = "WEAPON";
            } else if(this instanceof Accessory) {
                this.dtype = "ACCESSORY";
            } else {
                this.dtype = "ITEM";
            }
        }

        switch (this.dtype) {
            case "WEAPON":
                return ((Weapon) this).mapToDTO(includeIds);
            case "SHIELD":
            case "ARMOR":
                return ((Armor) this).mapToDTO(includeIds);
            case "ACCESSORY":
                return ((Accessory) this).mapToDTO(includeIds);
            default:
                ItemDTO.ItemDTOBuilder builder = ItemDTO.builder()
                    .name(this.name)
                    .description(this.description)
                    .weight(this.weight)
                    .itemValue(this.itemValue)
                    .rarity(this.rarity)
                    .dtype(this.dtype)
                    .bonuses(this.bonuses != null ?
                            this.bonuses.stream()
                                    .map(bonus -> bonus.mapToDTO(includeIds))
                                    .collect(Collectors.toSet()) :
                            new HashSet<>());

                if (includeIds) {
                    builder.id(this.id);
                }

                return builder.build();
        }
    }
}
