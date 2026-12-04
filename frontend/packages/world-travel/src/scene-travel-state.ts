import type { WorldTravelStatusResponse } from './world-travel.model';

export interface SceneTravelState {
  status?: WorldTravelStatusResponse;
  loading: boolean;
  mutating: boolean;
  operation?: 'plan' | 'cancel';
  error?: string;
  notice?: string;
}
