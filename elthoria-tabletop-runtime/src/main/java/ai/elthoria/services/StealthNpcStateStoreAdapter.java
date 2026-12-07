package ai.elthoria.services;

import ai.elthoria.models.Game;
import ai.elthoria.models.dto.StealthNpcStateDTO;
import ai.elthoria.models.stealth.StealthNpcStateEntity;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.repositories.StealthNpcStateRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * JPA adapter for the shared {@link ai.elthoria.gameplay.stealth.StealthStateStore}.
 * Every operation joins the caller's transaction (REQUIRED) or starts one, and
 * takes a pessimistic row lock, so two concurrent move executions serialize
 * instead of losing queued moves. Legacy in-memory-only state is never visible
 * here — a bare npcId cannot resolve.
 */
@Component
public class StealthNpcStateStoreAdapter
        implements ai.elthoria.gameplay.stealth.StealthStateStore {

    private final StealthNpcStateRepository rows;
    private final GameRepository games;
    private final ObjectMapper mapper;

    public StealthNpcStateStoreAdapter(StealthNpcStateRepository rows,
                                       GameRepository games,
                                       ObjectMapper mapper) {
        this.rows = rows;
        this.games = games;
        this.mapper = mapper;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, readOnly = true)
    public Optional<StealthNpcStateDTO> find(Long gameId, String npcId) {
        return rows.findLocked(gameId, npcId).map(entity -> entity.toDto());
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public StealthNpcStateDTO save(Long gameId, StealthNpcStateDTO state) {
        Game game = games.findById(gameId)
                .orElseThrow(() -> new IllegalArgumentException("Campaign not found: " + gameId));
        StealthNpcStateEntity entity = rows.findLocked(gameId, state.getNpcId())
                .orElseGet(() -> StealthNpcStateEntity.fromDto(game, state, mapper));
        entity.applyDto(state, mapper);
        return rows.save(entity).toDto();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void delete(Long gameId, String npcId) {
        rows.findLocked(gameId, npcId).ifPresent(rows::delete);
    }
}
