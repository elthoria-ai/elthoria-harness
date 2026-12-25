# Installation, Builds & Spin Packaging

Elthoria Harness (`elthoria-harness`) is a **100% self-contained** tabletop runtime, MCP server, and distribution repository — bundling all rules, JPA persistence, Flyway migrations, 358 MCP tools, 16 zero-Angular TypeScript SDKs, and 4 browser apps without requiring an `elthoria-game` checkout. Downstream `elthoria-game` consumes `elthoria-tabletop-runtime` to add its Angular Studio SPA and private Mythic adapters, while the upstream [Kompile](https://getkompile.github.io/kompile/) runtime powers the CLI/Web AI harness.

---

## Repository architecture & boundary

| Repository | Owns | Artifacts |
| --- | --- | --- |
| **`elthoria-harness`** | Full self-contained headless runtime: domain & rules engine, gameplay/scene/world-sim runtimes, authoring/content/PDF/map-DSL libraries, `elthoria-workbench-runtime` (zero-JPA workbench/WAL/backup), `elthoria-tabletop-runtime` (JPA entities/repos, Flyway migrations, headless REST APIs, `ElthoriaMcpProviders` with 358 MCP tools / 11 resources / 17 prompts), `elthoria-mcp-server`, `elthoria` launcher, and 16 zero-Angular TypeScript SDKs + 4 browser apps (`frontend/`) | `org.example:elthoria-bom`, `elthoria-tabletop-runtime`, `elthoria-workbench-runtime`, `elthoria-mcp-server`, `elthoria-*`, `@elthoria/*` |
| **`elthoria-game`** | Optional downstream Spring Boot Studio host (`Application`), private Mythic adapters (`MythicGMEService`, `MythicTableService`, `MythicTableController`, `resources/mythic/**`), Angular Studio SPA + Angular `*-ui` libraries, and E2E tests (consumes `elthoria-tabletop-runtime`) | `org.example:campaign-builder` (retained artifact coordinate) |
| **Upstream `kompile`** | Native CLI/Web harness, auth/model routing, Enforcer/Judge, subagents, local ML runtime, crawl/RAG/graph engine | `~/.kompile/bin/kompile` ([Kompile Installation ↗](https://getkompile.github.io/kompile/getting-started/installation)) |

---

## Building from source

### 1. Build the self-contained harness & MCP server (no `elthoria-game` checkout needed)

On a fresh machine that does not yet have `kompile-graph-reasoning:0.1.0-SNAPSHOT` in `~/.m2/repository`, install it once from upstream [GetKompile/kompile](https://github.com/GetKompile/kompile):

```bash
git clone --depth 1 https://github.com/GetKompile/kompile.git /tmp/kompile
mvn -f /tmp/kompile/pom.xml \
  -pl kompile-app/kompile-data/kompile-graphs/kompile-graph-reasoning -am \
  -DskipTests -Dkompile.skip.nd4j.backend=true install
```

Then build and test `elthoria-harness` completely standalone:

```bash
# Install all elthoria-* harness libraries (including elthoria-workbench-runtime and elthoria-tabletop-runtime)
mvn -DskipTests install

# Focused unit tests (no model serving or application startup)
mvn -pl elthoria-domain,elthoria-integrations,elthoria-rules-engine -am test

# Build and verify the self-contained MCP server (boots all 358 tools, 11 resources, 17 prompts with zero elthoria-app.jar)
./mvnw -pl elthoria-mcp-server -am test
./mvnw -pl elthoria-mcp-server -am package
```

### 2. Optional: compose with a downstream `elthoria-game` app JAR (`-Delthoria.dist`)

As of **`v0.1.4`**, `elthoria-mcp-server` and `./build-dist.sh any` bundle `elthoria-tabletop-runtime` natively and run completely standalone without `elthoria-app.jar`. Only use the downstream composition flow below if you explicitly want to bundle a custom `elthoria-game` (`org.example:campaign-builder`) shaded JAR alongside the launcher:

```bash
# Step A: Install the harness artifacts (including elthoria-tabletop-runtime)
mvn -DskipTests install

# Step B: Build and install the downstream game application artifact from its own checkout
mvn -f /path/to/elthoria-game/pom.xml -Delthoria.dist -DskipTests install

# Step C: Compose the headless distribution under elthoria-mcp-server/target/elthoria/
./mvnw -pl elthoria-mcp-server -am package -Delthoria.dist -DskipTests
```

If the downstream game artifact version differs from `1.0-SNAPSHOT`, pass `-Delthoria.game.version=<version>` during Maven composition and `ELTHORIA_GAME_VERSION=<version>` when invoking the source launcher.

### 3. Optional: include compiled web play panels (`-Delthoria.web`)

Headless builds never require Node or Angular. You can now build the self-contained, **zero-Angular** `elthoria-play-panels` bundle (Tactical Board, Hex Board tab, and World Inspection) directly inside `elthoria-harness` and stage it into the distribution:

```bash
npm --prefix frontend install
npm --prefix frontend run build

mvn -nsu -pl elthoria-mcp-server -am package -Delthoria.dist -Delthoria.web \
  -Delthoria.game.web.dir="$(pwd)/frontend/apps/elthoria-play-panels/dist"
```

### 4. Frontend SDKs, browser apps & integration runtime

The `frontend/` workspace builds all **16 framework-neutral TypeScript SDKs** (`@elthoria/hex-board`, `@elthoria/hex-board-view`, `@elthoria/tactical-grid`, `@elthoria/tactical-grid-view`, `@elthoria/world-travel`, `@elthoria/world-simulation-api`, `@elthoria/world-simulation-http`, `@elthoria/scene-journal`, `@elthoria/media`, `@elthoria/oracle`, `@elthoria/quest-generation`, `@elthoria/world-lore`, `@elthoria/entity-authoring`, `@elthoria/player-core`, `@elthoria/scene-recap-extension`, `@elthoria/session-export-integration`) plus **4 zero-Angular browser apps** (`elthoria-play-panels`, `hex-board-host`, `tactical-board-host`, `embedded-single-player`):

```bash
npm --prefix frontend install
npm --prefix frontend test
```

`@elthoria/integration-runtime` continues to build and test independently under `frontend/packages/integration-runtime`:

```bash
npm --prefix frontend/packages/integration-runtime ci
npm --prefix frontend/packages/integration-runtime test
```

### 5. One-command install & self-contained distribution (`install.sh` / `./build-dist.sh any`)

Install the latest verified release directly into `~/.elthoria` (bundles Kompile CLI + Web Chat, the self-contained Elthoria MCP server + `elthoria-tabletop-runtime` with 358 MCP tools, GM role & skills, and zero-Angular Tactical/Hex/World web panels — no `elthoria-game` build needed):

```bash
# macOS & Linux
curl -fsSL https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.sh | bash

# Pin a specific version or release channel:
curl -fsSL https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.sh | bash -s -- --version 0.1.4
curl -fsSL https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.sh | bash -s -- --channel prerelease
```

```powershell
# Windows (PowerShell)
irm https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.ps1 | iex
```

To build the same self-contained `elthoria-harness-<version>-any.zip` archive locally from source in one command:

```bash
./build-dist.sh any
```

#### Building against an installed Kompile

`./build-dist.sh any --kompile-home ~/.kompile` builds the same layout without a bundled `runtime/kompile`. The launcher then runs your installed Kompile, so the build picks up engine features that are newer than the bundled public release. Use it for local installs only, not for publishing. Install the result by unpacking the archive and running its `install.sh` (see below).

Either way, the build checks the Kompile it targets. Product-host channel management (the **Chat Channels** page in `elthoria web` and live session attach; see [Running a Discord Table](/gm/discord)) is enabled in `product-chat-policy.json` automatically when every policy parser in that Kompile accepts it. Its settings come from `elthoria-mcp-server/src/main/harness/product-chat-channels.json`. Current bundled `0.1.0-rc.3` builds include the harness channel runtime so `channels` is enabled automatically; older engines without channel support ship without `channels`.

Pushing a `v*` tag (or dispatching `.github/workflows/release.yml`) automatically runs `.github/workflows/build-java-distributions.yml`, verifies checksums and archive integrity, and publishes `elthoria-harness-<version>-any.zip`, `elthoria-harness-any.zip`, `elthoria-play-panels.zip`, `elthoria-mcp-server.jar`, `jbang-catalog.json`, and `.sha256` files to GitHub Releases.

---

## Installing into `~/.elthoria`

```bash
./elthoria-mcp-server/install.sh
# Or explicitly from a composed distribution directory:
elthoria-mcp-server/target/elthoria/install.sh elthoria-mcp-server/target/elthoria
```

The installer:

- Stores versioned releases under `${ELTHORIA_INSTALL_DIR:-~/.elthoria}/components/elthoria/`
- Atomically publishes `${ELTHORIA_INSTALL_DIR:-~/.elthoria}/bin/elthoria`
- Keeps `~/.kompile` completely untouched (set `KOMPILE_INSTALL_DIR` only to select which existing Kompile runtime to reuse)

Verify the installation:

```bash
~/.elthoria/bin/elthoria doctor
```

---

## Full self-contained `.kspin` distribution (`elthoria spin build`)

For offline or turnkey deployments that bundle the full Kompile runtime, bundled Java, the self-contained Elthoria server runtime (`elthoria-mcp-server` + `elthoria-tabletop-runtime`, plus an optional downstream `elthoria-app.jar`), web policy, panels, skills, and the `elthoria-gm` role into a single checksum-verified archive, use Kompile's spin lifecycle ([Upstream Kompile Spins ↗](https://getkompile.github.io/kompile/cli/spins)):

```bash
elthoria-mcp-server/elthoria spin build \
  --runtime-dir /releases/kompile-full \
  --output /releases/elthoria-1.0.kspin

# Optionally include curated models/pipelines/workflows from a clean authoring project:
elthoria-mcp-server/elthoria spin build \
  --runtime-dir /releases/kompile-full \
  --project-dir /authoring/elthoria-project \
  --output /releases/elthoria-curated.kspin
```

Install the resulting `.kspin` into a **fresh** product home (do not overwrite a legacy sidecar `~/.elthoria` install):

```bash
kompile spin install /releases/elthoria-1.0.kspin --home ~/.elthoria-spin
~/.elthoria-spin/bin/elthoria web
```

> [!WARNING]
> **Never package live campaign data or credentials.** Live campaign workspaces, H2 databases, user caches, and provider credentials are rejected as spin packaging inputs. Keep `--signing-key` outside the source tree.

---

## Connecting external MCP clients

You can connect any MCP-capable harness directly to `elthoria server`.

### Claude Desktop / `.mcp.json` (stdio)

```json
{
  "mcpServers": {
    "elthoria": {
      "command": "elthoria",
      "args": ["server", "--transport", "stdio", "--port", "0"]
    }
  }
}
```

### Codex CLI & Gemini / Antigravity (shared localhost SSE)

Start one localhost server:

```bash
~/.elthoria/bin/elthoria server --transport sse --port 8083 --server.address=127.0.0.1
```

Then register the exact `/mcp/sse` endpoint (note: not `/sse`):

```bash
# Codex CLI
codex mcp add elthoria --url http://127.0.0.1:8083/mcp/sse

# Gemini CLI
gemini mcp add elthoria http://127.0.0.1:8083/mcp/sse
```

### Polling startup readiness cleanly (`--ready-file`)

Because JPA initialization takes a few seconds, automated harnesses should pass `--ready-file` instead of sleeping for an arbitrary timeout:

```bash
~/.elthoria/bin/elthoria server --transport stdio --port 0 \
  --ready-file /tmp/elthoria-mcp.ready
```

`McpReadyFileListener` writes the file on `ApplicationReadyEvent` after every tool, resource, and prompt provider has registered. For isolated ephemeral test runs, add `--spring.datasource.url=jdbc:h2:mem:<unique-id>;DB_CLOSE_DELAY=-1`.

---

## Persistence, backups & data hygiene

- Keep `ELTHORIA_DATA_DIR` and `ELTHORIA_RUNTIME_DIR` outside any Git checkout (defaults live under `~/.elthoria/`).
- Stop the server before taking filesystem-level H2 backups so `.mv.db` files stay consistent.
- Never commit `.mv.db`, `.trace.db`, SQL dumps, WAL archives, crawl artifacts, graph snapshots, or private rulebook PDFs to source control.
- Validate release hygiene from the repository root with:

```bash
python3 tools/release/test_check_release.py -v
python3 tools/release/check_release.py --root . --manifest release/manifest.json --json
```
