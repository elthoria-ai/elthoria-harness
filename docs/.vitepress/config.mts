import { defineConfig } from 'vitepress'

const base = process.env.DOCS_BASE || '/elthoria-harness/'

const gmSidebar = [
  {
    text: 'For Game Masters & Players',
    collapsed: false,
    items: [
      { text: 'Start Here (GM Guide)', link: '/gm/' },
      { text: 'How Your AI GM Remembers', link: '/gm/memory' },
      { text: 'Running Sessions, Maps & Prep', link: '/gm/running-sessions' }
    ]
  },
  {
    text: 'Tabletop Walkthroughs',
    collapsed: false,
    items: [
      { text: 'Walkthroughs Overview', link: '/walkthroughs/' },
      { text: '1. Launching Your First Campaign', link: '/walkthroughs/first-campaign' },
      { text: '2. Tactical Combat, Initiative & Stealth', link: '/walkthroughs/combat-and-tactics' },
      { text: '3. Living World, Oracle & Custom Tables', link: '/walkthroughs/living-world-and-oracle' },
      { text: '4. Hex Crawls, Dungeons & Persisted Boards', link: '/walkthroughs/maps-and-exploration' },
      { text: '5. Rulebooks, Lorebooks & Content Workbench', link: '/walkthroughs/lore-and-content-workbench' }
    ]
  },
  {
    text: 'Developer Side',
    collapsed: false,
    items: [
      { text: 'Switch to For Developers →', link: '/developers/' },
      { text: 'Technical Memory Deep Dive →', link: '/concepts/memory' }
    ]
  }
]

const developerSidebar = [
  {
    text: 'For Developers',
    collapsed: false,
    items: [
      { text: 'Developer Overview', link: '/developers/' },
      { text: 'Quick Start & Smoke Test', link: '/getting-started/' },
      { text: 'Installation, Builds & Spins', link: '/getting-started/installation' },
      { text: 'Upstream Kompile Harness', link: '/getting-started/upstream-kompile' }
    ]
  },
  {
    text: 'Architecture Deep Dives',
    collapsed: false,
    items: [
      { text: 'Memory Architecture Deep Dive', link: '/concepts/memory' }
    ]
  },
  {
    text: 'CLI, MCP & Integration',
    collapsed: false,
    items: [
      { text: 'CLI & Launcher Reference', link: '/reference/cli-and-launcher' },
      { text: 'MCP Server, Prompts & Resources', link: '/reference/mcp-and-prompts' }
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
      { text: 'Kompile Docs Home', link: 'https://getkompile.github.io/kompile/' },
      { text: 'CLI & Web Harness', link: 'https://getkompile.github.io/kompile/getting-started/cli-vs-web' },
      { text: 'Starting & Remote Sign-In', link: 'https://getkompile.github.io/kompile/getting-started/agent-walkthroughs' },
      { text: 'Slash Commands (/)', link: 'https://getkompile.github.io/kompile/cli/slash-commands' },
      { text: 'MCP Architecture & Tools', link: 'https://getkompile.github.io/kompile/mcp/server-architecture' },
      { text: 'Persistent Memory', link: 'https://getkompile.github.io/kompile/concepts/memory' },
      { text: 'Knowledge Graphs & Reasoning', link: 'https://getkompile.github.io/kompile/concepts/graphs-and-reasoning' },
      { text: 'Local Models (local-runtime)', link: 'https://getkompile.github.io/kompile/local-models/' },
      { text: 'Spins & Extensions', link: 'https://getkompile.github.io/kompile/cli/spins' }
    ]
  },
  {
    text: 'Game Master Side',
    collapsed: false,
    items: [
      { text: 'Switch to For GMs & Players →', link: '/gm/' },
      { text: 'How Your AI GM Remembers (GM) →', link: '/gm/memory' }
    ]
  }
]

export default defineConfig({
  lang: 'en-US',
  title: 'Elthoria Harness',
  description:
    'Authoritative tabletop roleplay state engine, living world simulation, combat/stealth runtime, and MCP Game Master harness built on Kompile.',
  base,
  cleanUrls: true,
  lastUpdated: true,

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
      alt: 'Elthoria Harness'
    },
    siteTitle: 'Elthoria Harness',

    search: {
      provider: 'local'
    },

    nav: [
      { text: 'For GMs', link: '/gm/', activeMatch: '^/(gm|walkthroughs)/' },
      {
        text: 'For Developers',
        link: '/developers/',
        activeMatch: '^/(developers|concepts|reference|roleplay-tools|getting-started)/'
      },
      { text: 'Walkthroughs', link: '/walkthroughs/' },
      { text: 'Tools Reference', link: '/roleplay-tools/' },
      {
        text: 'Upstream Kompile',
        link: 'https://getkompile.github.io/kompile/'
      }
    ],

    sidebar: {
      '/gm/': gmSidebar,
      '/walkthroughs/': gmSidebar,
      '/developers/': developerSidebar,
      '/concepts/': developerSidebar,
      '/reference/': developerSidebar,
      '/roleplay-tools/': developerSidebar,
      '/getting-started/': developerSidebar
    },

    socialLinks: [
      { icon: 'github', link: 'https://github.com/elthoria-ai/elthoria-harness' }
    ],

    editLink: {
      pattern: 'https://github.com/elthoria-ai/elthoria-harness/edit/main/docs/:path',
      text: 'Edit this page on GitHub'
    },

    footer: {
      message: 'Built on the upstream Kompile harness. Released under the MIT License.',
      copyright: 'Copyright © 2026 Elthoria AI'
    }
  }
})
