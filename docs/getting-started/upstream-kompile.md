# Upstream Kompile Harness Integration

Elthoria Harness is built specifically to run on top of the upstream **[Kompile Harness ↗](https://getkompile.github.io/kompile/)**. Instead of reimplementing model providers, auth stores, chat UIs, memory, policy enforcement, or document crawling inside the RPG server, Elthoria delegates all general agent infrastructure to Kompile and focuses strictly on **authoritative tabletop roleplay state**.

---

## Process & responsibility boundary

```text
┌────────────────────────────────────────────────────────────────────┐
│  Upstream Kompile Harness (`kompile chat` / `kompile chat --web`)  │
│  • Model providers, OAuth/API auth, local-runtime GPUs             │
│  • TUI / Web Chat, slash commands, transcripts, persistent memory  │
│  • Enforcer, Judge, subagents, skills, reminders, peers            │
│  • Folder-local crawl, hybrid RAG & .kgraph knowledge reasoning    │
│  • Dynamic MCP tool discovery (`mcp_tool_search`, `mcp_tool_call`) │
└───────────────────────────────┬────────────────────────────────────┘
                                │ stdio (.mcp.json) — ELTHORIA_KOMPILE_HARNESS_CHILD=true
                                ▼
┌────────────────────────────────────────────────────────────────────┐
│  Elthoria MCP Server (`elthoria server --transport stdio --port 0`)│
│  • Authoritative campaign, character, NPC, inventory & spell DB    │
│  • Deterministic rules engine, bonus stacking, dice & fate oracle  │
│  • Initiative tracker, combat commands & stealth NPC runtime       │
│  • Living world simulation, story candidates & counterfactual sims │
│  • Persisted hex & tactical boards, ANTLR map DSL, lorebooks       │
│  • Pinned `get_play_dashboard` & guarded PDF Content Workbench     │
└────────────────────────────────────────────────────────────────────┘
```

### Why the boundary matters

1. **No schema bloat on every turn.** Elthoria registers 358 domain tools natively inside `elthoria-tabletop-runtime`. In the Kompile harness workspace, the `elthoria-gm` role exposes only `mcp_tool_search` and `mcp_tool_call` (plus Kompile's native knowledge/pipeline tools), discovering and invoking exact Elthoria tools on demand without stuffing hundreds of JSON schemas into every LLM context window.
2. **One folder-scoped knowledge identity.** `${ELTHORIA_HOME:-~/.elthoria}/kompile-harness` is the single Kompile project and knowledge-base identity (`kompile-harness-knowledge`). Managed documents live in `data/input_documents/elthoria/`, and crawl/graph artifacts persist under `data/crawls/kompile-harness-knowledge/` (including `graph.kgraph`). Elthoria **never** launches a second Kompile server; in child mode (`ELTHORIA_KOMPILE_HARNESS_CHILD=true`), legacy remote Kompile config is force-disabled.
3. **Separate install roots.** Elthoria installs under `~/.elthoria`; Kompile lives under `~/.kompile`. Upgrading either component never clobbers the other's binaries, credentials, or workspaces.

> [!TIP]
> For a complete architectural breakdown of how Elthoria's authoritative DB, `elthoria-memory`, journals/Lorebooks, folder-local `.kgraph` KB, and Kompile's persistent `<memory_context>` work together on every turn, read the **[Memory Deep Dive](/concepts/memory)**.

---

## Generated harness workspace layout

Running `elthoria` (or `elthoria web`, `elthoria exec`, `elthoria crawl`) automatically provisions and verifies `${ELTHORIA_WORKSPACE:-~/.elthoria/kompile-harness}`:

| Path | Role |
| --- | --- |
| `.mcp.json` | Spawns `elthoria server --transport stdio --port 0` with `ELTHORIA_KOMPILE_HARNESS_CHILD=true` and configures `kompile.dashboard` (`mcp__elthoria__get_play_dashboard`) plus exact mutation refresh triggers. Always regenerated and validated on launch. |
| `.kompile/roles/elthoria-gm.md` | External-GM persona & tool policy. Set `ELTHORIA_HARNESS_SYNC=0` to preserve custom local edits. |
| `.kompile/skills/elthoria-play.md` | Prompt orchestration for starting or resuming play sessions. |
| `.kompile/skills/elthoria-turn.md` | Structured GM turn loop (query → roll → mutate → refresh dashboard → narrate). |
| `.kompile/skills/elthoria-recap.md` | Grounded player-facing session recaps from journal/world state. |
| `.kompile/skills/elthoria-rules.md` | Rules & lore lookup workflow combining typed Elthoria tools with local Kompile search/graph reasoning. |
| `.kompile/skills/elthoria-content.md` | Guarded PDF intake, parsing, review, publication, and roll-table catalog import workflow. |
| `.kompile/agents/elthoria-discord-gm.md` | Locked-down GM agent for chat-channel players: enter `elthoria-discord-gm` as the **Harness Agent** of a Discord connection on the harness Channels page (gateway + read-only knowledge tools; no shell/file/web/crawl tools). See [Running a Discord Table](/gm/discord). |
| `AGENTS.md` | Fallback grounding contract, visibility rules, and board/content safety invariants. |
| `kompile.project.json` | Registers the workspace with Kompile's folder-local crawl profile. |
| `data/input_documents/elthoria/` | Managed retrieval root for user-owned rulebooks and player-safe published derivatives. |
| `data/crawls/kompile-harness-knowledge/` | Persisted lexical/vector index and `graph.kgraph` knowledge graph. |

---

## Where to go in the upstream Kompile docs

Use this directory whenever you want deeper configuration or operational tooling beyond Elthoria's roleplay tools:

| Topic | Upstream Kompile Guide |
| --- | --- |
| **Install Kompile & channels (`prerelease` / `stable`)** | [Installation & Updates ↗](https://getkompile.github.io/kompile/getting-started/installation) |
| **Provider auth & OAuth (OpenAI/Codex, Claude, Antigravity, Copilot, OpenRouter, Fireworks, Together)** | [Quickstarts by Audience ↗](https://getkompile.github.io/kompile/getting-started/quickstarts) & [CLI Auth ↗](https://getkompile.github.io/kompile/cli/auth) |
| **Starting agents & remote SSH/LAN sign-in** | [Starting & Remote Sign-In Walkthroughs ↗](https://getkompile.github.io/kompile/getting-started/agent-walkthroughs) |
| **CLI TUI vs. browser Web Harness** | [CLI vs. Web Harness ↗](https://getkompile.github.io/kompile/getting-started/cli-vs-web) & [Web Harness ↗](https://getkompile.github.io/kompile/concepts/web-harness) |
| **Slash commands (`/model`, `/usage`, `/cost`, `/status`, `/compact`, …)** | [Slash Commands (`/`) ↗](https://getkompile.github.io/kompile/cli/slash-commands) |
| **Local LLMs, embeddings & GPU acceleration (`local-runtime`)** | [Local Models & `local-runtime` ↗](https://getkompile.github.io/kompile/local-models/) |
| **Document crawling, RAG & `.kgraph` reasoning** | [Graphs & Grounded Reasoning ↗](https://getkompile.github.io/kompile/concepts/graphs-and-reasoning) & [Document Ingestion ↗](https://getkompile.github.io/kompile/cli/ingestion) |
| **Enforcer, Judge, Reminders & Persistent Memory** | [Why Kompile Is Opinionated ↗](https://getkompile.github.io/kompile/concepts/opinionated-harness), [The Enforcer ↗](https://getkompile.github.io/kompile/concepts/enforcer), [Persistent Memory ↗](https://getkompile.github.io/kompile/concepts/memory) |
| **Multi-agent workflows, Subagents & Skills** | [Interactive Workflows ↗](https://getkompile.github.io/kompile/cli/workflows), [Subagents ↗](https://getkompile.github.io/kompile/concepts/subagents), [Skills & Skill Manager ↗](https://getkompile.github.io/kompile/concepts/skill-manager) |
| **MCP server architecture, profiles & custom MCP servers** | [How the MCP Server Works ↗](https://getkompile.github.io/kompile/mcp/server-architecture) & [MCP Tool Reference ↗](https://getkompile.github.io/kompile/mcp/tools) |
| **Packaging custom `.kspin` personas** | [Kompile Spins ↗](https://getkompile.github.io/kompile/cli/spins) |
| **Public Agent Skill (`SKILL.md`)** | [Agent Skill (`SKILL.md`) ↗](https://getkompile.github.io/kompile/concepts/agent-skill) |
