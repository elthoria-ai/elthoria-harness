# @elthoria/scene-recap-extension

A framework-neutral first-party extension that turns the current Elthoria scene projection into a concise, deterministic player-facing recap.

The package owns the recap formatter, plugin manifest, command registration, and declarative footer action. It consumes only public `@elthoria/player-core` contracts and does not import Angular, application services, persistence, network transports, or browser APIs.

```ts
import {
  SCENE_PLAYER_SCENE_RECAP_PLUGIN,
  createScenePlayerSceneRecap
} from '@elthoria/scene-recap-extension';

const recap = createScenePlayerSceneRecap(playerViewModel);
await pluginRegistry.install(SCENE_PLAYER_SCENE_RECAP_PLUGIN);
```

The command remains synchronized with the host-provided player view-model stream and releases its subscription during plugin disposal. Recap text normalizes blank optional fields and terminal punctuation while preserving scene, location, situation, and cast order.

Install a compatible `@elthoria/player-core@^0.6.0` alongside this package. Its optional `@elthoria/world-simulation-api@^1.0.0` peer mirrors the player plugin SDK's negotiated world type surface; the recap extension itself requests no world authority. Package releases follow semantic versioning.
