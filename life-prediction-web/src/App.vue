<script setup lang="ts">
import { RouterView } from 'vue-router'
import { onMounted } from 'vue'
import { useThemeStore } from '@/stores/theme'
import GlobalMessageHost from '@/components/GlobalMessageHost.vue'

const themeStore = useThemeStore()

onMounted(() => {
  themeStore.initTheme()
})
</script>

<template>
  <GlobalMessageHost />
  <div class="app-scale-shell">
    <RouterView />
  </div>
</template>

<style>
html,
body {
  width: 100%;
  height: 100%;
  overflow: hidden;
}

#app {
  width: 100vw;
  height: 100vh;
  min-height: 100vh;
  overflow: hidden;
}

.app-scale-shell {
  width: 100%;
  height: 100%;
  min-height: 100vh;
}

@media (min-width: 768px) {
  .app-scale-shell {
    --app-scale: 0.85;
    position: fixed;
    left: 0;
    top: 0;
    width: calc(100vw / var(--app-scale));
    height: calc(100vh / var(--app-scale));
    min-height: calc(100vh / var(--app-scale));
    transform: scale(var(--app-scale));
    transform-origin: top left;
    overflow: hidden;
  }

  .app-scale-shell > * {
    width: 100%;
    height: 100%;
  }
}
</style>
