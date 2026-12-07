package ai.elthoria.services;

import ai.elthoria.repositories.DefaultSettingsRepository;
import ai.elthoria.models.DefaultSetting;
import ai.elthoria.models.Modifier;
import ai.elthoria.models.OverrideType;
import ai.elthoria.models.RPGCharacter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class DefaultSettingService {

    @Autowired
    private DefaultSettingsRepository defaultSettingRepository;

    public int calculateFinalValue(RPGCharacter character, OverrideType overrideType) {
        // Fetch the default setting for this OverrideType
        DefaultSetting defaultSetting = defaultSettingRepository.findByOverrideType(overrideType)
                .orElseThrow(() -> new RuntimeException("Default setting not found for: " + overrideType));

        int baseValue = defaultSetting.getDefaultValue();

        // Apply modifiers
        for (Modifier modifier : defaultSetting.getModifiers()) {
            switch (modifier.getModificationType()) {
                case ADDITIVE:
                    baseValue += modifier.getAmount();
                    break;
                case MULTIPLICATIVE:
                    baseValue *= modifier.getAmount();
                    break;
                case OVERRIDE:
                    baseValue = modifier.getAmount();
                    break;
            }
        }

        return baseValue;
    }
}
