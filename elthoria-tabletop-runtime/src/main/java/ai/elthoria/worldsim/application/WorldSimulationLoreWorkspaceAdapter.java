package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationLoreWorkspacePort;
import ai.elthoria.application.port.WorldSimulationReferencePort;
import ai.elthoria.contracts.simulation.WorldSimulationLoreWorkspace;
import ai.elthoria.contracts.simulation.WorldSimulationReference;
import ai.elthoria.models.Lorebook;
import ai.elthoria.models.LorebookEntry;
import ai.elthoria.repositories.LorebookEntryRepository;
import ai.elthoria.repositories.LorebookRepository;
import ai.elthoria.worldsim.loreworkspace.WorldSimulationLoreWorkspaceInput;
import ai.elthoria.worldsim.loreworkspace.WorldSimulationLoreWorkspaceProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WorldSimulationLoreWorkspaceAdapter implements WorldSimulationLoreWorkspacePort {

    private final WorldSimulationReferencePort simulationReferencePort;
    private final LorebookRepository lorebookRepository;
    private final LorebookEntryRepository lorebookEntryRepository;

    @Override
    @Transactional(readOnly = true)
    public WorldSimulationLoreWorkspace read(Long simulationId) {
        WorldSimulationReference reference = simulationReferencePort.simulation(simulationId);
        Long gameId = reference == null ? null : reference.gameId();

        List<Lorebook> campaignBooks = gameId == null
                ? List.of()
                : safeList(lorebookRepository.findByScopeAndCampaignId(
                        Lorebook.LorebookScope.CAMPAIGN, gameId));
        List<Lorebook> globalBooks = safeList(
                lorebookRepository.findByScope(Lorebook.LorebookScope.GLOBAL));

        List<Long> bookIds = java.util.stream.Stream.concat(
                        globalBooks.stream(), campaignBooks.stream())
                .filter(book -> book != null && book.getId() != null)
                .map(Lorebook::getId)
                .distinct()
                .toList();
        List<WorldSimulationLoreWorkspaceInput.Entry> entries = bookIds.isEmpty()
                ? List.of()
                : safeList(lorebookEntryRepository.findByLorebookIdIn(bookIds)).stream()
                        .filter(entry -> entry != null)
                        .map(entry -> new WorldSimulationLoreWorkspaceInput.Entry(
                                entry.getLorebookId(), entry.isEnabled()))
                        .toList();

        return WorldSimulationLoreWorkspaceProjector.project(
                new WorldSimulationLoreWorkspaceInput(
                        simulationId,
                        gameId,
                        reference == null ? null : reference.name(),
                        reference == null ? 0 : reference.currentWeek(),
                        campaignBooks.stream().map(this::toInput).toList(),
                        globalBooks.stream().map(this::toInput).toList(),
                        entries));
    }

    private WorldSimulationLoreWorkspaceInput.Lorebook toInput(Lorebook book) {
        return new WorldSimulationLoreWorkspaceInput.Lorebook(
                book.getId(),
                book.getName(),
                book.getDescription(),
                book.getScope() == null ? null : book.getScope().name(),
                book.getCampaignId(),
                book.isEnabled(),
                book.getScanDepth(),
                book.getTokenBudget(),
                book.isRecursiveScanningEnabled(),
                book.getInsertionPosition() == null ? null : book.getInsertionPosition().name(),
                book.getPriority());
    }

    private <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }
}
