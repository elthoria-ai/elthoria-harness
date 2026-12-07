package ai.elthoria.services;

import ai.elthoria.models.npc.NPC;
import ai.elthoria.repositories.NPCRepository;
import ai.elthoria.roller.TableRoller;
import ai.elthoria.roller.TableRollerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ObsidianVaultImportServiceTest {

    @Test
    void parsesFantasyStatblocksYamlAndImportsNpcs(@TempDir Path tempDir) throws Exception {
        NPCService npcService = mock(NPCService.class);
        NPCRepository npcRepository = mock(NPCRepository.class);
        TableRollerRepository tableRollerRepository = mock(TableRollerRepository.class);

        when(npcRepository.findFirstByName("Captain Mara")).thenReturn(Optional.empty());
        when(npcService.createNPC(any(NPC.class))).thenAnswer(inv -> {
            NPC npc = inv.getArgument(0);
            npc.setId(42L);
            return npc;
        });

        Path note = tempDir.resolve("Captain Mara.md");
        Files.writeString(note, """
                ---
                type: npc
                faction: "[[Dockmasters Guild]]"
                ---
                # Captain Mara

                ```statblock
                name: Captain Mara
                size: Medium
                type: humanoid
                subtype: human
                alignment: lawful neutral
                ac: 16 (breastplate)
                hp: 58
                hit_dice: 9d8 + 18
                speed: 30 ft.
                stats: [16, 14, 15, 11, 13, 14]
                senses: passive Perception 14
                cr: 3
                source: Saltglass Campaign
                desc: Veteran harbor captain who suspects customs smuggling at Pier 4.
                traits:
                  - name: Sea Legs
                    desc: Advantage on saves against being knocked prone aboard a vessel.
                actions:
                  - name: Boarding Cutlass
                    desc: Melee Weapon Attack +5 to hit, reach 5 ft., hit 8 (1d8+3) slashing damage.
                ```
                """, StandardCharsets.UTF_8);

        ObsidianVaultImportService service =
                new ObsidianVaultImportService(npcService, npcRepository, tableRollerRepository);

        Map<String, Object> dryRun = service.importStatblocks(note, true, false);
        assertEquals(1, dryRun.get("statblocks_found"));
        assertEquals(1, dryRun.get("imported_count"));
        verify(npcService, never()).createNPC(any());

        Map<String, Object> applied = service.importStatblocks(note, false, false);
        assertEquals(1, applied.get("imported_count"));
        assertEquals(0, applied.get("skipped_count"));

        ArgumentCaptor<NPC> captor = ArgumentCaptor.forClass(NPC.class);
        verify(npcService).createNPC(captor.capture());
        NPC created = captor.getValue();
        assertEquals("Captain Mara", created.getName());
        assertEquals("3", created.getChallengeRating());
        assertEquals("Medium", created.getSize());
        assertEquals("humanoid", created.getCreatureType());
        assertNotNull(created.getDefense());
        assertEquals(16, created.getDefense().getAc());
        assertEquals("breastplate", created.getDefense().getAcMods());
        assertEquals("58", created.getDefense().getHp());
        assertEquals("9d8 + 18", created.getDefense().getHitDice());
        assertNotNull(created.getStatistics());
        assertEquals(16, created.getStatistics().getStrength());
        assertEquals(14, created.getStatistics().getCharisma());
        assertTrue(created.getDescription().contains("Sea Legs"));
        assertTrue(created.getDescription().contains("Boarding Cutlass"));
    }

    @Test
    void parsesMarkdownRollTablesWithRangesAndBellCurveWeights(@TempDir Path tempDir) throws Exception {
        NPCService npcService = mock(NPCService.class);
        NPCRepository npcRepository = mock(NPCRepository.class);
        TableRollerRepository tableRollerRepository = mock(TableRollerRepository.class);

        when(tableRollerRepository.findByName(any())).thenReturn(Optional.empty());
        when(tableRollerRepository.save(any(TableRoller.class))).thenAnswer(inv -> {
            TableRoller saved = inv.getArgument(0);
            saved.setId(7L);
            return saved;
        });

        Path tablesNote = tempDir.resolve("Harbor Tables.md");
        Files.writeString(tablesNote, """
                # Harbor Night Encounters

                | 1d6 | Encounter |
                | --- | --- |
                | 1-3 | Fog rolls off the channel; dock lanterns gutter out |
                | 4-5 | Dockmasters Guild patrol asks for cargo manifests |
                | 6 | Unmarked skiff slips beneath Pier 4 |

                ## NPC Reaction

                | 2d6 | Attitude |
                | --- | --- |
                | 2-5 | Hostile and defensive |
                | 6-8 | Guarded but willing to parley |
                | 9-12 | Warm and forthcoming |

                ## Deep Sea Rumors

                | d100 | Rumor |
                | --- | --- |
                | 01-95 | Routine shipping gossip |
                | 96-00 | A sunken lighthouse bell rang at midnight |

                ## Roster (Not a Roll Table)

                | Name | Faction |
                | --- | --- |
                | Mara | Dockmasters Guild |
                """, StandardCharsets.UTF_8);

        ObsidianVaultImportService service =
                new ObsidianVaultImportService(npcService, npcRepository, tableRollerRepository);

        List<ObsidianVaultImportService.ParsedRollTable> parsed =
                service.parseRollTables(Files.readString(tablesNote, StandardCharsets.UTF_8), "Harbor Tables.md");

        assertEquals(3, parsed.size(), "Should parse exactly the 3 dice roll tables and ignore the plain roster table");

        ObsidianVaultImportService.ParsedRollTable d6 = parsed.get(0);
        assertEquals("Harbor Night Encounters", d6.name());
        assertEquals(6, d6.totalWeight());
        assertEquals(3, d6.entries().get(0).weight());
        assertEquals(2, d6.entries().get(1).weight());
        assertEquals(1, d6.entries().get(2).weight());

        ObsidianVaultImportService.ParsedRollTable twoD6 = parsed.get(1);
        assertEquals("NPC Reaction", twoD6.name());
        assertEquals(36, twoD6.totalWeight());
        assertEquals(10, twoD6.entries().get(0).weight());
        assertEquals(16, twoD6.entries().get(1).weight());
        assertEquals(10, twoD6.entries().get(2).weight());

        ObsidianVaultImportService.ParsedRollTable d100 = parsed.get(2);
        assertEquals("Deep Sea Rumors", d100.name());
        assertEquals(100, d100.totalWeight());
        assertEquals(95, d100.entries().get(0).weight());
        assertEquals(5, d100.entries().get(1).weight());

        Map<String, Object> imported = service.importRollTables(tablesNote, false, false, "Obsidian");
        assertEquals(3, imported.get("tables_found"));
        assertEquals(3, imported.get("imported_count"));
        verify(tableRollerRepository).findByName("Obsidian Harbor Night Encounters");
    }

    @Test
    void inspectsRealisticSoloRpgVaultAndSkipsDotObsidian(@TempDir Path tempDir) throws Exception {
        Files.createDirectories(tempDir.resolve(".obsidian"));
        Files.writeString(tempDir.resolve(".obsidian/workspace.md"), "ignored", StandardCharsets.UTF_8);

        Files.createDirectories(tempDir.resolve("Player-Safe/Boards"));
        Files.writeString(tempDir.resolve("Player-Safe/Boards/Clues.canvas"), """
                {
                  "nodes": [
                    {"id": "n1", "type": "file", "file": "Player-Safe/Mara.md"},
                    {"id": "n2", "type": "text", "text": "Forged manifest"}
                  ],
                  "edges": [
                    {"id": "e1", "fromNode": "n1", "toNode": "n2", "label": "suspects"}
                  ]
                }
                """, StandardCharsets.UTF_8);

        Files.writeString(tempDir.resolve("Player-Safe/Dock Map.excalidraw.md"), """
                ---
                excalidraw-plugin: parsed
                ---
                # Text Elements
                Pier 4 ^abc12345
                """, StandardCharsets.UTF_8);

        Files.writeString(tempDir.resolve("Player-Safe/Mara.md"), """
                ---
                type: npc
                ---
                Links to [[Saltglass Harbor]] and [[Dockmasters Guild|Guild]].

                ```dataview
                LIST FROM #npc
                ```

                ```statblock
                name: Harbor Guard
                ac: 14
                hp: 20
                ```

                ## Watch Patrol

                | d4 | Event |
                | --- | --- |
                | 1-2 | Quiet patrol |
                | 3-4 | Suspicious footsteps |
                """, StandardCharsets.UTF_8);

        ObsidianVaultImportService service = new ObsidianVaultImportService(
                mock(NPCService.class), mock(NPCRepository.class), mock(TableRollerRepository.class));

        Map<String, Object> report = service.inspectVault(tempDir);
        assertEquals(2, report.get("markdown_notes"));
        assertEquals(1, report.get("canvas_boards"));
        assertEquals(2, report.get("canvas_nodes"));
        assertEquals(1, report.get("canvas_edges"));
        assertEquals(1, report.get("excalidraw_notes"));
        assertEquals(1, report.get("dataview_query_blocks"));
        assertEquals(2, report.get("wikilinks_unique_targets"));
        assertEquals(1, report.get("statblocks_found"));
        assertEquals(1, report.get("roll_tables_found"));
    }
}
