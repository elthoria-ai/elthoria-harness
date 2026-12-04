<script setup lang="ts">
import { withBase } from 'vitepress'
import { computed, ref } from 'vue'

type Surface = 'jbang' | 'mcp-server' | 'source-build'
type Mode = 'web' | 'chat'
type Transport = 'stdio' | 'sse'

const surface = ref<Surface>('jbang')
const mode = ref<Mode>('web')
const transport = ref<Transport>('stdio')
const copied = ref(false)

const command = computed(() => {
  if (surface.value === 'jbang') {
    return mode.value === 'web'
      ? 'jbang elthoria-web@elthoria-ai/elthoria-harness --web-port 9181 --open-browser'
      : 'jbang elthoria-chat@elthoria-ai/elthoria-harness'
  }
  if (surface.value === 'mcp-server') {
    return transport.value === 'stdio'
      ? 'jbang elthoria-server@elthoria-ai/elthoria-harness --transport stdio --port 0'
      : 'jbang elthoria-server@elthoria-ai/elthoria-harness --transport sse --port 8083 --server.address=127.0.0.1'
  }
  return './build-dist.sh any'
})

const summaryText = computed(() => {
  if (surface.value === 'jbang') {
    return mode.value === 'web'
      ? 'One self-contained download — bundles Kompile CLI + Web Chat, Elthoria MCP server, GM role & skills, and zero-Angular Tactical/Hex/World panels. Auto-provisions Java 17+ via JBang.'
      : 'Launches the self-contained Elthoria GM terminal chat with bundled Kompile runtime, pinned play dashboard, and unified ~/.elthoria/kompile-harness knowledge workspace.'
  }
  if (surface.value === 'mcp-server') {
    return transport.value === 'stdio'
      ? 'Runs an isolated stdio MCP server (ideal for .mcp.json, Claude Desktop, or per-client harnesses) exposing 300+ roleplay tools.'
      : 'Runs a shared localhost SSE MCP server at http://127.0.0.1:8083/mcp/sse for Codex, Antigravity (agy), or multi-client local tooling.'
  }
  return 'Builds the complete self-contained elthoria-harness-<version>-any.zip in one command — automatically bundling Kompile, Elthoria MCP server, and zero-Angular web panels.'
})

async function copyCommand() {
  try {
    await navigator.clipboard.writeText(command.value)
    copied.value = true
    window.setTimeout(() => {
      copied.value = false
    }, 1800)
  } catch {
    copied.value = false
  }
}
</script>

<template>
  <div class="kompile-install-card">
    <div class="kompile-install-header">
      <div class="kompile-install-tabs" role="tablist" aria-label="Launch mode">
        <button
          type="button"
          class="kompile-tab-btn"
          :class="{ active: surface === 'jbang' }"
          role="tab"
          :aria-selected="surface === 'jbang'"
          @click="surface = 'jbang'"
        >
          Quick Start (JBang)
        </button>
        <button
          type="button"
          class="kompile-tab-btn"
          :class="{ active: surface === 'mcp-server' }"
          role="tab"
          :aria-selected="surface === 'mcp-server'"
          @click="surface = 'mcp-server'"
        >
          Standalone MCP Server
        </button>
        <button
          type="button"
          class="kompile-tab-btn"
          :class="{ active: surface === 'source-build' }"
          role="tab"
          :aria-selected="surface === 'source-build'"
          @click="surface = 'source-build'"
        >
          Build From Source
        </button>
      </div>

      <div v-if="surface === 'jbang'" class="kompile-channel-controls" aria-label="Interface">
        <span>UI:</span>
        <button
          type="button"
          class="kompile-channel-pill"
          :class="{ active: mode === 'web' }"
          @click="mode = 'web'"
        >
          Web Play
        </button>
        <button
          type="button"
          class="kompile-channel-pill"
          :class="{ active: mode === 'chat' }"
          @click="mode = 'chat'"
        >
          Terminal
        </button>
      </div>
      <div v-else-if="surface === 'mcp-server'" class="kompile-channel-controls" aria-label="MCP transport">
        <span>Transport:</span>
        <button
          type="button"
          class="kompile-channel-pill"
          :class="{ active: transport === 'stdio' }"
          @click="transport = 'stdio'"
        >
          stdio
        </button>
        <button
          type="button"
          class="kompile-channel-pill"
          :class="{ active: transport === 'sse' }"
          @click="transport = 'sse'"
        >
          sse
        </button>
      </div>
      <div v-else class="kompile-channel-controls">
        <a
          class="kompile-release-badge"
          href="https://github.com/elthoria-ai/elthoria-harness/releases"
          target="_blank"
          rel="noopener noreferrer"
        >
          Self-contained · Kompile bundled
        </a>
      </div>
    </div>

    <div class="kompile-install-body">
      <div class="kompile-cmd-row">
        <code>{{ command }}</code>
        <button type="button" class="kompile-copy-btn" @click="copyCommand">
          {{ copied ? 'Copied' : 'Copy' }}
        </button>
      </div>

      <div class="kompile-install-meta">
        <div>
          <span>{{ summaryText }}</span>
        </div>

        <div class="kompile-install-sublinks">
          <a :href="withBase('/getting-started/installation')">All install options</a>
          <a :href="withBase('/walkthroughs/first-campaign')">First campaign walkthrough</a>
          <a href="https://github.com/elthoria-ai/elthoria-harness/releases" target="_blank" rel="noopener noreferrer">
            GitHub Releases
          </a>
        </div>
      </div>
    </div>
  </div>
</template>
