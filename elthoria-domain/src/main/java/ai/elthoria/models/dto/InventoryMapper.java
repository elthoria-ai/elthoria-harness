package ai.elthoria.models.dto;

import ai.elthoria.models.items.Inventory;
import ai.elthoria.models.items.InventoryItem;

import java.util.stream.Collectors;

/**
 * Static mapper utility to convert between Inventory/InventoryItem entities and their DTOs.
 * This class exists to break the circular import between entity classes and DTO classes.
 * Entities import DTOs (for mapToDTO); DTOs should NOT import entities.
 * Instead, callers that need entity→entity conversion use this mapper.
 */
public class InventoryMapper {

    public static Inventory toEntity(InventoryDTO dto) {
        return toEntity(dto, true);
    }

    public static Inventory toEntity(InventoryDTO dto, boolean includeIds) {
        if (dto == null) return null;
        Inventory entity = new Inventory();
        entity.setMaxWeight(dto.getMaxWeight());
        entity.setGold(dto.getGold());
        if (dto.getItems() != null) {
            entity.setItems(dto.getItems().stream()
                    .map(item -> toEntity(item, includeIds))
                    .collect(Collectors.toSet()));
        }
        if (includeIds) {
            entity.setId(dto.getId());
        }
        return entity;
    }

    public static InventoryItem toEntity(InventoryItemDTO dto) {
        return toEntity(dto, true);
    }

    public static InventoryItem toEntity(InventoryItemDTO dto, boolean includeIds) {
        if (dto == null) return null;
        InventoryItem entity = new InventoryItem();
        entity.setItem(dto.getItem() != null ? dto.getItem().mapToEntity(includeIds) : null);
        entity.setQuantity(dto.getQuantity());
        entity.setEquipped(dto.isEquipped());
        if (includeIds) {
            entity.setId(dto.getId());
        }
        return entity;
    }
}
