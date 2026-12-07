package ai.elthoria.services;

import ai.elthoria.models.*;
import ai.elthoria.repositories.*;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.BuffLoadoutDTO;
import ai.elthoria.repositories.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import javax.persistence.EntityNotFoundException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service for managing buff loadouts.
 * Buff loadouts are saved configurations of buffs that can be quickly applied to characters.
 */
@Service
@RequiredArgsConstructor
public class BuffLoadoutService {

    private final BuffLoadoutRepository buffLoadoutRepository;
    private final BuffRepository buffRepository;
    private final CharacterRepository characterRepository;
    private final CharacterBuffRepository characterBuffRepository;
    private final GameRepository gameRepository;
    private final EntityManager entityManager;

    /**
     * Get all loadouts for a specific game
     */
    @Transactional(readOnly = true)
    public List<BuffLoadout> getLoadoutsByGame(Long gameId) {
        return buffLoadoutRepository.findByGameIdWithEntries(gameId);
    }

    /**
     * Get all loadouts for a specific game as DTOs
     */
    @Transactional(readOnly = true)
    public List<BuffLoadoutDTO> getLoadoutDTOsByGame(Long gameId) {
        return getLoadoutsByGame(gameId).stream()
                .map(BuffLoadoutDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get a single loadout by ID
     */
    @Transactional(readOnly = true)
    public Optional<BuffLoadout> getLoadoutById(Long id) {
        return buffLoadoutRepository.findByIdWithEntries(id);
    }

    /**
     * Get a single loadout by ID as DTO
     */
    @Transactional(readOnly = true)
    public Optional<BuffLoadoutDTO> getLoadoutDTOById(Long id) {
        return getLoadoutById(id).map(BuffLoadoutDTO::fromEntity);
    }

    /**
     * Create a new loadout
     */
    @Transactional
    public BuffLoadout createLoadout(BuffLoadoutDTO dto) {
        // Verify game exists
        Game game = gameRepository.findById(dto.getGameId())
                .orElseThrow(() -> new EntityNotFoundException("Game not found with id: " + dto.getGameId()));

        BuffLoadout loadout = BuffLoadout.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .game(game)
                .createdAt(LocalDateTime.now())
                .entries(new ArrayList<>())
                .build();

        // Add entries with resolved buff references
        if (dto.getEntries() != null) {
            for (var entryDTO : dto.getEntries()) {
                if (entryDTO.getBuffId() != null) {
                    Buff buff = buffRepository.findById(entryDTO.getBuffId())
                            .orElseThrow(() -> new EntityNotFoundException("Buff not found with id: " + entryDTO.getBuffId()));
                    loadout.addEntry(buff, entryDTO.getSortOrder());
                }
            }
        }

        return buffLoadoutRepository.save(loadout);
    }

    /**
     * Update an existing loadout
     */
    @Transactional
    public BuffLoadout updateLoadout(Long id, BuffLoadoutDTO dto) {
        BuffLoadout loadout = buffLoadoutRepository.findByIdWithEntries(id)
                .orElseThrow(() -> new EntityNotFoundException("Loadout not found with id: " + id));

        loadout.setName(dto.getName());
        loadout.setDescription(dto.getDescription());
        loadout.setUpdatedAt(LocalDateTime.now());

        // Clear and rebuild entries
        loadout.clearEntries();

        if (dto.getEntries() != null) {
            for (var entryDTO : dto.getEntries()) {
                if (entryDTO.getBuffId() != null) {
                    Buff buff = buffRepository.findById(entryDTO.getBuffId())
                            .orElseThrow(() -> new EntityNotFoundException("Buff not found with id: " + entryDTO.getBuffId()));
                    loadout.addEntry(buff, entryDTO.getSortOrder());
                }
            }
        }

        return buffLoadoutRepository.save(loadout);
    }

    /**
     * Delete a loadout
     */
    @Transactional
    public void deleteLoadout(Long id) {
        if (!buffLoadoutRepository.existsById(id)) {
            throw new EntityNotFoundException("Loadout not found with id: " + id);
        }
        buffLoadoutRepository.deleteById(id);
    }

    /**
     * Apply a loadout to a single character.
     * Enables all buffs in the loadout for the character.
     * Creates CharacterBuff relationships if they don't exist.
     *
     * @return List of CharacterBuffs that were enabled
     */
    @Transactional
    public List<CharacterBuff> applyLoadoutToCharacter(Long loadoutId, Long characterId) {
        BuffLoadout loadout = buffLoadoutRepository.findByIdWithEntries(loadoutId)
                .orElseThrow(() -> new EntityNotFoundException("Loadout not found with id: " + loadoutId));

        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new EntityNotFoundException("Character not found with id: " + characterId));

        List<CharacterBuff> result = new ArrayList<>();

        for (BuffLoadoutEntry entry : loadout.getEntries()) {
            Buff buff = entry.getBuff();

            // Find or create CharacterBuff relationship
            Optional<CharacterBuff> existingOpt = characterBuffRepository.findByCharacterIdAndBuffIdOrderById(characterId, buff.getId()).stream().findFirst();

            CharacterBuff characterBuff;
            if (existingOpt.isPresent()) {
                characterBuff = existingOpt.get();
                characterBuff.setEnabled(true);
            } else {
                characterBuff = CharacterBuff.builder()
                        .character(character)
                        .buff(buff)
                        .enabled(true)
                        .build();
            }

            characterBuff = characterBuffRepository.save(characterBuff);
            result.add(characterBuff);
        }

        entityManager.flush();
        return result;
    }

    /**
     * Apply a loadout to multiple characters.
     *
     * @return Map of character ID to list of CharacterBuffs enabled
     */
    @Transactional
    public List<CharacterBuff> applyLoadoutToCharacters(Long loadoutId, List<Long> characterIds) {
        List<CharacterBuff> allResults = new ArrayList<>();

        for (Long characterId : characterIds) {
            List<CharacterBuff> characterResults = applyLoadoutToCharacter(loadoutId, characterId);
            allResults.addAll(characterResults);
        }

        return allResults;
    }

    /**
     * Create a loadout from a character's currently active buffs.
     */
    @Transactional
    public BuffLoadout createFromCharacterActiveBuffs(Long characterId, String name, String description, Long gameId) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new EntityNotFoundException("Character not found with id: " + characterId));

        Game game = gameRepository.findById(gameId)
                .orElseThrow(() -> new EntityNotFoundException("Game not found with id: " + gameId));

        // Get all active buffs for the character
        List<CharacterBuff> activeBuffs = characterBuffRepository.findByCharacterAndEnabled(character, true);

        BuffLoadout loadout = BuffLoadout.builder()
                .name(name)
                .description(description)
                .game(game)
                .createdAt(LocalDateTime.now())
                .entries(new ArrayList<>())
                .build();

        int sortOrder = 0;
        for (CharacterBuff cb : activeBuffs) {
            if (cb.getBuff() != null) {
                loadout.addEntry(cb.getBuff(), sortOrder++);
            }
        }

        return buffLoadoutRepository.save(loadout);
    }

    /**
     * Check if a loadout name already exists for a game
     */
    @Transactional(readOnly = true)
    public boolean loadoutNameExists(String name, Long gameId) {
        return buffLoadoutRepository.existsByNameAndGameId(name, gameId);
    }

    /**
     * Get the count of loadouts for a game
     */
    @Transactional(readOnly = true)
    public long getLoadoutCount(Long gameId) {
        return buffLoadoutRepository.countByGameId(gameId);
    }
}
