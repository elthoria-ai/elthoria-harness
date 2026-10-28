package ai.elthoria.models.dto.importexport;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO for bulk usage checking
 * Request contains multiple mechanics to check at once
 */
public class BulkUsageCheckRequest {
    private List<MechanicIdentifier> mechanics = new ArrayList<>();
    
    public BulkUsageCheckRequest() {}
    
    public List<MechanicIdentifier> getMechanics() {
        return mechanics;
    }
    
    public void setMechanics(List<MechanicIdentifier> mechanics) {
        this.mechanics = mechanics;
    }
    
    /**
     * Inner class to identify a mechanic for checking
     */
    public static class MechanicIdentifier {
        private Long id;
        private String name;
        private String type; // "rpgClasses", "feats", "spells", etc.
        
        public MechanicIdentifier() {}
        
        public MechanicIdentifier(Long id, String name, String type) {
            this.id = id;
            this.name = name;
            this.type = type;
        }
        
        public Long getId() {
            return id;
        }
        
        public void setId(Long id) {
            this.id = id;
        }
        
        public String getName() {
            return name;
        }
        
        public void setName(String name) {
            this.name = name;
        }
        
        public String getType() {
            return type;
        }
        
        public void setType(String type) {
            this.type = type;
        }
    }
}
