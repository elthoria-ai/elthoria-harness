package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.CharacterBuff;

import java.util.Objects;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public class CharacterBuffDTO {

    private long id;
    @JsonBackReference("character-buff")
    private RPGCharacterDTO character;
    private BuffDTO buff;
    private boolean enabled = true;
    private Integer remainingRounds;

    /** Retain the original constructor shape for existing clients. */
    public CharacterBuffDTO(long id, RPGCharacterDTO character, BuffDTO buff, boolean enabled) {
        this(id, character, buff, enabled, null);
    }




    public CharacterBuff mapToEntity() {
        return mapToEntity(true);
    }

    public CharacterBuff mapToEntity(boolean includeIds) {
        return CharacterBuff.builder()
                .id(includeIds ? this.id : 0)
                .buff(this.buff != null ? this.buff.mapToEntity(includeIds) : null)
                .enabled(this.enabled)
                .remainingRounds(this.remainingRounds)
                .build();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CharacterBuffDTO that = (CharacterBuffDTO) o;
        return id == that.id && enabled == that.enabled;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, enabled);
    }

    public String toString() {
        return "CharacterBuffDTO(id=" + this.id + ", enabled=" + this.enabled + ")";
    }
}
