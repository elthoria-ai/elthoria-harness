/**
 * Dependency-free data contract shared by plugin manifests, headless hosts, and
 * framework-specific player UI adapters.
 */
export const ELTHORIA_PLAYER_UI_CONTRIBUTION_ORDER_MIN = -1000 as const;
export const ELTHORIA_PLAYER_UI_CONTRIBUTION_ORDER_MAX = 1000 as const;

export type ElthoriaJsonPrimitive = string | number | boolean | null;

export type ElthoriaJsonValue =
  | ElthoriaJsonPrimitive
  | readonly ElthoriaJsonValue[]
  | { readonly [key: string]: ElthoriaJsonValue };

export type ElthoriaPlayerJsonValue = ElthoriaJsonValue;

export type ElthoriaPlayerUiPlacement =
  | 'scene-header'
  | 'scene-command-panel'
  | 'scene-footer-actions';

export interface ElthoriaPlayerUiCommandAction {
  readonly kind: 'command';
  readonly commandId: string;
  readonly payload?: ElthoriaJsonValue;
}

export type ElthoriaPlayerUiAction = ElthoriaPlayerUiCommandAction;

export interface ElthoriaPlayerUiContribution {
  readonly id: string;
  readonly kind: 'action';
  readonly placement: ElthoriaPlayerUiPlacement;
  readonly label: string;
  readonly description?: string;
  readonly ariaLabel?: string;
  readonly order?: number;
  readonly action: ElthoriaPlayerUiCommandAction;
}
