# Embedded single-player reference host

This example shows how a non-Angular host can embed the public `@elthoria/player-core` and `@elthoria/world-simulation-api` packages. It resolves the primary playable world, runs deterministic commands, projects player state, publishes extension events, registers an external-system integration, and installs a rules module through `@elthoria/player-core/plugin`.

The source imports only public Elthoria package entrypoints, `rxjs`, and local example files. Its build links both local artifacts into normal package resolution, verifies the root, plugin, read, and command exports, bundles their ESM surfaces, and resolves types from emitted declarations. Reaching back into `src/app` cannot accidentally pass validation.

From `src/main/frontend`:

```bash
TMPDIR=/home/agibsonccc/.elthoria-tmp npm run example:embedded-player:test
TMPDIR=/home/agibsonccc/.elthoria-tmp node examples/embedded-single-player/dist/main.js
```

The demo uses in-memory adapters. Replace `PrimaryWorldResolverPort`, `SimCommandTransportPort`, and `SceneIntegrationAdapterContract` with REST, MCP, desktop, VTT, or automation-system adapters in a real host.
