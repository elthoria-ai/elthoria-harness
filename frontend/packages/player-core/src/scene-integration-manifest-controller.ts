import { BehaviorSubject, firstValueFrom, Observable, Subscription } from 'rxjs';

import { SceneIntegrationManifest } from './scene/scene-integration-manifest.model';
import { SceneIntegrationManifestAdapterContract } from './scene-integration-adapter.model';
import {
  SceneIntegrationManifestState,
  SceneIntegrationManifestStateService
} from './scene-integration-manifest-state';

/**
 * Framework-neutral integration manifest workflow.
 *
 * The adapter supplies host-specific loading, export and clipboard behavior;
 * this controller owns lifecycle, cancellation and user-facing status state.
 */
export class SceneIntegrationManifestController {
  private state: SceneIntegrationManifestState;
  private readonly stateSubject: BehaviorSubject<SceneIntegrationManifestState>;
  private loadSubscription?: Subscription;

  readonly state$: Observable<SceneIntegrationManifestState>;

  constructor(
    private readonly sceneIntegrationAdapter: SceneIntegrationManifestAdapterContract,
    private readonly sceneIntegrationManifestStateService: SceneIntegrationManifestStateService
  ) {
    this.state = this.sceneIntegrationManifestStateService.initial();
    this.stateSubject = new BehaviorSubject(this.state);
    this.state$ = this.stateSubject.asObservable();
  }

  get currentState(): SceneIntegrationManifestState {
    return this.state;
  }

  download(): void {
    this.begin();
    this.loadSubscription?.unsubscribe();
    this.loadSubscription = this.sceneIntegrationAdapter.loadIntegrationManifest().subscribe({
      next: manifest => {
        try {
          this.sceneIntegrationAdapter.exportIntegrationManifest(manifest);
          this.update(
            this.sceneIntegrationManifestStateService.loaded(
              this.state,
              manifest,
              'Integration manifest downloaded for external tools.'
            )
          );
        } catch {
          this.update(
            this.sceneIntegrationManifestStateService.failed(
              this.state,
              'Unable to download the integration manifest.'
            )
          );
        }
      },
      error: () => {
        this.update(
          this.sceneIntegrationManifestStateService.failed(
            this.state,
            'Unable to load the integration manifest.'
          )
        );
        this.loadSubscription = undefined;
      },
      complete: () => {
        this.update(this.sceneIntegrationManifestStateService.complete(this.state));
        this.loadSubscription = undefined;
      }
    });
  }

  async copy(cachedManifest?: SceneIntegrationManifest): Promise<void> {
    this.begin();
    try {
      const manifest = cachedManifest
        || this.state.manifest
        || await firstValueFrom(this.sceneIntegrationAdapter.loadIntegrationManifest());
      const copied = await this.sceneIntegrationAdapter.copyIntegrationManifest(manifest);
      this.update(
        this.sceneIntegrationManifestStateService.loaded(
          this.state,
          manifest,
          copied
            ? 'Integration manifest copied for external tools.'
            : 'Unable to copy the integration manifest in this browser.'
        )
      );
    } catch {
      this.update(
        this.sceneIntegrationManifestStateService.failed(
          this.state,
          'Unable to copy the integration manifest in this browser.'
        )
      );
    } finally {
      this.update(this.sceneIntegrationManifestStateService.complete(this.state));
    }
  }

  destroy(): void {
    this.loadSubscription?.unsubscribe();
    this.loadSubscription = undefined;
  }

  private begin(): void {
    this.update(this.sceneIntegrationManifestStateService.begin(this.state));
  }

  private update(state: SceneIntegrationManifestState): void {
    this.state = state;
    this.stateSubject.next(state);
  }
}
