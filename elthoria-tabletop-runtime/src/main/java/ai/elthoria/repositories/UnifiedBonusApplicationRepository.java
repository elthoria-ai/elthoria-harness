package ai.elthoria.repositories;


import ai.elthoria.models.UnifiedBonusType;
import ai.elthoria.models.BonusSourceType;
import ai.elthoria.models.AbilityType;
import ai.elthoria.models.bonusapplication.UnifiedBonusApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UnifiedBonusApplicationRepository extends JpaRepository<UnifiedBonusApplication, Long> {
    // Find by StatBlock related queries
    List<UnifiedBonusApplication> findByStatBlockId(Long statBlockId);
    List<UnifiedBonusApplication> findByStatBlockIdAndActive(Long statBlockId, boolean active);

    // Find by UnifiedBonus properties
    List<UnifiedBonusApplication> findByUnifiedBonusBonusType(UnifiedBonusType bonusType);
    List<UnifiedBonusApplication> findByUnifiedBonusSource(BonusSourceType source);
    List<UnifiedBonusApplication> findByUnifiedBonusAbilityType(AbilityType abilityType);

    // Combined queries
    List<UnifiedBonusApplication> findByStatBlockIdAndUnifiedBonusBonusType(Long statBlockId, UnifiedBonusType bonusType);
    List<UnifiedBonusApplication> findByStatBlockIdAndUnifiedBonusSource(Long statBlockId, BonusSourceType source);
    List<UnifiedBonusApplication> findByStatBlockIdAndUnifiedBonusAbilityType(Long statBlockId, AbilityType abilityType);

    // Find temporary applications
    List<UnifiedBonusApplication> findByTemporary(boolean temporary);
    List<UnifiedBonusApplication> findByStatBlockIdAndTemporary(Long statBlockId, boolean temporary);

    // Delete operations
    void deleteByStatBlockId(Long statBlockId);
    void deleteByUnifiedBonusId(Long bonusId);
    void deleteByStatBlockIdAndUnifiedBonusSource(Long statBlockId, BonusSourceType source);
    void deleteAllByStatBlockId(Long statBlockId);

    // Deactivate operations (useful for soft deletes)
    List<UnifiedBonusApplication> findByActiveAndStatBlockId(boolean active, Long statBlockId);


    /**
     * Find all UnifiedBonusApplications for a given statBlock and unifiedBonus
     *
     * @param statBlockId the ID of the StatBlock
     * @param unifiedBonusId the ID of the UnifiedBonus
     * @return List of UnifiedBonusApplications matching the criteria
     */
    List<UnifiedBonusApplication> findByStatBlockIdAndUnifiedBonusId(Long statBlockId, Long unifiedBonusId);
}