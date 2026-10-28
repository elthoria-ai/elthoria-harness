package ai.elthoria.models;

import ai.elthoria.models.dto.CharacterBuffDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.Objects;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "character_buffs", uniqueConstraints = @UniqueConstraint(columnNames = {"character_id", "buff_id"}))
public class CharacterBuff {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    @ManyToOne(cascade = {CascadeType.PERSIST,CascadeType.MERGE,CascadeType.REFRESH},fetch = FetchType.EAGER)
    private RPGCharacter character;
    @ManyToOne(cascade = {CascadeType.PERSIST,CascadeType.MERGE,CascadeType.REFRESH},fetch = FetchType.EAGER)
    private Buff buff;

    @Column()
    private boolean enabled = true;

    /** Per-application duration: null is permanent/legacy, zero is expired. Never mutate Buff.duration. */
    @Column(name = "remaining_rounds")
    private Integer remainingRounds;

    /** Source-compatible constructor for existing consumers. */
    public CharacterBuff(long id, RPGCharacter character, Buff buff, boolean enabled) {
        this(id, character, buff, enabled, null);
    }

    /** Explicitly enabling an expired application refreshes its clock, never its shared template. */
    public void setEnabled(boolean enabled) {
        if (enabled && !this.enabled && Integer.valueOf(0).equals(remainingRounds)) {
            remainingRounds = buff != null && buff.getDuration() > 0 ? buff.getDuration() : null;
        }
        this.enabled = enabled;
    }

    @PrePersist
    private void initializeDuration() {
        if (remainingRounds == null && buff != null && buff.getDuration() > 0) {
            remainingRounds = buff.getDuration();
        }
        validateDuration();
    }

    @PreUpdate
    private void validateDuration() {
        if (remainingRounds != null && remainingRounds < 0) {
            throw new IllegalArgumentException("remainingRounds must be non-negative");
        }
    }

    public CharacterBuffDTO mapToDTO() {
        return mapToDTO(true);
    }

    @Override
    public String toString() {
        return "CharacterBuff{" +
                "id=" + id +
                ", enabled=" + enabled +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CharacterBuff that = (CharacterBuff) o;
        return id == that.id && enabled == that.enabled;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, enabled);
    }

    public CharacterBuffDTO mapToDTO(boolean includeIds) {
        CharacterBuffDTO.CharacterBuffDTOBuilder builder = CharacterBuffDTO.builder()
                .buff(this.buff != null ? this.buff.mapToDTO(includeIds) : null)
                .enabled(this.enabled)
                .remainingRounds(this.remainingRounds);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }


}
