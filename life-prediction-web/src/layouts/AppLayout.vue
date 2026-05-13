<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useUserStore } from '@/stores/user'
import { useThemeStore } from '@/stores/theme'
import { useMenuStore } from '@/stores/menu'
import type { MenuTreeItem } from '@/api/auth'

const router = useRouter()
const route = useRoute()
const { t, locale } = useI18n()
const userStore = useUserStore()
const themeStore = useThemeStore()
const menuStore = useMenuStore()

const showUserMenu = ref(false)
const isRefreshing = ref(false)
const openDropdown = ref<string | null>(null)
const isCollapsed = ref(localStorage.getItem('sidebarCollapsed') === 'true')

function toggleSidebar() {
  isCollapsed.value = !isCollapsed.value
  localStorage.setItem('sidebarCollapsed', String(isCollapsed.value))
}

const visualizationIcon = 'show_chart'
const visualizationPattern = /visual|chart|compare|analysis|stats/i
const questionnaireMenuPath = '/app/system/questionnaire'

type NavChild = {
  path: string
  label: string
  icon: string
}

type NavItem = {
  path: string
  label: string
  icon: string
  children: NavChild[]
}

function menuTokens(menu?: MenuTreeItem) {
  if (!menu) return ''
  return [menu.path, menu.menuCode, menu.menuName, menu.translateEn]
    .filter(Boolean)
    .join(' ')
    .toLowerCase()
}

function resolveMenuIcon(menu: MenuTreeItem, fallback: string, parent?: MenuTreeItem) {
  const icon = (menu.icon || '').trim()
  if (icon) return icon
  const parentTokens = menuTokens(parent)
  if (parentTokens.includes('country-data')) {
    const tokens = menuTokens(menu)
    if (visualizationPattern.test(tokens)) return visualizationIcon
  }
  return fallback
}

function ensureQuestionnaireChild(items: NavItem[]): NavItem[] {
  const questionnaireLabel = locale.value === 'zh-CN' ? '题目管理' : 'Questionnaire'

  return items.map(item => {
    if (item.path !== '/app/system') return item
    if (item.children.some(child => child.path === questionnaireMenuPath)) return item

    return {
      ...item,
      children: [
        ...item.children,
        {
          path: questionnaireMenuPath,
          label: questionnaireLabel,
          icon: 'quiz'
        }
      ]
    }
  })
}

const currentLocale = computed({
  get: () => locale.value,
  set: (val) => {
    locale.value = val
    localStorage.setItem('locale', val)
  }
})

// 动态菜单项
const topNavItems = computed(() => {
  const isEn = locale.value !== 'zh-CN'
  if (menuStore.menuTree.length > 0) {
    const mappedItems: NavItem[] = menuStore.menuTree.map(menu => ({
      path: menu.path,
      label: isEn && menu.translateEn ? menu.translateEn : menu.menuName,
      icon: resolveMenuIcon(menu, 'menu'),
      children: menu.children?.map(child => ({
        path: child.path,
        label: isEn && child.translateEn ? child.translateEn : child.menuName,
        icon: resolveMenuIcon(child, 'chevron_right', menu)
      })) || []
    }))
    return ensureQuestionnaireChild(mappedItems)
  }
  // 默认菜单（菜单未加载时）
  return ensureQuestionnaireChild([
    { path: '/app/dashboard', label: t('nav.dashboard'), icon: 'dashboard', children: [] },
    { path: '/app/personal-health', label: t('appNav.healthHistory'), icon: 'favorite', children: [] },
    { path: '/app/ai-chat', label: t('appNav.personalizedAdvice'), icon: 'lightbulb', children: [] },
    { path: '/app/settings', label: t('nav.settings'), icon: 'settings', children: [] }
  ])
})

const currentPath = computed(() => route.path)

const isFixedPaneRoute = computed(() => {
  return route.path === '/app/system/role'
    || route.path === '/app/system/menu'
    || route.path === '/app/ai-chat'
})

function isActive(path: string) {
  return currentPath.value === path || currentPath.value.startsWith(path + '/')
}

function handleLogout() {
  userStore.logout()
  menuStore.clearMenu()
  router.push('/login')
  showUserMenu.value = false
}

function refreshData() {
  isRefreshing.value = true
  menuStore.fetchUserMenu().finally(() => {
    isRefreshing.value = false
  })
}

function navigateTo(path: string) {
  router.push(path)
  showUserMenu.value = false
  openDropdown.value = null
}

function toggleDropdown(menuPath: string) {
  const menuItem = topNavItems.value.find(item => item.path === menuPath)
  // 如果有子菜单，展开/收起；如果没有子菜单，则跳转
  if (menuItem && menuItem.children && menuItem.children.length > 0) {
    if (isCollapsed.value) {
      toggleSidebar()
    }
    openDropdown.value = openDropdown.value === menuPath ? null : menuPath
  } else {
    navigateTo(menuPath)
  }
}

function toggleLocale() {
  currentLocale.value = currentLocale.value === 'zh-CN' ? 'en-US' : 'zh-CN'
  showUserMenu.value = false
}

function toggleTheme() {
  themeStore.toggleTheme()
  showUserMenu.value = false
}

// 初始化加载菜单
onMounted(() => {
  if (userStore.isLoggedIn) {
    menuStore.fetchUserMenu()
  }
})
</script>

<template>
  <div class="relative flex h-full w-full flex-row bg-slate-50 dark:bg-slate-950 font-display text-text-main dark:text-slate-100 overflow-hidden antialiased">
    
    <!-- Sidebar Navigation (Desktop) -->
    <aside 
      class="hidden md:flex h-full flex-shrink-0 flex-col bg-white dark:bg-slate-900 border-r border-slate-200 dark:border-slate-800 transition-all duration-300 z-50 overflow-hidden"
      :class="isCollapsed ? 'w-16' : 'w-52'"
    >
      <!-- Logo Section -->
      <div class="border-b border-slate-100 p-3 dark:border-slate-800/50">
        <div class="flex items-center" :class="isCollapsed ? 'justify-center' : 'justify-between'">
          <div class="flex items-center gap-3">
            <div class="size-10 flex items-center justify-center rounded-xl bg-primary text-white shadow-lg shadow-primary/20 shrink-0">
              <span class="material-symbols-outlined text-2xl">vital_signs</span>
            </div>
            <div v-show="!isCollapsed" class="flex flex-col transition-all duration-300">
              <h2 class="text-text-main dark:text-white text-lg font-bold leading-tight tracking-tight whitespace-nowrap">
                LifePredict
              </h2>
              <span class="text-[10px] text-text-sub dark:text-slate-500 font-bold tracking-widest uppercase">{{ t('appNav.brandSuffix') }}</span>
            </div>
          </div>
          
          <!-- Collapse Toggle Button -->
          <button 
            @click="toggleSidebar"
            class="flex items-center justify-center size-8 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 text-slate-400 hover:text-primary transition-all duration-300"
            :class="isCollapsed ? 'mt-4' : ''"
          >
            <span class="material-symbols-outlined text-xl transition-transform duration-300" :class="{ 'rotate-180': isCollapsed }">
              {{ isCollapsed ? 'menu_open' : 'menu_open' }}
              <!-- Using 'menu_open' for both but flipping it is cleaner -->
            </span>
          </button>
        </div>
      </div>

      <!-- Navigation Items -->
      <nav class="custom-scrollbar flex-1 space-y-2 overflow-y-auto px-2.5 py-5">
        <template v-for="item in topNavItems" :key="item.path">
          <!-- 有子菜单的项 -->
          <div v-if="item.children && item.children.length > 0" class="space-y-1">
            <button
              @click="toggleDropdown(item.path)"
              class="w-full flex items-center rounded-xl transition-all duration-200 group relative"
              :class="[
                isActive(item.path) || (item.children && item.children.some(child => isActive(child.path)))
                  ? 'bg-primary/10 text-primary' 
                  : 'text-text-sub dark:text-slate-400 hover:bg-slate-50 dark:hover:bg-slate-800 hover:text-text-main dark:hover:text-white',
                isCollapsed ? 'justify-center px-0 py-3' : 'justify-between px-3.5 py-2.5'
              ]"
              :title="isCollapsed ? item.label : ''"
            >
              <div class="flex items-center" :class="isCollapsed ? '' : 'gap-3'">
                <span class="material-symbols-outlined text-[24px]">{{ item.icon }}</span>
                <span v-show="!isCollapsed" class="text-sm font-semibold tracking-wide whitespace-nowrap">{{ item.label }}</span>
              </div>
              <span 
                v-show="!isCollapsed"
                class="material-symbols-outlined text-lg transition-transform duration-300" 
                :class="{ 'rotate-180': openDropdown === item.path }"
              >expand_more</span>
              
              <!-- Indicator when collapsed and active -->
              <div v-if="isCollapsed && (isActive(item.path) || (item.children && item.children.some(child => isActive(child.path))))" class="absolute left-0 w-1 h-6 bg-primary rounded-r-full"></div>
            </button>
            
            <!-- 子菜单 (Only when not collapsed) -->
            <div v-if="!isCollapsed && openDropdown === item.path" class="animate-slide-down space-y-1 py-1 pl-11 pr-3">
              <button
                v-for="child in item.children"
                :key="child.path"
                @click="navigateTo(child.path)"
                class="w-full text-left px-3 py-2 text-sm rounded-lg transition-colors flex items-center gap-2"
                :class="isActive(child.path) 
                  ? 'text-primary font-bold' 
                  : 'text-text-sub dark:text-slate-500 hover:text-primary'"
              >
                <div class="w-1.5 h-1.5 rounded-full" :class="isActive(child.path) ? 'bg-primary' : 'bg-slate-300 dark:bg-slate-700'"></div>
                {{ child.label }}
              </button>
            </div>
          </div>

          <!-- 无子菜单的项 -->
          <router-link
            v-else
            :to="item.path"
            class="flex items-center rounded-xl transition-all duration-200 group relative"
            :class="[
              isActive(item.path) 
                ? 'bg-primary text-white shadow-md shadow-primary/20' 
                : 'text-text-sub dark:text-slate-400 hover:bg-slate-50 dark:hover:bg-slate-800 hover:text-text-main dark:hover:text-white',
              isCollapsed ? 'justify-center px-0 py-3' : 'gap-3 px-3.5 py-2.5'
            ]"
            :title="isCollapsed ? item.label : ''"
          >
            <span class="material-symbols-outlined text-[24px]">{{ item.icon }}</span>
            <span v-show="!isCollapsed" class="text-sm font-semibold tracking-wide whitespace-nowrap">{{ item.label }}</span>
            
            <!-- Indicator when collapsed and active -->
            <div v-if="isCollapsed && isActive(item.path)" class="absolute left-0 w-1 h-6 bg-white rounded-r-full"></div>
          </router-link>
        </template>
      </nav>

      <!-- Bottom Actions -->
      <div class="space-y-3 border-t border-slate-100 p-2.5 dark:border-slate-800/50">
        <div class="rounded-2xl border border-slate-100 bg-slate-50/80 p-1.5 dark:border-slate-800 dark:bg-slate-800/40">
          <button 
            @click="toggleTheme" 
            class="group flex w-full items-center justify-center rounded-xl px-3 py-3 transition-colors hover:bg-white dark:hover:bg-slate-800"
            :class="isCollapsed ? 'flex-col gap-1.5' : 'gap-3'"
          >
            <span class="material-symbols-outlined text-slate-500 transition-colors group-hover:text-primary">{{ themeStore.isDark ? 'light_mode' : 'dark_mode' }}</span>
            <span v-show="!isCollapsed" class="text-[10px] font-bold uppercase text-slate-500">{{ themeStore.isDark ? t('theme.light') : t('theme.dark') }}</span>
          </button>
          <div class="mx-2 h-px bg-slate-200 dark:bg-slate-700"></div>
          <button 
            @click="toggleLocale" 
            class="group flex w-full items-center justify-center rounded-xl px-3 py-3 transition-colors hover:bg-white dark:hover:bg-slate-800"
            :class="isCollapsed ? 'flex-col gap-1.5' : 'gap-3'"
          >
            <span class="material-symbols-outlined text-slate-500 transition-colors group-hover:text-primary">translate</span>
            <span v-show="!isCollapsed" class="text-[10px] mt-1 font-bold text-slate-500 uppercase">{{ currentLocale === 'zh-CN' ? 'EN' : '中文' }}</span>
          </button>
        </div>

        <!-- User Profile Card -->
        <div class="relative group/user w-full">
          <div 
            @click="showUserMenu = !showUserMenu"
            class="flex items-center rounded-2xl bg-slate-50 dark:bg-slate-800/50 border border-transparent hover:border-primary/20 hover:bg-white dark:hover:bg-slate-800 cursor-pointer transition-all duration-300"
            :class="isCollapsed ? 'justify-center p-2' : 'p-3 gap-3'"
          >
            <div class="size-10 rounded-full bg-gradient-to-tr from-primary to-blue-400 flex items-center justify-center text-white font-bold text-lg shadow-sm shrink-0">
              {{ userStore.nickname?.charAt(0) || 'U' }}
            </div>
            <div v-show="!isCollapsed" class="flex-1 min-w-0 transition-opacity">
              <div class="text-sm font-bold truncate text-text-main dark:text-white">{{ userStore.nickname || 'User' }}</div>
              <div class="text-[10px] font-bold text-slate-400 uppercase tracking-widest truncate">{{ userStore.roles?.[0] || 'Member' }}</div>
            </div>
          </div>

          <!-- User Dropdown Menu -->
          <div 
            v-if="showUserMenu"
            class="absolute bottom-full left-0 w-full mb-2 bg-white dark:bg-slate-800 rounded-2xl shadow-xl border border-slate-100 dark:border-slate-800 py-2 z-50 animate-fade-in overflow-hidden"
          >
            <button 
              @click="navigateTo('/app/settings')"
              class="w-full px-4 py-3 text-left text-sm text-text-main dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-700 flex items-center gap-3"
            >
              <span class="material-symbols-outlined text-lg">manage_accounts</span>
              <span v-show="!isCollapsed">{{ t('nav.settings') }}</span>
            </button>
            <button 
              @click="refreshData"
              class="w-full px-4 py-3 text-left text-sm text-text-main dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-700 flex items-center justify-between"
              :disabled="isRefreshing"
            >
              <div class="flex items-center gap-3">
                <span class="material-symbols-outlined text-lg" :class="{ 'animate-spin': isRefreshing }">sync</span>
                <span v-show="!isCollapsed">{{ t('appNav.refreshData') }}</span>
              </div>
            </button>
            <div class="mx-2 my-1 border-t border-slate-100 dark:border-slate-800"></div>
            <button 
              @click="handleLogout"
              class="w-full px-4 py-3 text-left text-sm text-red-500 hover:bg-red-50 dark:hover:bg-red-900/20 flex items-center gap-3"
            >
              <span class="material-symbols-outlined text-lg">logout</span>
              <span v-show="!isCollapsed">{{ t('nav.logout') }}</span>
            </button>
          </div>
        </div>
      </div>
    </aside>

    <!-- Main Content Area -->
    <div class="flex-1 flex flex-col min-w-0 overflow-hidden relative">
      <!-- Mobile Top Bar (Only visible on mobile) -->
      <header class="md:hidden flex items-center justify-between px-6 py-4 bg-white dark:bg-slate-900 border-b border-slate-100 dark:border-slate-800 z-40">
        <div class="flex items-center gap-2">
          <span class="material-symbols-outlined text-primary font-bold">vital_signs</span>
          <h1 class="text-sm font-black tracking-tight dark:text-white uppercase">LifePredict</h1>
        </div>
        <div 
          @click="showUserMenu = !showUserMenu"
          class="size-8 rounded-full bg-primary flex items-center justify-center text-white text-xs font-bold"
        >
          {{ userStore.nickname?.charAt(0) || 'U' }}
        </div>
      </header>

      <!-- Main Scrollable Area -->
      <main class="relative flex-1 min-h-0 overflow-y-auto custom-scrollbar">
        <div
          class="flex w-full flex-col px-4 md:px-8 lg:px-10 xl:px-12"
          :class="isFixedPaneRoute ? 'h-full min-h-0 py-4 md:py-6' : 'min-h-full pb-24 md:pb-12'"
        >
          <router-view v-slot="{ Component, route }">
            <transition name="page" mode="out-in">
              <div
                :key="route.fullPath"
                class="flex flex-col"
                :class="isFixedPaneRoute ? 'h-full min-h-0 overflow-hidden' : 'min-h-full'"
              >
                <component :is="Component" />
              </div>
            </transition>
          </router-view>
        </div>
      </main>
      
      <!-- Mobile Bottom Navigation -->
      <nav class="md:hidden fixed bottom-6 left-1/2 -translate-x-1/2 w-[90%] h-16 bg-white/80 dark:bg-slate-900/80 backdrop-blur-xl rounded-2xl border border-white/20 dark:border-slate-800/50 shadow-2xl z-50 px-6">
        <div class="h-full flex items-center justify-between gap-2">
          <router-link
            v-for="item in topNavItems.slice(0, 4)"
            :key="item.path"
            :to="item.path"
            class="flex flex-col items-center justify-center flex-1 transition-all duration-300"
            :class="isActive(item.path) ? 'text-primary scale-110' : 'text-slate-400'"
          >
            <span class="material-symbols-outlined text-[24px]">
              {{ item.icon }}
            </span>
          </router-link>
        </div>
      </nav>
    </div>

    <!-- Click outside to close menu -->
    <div 
      v-if="showUserMenu || openDropdown" 
      class="fixed inset-0 z-40 bg-transparent" 
      @click="showUserMenu = false; openDropdown = null"
    ></div>
  </div>
</template>

<style scoped>
.page-enter-active,
.page-leave-active {
  transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}
.page-enter-from {
  opacity: 0;
  transform: scale(0.98);
}
.page-leave-to {
  opacity: 0;
  transform: scale(1.02);
}

.custom-scrollbar::-webkit-scrollbar {
  width: 5px;
}
.custom-scrollbar::-webkit-scrollbar-track {
  background: transparent;
}
.custom-scrollbar::-webkit-scrollbar-thumb {
  background: rgba(148, 163, 184, 0.2);
  border-radius: 10px;
}
.dark .custom-scrollbar::-webkit-scrollbar-thumb {
  background: rgba(71, 85, 105, 0.4);
}

@keyframes slide-down {
  from { opacity: 0; transform: translateY(-10px); }
  to { opacity: 1; transform: translateY(0); }
}
.animate-slide-down {
  animation: slide-down 0.3s ease-out forwards;
}

@keyframes fade-in {
  from { opacity: 0; transform: translateY(5px); }
  to { opacity: 1; transform: translateY(0); }
}
.animate-fade-in {
  animation: fade-in 0.2s ease-out forwards;
}
</style>
