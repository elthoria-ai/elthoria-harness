# Elthoria Harness Frontend SDKs & Web Play Apps

This directory holds **framework-neutral, zero-Angular** TypeScript SDK packages and managed browser/Node play apps owned by `elthoria-harness`. Maven does not invoke Node or require a browser to build the Java harness modules.

## Workspace layout

### Board, World-Simulation & Player SDKs (`frontend/package.json` workspace — 16 packages)

| Package | Exports | Purpose |
| --- | --- | --- |
| [`packages/hex-board`](packages/hex-board) | `@elthoria/hex-board` | Persisted hex-board snapshot/command validation, `HexBoardHttpClient`, and `HexBoardSession` |
| [`packages/hex-board-view`](packages/hex-board-view) | `@elthoria/hex-board-view` | Vanilla DOM hex renderer (`DomTileDrawer`, `HexBoardView`) and `<elthoria-hex-board>` custom element |
| [`packages/tactical-grid`](packages/tactical-grid) | `@elthoria/tactical-grid` | Tactical grid geometry, revision-bound `TacticalGridController`, `TacticalBoardHttpClient`, and `TacticalBoardSession` |
| [`packages/tactical-grid-view`](packages/tactical-grid-view) | `@elthoria/tactical-grid-view`, `./custom-element`, `./browser` | Zero-Angular DOM tactical board renderer (`TacticalGridView`, `TacticalPresentationModel`) and `<elthoria-tactical-board-view>` custom element |
| [`packages/world-travel`](packages/world-travel) | `@elthoria/world-travel` | Provider-neutral world-travel contracts and RxJS `SceneTravelWorkflowController` |
| [`packages/world-simulation-api`](packages/world-simulation-api) | `@elthoria/world-simulation-api`, `./read-api`, `./command-api`, `./reasoning-api`, `./contracts` | Versioned read/command/reasoning contracts, narrative candidate & decision workbench validators, and workflow controller |
| [`packages/world-simulation-http`](packages/world-simulation-http) | `@elthoria/world-simulation-http` | REST transport sources for world-simulation overview, chronology, story candidates, and decision workbench |
| [`packages/scene-journal`](packages/scene-journal) | `@elthoria/scene-journal` | Provider-neutral scene memory, journal persistence, state, and workflow |
| [`packages/media`](packages/media) | `@elthoria/media` | Provider-neutral media asset contracts, scene-media state, filtering, cue resolution, and detail navigation |
| [`packages/oracle`](packages/oracle) | `@elthoria/oracle` | Provider-neutral oracle contracts and single-player workflow runtime |
| [`packages/quest-generation`](packages/quest-generation) | `@elthoria/quest-generation` | Provider-neutral deterministic quest proposal and materialization workflow |
| [`packages/world-lore`](packages/world-lore) | `@elthoria/world-lore` | Provider-neutral world lore catalog, intake, validation, and constraint-resolution workflows |
| [`packages/entity-authoring`](packages/entity-authoring) | `@elthoria/entity-authoring` | Provider-neutral world entity catalog and revision-safe authoring workflows |
| [`packages/player-core`](packages/player-core) | `@elthoria/player-core`, `./plugin`, `./plugin-host` | Framework-neutral single-player runtime, contracts, workflows, and plugin/integration SDK |
| [`packages/scene-recap-extension`](packages/scene-recap-extension) | `@elthoria/scene-recap-extension` | Portable first-party scene recap extension for Elthoria player hosts |
| [`packages/session-export-integration`](packages/session-export-integration) | `@elthoria/session-export-integration` | Portable first-party scene and session export commands for Elthoria player hosts |

### Zero-Angular Browser & Reference Host Apps (`frontend/apps/` — 4 apps)

| App | Output | Purpose |
| --- | --- | --- |
| [`apps/elthoria-play-panels`](apps/elthoria-play-panels) | `apps/elthoria-play-panels/dist/{index.html,main.js,styles.css}` | Managed iframe play panels for `elthoria web` (`elthoria.play-panels.v1` protocol): **Tactical Board** (GM opt-in move proposals + `#inline-board` read-only mode), **Hex Board tab** (GM opt-in terrain edits when `scope.mapId` is attached), and **World Inspection** (narrative candidates & decision workbench). Strict CSP, zero Angular, zero `innerHTML`. |
| [`apps/hex-board-host`](apps/hex-board-host) | `apps/hex-board-host/dist/{index.html,main.js}` | Standalone local browser host for inspecting and GM-editing a persisted campaign hex map over HTTP. |
| [`apps/tactical-board-host`](apps/tactical-board-host) | `apps/tactical-board-host/dist/{index.html,main.js}` | Standalone local browser host for inspecting and GM-editing a persisted tactical grid board over HTTP. |
| [`apps/embedded-single-player`](apps/embedded-single-player) | `apps/embedded-single-player/dist/main.js` | Non-Angular Node/ESM reference host demonstrating `@elthoria/player-core`, `@elthoria/player-core/plugin`, `@elthoria/quest-generation`, and `@elthoria/world-simulation-api`. |

### Standalone Integration Runtime (`packages/integration-runtime`)

`packages/integration-runtime` (`@elthoria/integration-runtime`) intentionally keeps its own standalone `package-lock.json`, build helper, and conformance test suite outside the workspace so downstream consumers can continue to pack or vendor it independently:

```sh
npm --prefix frontend/packages/integration-runtime ci
npm --prefix frontend/packages/integration-runtime test
npm pack ./frontend/packages/integration-runtime --pack-destination /path/to/consumer/vendor
```

## Build & test all SDKs and browser apps

Run from the repository root:

```sh
npm --prefix frontend install
npm --prefix frontend run build     # builds all 16 SDKs (ESM/CJS/.d.ts) + all 4 apps
npm --prefix frontend test          # builds everything and runs node --test test/*.spec.cjs
```

Targeted builds:

```sh
npm --prefix frontend run build:sdks
npm --prefix frontend run build:play-panels
npm --prefix frontend run build:hex-board-host
npm --prefix frontend run build:tactical-board-host
npm --prefix frontend run build:embedded-single-player
```

## Staging web play panels into `elthoria web`

You can stage the self-contained zero-Angular `elthoria-play-panels` directly from `elthoria-harness` into `elthoria-mcp-server`'s `-Delthoria.web` profile — no Angular toolchain or game frontend checkout required:

```sh
npm --prefix frontend install
npm --prefix frontend run build

mvn -nsu -pl elthoria-mcp-server -am package -Delthoria.dist -Delthoria.web \
  -Delthoria.game.web.dir="$(pwd)/frontend/apps/elthoria-play-panels/dist"
```
