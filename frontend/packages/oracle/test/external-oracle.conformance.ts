import { of } from 'rxjs';

import {
  ELTHORIA_ORACLE_VERSION,
  WorldOracleClientPort,
  WorldOracleWorkflowController
} from '@elthoria/oracle';

const client: WorldOracleClientPort = {
  snapshot: simulationId => of({
    simulationId,
    chaosFactor: 5,
    autoAdjustChaos: true,
    tables: [],
    recentEvents: []
  }),
  catalogs: () => of({ mythicNames: ['Actions'], customNames: ['Campaign Omens'] }),
  injectTable: () => of({
    tableId: 'oracle.inline',
    name: 'Omens',
    source: 'inline',
    concept: 'Forewarning',
    magnitude: 0.8,
    weight: 1,
    applyTo: 'world',
    domains: ['rumor'],
    entryCount: 1
  }),
  updateTable: (_simulationId, tableId, request) => of({
    tableId,
    name: 'Omens',
    concept: request.concept || 'Forewarning',
    magnitude: request.magnitude || 0.8,
    applyTo: request.applyTo || 'world',
    entryCount: 1
  }),
  removeTable: () => of(void 0),
  setChaos: () => of({ chaosFactor: 6, autoAdjustChaos: false }),
  fateCheck: (_simulationId, request) => of({
    question: request.question,
    odds: request.odds,
    chaosFactor: 5,
    roll: 50,
    yesTarget: 50,
    answer: 'YES',
    exceptional: false,
    randomEvent: false,
    loggedAsCanon: false,
    narration: 'The answer is yes.'
  })
};

const controller = new WorldOracleWorkflowController(client);
if (ELTHORIA_ORACLE_VERSION !== '1.0.0' || !controller.load(7)) {
  throw new Error('oracle package conformance failed');
}
controller.destroy();
