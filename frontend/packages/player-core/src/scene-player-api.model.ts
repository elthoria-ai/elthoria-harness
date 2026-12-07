import { Observable } from 'rxjs';

import { ScenePlayerViewModel } from './scene-player-contracts.model';
import {
  ScenePlayerCommandPort,
  ScenePlayerIntegrationPort,
  ScenePlayerMediaDetailPort,
  ScenePlayerNavigationPort,
  ScenePlayerPlaybackPort,
  ScenePlayerSessionPort,
  ScenePlayerTravelPort
} from './scene-player-ports.model';
import { ScenePlayerStateSurface } from './scene-player-state-surface.model';
import { ScenePlayerCommandDescriptor, ScenePlayerCommandRegistration } from './scene-player-command-registry';
import {
  ScenePlayerIntegrationDescriptor,
  ScenePlayerIntegrationRegistration
} from './scene-player-integration-registry';
import { ScenePlayerExtension } from './scene-player-extension';
import { ScenePlayerEventBus } from './scene-player-event-bus';
import { ScenePlayerLifecyclePort } from './scene-player-lifecycle';
import { ScenePlayerCapabilityManifest } from './scene-player-capability-manifest';

/**
 * Stable capability surface for player hosts, integrations and development tooling.
 *
 * The facade remains responsible for Angular lifecycle concerns, while consumers
 * can depend on this contract for commands, state streams and the aggregate
 * player snapshot without reaching into individual controller services.
 */
export interface ScenePlayerApi extends ScenePlayerStateSurface {
  readonly viewModel$: Observable<ScenePlayerViewModel>;
  readonly commands: ScenePlayerCommandPort;
  readonly navigation: ScenePlayerNavigationPort;
  readonly playback: ScenePlayerPlaybackPort;
  readonly mediaDetail: ScenePlayerMediaDetailPort;
  readonly integration: ScenePlayerIntegrationPort;
  readonly session: ScenePlayerSessionPort;
  readonly travel: ScenePlayerTravelPort;
  readonly capabilityManifest$: Observable<ScenePlayerCapabilityManifest>;
  readonly events$: ScenePlayerEventBus['events$'];
  readonly lifecycle$: ScenePlayerLifecyclePort['lifecycle$'];

  registerExtension(extension: ScenePlayerExtension): () => void;
  registerCommand<TPayload, TResult>(
    command: ScenePlayerCommandRegistration<TPayload, TResult>
  ): () => void;
  executeCommand<TPayload, TResult>(id: string, payload: TPayload): Promise<TResult>;
  listCommands(): readonly ScenePlayerCommandDescriptor[];
  registerIntegration(registration: ScenePlayerIntegrationRegistration): () => void;
  getIntegration(id: string): ScenePlayerIntegrationRegistration['adapter'] | undefined;
  listIntegrations(): readonly ScenePlayerIntegrationDescriptor[];
  getCapabilityManifest(): ScenePlayerCapabilityManifest;
  destroy(): void;
  syncViewModel(viewModel: ScenePlayerViewModel): void;
}
