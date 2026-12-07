package ai.elthoria.services;

import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.SpellBook;
import ai.elthoria.models.SpellSlotUsage;
import ai.elthoria.models.dto.SpellSlotUsageDTO;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.SpellBookRepository;
import ai.elthoria.repositories.SpellSlotUsageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.HashMap;

@Service
@RequiredArgsConstructor
public class SpellSlotUsageService {
    @Autowired
    private final SpellSlotUsageRepository spellSlotUsageRepository;
    @Autowired
    private final CharacterRepository characterRepository;
    @Autowired
    private final SpellBookRepository spellBookRepository;

    @Transactional(readOnly = true)
    public SpellSlotUsageDTO getUsage(Long characterId, Long spellBookId) {
        return spellSlotUsageRepository
                .findByCharacterIdAndSpellBookId(characterId, spellBookId)
                .map(input -> input.mapToDTO(true))
                .orElseGet(() -> SpellSlotUsageDTO.builder()
                        .character(characterRepository.getReferenceById(characterId).mapToDTO(true))
                        .spellBook(spellBookRepository.getReferenceById(spellBookId).mapToDTO(true))
                        .build());
    }

    @Transactional
    public SpellSlotUsageDTO saveUsage(SpellSlotUsageDTO usageDTO) {
        RPGCharacter character = characterRepository.findById(usageDTO.getCharacter().getId())
                .orElseThrow(() -> new EntityNotFoundException("Character not found"));
        SpellBook spellBook = spellBookRepository.findById(usageDTO.getSpellBook().getId())
                .orElseThrow(() -> new EntityNotFoundException("SpellBook not found"));

        SpellSlotUsage usage = spellSlotUsageRepository
                .findByCharacterIdAndSpellBookId(usageDTO.getCharacter().getId(), usageDTO.getSpellBook().getId())
                .orElseGet(() -> SpellSlotUsage.builder()
                        .character(character)
                        .spellBook(spellBook)
                        .usedSlots(usageDTO.getUsedSlots())
                        .build());

        usage.setUsedSlots(usageDTO.getUsedSlots());
        return spellSlotUsageRepository.save(usage).mapToDTO(true);
    }

    @Transactional
    public SpellSlotUsageDTO resetUsage(Long characterId, Long spellBookId) {
        SpellSlotUsage usage = spellSlotUsageRepository
                .findByCharacterIdAndSpellBookId(characterId, spellBookId).orElseGet(() -> SpellSlotUsage.builder()
                        .character(characterRepository.getReferenceById(characterId))
                        .spellBook(spellBookRepository.getReferenceById(spellBookId))
                        .build());
        usage.setUsedSlots(new HashMap<>());
        return spellSlotUsageRepository.save(usage).mapToDTO(true);
    }


}