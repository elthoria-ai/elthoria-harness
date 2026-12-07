import { Observable, Subscription } from 'rxjs';

import { SceneExperience } from './scene/scene-experience.model';
import { SceneSessionTransferState } from './scene-player-port-contracts.model';
import { ScenePlayerExtensionRegistry } from './scene-player-extension';
import {
  ScenePlayerRoute,
  ScenePlayerRuntimeCallbacks
} from './scene-player-runtime.model';
import { ScenePlayerSessionService } from './scene-player-session';
import { ScenePlayerViewModel } from './scene-player-contracts.model';

export interface ScenePlayerEventLifecycleBridgeDependencies {
  readonly extensionRegistry: ScenePlayerExtensionRegistry;
  readonly sessionService: Pick<ScenePlayerSessionService, 'handleImport'>;
}

export class ScenePlayerEventLifecycleBridge {
  constructor(private readonly dependencies: ScenePlayerEventLifecycleBridgeDependencies) {}

  bindState(viewModel$: Observable<ScenePlayerViewModel>): Subscription {
    return viewModel$.subscribe(viewModel => {
      this.dependencies.extensionRegistry.emit({ type: 'state-changed', viewModel });
    });
  }

  onStarted(route: ScenePlayerRoute): void {
    this.dependencies.extensionRegistry.emit({ type: 'started', route });
  }

  onScenesLoaded(scenes: SceneExperience[], callbacks: ScenePlayerRuntimeCallbacks): void {
    this.dependencies.extensionRegistry.emit({ type: 'scenes-loaded', scenes });
    callbacks.onScenes?.(scenes);
  }

  onSessionImported(state: SceneSessionTransferState): void {
    this.dependencies.sessionService.handleImport(state);
    this.dependencies.extensionRegistry.emit({ type: 'session-imported', state });
  }

  onStopped(): void {
    this.dependencies.extensionRegistry.emit({ type: 'stopped' });
  }
}
