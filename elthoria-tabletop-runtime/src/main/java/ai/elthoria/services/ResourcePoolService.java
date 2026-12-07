package ai.elthoria.services;

import ai.elthoria.repositories.BuffRepository;
import ai.elthoria.repositories.RPGClassRepository;
import ai.elthoria.repositories.ResourcePoolRepository;
import lombok.RequiredArgsConstructor;
import ai.elthoria.models.Buff;
import ai.elthoria.models.ResourcePool;
import ai.elthoria.models.ResourcePoolLevel;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.dto.ResourcePoolDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ResourcePoolService {
    @Autowired
    private final ResourcePoolRepository resourcePoolRepository;

    @Autowired
    private final RPGClassRepository rpgClassRepository;

    @Autowired
    private final BuffRepository buffRepository;

    @Transactional(readOnly = true)
    public List<ResourcePoolDTO> getAllResourcePools() {
        return resourcePoolRepository.findAll()
                .stream()
                .map(resourcePool -> resourcePool.mapToDTO(true))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ResourcePoolDTO> getResourcePoolsByRpgClassId(Long rpgClassId) {
        return resourcePoolRepository.findByRpgClassId(rpgClassId)
                .stream()
                .map(resourcePool -> resourcePool.mapToDTO(true))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ResourcePoolDTO> getResourcePoolsByRpgClassIds(List<Long> rpgClassIds) {
        return resourcePoolRepository.findByRpgClassIdIn(rpgClassIds)
                .stream()
                .map(resourcePool -> resourcePool.mapToDTO(true))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ResourcePoolDTO getResourcePoolById(Long id) {
        return resourcePoolRepository.findById(id)
                .map(resourcePool -> resourcePool.mapToDTO(true))
                .orElseThrow(() -> new EntityNotFoundException("ResourcePool not found with id: " + id));
    }

    @Transactional
    public ResourcePoolDTO createResourcePool(ResourcePoolDTO resourcePoolDTO) {
        RPGClass rpgClass = null;
        if (resourcePoolDTO.getRpgClass() != null && resourcePoolDTO.getRpgClass().getId() > 0) {
            rpgClass = rpgClassRepository.findById(resourcePoolDTO.getRpgClass().getId())
                    .orElseThrow(() -> new EntityNotFoundException("RPGClass not found"));
        }

        Buff triggeredBuff = null;
        if (resourcePoolDTO.getTriggeredBuffId() != null && resourcePoolDTO.getTriggeredBuffId() > 0) {
            triggeredBuff = buffRepository.findById(resourcePoolDTO.getTriggeredBuffId())
                    .orElseThrow(() -> new EntityNotFoundException("Buff not found with id: " + resourcePoolDTO.getTriggeredBuffId()));
        }

        ResourcePool sharedPool = null;
        if (resourcePoolDTO.getSharedPoolId() != null && resourcePoolDTO.getSharedPoolId() > 0) {
            sharedPool = resourcePoolRepository.findById(resourcePoolDTO.getSharedPoolId())
                    .orElseThrow(() -> new EntityNotFoundException("Shared ResourcePool not found with id: " + resourcePoolDTO.getSharedPoolId()));
        }

        ResourcePool resourcePool = ResourcePool.builder()
                .name(resourcePoolDTO.getName())
                .description(resourcePoolDTO.getDescription())
                .icon(resourcePoolDTO.getIcon())
                .hasLevels(resourcePoolDTO.isHasLevels())
                .maxLevel(resourcePoolDTO.getMaxLevel())
                .abilityModifierType(resourcePoolDTO.getAbilityModifierType())
                .sharedPool(sharedPool)
                .costPerUse(resourcePoolDTO.getCostPerUse() > 0 ? resourcePoolDTO.getCostPerUse() : 1)
                .rpgClass(rpgClass)
                .triggeredBuff(triggeredBuff)
                .build();

        resourcePool = resourcePoolRepository.save(resourcePool);

        // Handle resource pool levels if they exist
        if (resourcePoolDTO.getResourcePoolLevels() != null && !resourcePoolDTO.getResourcePoolLevels().isEmpty()) {
            Set<ResourcePoolLevel> levels = new HashSet<>();

            ResourcePool finalResourcePool = resourcePool;
            resourcePoolDTO.getResourcePoolLevels().forEach(levelDTO -> {
                ResourcePoolLevel level = ResourcePoolLevel.builder()
                        .level(levelDTO.getLevel())
                        .maxPoints(levelDTO.getMaxPoints())
                        .description(levelDTO.getDescription())
                        .resourcePool(finalResourcePool)
                        .build();
                levels.add(level);
            });

            resourcePool.setResourcePoolLevels(levels);
            resourcePool = resourcePoolRepository.save(resourcePool);
        }

        return resourcePool.mapToDTO(true);
    }

    @Transactional
    public ResourcePoolDTO updateResourcePool(Long id, ResourcePoolDTO resourcePoolDTO) {
        ResourcePool existingResourcePool = resourcePoolRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ResourcePool not found with id: " + id));

        // Update basic properties
        existingResourcePool.setName(resourcePoolDTO.getName());
        existingResourcePool.setDescription(resourcePoolDTO.getDescription());
        existingResourcePool.setIcon(resourcePoolDTO.getIcon());
        existingResourcePool.setHasLevels(resourcePoolDTO.isHasLevels());
        existingResourcePool.setMaxLevel(resourcePoolDTO.getMaxLevel());
        existingResourcePool.setAbilityModifierType(resourcePoolDTO.getAbilityModifierType());
        existingResourcePool.setCostPerUse(resourcePoolDTO.getCostPerUse() > 0 ? resourcePoolDTO.getCostPerUse() : 1);

        // Update shared pool reference
        if (resourcePoolDTO.getSharedPoolId() != null && resourcePoolDTO.getSharedPoolId() > 0) {
            ResourcePool sharedPool = resourcePoolRepository.findById(resourcePoolDTO.getSharedPoolId())
                    .orElseThrow(() -> new EntityNotFoundException("Shared ResourcePool not found with id: " + resourcePoolDTO.getSharedPoolId()));
            existingResourcePool.setSharedPool(sharedPool);
        } else if (resourcePoolDTO.getSharedPoolId() != null && resourcePoolDTO.getSharedPoolId() == 0) {
            existingResourcePool.setSharedPool(null);
        }

        // Update RPG class if provided
        if (resourcePoolDTO.getRpgClass() != null && resourcePoolDTO.getRpgClass().getId() > 0) {
            RPGClass rpgClass = rpgClassRepository.findById(resourcePoolDTO.getRpgClass().getId())
                    .orElseThrow(() -> new EntityNotFoundException("RPGClass not found"));
            existingResourcePool.setRpgClass(rpgClass);
        }

        // Update triggered buff
        if (resourcePoolDTO.getTriggeredBuffId() != null && resourcePoolDTO.getTriggeredBuffId() > 0) {
            Buff triggeredBuff = buffRepository.findById(resourcePoolDTO.getTriggeredBuffId())
                    .orElseThrow(() -> new EntityNotFoundException("Buff not found with id: " + resourcePoolDTO.getTriggeredBuffId()));
            existingResourcePool.setTriggeredBuff(triggeredBuff);
        } else if (resourcePoolDTO.getTriggeredBuffId() != null && resourcePoolDTO.getTriggeredBuffId() == 0) {
            existingResourcePool.setTriggeredBuff(null);
        }

        // Update levels if explicitly provided (non-empty)
        if (resourcePoolDTO.getResourcePoolLevels() != null && !resourcePoolDTO.getResourcePoolLevels().isEmpty()) {
            existingResourcePool.getResourcePoolLevels().clear();

            resourcePoolDTO.getResourcePoolLevels().forEach(levelDTO -> {
                ResourcePoolLevel level = ResourcePoolLevel.builder()
                        .level(levelDTO.getLevel())
                        .maxPoints(levelDTO.getMaxPoints())
                        .description(levelDTO.getDescription())
                        .resourcePool(existingResourcePool)
                        .build();
                existingResourcePool.getResourcePoolLevels().add(level);
            });
        }

        return resourcePoolRepository.save(existingResourcePool).mapToDTO(true);
    }

    @Transactional
    public void deleteResourcePool(Long id) {
        resourcePoolRepository.deleteById(id);
    }

    @Transactional
    public void deleteAllResourcePools() {
        resourcePoolRepository.deleteAll();
    }
}
