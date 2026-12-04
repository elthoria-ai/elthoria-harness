<script setup lang="ts">
import { withBase } from 'vitepress'
import { computed, ref } from 'vue'

type Surface = 'gm-chat' | 'mcp-server' | 'source-install'
type Transport = 'stdio' | 'sse'

const surface = ref<Surface>('gm-chat')
const transport = ref<Transport>('stdio')
const copied = ref(false)

const command = computed(() => {
  if (surface.value === 'gm-chat') {
    return '~/.elthoria/bin/elthoria'
  }
  if (surface.value === 'mcp-server') {
    return transport.value === 'stdio'
      ? '~/.elthoria/bin/elthoria server --transport stdio --port 0'
      : '~/.elthoria/bin/elthoria server --transport sse --port 8083 --server.address=127.0.0.1'
  }
  return './mvnw -pl elthoria-mcp-server -am package -Delthoria.dist -DskipTests && ./elthoria-mcp-server/install.sh'
})

const summaryText = computed(() => {
  if (surface.value === 'gm-chat') {
    return 'Starts the Kompile-backed Elthoria GM chat with the elthoria-gm role, pinned play dashboard, and unified ~/.elthoria/kompile-harness knowledge workspace.'
  }
  if (surface.value === 'mcp-server') {
    return transport.value === 'stdio'
      ? 'Runs an isolated stdio MCP server (ideal for .mcp.json, Claude Desktop, or per-client harnesses) exposing 300+ roleplay tools.'
      : 'Runs a shared localhost SSE MCP server at http://127.0.0.1:8083/mcp/sse for Codex, Antigravity (agy), or multi-client local tooling.'
  }
  return 'Packages the composed headless distribution and installs ~/.elthoria/bin/elthoria without modifying your existing ~/.kompile home.'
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
          :class="{ active: surface === 'gm-chat' }"
          role="tab"
          :aria-selected="surface === 'gm-chat'"
          @click="surface = 'gm-chat'"
        >
          GM Harness (Chat)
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
          :class="{ active: surface === 'source-install' }"
          role="tab"
          :aria-selected="surface === 'source-install'"
          @click="surface = 'source-install'"
        >
          Build &amp; Install
        </button>
      </div>

      <div v-if="surface === 'mcp-server'" class="kompile-channel-controls" aria-label="MCP transport">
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
          href="https://getkompile.github.io/kompile/getting-started/installation"
          target="_blank"
          rel="noopener noreferrer"
        >
          Requires Kompile CLI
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
          <a :href="withBase('/getting-started/installation')">Install &amp; spin packaging</a>
          <a :href="withBase('/walkthroughs/first-campaign')">First campaign walkthrough</a>
          <a href="https://getkompile.github.io/kompile/" target="_blank" rel="noopener noreferrer">
            Upstream Kompile docs
          </a>
        </div>
      </div>
    </div>
  </div>
</template>
