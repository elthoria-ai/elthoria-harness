import type { Observable } from 'rxjs';

import type {
  WorldSimulationCommandPort
} from '@elthoria/world-simulation-api/command-api';
import type {
  WorldSimulationReadPort
} from '@elthoria/world-simulation-api/read-api';

import type {
  ScenePlayerCommandRegistration
} from '../scene-player-command-registry';
import type {
  ScenePlayerViewModel
} from '../scene-player-contracts.model';
import type {
  ScenePlayerExtension,
  ScenePlayerExtensionEvent
} from '../scene-player-extension';
import type {
  ScenePlayerIntegrationRegistration
} from '../scene-player-integration-registry';

import {
  ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION
} from './elthoria-player-plugin.constants';
import type {
  ElthoriaPlayerPluginState
} from './elthoria-player-plugin-state.model';
import type {
  ElthoriaPlayerUiContribution
} from './elthoria-player-ui-contribution.model';

export {
  ELTHORIA_PLAYER_PLUGIN_API_VERSION,
  ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION,
  ELTHORIA_PLAYER_PLUGIN_STATE_API_VERSION,
  ELTHORIA_PLAYER_UI_CONTRIBUTION_ORDER_MIN,
  ELTHORIA_PLAYER_UI_CONTRIBUTION_ORDER_MAX
} from './elthoria-player-plugin.constants';
export type ElthoriaPlayerPluginKind =
  | 'extension'
  | 'integration'
  | 'system-module';

export interface ElthoriaPlayerPluginDependency {
  readonly id: string;
  readonly minimumVersion?: string;
}

export interface ElthoriaPlayerPluginRequirements {
  readonly playerCoreApiVersion: number;
  readonly pluginApiVersion: number;
  readonly pluginStateApiVersion?: number;
  readonly worldSimulationReadApiVersion?: string;
  readonly worldSimulationCommandApiVersion?: string;
}

export type {
  ElthoriaJsonPrimitive,
  ElthoriaJsonValue,
  ElthoriaPlayerJsonValue,
  ElthoriaPlayerUiAction,
  ElthoriaPlayerUiCommandAction,
  ElthoriaPlayerUiContribution,
  ElthoriaPlayerUiPlacement
} from './elthoria-player-ui-contribution.model';

export interface ElthoriaPlayerPluginContributions {
  readonly commands?: readonly string[];
  readonly events?: readonly string[];
  readonly integrations?: readonly string[];
  readonly capabilities?: readonly string[];
  readonly uiContributions?: readonly ElthoriaPlayerUiContribution[];
}

export interface ElthoriaPlayerPluginManifest {
  readonly schemaVersion: typeof ELTHORIA_PLAYER_PLUGIN_MANIFEST_SCHEMA_VERSION;
  readonly id: string;
  readonly name: string;
  readonly version: string;
  readonly kind: ElthoriaPlayerPluginKind;
  readonly description?: string;
  readonly requirements: ElthoriaPlayerPluginRequirements;
  readonly dependencies?: readonly ElthoriaPlayerPluginDependency[];
  readonly contributions?: ElthoriaPlayerPluginContributions;
}

export interface ElthoriaWorldSimulationPluginContext {
  readonly read: WorldSimulationReadPort;
  readonly command?: WorldSimulationCommandPort;
  readonly readApiVersion: string;
  readonly commandApiVersion?: string;
}

export interface ElthoriaSystemModuleWorldContext
  extends ElthoriaWorldSimulationPluginContext {
  readonly command: WorldSimulationCommandPort;
  readonly commandApiVersion: string;
}

export interface ElthoriaPlayerPluginHost {
  readonly viewModel$: Observable<ScenePlayerViewModel>;
  readonly events$: Observable<ScenePlayerExtensionEvent>;
  registerCommand<TPayload, TResult>(
    command: ScenePlayerCommandRegistration<TPayload, TResult>
  ): () => void;
  registerExtension(extension: ScenePlayerExtension): () => void;
  registerIntegration(registration: ScenePlayerIntegrationRegistration): () => void;
}

export interface ElthoriaPlayerPluginContext {
  readonly pluginId: string;
  readonly state?: ElthoriaPlayerPluginState;
  readonly viewModel$: Observable<ScenePlayerViewModel>;
  readonly events$: Observable<ScenePlayerExtensionEvent>;
  readonly worldSimulation?: ElthoriaWorldSimulationPluginContext;
  registerCommand<TPayload, TResult>(
    command: ScenePlayerCommandRegistration<TPayload, TResult>
  ): () => void;
  registerExtension(extension: ScenePlayerExtension): () => void;
  registerIntegration(registration: ScenePlayerIntegrationRegistration): () => void;
}

export interface ElthoriaSystemModuleContext
  extends Omit<ElthoriaPlayerPluginContext, 'worldSimulation'> {
  readonly worldSimulation: ElthoriaSystemModuleWorldContext;
}

export type ElthoriaPlayerPluginDisposer =
  | (() => void | Promise<void>)
  | { dispose(): void | Promise<void> };

export type ElthoriaPlayerExtensionManifest =
  ElthoriaPlayerPluginManifest & {
    readonly kind: 'extension' | 'integration';
  };

export interface ElthoriaPlayerPluginDefinition {
  readonly manifest: ElthoriaPlayerExtensionManifest;
  setup(
    context: ElthoriaPlayerPluginContext
  ): void | ElthoriaPlayerPluginDisposer | Promise<void | ElthoriaPlayerPluginDisposer>;
}

export interface ElthoriaSystemModuleDefinition {
  readonly manifest: ElthoriaPlayerPluginManifest & {
    readonly kind: 'system-module';
  };
  setup(
    context: ElthoriaSystemModuleContext
  ): void | ElthoriaPlayerPluginDisposer | Promise<void | ElthoriaPlayerPluginDisposer>;
}

export type ElthoriaInstallablePlayerPlugin =
  | ElthoriaPlayerPluginDefinition
  | ElthoriaSystemModuleDefinition;

export interface ElthoriaPlayerPluginCompatibilityEnvironment {
  readonly playerCoreApiVersion: number;
  readonly pluginApiVersion: number;
  readonly pluginStateApiVersion?: number;
  readonly worldSimulationReadApiVersion?: string;
  readonly worldSimulationCommandApiVersion?: string;
  readonly installedPluginVersions?: Readonly<Record<string, string>>;
}

export interface ElthoriaInstalledPlayerPlugin {
  readonly manifest: ElthoriaPlayerPluginManifest;
  dispose(): Promise<boolean>;
}

export function defineElthoriaPlayerPlugin(
  definition: ElthoriaPlayerPluginDefinition
): ElthoriaPlayerPluginDefinition {
  return definition;
}

export function defineElthoriaSystemModule(
  definition: ElthoriaSystemModuleDefinition
): ElthoriaSystemModuleDefinition {
  return definition;
}

export {
  assertElthoriaPlayerPluginCompatible,
  cloneElthoriaPlayerPluginManifest,
  compareSemanticVersions,
  isSemanticVersion,
  validateElthoriaPlayerPluginManifest
} from './elthoria-player-plugin-manifest-contract';
