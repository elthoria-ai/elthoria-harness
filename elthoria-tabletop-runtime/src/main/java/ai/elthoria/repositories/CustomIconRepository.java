package ai.elthoria.repositories;

import ai.elthoria.models.CustomIcon;
import ai.elthoria.models.IconType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomIconRepository extends JpaRepository<CustomIcon, Long> {
    /**
     * Find a custom icon by its name.
     * @param name The name of the icon
     * @return An optional containing the icon if found
     */
    Optional<CustomIcon> findByName(String name);

    /**
     * Find all custom icons of a specific type.
     * @param iconType The type of icon
     * @return A list of icons of the specified type
     */
    List<CustomIcon> findByIconType(IconType iconType);

    /**
     * Find all custom icons for a specific campaign.
     * @return A list of icons scoped globally (campaigns are no longer tracked)
     */
    default List<CustomIcon> findByCampaignId(Long campaignId) {
        return findAll();
    }

    /**
     * Find all custom icons for a specific campaign and type.
     * @param campaignId The ID of the campaign (ignored)
     * @param iconType The type of icon
     * @return A list of icons filtered only by type
     */
    default List<CustomIcon> findByCampaignIdAndIconType(Long campaignId, IconType iconType) {
        return findByIconType(iconType);
    }
    
    /**
     * Check if an icon exists by name
     * @param name The name to check
     * @return True if an icon with the given name exists
     */
    boolean existsByName(String name);
}
