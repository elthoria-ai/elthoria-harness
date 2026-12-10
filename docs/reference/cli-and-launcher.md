# CLI & Launcher Reference

The `elthoria` executable (`~/.elthoria/bin/elthoria` when installed, or `./elthoria-mcp-server/elthoria` from source) is the unified entry point for interactive GM chat, web play, one-shot execution, local knowledge crawls, spin packaging, and the standalone MCP server.

For all underlying chat flags (`--model`, `--provider`, `--auth`, `--mode`, `--web-port`, slash commands, etc.), see **[Upstream Kompile CLI Overview ↗](https://getkompile.github.io/kompile/cli/)** and **[Kompile Chat & Harness ↗](https://getkompile.github.io/kompile/cli/chat)**.

---

## Commands

```text
Usage: elthoria [COMMAND] [ARGS...]
```

| Command | Description | Example |
| --- | --- | --- |
| `chat [ARGS...]` *(default)* | Start interactive Kompile chat preloaded with the `elthoria-gm` role, skills, `.mcp.json`, and pinned play dashboard | `elthoria` or `elthoria chat --model gpt-5.6-sol` |
| `web [ARGS...]` | Open trusted-local browser play chat with one persistent game runtime | `elthoria web --web-port 9181 --open-browser` |
| `harness [web\|chat] [ARGS...]` | Open the full underlying harness (`web` default, or `chat`) against the shared `~/.elthoria/kompile-harness` workspace with the **Obsidian** tab, Sources, `/integrations`, and full agent graph/crawl tools (see [Connecting Obsidian & Graphs](/players/obsidian)) | `elthoria harness --web-port 9182 --open-browser` |
| `auth [ARGS...]` | Sign in, list, switch, or log out of remote AI providers (OAuth subscriptions & API keys — see [Connecting an AI Provider](/gm/providers)) | `elthoria auth login` or `elthoria auth list` |
| `source [ARGS...]` *(alias `sources`)* | Manage external source, fast local Obsidian vault ingestion, and NoteSync connections against the shared workspace | `elthoria source ingest obsidian --local --skip-reasoning-learning --path ~/Documents/MyCampaignVault/Player-Safe` |
| `graph [ARGS...]` | Inspect, query, import, export, or merge knowledge graphs via a running `kompile-server` (for zero-server local `.kgraph` import/export/query, use `graph_import` / `graph_export` / `graph_reasoning_query` inside `elthoria harness`) | `elthoria graph import --file=world.kgraph --format=kgraph` |
| `acp [ARGS...]` | Expose Elthoria over Agent Client Protocol (ACP) v1 on stdio, or pass `--ws` for a localhost WebSocket bridge for Foundry VTT and other browser VTTs (see [Connecting Foundry VTT & Other VTTs](/gm/vtt)) | `elthoria acp --ws --port 9188` |
| `discord [setup\|serve\|status\|remove\|paths]` | Serve the campaign to Discord players as a bot through the engine's channel runtime, using an isolated bot store, the locked-down `elthoria-discord-gm` agent, and a per-turn table guard (see [Running a Discord Table](/gm/discord)) | `elthoria discord setup --channel 987654321098765432` then `elthoria discord serve` |
| `exec PROMPT...` | Run one non-interactive GM turn through Kompile chat (supports default streaming `text`, `--json` / `--output-format stream-json`, `--output-last-message`, `--timeout`, `--resume`, and provider overrides — see [Headless & Streaming Mode](/reference/streaming-and-headless)) | `elthoria exec --output-format stream-json "/elthoria-recap"` |
| `server [ARGS...]` | Run the headless Elthoria MCP server over `stdio` or `sse` with safe local defaults (H2 console disabled, timed world advancement off) | `elthoria server --transport stdio --port 0` |
| `crawl [ARGS...]` | Run Kompile's offline crawl against the managed `data/input_documents/elthoria/` source directory | `elthoria crawl --pipeline-id standard-text` |
| `knowledge [paths\|markdown]` | Print shared workspace knowledge paths (`paths`) or run frontmatter-safe Markdown/Obsidian CRUD (`markdown`, with `--store`/`--path` before the subcommand) | `elthoria knowledge paths` or `elthoria knowledge markdown --store=obsidian --path=... list` |
| `project [ARGS...]` | Run a Kompile `project` command against the shared workspace | `elthoria project crawl-list` |
| `spin build [ARGS...]` | Assemble a self-contained `.kspin` archive with embedded Kompile runtime, bundled Java, and Elthoria payloads | `elthoria spin build --runtime-dir /releases/kompile-full --output /releases/elthoria-1.0.kspin` |
| `doctor` | Verify the resolved Kompile executable, harness templates, workspace wiring, and server artifacts | `elthoria doctor` |
| `version` | Print the installed Elthoria harness version | `elthoria version` |
| `help` | Show CLI usage and environment variable summary | `elthoria help` |

---

## Resuming chat sessions & switching vendors

`elthoria chat` forwards Kompile's session resume and provider-routing flags directly (while keeping the managed `elthoria-gm` role and workspace pinned):

```bash
# List recent chat sessions in the Elthoria harness workspace
elthoria chat --list

# Resume the most recent chat session (or a specific session ID)
elthoria chat --continue
elthoria chat --resume <session-id>

# Resume a saved chat session on a different vendor/model
elthoria chat --resume <session-id> --provider openrouter --model anthropic/claude-sonnet-4-5
elthoria chat --resume <session-id> --provider openai --auth oauth --model gpt-5.6-sol
elthoria chat --resume <session-id> --provider github-copilot --model gpt-5.6-sol
```

Inside any live `elthoria` or `elthoria web` session, you can also switch vendors mid-conversation without restarting:

- **`/auth`** *(alias **`/provider`**)* — switch vendor, auth route, named account, and model cleanly from `ConversationLedger` (refused mid-stream until the current reply completes).
- **`/model <vendor>`** / **`/model <vendor>:<model>`** — inspect a vendor's live catalog or switch vendor + model in one line.
- **`/model failover`** *(alias **`/model ladder`**)* — configure an automatic multi-vendor/multi-account failover ladder on `QUOTA_EXHAUSTED` / rate-limit boundaries.

For cross-CLI native session reconstruction (`kompile resume --session-id <id> --agent claude|codex|agy|opencode|qwen|gemini|pi|kompile`), batch workspace recovery (`kompile resume-all`), and `CrossAgentResumeCompactor` details, see **[Upstream Kompile Import, Resume & Mid-Conversation Vendor Switching ↗](https://getkompile.github.io/kompile/concepts/import-and-resume)**.

---

## Headless & streaming mode (`stream-json`)

`elthoria exec` and non-interactive `elthoria chat` inherit Kompile's full `stream-json` JSONL streaming engine by proxy while keeping Elthoria's `elthoria-gm` role and workspace pinned:

```bash
# Stream ordered JSONL events (session, tool_start, tool, text, usage, result)
elthoria exec --output-format stream-json "/elthoria-recap"
elthoria exec --json --output-last-message recap.md "/elthoria-recap"

# Passthrough streaming over external CLIs behind the same JSONL envelope
elthoria chat --mode passthrough --agent claude --prompt "/elthoria-recap" --output-format stream-json
```

See **[Headless & Streaming Mode (`elthoria exec` & `stream-json`)](/reference/streaming-and-headless)** for the full event schema, `jq` recipes, exit codes, and upstream **[Kompile Headless & Streaming Mode ↗](https://getkompile.github.io/kompile/cli/streaming-and-headless)**.

---

## `elthoria server` flags

Stable launcher flags translate cleanly to Spring Boot properties (raw Spring `--key=value` arguments also work):

| Flag | Translates to | Notes |
| --- | --- | --- |
| `--transport <stdio\|sse>` | `--mcp.server.transport=<value>` | Use `stdio` for per-client processes; use `sse` (endpoint `/mcp/sse`) for shared localhost servers |
| `--port <n>` | `--server.port=<n>` | Use `--port 0` with `stdio` to avoid port collisions; keep SSE bound with `--server.address=127.0.0.1` |
| `--ready-file <path>` | `--mcp.server.ready-file=<path>` | Written by `McpReadyFileListener` on `ApplicationReadyEvent` once every tool/prompt/resource provider is registered |

---

## Environment variables

| Variable | Default | Purpose |
| --- | --- | --- |
| `ELTHORIA_HOME` | `~/.elthoria` | Root directory for Elthoria state, runtime, database, and generated harness workspace |
| `ELTHORIA_INSTALL_DIR` | `~/.elthoria` | Installation root for `install.sh` (`bin/`, `components/elthoria/`, `lib/`, `libexec/`, `share/`) |
| `ELTHORIA_WORKSPACE` | `$ELTHORIA_HOME/kompile-harness` | Single folder identity for chat, crawl, RAG, and `graph.kgraph` (`ELTHORIA_HARNESS_DIR` is accepted as a compatibility alias) |
| `ELTHORIA_KNOWLEDGE_SOURCES_DIR` | `$ELTHORIA_WORKSPACE/data/input_documents/elthoria` | Managed crawl source directory (must remain a strict descendant of `data/input_documents/`) |
| `ELTHORIA_KNOWLEDGE_BASE` | `<workspace-slug>-knowledge` (`kompile-harness-knowledge`) | Deterministic folder-local Kompile knowledge-base ID |
| `ELTHORIA_DATA_DIR` | `$ELTHORIA_HOME/data` | Persistent H2 campaign database directory |
| `ELTHORIA_RUNTIME_DIR` | `$ELTHORIA_HOME/runtime` | Working directory for server-relative runtime state |
| `ELTHORIA_KOMPILE` | *(resolved from PATH / `~/.kompile`)* | Path or command name for the upstream `kompile` binary |
| `KOMPILE_INSTALL_DIR` | `~/.kompile` | Selects which existing Kompile installation to reuse (never modified by Elthoria) |
| `ELTHORIA_HARNESS_SYNC` | `1` | Set to `0` to preserve custom local edits to `.kompile/roles/`, `.kompile/skills/`, and `.kompile/agents/`; `.mcp.json` is always regenerated and verified |
| `ELTHORIA_DISCORD_DATA_DIR` | `$ELTHORIA_HOME/channels` | Isolated Discord bot store (connections, encrypted token, channel sessions, turn lock); never the shared `~/.kompile` store |
| `ELTHORIA_DISCORD_CONNECTION` | `elthoria-discord` | Default connection name for `elthoria discord setup`, `serve`, and `remove` |
| `ELTHORIA_APP_JAR` | *(optional — omitted when `elthoria-tabletop-runtime-*.jar` is bundled in `lib/deps/`)* | Optional override path to a downstream `campaign-builder` shaded JAR (not required in standalone `v0.1.4+` builds) |
| `ELTHORIA_GAME_VERSION` | `1.0-SNAPSHOT` | Optional version selector when explicitly loading a downstream `org.example:campaign-builder` artifact in source-launcher mode |
| `ELTHORIA_PRODUCT_NAME` / `ELTHORIA_ENGINE_NAME` | `Elthoria` / `Elthoria engine` | Optional display-name overrides for help text, titles, and logs |
