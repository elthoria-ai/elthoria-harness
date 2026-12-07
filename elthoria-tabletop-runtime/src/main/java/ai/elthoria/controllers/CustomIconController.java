package ai.elthoria.controllers;

import ai.elthoria.application.port.IconCatalogPort;
import ai.elthoria.contracts.icons.IconAsset;
import ai.elthoria.contracts.icons.IconType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/icons")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class CustomIconController {

    private final IconCatalogPort customIconService;

    @Autowired
    public CustomIconController(IconCatalogPort customIconService) {
        this.customIconService = customIconService;
    }

    /**
     * Get all custom icons.
     * @return A list of all icons
     */
    @GetMapping
    public ResponseEntity<List<IconAsset>> getAllIcons() {
        return ResponseEntity.ok(customIconService.all());
    }

    /**
     * Get a custom icon by its ID.
     * @param id The ID of the icon
     * @return The icon if found
     */
    @GetMapping("/{id}")
    public ResponseEntity<IconAsset> getIconById(@PathVariable Long id) {
        return customIconService.byId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Create a new custom icon.
     * @param iconDTO The icon to create
     * @return The created icon
     */
    @PostMapping
    public ResponseEntity<IconAsset> createIcon(@RequestBody IconAsset icon) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customIconService.create(icon));
    }

    /**
     * Update an existing custom icon.
     * @param id The ID of the icon to update
     * @param iconDTO The updated icon data
     * @return The updated icon
     */
    @PutMapping("/{id}")
    public ResponseEntity<IconAsset> updateIcon(@PathVariable Long id, @RequestBody IconAsset icon) {
        return ResponseEntity.ok(customIconService.update(id, icon));
    }

    /**
     * Delete a custom icon.
     * @param id The ID of the icon to delete
     * @return No content if successful
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteIcon(@PathVariable Long id) {
        customIconService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Get all icons of a specific type.
     * @param type The type of icon to retrieve
     * @return A list of icons of the specified type
     */
    @GetMapping("/type/{type}")
    public ResponseEntity<List<IconAsset>> getIconsByType(@PathVariable String type) {
        try {
            IconType iconType = IconType.valueOf(type.toUpperCase());
            return ResponseEntity.ok(customIconService.byType(iconType));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get all icons for the current campaign.
     * @return A list of icons for the current campaign
     */
    @GetMapping("/campaign/current")
    public ResponseEntity<List<IconAsset>> getIconsForCurrentCampaign() {
        return ResponseEntity.ok(customIconService.current());
    }

    /**
     * Get all icons for a specific campaign.
     * @param campaignId The ID of the campaign
     * @return A list of icons for the specified campaign
     */
    @GetMapping("/campaign/{campaignId}")
    public ResponseEntity<List<IconAsset>> getIconsByCampaign(@PathVariable Long campaignId) {
        return ResponseEntity.ok(customIconService.byCampaign(campaignId));
    }

    /**
     * Get all icons for the current campaign and of a specific type.
     * @param type The type of icon to retrieve
     * @return A list of icons for the current campaign and of the specified type
     */
    @GetMapping("/campaign/current/type/{type}")
    public ResponseEntity<List<IconAsset>> getIconsForCurrentCampaignAndType(@PathVariable String type) {
        try {
            IconType iconType = IconType.valueOf(type.toUpperCase());
            return ResponseEntity.ok(customIconService.currentByType(iconType));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get all icons for a specific campaign and of a specific type.
     * @param campaignId The ID of the campaign
     * @param type The type of icon to retrieve
     * @return A list of icons for the specified campaign and of the specified type
     */
    @GetMapping("/campaign/{campaignId}/type/{type}")
    public ResponseEntity<List<IconAsset>> getIconsByCampaignAndType(
            @PathVariable Long campaignId, @PathVariable String type) {
        try {
            IconType iconType = IconType.valueOf(type.toUpperCase());
            return ResponseEntity.ok(customIconService.byCampaignAndType(campaignId, iconType));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Generate a default icon path based on an entity name and type.
     * @param name The name of the entity
     * @param type The type of icon
     * @return A generated icon path
     */
    @GetMapping("/generate-path")
    public ResponseEntity<String> generateIconPath(
            @RequestParam String name, @RequestParam String type) {
        try {
            IconType iconType = IconType.valueOf(type.toUpperCase());
            String path = customIconService.generateDefaultPath(name, iconType);
            return ResponseEntity.ok(path);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Check if a custom icon exists by name.
     * @param name The name to check
     * @return True if an icon with the given name exists
     */
    @GetMapping("/exists/{name}")
    public ResponseEntity<Boolean> iconExistsByName(@PathVariable String name) {
        return ResponseEntity.ok(customIconService.existsByName(name));
    }
}
