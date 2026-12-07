package ai.elthoria.repositories;

import ai.elthoria.models.AbilityType;
import ai.elthoria.models.BonusSourceType;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.UnifiedBonusType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface UnifiedBonusRepository extends JpaRepository<UnifiedBonus, Long> {
    // Find by basic properties
    List<UnifiedBonus> findByBonusType(UnifiedBonusType bonusType);
    List<UnifiedBonus> findBySource(BonusSourceType source);
    List<UnifiedBonus> findByAmount(int amount);

    // Find by ability-related properties
    List<UnifiedBonus> findByAbilityType(AbilityType abilityType);
    List<UnifiedBonus> findByAbilityId(Long abilityId);

    // Find by combination of properties
    List<UnifiedBonus> findByBonusTypeAndSource(UnifiedBonusType bonusType, BonusSourceType source);
    List<UnifiedBonus> findByBonusTypeAndAmount(UnifiedBonusType bonusType, int amount);
    List<UnifiedBonus> findBySourceAndAmount(BonusSourceType source, int amount);

    // Find by ability type and other properties
    List<UnifiedBonus> findByAbilityTypeAndBonusType(AbilityType abilityType, UnifiedBonusType bonusType);
    Optional<UnifiedBonus> findByAbilityTypeAndBonusTypeAndAmount(AbilityType abilityType, UnifiedBonusType bonusType, int amount);

    // Find by specific relationships
    List<UnifiedBonus> findByFeatId(Long featId);
    List<UnifiedBonus> findByClassFeatureId(Long classFeatureId);
    List<UnifiedBonus> findByItemId(Long itemId);

    // Add this method to allow direct deletion of all bonuses for a feat
    @Modifying
    @Transactional
    @Query("DELETE FROM UnifiedBonus b WHERE b.feat.id = :featId")
    void deleteByFeatId(@Param("featId") Long featId);
}