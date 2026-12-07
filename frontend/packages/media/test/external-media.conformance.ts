import {
  ELTHORIA_MEDIA_VERSION,
  MediaAsset,
  MediaAssetSharePayload,
  MediaGenerationRequest,
  SceneMediaDetailService,
  SceneMediaStateService
} from '@elthoria/media';

const asset: MediaAsset = {
  id: 'asset-1',
  kind: 'image',
  name: 'Forest',
  uri: '/media/forest',
  source: 'catalog',
  status: 'READY',
  tags: ['forest'],
  metadata: {}
};

const generation: MediaGenerationRequest = {
  sceneId: 'scene-1',
  cueId: 'backdrop',
  kind: 'image',
  prompt: 'A quiet forest',
  options: {}
};

const share: MediaAssetSharePayload = {
  schemaVersion: 'elthoria.media-share.v1',
  asset,
};

const state = new SceneMediaStateService();
const detail = new SceneMediaDetailService();
state.assetForCue(
  { id: 'scene-1', media: { cues: [{ id: 'backdrop', assetRef: 'asset-1', optional: false }] } },
  [asset],
  {},
  { id: 'backdrop', assetRef: 'asset-1', optional: false }
);
detail.resolveKeyboardAction('ArrowRight', [asset], asset);
void [ELTHORIA_MEDIA_VERSION, generation, share];
