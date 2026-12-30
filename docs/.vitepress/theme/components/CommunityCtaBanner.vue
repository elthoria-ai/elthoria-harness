<script setup lang="ts">
import { withBase } from 'vitepress'

const REPO_URL = 'https://github.com/elthoria-ai/elthoria-harness'
const SUBSTACK_URL = 'https://getkompile.substack.com/?utm_source=elthoria_docs&utm_medium=doc_footer&utm_campaign=subscribe'
const KOMPILE_URL = 'https://www.getkompile.com/?utm_source=elthoria_docs&utm_medium=doc_footer'
const DISCORD_URL = 'https://discord.gg/wjbxqVZFdF'

function onSubscribeClick() {
  if (typeof window !== 'undefined' && (window as any).posthog?.capture) {
    ;(window as any).posthog.capture(
      'subscribe_cta_clicked',
      {
        site: 'elthoria_docs',
        surface: 'doc_footer',
        source_path: window.location.pathname
      },
      { transport: 'sendBeacon', send_instantly: true }
    )
  }
}
</script>

<template>
  <aside class="elthoria-doc-cta" aria-label="Try Elthoria, subscribe, or join Discord">
    <div class="elthoria-doc-cta-copy">
      <strong>Run a persistent living world on your own machine</strong>
      <span>Install Elthoria locally, subscribe to Kompile + Elthoria release notes, or join fellow GMs on Discord.</span>
    </div>
    <div class="elthoria-doc-cta-actions">
      <a
        class="elthoria-cta-pill elthoria-cta-star"
        :href="REPO_URL"
        target="_blank"
        rel="noopener noreferrer"
      >
        <span aria-hidden="true">★</span>
        <span>Star on GitHub</span>
      </a>
      <a
        class="elthoria-cta-pill elthoria-cta-primary"
        :href="SUBSTACK_URL"
        target="_blank"
        rel="noopener noreferrer"
        @click="onSubscribeClick"
      >
        Subscribe
      </a>
      <a
        class="elthoria-doc-cta-link"
        :href="DISCORD_URL"
        target="_blank"
        rel="noopener noreferrer"
      >
        Discord
      </a>
      <a
        class="elthoria-doc-cta-link"
        :href="KOMPILE_URL"
        target="_blank"
        rel="noopener noreferrer"
      >
        Built on Kompile →
      </a>
      <a class="elthoria-doc-cta-link" :href="withBase('/getting-started/')">
        Quick Start →
      </a>
    </div>
  </aside>
</template>

<style scoped>
.elthoria-doc-cta {
  margin-top: 32px;
  padding: 18px 20px;
  border-radius: 12px;
  border: 1px solid var(--vp-c-border);
  background: var(--vp-c-bg-soft);
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.elthoria-doc-cta-copy {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 220px;
  flex: 1;
}

.elthoria-doc-cta-copy strong {
  font-size: 0.96rem;
  color: var(--vp-c-text-1);
}

.elthoria-doc-cta-copy span {
  font-size: 0.85rem;
  color: var(--vp-c-text-2);
}

.elthoria-doc-cta-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.elthoria-cta-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 30px;
  padding: 0 12px;
  border-radius: 999px;
  font-size: 0.8rem;
  font-weight: 600;
  line-height: 1;
  text-decoration: none !important;
  white-space: nowrap;
}

.elthoria-cta-star {
  border: 1px solid var(--vp-c-border);
  background: var(--vp-c-bg);
  color: var(--vp-c-text-1) !important;
}

.elthoria-cta-primary {
  border: 1px solid transparent;
  background: var(--vp-button-brand-bg, #1E3A8A);
  color: #ffffff !important;
}

.elthoria-doc-cta-link {
  font-size: 0.84rem;
  font-weight: 600;
  color: var(--vp-c-brand-1);
  text-decoration: none;
}

.elthoria-doc-cta-link:hover {
  text-decoration: underline;
}
</style>
