import { SceneExperience } from './scene/scene-experience.model';
import { ScenePlayerRoute } from './scene-player-runtime.model';

export { ScenePlayerRoute } from './scene-player-runtime.model';

export interface SceneMediaDetailRouteContext {
  scene?: SceneExperience;
  syncMediaDetailFragment: (assetKey?: string) => void;
}

export interface ScenePlayerRouteAdapterPort {
  context(
    route: ScenePlayerRoute | undefined,
    scene?: SceneExperience
  ): SceneMediaDetailRouteContext;
}