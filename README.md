# Elthoria Harness

Reusable Java runtimes, contracts, MCP infrastructure and framework-neutral frontend primitives.

- Repository: https://github.com/elthoria-ai/elthoria-harness
- Game application: https://github.com/elthoria-ai/elthoria-game

This repository starts with fresh Git history. The legacy `campaign-builder` checkout is not a parent, submodule, build input or migration target.

## Ownership

The Maven reactor owns the `elthoria-*` libraries and their consumer/conformance modules: domain and rules, gameplay/scene/world runtimes, authoring/content/asset/media services, integrations, memory, AI contracts and MCP infrastructure.

`frontend/packages/integration-runtime` owns the independent `@elthoria/integration-runtime` npm package. See [frontend/README.md](frontend/README.md).

The separate game repository owns its Spring Boot application, persistence and transport adapters, Angular UI, game-local frontend packages and application/E2E tests. It consumes versioned harness artifacts, not this source tree. Existing Maven coordinates are intentionally retained during the repository split.

## Build

Requires Java 17+, Maven and access to the declared external snapshot dependencies. No native ND4J/DL4J source build is part of this reactor.

```sh
mvn -DskipTests install
# Focused source tests; no model serving or application startup:
mvn -pl elthoria-domain,elthoria-integrations,elthoria-rules-engine -am test
```

After installing or publishing the harness artifacts, the game builds in its own checkout using `elthoria.version`. The repositories need not be adjacent. External Maven dependencies are not bundled in source or silently replaced by copied JARs.

For the independent frontend package:

```sh
npm --prefix frontend/packages/integration-runtime ci
npm --prefix frontend/packages/integration-runtime test
```

## MCP launcher and optional composed distribution

See [elthoria-mcp-server/README.md](elthoria-mcp-server/README.md). The normal reactor builds the standalone launcher and reusable runtime modules without resolving or compiling the game application.

The opt-in `-Delthoria.dist` profile composes a distribution using the separately installed/published game artifact. A development launch may use `ELTHORIA_APP_JAR` or the selected game artifact in the local Maven repository; it does not search another source checkout. Optional web assets require an explicit `-Delthoria.game.web.dir=...` input. Cross-product qualification tests are opt-in and may take an explicit game fixture checkout; they are not normal build dependencies.

Runtime installations and data belong under `~/.elthoria` (or explicit configured locations), never in the repository. Do not commit databases, WAL archives, models, credentials, crawl state, dependencies or generated output.

## Publishing and compatibility

The BOM is `org.example:elthoria-bom`; the reactor parent remains `org.example:elthoria-parent`. Consumers select an installed/published harness version rather than importing this reactor as a sibling parent. The game retains `org.example:campaign-builder` as its application artifact for launcher compatibility; this is an artifact name, not a checkout dependency.

Repository separation does not imply automatic version changes, a third shared repository or a release to Maven/npm registries. Publish artifacts through the configured artifact repositories when a release is prepared.
