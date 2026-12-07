/**
 * Narrow, framework-neutral plugin and deterministic system-module SDK.
 *
 * Host loaders, trust policy, sandboxing, Angular providers, and UI contribution
 * rendering intentionally remain outside this entrypoint.
 */
export * from './elthoria-player-plugin.model';
export * from './elthoria-player-plugin-registry';
export * from './elthoria-player-plugin-state.model';

export type {
  ScenePlayerCommandRegistration
} from '../scene-player-command-registry';
export type {
  ScenePlayerExtension,
  ScenePlayerExtensionEvent
} from '../scene-player-extension';
export type {
  ScenePlayerIntegrationRegistration
} from '../scene-player-integration-registry';
