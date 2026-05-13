import { defineStore } from 'pinia'
import { ref, watch } from 'vue'

export type ThemeMode = 'light' | 'dark' | 'system'

export const useThemeStore = defineStore('theme', () => {
  const mode = ref<ThemeMode>('system')
  const isDark = ref(false)

  // 获取系统主题
  function getSystemTheme(): boolean {
    return window.matchMedia('(prefers-color-scheme: dark)').matches
  }

  // 应用主题
  function applyTheme() {
    if (mode.value === 'system') {
      isDark.value = getSystemTheme()
    } else {
      isDark.value = mode.value === 'dark'
    }

    if (isDark.value) {
      document.documentElement.classList.add('dark')
    } else {
      document.documentElement.classList.remove('dark')
    }
  }

  // 设置主题模式
  function setMode(newMode: ThemeMode) {
    mode.value = newMode
    applyTheme()
  }

  // 切换主题
  function toggleTheme() {
    if (mode.value === 'light') {
      setMode('dark')
    } else if (mode.value === 'dark') {
      setMode('system')
    } else {
      setMode('light')
    }
  }

  // 监听系统主题变化
  function initTheme() {
    applyTheme()
    
    const mediaQuery = window.matchMedia('(prefers-color-scheme: dark)')
    mediaQuery.addEventListener('change', () => {
      if (mode.value === 'system') {
        applyTheme()
      }
    })
  }

  // 监听 mode 变化
  watch(mode, () => {
    applyTheme()
  })

  return {
    mode,
    isDark,
    setMode,
    toggleTheme,
    initTheme
  }
}, {
  persist: {
    key: 'life-prediction-theme',
    paths: ['mode']
  }
})
