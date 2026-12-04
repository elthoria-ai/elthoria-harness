/**
 * Provider-neutral frontend contract for the world travel API.
 *
 * The compatibility REST resource intentionally has no schemaVersion field.
 */
export type WorldTravelPlanStatus =
  | 'PLANNED'
  | 'IN_PROGRESS'
  | 'ARRIVED'
  | 'BLOCKED'
  | 'CANCELLED'
  | (string & {});

export interface WorldTravelStep {
  fromHex: string | null;
  toHex: string | null;
  terrain: string | null;
  cost: number;
  difficulty: string | null;
  connectionId: string | null;
  connectionType: string | null;
  condition: string | null;
  encounterRate: number;
  regionId: string | null;
  settlementId: string | null;
  metadata: Record<string, unknown> | null;
}

export interface WorldTravelPlan {
  id: string | null;
  status: WorldTravelPlanStatus;
  originHex: string | null;
  destinationHex: string | null;
  originRegionId: string | null;
  destinationRegionId: string | null;
  originSettlementId: string | null;
  destinationSettlementId: string | null;
  currentHex: string | null;
  currentStepIndex: number;
  progressCost: number;
  totalCost: number;
  remainingCost: number;
  weeklyTravelBudget: number;
  risk: number;
  difficulty: number;
  encounterRate: number;
  startedWeek: number;
  etaWeek: number;
  completedWeek: number | null;
  route: WorldTravelStep[] | null;
  notes: string[] | null;
}

export interface WorldTravelStatusSnapshot {
  simulationId: number;
  mapEntityId: number | null;
  currentRegionId: string | null;
  currentRegionName: string | null;
  currentHexCoordinate: string | null;
  currentSettlementId: string | null;
  currentSettlementName: string | null;
  activeTravel: WorldTravelPlan | null;
  travelHistory: WorldTravelPlan[];
  currentHexMapAttributes?: Record<string, unknown>;
}

export interface WorldTravelPlanRequest {
  originHex?: string;
  destinationHex?: string;
  destinationSettlementId?: string;
  destinationRegionId?: string;
  destinationRef?: string;
  weeklyTravelBudget?: number;
  start?: boolean;
}

export interface WorldTravelPlanResponse extends WorldTravelStatusSnapshot {
  plannedTravel: WorldTravelPlan | null;
}

export interface WorldTravelCancelResponse extends WorldTravelStatusSnapshot {
  cancelledTravel: WorldTravelPlan | null;
}

export type WorldTravelStatusResponse = WorldTravelStatusSnapshot & {
  plannedTravel?: WorldTravelPlan | null;
  cancelledTravel?: WorldTravelPlan | null;
};
