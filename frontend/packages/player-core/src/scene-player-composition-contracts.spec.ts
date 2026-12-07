import {
  ScenePlayerComposition,
  ScenePlayerCompositionDependencies
} from './scene-player-composition-contracts.model';

describe('ScenePlayer composition contracts', () => {
  it('publishes composition and dependency contracts independently', () => {
    const composition = {} as unknown as ScenePlayerComposition;
    const dependencies = {} as unknown as ScenePlayerCompositionDependencies;

    expect(composition).toBeDefined();
    expect(dependencies).toBeDefined();
  });
});
