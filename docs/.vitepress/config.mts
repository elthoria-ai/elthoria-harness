import { defineConfig } from 'vitepress'
import { emitRawMarkdownPages, markdownAlternateUrl } from './agentReadiness'

const base = process.env.DOCS_BASE || '/'
const siteOrigin = (process.env.DOCS_SITE_ORIGIN || 'https://elthoria.getkompile.com').replace(/\/+$/, '')
const siteUrl = `${siteOrigin}${base}`

const gmSidebar = [
  {
    text: 'For Game Masters & Players',
    collapsed: false,
    items: [
      { text: 'How to Play (Typical Loop)', link: '/how-to-play' },
      { text: 'Start Here (GM Guide)', link: '/gm/' },
      { text: 'For Solo Players (Player Walkthrough)', link: '/players/' },
      { text: 'Connecting Obsidian & Graphs', link: '/players/obsidian' },
      { text: 'AI Providers & Sign-In', link: '/gm/providers' },
      { text: 'How Your AI GM Remembers', link: '/gm/memory' },
      { text: 'How a Living World Works', link: '/gm/how-a-world-works' },
      { text: 'Persistent History & Choices', link: '/gm/history-and-consequences' },
      { text: 'Parties & NPC Conversations', link: '/gm/party-and-npcs' },
      { text: 'How Persistent NPCs Work', link: '/gm/persistent-npcs' },
      { text: 'How NPCs & World Decide', link: '/gm/how-npcs-and-world-think' },
      { text: 'Maps & Living World Guide', link: '/gm/maps-and-living-world' },
      { text: 'Combat, Movement & Stealth', link: '/gm/combat' },
      { text: 'Random Tables & Oracle', link: '/gm/tables' },
      { text: 'Foundry VTT & External VTTs', link: '/gm/vtt' },
      { text: 'Running a Discord Table', link: '/gm/discord' },
      { text: 'Campaign Saves & Backups', link: '/gm/campaign-saves' },
      { text: 'Running Sessions, Maps & Prep', link: '/gm/running-sessions' },
      { text: 'Quick Start & Setup', link: '/getting-started/' }
    ]
  },
  {
    text: 'Tabletop Walkthroughs',
    collapsed: false,
    items: [
      { text: 'Walkthroughs Overview', link: '/walkthroughs/' },
      { text: 'Setting Up a World with an Agent', link: '/walkthroughs/world-setup-with-an-agent' },
      { text: '1. Launching Your First Campaign', link: '/walkthroughs/first-campaign' },
      { text: '2. Tactical Combat, Initiative & Stealth', link: '/walkthroughs/combat-and-tactics' },
      { text: '3. Living World, Oracle & Custom Tables', link: '/walkthroughs/living-world-and-oracle' },
      { text: '4. Hex Crawls, Dungeons & Persisted Boards', link: '/walkthroughs/maps-and-exploration' },
      { text: '5. Rulebooks, Lorebooks & Content Workbench', link: '/walkthroughs/lore-and-content-workbench' }
    ]
  },
  {
    text: 'Developer Side',
    collapsed: true,
    items: [
      { text: 'Switch to For Developers →', link: '/developers/' },
      { text: 'Technical Memory Deep Dive →', link: '/concepts/memory' },
      { text: '358 MCP Tools Reference →', link: '/roleplay-tools/' }
    ]
  }
]

const developerSidebar = [
  {
    text: 'For Developers',
    collapsed: false,
    items: [
      { text: 'Developer Overview', link: '/developers/' },
      { text: 'Setting Up a World with an Agent', link: '/walkthroughs/world-setup-with-an-agent' },
      { text: 'Quick Start & Smoke Test', link: '/getting-started/' },
      { text: 'Installation, Builds & Spins', link: '/getting-started/installation' },
      { text: 'Upstream Kompile Harness', link: '/getting-started/upstream-kompile' }
    ]
  },
  {
    text: 'Architecture Deep Dives',
    collapsed: false,
    items: [
      { text: 'Memory Architecture Deep Dive', link: '/concepts/memory' },
      { text: 'Total Campaign Save State', link: '/concepts/campaign-save-state' },
      { text: 'World State Presented to an LLM', link: '/concepts/llm-world-context' },
      { text: 'Living World Architecture', link: '/concepts/world-architecture' },
      { text: 'Persistent History & Causality', link: '/concepts/persistent-history-and-causality' },
      { text: 'Persistent NPCs & Lifecycle', link: '/concepts/persistent-npcs' },
      { text: 'Agent Reasoning & Decisions', link: '/concepts/agent-reasoning-and-decisions' },
      { text: 'Combat & Stealth Architecture', link: '/concepts/combat-architecture' },
      { text: 'ANTLR DSL & World Sim Data Format', link: '/concepts/antlr-and-world-sim-format' }
    ]
  },
  {
    text: 'CLI, MCP & Integration',
    collapsed: false,
    items: [
      { text: 'CLI & Launcher Reference', link: '/reference/cli-and-launcher' },
      { text: 'Headless & Streaming Mode (stream-json)', link: '/reference/streaming-and-headless' },
      { text: 'MCP Server, Prompts & Resources', link: '/reference/mcp-and-prompts' },
      { text: 'Foundry VTT & Multi-VTT ACP Bridge', link: '/gm/vtt' },
      { text: 'Discord & Chat Channels', link: '/gm/discord' }
    ]
  },
  {
    text: 'Roleplay MCP Tools Reference',
    collapsed: false,
    items: [
      { text: 'Roleplay Tools Overview', link: '/roleplay-tools/' },
      { text: 'Characters, Rules, Buffs & Spells', link: '/roleplay-tools/characters-and-rules' },
      { text: 'Combat, Initiative & Stealth', link: '/roleplay-tools/combat-and-stealth' },
      { text: 'Dice, Oracle & Random Tables', link: '/roleplay-tools/dice-oracle-and-tables' },
      { text: 'Living World, Scenes & Lore', link: '/roleplay-tools/living-world-and-scenes' },
      { text: 'Maps, Hexes & Tactical Boards', link: '/roleplay-tools/maps-and-boards' },
      { text: 'Content Workbench & Knowledge', link: '/roleplay-tools/content-workbench-and-rag' }
    ]
  },
  {
    text: 'Upstream Kompile Docs ↗',
    collapsed: true,
    items: [
      { text: 'Kompile Docs Home', link: 'https://docs.getkompile.com/' },
      { text: 'CLI & Web Harness', link: 'https://docs.getkompile.com/getting-started/cli-vs-web' },
      { text: 'Starting & Remote Sign-In', link: 'https://docs.getkompile.com/getting-started/agent-walkthroughs' },
      { text: 'Import, Resume & Vendor Switching', link: 'https://docs.getkompile.com/concepts/import-and-resume' },
      { text: 'Headless & Streaming (stream-json)', link: 'https://docs.getkompile.com/cli/streaming-and-headless' },
      { text: 'Slash Commands (/)', link: 'https://docs.getkompile.com/cli/slash-commands' },
      { text: 'MCP Architecture & Tools', link: 'https://docs.getkompile.com/mcp/server-architecture' },
      { text: 'Persistent Memory', link: 'https://docs.getkompile.com/concepts/memory' },
      { text: 'Knowledge Graphs & Reasoning', link: 'https://docs.getkompile.com/concepts/graphs-and-reasoning' },
      { text: 'Local Models (local-runtime)', link: 'https://docs.getkompile.com/local-models/' },
      { text: 'Spins & Extensions', link: 'https://docs.getkompile.com/cli/spins' }
    ]
  },
  {
    text: 'Game Master Side',
    collapsed: false,
    items: [
      { text: '← Back to For GMs & Players', link: '/gm/' },
      { text: 'How Your AI GM Remembers (GM)', link: '/gm/memory' },
      { text: 'How a Living World Works (GM)', link: '/gm/how-a-world-works' },
      { text: 'Persistent History & Choices (GM)', link: '/gm/history-and-consequences' },
      { text: 'Parties & NPC Conversations (GM)', link: '/gm/party-and-npcs' },
      { text: 'How Persistent NPCs Work (GM)', link: '/gm/persistent-npcs' },
      { text: 'How NPCs & World Decide (GM)', link: '/gm/how-npcs-and-world-think' },
      { text: 'Maps & Living World Guide (GM)', link: '/gm/maps-and-living-world' },
      { text: 'Combat, Movement & Stealth (GM)', link: '/gm/combat' },
      { text: 'Campaign Saves & Backups (GM)', link: '/gm/campaign-saves' }
    ]
  }
]

export default defineConfig({
  lang: 'en-US',
  title: 'Elthoria',
  description:
    'The TTRPG Agentic Game Environment — deterministic rules, tactical combat & stealth, autonomous living worlds with persistent NPCs, interactive hex & battle boards, and layered campaign memory.',
  base,
  cleanUrls: true,
  lastUpdated: true,

  sitemap: {
    hostname: siteUrl
  },

  transformHead({ pageData }) {
    const rel = pageData.relativePath
      .replace(/(^|\/)index\.md$/, '$1')
      .replace(/\.md$/, '')
    const canonical = `${siteUrl}${rel}`
    const mdAlternate = markdownAlternateUrl(siteUrl, pageData.relativePath)
    const title = pageData.title
      ? pageData.title.includes('Elthoria')
        ? pageData.title
        : `${pageData.title} | Elthoria`
      : 'Elthoria | The TTRPG Agentic Game Environment'
    const description =
      pageData.description ||
      'The TTRPG Agentic Game Environment — deterministic rules, tactical combat & stealth, autonomous living worlds with persistent NPCs, interactive hex & battle boards, and layered campaign memory.'
    return [
      ['link', { rel: 'canonical', href: canonical }],
      ['link', { rel: 'alternate', type: 'text/markdown', href: mdAlternate }],
      ['meta', { name: 'elthoria:docs-version', content: '0.1.0' }],
      ['meta', { property: 'og:site_name', content: 'Elthoria' }],
      ['meta', { property: 'og:type', content: rel === '' ? 'website' : 'article' }],
      ['meta', { property: 'og:title', content: title }],
      ['meta', { property: 'og:description', content: description }],
      ['meta', { property: 'og:url', content: canonical }],
      ['meta', { name: 'twitter:card', content: 'summary' }],
      ['meta', { name: 'twitter:title', content: title }],
      ['meta', { name: 'twitter:description', content: description }]
    ]
  },

  buildEnd(siteConfig) {
    emitRawMarkdownPages(siteConfig)
  },

  rewrites: {
    ':dir/README.md': ':dir/index.md',
    ':dir/:sub/README.md': ':dir/:sub/index.md'
  },

  srcExclude: [
    'node_modules/**'
  ],

  head: [
    ['link', { rel: 'icon', type: 'image/svg+xml', href: `${base}favicon.svg` }],
    ['link', { rel: 'preconnect', href: 'https://fonts.googleapis.com' }],
    ['link', { rel: 'preconnect', href: 'https://fonts.gstatic.com', crossorigin: '' }],
    [
      'link',
      {
        rel: 'stylesheet',
        href: 'https://fonts.googleapis.com/css2?family=Inter:wght@100..900&family=Lexend:wght@400;500;600;700&display=swap'
      }
    ]
  ],

  themeConfig: {
    logo: {
      light: '/images/logo/elthoria-logo-blue.svg',
      dark: '/images/logo/elthoria-logo-white.svg',
      alt: 'Elthoria'
    },
    siteTitle: 'Elthoria',

    search: {
      provider: 'local'
    },

    nav: [
      { text: 'How to Play', link: '/how-to-play' },
      { text: 'For Players', link: '/players/' },
      { text: 'GM Guide', link: '/gm/', activeMatch: '^/(gm|getting-started)/' },
      { text: 'Providers', link: '/gm/providers' },
      { text: 'Memory', link: '/gm/memory' },
      { text: 'Tables', link: '/gm/tables' },
      { text: 'Walkthroughs', link: '/walkthroughs/' },
      {
        text: 'For Developers',
        link: '/developers/',
        activeMatch: '^/(developers|concepts|reference|roleplay-tools|getting-started/(installation|upstream-kompile))'
      },
      {
        text: 'Upstream Kompile',
        link: 'https://docs.getkompile.com/'
      }
    ],

    sidebar: {
      '/developers/': developerSidebar,
      '/concepts/': developerSidebar,
      '/reference/': developerSidebar,
      '/roleplay-tools/': developerSidebar,
      '/getting-started/installation': developerSidebar,
      '/getting-started/upstream-kompile': developerSidebar,
      '/': gmSidebar
    },

    socialLinks: [
      { icon: 'github', link: 'https://github.com/elthoria-ai/elthoria-harness' },
      { icon: 'discord', link: 'https://discord.gg/wjbxqVZFdF' }
    ],

    editLink: {
      pattern: 'https://github.com/elthoria-ai/elthoria-harness/edit/main/docs/:path',
      text: 'Edit this page on GitHub'
    },

    footer: {
      message: `Elthoria — The TTRPG Agentic Game Environment (powered by Kompile). Released under the MIT License. <a href="${base}changelog">Changelog</a> · <a href="${base}llms.txt">llms.txt</a> · <a href="${base}openapi.json">OpenAPI</a> · <a href="${base}.well-known/mcp.json">MCP</a> · <a href="https://discord.gg/wjbxqVZFdF">Discord</a>`,
      copyright: 'Copyright © 2026–2027 Elthoria AI'
    }
  }
})
