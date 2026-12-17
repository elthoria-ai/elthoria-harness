---
spec: devrel.md/0.2
product: Elthoria
url: https://elthoria-ai.github.io/elthoria-harness/
repo: https://github.com/elthoria-ai/elthoria-harness
stage: unknown
updated: 2026-12-17
---

# DEVREL.md — Elthoria

## Product
- **Name:** Elthoria (`elthoria-ai/elthoria-harness`)
- **License:** MIT open source
- **Category:** Local-first TTRPG Agentic Game Environment powered by Kompile
- **Surfaces:** Web Play UI (`elthoria web --web-port 9181`), interactive GM terminal (`elthoria`), headless one-shot mode (`elthoria exec`), 358-tool MCP server (`elthoria server`), Discord table & Foundry VTT bridge, isolated under `~/.elthoria`.

## Value proposition
Elthoria lets Game Masters, solo tabletop players, and TTRPG tool builders run persistent campaigns with AI agents inside deterministic rules, tactical/hex boards, and spoiler-safe campaign memory — locally in under 5 minutes without drifting stats or leaking GM secrets.

## ICPs

### 1. Solo TTRPG players & Game Masters running AI-assisted campaigns
- **Technical context:** Plays Pathfinder / d20 / OSR / narrative tabletop systems using Obsidian vaults, Foundry VTT, Discord, and a ChatGPT/Claude/Gemini/OpenRouter account (or local models).
- **Use case:** Running long multi-session campaigns where HP, buffs, stealth, hex maps, factions, and NPC knowledge persist deterministically between sessions.
- **Hiring moment:** When ordinary AI chat forgets character stats, double-stacks bonuses, spoils hidden enemies, or loses world continuity after 2–3 sessions *(inferred)*.
- **Goals & pains:** Fast table launch, zero stat drift, spoiler-safe recaps, easy rulebook/Obsidian import.
- **Alternatives:** Raw ChatGPT/Claude chat transcripts, AI Dungeon / NovelAI, or manual VTT + spreadsheet tracking *(inferred)*.
- **Switching forces:** Push: broken combat math and forgotten canon in raw chat *(inferred)*. Pull: one-command install with real sheets, grids, Fate Oracle, and Foundry/Obsidian bridges. Anxiety: complex server setup. Habit: pasting prompts into web chat.
- **Decision:** Individual self-serve download (MIT open source).
- **Activation event:** Installing `elthoria`, launching `elthoria web` or `elthoria`, creating a first campaign, and completing one live turn with deterministic state updates.

### 2. Developers & agent builders integrating a deterministic game environment over MCP/ACP
- **Technical context:** Building custom AI GM frontends, VTT bridges, or multi-agent roleplay simulations calling Elthoria's 358 MCP tools over stdio or localhost SSE.
- **Use case:** Grounding LLM storytelling in an authoritative state machine with revision-checked boards, causal world ticks, and mechanical smoke tests (`stdio-smoke.sh`).
- **Alternatives:** Hand-rolling JSON state files in prompts or building a custom game rules server from scratch *(inferred)*.
- **Activation event:** Connecting an external MCP client to `elthoria server --transport stdio --port 0` and running `stdio-smoke.sh` or executing a live campaign/combat tool call.

## Anti-personas
- **Players seeking a hosted cloud SaaS multiplayer service with zero local install** — Elthoria runs locally under `~/.elthoria` on `127.0.0.1` by design *(inferred)*.

## North Star
- **North Star metric:** `unknown`
- **Target Time to Hello World:** `< 5 minutes` *(proposed)*
- **Measured Time to Hello World:** `unknown`

## Activation
- **Activation event:** Completing install + `elthoria doctor` and running a first campaign turn or `bash elthoria-mcp-server/stdio-smoke.sh` *(proposed)*.
- **Activation rate:** `unknown`
- **Retention:** `unknown`

## Funnel health

| Stage | Gate | Now | Pass |
| --- | --- | --- | --- |
| Awareness | `<X>%` target audience reach | `unknown` | `unknown` |
| Onboarding | Median time to first success `< 5 min`, first-run success `> 80%` | Prerequisites, expected output, and disposable smoke test documented (2026-12-17); telemetry not measured | `unknown` |
| Activation | Activated users / month | `unknown` | `unknown` |
| Engagement | Retention `<X>%` over `<window>` | `unknown` | `unknown` |
| Monetization | Open-source MIT core | `n/a` | `n/a` |

## Docs map
- **Docs home:** https://elthoria-ai.github.io/elthoria-harness/
- **Quick Start:** https://elthoria-ai.github.io/elthoria-harness/getting-started/
- **Agent discovery:** `llms.txt`, `llms-full.txt`, `.well-known/mcp.json`, `openapi.json`, `robots.txt`, `sitemap.xml`, per-page `.md`
- **Changelog:** https://elthoria-ai.github.io/elthoria-harness/changelog
- **Upstream engine:** https://getkompile.github.io/kompile/

## Open questions
- What is the monthly count of activated GMs/developers (needed to move `stage` out of `unknown`)?
- Should Elthoria publish prebuilt sample campaign packs alongside the installer to further shorten time to first turn?

<!-- Generated with devrel.md -->
