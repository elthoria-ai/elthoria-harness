import {
  ScenePlayerStateSurface,
  ScenePlayerStateSurfaceSources
} from './scene-player-state-surface.model';

export class ScenePlayerStateSurfaceService {
  constructor(private readonly sources: ScenePlayerStateSurfaceSources) {}

  createSurface(): ScenePlayerStateSurface {
    return { ...this.sources };
  }
}