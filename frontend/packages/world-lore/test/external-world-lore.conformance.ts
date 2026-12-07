import { of } from 'rxjs';

import {
  ELTHORIA_WORLD_LORE_VERSION,
  WorldLoreClientPort,
  WorldLoreWorkflowController
} from '@elthoria/world-lore';

const client: WorldLoreClientPort = {
  readWorkspace: () => of({
    schemaVersion: 'elthoria.world-simulation-lore-workspace.v1',
    simulationId: 7,
    week: 1,
    title: 'Conformance',
    summary: {
      lorebookCount: 0,
      campaignLorebookCount: 0,
      inheritedGlobalLorebookCount: 0,
      enabledLorebookCount: 0,
      entryCount: 0,
      enabledEntryCount: 0,
      enabledTokenBudget: 0
    },
    lorebooks: [],
    actions: []
  }),
  loadEntries: () => of([]),
  createBook: request => of({ id: 1, ...request }),
  updateBook: (id, request) => of({ id, ...request }),
  deleteBook: () => of(void 0),
  createEntry: (_bookId, request) => of({ ...request }),
  updateEntry: (_bookId, _entryId, request) => of({ ...request }),
  deleteEntry: () => of(void 0),
  preview: () => of({ entities: [], relations: [], skippedNames: [], warnings: [] }),
  apply: () => of({
    createdEntityIds: [],
    updatedEntityIds: [],
    appliedRelationCount: 0,
    failedRelationKeys: [],
    skippedEntityNames: [],
    loreEntryIds: []
  }),
  validate: () => of({
    consistent: true,
    entityCount: 0,
    relationCount: 0,
    issueCount: 0,
    issues: []
  }),
  resolve: () => of({
    resolved: true,
    action: 'DISMISS',
    createdEntityIds: [],
    updatedEntityIds: [],
    flaggedLoreEntryIds: [],
    removedFactAtomKeys: [],
    remainingIssueKeys: []
  })
};

const controller = new WorldLoreWorkflowController(client);
controller.bindSimulation(7);
if (ELTHORIA_WORLD_LORE_VERSION !== '1.0.0' || !controller.refreshWorkspace()) {
  throw new Error('world-lore package conformance failed');
}
controller.destroy();
