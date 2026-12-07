package ai.elthoria.services;

import ai.elthoria.models.Location;
import ai.elthoria.models.dto.LocationDTO;
import org.springframework.stereotype.Component;

@Component
public class LocationMapper {
    
    public LocationDTO toDTO(Location entity) {
        if (entity == null) return null;
        
        LocationDTO dto = new LocationDTO();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setDescription(entity.getDescription());
        dto.setType(entity.getType());
        dto.setSize(entity.getSize());
        dto.setAccessibility(entity.getAccessibility());
        dto.setSecurity(entity.getSecurity());
        dto.setResources(entity.getResources());
        dto.setHistory(entity.getHistory());
        dto.setReputation(entity.getReputation());
        dto.setMagicalProperties(entity.getMagicalProperties());
        dto.setSpecialRules(entity.getSpecialRules());
        dto.setTimeProperties(entity.getTimeProperties());
        
        if (entity.getParent() != null) {
            dto.setParentId(entity.getParent().getId());
        }
        
        return dto;
    }
    
    public Location toEntity(LocationDTO dto) {
        if (dto == null) return null;
        
        Location entity = new Location();
        entity.setId(dto.getId());
        entity.setName(dto.getName());
        entity.setDescription(dto.getDescription());
        entity.setType(dto.getType());
        entity.setSize(dto.getSize());
        entity.setAccessibility(dto.getAccessibility());
        entity.setSecurity(dto.getSecurity());
        entity.setResources(dto.getResources());
        entity.setHistory(dto.getHistory());
        entity.setReputation(dto.getReputation());
        entity.setMagicalProperties(dto.getMagicalProperties());
        entity.setSpecialRules(dto.getSpecialRules());
        entity.setTimeProperties(dto.getTimeProperties());
        
        return entity;
    }
}