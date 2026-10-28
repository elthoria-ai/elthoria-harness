package ai.elthoria.models;

import ai.elthoria.models.dto.PreparedSpellDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(
    name = "prepared_spells",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "unique_character_spellbook_spell",
            columnNames = {"character_id", "spellbook_id", "spell_id"}
        )
    }
)
public class PreparedSpell {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "character_id")
    private RPGCharacter character;

    @ManyToOne
    @JoinColumn(name = "spellbook_id")
    private SpellBook spellBook;

    @ManyToOne
    @JoinColumn(name = "spell_id")
    private Spell spell;

    private boolean prepared;
    
    // Default to 1 copy of the spell if not specified
    @Builder.Default
    private int copies = 1;
    
    // Track how many times this prepared spell has been cast
    @Builder.Default
    private int usedCopies = 0;

    public PreparedSpellDTO mapToDTO(boolean includeIds) {
        // Note: character and spellBook have @JsonBackReference so they are NOT serialized.
        // We still set minimal references for internal use but avoid expensive full DTO mapping.
        return PreparedSpellDTO.builder()
                .id(includeIds ? this.id : 0)
                .spell(this.spell != null ? this.spell.mapToDTO(includeIds) : null)
                .prepared(this.prepared)
                .copies(this.copies)
                .usedCopies(this.usedCopies)
                .build();
    }
    
    public PreparedSpellDTO mapToDTO() {
        return mapToDTO(true);
    }
}