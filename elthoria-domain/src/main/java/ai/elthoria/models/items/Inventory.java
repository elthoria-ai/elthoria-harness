package ai.elthoria.models.items;

import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.dto.InventoryDTO;
import ai.elthoria.models.dto.InventoryItemDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.*;
import java.util.stream.Collectors;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class Inventory {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @OneToMany(mappedBy = "inventory", orphanRemoval = true, cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @Builder.Default
    private Set<InventoryItem> items = new HashSet<>();

    private int maxWeight;
    private int gold;


    @OneToOne(mappedBy = "inventory", fetch = FetchType.EAGER)
    private RPGCharacter character;

    public InventoryDTO mapToDTO() {
        return mapToDTO(false);
    }

    public InventoryDTO mapToDTO(boolean includeIds) {
        InventoryDTO ret = new InventoryDTO();
        ret.setItems(this.items != null ?
                this.items.stream()
                        .map(item -> item.mapToDTO(includeIds))
                        .collect(Collectors.toList()) :
                new ArrayList<>());
        ret.setTotalWeight(this.getCurrentWeight());
        ret.setMaxWeight(this.maxWeight);
        ret.setGold(this.gold);
        if (includeIds) {
            ret.setId(this.id);
        }
        if(this.items != null) {
            for (InventoryItemDTO item : ret.getItems()) {
                item.setInventory(ret);
            }
        }
        return ret;
    }
    public void addEquippedAccessory(Accessory accessory) {
        for(InventoryItem inventoryItem : items) {
            if(inventoryItem.getItem().getId() == accessory.getId()) {
                inventoryItem.setEquipped(true);
                // Ensure relationship is set both ways
                inventoryItem.setInventory(this);
                // Update references to ensure any bonuses are properly set
                accessory.updateReferences();
            }
        }
    }

    public void addEquippedAccessories(Accessory... accessories) {
        for(InventoryItem inventoryItem : items) {
            for(Accessory accessory : accessories) {
                if(inventoryItem.getItem() != null && inventoryItem.getItem().getId() == accessory.getId()) {
                    inventoryItem.setEquipped(true);
                    // Ensure relationship is set both ways
                    inventoryItem.setInventory(this);
                    // Update references to ensure any bonuses are properly set
                    accessory.updateReferences();
                }
            }
        }
    }

    public void removeEquippedAccessory(Accessory accessory) {
        for(InventoryItem inventoryItem : items) {
            if(inventoryItem.getItem().getId() == accessory.getId()) {
                inventoryItem.setEquipped(false);
            }
        }
    }

    public void removeEquippedAccessories(Accessory... accessories) {
        for(InventoryItem inventoryItem : items) {
            for(Accessory accessory : accessories) {
                if(inventoryItem.getItem().getId() == accessory.getId()) {
                    inventoryItem.setEquipped(false);
                }
            }
        }
    }

    public List<Item> getEquippedItems() {
        return this.items.stream()
                .filter(InventoryItem::isEquipped)
                .map(InventoryItem::getItem)
                .collect(Collectors.toList());
    }

    public List<Accessory> getEquippedAccessories() {
        return this.items.stream()
                .filter(InventoryItem::isEquipped)
                .map(InventoryItem::getItem)
                .filter(item -> item instanceof Accessory)
                .map(item -> (Accessory) item)
                .collect(Collectors.toList());
    }

    public boolean hasItem(Item item) {
        return items.stream()
                .filter(item2 -> item2.getItem() != null)
                .anyMatch(invItem -> invItem.getItem().getId() == item.getId() && invItem.getQuantity() > 0);
    }

    public InventoryItem addItem(Item item, int quantity) {
        InventoryItem newItem = InventoryItem.builder()
                .item(item)
                .inventory(this)  // Set the inventory reference
                .quantity(quantity)
                .build();
        items.add(newItem);
        newItem.setInventory(this);  // Ensure bidirectional relationship
        return newItem;
    }

    public InventoryItem removeItem(Item item, int quantity) {
        InventoryItem existingItem = items.stream()
                .filter(invItem -> invItem.getItem().getId() == (item.getId()))
                .findFirst()
                .orElse(null);

        if (existingItem != null) {
            if (existingItem.getQuantity() <= quantity) {
                items.remove(existingItem);
            } else {
                existingItem.setQuantity(existingItem.getQuantity() - quantity);
            }
        }

        return existingItem;
    }

    public List<Weapon> getEquippedWeapons() {
        return items.stream()
                .filter(InventoryItem::isEquipped)
                .map(InventoryItem::getItem)
                .filter(item -> item instanceof Weapon)
                .map(item -> (Weapon) item)
                .collect(Collectors.toList());
    }

    public void equipWeapon(Weapon weapon) {
        InventoryItem inventoryItem = items.stream()
                .filter(item -> item.getItem() != null && item.getItem().getId() == (weapon.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Weapon not found in inventory"));

        if (inventoryItem.getQuantity() > 0) {
            inventoryItem.setEquipped(true);
        } else {
            throw new IllegalStateException("No more of this weapon in inventory");
        }
    }

    public void unequipWeapon(Weapon weapon) {
        InventoryItem inventoryItem = items.stream()
                .filter(item -> item.getItem() != null && item.getItem().getId() == (weapon.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Weapon not found in inventory"));
        inventoryItem.setEquipped(false);
    }

    public boolean isOverweight() {
        return getCurrentWeight() > maxWeight;
    }

    public void addGold(int amount) {
        this.gold += amount;
    }

    public void removeGold(int amount) {
        if (amount > this.gold) {
            throw new IllegalArgumentException("Not enough gold");
        }
        this.gold -= amount;
    }

    public List<Weapon> getWeaponsInInventory() {
        return items.stream()
                .filter(item -> item.getItem() != null && item.getItem() instanceof Weapon)
                .map(item -> (Weapon) item.getItem())
                .collect(Collectors.toList());
    }

    public void equipShield(Shield shield) {
        for (InventoryItem inventoryItem : items) {
            if (inventoryItem.getItem() instanceof Shield && inventoryItem.isEquipped()) {
                inventoryItem.setEquipped(false);
            }
        }
    }

    public void unequipShield() {
        for (InventoryItem inventoryItem : items) {
            if (inventoryItem.getItem() instanceof Shield && inventoryItem.isEquipped()) {
                inventoryItem.setEquipped(false);
            }
        }
    }

    public void equipArmor(Armor armor) {
        for (InventoryItem inventoryItem : items) {
            if (inventoryItem.getItem() instanceof Armor && inventoryItem.isEquipped()) {
                inventoryItem.setEquipped(false);
                unequipArmor();
            }
        }

        for (InventoryItem inventoryItem : items) {
            if (inventoryItem.getItem() != null &&  inventoryItem.getItem().getId() == armor.getId()) {
                inventoryItem.setEquipped(true);
            }
        }
    }

    public void unequipArmor() {
        for (InventoryItem inventoryItem : items) {
            if (inventoryItem.getItem() instanceof Armor && inventoryItem.isEquipped()) {
                inventoryItem.setEquipped(false);
            }
        }
    }

    public int calculateArmorCheckPenalty() {
        int totalPenalty = 0;
        Armor equippedArmor = items.stream()
                .filter(item-> item.getItem() != null)
                .filter(item -> item.getItem() instanceof Armor)
                .filter(InventoryItem::isEquipped)
                .map(item -> (Armor) item.getItem())
                .findFirst()
                .orElse(null);

        Shield equippedShield = items.stream()
                .filter(item-> item.getItem() != null)
                .filter(item -> item.getItem() instanceof Shield)
                .filter(InventoryItem::isEquipped)
                .map(item -> (Shield) item.getItem())
                .findFirst()
                .orElse(null);

        if (equippedArmor != null) {
            totalPenalty += equippedArmor.getArmorCheckPenalty();
        }

        if (equippedShield != null) {
            totalPenalty += equippedShield.getArmorCheckPenalty();
        }

        return totalPenalty;
    }



    /**
     * Item weight in pounds, including equipped rows exactly once; excludes gold.
     */
    public int getCurrentWeight() {
        if (items == null) {
            return 0;
        }

        long itemsWeight = 0;
        try {
            for (InventoryItem inventoryItem : items) {
                if (inventoryItem == null || inventoryItem.getItem() == null) {
                    continue;
                }
                int weight = inventoryItem.getItem().getWeight();
                int quantity = inventoryItem.getQuantity();
                if (weight < 0) {
                    throw new IllegalArgumentException("Inventory.items.item.weight must be non-negative");
                }
                if (quantity < 0) {
                    throw new IllegalArgumentException("Inventory.items.quantity must be non-negative");
                }
                itemsWeight = Math.addExact(itemsWeight, Math.multiplyExact((long) weight, (long) quantity));
            }
            return Math.toIntExact(itemsWeight);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Inventory.items total weight exceeds the supported int range", exception);
        }
    }

    public Armor getEquippedArmor() {
        return items.stream()
                .filter(item-> item.getItem() != null)
                .filter(item -> item.getItem() instanceof Armor)
                .filter(InventoryItem::isEquipped)
                .map(item -> (Armor) item.getItem())
                .findFirst()
                .orElse(null);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Inventory inventory = (Inventory) o;
        return id == inventory.id && maxWeight == inventory.maxWeight && gold == inventory.gold;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, maxWeight, gold);
    }
}
