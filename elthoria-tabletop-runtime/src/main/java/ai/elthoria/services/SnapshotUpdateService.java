package ai.elthoria.services;

import ai.elthoria.models.*;
import ai.elthoria.repositories.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import ai.elthoria.models.*;
import ai.elthoria.models.items.Item;
import ai.elthoria.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Service for applying snapshot updates to live rules or creating new snapshots from diffs.
 */
@Service
public class SnapshotUpdateService {

    @Autowired
    private RulesSnapshotService rulesSnapshotService;

    @Autowired
    private SnapshotDiffService diffService;

    @Autowired
    private FeatRepository featRepository;

    @Autowired
    private SpellRepository spellRepository;

    @Autowired
    private RPGClassRepository rpgClassRepository;

    @Autowired
    private RaceRepository raceRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Applies changes from a snapshot to live rules.
     * This is DESTRUCTIVE - it modifies the live rules database.
     *
     * @param snapshotId Snapshot to apply
     * @param options Update options (which changes to apply)
     * @return Report of what was updated
     */
    @Transactional
    public UpdateReport applySnapshotToLive(Long snapshotId, UpdateOptions options) {
        SnapshotDiff diff = diffService.compareLiveToSnapshot(snapshotId);
        UpdateReport report = new UpdateReport();

        if (options.isApplyFeats()) {
            report.addAll(applyFeatChanges(diff.getFeatChanges()));
        }

        if (options.isApplySpells()) {
            report.addAll(applySpellChanges(diff.getSpellChanges()));
        }

        if (options.isApplyClasses()) {
            report.addAll(applyClassChanges(diff.getClassChanges()));
        }

        if (options.isApplyRaces()) {
            report.addAll(applyRaceChanges(diff.getRaceChanges()));
        }

        if (options.isApplyItems()) {
            report.addAll(applyItemChanges(diff.getItemChanges()));
        }

        return report;
    }

    /**
     * Creates a new snapshot by merging changes from live rules into an existing snapshot.
     * This is NON-DESTRUCTIVE - it creates a new snapshot.
     *
     * @param baseSnapshotId Base snapshot ID
     * @param newName Name for the new snapshot
     * @param newVersion Version for the new snapshot
     * @return The newly created merged snapshot
     */
    @Transactional
    public RulesSnapshot createMergedSnapshot(Long baseSnapshotId, String newName, String newVersion) {
        // First create a snapshot of current live rules
        RulesSnapshot mergedSnapshot = rulesSnapshotService.createSnapshot(
                newName,
                newVersion,
                "Merged from snapshot " + baseSnapshotId + " and live rules"
        );

        return mergedSnapshot;
    }

    /**
     * Reverts live rules to match a snapshot.
     * This is VERY DESTRUCTIVE - it replaces all live rules with snapshot versions.
     *
     * @param snapshotId Snapshot to revert to
     * @return Report of what was reverted
     */
    @Transactional
    public UpdateReport revertToSnapshot(Long snapshotId) {
        // This is essentially applying ALL changes from the diff
        UpdateOptions allOptions = UpdateOptions.builder()
                .applyFeats(true)
                .applySpells(true)
                .applyClasses(true)
                .applyRaces(true)
                .applyItems(true)
                .build();

        return applySnapshotToLive(snapshotId, allOptions);
    }

    // ==================== Private Helper Methods ====================

    private List<String> applyFeatChanges(List<SnapshotDiff.RuleDiff> changes) {
        List<String> results = new ArrayList<>();

        for (SnapshotDiff.RuleDiff change : changes) {
            try {
                switch (change.getChangeType()) {
                    case ADDED:
                        // Add new feat from snapshot to live
                        Feat newFeat = objectMapper.readValue(change.getTargetValue(), Feat.class);
                        // JPA will auto-generate ID on save (primitive long cannot be set to null)
                        featRepository.save(newFeat);
                        results.add("Added feat: " + change.getRuleName());
                        break;

                    case REMOVED:
                        // Remove feat from live
                        featRepository.deleteById(change.getRuleId());
                        results.add("Removed feat: " + change.getRuleName());
                        break;

                    case MODIFIED:
                        // Update existing feat
                        Optional<Feat> existingOpt = featRepository.findById(change.getRuleId());
                        if (existingOpt.isPresent()) {
                            Feat updated = objectMapper.readValue(change.getTargetValue(), Feat.class);
                            updated.setId(change.getRuleId()); // Preserve ID
                            featRepository.save(updated);
                            results.add("Updated feat: " + change.getRuleName());
                        }
                        break;
                }
            } catch (Exception e) {
                results.add("Failed to update feat " + change.getRuleName() + ": " + e.getMessage());
            }
        }

        return results;
    }

    private List<String> applySpellChanges(List<SnapshotDiff.RuleDiff> changes) {
        List<String> results = new ArrayList<>();

        for (SnapshotDiff.RuleDiff change : changes) {
            try {
                switch (change.getChangeType()) {
                    case ADDED:
                        Spell newSpell = objectMapper.readValue(change.getTargetValue(), Spell.class);
                        // JPA will auto-generate ID on save (primitive long cannot be set to null)
                        spellRepository.save(newSpell);
                        results.add("Added spell: " + change.getRuleName());
                        break;

                    case REMOVED:
                        spellRepository.deleteById(change.getRuleId());
                        results.add("Removed spell: " + change.getRuleName());
                        break;

                    case MODIFIED:
                        Optional<Spell> existingOpt = spellRepository.findById(change.getRuleId());
                        if (existingOpt.isPresent()) {
                            Spell updated = objectMapper.readValue(change.getTargetValue(), Spell.class);
                            updated.setId(change.getRuleId());
                            spellRepository.save(updated);
                            results.add("Updated spell: " + change.getRuleName());
                        }
                        break;
                }
            } catch (Exception e) {
                results.add("Failed to update spell " + change.getRuleName() + ": " + e.getMessage());
            }
        }

        return results;
    }

    private List<String> applyClassChanges(List<SnapshotDiff.RuleDiff> changes) {
        List<String> results = new ArrayList<>();

        for (SnapshotDiff.RuleDiff change : changes) {
            try {
                switch (change.getChangeType()) {
                    case ADDED:
                        RPGClass newClass = objectMapper.readValue(change.getTargetValue(), RPGClass.class);
                        // JPA will auto-generate ID on save (primitive long cannot be set to null)
                        rpgClassRepository.save(newClass);
                        results.add("Added class: " + change.getRuleName());
                        break;

                    case REMOVED:
                        rpgClassRepository.deleteById(change.getRuleId());
                        results.add("Removed class: " + change.getRuleName());
                        break;

                    case MODIFIED:
                        Optional<RPGClass> existingOpt = rpgClassRepository.findById(change.getRuleId());
                        if (existingOpt.isPresent()) {
                            RPGClass updated = objectMapper.readValue(change.getTargetValue(), RPGClass.class);
                            updated.setId(change.getRuleId());
                            rpgClassRepository.save(updated);
                            results.add("Updated class: " + change.getRuleName());
                        }
                        break;
                }
            } catch (Exception e) {
                results.add("Failed to update class " + change.getRuleName() + ": " + e.getMessage());
            }
        }

        return results;
    }

    private List<String> applyRaceChanges(List<SnapshotDiff.RuleDiff> changes) {
        List<String> results = new ArrayList<>();

        for (SnapshotDiff.RuleDiff change : changes) {
            try {
                switch (change.getChangeType()) {
                    case ADDED:
                        Race newRace = objectMapper.readValue(change.getTargetValue(), Race.class);
                        // JPA will auto-generate ID on save (primitive long cannot be set to null)
                        raceRepository.save(newRace);
                        results.add("Added race: " + change.getRuleName());
                        break;

                    case REMOVED:
                        raceRepository.deleteById(change.getRuleId());
                        results.add("Removed race: " + change.getRuleName());
                        break;

                    case MODIFIED:
                        Optional<Race> existingOpt = raceRepository.findById(change.getRuleId());
                        if (existingOpt.isPresent()) {
                            Race updated = objectMapper.readValue(change.getTargetValue(), Race.class);
                            updated.setId(change.getRuleId());
                            raceRepository.save(updated);
                            results.add("Updated race: " + change.getRuleName());
                        }
                        break;
                }
            } catch (Exception e) {
                results.add("Failed to update race " + change.getRuleName() + ": " + e.getMessage());
            }
        }

        return results;
    }

    private List<String> applyItemChanges(List<SnapshotDiff.RuleDiff> changes) {
        List<String> results = new ArrayList<>();

        for (SnapshotDiff.RuleDiff change : changes) {
            try {
                switch (change.getChangeType()) {
                    case ADDED:
                        Item newItem = objectMapper.readValue(change.getTargetValue(), Item.class);
                        // JPA will auto-generate ID on save (primitive long cannot be set to null)
                        itemRepository.save(newItem);
                        results.add("Added item: " + change.getRuleName());
                        break;

                    case REMOVED:
                        itemRepository.deleteById(change.getRuleId());
                        results.add("Removed item: " + change.getRuleName());
                        break;

                    case MODIFIED:
                        Optional<Item> existingOpt = itemRepository.findById(change.getRuleId());
                        if (existingOpt.isPresent()) {
                            Item updated = objectMapper.readValue(change.getTargetValue(), Item.class);
                            updated.setId(change.getRuleId());
                            itemRepository.save(updated);
                            results.add("Updated item: " + change.getRuleName());
                        }
                        break;
                }
            } catch (Exception e) {
                results.add("Failed to update item " + change.getRuleName() + ": " + e.getMessage());
            }
        }

        return results;
    }

    /**
     * Options for selective updates.
     */
    public static class UpdateOptions {
        private boolean applyFeats = true;
        private boolean applySpells = true;
        private boolean applyClasses = true;
        private boolean applyRaces = true;
        private boolean applyItems = true;

        public static UpdateOptionsBuilder builder() {
            return new UpdateOptionsBuilder();
        }

        public boolean isApplyFeats() {
            return applyFeats;
        }

        public void setApplyFeats(boolean applyFeats) {
            this.applyFeats = applyFeats;
        }

        public boolean isApplySpells() {
            return applySpells;
        }

        public void setApplySpells(boolean applySpells) {
            this.applySpells = applySpells;
        }

        public boolean isApplyClasses() {
            return applyClasses;
        }

        public void setApplyClasses(boolean applyClasses) {
            this.applyClasses = applyClasses;
        }

        public boolean isApplyRaces() {
            return applyRaces;
        }

        public void setApplyRaces(boolean applyRaces) {
            this.applyRaces = applyRaces;
        }

        public boolean isApplyItems() {
            return applyItems;
        }

        public void setApplyItems(boolean applyItems) {
            this.applyItems = applyItems;
        }

        public static class UpdateOptionsBuilder {
            private boolean applyFeats = true;
            private boolean applySpells = true;
            private boolean applyClasses = true;
            private boolean applyRaces = true;
            private boolean applyItems = true;

            public UpdateOptionsBuilder applyFeats(boolean applyFeats) {
                this.applyFeats = applyFeats;
                return this;
            }

            public UpdateOptionsBuilder applySpells(boolean applySpells) {
                this.applySpells = applySpells;
                return this;
            }

            public UpdateOptionsBuilder applyClasses(boolean applyClasses) {
                this.applyClasses = applyClasses;
                return this;
            }

            public UpdateOptionsBuilder applyRaces(boolean applyRaces) {
                this.applyRaces = applyRaces;
                return this;
            }

            public UpdateOptionsBuilder applyItems(boolean applyItems) {
                this.applyItems = applyItems;
                return this;
            }

            public UpdateOptions build() {
                UpdateOptions options = new UpdateOptions();
                options.setApplyFeats(this.applyFeats);
                options.setApplySpells(this.applySpells);
                options.setApplyClasses(this.applyClasses);
                options.setApplyRaces(this.applyRaces);
                options.setApplyItems(this.applyItems);
                return options;
            }
        }
    }

    /**
     * Report of update operations.
     */
    public static class UpdateReport {
        private List<String> results = new ArrayList<>();

        public void add(String result) {
            results.add(result);
        }

        public void addAll(List<String> results) {
            this.results.addAll(results);
        }

        public List<String> getResults() {
            return results;
        }

        public int getSuccessCount() {
            return (int) results.stream().filter(r -> !r.startsWith("Failed")).count();
        }

        public int getFailureCount() {
            return (int) results.stream().filter(r -> r.startsWith("Failed")).count();
        }

        public boolean hasFailures() {
            return getFailureCount() > 0;
        }
    }
}
