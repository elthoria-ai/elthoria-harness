package ai.elthoria.grid.generation;

import ai.elthoria.grid.model.Grid;
import ai.elthoria.grid.model.LootContainer;
import ai.elthoria.grid.model.Position;
import ai.elthoria.grid.model.Room;
import ai.elthoria.grid.model.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Component that places treasure and loot in appropriate rooms.
 */
public class TreasurePlacementComponent extends ComponentDrivenGenerator.GenerationComponent {
    
    private static final Map<String, TreasureTable> TREASURE_TABLES = new HashMap<>();
    
    static {
        initializeTreasureTables();
    }
    
    @Override
    public String getName() {
        return "Treasure Placement";
    }
    
    @Override
    public String getDescription() {
        return "Places treasure and loot based on room purposes";
    }
    
    @Override
    public boolean canExecute(GenerationContext context) {
        return context.getGrid() != null && 
               !context.getRoomAssignments().isEmpty();
    }
    
    @Override
    public void execute(GenerationContext context) {
        Grid grid = context.getGrid();
        Map<String, RoomAssignment> assignments = context.getRoomAssignments();
        
        int treasurePlaced = 0;
        int totalValue = 0;
        
        // Place treasure in each appropriate room
        for (Map.Entry<String, RoomAssignment> entry : assignments.entrySet()) {
            RoomAssignment assignment = entry.getValue();
            Room room = grid.getRooms().get(entry.getKey());
            
            if (room != null && assignment.shouldHaveTreasure()) {
                int roomTreasure = placeTreasureInRoom(grid, room, assignment, context);
                treasurePlaced += roomTreasure;
                totalValue += calculateRoomValue(room, assignment);
            }
        }
        
        // Place special items
        placeSpecialItems(grid, assignments, context);
        
        // Place quest items
        placeQuestItems(grid, assignments, context);
        
        context.log("Placed " + treasurePlaced + " treasure containers worth approximately " + 
                   totalValue + " gold");
    }
    
    /**
     * Places treasure in a specific room
     */
    private int placeTreasureInRoom(Grid grid, Room room, RoomAssignment assignment, 
                                    GenerationContext context) {
        // Determine treasure quality based on room
        TreasureQuality quality = determineTreasureQuality(assignment);
        
        // Get appropriate treasure table
        TreasureTable table = TREASURE_TABLES.get(quality.name());
        
        // Find valid positions
        List<Position> validPositions = findValidTreasurePositions(grid, room);
        if (validPositions.isEmpty()) {
            return 0;
        }
        
        // Determine number of treasure containers
        int numContainers = determineContainerCount(assignment, room);
        numContainers = Math.min(numContainers, validPositions.size());
        
        Collections.shuffle(validPositions, context.getRandom());
        
        // Place containers
        for (int i = 0; i < numContainers; i++) {
            Position pos = validPositions.get(i);
            LootContainer container = createTreasureContainer(table, assignment, context);
            
            // Customize based on room purpose
            customizeContainerForRoom(container, assignment);
            
            grid.addLoot(pos, container);
        }
        
        return numContainers;
    }
    
    /**
     * Creates a treasure container with appropriate loot
     */
    private LootContainer createTreasureContainer(TreasureTable table, 
                                                  RoomAssignment assignment,
                                                  GenerationContext context) {
        String containerId = "loot_" + UUID.randomUUID().toString().substring(0, 8);
        String containerType = selectContainerType(assignment);
        LootContainer container = new LootContainer(containerId, containerType);
        
        // Roll for each category
        Random random = context.getRandom();
        
        // Gold
        int goldAmount = table.rollGold(random);
        if (goldAmount > 0) {
            // Add gold as multiple items to represent quantity
            for (int i = 0; i < goldAmount; i++) {
                container.addItem("gold_coin");
            }
            container.addProperty("gold_value", String.valueOf(goldAmount));
        }
        
        // Items
        List<String> items = table.rollItems(random);
        for (String item : items) {
            container.addItem(item);
        }
        
        // Special chance for rare items
        if (assignment.getProgress() > 0.6 && random.nextDouble() < 0.2) {
            String rareItem = table.rollRareItem(random);
            if (rareItem != null) {
                container.addItem(rareItem);
            }
        }
        
        return container;
    }
    
    /**
     * Places special themed items
     */
    private void placeSpecialItems(Grid grid, Map<String, RoomAssignment> assignments,
                                   GenerationContext context) {
        // Find high-value rooms
        List<Map.Entry<String, RoomAssignment>> specialRooms = assignments.entrySet().stream()
            .filter(e -> isSpecialItemRoom(e.getValue()))
            .sorted(Comparator.comparing(e -> -e.getValue().getProgress()))
            .collect(Collectors.toList());
        
        // Place special items
        String[] specialItems = {
            "ancient_sword", "mystical_orb", "enchanted_armor", 
            "spellbook", "legendary_artifact"
        };
        
        int itemsPlaced = 0;
        for (Map.Entry<String, RoomAssignment> entry : specialRooms) {
            if (itemsPlaced >= specialItems.length) break;
            
            Room room = grid.getRooms().get(entry.getKey());
            if (room != null) {
                List<Position> positions = findValidTreasurePositions(grid, room);
                if (!positions.isEmpty()) {
                    Position pos = positions.get(context.getRandom().nextInt(positions.size()));
                    
                    // Check if position already has loot
                    LootContainer existing = grid.getLoot().get(pos);
                    if (existing != null) {
                        // Add to existing container
                        existing.addItem(specialItems[itemsPlaced]);
                    } else {
                        // Create new container
                        LootContainer special = new LootContainer(
                            "special_" + itemsPlaced, 
                            "ornate_chest"
                        );
                        special.addItem(specialItems[itemsPlaced]);
                        grid.addLoot(pos, special);
                    }
                    
                    itemsPlaced++;
                }
            }
        }
        
        context.log("Placed " + itemsPlaced + " special items");
    }
    
    /**
     * Places quest-related items
     */
    private void placeQuestItems(Grid grid, Map<String, RoomAssignment> assignments,
                                 GenerationContext context) {
        // This would integrate with the quest system
        // For now, place key items in specific room types
        
        Map<RoomPurpose, String> questItemMap = new HashMap<>();
        questItemMap.put(RoomPurpose.LIBRARY, "ancient_tome");
        questItemMap.put(RoomPurpose.LABORATORY, "experimental_potion");
        questItemMap.put(RoomPurpose.SHRINE, "holy_relic");
        questItemMap.put(RoomPurpose.VAULT, "royal_seal");
        
        for (Map.Entry<String, RoomAssignment> entry : assignments.entrySet()) {
            RoomPurpose purpose = entry.getValue().getPurpose();
            String questItem = questItemMap.get(purpose);
            
            if (questItem != null) {
                Room room = grid.getRooms().get(entry.getKey());
                if (room != null) {
                    placeQuestItemInRoom(grid, room, questItem, context);
                }
            }
        }
    }
    
    private void placeQuestItemInRoom(Grid grid, Room room, String itemName, 
                                      GenerationContext context) {
        List<Position> positions = findValidTreasurePositions(grid, room);
        if (!positions.isEmpty()) {
            Position pos = positions.get(context.getRandom().nextInt(positions.size()));
            
            LootContainer existing = grid.getLoot().get(pos);
            if (existing != null) {
                existing.addItem(itemName);
                existing.addProperty("quest_item", "true");
            } else {
                LootContainer questContainer = new LootContainer(
                    "quest_" + UUID.randomUUID().toString().substring(0, 8),
                    "special_container"
                );
                questContainer.addItem(itemName);
                questContainer.addProperty("quest_item", "true");
                grid.addLoot(pos, questContainer);
            }
        }
    }
    
    // Helper methods
    
    private TreasureQuality determineTreasureQuality(RoomAssignment assignment) {
        RoomPurpose purpose = assignment.getPurpose();
        double progress = assignment.getProgress();
        
        // Special room purposes
        if (purpose == RoomPurpose.TREASURE || purpose == RoomPurpose.VAULT) {
            return TreasureQuality.RICH;
        }
        if (purpose == RoomPurpose.BOSS) {
            return TreasureQuality.LEGENDARY;
        }
        if (purpose == RoomPurpose.SECRET) {
            return progress > 0.5 ? TreasureQuality.RICH : TreasureQuality.MODERATE;
        }
        
        // Based on progress
        if (progress > 0.8) {
            return TreasureQuality.RICH;
        } else if (progress > 0.5) {
            return TreasureQuality.MODERATE;
        } else {
            return TreasureQuality.POOR;
        }
    }
    
    private int determineContainerCount(RoomAssignment assignment, Room room) {
        RoomPurpose purpose = assignment.getPurpose();
        
        // Special cases
        if (purpose == RoomPurpose.TREASURE) {
            return 2 + (room.getPositions().size() / 20);
        }
        if (purpose == RoomPurpose.VAULT) {
            return 3 + (room.getPositions().size() / 15);
        }
        if (purpose == RoomPurpose.BOSS) {
            return 2;
        }
        
        // Default based on room size
        if (room.getPositions().size() > 30) {
            return 2;
        }
        return 1;
    }
    
    private String selectContainerType(RoomAssignment assignment) {
        RoomPurpose purpose = assignment.getPurpose();
        
        switch (purpose) {
            case TREASURE:
            case VAULT:
                return "treasure_chest";
            case BOSS:
                return "ornate_chest";
            case LIBRARY:
                return "bookshelf";
            case LABORATORY:
                return "cabinet";
            case SHRINE:
                return "offering_box";
            default:
                return "chest";
        }
    }
    
    private void customizeContainerForRoom(LootContainer container, RoomAssignment assignment) {
        RoomPurpose purpose = assignment.getPurpose();
        
        switch (purpose) {
            case VAULT:
                container.addProperty("locked", "true");
                container.addProperty("lock_difficulty", String.valueOf(15 + (int)(assignment.getTargetCR() * 2)));
                break;
                
            case BOSS:
                container.addProperty("boss_loot", "true");
                break;
                
            case SECRET:
                container.addProperty("hidden", "true");
                break;
                
            case LIBRARY:
                // Add books/scrolls
                container.addItem("spell_scroll");
                break;
        }
    }
    
    private List<Position> findValidTreasurePositions(Grid grid, Room room) {
        return room.getPositions().stream()
            .filter(pos -> !grid.getLoot().containsKey(pos))
            .filter(pos -> !grid.getEntities().containsKey(pos))
            .filter(pos -> !grid.getTraps().containsKey(pos))
            .filter(pos -> !grid.getPuzzles().containsKey(pos))
            .filter(pos -> !pos.equals(grid.getEntrancePosition()))
            .filter(pos -> !pos.equals(grid.getExitPosition()))
            .collect(Collectors.toList());
    }
    
    private boolean isSpecialItemRoom(RoomAssignment assignment) {
        RoomPurpose purpose = assignment.getPurpose();
        return purpose == RoomPurpose.BOSS ||
               purpose == RoomPurpose.MINI_BOSS ||
               purpose == RoomPurpose.VAULT ||
               purpose == RoomPurpose.THRONE_ROOM ||
               (purpose == RoomPurpose.SECRET && assignment.getProgress() > 0.6);
    }
    
    private int calculateRoomValue(Room room, RoomAssignment assignment) {
        TreasureQuality quality = determineTreasureQuality(assignment);
        int baseValue = 0;
        
        switch (quality) {
            case POOR:
                baseValue = 50 + new Random().nextInt(100);
                break;
            case MODERATE:
                baseValue = 200 + new Random().nextInt(300);
                break;
            case RICH:
                baseValue = 500 + new Random().nextInt(1000);
                break;
            case LEGENDARY:
                baseValue = 2000 + new Random().nextInt(3000);
                break;
        }
        
        return baseValue * determineContainerCount(assignment, room);
    }
    
    // Treasure tables
    
    private static void initializeTreasureTables() {
        TREASURE_TABLES.put("POOR", new TreasureTable(
            10, 50,  // 10-50 gold
            Arrays.asList("healing_potion", "torch", "rations"),
            Arrays.asList("minor_healing_potion", "antidote"),
            0.3  // 30% chance for items
        ));
        
        TREASURE_TABLES.put("MODERATE", new TreasureTable(
            50, 200,
            Arrays.asList("healing_potion", "mana_potion", "scroll_of_identify", "silver_dagger"),
            Arrays.asList("potion_of_strength", "wand_of_magic_missile", "cloak_of_elvenkind"),
            0.5
        ));
        
        TREASURE_TABLES.put("RICH", new TreasureTable(
            200, 1000,
            Arrays.asList("greater_healing_potion", "scroll_of_fireball", "enchanted_sword"),
            Arrays.asList("ring_of_protection", "boots_of_speed", "amulet_of_health"),
            0.7
        ));
        
        TREASURE_TABLES.put("LEGENDARY", new TreasureTable(
            1000, 5000,
            Arrays.asList("legendary_weapon", "artifact", "tome_of_power"),
            Arrays.asList("vorpal_sword", "staff_of_the_magi", "robe_of_the_archmagi"),
            0.9
        ));
    }
    
    private enum TreasureQuality {
        POOR, MODERATE, RICH, LEGENDARY
    }
    
    private static class TreasureTable {
        final int minGold;
        final int maxGold;
        final List<String> commonItems;
        final List<String> rareItems;
        final double itemChance;
        
        TreasureTable(int minGold, int maxGold, List<String> commonItems, 
                      List<String> rareItems, double itemChance) {
            this.minGold = minGold;
            this.maxGold = maxGold;
            this.commonItems = commonItems;
            this.rareItems = rareItems;
            this.itemChance = itemChance;
        }
        
        int rollGold(Random random) {
            return minGold + random.nextInt(maxGold - minGold + 1);
        }
        
        List<String> rollItems(Random random) {
            List<String> items = new ArrayList<>();
            
            if (random.nextDouble() < itemChance) {
                // Roll 1-3 items
                int numItems = 1 + random.nextInt(3);
                for (int i = 0; i < numItems; i++) {
                    items.add(commonItems.get(random.nextInt(commonItems.size())));
                }
            }
            
            return items;
        }
        
        String rollRareItem(Random random) {
            if (random.nextDouble() < 0.3 && !rareItems.isEmpty()) {
                return rareItems.get(random.nextInt(rareItems.size()));
            }
            return null;
        }
    }
    
    @Override
    public int getPriority() {
        return 50;
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"Room Assignment"};
    }
}
