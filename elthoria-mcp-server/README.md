# Elthoria MCP Server (Standalone)

Thin launcher that boots the **full Campaign Builder application context headless**
(no Angular frontend) and serves the complete MCP surface — every campaign-builder
tool **plus the `elthoria_*` AI Game Master tools** — over SSE or stdio.

Any MCP-capable tool (Claude Desktop, Codex CLI, Gemini CLI, custom agents) can use
this as **its own** MCP server.

## Artifacts

| Artifact | Purpose |
|---|---|
| `elthoria-mcp-server-core` | Host-neutral runtime: SSE + stdio transports, provider-SPI registries (tools/resources/prompts), action-log wrapper, external stdio MCP server supervisor. No campaign logic. |
| `elthoria-mcp-server-gm` | The AI GM as MCP tools: `elthoria_*` namespaced tools built on the reusable `CampaignTurnService` pipeline. |
| `elthoria-mcp-server` | Thin launcher, dedicated `elthoria` command, Kompile workspace template, and optional distribution layout (this module). |

## Public headless release boundary

The intended public candidate is the complete playable headless harness: the full
application context, persistence, world simulation/graph reasoning, initiative and
combat tools, and this MCP server. The existing JPA/module layout is retained; the
server is a thin launcher and does not imply a one-repository-per-module rewrite.

Angular is experimental and separately releasable. The headless path does not
require Angular, Node, browser bundles, source maps, or `node_modules`; the existing
`ui.deps` and `ui.dev` switches belong to the separate game's opt-in development paths. User-owned generic
CSV/Markdown tables and documents may be imported into a local workspace, but this
release does not ship private campaign rows, DB exports/backups, generated corpus,
or Mythic data/classes. The root MIT license is not a substitute for third-party
asset or content provenance review.

`../release/manifest.json` is an explicit candidate allowlist. Run the bounded,
fail-closed source/artifact check from the repository root before any later clean
extraction:

```bash
python3 tools/release/test_check_release.py -v
python3 tools/release/check_release.py \
  --root . --manifest release/manifest.json --json
```

See [`release/architecture.md`](../release/architecture.md) and
[`release/user-guide.md`](../release/user-guide.md) for boundaries, local
persistence, generic imports, smoke gates, and the remaining manual review list.
This packet does not publish, copy, install, or certify a release; packaging and
content owners must review the final candidate JAR and nested resource closure.

## Repository split

The game is independently published from
[elthoria-ai/elthoria-game](https://github.com/elthoria-ai/elthoria-game), with its
own Maven parent. The normal harness reactor and generic MCP core have **no build
dependency on the game**. Only running the full game launcher or opting into a game
distribution needs the separately published `org.example:campaign-builder` JAR;
these compatibility coordinates are retained.

The source launcher uses `ELTHORIA_APP_JAR` when supplied, otherwise exactly:

```text
${MAVEN_REPO_LOCAL:-$HOME/.m2/repository}/org/example/campaign-builder/${ELTHORIA_GAME_VERSION:-1.0-SNAPSHOT}/campaign-builder-${ELTHORIA_GAME_VERSION:-1.0-SNAPSHOT}.jar
```

It never searches a game checkout or falls back to a source `target` directory.
Packaged distributions continue to use `lib/elthoria-app.jar` unless explicitly
overridden with `ELTHORIA_APP_JAR`. `ELTHORIA_GAME_DIR` is not a launcher input.

For local development, first install the harness from its repository root, then
publish the game from its own checkout (which may be anywhere):

```bash
mvn -DskipTests install
mvn -f /path/to/elthoria-game/pom.xml -Delthoria.dist -DskipTests install
```

The opt-in `elthoria.dist` composition resolves the separately published game
artifact from Maven; the game's `-Delthoria.dist` build supplies the headless JAR
and legal notices. Set `-Delthoria.game.version=...` for composition when it differs
from `1.0-SNAPSHOT`, and `ELTHORIA_GAME_VERSION=...` for source-launcher lookup.
Use Maven's `-Dmaven.repo.local=...` and the launcher's `MAVEN_REPO_LOCAL` together
when selecting a non-default local repository. Legal notices are extracted from
the game JAR, not its source/target directory.

## Building

```bash
# From the harness root: launcher + tests; no game checkout/artifact required
./mvnw -pl elthoria-mcp-server -am package

# After publishing/installing the game artifact, opt into full-game composition:
# Stable bin/lib distribution under elthoria-mcp-server/target/elthoria/
./mvnw -pl elthoria-mcp-server -am package -Delthoria.dist -DskipTests
```

Source-only launcher/profile boundary assertions do not need the game:

```bash
python3 -m unittest tools.release.test_harness_board_acceptance.HarnessArtifactBoundarySourceTests -v
```

The real installed board/browser qualification is **opt-in**, not a Maven build
dependency. It may read the separately built game's browser fixtures, defaulting
to the sibling `elthoria-game` checkout; `ELTHORIA_GAME_DIR` explicitly overrides
that test-only location. Neither this test nor the harness builds the game:

```bash
ELTHORIA_GAME_DIR=/path/to/elthoria-game ELTHORIA_RUN_HARNESS_BOARD_ACCEPTANCE=1 \
  python3 -m unittest tools.release.test_harness_board_acceptance.InstalledBoardHarnessAcceptance -v
```

The distribution intentionally does **not** copy Kompile. It resolves the user's
existing `kompile` executable, but installs all Elthoria artifacts under the
dedicated `${ELTHORIA_INSTALL_DIR:-~/.elthoria}` root using the familiar `bin/`,
`lib/`, `libexec/`, and `share/` shape. Kompile's own installation and manifest
remain untouched:

```bash
./elthoria-mcp-server/install.sh
# or: elthoria-mcp-server/target/elthoria/install.sh \
#       elthoria-mcp-server/target/elthoria
```

The installer stores versioned releases below
`~/.elthoria/components/elthoria/` and atomically publishes
`~/.elthoria/bin/elthoria`. Set `ELTHORIA_INSTALL_DIR` to choose another dedicated
Elthoria root; `KOMPILE_INSTALL_DIR` only selects the Kompile runtime to reuse.

## Full Elthoria spin distribution

`elthoria spin build` composes a project-backed **full `.kspin`** using Kompile's
existing build/validate/install/launch lifecycle. It embeds the complete runtime,
not a thin prompt or a dependency on the recipient's `~/.kompile` installation.

Web panels are another explicit, optional input. `-Delthoria.web` (or
`-Pelthoria-web-dist`) requires `-Delthoria.game.web.dir` to point to the built
`elthoria-play-panels` directory; a missing/blank property fails during `validate`
with a hint. Neither the normal harness build nor headless `elthoria.dist` reads
frontend source. Build panels in the separate game checkout, then package from
the harness root:

```bash
npm --prefix /path/to/elthoria-game/elthoria-app/src/main/frontend run example:elthoria-play:build
mvn -nsu -pl elthoria-mcp-server -am package -Delthoria.dist -Delthoria.web \
  -Delthoria.game.web.dir=/path/to/elthoria-game/elthoria-app/src/main/frontend/dist/elthoria-play-panels

elthoria-mcp-server/elthoria spin build \
  --runtime-dir /releases/kompile-full \
  --output /releases/elthoria-1.0.kspin

# Optional curated models/pipelines/workflows come from an explicit clean project:
elthoria-mcp-server/elthoria spin build \
  --runtime-dir /releases/kompile-full --project-dir /authoring/elthoria-project \
  --output /releases/elthoria-curated.kspin
```

The versioned recipe `src/main/spin/components.json` requires all twelve core
runtime components, bundled Java, both Elthoria JARs, the server launcher,
managed web policy/config, compiled panels, skills and GM role. All release
roots (including legal notices and other shipped runtime components) are copied.
Missing components fail; there is no silent cli-only/thin downgrade. Standard
`.kspin` checksums plus a product file inventory record the included bytes.
Optional signing uses `--signing-key` outside the source tree. Existing staging
and archives are never deleted or overwritten.

The generic `distribution.entrypoint` routes chat, web and headless turns to
the bundled Elthoria adapter. The adapter retains its existing profile, tool
policy, sidecar lifecycle and approvals, bound to the spin's persistent workspace
and embedded runtime. Packaging never starts a game service or inference.

By default this ships model/pipeline infrastructure, not arbitrarily chosen model
weights. `--project-dir` includes the author's curated models, tokenizers,
pipelines and workflows through Kompile's project-composition validation.
Provisioning must finish before assembly; a live campaign workspace, user caches
and provider credentials are not valid packaging inputs.

Use the normal spin lifecycle to install the result into a **fresh** product home:

```bash
kompile spin install /releases/elthoria-1.0.kspin --home ~/.elthoria-spin
~/.elthoria-spin/bin/elthoria web
```

Do not point this installer at an existing legacy `~/.elthoria` sidecar install:
the standalone component symlink and spin release marker have different formats.
This build command never migrates campaigns or changes either active installation.

The full product was assembled and checksum-validated as
`~/.elthoria/qualification/elthoria-full-spin-r2/elthoria-1.0.kspin`
(11,444,568,135 bytes). It includes all fourteen JARs from the full runtime
(twelve core components plus SDK-serving/lite), bundled Java and the Elthoria
payload. Fifteen composition/actual-archive checks, sixteen project-distribution
checks and thirty-six generic spin tests passed. That is packaging/contract
validation, not a new full-spin browser or model-inference qualification.

## Dedicated Kompile harness

The repository launcher and packaged binary have the same interface:

```bash
# Interactive Kompile Chat, preloaded as the external Elthoria GM
./elthoria-mcp-server/elthoria

# One headless turn (all normal `kompile chat` model/provider flags still work)
./elthoria-mcp-server/elthoria exec "Continue from the latest scene"

# Inspect resolved Kompile, templates, and server launcher
./elthoria-mcp-server/elthoria doctor
```

On first run it creates `${ELTHORIA_HOME:-~/.elthoria}/kompile-harness` with:

- `.mcp.json`, which spawns `elthoria server --transport stdio --port 0` and
  declares the trusted `get_play_dashboard` TUI source plus exact refresh triggers;
- `.kompile/roles/elthoria-gm.md`, the external-GM role;
- `.kompile/skills/elthoria-{play,turn,recap,rules}.md`, player-facing prompt
  orchestration for common play loops;
- `.kompile/agents/elthoria-discord-gm.md`, the locked-down agent to select as
  the Harness Agent of a Discord channel in the harness Channels page (see
  `docs/gm/discord.md`);
- `AGENTS.md`, fallback grounding instructions;
- `kompile.project.json`, registering the folder with Kompile;
- `data/input_documents/elthoria/`, the managed local crawl source directory
  (kept below Kompile's `project-sources.json` bookkeeping file);
- one deterministic folder crawl profile (`<workspace-folder>-knowledge`, default
  `kompile-harness-knowledge`) whose artifacts persist under the matching
  `data/crawls/<knowledge-base>/` directory.

Kompile remains responsible for model/auth configuration, chat transcripts, memory,
permissions, role handling, tool orchestration, and the TUI. Elthoria remains a
separate full-application MCP child. The role exposes only two Elthoria MCP schemas,
`mcp_tool_search` and `mcp_tool_call` (alongside Kompile's normal platform lifecycle
tools); the latter invokes any discovered Elthoria tool without injecting hundreds
of schemas into every model request.

Set `ELTHORIA_KOMPILE` to select a non-default Kompile executable,
`ELTHORIA_INSTALL_DIR` to move the installed Elthoria component tree,
`ELTHORIA_HARNESS_DIR` to move the generated workspace, or
`ELTHORIA_HARNESS_SYNC=0` to preserve local role, skill, and instruction edits. The
launcher always replaces `.mcp.json` and validates the exact server command, dashboard
tool, empty arguments, and refresh-trigger array before trusting the workspace.
Server-relative application state is isolated under `~/.elthoria/runtime`; override
it with `ELTHORIA_RUNTIME_DIR` and the database directory with `ELTHORIA_DATA_DIR`.

### Local crawl and folder knowledge

The harness folder is the only Kompile project/knowledge identity. Elthoria does not
start a second Kompile service. The same Kompile chat process exposes
`crawl_documents`, `crawl_control`, `crawl_result`, `knowledge_status`,
`knowledge_search`, and folder-local graph tools.

```bash
# Print the exact shared paths and local knowledge-base id
~/.elthoria/bin/elthoria knowledge paths

# Put PDFs, Markdown, JSON, rulebooks, and campaign documents here
cp my-rulebook.pdf ~/.elthoria/kompile-harness/data/input_documents/elthoria/

# Run the existing Kompile offline crawl against the managed source directory
~/.elthoria/bin/elthoria crawl

# Inspect or change the generated Kompile project/profile configuration
~/.elthoria/bin/elthoria project crawl-list
```

Within chat, use `knowledge_status` and `knowledge_search` directly. The
Elthoria MCP tool `elthoria_knowledge_workspace` returns the resolved workspace,
source directory, knowledge-base id, crawl directory, graph path, and relevant
Kompile tool names. `ELTHORIA_WORKSPACE`, `ELTHORIA_KNOWLEDGE_SOURCES_DIR`, and
`ELTHORIA_KNOWLEDGE_BASE` override the defaults while preserving one folder identity.

Folder-local mode is enabled only by the generated `.mcp.json` child contract.
Launching `elthoria server` directly keeps the legacy remote-RAG surface available
for Claude/Codex/Gemini consumers and accepts normal `kompile.remote.*` overrides;
it does not claim that those clients own Kompile's local tools.

## Running only the MCP server

The launcher classes are thin; application classes and dependencies come from the
separately published shaded `campaign-builder` JAR. For a direct Java invocation,
use the same explicit artifact selection as the source launcher, with locally
built runtime libraries ahead of the game JAR:

```bash
GAME_VERSION="${ELTHORIA_GAME_VERSION:-1.0-SNAPSHOT}"
MAVEN_REPO="${MAVEN_REPO_LOCAL:-$HOME/.m2/repository}"
APP_JAR="${ELTHORIA_APP_JAR:-$MAVEN_REPO/org/example/campaign-builder/$GAME_VERSION/campaign-builder-$GAME_VERSION.jar}"
java -cp "elthoria-mcp-server/target/elthoria-mcp-server-1.0-SNAPSHOT.jar:elthoria-mcp-server/target/libs/*:$APP_JAR" \
     ai.elthoria.mcp.server.StandaloneMcpServerApplication \
     --server.address=127.0.0.1 \
     --server.port=8083 \
     --mcp.server.transport=sse
```

Prefer the `elthoria server` launcher below: it also supplies isolated runtime/data
paths, disables the H2 console and timed world advancement, and applies safe local
defaults. The raw Java invocation above does not supply those launcher protections.

For stdio (one isolated server process per MCP client):

```bash
./elthoria-mcp-server/elthoria server --transport stdio --port 0
```

The stable launcher flags translate to Spring properties (`--transport` to
`--mcp.server.transport`, `--port` to `--server.port`, and `--ready-file` to
`--mcp.server.ready-file`). Raw Spring arguments remain supported.

> stdio reserves the original stdout stream for MCP JSON-RPC. The launcher redirects
> legacy `System.out` calls and Logback output to stderr before Spring starts.

> Boot takes 1-3 minutes (104 JPA repositories, H2, world-simulation wiring).
> MCP clients that spawn stdio servers must tolerate a slow initialize — most
> do. From the repository root, check a fresh bundle with
> `bash elthoria-mcp-server/stdio-smoke.sh`.

The smoke test checks initialization and the full tool catalog, including
`get_play_dashboard`, all 8 `elthoria_*` GM tools, and `elthoria_knowledge_workspace`.
It also creates a disposable campaign, exercises tables, board movement, initiative
and world advancement, and checks persistence across restart. It does not call a
model or prove an external GM/graph-reasoning round trip. See the
[gameplay checks](../release/user-guide.md#original-content-gameplay-smoke-scenario).
Remote-only legacy `rag_*` operations are hidden in folder-local mode; Kompile's
direct crawl/search/graph tools own that workflow.

### Kompile play dashboard and skills

The top-level `kompile.dashboard` contract binds the exact same-project server
`elthoria` to `mcp__elthoria__get_play_dashboard`, explicitly declares `readOnly: true`, supplies
`{}` arguments, and intentionally has no polling interval. Kompile performs an initial
bounded asynchronous read, audits it through the normal MCP permission path, and coalesces
refreshes after allowlisted session, world, travel, combat, character, map, and grid
mutation targets. Use `/dashboard refresh|show|hide|status` for direct control. The returned
`kompile.dashboard.v1` payload is read-only and player-safe: it contains at most eight
bounded lines plus allowlisted campaign, hero, world, scene, combat, and map metadata.
It never returns world seeds, secret counters/details, private thoughts, NPC stat blocks,
raw simulation state, or rule internals. With no selected campaign it returns setup
rather than an MCP error and may suggest—but never select—the sole available campaign.

The packaged `/elthoria-play`, `/elthoria-turn`, `/elthoria-recap`, and
`/elthoria-rules` skills are prompt templates. They direct the model to use exact
`mcp_tool_call` targets, establish context, verify successful mutations, and keep output
player-facing; invoking a skill does not itself execute a game action.

## Consumer configuration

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

### Codex / Gemini CLI (SSE, shared server)

Start once with `elthoria server --transport sse --port 8083 --server.address=127.0.0.1`, then register:

Keep this process on localhost. It hosts application HTTP endpoints as well as MCP;
this headless split does not provide an authentication boundary for public hosting.

```bash
# Codex CLI
codex mcp add elthoria --url http://localhost:8083/mcp/sse

# Gemini CLI
gemini mcp add elthoria http://localhost:8083/mcp/sse
```

## AI GM tools (`elthoria_*`)

| Tool | Purpose |
|---|---|
| `elthoria_start_session` | Bind your MCP session to a fresh GM chat session |
| `elthoria_chat` | Send a player message; returns narration, actions, grounding |
| `elthoria_history` | Recent conversation history for the bound session |
| `elthoria_list_providers` | Available AI providers (claude/codex/gemini) |
| `elthoria_set_context` | Pin campaign/characters/templates for the session |
| `elthoria_list_sessions` | Recent GM chat sessions |
| `elthoria_session_bindings` | All current MCP-session bindings |
| `elthoria_unbind_session` | Release a binding |

These tools expose the in-app `CampaignTurnService` as an optional nested-GM
pipeline: prompt templates, grounding, provider execution, and memory writeback all
apply. A connecting harness that is already the GM should normally call the domain
tools directly and reserve `elthoria_chat` for explicit inner-provider delegation.

## Harness-as-GM injection

When the connecting client is **the Game Master**, the protocol also serves the
provider-neutral playbook as MCP prompts. The dedicated Kompile binary packages the
same ownership rule directly in its `elthoria-gm` role because Kompile's workspace
bundle loader intentionally loads tools rather than injecting remote prompts:

| Prompt | Purpose |
|---|---|
| `elthoria_gm_manual` | Full external-GM playbook: direct domain tools, dice, generic oracle rulings (`fate_check`, `lookup_chaos_factor`), living-world inspection/advance (`get_world_sim_overview`, `advance_world_week`, ...), and discovery |
| `elthoria_gm_quickstart` | Cheat-sheet for a direct external-GM turn |

A game-owned harness contract test (`McpServerInjectionTest` in the separate game's
`elthoria-app`) proves the
four-call handshake a GM harness needs: `initialize` → `tools/list` →
`get_prompt(elthoria_gm_manual)` → `call_tool(roll_dice)`.

**Launching for a harness:**

```bash
# one-command full server startup
./elthoria-mcp-server/elthoria server --transport stdio

# with a readiness signal — poll this file instead of guessing boot time
./elthoria-mcp-server/elthoria server --transport stdio \
    --ready-file /tmp/elthoria-mcp.ready
```

The ready file is written by `McpReadyFileListener` on `ApplicationReadyEvent`
(after every tool/prompt provider is registered). Per-instance isolation:
add `--spring.datasource.url=jdbc:h2:mem:<unique-id>;DB_CLOSE_DELAY=-1`.

**Client note (SSE):** the MCP SDK's SSE client defaults its endpoint to `/sse`;
this server serves `/mcp/sse`. Point the client at the right path — in Java:
`HttpClientSseClientTransport.builder(baseUri).sseEndpoint("/mcp/sse").build()`;
in JSON configs use the full URL `http://host:port/mcp/sse`.

## Reusing the pieces in other hosts

```java
// Any Spring Boot host can embed the runtime + GM library:
@Bean McpToolProvider myTools() { ... }            // contribute tools via SPI
@Bean GmSessionStore gmSessionStore() { ... }      // or the in-memory default
```

Register `ai.elthoria.mcp.McpServerConfiguration` and supply `McpToolProvider`
beans; see `elthoria-mcp-server-core` javadoc.
