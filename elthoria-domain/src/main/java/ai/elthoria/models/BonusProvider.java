package ai.elthoria.models;

import java.util.Set;

public interface BonusProvider {
    Set<UnifiedBonus> bonuses();

    String name();

    default boolean isEnabled() {
        return true;
    }

}
