'use strict';

const assert = require('node:assert/strict');
const test = require('node:test');
const { of, firstValueFrom } = require('rxjs');

const worldTravel = require('../packages/world-travel/dist/index.cjs');
const worldSimApi = require('../packages/world-simulation-api/dist/index.cjs');
const worldSimContracts = require('../packages/world-simulation-api/dist/contracts.cjs');
const worldSimReasoning = require('../packages/world-simulation-api/dist/reasoning-api.cjs');
const worldSimHttp = require('../packages/world-simulation-http/dist/index.cjs');

test('@elthoria/world-travel exposes version and reactive workflow controller', () => {
  assert.equal(worldTravel.ELTHORIA_WORLD_TRAVEL_VERSION, '1.0.0');
  const states = [];
  const client = {
    status(simulationId) {
      return of({
        simulationId,
        mapEntityId: 4,
        currentRegionId: 'reg-1',
        currentRegionName: 'Crossroads',
        currentHexCoordinate: '0,0',
        currentSettlementId: null,
        currentSettlementName: null,
        activePlan: null
      });
    },
    plan(simulationId, request) {
      return of({
        simulationId,
        mapEntityId: 4,
        currentRegionId: 'reg-1',
        currentRegionName: 'Crossroads',
        currentHexCoordinate: '0,0',
        currentSettlementId: null,
        currentSettlementName: null,
        activePlan: {
          id: 'plan-1',
          status: 'PLANNED',
          originHex: '0,0',
          destinationHex: request.destinationHex ?? '1,0',
          originRegionId: 'reg-1',
          destinationRegionId: 'reg-2',
          originSettlementId: null,
          destinationSettlementId: null,
          currentHex: '0,0',
          currentStepIndex: 0,
          progressCost: 0,
          totalCost: 2,
          remainingCost: 2,
          weeklyTravelBudget: 3,
          risk: 0.1,
          difficulty: 1,
          encounterRate: 0.1,
          startedWeek: 1,
          etaWeek: 2,
          completedWeek: null,
          route: [],
          notes: []
        }
      });
    },
    cancel(simulationId) {
      return this.status(simulationId);
    }
  };
  const noOpScheduler = { schedule: () => 1, cancel: () => {} };
  const controller = new worldTravel.SceneTravelWorkflowController(client, noOpScheduler);
  const sub = controller.state$.subscribe(state => states.push(state));
  assert.equal(controller.load(5), true);
  assert.equal(states.at(-1).loading, false);
  assert.equal(states.at(-1).status.currentRegionName, 'Crossroads');

  assert.equal(controller.plan(5, { destinationHex: '1,0' }), true);
  assert.equal(states.at(-1).status.activePlan.id, 'plan-1');
  sub.unsubscribe();
  controller.destroy();
});

test('@elthoria/world-simulation-api and @elthoria/world-simulation-http validate candidates and decision workbench', async () => {
  assert.equal(worldSimApi.ELTHORIA_WORLD_SIMULATION_API_VERSION, '1.0.0');
  const requestedUrls = [];
  const candidatePayload = {
    schemaVersion: worldSimContracts.WORLD_NARRATIVE_CANDIDATE_SET_SCHEMA_VERSION,
    candidateSetId: 'set-w4',
    simulationId: 9,
    simulationRunId: 'run-4',
    week: 4,
    basisToken: 'basis-w4-rev1',
    candidates: [
      {
        schemaVersion: worldSimContracts.WORLD_NARRATIVE_CANDIDATE_SCHEMA_VERSION,
        id: 'cand-1',
        kind: 'POSSIBLE_EVENT',
        week: 4,
        title: 'Caravan Delay',
        summary: 'Rain floods the northern ford.',
        sourceKind: 'WORLD_EVENT',
        sourceId: 'evt-1',
        targetId: null,
        targetName: null,
        locationId: 'loc-ford',
        locationLabel: 'Northern Ford',
        plausibility: 0.85,
        urgency: 0.6,
        risk: 0.4,
        informationValue: 0.7,
        expiresInWeeks: 2,
        evidenceLabels: ['weather:storm'],
        tags: ['economy'],
        choices: []
      }
    ]
  };
  const workbenchPayload = {
    schemaVersion: worldSimContracts.WORLD_SIMULATION_DECISION_WORKBENCH_SCHEMA_VERSION,
    simulationId: 9,
    week: 4,
    title: 'Week 4 Decisions',
    summary: {
      choiceCount: 1,
      includedChoiceCount: 1,
      directChoiceCount: 1,
      investigativeChoiceCount: 0,
      highPriorityChoiceCount: 1,
      consequenceCount: 1,
      includedConsequenceCount: 1,
      dueConsequenceCount: 0,
      terminalRiskCount: 0,
      includedTerminalRiskCount: 0
    },
    choices: [
      {
        id: 'choice-1',
        label: 'Reinforce the northern watch',
        description: 'Send two scouts north.',
        importanceScore: 0.9,
        magnitude: 0.5,
        relativeBand: 'HIGH',
        domains: ['military'],
        risks: ['fatigue'],
        opportunities: ['early-warning'],
        rewards: { morale: 1 },
        sources: { eventIds: ['evt-1'], pressurePacketIds: [], situationIds: [] },
        action: { preparable: true, actionId: 'act-scout-north', targetId: 'loc-north' },
        continuity: null,
        visibility: null
      }
    ],
    consequences: [
      {
        id: 'cons-1',
        title: 'Early warning',
        description: 'Bandits spotted a day early.',
        status: 'PENDING',
        weekDue: 5,
        importanceScore: 0.7,
        magnitude: 0.4,
        horizon: 'SHORT',
        domains: ['military'],
        sourceTags: ['scout']
      }
    ],
    decisionTree: null,
    terminalRisks: []
  };

  const transport = {
    get(url) {
      requestedUrls.push(url);
      if (url.includes('narrative-candidates') || url.includes('story-candidates')) return of(candidatePayload);
      if (url.includes('decision-workbench')) return of(workbenchPayload);
      throw new Error('Unexpected URL: ' + url);
    }
  };

  const candSource = new worldSimHttp.WorldNarrativeCandidateHttpReadSource({
    baseUrl: 'https://chat.example/api/agents/chat/product/elthoria/proxy/api/world-sim',
    transport
  });
  const candSet = await firstValueFrom(candSource.candidates({ campaignId: 7, simulationId: 9 }, 12));
  assert.equal(candSet.candidates.length, 1);
  assert.equal(candSet.candidates[0].title, 'Caravan Delay');
  assert.match(requestedUrls[0], /\/api\/world-sim\/9\/story-candidates\?campaignId=7&limit=12$/);

  const wbSource = new worldSimHttp.WorldDecisionWorkbenchHttpReadSource({
    baseUrl: 'https://chat.example/api/agents/chat/product/elthoria/proxy/api/world-sim',
    transport
  });
  const wbController = new worldSimReasoning.WorldDecisionWorkbenchWorkflowController(wbSource);
  let latest = null;
  const sub = wbController.state$.subscribe(state => { latest = state; });
  wbController.synchronize({ campaignId: 7, simulationId: 9 }, 1);
  assert.equal(latest.status, 'ready');
  assert.equal(latest.workbench.choices[0].action.actionId, 'act-scout-north');
  assert.match(requestedUrls[1], /\/api\/world-sim\/9\/decision-workbench\?campaignId=7$/);
  sub.unsubscribe();
  wbController.destroy();
});
