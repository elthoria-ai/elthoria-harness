package ai.elthoria.services;

import ai.elthoria.repositories.CharacterBuffRepository;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.ResourcePoolRepository;
import ai.elthoria.repositories.ResourcePoolUsageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.Buff;
import ai.elthoria.models.CharacterBuff;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.ResourcePool;
import ai.elthoria.models.ResourcePoolUsage;
import ai.elthoria.models.dto.ResourcePoolUsageDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResourcePoolUsageService {
    @Autowired
    private final ResourcePoolUsageRepository resourcePoolUsageRepository;
    
    @Autowired
    private final CharacterRepository characterRepository;
    
    @Autowired
    private final ResourcePoolRepository resourcePoolRepository;

    @Autowired
    private final CharacterBuffRepository characterBuffRepository;

    /**
     * Find the unique usage for a character+pool pair, cleaning up duplicates if any exist.
     */
    private Optional<ResourcePoolUsage> findUniqueUsage(Long characterId, Long resourcePoolId) {
        List<ResourcePoolUsage> usages = resourcePoolUsageRepository
                .findAllByCharacterIdAndResourcePoolId(characterId, resourcePoolId);
        if (usages.isEmpty()) {
            return Optional.empty();
        }
        if (usages.size() > 1) {
            log.warn("Found {} duplicate usages for character {} / pool {} — cleaning up", usages.size(), characterId, resourcePoolId);
            ResourcePoolUsage keep = usages.get(0);
            for (int i = 1; i < usages.size(); i++) {
                resourcePoolUsageRepository.delete(usages.get(i));
            }
            return Optional.of(keep);
        }
        return Optional.of(usages.get(0));
    }

    @Transactional
    public ResourcePoolUsageDTO getUsage(Long characterId, Long resourcePoolId) {
        log.info("Getting resource pool usage for character ID {} and resource pool ID {}", characterId, resourcePoolId);

        Optional<ResourcePool> resourcePoolOpt = resourcePoolRepository.findById(resourcePoolId);
        if (!resourcePoolOpt.isPresent()) {
            log.warn("Resource pool with ID {} not found", resourcePoolId);
            return ResourcePoolUsageDTO.builder()
                    .id(0)
                    .characterId(characterId)
                    .resourcePoolId(resourcePoolId)
                    .usedPoints(new HashMap<>())
                    .build();
        }

        Optional<ResourcePoolUsage> usageOpt = findUniqueUsage(characterId, resourcePoolId);

        if (usageOpt.isPresent()) {
            return usageOpt.get().mapToDTO(true);
        } else {
            return ResourcePoolUsageDTO.builder()
                    .id(0)
                    .characterId(characterId)
                    .resourcePoolId(resourcePoolId)
                    .usedPoints(new HashMap<>())
                    .build();
        }
    }

    @Transactional(readOnly = true)
    public List<ResourcePoolUsageDTO> getUsagesByCharacterId(Long characterId) {
        log.info("Getting all resource pool usages for character ID {}", characterId);
        return resourcePoolUsageRepository
                .findByCharacterId(characterId)
                .stream()
                .map(usage -> usage.mapToDTO(true))
                .collect(Collectors.toList());
    }

    @Transactional
    public ResourcePoolUsageDTO saveUsage(ResourcePoolUsageDTO usageDTO) {
        log.info("Saving resource pool usage: {}", usageDTO);
        
        // Verify character exists
        RPGCharacter character = characterRepository.findById(usageDTO.getCharacter().getId())
                .orElseThrow(() -> {
                    log.error("Character with ID {} not found", usageDTO.getCharacter().getId());
                    return new EntityNotFoundException("Character not found");
                });
        
        // Verify resource pool exists
        ResourcePool resourcePool = resourcePoolRepository.findById(usageDTO.getResourcePool().getId())
                .orElseThrow(() -> {
                    log.error("ResourcePool with ID {} not found", usageDTO.getResourcePool().getId());
                    return new EntityNotFoundException("ResourcePool not found");
                });

        // Find existing usage or create new (deduplicates if needed)
        ResourcePoolUsage usage = findUniqueUsage(usageDTO.getCharacter().getId(), usageDTO.getResourcePool().getId())
                .orElseGet(() -> {
                    log.info("Creating new resource pool usage for character ID {} and resource pool ID {}",
                        usageDTO.getCharacter().getId(), usageDTO.getResourcePool().getId());
                    return ResourcePoolUsage.builder()
                            .character(character)
                            .resourcePool(resourcePool)
                            .usedPoints(new HashMap<>())
                            .build();
                });

        // Update used points
        log.info("Setting used points: {}", usageDTO.getUsedPoints());
        usage.setUsedPoints(usageDTO.getUsedPoints());
        
        ResourcePoolUsage savedUsage = resourcePoolUsageRepository.save(usage);
        log.info("Saved resource pool usage with ID {}", savedUsage.getId());

        // Auto-toggle triggered buff if resource pool has one
        triggerBuff(resourcePool, character, usageDTO.getUsedPoints());

        return savedUsage.mapToDTO(true);
    }

    /**
     * Auto-toggle a buff when a resource pool with a triggered buff has its usage changed.
     * Enables the buff when any points are used, disables when all points are reset to 0.
     */
    private void triggerBuff(ResourcePool resourcePool, RPGCharacter character, Map<Integer, Integer> usedPoints) {
        Buff triggeredBuff = resourcePool.getTriggeredBuff();
        if (triggeredBuff == null) return;

        boolean hasUsedPoints = usedPoints != null && usedPoints.values().stream().anyMatch(v -> v > 0);
        long characterId = character.getId();
        long buffId = triggeredBuff.getId();

        List<CharacterBuff> existingList = characterBuffRepository.findByCharacterIdAndBuffIdOrderById(characterId, buffId);
        Optional<CharacterBuff> existing = existingList.isEmpty() ? Optional.empty() : Optional.of(existingList.get(0));
        if (hasUsedPoints) {
            if (existing.isPresent()) {
                if (!existing.get().isEnabled()) {
                    existing.get().setEnabled(true);
                    characterBuffRepository.save(existing.get());
                    log.info("Enabled triggered buff '{}' for character {}", triggeredBuff.getName(), character.getName());
                }
            } else {
                CharacterBuff cb = CharacterBuff.builder()
                        .character(character)
                        .buff(triggeredBuff)
                        .enabled(true)
                        .build();
                characterBuffRepository.save(cb);
                log.info("Created and enabled triggered buff '{}' for character {}", triggeredBuff.getName(), character.getName());
            }
        } else {
            // No points used — disable the buff
            if (existing.isPresent() && existing.get().isEnabled()) {
                existing.get().setEnabled(false);
                characterBuffRepository.save(existing.get());
                log.info("Disabled triggered buff '{}' for character {} (resource reset)", triggeredBuff.getName(), character.getName());
            }
        }
    }

    @Transactional
    public ResourcePoolUsageDTO resetUsage(Long characterId, Long resourcePoolId) {
        log.info("Resetting resource pool usage for character ID {} and resource pool ID {}", characterId, resourcePoolId);

        // First check if the resource pool exists
        Optional<ResourcePool> resourcePoolOpt = resourcePoolRepository.findById(resourcePoolId);
        if (!resourcePoolOpt.isPresent()) {
            log.warn("Resource pool with ID {} not found", resourcePoolId);
            return ResourcePoolUsageDTO.builder()
                    .id(0)
                    .characterId(characterId)
                    .resourcePoolId(resourcePoolId)
                    .usedPoints(new HashMap<>())
                    .build();
        }

        ResourcePoolUsage usage = findUniqueUsage(characterId, resourcePoolId)
                .orElseGet(() -> {
                    log.info("No existing usage found, creating new usage");
                    RPGCharacter character = characterRepository.findById(characterId)
                            .orElseThrow(() -> {
                                log.error("Character with ID {} not found", characterId);
                                return new EntityNotFoundException("Character not found");
                            });
                    return ResourcePoolUsage.builder()
                            .character(character)
                            .resourcePool(resourcePoolOpt.get())
                            .usedPoints(new HashMap<>())
                            .build();
                });

        usage.setUsedPoints(new HashMap<>());
        ResourcePoolUsage savedUsage = resourcePoolUsageRepository.save(usage);
        log.info("Reset resource pool usage with ID {}", savedUsage.getId());

        // Disable triggered buff on reset
        RPGCharacter character = characterRepository.findById(characterId)
                .orElse(null);
        if (character != null) {
            triggerBuff(resourcePoolOpt.get(), character, new HashMap<>());
        }

        return savedUsage.mapToDTO(true);
    }

    @Transactional
    public List<ResourcePoolUsageDTO> resetAllUsagesByCharacterId(Long characterId) {
        log.info("Resetting all resource pool usages for character ID {}", characterId);
        List<ResourcePoolUsage> usages = resourcePoolUsageRepository.findByCharacterId(characterId);

        for (ResourcePoolUsage usage : usages) {
            usage.setUsedPoints(new HashMap<>());
        }

        // Batch save instead of individual saves
        resourcePoolUsageRepository.saveAll(usages);

        log.info("Reset {} resource pool usages for character ID {}", usages.size(), characterId);

        return usages.stream()
                .map(usage -> usage.mapToDTO(true))
                .collect(Collectors.toList());
    }
}
