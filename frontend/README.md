# Harness frontend primitives

These npm packages are owned by Elthoria's harness, independently of the game
Angular application. Maven does not invoke Node or require a browser to build
the Java harness modules.

## Integration runtime

`packages/integration-runtime` owns framework-neutral integration discovery,
capability registration and payload-based action dispatch. It publishes public
ESM/CommonJS exports and TypeScript declarations; no Angular or game code is
part of its dependency graph.

```sh
npm --prefix frontend/packages/integration-runtime ci
npm --prefix frontend/packages/integration-runtime test
npm pack ./frontend/packages/integration-runtime --pack-destination /path/to/consumer/vendor
```

Commands above run from the harness repository root. The package includes its
own compiler, build helper and tests instead of reusing the game's toolchain.

The game currently consumes `@elthoria/integration-runtime@1.0.0` as a pinned
vendored `.tgz`, recorded with integrity in its npm lockfile. This keeps its
unpublished dependency reproducible without a sibling checkout or source
symlink. After packing a new version, update the game artifact, dependency and
lockfile together. A registry release can replace the file dependency later.

## Extraction boundary

This first tranche moves only the integration runtime. Scene-specific
integration UI, world/board SDKs and the game Angular shell remain game-owned.
Asset/media UI and content-workbench orchestration are subsequent extraction
candidates, not dependencies of this package.
