import { BehaviorSubject, Observable } from 'rxjs';

import { ScenePlayerCapabilityManifest } from './scene-player-capability-manifest';

export type ScenePlayerCapabilityManifestSource = () => ScenePlayerCapabilityManifest;

/**
 * Framework-neutral live view of the player's registered capabilities.
 *
 * The source is evaluated only when a consumer asks for a snapshot or when the
 * composition root refreshes after a public registration/disposal.
 */
export class ScenePlayerCapabilityManifestStore {
  private readonly subject: BehaviorSubject<ScenePlayerCapabilityManifest>;
  readonly manifest$: Observable<ScenePlayerCapabilityManifest>;

  constructor(private readonly source: ScenePlayerCapabilityManifestSource) {
    this.subject = new BehaviorSubject(source());
    this.manifest$ = this.subject.asObservable();
  }

  snapshot(): ScenePlayerCapabilityManifest {
    return this.source();
  }

  refresh(): ScenePlayerCapabilityManifest {
    const manifest = this.source();
    this.subject.next(manifest);
    return manifest;
  }

  destroy(): void {
    this.subject.complete();
  }
}
