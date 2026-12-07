import { ScenePlayerApi } from './scene-player-api.model';
import { ScenePlayerCommandRegistry } from './scene-player-command-registry';
import { ScenePlayerIntegrationRegistry } from './scene-player-integration-registry';
import {
  ScenePlayerCommandPort,
  ScenePlayerIntegrationPort,
  ScenePlayerMediaDetailPort,
  ScenePlayerNavigationPort,
  ScenePlayerPlaybackPort,
  ScenePlayerSessionPort,
  ScenePlayerTravelPort
} from './scene-player-ports.model';
import { ScenePlayerRuntimePort } from './scene-player-runtime.model';
import { ScenePlayerStateSurface } from './scene-player-state-surface.model';

/**
 * Framework-neutral subset returned by the player composition root.
 *
 * Concrete hosts may expose additional Angular service handles, but every
 * reusable host can rely on this stable capability surface.
 */
export interface ScenePlayerCompositionSurface {
  readonly api: ScenePlayerApi;
  readonly runtime: ScenePlayerRuntimePort;
  readonly commands: ScenePlayerCommandPort;
  readonly navigation: ScenePlayerNavigationPort;
  readonly playback: ScenePlayerPlaybackPort;
  readonly mediaDetail: ScenePlayerMediaDetailPort;
  readonly integration: ScenePlayerIntegrationPort;
  readonly session: ScenePlayerSessionPort;
  readonly travel: ScenePlayerTravelPort;
  readonly commandRegistry: ScenePlayerCommandRegistry;
  readonly integrationRegistry: ScenePlayerIntegrationRegistry;
  readonly stateSurface: ScenePlayerStateSurface;
}
