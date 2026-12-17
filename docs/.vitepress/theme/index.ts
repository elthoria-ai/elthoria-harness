import type { Theme } from 'vitepress'
import DefaultTheme from 'vitepress/theme'
import { h } from 'vue'
import CommunityCta from './components/CommunityCta.vue'
import InstallWidget from './components/InstallWidget.vue'
import DocsVersionMeta from './components/DocsVersionMeta.vue'
import './custom.css'

export default {
  extends: DefaultTheme,
  Layout() {
    return h(DefaultTheme.Layout, null, {
      'nav-bar-content-after': () => h(CommunityCta, { placement: 'navbar' }),
      'nav-screen-content-after': () => h(CommunityCta, { placement: 'drawer' }),
      'doc-footer-before': () => h(DocsVersionMeta)
    })
  },
  enhanceApp({ app }) {
    app.component('InstallWidget', InstallWidget)
    app.component('CommunityCta', CommunityCta)
  }
} satisfies Theme
