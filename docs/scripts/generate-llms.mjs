#!/usr/bin/env node
/**
 * Generates docs/public/llms.txt and docs/public/llms-full.txt for AI agent
 * discovery and full-context ingestion during the Elthoria VitePress build.
 */
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const docsRoot = path.resolve(__dirname, '..')
const publicDir = path.join(docsRoot, 'public')
const baseUrl = (process.env.DOCS_SITE_URL || 'https://elthoria-ai.github.io/elthoria-harness').replace(/\/+$/, '')

const curatedSections = [
  {
    heading: 'Start Here & Core Gameplay',
    pages: [
      { file: 'index.md', url: '/', title: 'Elthoria Home', summary: 'The TTRPG Agentic Game Environment — deterministic rules, tactical grids, living worlds, and spoiler-safe campaign memory.' },
      { file: 'how-to-play.md', url: '/how-to-play', title: 'How to Play (Typical Loop)', summary: 'End-to-end play loop for solo players, human GMs, and AI GMs.' },
      { file: 'getting-started/README.md', url: '/getting-started/', title: 'Quick Start & Setup', summary: 'Install Elthoria into ~/.elthoria, launch the Web Play UI or terminal table, and run the mechanical smoke test.' },
      { file: 'gm/index.md', url: '/gm/', title: 'GM Guide', summary: 'Running persistent worlds, parties, NPCs, combat, stealth, and VTT tables.' },
      { file: 'players/index.md', url: '/players/', title: 'For Solo Players', summary: 'Solo tabletop play walkthrough with Fate Oracle, tables, and Obsidian sync.' },
      { file: 'changelog.md', url: '/changelog', title: 'Changelog', summary: 'Dated release notes and platform milestones.' }
    ]
  },
  {
    heading: 'Tabletop Walkthroughs',
    pages: [
      { file: 'walkthroughs/world-setup-with-an-agent.md', url: '/walkthroughs/world-setup-with-an-agent', title: 'Setting Up a World with an Agent', summary: 'Build a living campaign world collaboratively with an AI agent.' },
      { file: 'walkthroughs/first-campaign.md', url: '/walkthroughs/first-campaign', title: '1. Launching Your First Campaign', summary: 'Create a campaign, character sheet, blank living world, and verify the dashboard.' },
      { file: 'walkthroughs/combat-and-tactics.md', url: '/walkthroughs/combat-and-tactics', title: '2. Tactical Combat, Initiative & Stealth', summary: 'Grid combat, initiative tracking, DF-QuAD tactical advice, and hidden stealth.' },
      { file: 'walkthroughs/living-world-and-oracle.md', url: '/walkthroughs/living-world-and-oracle', title: '3. Living World, Oracle & Custom Tables', summary: 'Fate Oracle checks, weighted tables, story candidates, and weekly ticks.' },
      { file: 'walkthroughs/maps-and-exploration.md', url: '/walkthroughs/maps-and-exploration', title: '4. Hex Crawls, Dungeons & Persisted Boards', summary: 'Overland hex maps, procedural dungeons, and revision-checked boards.' },
      { file: 'walkthroughs/lore-and-content-workbench.md', url: '/walkthroughs/lore-and-content-workbench', title: '5. Rulebooks, Lorebooks & Content Workbench', summary: 'Keyword Lorebooks, local PDF crawling, and verified roll table imports.' }
    ]
  },
  {
    heading: 'Developers, MCP Tools & Architecture',
    pages: [
      { file: 'developers/index.md', url: '/developers/', title: 'Developer Overview', summary: 'Spin architecture, local MCP integration, and upstream Kompile engine.' },
      { file: 'reference/cli-and-launcher.md', url: '/reference/cli-and-launcher', title: 'CLI & Launcher Reference', summary: 'elthoria CLI commands, web play port, local models, and diagnostics.' },
      { file: 'reference/mcp-and-prompts.md', url: '/reference/mcp-and-prompts', title: 'MCP Server, Prompts & Resources', summary: 'Connecting Claude, Codex, Antigravity, Foundry VTT, and custom agents over stdio or SSE.' },
      { file: 'reference/streaming-and-headless.md', url: '/reference/streaming-and-headless', title: 'Headless & Streaming Mode', summary: 'One-shot elthoria exec and stream-json automation.' },
      { file: 'concepts/memory.md', url: '/concepts/memory', title: 'Memory Architecture Deep Dive', summary: 'Layered campaign state, knowledge graphs, and spoiler-safe recall.' },
      { file: 'concepts/world-architecture.md', url: '/concepts/world-architecture', title: 'Living World Architecture', summary: 'Six connected simulation layers, causal history, and non-omniscient NPCs.' }
    ]
  }
]

function stripFrontmatter(md) {
  const match = md.match(/^---\r?\n[\s\S]*?\r?\n---\r?\n?/)
  return match ? md.slice(match[0].length).trim() : md.trim()
}

function markdownUrl(pageUrl) {
  return pageUrl.endsWith('/') ? `${baseUrl}${pageUrl}index.md` : `${baseUrl}${pageUrl}.md`
}

fs.mkdirSync(publicDir, { recursive: true })

const llmsLines = [
  '# Elthoria',
  '',
  '> Open-source (MIT) TTRPG Agentic Game Environment powered by Kompile. Runs deterministic rules, tactical battle grids, living hex worlds, persistent non-omniscient NPCs, spoiler-safe campaign memory, and 358 MCP tools locally under `~/.elthoria`.',
  '',
  '## Machine-Readable Exports & Agent Files',
  '',
  `- [Full Documentation Export (llms-full.txt)](${baseUrl}/llms-full.txt): Single-file Markdown export of Elthoria's quickstarts, walkthroughs, CLI, and MCP docs.`,
  `- [MCP Discovery Manifest (.well-known/mcp.json)](${baseUrl}/.well-known/mcp.json): Machine-readable MCP transports (stdio and localhost SSE) and prompt/tool docs.`,
  `- [OpenAPI 3.1 Specification (openapi.json)](${baseUrl}/openapi.json): Localhost HTTP endpoints for Elthoria Web Play and headless server.`,
  `- [Upstream Kompile Docs (llms.txt)](https://getkompile.github.io/kompile/llms.txt): Core Kompile harness, local models, and knowledge-graph engine.`,
  ''
]

const fullParts = [
  '# Elthoria — Full Documentation Export',
  '',
  `Source: ${baseUrl}/`,
  `Generated: ${new Date().toISOString().slice(0, 10)}`,
  ''
]

for (const section of curatedSections) {
  llmsLines.push(`## ${section.heading}`, '')
  for (const page of section.pages) {
    const absPath = path.join(docsRoot, page.file)
    if (!fs.existsSync(absPath)) continue
    llmsLines.push(`- [${page.title}](${markdownUrl(page.url)}): ${page.summary}`)
    const raw = fs.readFileSync(absPath, 'utf8')
    const body = stripFrontmatter(raw)
    fullParts.push('---', '', `<!-- Source: ${baseUrl}${page.url} (${page.file}) -->`, '', body, '')
  }
  llmsLines.push('')
}

fs.writeFileSync(path.join(publicDir, 'llms.txt'), llmsLines.join('\n'), 'utf8')
fs.writeFileSync(path.join(publicDir, 'llms-full.txt'), fullParts.join('\n'), 'utf8')
console.log(`Generated Elthoria llms.txt and llms-full.txt (${fullParts.join('\n').length} chars)`)
