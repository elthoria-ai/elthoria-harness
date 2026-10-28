package ai.elthoria.models.items;

import ai.elthoria.models.dto.InventoryDTO;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventoryWeightTest {

    @Test
    void emptyInventoryAndGoldAloneHaveNoItemWeight() {
        Inventory inventory = new Inventory();
        inventory.setGold(Integer.MAX_VALUE);

        assertEquals(0, inventory.getCurrentWeight());
        assertEquals(Integer.MAX_VALUE, inventory.getGold());
    }

    @Test
    void mixedItemsUseQuantityAndExcludeGold() {
        Inventory inventory = inventory(
                row(1, item(5), 3, false),
                row(2, item(2), 7, false),
                row(3, item(0), Integer.MAX_VALUE, false),
                row(4, item(Integer.MAX_VALUE), 0, false));
        inventory.setGold(12_345);

        assertEquals(29, inventory.getCurrentWeight());
    }

    @Test
    void weaponsArmorAndShieldsCountOnceWhetherEquippedOrNot() {
        for (boolean equipped : new boolean[]{false, true}) {
            Weapon weapon = new Weapon();
            weapon.setWeight(4);
            Armor armor = new Armor();
            armor.setWeight(30);
            Shield shield = new Shield();
            shield.setWeight(6);
            Inventory inventory = inventory(
                    row(1, weapon, 2, equipped),
                    row(2, armor, 1, equipped),
                    row(3, shield, 2, equipped),
                    row(4, item(2), 3, false));

            assertEquals(56, inventory.getCurrentWeight(), "equipped=" + equipped);
        }
    }

    @Test
    void equippedRowsWithZeroQuantityHaveZeroWeight() {
        Weapon weapon = new Weapon();
        weapon.setWeight(Integer.MAX_VALUE);
        Armor armor = new Armor();
        armor.setWeight(30);
        Shield shield = new Shield();
        shield.setWeight(6);
        Inventory inventory = inventory(
                row(1, weapon, 0, true),
                row(2, armor, 0, true),
                row(3, shield, 0, true));

        assertEquals(0, inventory.getCurrentWeight());
    }

    @Test
    void separateRowsForTheSameItemEachContributeOnce() {
        Item sharedItem = item(3);
        Inventory inventory = inventory(
                row(1, sharedItem, 2, false),
                row(2, sharedItem, 4, true));

        assertEquals(18, inventory.getCurrentWeight());
    }

    @Test
    void readingWeightDoesNotMutateItemsRowsOrCollection() {
        Item sharedItem = item(4);
        InventoryItem equipped = row(1, sharedItem, 3, true);
        InventoryItem unequipped = row(2, sharedItem, 2, false);
        Inventory inventory = inventory(equipped, unequipped);
        Set<InventoryItem> originalRows = inventory.getItems();
        inventory.setGold(11);
        inventory.setMaxWeight(100);

        assertEquals(20, inventory.getCurrentWeight());
        assertEquals(20, inventory.getCurrentWeight());
        assertAll(
                () -> assertSame(originalRows, inventory.getItems()),
                () -> assertEquals(2, originalRows.size()),
                () -> assertTrue(originalRows.contains(equipped)),
                () -> assertTrue(originalRows.contains(unequipped)),
                () -> assertSame(sharedItem, equipped.getItem()),
                () -> assertSame(sharedItem, unequipped.getItem()),
                () -> assertEquals(4, sharedItem.getWeight()),
                () -> assertEquals(3, equipped.getQuantity()),
                () -> assertEquals(2, unequipped.getQuantity()),
                () -> assertTrue(equipped.isEquipped()),
                () -> assertFalse(unequipped.isEquipped()),
                () -> assertNull(equipped.getInventory()),
                () -> assertNull(unequipped.getInventory()),
                () -> assertEquals(11, inventory.getGold()),
                () -> assertEquals(100, inventory.getMaxWeight()));
    }

    @Test
    void nullRowsAndRowsWithMissingItemsAreIgnored() {
        Inventory inventory = inventory(
                null,
                row(1, null, -5, true),
                row(2, item(2), 4, false));

        assertEquals(8, inventory.getCurrentWeight());
    }

    @Test
    void nullItemsCollectionHasZeroWeightAndCanBeDisplayedAsADto() {
        Inventory inventory = new Inventory();
        inventory.setItems(null);
        inventory.setGold(9);

        assertEquals(0, inventory.getCurrentWeight());
        InventoryDTO dto = inventory.mapToDTO();
        assertAll(
                () -> assertEquals(0.0, dto.getTotalWeight()),
                () -> assertTrue(dto.getItems().isEmpty()),
                () -> assertEquals(9, dto.getGold()),
                () -> assertNull(inventory.getItems()));
    }

    @Test
    void negativeItemWeightIsRejectedEvenWithZeroQuantity() {
        for (int weight : new int[]{-1, Integer.MIN_VALUE}) {
            for (int quantity : new int[]{0, 2}) {
                Inventory inventory = inventory(row(1, item(weight), quantity, false));

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class, inventory::getCurrentWeight);
                assertTrue(exception.getMessage().contains("item.weight"));
            }
        }
    }

    @Test
    void negativeQuantityIsRejectedEvenForWeightlessItems() {
        for (int quantity : new int[]{-1, Integer.MIN_VALUE}) {
            for (int weight : new int[]{0, 3}) {
                Inventory inventory = inventory(row(1, item(weight), quantity, false));

                IllegalArgumentException exception = assertThrows(
                        IllegalArgumentException.class, inventory::getCurrentWeight);
                assertTrue(exception.getMessage().contains("quantity"));
            }
        }
    }

    @Test
    void maximumIntegerTotalIsAccepted() {
        Inventory inventory = inventory(row(1, item(Integer.MAX_VALUE), 1, true));

        assertEquals(Integer.MAX_VALUE, inventory.getCurrentWeight());
    }

    @Test
    void rowProductsOutsideIntegerRangeAreRejectedRatherThanWrapped() {
        assertWeightOverflow(inventory(row(1, item(Integer.MAX_VALUE), 2, false)));
        assertWeightOverflow(inventory(row(1, item(65_536), 65_536, false)));
        assertWeightOverflow(inventory(row(1, item(Integer.MAX_VALUE), Integer.MAX_VALUE, false)));
    }

    @Test
    void sumOutsideIntegerRangeIsRejected() {
        assertWeightOverflow(inventory(
                row(1, item(Integer.MAX_VALUE), 1, false),
                row(2, item(1), 1, false)));
    }

    @Test
    void sumOutsideLongRangeIsRejected() {
        Item heavyItem = item(Integer.MAX_VALUE);
        assertWeightOverflow(inventory(
                row(1, heavyItem, Integer.MAX_VALUE, false),
                row(2, heavyItem, Integer.MAX_VALUE, false),
                row(3, heavyItem, Integer.MAX_VALUE, false)));
    }

    private static void assertWeightOverflow(Inventory inventory) {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, inventory::getCurrentWeight);
        assertTrue(exception.getMessage().contains("Inventory.items total weight"));
        assertTrue(exception.getCause() instanceof ArithmeticException);
    }

    private static Inventory inventory(InventoryItem... rows) {
        Inventory inventory = new Inventory();
        inventory.setItems(new LinkedHashSet<>(Arrays.asList(rows)));
        return inventory;
    }

    private static InventoryItem row(long id, Item item, int quantity, boolean equipped) {
        return InventoryItem.builder()
                .id(id)
                .item(item)
                .quantity(quantity)
                .equipped(equipped)
                .build();
    }

    private static Item item(int weight) {
        Item item = new Item();
        item.setWeight(weight);
        return item;
    }
}
