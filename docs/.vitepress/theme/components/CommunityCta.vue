<script setup lang="ts">
import { withBase } from 'vitepress'
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

const props = withDefaults(
  defineProps<{
    placement?: 'navbar' | 'drawer'
  }>(),
  {
    placement: 'navbar'
  }
)

const REPO = 'elthoria-ai/elthoria-harness'
const GITHUB_URL = `https://github.com/${REPO}`
const RELEASES_URL = `${GITHUB_URL}/releases`
const STAR_CACHE_KEY = 'elthoria:github-stars:v1'
const RELEASE_CACHE_KEY = 'elthoria:latest-release:v1'
const CACHE_TTL_MS = 10 * 60 * 1000

const isMounted = ref(false)
const modalOpen = ref(false)
const starCount = ref<number | null>(null)
const latestTag = ref<string | null>(null)
const copiedId = ref<string | null>(null)

const installCommands = [
  {
    id: 'unix',
    label: 'macOS & Linux',
    cmd: 'curl -fsSL https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.sh | bash'
  },
  {
    id: 'windows',
    label: 'Windows (PowerShell)',
    cmd: 'irm https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.ps1 | iex'
  },
  {
    id: 'launch',
    label: 'Launch Web Play Table',
    cmd: 'elthoria web --web-port 9181 --open-browser'
  }
]

const formattedStars = computed(() => {
  if (starCount.value === null) return null
  if (starCount.value >= 1000) {
    return `${(starCount.value / 1000).toFixed(1).replace(/\.0$/, '')}k`
  }
  return String(starCount.value)
})

const latestReleaseUrl = computed(() =>
  latestTag.value ? `${RELEASES_URL}/tag/${latestTag.value}` : RELEASES_URL
)

function readCache<T>(key: string): T | null {
  try {
    const raw = window.sessionStorage.getItem(key)
    if (!raw) return null
    const parsed = JSON.parse(raw) as { ts?: number; value?: T }
    if (typeof parsed.ts === 'number' && Date.now() - parsed.ts < CACHE_TTL_MS && parsed.value !== undefined) {
      return parsed.value
    }
  } catch {
    // Ignore storage errors (private mode / blocked storage).
  }
  return null
}

function writeCache<T>(key: string, value: T): void {
  try {
    window.sessionStorage.setItem(key, JSON.stringify({ ts: Date.now(), value }))
  } catch {
    // Ignore storage errors.
  }
}

async function loadGitHubMetadata() {
  const cachedStars = readCache<number>(STAR_CACHE_KEY)
  if (typeof cachedStars === 'number') {
    starCount.value = cachedStars
  } else {
    try {
      const res = await fetch(`https://api.github.com/repos/${REPO}`, {
        headers: { Accept: 'application/vnd.github+json' }
      })
      if (res.ok) {
        const data = await res.json()
        if (typeof data?.stargazers_count === 'number') {
          starCount.value = data.stargazers_count
          writeCache(STAR_CACHE_KEY, data.stargazers_count)
        }
      }
    } catch {
      // Offline or GitHub API rate limit — omit count gracefully.
    }
  }

  const cachedTag = readCache<string>(RELEASE_CACHE_KEY)
  if (typeof cachedTag === 'string' && cachedTag) {
    latestTag.value = cachedTag
  } else {
    try {
      const res = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`, {
        headers: { Accept: 'application/vnd.github+json' }
      })
      if (res.ok) {
        const data = await res.json()
        const tag = typeof data?.tag_name === 'string' ? data.tag_name.trim() : ''
        if (tag) {
          latestTag.value = tag
          writeCache(RELEASE_CACHE_KEY, tag)
        }
      }
    } catch {
      // Offline or rate limit — link to /releases cleanly.
    }
  }
}

function openModal() {
  modalOpen.value = true
}

function closeModal() {
  modalOpen.value = false
}

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape' && modalOpen.value) {
    closeModal()
  }
}

async function copyCommand(id: string, cmd: string) {
  try {
    await navigator.clipboard.writeText(cmd)
    copiedId.value = id
    window.setTimeout(() => {
      if (copiedId.value === id) {
        copiedId.value = null
      }
    }, 1800)
  } catch {
    copiedId.value = null
  }
}

onMounted(() => {
  isMounted.value = true
  window.addEventListener('keydown', onKeydown)
  loadGitHubMetadata()
})

onBeforeUnmount(() => {
  if (typeof window !== 'undefined') {
    window.removeEventListener('keydown', onKeydown)
  }
})
</script>

<template>
  <div class="elthoria-cta-group" :class="`is-${props.placement}`">
    <a
      class="elthoria-cta-star"
      :href="GITHUB_URL"
      target="_blank"
      rel="noopener noreferrer"
      title="Star Elthoria on GitHub"
    >
      <svg class="elthoria-cta-icon" viewBox="0 0 16 16" fill="currentColor" aria-hidden="true">
        <path
          d="M8 0C3.58 0 0 3.58 0 8c0 3.54 2.29 6.53 5.47 7.59.4.07.55-.17.55-.38
             0-.19-.01-.82-.01-1.49-2.01.37-2.53-.49-2.69-.94-.09-.23-.48-.94-.82-1.13
             -.28-.15-.68-.52-.01-.53.63-.01 1.08.58 1.23.82.72 1.21 1.87.87 2.33.66
             .07-.52.28-.87.51-1.07-1.78-.2-3.64-.89-3.64-3.95 0-.87.31-1.59.82-2.15
             -.08-.2-.36-1.02.08-2.12 0 0 .67-.21 2.2.82.64-.18 1.32-.27 2-.27.68 0
             1.36.09 2 .27 1.53-1.04 2.2-.82 2.2-.82.44 1.1.16 1.92.08 2.12.51.56.82
             1.27.82 2.15 0 3.07-1.87 3.75-3.65 3.95.29.25.54.73.54 1.48 0 1.07-.01
             1.93-.01 2.2 0 .21.15.46.55.38A8.013 8.013 0 0 0 16 8c0-4.42-3.58-8-8-8Z"
        />
      </svg>
      <svg class="elthoria-cta-star-glyph" viewBox="0 0 16 16" fill="currentColor" aria-hidden="true">
        <path
          d="M8 .25a.75.75 0 0 1 .673.418l1.882 3.815 4.21.612a.75.75 0 0 1 .416
             1.279l-3.046 2.97.719 4.192a.751.751 0 0 1-1.088.791L8 12.347l-3.766
             1.98a.75.75 0 0 1-1.088-.79l.72-4.194L.818 6.374a.75.75 0 0 1
             .416-1.28l4.21-.611L7.327.668A.75.75 0 0 1 8 .25Z"
        />
      </svg>
      <span>Star</span>
      <span v-if="formattedStars !== null" class="elthoria-cta-star-count">{{ formattedStars }}</span>
    </a>

    <button
      type="button"
      class="elthoria-cta-download"
      @click="openModal"
    >
      <svg class="elthoria-cta-icon" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
        <path d="M8 2.25v7.5m0 0-3-3m3 3 3-3M2.5 12.75h11" stroke-linecap="round" stroke-linejoin="round" />
      </svg>
      <span>Download</span>
    </button>
  </div>

  <Teleport v-if="isMounted" to="body">
    <div
      v-if="modalOpen"
      class="elthoria-modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="elthoria-download-modal-title"
      @click.self="closeModal"
    >
      <div class="elthoria-modal-card">
        <div class="elthoria-modal-header">
          <div class="elthoria-modal-title-wrap">
            <h2 id="elthoria-download-modal-title">Download Elthoria</h2>
            <a
              v-if="latestTag"
              class="kompile-release-badge"
              :href="latestReleaseUrl"
              target="_blank"
              rel="noopener noreferrer"
            >
              {{ latestTag }}
            </a>
          </div>
          <button type="button" class="elthoria-modal-close" aria-label="Close download modal" @click="closeModal">
            &times;
          </button>
        </div>

        <p class="elthoria-modal-subtitle">
          One self-contained install into <code>~/.elthoria</code> — includes the TTRPG rules &amp; living-world runtime, 358 MCP tools, interactive Tactical &amp; Hex boards, and automatic Java 17+ setup.
        </p>

        <div class="elthoria-modal-commands">
          <div v-for="item in installCommands" :key="item.id" class="elthoria-modal-cmd-block">
            <div class="elthoria-modal-cmd-label">{{ item.label }}</div>
            <div class="kompile-cmd-row">
              <code>{{ item.cmd }}</code>
              <button
                type="button"
                class="kompile-copy-btn"
                @click="copyCommand(item.id, item.cmd)"
              >
                {{ copiedId === item.id ? 'Copied' : 'Copy' }}
              </button>
            </div>
          </div>
        </div>

        <div class="elthoria-modal-footer">
          <a :href="latestReleaseUrl" target="_blank" rel="noopener noreferrer">
            GitHub Releases &amp; Archives ↗
          </a>
          <a :href="GITHUB_URL" target="_blank" rel="noopener noreferrer">
            Star on GitHub ↗
          </a>
          <a :href="withBase('/how-to-play')" @click="closeModal">
            How to Play
          </a>
          <a :href="withBase('/getting-started/installation')" @click="closeModal">
            Install Options
          </a>
        </div>
      </div>
    </div>
  </Teleport>
</template>
