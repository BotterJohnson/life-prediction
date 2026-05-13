<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { BrainCircuit, ShieldCheck, HeartPulse } from 'lucide-vue-next'
import { useUserStore } from '@/stores/user'
import { useThemeStore } from '@/stores/theme'
import WarpBackground from '@/components/inspira/WarpBackground.vue'

const { t, locale } = useI18n()
const router = useRouter()
const userStore = useUserStore()
const themeStore = useThemeStore()

const showLangMenu = ref(false)
const showThemeMenu = ref(false)
const showProtocolModal = ref(false)
const protocolTitle = ref('')
const protocolContent = ref('')

// 文字闪动效果 - "无限未来" 和 "身体健康" 交替
const highlightWords = ['home.titleWord1', 'home.titleWord2']
const currentWordIndex = ref(0)
let highlightInterval: ReturnType<typeof setInterval> | null = null

const currentWord = computed(() => t(highlightWords[currentWordIndex.value]))

const currentLocale = computed({
  get: () => locale.value,
  set: (val) => {
    locale.value = val
    localStorage.setItem('locale', val)
    showLangMenu.value = false
  }
})

const ctaSecondaryText = computed(() =>
  currentLocale.value === 'zh-CN' ? '查看核心能力' : 'Explore Features'
)

const themeIcon = computed(() => {
  if (themeStore.mode === 'light') return 'light_mode'
  if (themeStore.mode === 'dark') return 'dark_mode'
  return 'contrast'
})

const warpGridColor = computed(() =>
  themeStore.isDark ? 'rgba(255,255,255,0.15)' : 'rgba(99,102,241,0.1)'
)

const warpBeamColor = computed(() =>
  themeStore.isDark ? 'rgba(139, 92, 246, 0.7)' : 'rgba(99, 102, 241, 0.6)'
)

function setTheme(mode: 'light' | 'dark' | 'system') {
  themeStore.setMode(mode)
  showThemeMenu.value = false
}

function handleGetStarted() {
  if (userStore.isLoggedIn) {
    router.push('/app/dashboard')
  } else {
    router.push('/register')
  }
}

function handleLogin() {
  router.push('/login')
}

function openProtocolModal(type: 'terms' | 'privacy') {
  if (type === 'terms') {
    protocolTitle.value = t('nav.terms')
    protocolContent.value = t('auth.termsContent')
  } else {
    protocolTitle.value = t('nav.privacyPolicy')
    protocolContent.value = t('auth.privacyContent')
  }
  showProtocolModal.value = true
}

function handleSupportClick() {
  if (userStore.isLoggedIn) {
    router.push('/app/settings')
    return
  }
  router.push('/login')
}

onMounted(() => {
  themeStore.initTheme()
  // 启动文字闪动 - 每 2.5 秒切换
  highlightInterval = setInterval(() => {
    currentWordIndex.value = (currentWordIndex.value + 1) % highlightWords.length
  }, 2500)
})

onUnmounted(() => {
  if (highlightInterval) {
    clearInterval(highlightInterval)
  }
})
</script>

<template>
  <div class="relative text-slate-900 dark:text-slate-100 font-display overflow-x-hidden min-h-screen flex flex-col">
    <!-- 背景动效 -->
    <WarpBackground
      class="fixed inset-0 z-0 pointer-events-none"
      :grid-color="warpGridColor"
      :beam-color="warpBeamColor"
      :perspective="120"
      :beams-per-side="4"
      :beam-size="8"
      :beam-duration="3"
      :beam-delay-min="0"
      :beam-delay-max="2"
    />

    <!-- 导航栏 -->
    <header class="relative sticky top-0 z-50 w-full glass-nav transition-all duration-300">
      <div class="px-4 md:px-8 py-4 flex items-center justify-between mx-auto max-w-7xl">
        <div class="flex items-center gap-3 group cursor-pointer" @click="router.push('/')">
          <div class="relative size-10 rounded-xl bg-gradient-brand flex items-center justify-center text-white shadow-lg overflow-hidden">
            <div class="absolute inset-0 bg-white/20 translate-y-full group-hover:translate-y-0 transition-transform duration-300"></div>
            <span class="material-symbols-outlined text-2xl relative z-10">vital_signs</span>
          </div>
          <div class="flex flex-col">
            <h2 class="text-slate-900 dark:text-white text-lg font-bold tracking-tight leading-none">Life Horizon</h2>
            <span class="text-[10px] uppercase tracking-widest text-slate-500 dark:text-slate-400 font-semibold">Intelligence</span>
          </div>
        </div>

        <div class="flex items-center gap-6">
          <nav class="hidden md:flex items-center gap-8">
            <a href="#how-it-works" class="text-sm font-medium text-slate-600 dark:text-slate-400 hover:text-brand-primary dark:hover:text-white transition-colors relative group">
              {{ t('nav.features') }}
              <span class="absolute -bottom-1 left-0 w-0 h-0.5 bg-brand-secondary transition-all group-hover:w-full"></span>
            </a>
            <a href="#science" class="text-sm font-medium text-slate-600 dark:text-slate-400 hover:text-brand-primary dark:hover:text-white transition-colors relative group">
              {{ t('nav.science') }}
              <span class="absolute -bottom-1 left-0 w-0 h-0.5 bg-brand-secondary transition-all group-hover:w-full"></span>
            </a>
            <a href="#privacy" class="text-sm font-medium text-slate-600 dark:text-slate-400 hover:text-brand-primary dark:hover:text-white transition-colors relative group">
              {{ t('nav.privacy') }}
              <span class="absolute -bottom-1 left-0 w-0 h-0.5 bg-brand-secondary transition-all group-hover:w-full"></span>
            </a>
          </nav>

          <div class="flex items-center gap-3">
            <!-- 主题切换 -->
            <div class="relative">
              <button @click="showThemeMenu = !showThemeMenu" class="size-10 rounded-xl bg-slate-100 dark:bg-white/5 hover:bg-slate-200 dark:hover:bg-white/10 flex items-center justify-center transition-all border border-slate-200 dark:border-white/10">
                <span class="material-symbols-outlined text-slate-600 dark:text-slate-300">{{ themeIcon }}</span>
              </button>
              <div v-if="showThemeMenu" class="absolute right-0 top-12 bg-white dark:bg-slate-900/95 backdrop-blur-xl rounded-xl shadow-xl border border-slate-200 dark:border-white/10 py-2 min-w-[140px] z-50">
                <button @click="setTheme('light')" class="w-full px-4 py-2 text-left hover:bg-slate-100 dark:hover:bg-white/10 flex items-center gap-2 transition-colors" :class="themeStore.mode === 'light' ? 'text-brand-primary' : 'text-slate-700 dark:text-white/80'">
                  <span class="material-symbols-outlined text-lg">light_mode</span>{{ t('theme.light') }}
                </button>
                <button @click="setTheme('dark')" class="w-full px-4 py-2 text-left hover:bg-slate-100 dark:hover:bg-white/10 flex items-center gap-2 transition-colors" :class="themeStore.mode === 'dark' ? 'text-brand-primary' : 'text-slate-700 dark:text-white/80'">
                  <span class="material-symbols-outlined text-lg">dark_mode</span>{{ t('theme.dark') }}
                </button>
                <button @click="setTheme('system')" class="w-full px-4 py-2 text-left hover:bg-slate-100 dark:hover:bg-white/10 flex items-center gap-2 transition-colors" :class="themeStore.mode === 'system' ? 'text-brand-primary' : 'text-slate-700 dark:text-white/80'">
                  <span class="material-symbols-outlined text-lg">contrast</span>{{ t('theme.system') }}
                </button>
              </div>
            </div>

            <!-- 语言切换 -->
            <div class="relative">
              <button @click="showLangMenu = !showLangMenu" class="size-10 rounded-xl bg-slate-100 dark:bg-white/5 hover:bg-slate-200 dark:hover:bg-white/10 flex items-center justify-center transition-all border border-slate-200 dark:border-white/10">
                <span class="text-lg">{{ currentLocale === 'zh-CN' ? '🇨🇳' : '🇺🇸' }}</span>
              </button>
              <div v-if="showLangMenu" class="absolute right-0 top-12 bg-white dark:bg-slate-900/95 backdrop-blur-xl rounded-xl shadow-xl border border-slate-200 dark:border-white/10 py-2 min-w-[120px] z-50">
                <button @click="currentLocale = 'zh-CN'" class="w-full px-4 py-2 text-left hover:bg-slate-100 dark:hover:bg-white/10 flex items-center gap-2 transition-colors" :class="currentLocale === 'zh-CN' ? 'text-brand-primary' : 'text-slate-700 dark:text-white/80'">
                  <span>🇨🇳</span> 中文
                </button>
                <button @click="currentLocale = 'en-US'" class="w-full px-4 py-2 text-left hover:bg-slate-100 dark:hover:bg-white/10 flex items-center gap-2 transition-colors" :class="currentLocale === 'en-US' ? 'text-brand-primary' : 'text-slate-700 dark:text-white/80'">
                  <span>🇺🇸</span> English
                </button>
              </div>
            </div>

            <template v-if="userStore.isLoggedIn">
              <button @click="router.push('/app/dashboard')" class="group relative flex items-center justify-center overflow-hidden rounded-xl h-10 px-5 bg-slate-900 dark:bg-white text-white dark:text-slate-900 text-sm font-bold transition-all hover:shadow-glow hover:-translate-y-0.5">
                <span class="relative z-10 flex items-center gap-2">{{ t('nav.enterSystem') }}<span class="material-symbols-outlined text-sm transition-transform group-hover:translate-x-1">arrow_forward</span></span>
              </button>
            </template>
            <template v-else>
              <a @click="handleLogin" class="hidden sm:block text-sm font-semibold text-slate-600 dark:text-slate-300 hover:text-slate-900 dark:hover:text-white transition-colors px-3 py-2 rounded-lg hover:bg-slate-100 dark:hover:bg-white/5 cursor-pointer">{{ t('nav.login') }}</a>
              <button @click="handleGetStarted" class="group relative flex items-center justify-center overflow-hidden rounded-xl h-10 px-5 bg-slate-900 dark:bg-white text-white dark:text-slate-900 text-sm font-bold transition-all hover:shadow-glow hover:-translate-y-0.5">
                <span class="relative z-10 flex items-center gap-2">{{ t('nav.startAssessment') }}<span class="material-symbols-outlined text-sm transition-transform group-hover:translate-x-1">arrow_forward</span></span>
              </button>
            </template>
          </div>
        </div>
      </div>
    </header>

    <!-- Hero Section -->
    <main class="relative z-10 flex-grow flex flex-col items-center w-full">
      <section class="relative w-full px-4 pt-20 pb-20 md:pt-32 md:pb-32 max-w-7xl mx-auto overflow-visible">
        <div class="grid lg:grid-cols-2 gap-16 lg:gap-24 items-center">
          <div class="flex flex-col gap-8 text-center lg:text-left items-center lg:items-start z-10 relative">
            <div class="inline-flex items-center gap-2 px-4 py-1.5 rounded-full bg-brand-primary/5 dark:bg-brand-primary/10 border border-brand-primary/20 backdrop-blur-md shadow-sm">
              <span class="relative flex h-2.5 w-2.5">
                <span class="animate-ping absolute inline-flex h-full w-full rounded-full bg-brand-primary opacity-75"></span>
                <span class="relative inline-flex rounded-full h-2.5 w-2.5 bg-brand-primary"></span>
              </span>
              <span class="text-xs font-bold uppercase tracking-wider text-brand-primary">{{ t('home.badge') }}</span>
            </div>

            <h1 class="text-5xl sm:text-6xl lg:text-7xl font-black leading-[1.05] tracking-tight text-slate-900 dark:text-white">
              <span class="text-gradient">{{ t('home.title') }}</span>{{ t('home.titleSuffix') }}<br/><span class="text-gradient">{{ t('home.titlePrefix') }}</span><span class="text-gradient highlight-word">{{ currentWord }}</span>
            </h1>

            <p class="text-lg text-slate-600 dark:text-slate-300 leading-relaxed max-w-xl font-medium">{{ t('home.subtitle') }}</p>

            <div class="flex flex-col sm:flex-row gap-4 w-full sm:w-auto mt-2">
              <button @click="handleGetStarted" class="btn-primary h-14 px-8 text-lg w-full sm:w-auto shadow-lg shadow-brand-primary/25 group flex items-center justify-center">
                <span class="mr-2">{{ t('home.getStarted') }}</span>
                <span class="material-symbols-outlined transition-transform group-hover:translate-x-1">rocket_launch</span>
              </button>
              <button class="btn-secondary h-14 px-8 text-lg w-full sm:w-auto group flex items-center justify-center">
                <span class="mr-2">{{ t('home.learnMore') }}</span>
                <span class="material-symbols-outlined text-slate-400 group-hover:text-brand-primary transition-colors">play_circle</span>
              </button>
            </div>

            <div class="flex items-center gap-6 mt-4 pt-6 border-t border-slate-200 dark:border-white/10 w-full sm:w-auto justify-center lg:justify-start">
              <div class="flex flex-col">
                <span class="text-2xl font-bold text-slate-900 dark:text-white">50k+</span>
                <span class="text-xs text-slate-500 uppercase tracking-wide">{{ t('home.stats.users') }}</span>
              </div>
              <div class="w-px h-8 bg-slate-200 dark:bg-white/10"></div>
              <div class="flex flex-col">
                <span class="text-2xl font-bold text-slate-900 dark:text-white">98%</span>
                <span class="text-xs text-slate-500 uppercase tracking-wide">{{ t('home.stats.accuracy') }}</span>
              </div>
              <div class="w-px h-8 bg-slate-200 dark:bg-white/10"></div>
              <div class="flex -space-x-3">
                <div class="size-8 rounded-full bg-slate-300 border-2 border-white dark:border-slate-900 bg-cover" style="background-image: url('https://lh3.googleusercontent.com/aida-public/AB6AXuCdSVqnT7Yfh4jqlZlvbEq4TAuxS8Hj4ik9b9XLH2CIr8KS5cvWHyMNdIC6Aab2u-KHMCdeBLtMEBhwHUlaxbCu5eTTdlddXQd0Om0GWNmID7bccD8_OmdveLNNjhMroySuCgIr_8IyUYujR7Lf7wRLDUbtZEwEfh-LtsyKcGduMVzBaZvPw4J5fKR-AD34KrSywtLzgn7msVlfg-mrp97mvGn8p0-K6CSjtxDElxi0CLwwhP0FtkZwdMdHxy0j22pqRx-oyWNt4nA')"></div>
                <div class="size-8 rounded-full bg-slate-400 border-2 border-white dark:border-slate-900 bg-cover" style="background-image: url('https://lh3.googleusercontent.com/aida-public/AB6AXuAAM5Go8GLtjPzQeh2vgywGvl9AQYonLrMrdZEjPiotuqDaImGYsNG6FDxFhx1nW4etxsv2YyQ0hXacyj1cLjUTdsBFrfxU8G4Skq22ROh4AL5byg2sJegJwRqCwBGdVv-KboPnjeKHx9cir6k7SjYpJB4gElA5Yna1NhQrBRK2zjSycMrf5ndlixgAfTmBvNRCCaoQs2P1kjX9LBNOhvxUKzUzFuuIsQVoG4751v_KN6UX-ONAYT6My-lPQziH23u-DQPLlmWduKA')"></div>
                <div class="size-8 rounded-full bg-slate-500 border-2 border-white dark:border-slate-900 bg-cover" style="background-image: url('https://lh3.googleusercontent.com/aida-public/AB6AXuDYLQTesRfW696Kg4HP31KceMY0I_hglLDVx6XQZq1DtJa2E-EO60Wtmxz2mH18UoOrSPUuOY91T7Sm31aa77naJrb_Imu8vhsBegtY-EGq5GWdYcBV1N4bon552G2MksadFHfO2PeQTNGhOT2fgMIJpznYViBWbHjkPCzRomkN1r9k3IebodS17GL0PZ55LQWXW2U1CNh6cHuyTId_Koa5f9vojsHxXgdL9y60VUN25Vfvy31ubDdcvLoIPN5iB7UnvRXuN_NHHaM')"></div>
                <div class="size-8 rounded-full bg-slate-800 border-2 border-white dark:border-slate-900 flex items-center justify-center text-[10px] text-white font-bold">+</div>
              </div>
            </div>
          </div>

          <!-- 右侧卡片 -->
          <div class="relative w-full perspective-1000 z-0">
            <div class="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[120%] h-[120%] bg-gradient-brand opacity-20 blur-[100px] rounded-full"></div>
            <div class="relative z-10 rounded-[2rem] p-2 bg-gradient-to-br from-white/40 to-white/10 dark:from-white/10 dark:to-white/5 border border-white/40 dark:border-white/10 backdrop-blur-xl shadow-2xl shadow-brand-primary/10 transform transition-transform hover:scale-[1.02] duration-700 group">
              <!-- 基因树卡片 - 随主题变化 -->
              <div class="relative rounded-[1.5rem] overflow-hidden bg-slate-100 dark:bg-[#0f172a] aspect-[4/3]">
                <div class="absolute inset-0 bg-cover bg-center opacity-90 transition-transform duration-1000 group-hover:scale-110" style="background-image: url('https://lh3.googleusercontent.com/aida-public/AB6AXuD8zokO-GXKMknX41pIP8OQTXqoW_eyZ92l2tIvlqY9fHezgdutH4kLuLweg1NQGu2NwuqUeRAnxziTf5P2_JzAWKvhEypZWvcbUvIdgKAEgMctkAhn4ZX7QiByMosjrbKNY4JoKBDwbfVYMJJUHCkOTgfPfy0QHyW3iG5Dw6TvooDybHrZqo-EPosfcMZ9zwOlQGi1Jcy6zc6-HgGTH3xGnS7Wqj5Akl4PFJBlXvw2pnXdDcvvRwdv7YEAtR2RZDY4JIikCB6gENI')"></div>
                <div class="absolute inset-0 bg-gradient-to-t from-slate-100 dark:from-[#0f172a] via-slate-100/30 dark:via-[#0f172a]/30 to-transparent"></div>
                <div class="absolute top-6 left-6 right-6 flex justify-between items-start">
                  <div class="flex gap-2">
                    <div class="size-3 rounded-full bg-red-500/80"></div>
                    <div class="size-3 rounded-full bg-yellow-500/80"></div>
                    <div class="size-3 rounded-full bg-green-500/80"></div>
                  </div>
                  <div class="px-3 py-1 rounded-full bg-black/40 border border-white/10 backdrop-blur-md">
                    <span class="text-[10px] font-mono text-brand-accent uppercase tracking-wider animate-pulse">{{ t('home.hero.scanning') }}</span>
                  </div>
                </div>
                <div class="absolute bottom-6 left-6 right-6 glass-card rounded-xl p-5 border border-slate-200 dark:border-white/10 bg-white/90 dark:bg-[#0f172a]/80">
                  <div class="flex justify-between items-end mb-4">
                    <div>
                      <p class="text-xs text-brand-primary font-bold uppercase mb-1">{{ t('home.hero.aiAnalysis') }}</p>
                      <h3 class="text-slate-900 dark:text-white font-bold text-xl">{{ t('home.hero.reportGenerating') }}</h3>
                    </div>
                    <div class="text-right">
                      <span class="text-3xl font-black text-slate-900 dark:text-white">84<span class="text-lg text-slate-400 font-normal">.5</span></span>
                      <p class="text-[10px] text-slate-500 dark:text-slate-400 uppercase">{{ t('home.hero.predictedAge') }}</p>
                    </div>
                  </div>
                  <div class="space-y-2">
                    <div class="flex items-center gap-3 text-xs text-slate-600 dark:text-white/80">
                      <span class="w-12">{{ t('home.hero.genetics') }}</span>
                      <div class="flex-1 h-1.5 bg-slate-200 dark:bg-white/10 rounded-full overflow-hidden">
                        <div class="h-full w-[85%] bg-brand-primary rounded-full shadow-[0_0_10px_rgba(99,102,241,0.5)]"></div>
                      </div>
                    </div>
                    <div class="flex items-center gap-3 text-xs text-slate-600 dark:text-white/80">
                      <span class="w-12">{{ t('home.hero.lifestyle') }}</span>
                      <div class="flex-1 h-1.5 bg-slate-200 dark:bg-white/10 rounded-full overflow-hidden">
                        <div class="h-full w-[60%] bg-brand-secondary rounded-full shadow-[0_0_10px_rgba(168,85,247,0.5)]"></div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
            <div class="absolute -right-6 top-12 z-20 animate-float-delayed hidden lg:block">
              <div class="glass-card p-4 rounded-2xl flex items-center gap-3 border-l-4 border-l-brand-accent">
                <div class="size-10 rounded-full bg-brand-accent/20 flex items-center justify-center text-brand-accent">
                  <span class="material-symbols-outlined">ecg_heart</span>
                </div>
                <div>
                  <p class="text-xs text-slate-500 dark:text-slate-400 font-bold">{{ t('home.hero.hrv') }}</p>
                  <p class="text-sm font-bold text-slate-900 dark:text-white">{{ t('home.hero.hrvNormal') }}</p>
                </div>
              </div>
            </div>
            <div class="absolute -left-8 bottom-32 z-20 animate-float hidden lg:block">
              <div class="glass-card p-4 rounded-2xl flex items-center gap-3 border-l-4 border-l-brand-secondary">
                <div class="size-10 rounded-full bg-brand-secondary/20 flex items-center justify-center text-brand-secondary">
                  <span class="material-symbols-outlined">genetics</span>
                </div>
                <div>
                  <p class="text-xs text-slate-500 dark:text-slate-400 font-bold">{{ t('home.hero.geneRisk') }}</p>
                  <p class="text-sm font-bold text-slate-900 dark:text-white">{{ t('home.hero.lowRisk') }}</p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- How It Works Section -->
      <section id="how-it-works" class="w-full px-4 py-24 relative overflow-hidden">
        <div class="absolute top-0 right-0 w-1/3 h-full bg-gradient-to-l from-brand-primary/5 to-transparent"></div>
        <div class="max-w-7xl mx-auto flex flex-col gap-16 relative z-10">
          <div class="text-center max-w-3xl mx-auto space-y-4">
            <h2 class="text-3xl md:text-5xl font-black text-slate-900 dark:text-white tracking-tight">
              <span class="text-gradient">{{ t('home.howItWorks.title') }}</span>{{ t('home.howItWorks.titleSuffix') }}<span class="text-gradient">{{ t('home.howItWorks.titleHighlight') }}</span>
            </h2>
            <p class="text-slate-600 dark:text-slate-400 text-lg max-w-2xl mx-auto">{{ t('home.howItWorks.subtitle') }}</p>
          </div>
          <div class="grid md:grid-cols-3 gap-8">
            <div class="group relative p-8 rounded-[2rem] bg-white dark:bg-slate-800/80 border border-slate-200 dark:border-white/5 hover:border-brand-primary/30 transition-all duration-500 hover:shadow-2xl hover:shadow-brand-primary/10 hover:-translate-y-2">
              <div class="absolute inset-0 bg-gradient-to-br from-brand-primary/5 via-transparent to-transparent rounded-[2rem] opacity-0 group-hover:opacity-100 transition-opacity duration-500"></div>
              <div class="relative z-10 flex flex-col gap-6">
                <div class="size-16 rounded-2xl bg-gradient-to-br from-brand-primary/10 to-brand-secondary/10 flex items-center justify-center text-brand-primary group-hover:scale-110 transition-transform duration-500 border border-brand-primary/10">
                  <BrainCircuit class="how-it-works-icon" />
                </div>
                <div>
                  <h3 class="text-xl font-bold text-slate-900 dark:text-white mb-3 flex items-center gap-2">
                    {{ t('home.howItWorks.aiModel.title') }}
                    <span class="material-symbols-outlined text-brand-primary opacity-0 group-hover:opacity-100 transition-opacity text-sm">arrow_outward</span>
                  </h3>
                  <p class="text-slate-600 dark:text-slate-400 leading-relaxed text-sm">{{ t('home.howItWorks.aiModel.desc') }}</p>
                </div>
              </div>
            </div>
            <div class="group relative p-8 rounded-[2rem] bg-white dark:bg-slate-800/80 border border-slate-200 dark:border-white/5 hover:border-brand-secondary/30 transition-all duration-500 hover:shadow-2xl hover:shadow-brand-secondary/10 hover:-translate-y-2">
              <div class="absolute inset-0 bg-gradient-to-br from-brand-secondary/5 via-transparent to-transparent rounded-[2rem] opacity-0 group-hover:opacity-100 transition-opacity duration-500"></div>
              <div class="relative z-10 flex flex-col gap-6">
                <div class="size-16 rounded-2xl bg-gradient-to-br from-brand-secondary/10 to-brand-primary/10 flex items-center justify-center text-brand-secondary group-hover:scale-110 transition-transform duration-500 border border-brand-secondary/10">
                  <ShieldCheck class="how-it-works-icon" />
                </div>
                <div>
                  <h3 class="text-xl font-bold text-slate-900 dark:text-white mb-3 flex items-center gap-2">
                    {{ t('home.howItWorks.privacy.title') }}
                    <span class="material-symbols-outlined text-brand-secondary opacity-0 group-hover:opacity-100 transition-opacity text-sm">arrow_outward</span>
                  </h3>
                  <p class="text-slate-600 dark:text-slate-400 leading-relaxed text-sm">{{ t('home.howItWorks.privacy.desc') }}</p>
                </div>
              </div>
            </div>
            <div class="group relative p-8 rounded-[2rem] bg-white dark:bg-slate-800/80 border border-slate-200 dark:border-white/5 hover:border-brand-accent/30 transition-all duration-500 hover:shadow-2xl hover:shadow-brand-accent/10 hover:-translate-y-2">
              <div class="absolute inset-0 bg-gradient-to-br from-brand-accent/5 via-transparent to-transparent rounded-[2rem] opacity-0 group-hover:opacity-100 transition-opacity duration-500"></div>
              <div class="relative z-10 flex flex-col gap-6">
                <div class="size-16 rounded-2xl bg-gradient-to-br from-brand-accent/10 to-brand-primary/10 flex items-center justify-center text-brand-accent group-hover:scale-110 transition-transform duration-500 border border-brand-accent/10">
                  <HeartPulse class="how-it-works-icon" />
                </div>
                <div>
                  <h3 class="text-xl font-bold text-slate-900 dark:text-white mb-3 flex items-center gap-2">
                    {{ t('home.howItWorks.planning.title') }}
                    <span class="material-symbols-outlined text-brand-accent opacity-0 group-hover:opacity-100 transition-opacity text-sm">arrow_outward</span>
                  </h3>
                  <p class="text-slate-600 dark:text-slate-400 leading-relaxed text-sm">{{ t('home.howItWorks.planning.desc') }}</p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- Privacy Section -->
      <section id="privacy" class="w-full px-4 py-24 md:py-32 max-w-7xl mx-auto">
        <div class="glass-card rounded-[3rem] p-8 md:p-16 relative overflow-hidden ring-1 ring-white/10">
          <div class="absolute top-0 right-0 w-1/2 h-full bg-gradient-to-l from-slate-100 dark:from-slate-800/50 to-transparent -z-10"></div>
          <div class="absolute -bottom-24 -left-24 w-64 h-64 bg-brand-primary/20 rounded-full blur-[80px]"></div>
          <div class="flex flex-col lg:flex-row gap-16 items-center">
            <div class="flex-1 flex flex-col gap-10">
              <div class="space-y-6">
                <div class="inline-flex items-center gap-2 px-3 py-1 rounded-lg bg-green-500/10 text-green-600 dark:text-green-400 text-xs font-bold uppercase tracking-wider w-fit border border-green-500/20">
                  <span class="material-symbols-outlined text-sm">verified_user</span>
                  {{ t('home.privacy.badge') }}
                </div>
                <h2 class="text-3xl md:text-5xl font-black text-slate-900 dark:text-white leading-[1.1]">
                  {{ t('home.privacy.title') }}<br/>
                  <span class="text-brand-primary relative">{{ t('home.privacy.titleHighlight') }}<svg class="absolute w-full h-3 -bottom-1 left-0 text-brand-primary opacity-40" preserveAspectRatio="none" viewBox="0 0 100 10"><path d="M0 5 Q 50 10 100 5" fill="none" stroke="currentColor" stroke-width="2"></path></svg></span>
                </h2>
                <p class="text-slate-600 dark:text-slate-400 text-lg leading-relaxed">{{ t('home.privacy.subtitle') }}</p>
              </div>
              <div class="space-y-4">
                <div class="flex items-start gap-4 p-5 rounded-2xl bg-white/50 dark:bg-white/5 border border-slate-100 dark:border-white/5 hover:border-brand-primary/30 transition-colors cursor-default group">
                  <div class="mt-1 text-brand-primary bg-brand-primary/10 p-2.5 rounded-xl group-hover:scale-110 transition-transform">
                    <span class="material-symbols-outlined">encrypted</span>
                  </div>
                  <div>
                    <h4 class="text-lg font-bold text-slate-900 dark:text-white group-hover:text-brand-primary transition-colors">{{ t('home.privacy.encryption.title') }}</h4>
                    <p class="text-slate-500 dark:text-slate-400 text-sm mt-1">{{ t('home.privacy.encryption.desc') }}</p>
                  </div>
                </div>
                <div class="flex items-start gap-4 p-5 rounded-2xl bg-white/50 dark:bg-white/5 border border-slate-100 dark:border-white/5 hover:border-brand-primary/30 transition-colors cursor-default group">
                  <div class="mt-1 text-brand-primary bg-brand-primary/10 p-2.5 rounded-xl group-hover:scale-110 transition-transform">
                    <span class="material-symbols-outlined">gavel</span>
                  </div>
                  <div>
                    <h4 class="text-lg font-bold text-slate-900 dark:text-white group-hover:text-brand-primary transition-colors">{{ t('home.privacy.disclaimer.title') }}</h4>
                    <p class="text-slate-500 dark:text-slate-400 text-sm mt-1">{{ t('home.privacy.disclaimer.desc') }}</p>
                  </div>
                </div>
              </div>
            </div>
            <div class="flex-1 w-full max-w-lg">
              <div class="grid grid-cols-2 gap-4 auto-rows-fr">
                <div class="col-span-2 aspect-[2/1] rounded-3xl overflow-hidden relative shadow-2xl group border border-white/10">
                  <div class="absolute inset-0 bg-gradient-to-t from-black/90 via-black/20 to-transparent z-10 flex items-end p-8">
                    <div>
                      <div class="flex items-center gap-2 mb-2">
                        <span class="size-2 rounded-full bg-green-500 animate-pulse"></span>
                        <p class="text-white/70 text-xs font-mono uppercase tracking-widest">Live Monitoring</p>
                      </div>
                      <p class="text-white font-bold text-xl">{{ t('home.privacy.liveMonitoring') }}</p>
                    </div>
                  </div>
                  <div class="w-full h-full bg-cover bg-center transition-transform duration-700 group-hover:scale-110 grayscale group-hover:grayscale-0" style="background-image: url('https://images.unsplash.com/photo-1563986768609-322da13575f3?w=800&auto=format&fit=crop&q=60')"></div>
                </div>
                <div class="aspect-square rounded-3xl overflow-hidden relative shadow-xl group border border-white/10">
                  <div class="w-full h-full bg-cover bg-center transition-transform duration-700 group-hover:scale-110" style="background-image: url('https://images.unsplash.com/photo-1434494878577-86c23bcb06b9?w=400&auto=format&fit=crop&q=60')"></div>
                  <div class="absolute inset-0 bg-brand-primary/40 mix-blend-overlay group-hover:bg-transparent transition-colors"></div>
                </div>
                <div class="aspect-square rounded-3xl bg-slate-900 border border-slate-700/50 flex flex-col items-center justify-center text-center p-6 shadow-xl relative overflow-hidden group">
                  <div class="absolute inset-0 bg-gradient-brand opacity-0 group-hover:opacity-10 transition-opacity"></div>
                  <span class="material-symbols-outlined text-4xl text-green-400 mb-4 group-hover:scale-110 transition-transform">lock_reset</span>
                  <p class="text-white font-bold text-sm">{{ t('home.privacy.dataControl') }}</p>
                  <p class="text-slate-400 text-xs mt-1">{{ t('home.privacy.dataControlDesc') }}</p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- Capabilities Section -->
      <section id="capabilities" class="w-full px-4 py-24 max-w-7xl mx-auto">
        <div class="flex flex-col gap-12">
          <div class="text-center max-w-3xl mx-auto space-y-4">
            <h2 class="text-3xl md:text-5xl font-black text-slate-900 dark:text-white tracking-tight">
              {{ t('home.capabilities.title') }}<span class="text-gradient">{{ t('home.capabilities.titleHighlight') }}</span>
            </h2>
            <p class="text-slate-600 dark:text-slate-400 text-lg max-w-2xl mx-auto">{{ t('home.capabilities.subtitle') }}</p>
          </div>
          <div class="grid lg:grid-cols-3 gap-8 items-stretch">
            <div class="lg:col-span-2 grid sm:grid-cols-2 gap-6">
              <div class="group relative p-6 rounded-[2rem] bg-white dark:bg-slate-800/80 border border-slate-200 dark:border-white/5 hover:border-brand-primary/40 transition-all duration-500 hover:shadow-2xl hover:shadow-brand-primary/10">
                <div class="absolute inset-0 bg-gradient-to-br from-brand-primary/5 via-transparent to-transparent rounded-[2rem] opacity-0 group-hover:opacity-100 transition-opacity duration-500"></div>
                <div class="relative z-10 flex flex-col gap-5">
                  <div class="size-14 rounded-2xl bg-brand-primary/10 text-brand-primary flex items-center justify-center">
                    <span class="material-symbols-outlined capability-icon text-3xl">biotech</span>
                  </div>
                  <div>
                    <h3 class="text-lg font-bold text-slate-900 dark:text-white mb-2">{{ t('home.capabilities.cards.model.title') }}</h3>
                    <p class="text-sm text-slate-600 dark:text-slate-400 leading-relaxed">{{ t('home.capabilities.cards.model.desc') }}</p>
                  </div>
                </div>
              </div>
              <div class="group relative p-6 rounded-[2rem] bg-white dark:bg-slate-800/80 border border-slate-200 dark:border-white/5 hover:border-brand-secondary/40 transition-all duration-500 hover:shadow-2xl hover:shadow-brand-secondary/10">
                <div class="absolute inset-0 bg-gradient-to-br from-brand-secondary/5 via-transparent to-transparent rounded-[2rem] opacity-0 group-hover:opacity-100 transition-opacity duration-500"></div>
                <div class="relative z-10 flex flex-col gap-5">
                  <div class="size-14 rounded-2xl bg-brand-secondary/10 text-brand-secondary flex items-center justify-center">
                    <span class="material-symbols-outlined capability-icon text-3xl">swap_horiz</span>
                  </div>
                  <div>
                    <h3 class="text-lg font-bold text-slate-900 dark:text-white mb-2">{{ t('home.capabilities.cards.simulator.title') }}</h3>
                    <p class="text-sm text-slate-600 dark:text-slate-400 leading-relaxed">{{ t('home.capabilities.cards.simulator.desc') }}</p>
                  </div>
                </div>
              </div>
              <div class="group relative p-6 rounded-[2rem] bg-white dark:bg-slate-800/80 border border-slate-200 dark:border-white/5 hover:border-brand-accent/40 transition-all duration-500 hover:shadow-2xl hover:shadow-brand-accent/10">
                <div class="absolute inset-0 bg-gradient-to-br from-brand-accent/5 via-transparent to-transparent rounded-[2rem] opacity-0 group-hover:opacity-100 transition-opacity duration-500"></div>
                <div class="relative z-10 flex flex-col gap-5">
                    <div class="size-14 rounded-2xl bg-brand-primary/10 text-brand-primary flex items-center justify-center">
                      <span class="material-symbols-outlined capability-icon text-3xl">radar</span>
                  </div>
                  <div>
                    <h3 class="text-lg font-bold text-slate-900 dark:text-white mb-2">{{ t('home.capabilities.cards.radar.title') }}</h3>
                    <p class="text-sm text-slate-600 dark:text-slate-400 leading-relaxed">{{ t('home.capabilities.cards.radar.desc') }}</p>
                  </div>
                </div>
              </div>
              <div class="group relative p-6 rounded-[2rem] bg-white dark:bg-slate-800/80 border border-slate-200 dark:border-white/5 hover:border-brand-primary/40 transition-all duration-500 hover:shadow-2xl hover:shadow-brand-primary/10">
                <div class="absolute inset-0 bg-gradient-to-br from-brand-primary/5 via-transparent to-transparent rounded-[2rem] opacity-0 group-hover:opacity-100 transition-opacity duration-500"></div>
                <div class="relative z-10 flex flex-col gap-5">
                  <div class="size-14 rounded-2xl bg-brand-primary/10 text-brand-primary flex items-center justify-center">
                    <span class="material-symbols-outlined capability-icon text-3xl">checklist</span>
                  </div>
                  <div>
                    <h3 class="text-lg font-bold text-slate-900 dark:text-white mb-2">{{ t('home.capabilities.cards.plan.title') }}</h3>
                    <p class="text-sm text-slate-600 dark:text-slate-400 leading-relaxed">{{ t('home.capabilities.cards.plan.desc') }}</p>
                  </div>
                </div>
              </div>
            </div>
            <div class="glass-card p-6 rounded-[2rem] border border-white/10 flex flex-col justify-between">
              <div class="flex items-center gap-3">
                <div class="size-12 rounded-2xl bg-brand-primary/10 text-brand-primary flex items-center justify-center">
                  <span class="material-symbols-outlined symbol-filled">insights</span>
                </div>
                <div>
                  <p class="text-sm font-semibold text-slate-900 dark:text-white">{{ t('home.capabilities.metrics.title') }}</p>
                  <p class="text-xs text-slate-500 dark:text-slate-400">{{ t('home.capabilities.metrics.subtitle') }}</p>
                </div>
              </div>
              <div class="mt-6 space-y-4">
                <div>
                  <div class="flex items-center justify-between text-xs font-semibold text-slate-600 dark:text-slate-400">
                    <span>{{ t('home.capabilities.metrics.accuracy') }}</span>
                    <span>98.7%</span>
                  </div>
                  <div class="mt-2 h-2 rounded-full bg-slate-200 dark:bg-white/10 overflow-hidden">
                    <div class="h-full w-[95%] bg-gradient-to-r from-brand-primary to-brand-secondary rounded-full"></div>
                  </div>
                </div>
                <div>
                  <div class="flex items-center justify-between text-xs font-semibold text-slate-600 dark:text-slate-400">
                    <span>{{ t('home.capabilities.metrics.signals') }}</span>
                    <span>120+</span>
                  </div>
                  <div class="mt-2 h-2 rounded-full bg-slate-200 dark:bg-white/10 overflow-hidden">
                    <div class="h-full w-[80%] bg-gradient-to-r from-brand-secondary to-brand-accent rounded-full"></div>
                  </div>
                </div>
                <div>
                  <div class="flex items-center justify-between text-xs font-semibold text-slate-600 dark:text-slate-400">
                    <span>{{ t('home.capabilities.metrics.daily') }}</span>
                    <span>2.1k</span>
                  </div>
                  <div class="mt-2 h-2 rounded-full bg-slate-200 dark:bg-white/10 overflow-hidden">
                    <div class="h-full w-[72%] bg-gradient-to-r from-brand-accent to-brand-primary rounded-full"></div>
                  </div>
                </div>
                <div>
                  <div class="flex items-center justify-between text-xs font-semibold text-slate-600 dark:text-slate-400">
                    <span>{{ t('home.capabilities.metrics.refresh') }}</span>
                    <span>Weekly</span>
                  </div>
                  <div class="mt-2 h-2 rounded-full bg-slate-200 dark:bg-white/10 overflow-hidden">
                    <div class="h-full w-[60%] bg-gradient-to-r from-brand-primary to-brand-accent rounded-full"></div>
                  </div>
                </div>
              </div>
              <div class="mt-6 flex flex-wrap gap-2">
                <span class="px-3 py-1 rounded-full text-xs font-semibold bg-slate-100 dark:bg-white/10 text-slate-600 dark:text-slate-300">{{ t('home.sources.items.genetics') }}</span>
                <span class="px-3 py-1 rounded-full text-xs font-semibold bg-slate-100 dark:bg-white/10 text-slate-600 dark:text-slate-300">{{ t('home.sources.items.biomarkers') }}</span>
                <span class="px-3 py-1 rounded-full text-xs font-semibold bg-slate-100 dark:bg-white/10 text-slate-600 dark:text-slate-300">{{ t('home.sources.items.sleep') }}</span>
                <span class="px-3 py-1 rounded-full text-xs font-semibold bg-slate-100 dark:bg-white/10 text-slate-600 dark:text-slate-300">{{ t('home.sources.items.activity') }}</span>
                <span class="px-3 py-1 rounded-full text-xs font-semibold bg-slate-100 dark:bg-white/10 text-slate-600 dark:text-slate-300">{{ t('home.sources.items.nutrition') }}</span>
                <span class="px-3 py-1 rounded-full text-xs font-semibold bg-slate-100 dark:bg-white/10 text-slate-600 dark:text-slate-300">{{ t('home.sources.items.environment') }}</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- Signal Sources Section -->
      <section class="w-full px-4 pb-24">
        <div class="max-w-7xl mx-auto">
          <div class="rounded-[2.5rem] p-8 md:p-12 bg-white/70 dark:bg-slate-900/60 border border-slate-200 dark:border-white/5 shadow-xl shadow-brand-primary/5">
            <div class="flex flex-col lg:flex-row items-start lg:items-center justify-between gap-10">
              <div class="space-y-4 max-w-lg">
                <h3 class="text-2xl md:text-3xl font-black text-slate-900 dark:text-white">{{ t('home.sources.title') }}</h3>
                <p class="text-slate-600 dark:text-slate-400">{{ t('home.sources.subtitle') }}</p>
              </div>
              <div class="flex flex-wrap gap-3">
                <span class="px-4 py-2 rounded-full text-xs font-semibold bg-brand-primary/10 text-brand-primary">{{ t('home.sources.items.genetics') }}</span>
                <span class="px-4 py-2 rounded-full text-xs font-semibold bg-brand-secondary/10 text-brand-secondary">{{ t('home.sources.items.biomarkers') }}</span>
                <span class="px-4 py-2 rounded-full text-xs font-semibold bg-brand-primary/10 text-brand-primary">{{ t('home.sources.items.sleep') }}</span>
                <span class="px-4 py-2 rounded-full text-xs font-semibold bg-brand-primary/10 text-brand-primary">{{ t('home.sources.items.activity') }}</span>
                <span class="px-4 py-2 rounded-full text-xs font-semibold bg-brand-secondary/10 text-brand-secondary">{{ t('home.sources.items.nutrition') }}</span>
                <span class="px-4 py-2 rounded-full text-xs font-semibold bg-brand-secondary/10 text-brand-secondary">{{ t('home.sources.items.environment') }}</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- Science Section -->
      <section id="science" class="w-full px-4 py-24 max-w-7xl mx-auto">
        <div class="grid lg:grid-cols-2 gap-12 items-center">
          <div class="space-y-6">
            <h2 class="text-3xl md:text-5xl font-black text-slate-900 dark:text-white tracking-tight">
              {{ t('home.science.title') }}<span class="text-gradient">{{ t('home.science.titleHighlight') }}</span>
            </h2>
            <p class="text-slate-600 dark:text-slate-400 text-lg">{{ t('home.science.subtitle') }}</p>
            <div class="space-y-4">
              <div class="flex items-start gap-4">
                <div class="size-8 rounded-xl bg-brand-primary/10 text-brand-primary flex items-center justify-center font-bold text-sm">1</div>
                <p class="text-slate-600 dark:text-slate-400">{{ t('home.science.bullets.one') }}</p>
              </div>
              <div class="flex items-start gap-4">
                <div class="size-8 rounded-xl bg-brand-primary/10 text-brand-primary flex items-center justify-center font-bold text-sm">2</div>
                <p class="text-slate-600 dark:text-slate-400">{{ t('home.science.bullets.two') }}</p>
              </div>
              <div class="flex items-start gap-4">
                <div class="size-8 rounded-xl bg-brand-primary/10 text-brand-primary flex items-center justify-center font-bold text-sm">3</div>
                <p class="text-slate-600 dark:text-slate-400">{{ t('home.science.bullets.three') }}</p>
              </div>
            </div>
          </div>
          <div class="grid sm:grid-cols-2 gap-4">
            <div class="glass-card p-6 rounded-3xl border border-white/10">
              <p class="text-xs uppercase tracking-wider text-slate-500">{{ t('home.science.stats.population') }}</p>
              <p class="text-3xl font-black text-slate-900 dark:text-white mt-2">3.2M</p>
              <p class="text-xs text-slate-500 mt-1">{{ t('home.science.stats.populationDesc') }}</p>
            </div>
            <div class="glass-card p-6 rounded-3xl border border-white/10">
              <p class="text-xs uppercase tracking-wider text-slate-500">{{ t('home.science.stats.papers') }}</p>
              <p class="text-3xl font-black text-slate-900 dark:text-white mt-2">240+</p>
              <p class="text-xs text-slate-500 mt-1">{{ t('home.science.stats.papersDesc') }}</p>
            </div>
            <div class="glass-card p-6 rounded-3xl border border-white/10">
              <p class="text-xs uppercase tracking-wider text-slate-500">{{ t('home.science.stats.signals') }}</p>
              <p class="text-3xl font-black text-slate-900 dark:text-white mt-2">860B</p>
              <p class="text-xs text-slate-500 mt-1">{{ t('home.science.stats.signalsDesc') }}</p>
            </div>
            <div class="glass-card p-6 rounded-3xl border border-white/10">
              <p class="text-xs uppercase tracking-wider text-slate-500">{{ t('home.science.stats.validation') }}</p>
              <p class="text-3xl font-black text-slate-900 dark:text-white mt-2">99.1%</p>
              <p class="text-xs text-slate-500 mt-1">{{ t('home.science.stats.validationDesc') }}</p>
            </div>
          </div>
        </div>
      </section>

      <!-- Testimonials Section -->
      <section id="testimonials" class="w-full px-4 py-24">
        <div class="max-w-7xl mx-auto flex flex-col gap-12">
          <div class="text-center max-w-3xl mx-auto space-y-4">
            <h2 class="text-3xl md:text-5xl font-black text-slate-900 dark:text-white tracking-tight">
              {{ t('home.testimonials.title') }}<span class="text-gradient">{{ t('home.testimonials.titleHighlight') }}</span>
            </h2>
            <p class="text-slate-600 dark:text-slate-400 text-lg">{{ t('home.testimonials.subtitle') }}</p>
          </div>
          <div class="grid md:grid-cols-3 gap-6">
            <figure class="glass-card p-6 rounded-3xl border border-white/10 shadow-xl">
              <div class="flex items-center gap-1 text-brand-primary">
                <span class="material-symbols-outlined symbol-filled text-base">star</span>
                <span class="material-symbols-outlined symbol-filled text-base">star</span>
                <span class="material-symbols-outlined symbol-filled text-base">star</span>
                <span class="material-symbols-outlined symbol-filled text-base">star</span>
                <span class="material-symbols-outlined symbol-filled text-base">star</span>
              </div>
              <blockquote class="mt-4 text-slate-700 dark:text-slate-300 text-sm leading-relaxed">{{ t('home.testimonials.items.one.quote') }}</blockquote>
              <figcaption class="mt-6">
                <p class="font-bold text-slate-900 dark:text-white">{{ t('home.testimonials.items.one.name') }}</p>
                <p class="text-xs text-slate-500">{{ t('home.testimonials.items.one.role') }}</p>
              </figcaption>
            </figure>
            <figure class="glass-card p-6 rounded-3xl border border-white/10 shadow-xl">
              <div class="flex items-center gap-1 text-brand-secondary">
                <span class="material-symbols-outlined symbol-filled text-base">star</span>
                <span class="material-symbols-outlined symbol-filled text-base">star</span>
                <span class="material-symbols-outlined symbol-filled text-base">star</span>
                <span class="material-symbols-outlined symbol-filled text-base">star</span>
                <span class="material-symbols-outlined symbol-filled text-base">star</span>
              </div>
              <blockquote class="mt-4 text-slate-700 dark:text-slate-300 text-sm leading-relaxed">{{ t('home.testimonials.items.two.quote') }}</blockquote>
              <figcaption class="mt-6">
                <p class="font-bold text-slate-900 dark:text-white">{{ t('home.testimonials.items.two.name') }}</p>
                <p class="text-xs text-slate-500">{{ t('home.testimonials.items.two.role') }}</p>
              </figcaption>
            </figure>
            <figure class="glass-card p-6 rounded-3xl border border-white/10 shadow-xl">
              <div class="flex items-center gap-1 text-brand-secondary">
                <span class="material-symbols-outlined symbol-filled text-base">star</span>
                <span class="material-symbols-outlined symbol-filled text-base">star</span>
                <span class="material-symbols-outlined symbol-filled text-base">star</span>
                <span class="material-symbols-outlined symbol-filled text-base">star</span>
                <span class="material-symbols-outlined symbol-outline text-base">star</span>
              </div>
              <blockquote class="mt-4 text-slate-700 dark:text-slate-300 text-sm leading-relaxed">{{ t('home.testimonials.items.three.quote') }}</blockquote>
              <figcaption class="mt-6">
                <p class="font-bold text-slate-900 dark:text-white">{{ t('home.testimonials.items.three.name') }}</p>
                <p class="text-xs text-slate-500">{{ t('home.testimonials.items.three.role') }}</p>
              </figcaption>
            </figure>
          </div>
        </div>
      </section>

      <!-- FAQ Section -->
      <section id="faq" class="w-full px-4 py-24">
        <div class="max-w-5xl mx-auto flex flex-col gap-10">
          <div class="text-center space-y-4">
            <h2 class="text-3xl md:text-5xl font-black text-slate-900 dark:text-white tracking-tight">
              {{ t('home.faq.title') }}<span class="text-gradient">{{ t('home.faq.titleHighlight') }}</span>
            </h2>
            <p class="text-slate-600 dark:text-slate-400 text-lg">{{ t('home.faq.subtitle') }}</p>
          </div>
          <div class="space-y-4">
            <details class="group rounded-2xl border border-slate-200 dark:border-white/10 bg-white/80 dark:bg-slate-900/70 p-5">
              <summary class="cursor-pointer list-none flex items-center justify-between gap-6 text-slate-900 dark:text-white font-semibold">
                {{ t('home.faq.items.one.q') }}
                <span class="material-symbols-outlined text-slate-400">add</span>
              </summary>
              <p class="mt-3 text-sm text-slate-600 dark:text-slate-400">{{ t('home.faq.items.one.a') }}</p>
            </details>
            <details class="group rounded-2xl border border-slate-200 dark:border-white/10 bg-white/80 dark:bg-slate-900/70 p-5">
              <summary class="cursor-pointer list-none flex items-center justify-between gap-6 text-slate-900 dark:text-white font-semibold">
                {{ t('home.faq.items.two.q') }}
                <span class="material-symbols-outlined text-slate-400">add</span>
              </summary>
              <p class="mt-3 text-sm text-slate-600 dark:text-slate-400">{{ t('home.faq.items.two.a') }}</p>
            </details>
            <details class="group rounded-2xl border border-slate-200 dark:border-white/10 bg-white/80 dark:bg-slate-900/70 p-5">
              <summary class="cursor-pointer list-none flex items-center justify-between gap-6 text-slate-900 dark:text-white font-semibold">
                {{ t('home.faq.items.three.q') }}
                <span class="material-symbols-outlined text-slate-400">add</span>
              </summary>
              <p class="mt-3 text-sm text-slate-600 dark:text-slate-400">{{ t('home.faq.items.three.a') }}</p>
            </details>
            <details class="group rounded-2xl border border-slate-200 dark:border-white/10 bg-white/80 dark:bg-slate-900/70 p-5">
              <summary class="cursor-pointer list-none flex items-center justify-between gap-6 text-slate-900 dark:text-white font-semibold">
                {{ t('home.faq.items.four.q') }}
                <span class="material-symbols-outlined text-slate-400">add</span>
              </summary>
              <p class="mt-3 text-sm text-slate-600 dark:text-slate-400">{{ t('home.faq.items.four.a') }}</p>
            </details>
          </div>
        </div>
      </section>

      <!-- CTA Section -->
      <section class="w-full px-4 pb-28">
        <div class="max-w-6xl mx-auto">
          <div class="relative overflow-hidden rounded-[3rem] bg-gradient-to-br from-slate-900 via-slate-900 to-brand-primary/30 text-white p-10 md:p-16">
            <div class="absolute -top-24 -right-24 size-72 bg-brand-secondary/40 blur-[120px]"></div>
            <div class="absolute -bottom-28 -left-20 size-72 bg-brand-accent/40 blur-[120px]"></div>
            <div class="relative z-10 flex flex-col lg:flex-row items-start lg:items-center justify-between gap-10">
              <div class="max-w-2xl space-y-4">
                <h2 class="text-3xl md:text-5xl font-black">{{ t('home.cta.title') }}</h2>
                <p class="text-white/80 text-lg">{{ t('home.cta.subtitle') }}</p>
              </div>
              <div class="flex flex-col sm:flex-row gap-4 w-full sm:w-auto">
                <button @click="handleGetStarted" class="h-12 px-6 rounded-xl bg-white text-slate-900 font-bold hover:bg-white/90 transition-colors">{{ t('home.cta.primary') }}</button>
                <a href="#capabilities" class="h-12 px-6 rounded-xl border border-white/40 text-white font-bold flex items-center justify-center hover:bg-white/10 transition-colors">{{ ctaSecondaryText }}</a>
              </div>
            </div>
          </div>
        </div>
      </section>
    </main>

    <!-- Footer -->
    <footer class="border-t border-slate-200 dark:border-white/5 bg-white dark:bg-[#030712] pt-16 pb-12 relative z-10">
      <div class="max-w-7xl mx-auto px-4">
        <div class="flex flex-col md:flex-row justify-between items-center gap-8 mb-12">
          <div class="flex items-center gap-3">
            <div class="size-10 rounded-xl bg-slate-900 dark:bg-white flex items-center justify-center text-white dark:text-slate-900 shadow-lg">
              <span class="material-symbols-outlined text-2xl">vitals</span>
            </div>
            <div>
              <span class="text-xl font-bold text-slate-900 dark:text-white block">Life Horizon</span>
              <span class="text-xs text-slate-500">Intelligent Life Prediction</span>
            </div>
          </div>
          <div class="flex gap-10">
            <button type="button" @click="openProtocolModal('terms')" class="text-slate-500 hover:text-brand-primary dark:hover:text-white transition-colors text-sm font-medium">
              {{ t('nav.terms') }}
            </button>
            <button type="button" @click="openProtocolModal('privacy')" class="text-slate-500 hover:text-brand-primary dark:hover:text-white transition-colors text-sm font-medium">
              {{ t('nav.privacyPolicy') }}
            </button>
            <button type="button" @click="handleSupportClick" class="text-slate-500 hover:text-brand-primary dark:hover:text-white transition-colors text-sm font-medium">
              {{ t('nav.support') }}
            </button>
          </div>
        </div>
        <div class="border-t border-slate-100 dark:border-white/5 pt-8 flex flex-col md:flex-row justify-between items-center gap-4 text-xs text-slate-400">
          <p>{{ t('home.footer.copyright') }}</p>
          <p>{{ t('home.footer.disclaimer') }}</p>
        </div>
      </div>
    </footer>

    <Transition
      enter-active-class="transition duration-300 ease-out"
      enter-from-class="opacity-0 scale-95"
      enter-to-class="opacity-100 scale-100"
      leave-active-class="transition duration-200 ease-in"
      leave-from-class="opacity-100 scale-100"
      leave-to-class="opacity-0 scale-95"
    >
      <div v-if="showProtocolModal" class="fixed inset-0 z-[100] flex items-center justify-center p-4">
        <div class="absolute inset-0 bg-slate-900/60 backdrop-blur-sm" @click="showProtocolModal = false"></div>

        <div class="relative w-full max-w-2xl bg-white dark:bg-slate-800 rounded-2xl shadow-2xl flex flex-col max-h-[85vh] overflow-hidden border border-slate-200 dark:border-slate-700">
          <div class="flex items-center justify-between p-6 border-b border-slate-100 dark:border-slate-700">
            <h3 class="text-xl font-black text-slate-900 dark:text-white flex items-center gap-2">
              <span class="material-symbols-outlined text-primary">policy</span>
              {{ protocolTitle }}
            </h3>
            <button type="button" @click="showProtocolModal = false" class="p-2 text-slate-400 hover:text-slate-600 dark:hover:text-white transition-colors">
              <span class="material-symbols-outlined">close</span>
            </button>
          </div>

          <div class="p-6 overflow-y-auto protocol-content" v-html="protocolContent"></div>

          <div class="p-6 border-t border-slate-100 dark:border-slate-700 flex justify-end">
            <button
              type="button"
              @click="showProtocolModal = false"
              class="px-8 py-2.5 bg-primary text-white font-bold rounded-lg hover:bg-blue-600 transition-all shadow-lg shadow-primary/20"
            >
              {{ t('common.confirm') }}
            </button>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.animation-delay-2000 {
  animation-delay: 2s;
}
.animation-delay-4000 {
  animation-delay: 4s;
}

/* 闪动词语效果 */
.highlight-word {
  display: inline-block;
  animation: wordPulse 2.2s ease-in-out infinite, gradientShift 4s ease-in-out infinite, wordShake 0.8s ease-in-out infinite;
  background-size: 200% 200%;
  text-shadow: 0 0 6px rgba(168, 85, 247, 0.35), 0 0 14px rgba(236, 72, 153, 0.25);
  filter: drop-shadow(0 0 3px rgba(124, 58, 237, 0.25));
}

.symbol-filled {
  font-variation-settings: 'FILL' 1, 'wght' 600, 'GRAD' 0, 'opsz' 24;
}

.symbol-outline {
  font-variation-settings: 'FILL' 0, 'wght' 400, 'GRAD' 0, 'opsz' 24;
}

.how-it-works-icon {
  width: 2rem;
  height: 2rem;
  stroke-width: 2.2;
}

  .capability-icon {
    font-variation-settings: 'FILL' 1, 'wght' 700, 'GRAD' 0, 'opsz' 32;
  }

.protocol-content :deep(h3) {
  @apply text-lg font-bold text-slate-900 dark:text-white mt-4 mb-2;
}

.protocol-content :deep(p) {
  @apply text-slate-600 dark:text-slate-400 leading-relaxed mb-4 text-sm;
}

.protocol-content :deep(section) {
  @apply mb-6;
}

.protocol-content :deep(h4) {
  @apply text-base font-black text-slate-800 dark:text-slate-200 mb-2;
}


@keyframes wordPulse {
  0%, 100% {
    opacity: 1;
    transform: scale(1);
  }
  50% {
    opacity: 0.6;
    transform: scale(1.06);
  }
}

@keyframes gradientShift {
  0% {
    background-position: 0% 50%;
  }
  50% {
    background-position: 100% 50%;
  }
  100% {
    background-position: 0% 50%;
  }
}

@keyframes wordShake {
  0% {
    transform: translate(0, 0) rotate(0deg) scale(1);
  }
  20% {
    transform: translate(-2px, 1px) rotate(-1.5deg) scale(1.01);
  }
  40% {
    transform: translate(2px, -1px) rotate(1.5deg) scale(1.01);
  }
  60% {
    transform: translate(-1px, -2px) rotate(-1deg) scale(1.02);
  }
  80% {
    transform: translate(2px, 2px) rotate(1.5deg) scale(1.02);
  }
  100% {
    transform: translate(0, 0) rotate(0deg) scale(1);
  }
}
</style>
