package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Modifier;
import ai.elthoria.models.ModificationType;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ModifierDTO {
    private long id;
    private ModificationType modificationType;
    private int amount;
    private boolean isTraitBased;

    // Note: We don't include the full DefaultSettingDTO to prevent circular references
    private long defaultSettingId;


    public Modifier mapToEntity() {
        return mapToEntity(true);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ModifierDTO that = (ModifierDTO) o;
        return amount == that.amount &&
                isTraitBased == that.isTraitBased &&
                java.util.Objects.equals(id, that.id) &&
                modificationType == that.modificationType &&
                java.util.Objects.equals(defaultSettingId, that.defaultSettingId);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(id, modificationType, amount, isTraitBased, defaultSettingId);
    }

    @Override
    public String toString() {
        return "ModifierDTO{" +
                "id=" + id +
                ", modificationType=" + modificationType +
                ", amount=" + amount +
                ", isTraitBased=" + isTraitBased +
                ", defaultSettingId=" + defaultSettingId +
                '}';
    }

    public void updateFromEntity(Modifier entity) {
        this.id = entity.getId();
        this.modificationType = entity.getModificationType();
        this.amount = entity.getAmount();
        this.isTraitBased = entity.isTraitBased();
        this.defaultSettingId = entity.getDefaultSetting() != null ? entity.getDefaultSetting().getId() : 0;
    }

    public Modifier mapToEntity(boolean includeIds) {
        return Modifier.builder()
                .id(includeIds ? this.id : 0)
                .modificationType(this.modificationType)
                .amount(this.amount)
                .isTraitBased(this.isTraitBased)
                .build();
    }
}