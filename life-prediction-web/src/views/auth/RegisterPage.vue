<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useUserStore } from '@/stores/user'
import { useThemeStore } from '@/stores/theme'

const router = useRouter()
const { t } = useI18n()
const userStore = useUserStore()
const themeStore = useThemeStore()

const loading = ref(false)
const errorMsg = ref('')
const agreeTerms = ref(false)

// 协议弹窗状态
const showProtocolModal = ref(false)
const protocolTitle = ref('')
const protocolContent = ref('')

const openProtocolModal = (type: 'terms' | 'privacy') => {
  if (type === 'terms') {
    protocolTitle.value = t('nav.terms')
    protocolContent.value = t('auth.termsContent')
  } else {
    protocolTitle.value = t('nav.privacyPolicy')
    protocolContent.value = t('auth.privacyContent')
  }
  showProtocolModal.value = true
}

const form = reactive({
  username: '',
  email: '',
  password: '',
  confirmPassword: ''
})

async function handleRegister() {
  if (!form.username || !form.email || !form.password) {
    errorMsg.value = t('auth.fillRequired')
    return
  }
  if (form.password !== form.confirmPassword) {
    errorMsg.value = t('auth.passwordNotMatch')
    return
  }
  if (form.password.length < 8) {
    errorMsg.value = t('auth.passwordMinLength')
    return
  }
  if (!agreeTerms.value) {
    errorMsg.value = t('auth.register.agreeRequired')
    return
  }
  
  loading.value = true
  errorMsg.value = ''
  
  try {
    await userStore.register({
      username: form.username,
      password: form.password,
      phone: '',
      email: form.email
    })
    router.push('/login')
  } catch (error: any) {
    errorMsg.value = error.message || '注册失败'
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  themeStore.initTheme()
})
</script>

<template>
  <div class="min-h-screen flex flex-col bg-[#f6f7f8] dark:bg-[#101922]">
    <!-- 顶部导航栏 -->
    <header class="sticky top-0 z-50 w-full border-b border-slate-200 dark:border-slate-800 bg-white/80 dark:bg-slate-900/80 backdrop-blur-md">
      <div class="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
        <router-link to="/" class="flex items-center gap-3">
          <div class="flex items-center justify-center size-8 rounded-lg bg-[#137fec]/10 text-[#137fec]">
            <span class="material-symbols-outlined text-2xl">health_and_safety</span>
          </div>
          <h1 class="text-lg font-bold tracking-tight text-slate-900 dark:text-white">{{ t('auth.register.systemName') }}</h1>
        </router-link>
        <nav class="hidden md:flex items-center gap-8">
          <router-link to="/" class="text-sm font-medium text-slate-600 hover:text-[#137fec] dark:text-slate-300 dark:hover:text-[#137fec] transition-colors">{{ t('nav.home') }}</router-link>
          <a href="#" class="text-sm font-medium text-slate-600 hover:text-[#137fec] dark:text-slate-300 dark:hover:text-[#137fec] transition-colors">{{ t('auth.register.aboutSystem') }}</a>
          <a href="#" class="text-sm font-medium text-slate-600 hover:text-[#137fec] dark:text-slate-300 dark:hover:text-[#137fec] transition-colors">{{ t('auth.register.helpCenter') }}</a>
        </nav>
        <div class="flex items-center gap-4">
          <span class="hidden sm:block text-sm text-slate-500 dark:text-slate-400">{{ t('auth.hasAccount') }}</span>
          <router-link to="/login" class="inline-flex h-9 items-center justify-center rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 px-4 text-sm font-bold text-slate-900 dark:text-white transition-colors hover:bg-slate-50 dark:hover:bg-slate-700">
            {{ t('nav.login') }}
          </router-link>
        </div>
      </div>
    </header>

    <!-- 主内容区域 -->
    <main class="flex flex-1 flex-col items-center justify-center p-2 sm:p-4 md:p-6 overflow-auto">
      <div class="relative w-full max-w-6xl overflow-hidden rounded-2xl bg-white dark:bg-slate-900 shadow-xl ring-1 ring-slate-900/5 dark:ring-white/10 lg:grid lg:grid-cols-2 max-h-[calc(100vh-100px)] lg:max-h-none">
        
        <!-- 左侧 - 深色背景 + DNA 图片 -->
        <div class="relative hidden lg:flex flex-col justify-between bg-slate-900 p-6 xl:p-10 text-white">
          <!-- 背景图片 -->
          <div class="absolute inset-0 z-0">
            <img 
              src="https://lh3.googleusercontent.com/aida-public/AB6AXuD1KEdhs_MBbsYJ_zGNIjnuDA6wLG7PGMvA500HZ24aJW06DA0TGQr0b9_27czeCdykfFkrvq5qFuNgHVyADYA_XqeMD5HWgLAI6N_0RxtmSYILfoDq1ClsZwOr3ImkffGKhCqCwaTdDHqHutQ5YadcGPMlKoBTdG2K3_Px4ak5gMmbcTsgfduxbNPwxcosZCzuXAc0Wf03a4_HlLgspIJzBlm1x5C01xP4Gvuz2mcpMR4i6kucO8XA7OsqVp838cXh8x4KrdyD-sQ"
              alt="DNA background"
              class="h-full w-full object-cover opacity-40 mix-blend-overlay"
            />
            <div class="absolute inset-0 bg-gradient-to-t from-[#137fec]/90 to-slate-900/60 mix-blend-multiply"></div>
          </div>
          
          <!-- 顶部 Badge -->
          <div class="relative z-10">
            <div class="inline-flex items-center rounded-full border border-white/20 bg-white/10 px-3 py-1 text-sm font-medium backdrop-blur-md">
              <span class="mr-2 flex h-2 w-2 relative">
                <span class="animate-ping absolute inline-flex h-full w-full rounded-full bg-green-400 opacity-75"></span>
                <span class="relative inline-flex rounded-full h-2 w-2 bg-green-500"></span>
              </span>
              {{ t('auth.register.aiBadge') }}
            </div>
          </div>
          
          <!-- 底部内容 -->
          <div class="relative z-10 max-w-md">
            <h2 class="mb-4 text-4xl font-bold leading-tight">{{ t('auth.register.leftTitle') }}</h2>
            <p class="text-lg text-slate-200 leading-relaxed">{{ t('auth.register.leftDesc') }}</p>
            
            <!-- 用户统计 -->
            <div class="mt-8 flex gap-4">
              <div class="flex -space-x-3">
                <div class="size-10 rounded-full border-2 border-slate-900 bg-slate-200 bg-cover" style="background-image: url('https://lh3.googleusercontent.com/aida-public/AB6AXuB99XN6c5uWfbt7Eyo4zalujFX6Fv_Cd8n_Qo4BIZY4wHbjhB2gAgTbMFDbScy6NDdfvHtlE7yEncmN7yfPbN-5d2LZaUo6sxyexUAekSGgjB3mC2cT15omk-fpkEgboHeYT_UBUZI_Yf6p3jh0OzUZTiW-xxZb32mAFW6xOBslpYeSFAehU987o85xUe5KYmkVemrYK47Vc82rz0l55QRMgDTx9CFCQz-A7iFa1quRc01AlwSr4CuU144GR_lsBZX7F2cRxmAEkgY')"></div>
                <div class="size-10 rounded-full border-2 border-slate-900 bg-slate-300 bg-cover" style="background-image: url('https://lh3.googleusercontent.com/aida-public/AB6AXuBUzZsB38brodKmA6DxHmJz1mLxMNEhVY1MxpwAL5TDyMtCCyaSr-TCZ9SSKoMhW9nNUs0ZkTZjqRCBYARRsYnsr_nlLghDr67-DlxCHj0hyZXxfCBS7ELvKY-Dky4QmYkYnW79EiM6CTmS93LNegYdElcqFFBsI2_RQX9ND6VlsKYN99k3FSnzmbe6Gl3CgQHPC0h73WfuQyM6O7JDR3Fta0CqDYZAGgBgV-rT6su9oaBVayyF4Repq_teU9a2gfJWnJUm1PiNYrE')"></div>
                <div class="size-10 rounded-full border-2 border-slate-900 bg-slate-400 bg-cover" style="background-image: url('https://lh3.googleusercontent.com/aida-public/AB6AXuDIZ1h2YVZe1_sVxMLDcfqlBkdV83Jbj9M0pRa3iN37o8i6ta0s0drbHsETFg54-A0DEYyPqU50nrdY1uVEPtclR-EOCZ0hN6_XaPoAxd4bdEodxoJKcMh9t3AofTkGXfaIc-7sX2qAkXqBLWC7GIdcDS1HCG_gXgpbYYimywECkyYH5nRyl-INwulkBbSwF8f5kOtvsH00C0VyTPwjUJ8A9IOLuM78o2R5zea1ro9uLsIrwVrJ4R0IzstIVTBj2rSTTzkkCeNXKVs')"></div>
                <div class="flex size-10 items-center justify-center rounded-full border-2 border-slate-900 bg-[#137fec] text-xs font-bold text-white">+2k</div>
              </div>
              <div class="flex flex-col justify-center">
                <span class="text-sm font-bold">{{ t('auth.register.userCount') }}</span>
                <span class="text-xs text-slate-300">{{ t('auth.register.userCountDesc') }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧 - 注册表单 -->
        <div class="flex flex-col justify-center p-4 sm:p-6 lg:p-8 xl:p-12 bg-white dark:bg-slate-900 overflow-y-auto max-h-[calc(100vh-100px)] lg:max-h-none">
          <div class="mx-auto w-full max-w-md">
            <!-- 标题 -->
            <div class="mb-4 sm:mb-6">
              <h2 class="text-2xl sm:text-3xl font-black tracking-tight text-slate-900 dark:text-white mb-1 sm:mb-2">{{ t('auth.registerTitle') }}</h2>
              <p class="text-sm text-slate-500 dark:text-slate-400">{{ t('auth.register.formSubtitle') }}</p>
            </div>
            
            <!-- 错误提示 -->
            <div v-if="errorMsg" class="mb-4 p-3 bg-red-50 dark:bg-red-500/10 border border-red-200 dark:border-red-500/20 rounded-lg text-red-600 dark:text-red-400 text-sm flex items-center gap-2">
              <span class="material-symbols-outlined text-lg">error</span>
              {{ errorMsg }}
            </div>
            
            <form @submit.prevent="handleRegister" class="space-y-3 sm:space-y-4">
              <!-- 用户名 -->
              <div class="space-y-1">
                <label class="block text-sm font-medium text-slate-700 dark:text-slate-300">{{ t('auth.username') }}</label>
                <div class="relative">
                  <div class="pointer-events-none absolute inset-y-0 left-0 flex items-center pl-3 text-slate-400">
                    <span class="material-symbols-outlined text-[20px]">person</span>
                  </div>
                  <input 
                    v-model="form.username"
                    type="text"
                    :placeholder="t('auth.register.usernamePlaceholder')"
                    class="block w-full rounded-lg border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 pl-10 pr-4 py-2.5 text-sm text-slate-900 dark:text-white placeholder-slate-400 focus:border-[#137fec] focus:ring-1 focus:ring-[#137fec] transition-all shadow-sm"
                  />
                </div>
              </div>
              
              <!-- 电子邮箱 -->
              <div class="space-y-1">
                <label class="block text-sm font-medium text-slate-700 dark:text-slate-300">{{ t('auth.register.emailLabel') }}</label>
                <div class="relative">
                  <div class="pointer-events-none absolute inset-y-0 left-0 flex items-center pl-3 text-slate-400">
                    <span class="material-symbols-outlined text-[20px]">mail</span>
                  </div>
                  <input 
                    v-model="form.email"
                    type="email"
                    placeholder="example@email.com"
                    class="block w-full rounded-lg border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 pl-10 pr-4 py-2.5 text-sm text-slate-900 dark:text-white placeholder-slate-400 focus:border-[#137fec] focus:ring-1 focus:ring-[#137fec] transition-all shadow-sm"
                  />
                </div>
              </div>
              
              <!-- 密码行 -->
              <div class="grid grid-cols-1 gap-3 sm:gap-4 sm:grid-cols-2">
                <div class="space-y-1">
                  <label class="block text-sm font-medium text-slate-700 dark:text-slate-300">{{ t('auth.register.setPassword') }}</label>
                  <div class="relative">
                    <div class="pointer-events-none absolute inset-y-0 left-0 flex items-center pl-3 text-slate-400">
                      <span class="material-symbols-outlined text-[20px]">lock</span>
                    </div>
                    <input 
                      v-model="form.password"
                      type="password"
                      :placeholder="t('auth.register.passwordPlaceholder')"
                      class="block w-full rounded-lg border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 pl-10 pr-4 py-2.5 text-sm text-slate-900 dark:text-white placeholder-slate-400 focus:border-[#137fec] focus:ring-1 focus:ring-[#137fec] transition-all shadow-sm"
                    />
                  </div>
                </div>
                <div class="space-y-1">
                  <label class="block text-sm font-medium text-slate-700 dark:text-slate-300">{{ t('auth.confirmPassword') }}</label>
                  <div class="relative">
                    <div class="pointer-events-none absolute inset-y-0 left-0 flex items-center pl-3 text-slate-400">
                      <span class="material-symbols-outlined text-[20px]">lock_reset</span>
                    </div>
                    <input 
                      v-model="form.confirmPassword"
                      type="password"
                      :placeholder="t('auth.register.confirmPlaceholder')"
                      class="block w-full rounded-lg border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 pl-10 pr-4 py-2.5 text-sm text-slate-900 dark:text-white placeholder-slate-400 focus:border-[#137fec] focus:ring-1 focus:ring-[#137fec] transition-all shadow-sm"
                    />
                  </div>
                </div>
              </div>

              <!-- 同意协议 -->
              <div class="flex items-start pt-1">
                <div class="flex h-5 items-center">
                  <input 
                    id="agree-checkbox"
                    v-model="agreeTerms"
                    type="checkbox"
                    class="h-4 w-4 rounded border-slate-300 text-[#137fec] focus:ring-[#137fec] dark:border-slate-600 dark:bg-slate-700 cursor-pointer"
                  />
                </div>
                <div class="ml-3 text-sm">
                  <label for="agree-checkbox" class="font-medium text-slate-600 dark:text-slate-300 cursor-pointer select-none">
                    {{ t('auth.register.agreeText') }}
                    <button type="button" @click="openProtocolModal('terms')" class="font-bold text-[#137fec] hover:text-blue-600 underline decoration-transparent hover:decoration-current transition-all">{{ t('nav.terms') }}</button>
                    {{ t('auth.register.and') }}
                    <button type="button" @click="openProtocolModal('privacy')" class="font-bold text-[#137fec] hover:text-blue-600 underline decoration-transparent hover:decoration-current transition-all">{{ t('nav.privacyPolicy') }}</button>
                  </label>
                </div>
              </div>
              
              <!-- 注册按钮 -->
              <div class="pt-1">
                <button 
                  type="submit"
                  :disabled="loading"
                  class="group relative flex w-full justify-center rounded-lg bg-[#137fec] px-4 py-2.5 sm:py-3 text-sm font-bold text-white shadow-lg shadow-[#137fec]/30 hover:bg-blue-600 hover:shadow-[#137fec]/40 focus:outline-none focus:ring-2 focus:ring-[#137fec] focus:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50 transition-all duration-200"
                >
                  <span class="absolute inset-y-0 left-0 flex items-center pl-3">
                    <span v-if="loading" class="material-symbols-outlined text-white/60 animate-spin">progress_activity</span>
                    <span v-else class="material-symbols-outlined text-white/60 group-hover:text-white transition-colors">arrow_forward</span>
                  </span>
                  {{ loading ? t('common.loading') : t('auth.register.submitBtn') }}
                </button>
              </div>
            </form>
            
            <!-- 分隔线 -->
            <div class="mt-4 sm:mt-6">
              <div class="relative">
                <div class="absolute inset-0 flex items-center">
                  <div class="w-full border-t border-slate-200 dark:border-slate-700"></div>
                </div>
                <div class="relative flex justify-center text-sm">
                  <span class="bg-white dark:bg-slate-900 px-2 text-slate-500 dark:text-slate-400">{{ t('auth.register.otherMethods') }}</span>
                </div>
              </div>
              
              <!-- 第三方注册 -->
              <div class="mt-4 grid grid-cols-2 gap-3">
                <a 
                  href="http://localhost:10000/auth/social/render/google"
                  @click.stop
                  class="flex w-full items-center justify-center gap-2 rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 px-4 py-2 text-sm font-medium text-slate-700 dark:text-slate-200 shadow-sm hover:bg-slate-50 dark:hover:bg-slate-700 transition-colors no-underline"
                >
                  <svg class="h-5 w-5" viewBox="0 0 24 24">
                    <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"/>
                    <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"/>
                    <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z"/>
                    <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"/>
                  </svg>
                  {{ t('auth.register.googleRegister') }}
                </a>
                <a 
                  href="http://localhost:10000/auth/social/render/github"
                  @click.stop
                  class="flex w-full items-center justify-center gap-2 rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 px-4 py-2 text-sm font-medium text-slate-700 dark:text-slate-200 shadow-sm hover:bg-slate-50 dark:hover:bg-slate-700 transition-colors no-underline"
                >
                  <svg class="h-5 w-5 fill-current" viewBox="0 0 24 24">
                    <path d="M12 .297c-6.63 0-12 5.373-12 12 0 5.303 3.438 9.8 8.205 11.385.6.113.82-.258.82-.577 0-.285-.01-1.04-.015-2.04-3.338.724-4.042-1.61-4.042-1.61C4.422 18.07 3.633 17.7 3.633 17.7c-1.087-.744.084-.729.084-.729 1.205.084 1.838 1.236 1.838 1.236 1.07 1.835 2.809 1.305 3.495.998.108-.776.417-1.305.76-1.605-2.665-.3-5.466-1.332-5.466-5.93 0-1.31.465-2.38 1.235-3.22-.135-.303-.54-1.523.105-3.176 0 0 1.005-.322 3.3 1.23.96-.267 1.98-.399 3-.405 1.02.006 2.04.138 3 .405 2.28-1.552 3.285-1.23 3.285-1.23.645 1.653.24 2.873.12 3.176.765.84 1.23 1.91 1.23 3.22 0 4.61-2.805 5.625-5.475 5.92.42.36.81 1.096.81 2.22 0 1.606-.015 2.896-.015 3.286 0 .315.21.69.825.57C20.565 22.092 24 17.592 24 12.297c0-6.627-5.373-12-12-12"/>
                  </svg>
                  {{ t('auth.register.githubRegister') }}
                </a>
              </div>
            </div>
          </div>
        </div>
      </div>
      
      <!-- 底部版权 -->
      <div class="mt-4 sm:mt-6 text-center text-xs text-slate-400 dark:text-slate-500">
        <p>© 2026 {{ t('auth.register.systemName') }}. All rights reserved.</p>
      </div>
    </main>
  </div>

  <!-- 协议说明弹窗 -->
  <Transition
    enter-active-class="transition duration-300 ease-out"
    enter-from-class="opacity-0 scale-95"
    enter-to-class="opacity-100 scale-100"
    leave-active-class="transition duration-200 ease-in"
    leave-from-class="opacity-100 scale-100"
    leave-to-class="opacity-0 scale-95"
  >
    <div v-if="showProtocolModal" class="fixed inset-0 z-[100] flex items-center justify-center p-4">
      <!-- 背景遮罩 -->
      <div class="absolute inset-0 bg-slate-900/60 backdrop-blur-sm" @click="showProtocolModal = false"></div>
      
      <!-- 弹窗主体 -->
      <div class="relative w-full max-w-2xl bg-white dark:bg-slate-800 rounded-2xl shadow-2xl flex flex-col max-h-[85vh] overflow-hidden border border-slate-200 dark:border-slate-700">
        <!-- 头部 -->
        <div class="flex items-center justify-between p-6 border-b border-slate-100 dark:border-slate-700">
          <h3 class="text-xl font-black text-slate-900 dark:text-white flex items-center gap-2">
            <span class="material-symbols-outlined text-primary">policy</span>
            {{ protocolTitle }}
          </h3>
          <button @click="showProtocolModal = false" class="p-2 text-slate-400 hover:text-slate-600 dark:hover:text-white transition-colors">
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>
        
        <!-- 内容区 -->
        <div class="p-6 overflow-y-auto protocol-content" v-html="protocolContent">
        </div>
        
        <!-- 底部 -->
        <div class="p-6 border-t border-slate-100 dark:border-slate-700 flex justify-end">
          <button 
            @click="showProtocolModal = false"
            class="px-8 py-2.5 bg-primary text-white font-bold rounded-lg hover:bg-blue-600 transition-all shadow-lg shadow-primary/20"
          >
            {{ t('common.confirm') }}
          </button>
        </div>
      </div>
    </div>
  </Transition>
</template>

<style scoped>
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
</style>
