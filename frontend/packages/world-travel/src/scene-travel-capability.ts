export interface SceneTravelPanelCopy {
  eyebrow: string;
  heading: string;
  refreshLabel: string;
  currentLocationLabel: string;
  activeJourneyLabel: string;
  noActiveJourney: string;
  planHeading: string;
  destinationLabel: string;
  destinationPlaceholder: string;
  budgetLabel: string;
  startImmediatelyLabel: string;
  planAction: string;
  cancelAction: string;
  confirmCancelAction: string;
  cancelConfirmation: string;
  historyLabel: string;
}

export const DEFAULT_SCENE_TRAVEL_PANEL_COPY: Readonly<SceneTravelPanelCopy> = {
  eyebrow: 'World travel',
  heading: 'The road ahead',
  refreshLabel: 'Refresh',
  currentLocationLabel: 'Current location',
  activeJourneyLabel: 'Active journey',
  noActiveJourney: 'The party is not currently travelling.',
  planHeading: 'Plan a journey',
  destinationLabel: 'Destination',
  destinationPlaceholder: 'Settlement, region, or hex coordinate',
  budgetLabel: 'Weekly travel budget',
  startImmediatelyLabel: 'Set out immediately',
  planAction: 'Plan journey',
  cancelAction: 'Cancel journey',
  confirmCancelAction: 'Confirm cancellation',
  cancelConfirmation: 'Cancel the active journey? This keeps the party at its current position.',
  historyLabel: 'Past journeys'
};
