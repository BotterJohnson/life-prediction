<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useUserStore } from '@/stores/user'
import { useThemeStore } from '@/stores/theme'

const router = useRouter()
const route = useRoute()
const { t } = useI18n()
const userStore = useUserStore()
const themeStore = useThemeStore()

const loading = ref(false)
const errorMsg = ref('')
const showPassword = ref(false)
const rememberMe = ref(false)

const form = reactive({
  username: '',
  password: ''
})

async function handleLogin() {
  if (!form.username || !form.password) {
    errorMsg.value = t('auth.fillRequired')
    return
  }
  
  loading.value = true
  errorMsg.value = ''
  
  try {
    await userStore.login({
      username: form.username,
      password: form.password
    })
    
    const redirect = route.query.redirect as string
    router.push(redirect || '/app/dashboard')
  } catch (error: any) {
    errorMsg.value = error.message || '登录失败'
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  themeStore.initTheme()
  
  // 处理社交登录回调：优先使用原生 URL 解析，确保在路由未准备好时也能捕获
  const urlParams = new URLSearchParams(window.location.search)
  const qs = typeof urlParams !== 'undefined' ? urlParams : new URLSearchParams(window.location.search)
  const token = qs.get('token')
  const socialError = qs.get('error')
  const redirect = qs.get('redirect')

  if (token) {
    try {
      loading.value = true // 显示加载状态
      await userStore.setSocialToken(token)
      // 给浏览器微小的缓冲时间，确保 LocalStorage 持久化存储完成（防止首屏加载 Token 还没同步）
      await userStore.setSocialToken(token)
      await new Promise(resolve => setTimeout(resolve, 300))
      // 使用 location.href 强制刷新页面，确保全局状态完整闭环
      window.location.href = redirect || '/app/dashboard'
    } catch (e) {
      console.error('社交登录自动跳转失败:', e)
      errorMsg.value = '社交登录失败，请尝试手动登录'
    } finally {
      loading.value = false
    }
    return
  }

  if (socialError) {
    errorMsg.value = decodeURIComponent(socialError)
  }
})
</script>

<template>
  <div class="min-h-screen flex">
    <!-- 左侧 - DNA 背景区域 (固定深蓝色，不随主题变化) -->
    <div class="hidden lg:flex lg:w-[45%] relative bg-[#2563eb] overflow-hidden">
      <!-- DNA 背景图 -->
      <div 
        class="absolute inset-0 bg-cover bg-center opacity-50"
        style="background-image: url('https://lh3.googleusercontent.com/aida-public/AB6AXuD1KEdhs_MBbsYJ_zGNIjnuDA6wLG7PGMvA500HZ24aJW06DA0TGQr0b9_27czeCdykfFkrvq5qFuNgHVyADYA_XqeMD5HWgLAI6N_0RxtmSYILfoDq1ClsZwOr3ImkffGKhCqCwaTdDHqHutQ5YadcGPMlKoBTdG2K3_Px4ak5gMmbcTsgfduxbNPwxcosZCzuXAc0Wf03a4_HlLgspIJzBlm1x5C01xP4Gvuz2mcpMR4i6kucO8XA7OsqVp838cXh8x4KrdyD-sQ')"
      ></div>
      
      <!-- 内容 -->
      <div class="relative z-10 flex flex-col justify-between p-10 w-full h-full">
        <!-- Logo -->
        <div class="flex items-center gap-3">
          <div class="w-10 h-10 rounded-xl bg-white/20 backdrop-blur-sm flex items-center justify-center">
            <span class="material-symbols-outlined text-white text-xl">show_chart</span>
          </div>
          <span class="text-white text-lg font-semibold">Life Expectancy System</span>
        </div>
        
        <!-- 中间文字 -->
        <div class="text-white">
          <h1 class="text-3xl font-bold mb-2">{{ t('auth.login.leftTitle1') }}</h1>
          <h2 class="text-3xl font-bold mb-6">{{ t('auth.login.leftTitle2') }}</h2>
          <p class="text-white/70 text-sm leading-relaxed max-w-sm">
            {{ t('auth.login.leftDesc') }}
          </p>
        </div>
        
        <!-- 底部链接 -->
        <div class="flex items-center gap-6 text-white/60 text-sm">
          <a href="#" class="hover:text-white transition-colors">{{ t('nav.privacyPolicy') }}</a>
          <a href="#" class="hover:text-white transition-colors">{{ t('nav.terms') }}</a>
          <a href="#" class="hover:text-white transition-colors">{{ t('nav.support') }}</a>
        </div>
      </div>
    </div>
    
    <!-- 右侧 - 登录表单 -->
    <div class="w-full lg:w-[55%] flex items-center justify-center p-8 bg-white dark:bg-background-dark">
      <div class="w-full max-w-md">
        <!-- 移动端 Logo -->
        <div class="lg:hidden flex items-center justify-center gap-3 mb-8">
          <div class="w-10 h-10 rounded-xl bg-[#2563eb] flex items-center justify-center">
            <span class="material-symbols-outlined text-white text-xl">show_chart</span>
          </div>
          <span class="text-xl font-semibold text-slate-900 dark:text-white">Life Expectancy System</span>
        </div>
        
        <!-- 标题 -->
        <div class="mb-8">
          <h2 class="text-3xl font-bold text-slate-900 dark:text-white mb-2">
            {{ t('auth.loginTitle') }}
          </h2>
          <p class="text-slate-500 dark:text-slate-400">{{ t('auth.login.subtitle') }}</p>
        </div>
        
        <!-- 错误提示 -->
        <div v-if="errorMsg" class="mb-6 p-4 bg-red-50 dark:bg-red-500/10 border border-red-200 dark:border-red-500/20 rounded-xl text-red-600 dark:text-red-400 text-sm flex items-center gap-2">
          <span class="material-symbols-outlined text-lg">error</span>
          {{ errorMsg }}
        </div>
        
        <form @submit.prevent="handleLogin" class="space-y-5">
          <!-- 账号/邮箱 -->
          <div>
            <label class="block text-sm font-medium text-slate-700 dark:text-slate-300 mb-2">{{ t('auth.login.accountLabel') }}</label>
            <div class="relative">
              <span class="absolute left-4 top-1/2 -translate-y-1/2 text-slate-400">
                <span class="material-symbols-outlined text-xl">mail</span>
              </span>
              <input 
                v-model="form.username" 
                :placeholder="t('auth.login.accountPlaceholder')"
                class="w-full h-12 pl-12 pr-4 rounded-xl bg-slate-50 dark:bg-white/5 border border-slate-200 dark:border-white/10 text-slate-900 dark:text-white placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-[#2563eb]/50 focus:border-[#2563eb] transition-all"
              />
            </div>
          </div>
          
          <!-- 密码 -->
          <div>
            <label class="block text-sm font-medium text-slate-700 dark:text-slate-300 mb-2">{{ t('auth.password') }}</label>
            <div class="relative">
              <span class="absolute left-4 top-1/2 -translate-y-1/2 text-slate-400">
                <span class="material-symbols-outlined text-xl">lock</span>
              </span>
              <input 
                v-model="form.password" 
                :type="showPassword ? 'text' : 'password'" 
                :placeholder="t('auth.inputPassword')"
                class="w-full h-12 pl-12 pr-12 rounded-xl bg-slate-50 dark:bg-white/5 border border-slate-200 dark:border-white/10 text-slate-900 dark:text-white placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-[#2563eb]/50 focus:border-[#2563eb] transition-all"
              />
              <button 
                type="button"
                @click="showPassword = !showPassword"
                class="absolute right-4 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600 dark:hover:text-slate-300 transition-colors"
              >
                <span class="material-symbols-outlined text-xl">{{ showPassword ? 'visibility' : 'visibility_off' }}</span>
              </button>
            </div>
          </div>
          
          <!-- 记住我 & 忘记密码 -->
          <div class="flex items-center justify-between">
            <label class="flex items-center gap-2 cursor-pointer">
              <input 
                v-model="rememberMe"
                type="checkbox" 
                class="w-4 h-4 text-[#2563eb] rounded border-slate-300 dark:border-slate-600 bg-white dark:bg-white/5 focus:ring-[#2563eb]" 
              />
              <span class="text-sm text-slate-600 dark:text-slate-400">{{ t('auth.rememberMe') }}</span>
            </label>
            <a href="#" class="text-sm text-[#2563eb] hover:text-[#1d4ed8] transition-colors font-medium">{{ t('auth.forgotPassword') }}</a>
          </div>
          
          <!-- 登录按钮 -->
          <button 
            type="submit" 
            :disabled="loading"
            class="w-full h-12 bg-[#2563eb] hover:bg-[#1d4ed8] text-white font-semibold rounded-xl transition-all flex items-center justify-center gap-2 disabled:opacity-50 disabled:cursor-not-allowed"
          >
            <span v-if="loading" class="material-symbols-outlined animate-spin text-lg">progress_activity</span>
            {{ loading ? t('common.loading') : t('auth.login.submitBtn') }}
          </button>
        </form>
        
        <!-- 分隔线 -->
        <div class="flex items-center gap-4 my-6">
          <div class="flex-1 h-px bg-slate-200 dark:bg-white/10"></div>
          <span class="text-sm text-slate-400">{{ t('auth.login.or') }}</span>
          <div class="flex-1 h-px bg-slate-200 dark:bg-white/10"></div>
        </div>
        
        <!-- 第三方登录 -->
        <div class="grid grid-cols-2 gap-4 mb-8">
          <a 
            href="http://localhost:10000/auth/social/render/google"
            target="_self"
            rel="noopener noreferrer"
            class="flex w-full items-center justify-center gap-2 h-12 rounded-xl border border-slate-200 dark:border-white/10 bg-white dark:bg-white/5 text-sm font-medium text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-white/10 transition-all no-underline"
          >
            <svg class="h-5 w-5" viewBox="0 0 24 24">
              <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"/>
              <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"/>
              <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z"/>
              <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"/>
            </svg>
            {{ t('auth.login.googleLogin') }}
          </a>
          <a 
            href="http://localhost:10000/auth/social/render/github"
            target="_self"
            rel="noopener noreferrer"
            class="flex w-full items-center justify-center gap-2 h-12 rounded-xl border border-slate-200 dark:border-white/10 bg-white dark:bg-white/5 text-sm font-medium text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-white/10 transition-all no-underline"
          >
            <svg class="h-5 w-5 fill-current" viewBox="0 0 24 24">
              <path d="M12 .297c-6.63 0-12 5.373-12 12 0 5.303 3.438 9.8 8.205 11.385.6.113.82-.258.82-.577 0-.285-.01-1.04-.015-2.04-3.338.724-4.042-1.61-4.042-1.61C4.422 18.07 3.633 17.7 3.633 17.7c-1.087-.744.084-.729.084-.729 1.205.084 1.838 1.236 1.838 1.236 1.07 1.835 2.809 1.305 3.495.998.108-.776.417-1.305.76-1.605-2.665-.3-5.466-1.332-5.466-5.93 0-1.31.465-2.38 1.235-3.22-.135-.303-.54-1.523.105-3.176 0 0 1.005-.322 3.3 1.23.96-.267 1.98-.399 3-.405 1.02.006 2.04.138 3 .405 2.28-1.552 3.285-1.23 3.285-1.23.645 1.653.24 2.873.12 3.176.765.84 1.23 1.91 1.23 3.22 0 4.61-2.805 5.625-5.475 5.92.42.36.81 1.096.81 2.22 0 1.606-.015 2.896-.015 3.286 0 .315.21.69.825.57C20.565 22.092 24 17.592 24 12.297c0-6.627-5.373-12-12-12"/>
            </svg>
            {{ t('auth.login.githubLogin') }}
          </a>
        </div>
        
        <!-- 注册提示 -->
        <p class="text-center text-slate-600 dark:text-slate-400">
          {{ t('auth.noAccount') }}
          <router-link to="/register" class="text-[#2563eb] hover:text-[#1d4ed8] font-semibold transition-colors">
            {{ t('auth.registerNow') }}
          </router-link>
        </p>
        
        <!-- 安全提示 -->
        <div class="mt-8 flex items-center justify-center gap-2 text-sm text-slate-400">
          <span class="material-symbols-outlined text-green-500 text-lg">verified_user</span>
          <span>{{ t('auth.login.securityTip') }}</span>
        </div>
      </div>
    </div>
  </div>
</template>
