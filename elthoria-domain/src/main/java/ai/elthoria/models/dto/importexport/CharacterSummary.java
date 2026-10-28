package ai.elthoria.models.dto.importexport;

/**
 * Lightweight DTO representing a character summary for usage tracking
 */
public class CharacterSummary {
    private Long id;
    private String name;
    private Integer level;
    private String characterClass;
    
    public CharacterSummary() {}
    
    public CharacterSummary(Long id, String name, Integer level, String characterClass) {
        this.id = id;
        this.name = name;
        this.level = level;
        this.characterClass = characterClass;
    }
    
    // Getters and setters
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
    
    public Integer getLevel() {
        return level;
    }
    
    public void setLevel(Integer level) {
        this.level = level;
    }
    
    public String getCharacterClass() {
        return characterClass;
    }
    
    public void setCharacterClass(String characterClass) {
        this.characterClass = characterClass;
    }
}
