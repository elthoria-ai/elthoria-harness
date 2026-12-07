import { Observable, Subject } from 'rxjs';

import { SceneExperience } from './scene/scene-experience.model';
import { SceneSessionTransferState } from './scene-player-port-contracts.model';
import { ScenePlayerRoute } from './scene-player-runtime.model';
import { ScenePlayerViewModel } from './scene-player-contracts.model';
import type { ScenePlayerEventBus } from './scene-player-event-bus';

export type ScenePlayerExtensionEvent =
  | { type: 'started'; route: ScenePlayerRoute }
  | { type: 'stopped' }
  | { type: 'state-changed'; viewModel: ScenePlayerViewModel }
  | { type: 'scenes-loaded'; scenes: SceneExperience[] }
  | { type: 'session-imported'; state: SceneSessionTransferState };

export interface ScenePlayerExtension {
  readonly id: string;
  onEvent(event: ScenePlayerExtensionEvent): void;
}

export interface ScenePlayerExtensionDescriptor {
  readonly id: string;
}

export interface ScenePlayerExtensionRegistryOptions {
  onError?: (
    error: unknown,
    extension: ScenePlayerExtension,
    event: ScenePlayerExtensionEvent
  ) => void;
}

/**
 * Framework-neutral extension registry for integrations and development tools.
 *
 * Extensions receive a stable event stream without depending on Angular,
 * browser services, or the concrete player facade implementation.
 */
export class ScenePlayerExtensionRegistry implements ScenePlayerEventBus {
  private readonly extensions = new Map<string, ScenePlayerExtension>();
  private readonly eventSubject = new Subject<ScenePlayerExtensionEvent>();

  readonly events$: Observable<ScenePlayerExtensionEvent> = this.eventSubject.asObservable();

  constructor(
    private readonly options: ScenePlayerExtensionRegistryOptions = {}
  ) {}

  get size(): number {
    return this.extensions.size;
  }

  register(extension: ScenePlayerExtension): () => void {
    if (!extension.id.trim()) {
      throw new Error('Player extensions require a non-empty id.');
    }
    if (this.extensions.has(extension.id)) {
      throw new Error(`Player extension "${extension.id}" is already registered.`);
    }

    this.extensions.set(extension.id, extension);
    return () => this.unregister(extension.id);
  }

  unregister(id: string): boolean {
    return this.extensions.delete(id);
  }

  list(): readonly ScenePlayerExtensionDescriptor[] {
    return Array.from(this.extensions.values()).map(extension => ({ id: extension.id }));
  }

  emit(event: ScenePlayerExtensionEvent): void {
    this.eventSubject.next(event);
    for (const extension of Array.from(this.extensions.values())) {
      try {
        extension.onEvent(event);
      } catch (error) {
        this.options.onError?.(error, extension, event);
      }
    }
  }

  clear(): void {
    this.extensions.clear();
  }
}
