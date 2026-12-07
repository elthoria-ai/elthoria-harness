package ai.elthoria.services;

import ai.elthoria.models.CustomIcon;
import ai.elthoria.models.IconType;
import ai.elthoria.repositories.CustomIconRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class CustomIconService {
    private final CustomIconRepository customIconRepository;

    @Autowired
    public CustomIconService(CustomIconRepository customIconRepository) {
        this.customIconRepository = customIconRepository;
    }

    /**
     * Create a new custom icon.
     * @param customIcon The icon to create
     * @return The created icon
     */
    @Transactional
    public CustomIcon createCustomIcon(CustomIcon customIcon) {
        return customIconRepository.save(customIcon);
    }

    /**
     * Get a custom icon by its ID.
     * @param id The ID of the icon
     * @return An optional containing the icon if found
     */
    public Optional<CustomIcon> getCustomIconById(Long id) {
        return customIconRepository.findById(id);
    }

    /**
     * Get a custom icon by its name.
     * @param name The name of the icon
     * @return An optional containing the icon if found
     */
    public Optional<CustomIcon> getCustomIconByName(String name) {
        return customIconRepository.findByName(name);
    }

    /**
     * Get all custom icons.
     * @return A list of all icons
     */
    public List<CustomIcon> getAllCustomIcons() {
        return customIconRepository.findAll();
    }

    /**
     * Get all custom icons of a specific type.
     * @param iconType The type of icon
     * @return A list of icons of the specified type
     */
    public List<CustomIcon> getCustomIconsByType(IconType iconType) {
        return customIconRepository.findByIconType(iconType);
    }

    /**
     * Get all custom icons for a specific campaign.
     * @param campaignId The ID of the campaign
     * @return A list of icons for the specified campaign
     */
    public List<CustomIcon> getCustomIconsByCampaign(Long campaignId) {
        return customIconRepository.findByCampaignId(campaignId);
    }

    /**
     * Get all custom icons for the current campaign.
     * @return A list of icons for the current campaign
     */
    public List<CustomIcon> getCustomIconsForCurrentCampaign() {
        return customIconRepository.findAll();
    }

    /**
     * Get all custom icons for a specific campaign and type.
     * @param campaignId The ID of the campaign
     * @param iconType The type of icon
     * @return A list of icons for the specified campaign and type
     */
    public List<CustomIcon> getCustomIconsByCampaignAndType(Long campaignId, IconType iconType) {
        return customIconRepository.findByCampaignIdAndIconType(campaignId, iconType);
    }

    /**
     * Get all custom icons for the current campaign and type.
     * @param iconType The type of icon
     * @return A list of icons for the current campaign and type
     */
    public List<CustomIcon> getCustomIconsForCurrentCampaignAndType(IconType iconType) {
        return customIconRepository.findByIconType(iconType);
    }

    /**
     * Update an existing custom icon.
     * @param updatedIcon The updated icon
     * @return The updated icon
     */
    @Transactional
    public CustomIcon updateCustomIcon(CustomIcon updatedIcon) {
        // Retrieve the existing icon from the database
        CustomIcon existingIcon = customIconRepository.findById(updatedIcon.getId())
                .orElseThrow(() -> new RuntimeException("Custom icon not found with id: " + updatedIcon.getId()));

        // Update properties
        existingIcon.setName(updatedIcon.getName());
        existingIcon.setDescription(updatedIcon.getDescription());
        existingIcon.setIconPath(updatedIcon.getIconPath());
        existingIcon.setMaterialIconName(updatedIcon.getMaterialIconName());
        existingIcon.setIconType(updatedIcon.getIconType());

        // Save and return
        return customIconRepository.save(existingIcon);
    }

    /**
     * Delete a custom icon.
     * @param id The ID of the icon to delete
     */
    @Transactional
    public void deleteCustomIcon(Long id) {
        customIconRepository.deleteById(id);
    }

    /**
     * Check if a custom icon exists by name.
     * @param name The name to check
     * @return True if an icon with the given name exists
     */
    public boolean existsByName(String name) {
        return customIconRepository.existsByName(name);
    }

    /**
     * Generate a default icon path based on an entity name and type.
     * @param name The name of the entity
     * @param iconType The type of icon
     * @return A generated icon path
     */
    public String generateDefaultIconPath(String name, IconType iconType) {
        // Normalize the name: lowercase, remove special characters, replace spaces with hyphens
        String normalizedName = name.toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-");
        
        // Generate path based on icon type
        String typeFolder = iconType.toString().toLowerCase();
        if (iconType == IconType.CLASS_FEATURE) {
            typeFolder = "class-features";
        }
        
        return "/assets/icons/" + typeFolder + "/" + normalizedName + ".svg";
    }
}
