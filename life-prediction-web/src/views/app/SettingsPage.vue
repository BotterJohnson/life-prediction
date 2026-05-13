<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { authApi } from '@/api/auth'
import { useThemeStore, type ThemeMode } from '@/stores/theme'
import { useUserStore } from '@/stores/user'

type SectionId =
  | 'profile-panel'
  | 'appearance-panel'
  | 'notification-panel'
  | 'security-panel'

const { t, locale } = useI18n()
const userStore = useUserStore()
const themeStore = useThemeStore()

const currentLocale = computed({
  get: () => locale.value,
  set: (value: string) => {
    locale.value = value
    localStorage.setItem('locale', value)
  }
})

const settings = ref({
  notifications: true,
  emailAlerts: false
})

const showEditProfile = ref(false)
const showChangePassword = ref(false)
const activeSection = ref<SectionId>('profile-panel')
const editForm = ref({
  nickname: '',
  realName: '',
  email: '',
  phone: '',
  gender: 0,
  birthday: '',
  avatar: '',
  remark: ''
})
const saving = ref(false)
const errorMessage = ref('')
const successMessage = ref('')

const pwdForm = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })
const pwdSaving = ref(false)
const pwdError = ref('')
let sectionObserver: IntersectionObserver | null = null

const sectionLinks: Array<{
  id: SectionId
  icon: string
  title: string
  description: string
}> = [
  {
    id: 'profile-panel',
    icon: 'person',
    title: '账户资料',
    description: '查看昵称、角色和基础信息'
  },
  {
    id: 'appearance-panel',
    icon: 'palette',
    title: '外观偏好',
    description: '切换主题模式与系统语言'
  },
  {
    id: 'notification-panel',
    icon: 'notifications',
    title: '通知策略',
    description: '控制系统主动提醒的方式'
  },
  {
    id: 'security-panel',
    icon: 'shield_lock',
    title: '安全操作',
    description: '管理密码和手机绑定状态'
  }
]

function showSuccess(message: string) {
  successMessage.value = message
  window.setTimeout(() => {
    successMessage.value = ''
  }, 3000)
}

function showError(message: string) {
  errorMessage.value = message
  window.setTimeout(() => {
    errorMessage.value = ''
  }, 3000)
}

function formatBirthday(value?: string | null) {
  if (!value) {
    return ''
  }

  const normalizedValue = String(value).trim()
  const matchedDate = normalizedValue.match(/^(\d{4}-\d{2}-\d{2})/)

  if (matchedDate) {
    return matchedDate[1]
  }

  const date = new Date(normalizedValue)

  if (Number.isNaN(date.getTime())) {
    return normalizedValue
  }

  return date.toISOString().slice(0, 10)
}

function openEditProfile() {
  editForm.value = {
    nickname: userStore.nickname || '',
    realName: userStore.realName || '',
    email: userStore.email || '',
    phone: userStore.phone || '',
    gender: userStore.gender || 0,
    birthday: formatBirthday(userStore.birthday),
    avatar: userStore.avatar || '',
    remark: userStore.remark || ''
  }
  showEditProfile.value = true
}

function closeEditProfile() {
  showEditProfile.value = false
}

function openChangePassword() {
  pwdError.value = ''
  showChangePassword.value = true
}

function closeChangePassword() {
  showChangePassword.value = false
  pwdError.value = ''
  pwdForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' }
}

function scrollToSection(id: SectionId) {
  activeSection.value = id
  document.getElementById(id)?.scrollIntoView({
    behavior: 'smooth',
    block: 'start'
  })
}

function initSectionObserver() {
  sectionObserver?.disconnect()

  const sectionIds = sectionLinks.map((item) => item.id)
  const sections = sectionIds
    .map((id) => document.getElementById(id))
    .filter((element): element is HTMLElement => Boolean(element))

  if (!sections.length) {
    return
  }

  sectionObserver = new IntersectionObserver(
    (entries) => {
      const visibleEntries = entries
        .filter((entry) => entry.isIntersecting)
        .sort((left, right) => right.intersectionRatio - left.intersectionRatio)

      if (visibleEntries.length > 0) {
        activeSection.value = visibleEntries[0].target.id as SectionId
      }
    },
    {
      rootMargin: '-18% 0px -56% 0px',
      threshold: [0.2, 0.35, 0.6]
    }
  )

  sections.forEach((section) => sectionObserver?.observe(section))
}

function setThemeMode(mode: ThemeMode) {
  themeStore.setMode(mode)
}

function setLanguage(nextLocale: string) {
  currentLocale.value = nextLocale
}

async function saveProfile() {
  if (!editForm.value.nickname || editForm.value.nickname.trim() === '') {
    showError('昵称不能为空')
    return
  }

  try {
    saving.value = true
    errorMessage.value = ''
    const res = await authApi.updateProfile(editForm.value)
    if (res.code === 200) {
      userStore.updateUserInfo(editForm.value)
      showEditProfile.value = false
      showSuccess('保存成功')
    } else {
      showError(res.message || '保存失败')
    }
  } catch (error: any) {
    console.error('保存用户信息失败:', error)
    showError(error.message || '保存失败，请稍后重试')
  } finally {
    saving.value = false
  }
}

async function submitChangePassword() {
  pwdError.value = ''

  if (!pwdForm.value.oldPassword || !pwdForm.value.newPassword || !pwdForm.value.confirmPassword) {
    pwdError.value = '请填写所有密码字段'
    return
  }
  if (pwdForm.value.newPassword.length < 6) {
    pwdError.value = '新密码长度不能少于6位'
    return
  }
  if (pwdForm.value.newPassword !== pwdForm.value.confirmPassword) {
    pwdError.value = '两次输入的新密码不一致'
    return
  }

  try {
    pwdSaving.value = true
    const res = await authApi.changePassword(pwdForm.value.oldPassword, pwdForm.value.newPassword)
    if (res.code === 200) {
      closeChangePassword()
      showSuccess('密码修改成功')
    } else {
      pwdError.value = res.message || '修改失败'
    }
  } catch (error: any) {
    pwdError.value = error.message || '修改失败'
  } finally {
    pwdSaving.value = false
  }
}

const userRoles = computed(() => userStore.roles || [])

const profileName = computed(
  () => userStore.nickname || userStore.realName || userStore.username || '未命名用户'
)

const profileInitial = computed(() => profileName.value.charAt(0).toUpperCase())

const profileCompletion = computed(() => {
  const fields = [
    userStore.nickname,
    userStore.realName,
    userStore.email,
    userStore.phone,
    userStore.birthday,
    userStore.remark
  ]
  const filled = fields.filter((item) => String(item || '').trim().length > 0).length
  return Math.round((filled / fields.length) * 100)
})

const activeThemeLabel = computed(() => {
  switch (themeStore.mode) {
    case 'dark':
      return t('theme.dark')
    case 'system':
      return t('theme.system')
    default:
      return t('theme.light')
  }
})

const activeLanguageLabel = computed(() =>
  currentLocale.value === 'zh-CN' ? '简体中文' : 'English'
)

const notificationSummary = computed(() => {
  const enabledCount = [settings.value.notifications, settings.value.emailAlerts].filter(Boolean).length

  if (enabledCount === 0) {
    return '全部关闭'
  }
  if (enabledCount === 2) {
    return '全部开启'
  }
  return '已开启 1 项'
})

const themeOptions = computed<
  Array<{
    value: ThemeMode
    title: string
    description: string
    icon: string
    iconShell: string
    iconColor: string
  }>
>(() => [
  {
    value: 'light',
    title: t('theme.light'),
    description: t('settings.lightThemeDesc'),
    icon: 'light_mode',
    iconShell: 'from-amber-200 via-orange-100 to-rose-100',
    iconColor: 'text-amber-700'
  },
  {
    value: 'dark',
    title: t('theme.dark'),
    description: t('settings.darkThemeDesc'),
    icon: 'dark_mode',
    iconShell: 'from-slate-900 via-indigo-900 to-slate-700',
    iconColor: 'text-white'
  },
  {
    value: 'system',
    title: t('theme.system'),
    description: '自动匹配系统外观',
    icon: 'devices',
    iconShell: 'from-sky-100 via-white to-slate-100',
    iconColor: 'text-sky-700'
  }
])

const languageOptions = [
  {
    value: 'zh-CN',
    title: '简体中文',
    description: '用于默认界面与文案展示',
    badge: 'CN',
    badgeShell: 'from-orange-500 to-yellow-400'
  },
  {
    value: 'en-US',
    title: 'English',
    description: 'For menus, forms and system copy',
    badge: 'US',
    badgeShell: 'from-rose-500 to-indigo-500'
  }
]

const quickStats = computed(() => [
  {
    label: '资料完整度',
    value: `${profileCompletion.value}%`,
    helper: '补全基础信息后，系统更容易给出稳定建议'
  },
  {
    label: '当前主题',
    value: activeThemeLabel.value,
    helper: '支持浅色、深色与跟随系统三种外观'
  },
  {
    label: '通知状态',
    value: notificationSummary.value,
    helper: '根据你的提醒偏好控制消息触达频率'
  }
])

const profileFacts = computed(() => [
  {
    icon: 'badge',
    label: '显示名称',
    value: profileName.value
  },
  {
    icon: 'alternate_email',
    label: '账号标识',
    value: userStore.username || '未设置'
  },
  {
    icon: 'mail',
    label: '联系邮箱',
    value: userStore.email || '未设置'
  },
  {
    icon: 'phone_iphone',
    label: '联系电话',
    value: userStore.phone || '未设置'
  },
  {
    icon: 'cake',
    label: '生日',
    value: formatBirthday(userStore.birthday) || '未设置'
  },
  {
    icon: 'verified_user',
    label: '角色状态',
    value: userRoles.value.length ? `${userRoles.value.length} 个角色` : '未分配'
  }
])

const securityFacts = computed(() => [
  {
    label: '密码状态',
    value: '可随时更新',
    helper: '建议定期更新登录密码'
  },
  {
    label: '手机号',
    value: userStore.phone ? '已绑定' : '未绑定',
    helper: userStore.phone || '绑定手机号后可用于后续通知'
  },
  {
    label: '通知策略',
    value: notificationSummary.value,
    helper: '当前提醒偏好会影响系统触达频率'
  }
])

onMounted(() => {
  nextTick(() => {
    initSectionObserver()
  })
})

onBeforeUnmount(() => {
  sectionObserver?.disconnect()
})
</script>

<template>
  <div class="flex w-full min-w-0 flex-col gap-6 pb-10">
    <transition name="toast">
      <div
        v-if="successMessage"
        class="fixed right-4 top-4 z-[70] flex items-center gap-2 rounded-2xl bg-emerald-500 px-4 py-3 text-sm font-medium text-white shadow-2xl shadow-emerald-500/20"
      >
        <span class="material-symbols-outlined text-lg">check_circle</span>
        {{ successMessage }}
      </div>
    </transition>

    <transition name="toast">
      <div
        v-if="errorMessage"
        class="fixed right-4 top-4 z-[70] flex items-center gap-2 rounded-2xl bg-rose-500 px-4 py-3 text-sm font-medium text-white shadow-2xl shadow-rose-500/20"
      >
        <span class="material-symbols-outlined text-lg">error</span>
        {{ errorMessage }}
      </div>
    </transition>

    <section
      class="relative overflow-hidden rounded-[32px] border border-sky-100/80 bg-gradient-to-br from-sky-50 via-white to-indigo-50 px-6 py-7 shadow-[0_30px_80px_-48px_rgba(37,99,235,0.35)] dark:border-slate-700 dark:from-slate-900 dark:via-slate-900 dark:to-slate-800 sm:px-8"
    >
      <div class="absolute -left-20 top-8 h-56 w-56 rounded-full bg-sky-200/45 blur-3xl dark:bg-sky-500/10"></div>
      <div class="absolute bottom-0 right-0 h-52 w-52 rounded-full bg-indigo-200/40 blur-3xl dark:bg-indigo-500/10"></div>

      <div class="relative grid gap-6 xl:grid-cols-[minmax(0,1.45fr)_340px]">
        <div class="space-y-5">
          <div
            class="inline-flex items-center gap-2 rounded-full border border-white/80 bg-white/80 px-3 py-1 text-xs font-semibold text-sky-700 shadow-sm backdrop-blur dark:border-slate-700 dark:bg-slate-800/80 dark:text-sky-300"
          >
            <span class="material-symbols-outlined text-base">tune</span>
            Settings Workspace
          </div>

          <div class="space-y-2">
            <h1
              class="flex items-center gap-3 text-3xl font-black tracking-[-0.04em] text-text-main dark:text-white sm:text-4xl"
            >
              <span
                class="flex h-12 w-12 items-center justify-center rounded-2xl bg-white/85 text-primary shadow-lg shadow-sky-100/60 dark:bg-slate-800/80 dark:shadow-black/20"
              >
                <span class="material-symbols-outlined text-[28px]">settings</span>
              </span>
              {{ t('settings.title') }}
            </h1>
            <p class="max-w-2xl text-sm leading-7 text-text-sub dark:text-slate-400 sm:text-base">
              {{ t('settings.subtitle') }}
            </p>
          </div>

          <div class="grid gap-3 sm:grid-cols-3">
            <div
              v-for="item in quickStats"
              :key="item.label"
              class="rounded-3xl border border-white/80 bg-white/80 p-4 shadow-sm backdrop-blur dark:border-slate-700 dark:bg-slate-900/70"
            >
              <div class="text-xs font-semibold uppercase tracking-[0.22em] text-slate-400 dark:text-slate-500">
                {{ item.label }}
              </div>
              <div class="mt-2 text-lg font-bold text-text-main dark:text-white">
                {{ item.value }}
              </div>
              <p class="mt-2 text-xs leading-6 text-text-sub dark:text-slate-400">
                {{ item.helper }}
              </p>
            </div>
          </div>
        </div>

        <div
          class="rounded-[28px] border border-white/80 bg-white/80 p-5 shadow-lg shadow-slate-200/50 backdrop-blur dark:border-slate-700 dark:bg-slate-900/80 dark:shadow-black/20"
        >
          <div class="flex items-start justify-between gap-4">
            <div class="flex items-center gap-4">
              <div
                class="flex h-[72px] w-[72px] items-center justify-center rounded-[26px] bg-gradient-to-br from-primary via-sky-500 to-indigo-600 text-3xl font-black text-white shadow-lg shadow-primary/20"
              >
                {{ profileInitial }}
              </div>
              <div class="space-y-1">
                <p class="text-lg font-bold text-text-main dark:text-white">
                  {{ profileName }}
                </p>
                <p class="text-sm text-text-sub dark:text-slate-400">
                  @{{ userStore.username || 'lifepredict-user' }}
                </p>
                <div class="flex flex-wrap gap-2 pt-1">
                  <span
                    v-for="role in userRoles"
                    :key="role"
                    class="rounded-full bg-primary/10 px-2.5 py-1 text-xs font-semibold text-primary"
                  >
                    {{ role }}
                  </span>
                  <span
                    v-if="!userRoles.length"
                    class="rounded-full bg-slate-100 px-2.5 py-1 text-xs font-semibold text-slate-500 dark:bg-slate-800 dark:text-slate-300"
                  >
                    普通账号
                  </span>
                </div>
              </div>
            </div>

            <button
              @click="openEditProfile"
              class="inline-flex items-center gap-2 rounded-2xl border border-slate-200 bg-white px-3.5 py-2 text-sm font-semibold text-text-main transition-all hover:-translate-y-0.5 hover:border-primary hover:text-primary dark:border-slate-700 dark:bg-slate-800 dark:text-white"
            >
              <span class="material-symbols-outlined text-lg">edit_square</span>
              {{ t('settings.editProfile') }}
            </button>
          </div>

          <div class="mt-5 space-y-3">
            <div
              class="flex items-center justify-between rounded-2xl bg-slate-50/90 px-4 py-3 dark:bg-slate-800/70"
            >
              <div>
                <p class="text-xs font-semibold uppercase tracking-[0.18em] text-slate-400">
                  语言偏好
                </p>
                <p class="mt-1 text-sm font-semibold text-text-main dark:text-white">
                  {{ activeLanguageLabel }}
                </p>
              </div>
              <span
                class="rounded-full bg-sky-100 px-2.5 py-1 text-xs font-semibold text-sky-700 dark:bg-sky-500/10 dark:text-sky-300"
              >
                已生效
              </span>
            </div>

            <div
              class="flex items-center justify-between rounded-2xl bg-slate-50/90 px-4 py-3 dark:bg-slate-800/70"
            >
              <div>
                <p class="text-xs font-semibold uppercase tracking-[0.18em] text-slate-400">
                  当前主题
                </p>
                <p class="mt-1 text-sm font-semibold text-text-main dark:text-white">
                  {{ activeThemeLabel }}
                </p>
              </div>
              <span
                class="rounded-full bg-emerald-100 px-2.5 py-1 text-xs font-semibold text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300"
              >
                可即时切换
              </span>
            </div>

            <div
              class="rounded-[24px] border border-slate-200/80 bg-white/90 px-4 py-4 dark:border-slate-700 dark:bg-slate-900/70"
            >
              <p class="text-xs font-semibold uppercase tracking-[0.18em] text-slate-400">
                账户状态
              </p>
              <div class="mt-3 flex items-end justify-between gap-3">
                <div>
                  <p class="text-2xl font-black tracking-[-0.04em] text-text-main dark:text-white">
                    {{ profileCompletion }}%
                  </p>
                  <p class="mt-1 text-xs leading-6 text-text-sub dark:text-slate-400">
                    资料越完整，系统生成的画像越稳定。
                  </p>
                </div>
                <div class="h-2 w-28 overflow-hidden rounded-full bg-slate-100 dark:bg-slate-700">
                  <div
                    class="h-full rounded-full bg-gradient-to-r from-sky-500 to-primary"
                    :style="{ width: `${profileCompletion}%` }"
                  ></div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <div class="grid gap-6 xl:grid-cols-[260px_minmax(0,1fr)]">
      <aside class="space-y-4 xl:sticky xl:top-6 xl:self-start">
        <div
          class="rounded-[28px] border border-slate-200/80 bg-white/90 p-4 shadow-sm dark:border-slate-700 dark:bg-slate-800/90"
        >
          <div class="px-1">
            <p class="text-sm font-bold text-text-main dark:text-white">快捷导航</p>
            <p class="mt-1 text-xs leading-6 text-text-sub dark:text-slate-400">
              设置页已经按操作场景拆成四个面板，不需要再来回扫全页。
            </p>
          </div>

          <div class="mt-4 space-y-2">
            <button
              v-for="link in sectionLinks"
              :key="link.id"
              @click="scrollToSection(link.id)"
              class="group relative flex w-full items-start gap-3 overflow-hidden rounded-2xl px-3 py-3 text-left transition-all"
              :class="
                activeSection === link.id
                  ? 'bg-sky-50 shadow-sm ring-1 ring-sky-100 dark:bg-slate-700/60 dark:ring-slate-600'
                  : 'hover:bg-slate-50 hover:shadow-sm dark:hover:bg-slate-700/50'
              "
            >
              <span
                class="absolute inset-y-3 left-0 w-1 rounded-full bg-primary transition-opacity"
                :class="activeSection === link.id ? 'opacity-100' : 'opacity-0'"
              ></span>
              <span
                class="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl transition-colors"
                :class="
                  activeSection === link.id
                    ? 'bg-primary text-white'
                    : 'bg-slate-100 text-slate-600 dark:bg-slate-700 dark:text-slate-200'
                "
              >
                <span class="material-symbols-outlined text-[20px]">{{ link.icon }}</span>
              </span>
              <span class="min-w-0">
                <span class="flex items-center gap-2 text-sm font-semibold text-text-main dark:text-white">
                  {{ link.title }}
                  <span
                    v-if="activeSection === link.id"
                    class="rounded-full bg-primary/10 px-2 py-0.5 text-[10px] font-semibold text-primary"
                  >
                    当前
                  </span>
                </span>
                <span class="mt-1 block text-xs leading-5 text-text-sub dark:text-slate-400">
                  {{ link.description }}
                </span>
              </span>
            </button>
          </div>
        </div>

        <div
          class="rounded-[28px] border border-slate-200/80 bg-white/90 p-5 shadow-sm dark:border-slate-700 dark:bg-slate-800/90"
        >
          <div class="flex items-center gap-2">
            <span class="material-symbols-outlined text-primary">verified_user</span>
            <p class="text-sm font-bold text-text-main dark:text-white">账户状态</p>
          </div>

          <div class="mt-4 space-y-3">
            <div class="rounded-2xl bg-slate-50 px-4 py-3 dark:bg-slate-700/60">
              <p class="text-xs text-slate-400">登录账号</p>
              <p class="mt-1 text-sm font-semibold text-text-main dark:text-white">
                {{ userStore.username || '未设置' }}
              </p>
            </div>
            <div class="rounded-2xl bg-slate-50 px-4 py-3 dark:bg-slate-700/60">
              <p class="text-xs text-slate-400">手机号状态</p>
              <p class="mt-1 text-sm font-semibold text-text-main dark:text-white">
                {{ userStore.phone ? '已绑定' : '待补充' }}
              </p>
            </div>
            <div class="rounded-2xl bg-slate-50 px-4 py-3 dark:bg-slate-700/60">
              <p class="text-xs text-slate-400">通知模式</p>
              <p class="mt-1 text-sm font-semibold text-text-main dark:text-white">
                {{ notificationSummary }}
              </p>
            </div>
          </div>
        </div>
      </aside>

      <main class="space-y-6">
        <section
          id="profile-panel"
          class="rounded-[28px] border border-slate-200/80 bg-white/90 p-6 shadow-sm dark:border-slate-700 dark:bg-slate-800/90"
        >
          <div class="flex flex-wrap items-start justify-between gap-4">
            <div>
              <p class="text-xs font-semibold uppercase tracking-[0.24em] text-primary">Account</p>
              <h2 class="mt-2 text-2xl font-black tracking-[-0.04em] text-text-main dark:text-white">
                账户资料
              </h2>
              <p class="mt-2 max-w-2xl text-sm leading-7 text-text-sub dark:text-slate-400">
                把昵称、联系方式和个人简介收在一个面板里，既能快速浏览，也方便后续维护。
              </p>
            </div>

            <button
              @click="openEditProfile"
              class="inline-flex items-center gap-2 rounded-2xl bg-primary px-4 py-2.5 text-sm font-semibold text-white shadow-lg shadow-primary/20 transition-all hover:-translate-y-0.5 hover:bg-primary/90"
            >
              <span class="material-symbols-outlined text-lg">edit</span>
              {{ t('settings.editProfile') }}
            </button>
          </div>

          <div class="mt-6 grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            <div
              v-for="item in profileFacts"
              :key="item.label"
              class="rounded-3xl border border-slate-200/80 bg-slate-50/80 p-4 dark:border-slate-700 dark:bg-slate-900/60"
            >
              <div class="flex items-center gap-2">
                <span
                  class="flex h-9 w-9 items-center justify-center rounded-2xl bg-white text-primary shadow-sm dark:bg-slate-800"
                >
                  <span class="material-symbols-outlined text-[20px]">{{ item.icon }}</span>
                </span>
                <span class="text-sm font-semibold text-text-main dark:text-white">
                  {{ item.label }}
                </span>
              </div>
              <p class="mt-4 text-sm font-medium text-text-sub dark:text-slate-300">
                {{ item.value }}
              </p>
            </div>
          </div>

          <div
            class="mt-4 rounded-[28px] border border-slate-200/80 bg-white/80 p-5 dark:border-slate-700 dark:bg-slate-900/70"
          >
            <div class="flex items-center gap-2">
              <span class="material-symbols-outlined text-primary">notes</span>
              <h3 class="text-sm font-bold text-text-main dark:text-white">个人简介</h3>
            </div>
            <p class="mt-3 text-sm leading-7 text-text-sub dark:text-slate-400">
              {{
                userStore.remark ||
                '你还没有填写个人简介。可以补充你的健康目标、作息习惯或长期关注点，方便后续体验更连贯。'
              }}
            </p>
          </div>
        </section>

        <section
          id="appearance-panel"
          class="rounded-[28px] border border-slate-200/80 bg-white/90 p-6 shadow-sm dark:border-slate-700 dark:bg-slate-800/90"
        >
          <div>
            <p class="text-xs font-semibold uppercase tracking-[0.24em] text-primary">Appearance</p>
            <h2 class="mt-2 text-2xl font-black tracking-[-0.04em] text-text-main dark:text-white">
              外观与语言
            </h2>
            <p class="mt-2 max-w-2xl text-sm leading-7 text-text-sub dark:text-slate-400">
              设置页不再用大块空白撑版面，而是把主题和语言放在同一层级，切换时也能更快看出当前状态。
            </p>
          </div>

          <div class="mt-6 grid gap-5 xl:grid-cols-[minmax(0,1.2fr)_360px]">
            <div>
              <div class="flex items-center justify-between">
                <h3 class="text-sm font-bold text-text-main dark:text-white">{{ t('settings.theme') }}</h3>
                <span
                  class="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-500 dark:bg-slate-700 dark:text-slate-300"
                >
                  {{ activeThemeLabel }}
                </span>
              </div>

              <div class="mt-4 grid gap-4 lg:grid-cols-3">
                <button
                  v-for="option in themeOptions"
                  :key="option.value"
                  @click="setThemeMode(option.value)"
                  class="group rounded-[28px] border p-4 text-left transition-all duration-200 hover:-translate-y-1"
                  :class="
                    themeStore.mode === option.value
                      ? 'border-primary bg-primary/5 shadow-lg shadow-primary/10'
                      : 'border-slate-200/80 bg-slate-50/70 hover:border-primary/40 hover:bg-white dark:border-slate-700 dark:bg-slate-900/60 dark:hover:bg-slate-900'
                  "
                >
                  <div
                    class="flex h-14 w-14 items-center justify-center rounded-[20px] bg-gradient-to-br shadow-sm"
                    :class="option.iconShell"
                  >
                    <span class="material-symbols-outlined text-[26px]" :class="option.iconColor">
                      {{ option.icon }}
                    </span>
                  </div>

                  <div class="mt-4">
                    <div class="flex items-center justify-between gap-3">
                      <h4 class="text-base font-bold text-text-main dark:text-white">
                        {{ option.title }}
                      </h4>
                      <span
                        v-if="themeStore.mode === option.value"
                        class="rounded-full bg-primary px-2.5 py-1 text-[11px] font-semibold text-white"
                      >
                        当前使用
                      </span>
                    </div>
                    <p class="mt-2 text-sm leading-6 text-text-sub dark:text-slate-400">
                      {{ option.description }}
                    </p>
                  </div>
                </button>
              </div>
            </div>

            <div class="rounded-[28px] bg-slate-50/85 p-5 dark:bg-slate-900/70">
              <div class="flex items-center justify-between gap-3">
                <h3 class="text-sm font-bold text-text-main dark:text-white">{{ t('settings.language') }}</h3>
                <span
                  class="rounded-full bg-white px-3 py-1 text-xs font-semibold text-slate-500 shadow-sm dark:bg-slate-800 dark:text-slate-300"
                >
                  {{ activeLanguageLabel }}
                </span>
              </div>

              <div class="mt-4 space-y-3">
                <button
                  v-for="option in languageOptions"
                  :key="option.value"
                  @click="setLanguage(option.value)"
                  class="flex w-full items-center gap-3 rounded-[24px] border px-4 py-4 text-left transition-all duration-200 hover:-translate-y-0.5"
                  :class="
                    currentLocale === option.value
                      ? 'border-primary bg-white shadow-lg shadow-primary/10 dark:bg-slate-800'
                      : 'border-transparent bg-white/70 hover:border-slate-200 dark:bg-slate-800/70 dark:hover:border-slate-600'
                  "
                >
                  <span
                    class="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-gradient-to-br text-sm font-black text-white shadow-sm"
                    :class="option.badgeShell"
                  >
                    {{ option.badge }}
                  </span>
                  <span class="min-w-0 flex-1">
                    <span class="block text-sm font-semibold text-text-main dark:text-white">
                      {{ option.title }}
                    </span>
                    <span class="mt-1 block text-xs leading-5 text-text-sub dark:text-slate-400">
                      {{ option.description }}
                    </span>
                  </span>
                  <span
                    v-if="currentLocale === option.value"
                    class="material-symbols-outlined text-primary"
                  >
                    check_circle
                  </span>
                </button>
              </div>
            </div>
          </div>
        </section>

        <section
          id="notification-panel"
          class="rounded-[28px] border border-slate-200/80 bg-white/90 p-6 shadow-sm dark:border-slate-700 dark:bg-slate-800/90"
        >
          <div class="flex flex-wrap items-start justify-between gap-4">
            <div>
              <p class="text-xs font-semibold uppercase tracking-[0.24em] text-primary">Notify</p>
              <h2 class="mt-2 text-2xl font-black tracking-[-0.04em] text-text-main dark:text-white">
                {{ t('settings.notifications') }}
              </h2>
              <p class="mt-2 max-w-2xl text-sm leading-7 text-text-sub dark:text-slate-400">
                只保留真正和健康提醒相关的通知入口，让开关的语义更直接，也更容易维护。
              </p>
            </div>

            <span
              class="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-500 dark:bg-slate-700 dark:text-slate-300"
            >
              {{ notificationSummary }}
            </span>
          </div>

          <div class="mt-6 space-y-3">
            <div
              class="flex flex-col gap-4 rounded-[24px] border border-slate-200/80 bg-slate-50/80 px-4 py-4 dark:border-slate-700 dark:bg-slate-900/60 md:flex-row md:items-center md:justify-between"
            >
              <div class="flex items-start gap-4">
                <span
                  class="flex h-11 w-11 items-center justify-center rounded-[18px] bg-primary/10 text-primary"
                >
                  <span class="material-symbols-outlined text-[22px]">notifications_active</span>
                </span>
                <div>
                  <div class="flex items-center gap-2">
                    <h3 class="text-sm font-bold text-text-main dark:text-white">
                      {{ t('settings.pushNotifications') }}
                    </h3>
                    <span
                      class="rounded-full px-2.5 py-1 text-[11px] font-semibold"
                      :class="
                        settings.notifications
                          ? 'bg-emerald-100 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300'
                          : 'bg-slate-200 text-slate-500 dark:bg-slate-700 dark:text-slate-300'
                      "
                    >
                      {{ settings.notifications ? '开启中' : '已关闭' }}
                    </span>
                  </div>
                  <p class="mt-2 text-sm leading-6 text-text-sub dark:text-slate-400">
                    {{ t('settings.pushNotificationsDesc') }}
                  </p>
                </div>
              </div>

              <label class="relative inline-flex cursor-pointer items-center self-end md:self-auto">
                <input v-model="settings.notifications" type="checkbox" class="peer sr-only" />
                <div
                  class="h-7 w-12 rounded-full bg-slate-200 shadow-inner after:absolute after:left-[4px] after:top-[4px] after:h-5 after:w-5 after:rounded-full after:bg-white after:transition-all after:content-[''] peer-checked:bg-primary peer-checked:after:translate-x-5 dark:bg-slate-600"
                ></div>
              </label>
            </div>

            <div
              class="flex flex-col gap-4 rounded-[24px] border border-slate-200/80 bg-slate-50/80 px-4 py-4 dark:border-slate-700 dark:bg-slate-900/60 md:flex-row md:items-center md:justify-between"
            >
              <div class="flex items-start gap-4">
                <span
                  class="flex h-11 w-11 items-center justify-center rounded-[18px] bg-violet-500/10 text-violet-500"
                >
                  <span class="material-symbols-outlined text-[22px]">mail</span>
                </span>
                <div>
                  <div class="flex items-center gap-2">
                    <h3 class="text-sm font-bold text-text-main dark:text-white">
                      {{ t('settings.emailAlerts') }}
                    </h3>
                    <span
                      class="rounded-full px-2.5 py-1 text-[11px] font-semibold"
                      :class="
                        settings.emailAlerts
                          ? 'bg-emerald-100 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300'
                          : 'bg-slate-200 text-slate-500 dark:bg-slate-700 dark:text-slate-300'
                      "
                    >
                      {{ settings.emailAlerts ? '开启中' : '已关闭' }}
                    </span>
                  </div>
                  <p class="mt-2 text-sm leading-6 text-text-sub dark:text-slate-400">
                    {{ t('settings.emailAlertsDesc') }}
                  </p>
                </div>
              </div>

              <label class="relative inline-flex cursor-pointer items-center self-end md:self-auto">
                <input v-model="settings.emailAlerts" type="checkbox" class="peer sr-only" />
                <div
                  class="h-7 w-12 rounded-full bg-slate-200 shadow-inner after:absolute after:left-[4px] after:top-[4px] after:h-5 after:w-5 after:rounded-full after:bg-white after:transition-all after:content-[''] peer-checked:bg-primary peer-checked:after:translate-x-5 dark:bg-slate-600"
                ></div>
              </label>
            </div>

            <div class="grid gap-3 md:grid-cols-3">
              <div class="rounded-[24px] border border-slate-200/80 bg-white/80 px-4 py-4 dark:border-slate-700 dark:bg-slate-900/60">
                <p class="text-xs font-semibold uppercase tracking-[0.18em] text-slate-400">
                  默认策略
                </p>
                <p class="mt-3 text-sm font-bold text-text-main dark:text-white">
                  健康提醒优先
                </p>
                <p class="mt-2 text-xs leading-6 text-text-sub dark:text-slate-400">
                  优先保留和风险提醒、阶段性目标相关的通知。
                </p>
              </div>
              <div class="rounded-[24px] border border-slate-200/80 bg-white/80 px-4 py-4 dark:border-slate-700 dark:bg-slate-900/60">
                <p class="text-xs font-semibold uppercase tracking-[0.18em] text-slate-400">
                  当前触达
                </p>
                <p class="mt-3 text-sm font-bold text-text-main dark:text-white">
                  {{ notificationSummary }}
                </p>
                <p class="mt-2 text-xs leading-6 text-text-sub dark:text-slate-400">
                  你可以随时调整通知方式，设置会立即生效。
                </p>
              </div>
              <div class="rounded-[24px] border border-slate-200/80 bg-white/80 px-4 py-4 dark:border-slate-700 dark:bg-slate-900/60">
                <p class="text-xs font-semibold uppercase tracking-[0.18em] text-slate-400">
                  邮件提醒
                </p>
                <p class="mt-3 text-sm font-bold text-text-main dark:text-white">
                  {{ settings.emailAlerts ? '已启用' : '待开启' }}
                </p>
                <p class="mt-2 text-xs leading-6 text-text-sub dark:text-slate-400">
                  适合重要结果、阶段更新和需要留档的通知。
                </p>
              </div>
            </div>
          </div>
        </section>

        <section
          id="security-panel"
          class="rounded-[28px] border border-slate-200/80 bg-white/90 p-6 shadow-sm dark:border-slate-700 dark:bg-slate-800/90"
        >
          <div>
            <p class="text-xs font-semibold uppercase tracking-[0.24em] text-primary">Security</p>
            <h2 class="mt-2 text-2xl font-black tracking-[-0.04em] text-text-main dark:text-white">
              {{ t('settings.security') }}
            </h2>
            <p class="mt-2 max-w-2xl text-sm leading-7 text-text-sub dark:text-slate-400">
              安全设置只保留高频动作，密码修改和手机号绑定都改成更明确的操作卡，不再埋在冗长列表里。
            </p>
          </div>

          <div class="mt-6 grid gap-5 xl:grid-cols-[minmax(0,1.15fr)_320px]">
            <div class="space-y-3">
              <button
                @click="openChangePassword"
                class="group flex w-full items-start justify-between gap-4 rounded-[24px] border border-slate-200/80 bg-slate-50/80 px-4 py-4 text-left transition-all duration-200 hover:border-primary/50 hover:bg-white dark:border-slate-700 dark:bg-slate-900/60 dark:hover:bg-slate-900"
              >
                <div class="flex items-start gap-4">
                  <span
                    class="flex h-11 w-11 items-center justify-center rounded-[18px] bg-primary/10 text-primary"
                  >
                    <span class="material-symbols-outlined text-[22px]">key</span>
                  </span>
                  <div>
                    <div class="flex items-center gap-2">
                      <h3 class="text-sm font-bold text-text-main dark:text-white">
                        {{ t('settings.changePassword') }}
                      </h3>
                      <span
                        class="rounded-full bg-amber-100 px-2.5 py-1 text-[11px] font-semibold text-amber-700 dark:bg-amber-500/10 dark:text-amber-300"
                      >
                        建议定期更新
                      </span>
                    </div>
                    <p class="mt-2 text-sm leading-6 text-text-sub dark:text-slate-400">
                      更新登录密码，降低旧密码长期使用带来的风险。
                    </p>
                  </div>
                </div>
                <span class="material-symbols-outlined text-slate-400 transition-transform group-hover:translate-x-1">
                  arrow_forward
                </span>
              </button>

              <button
                @click="openEditProfile"
                class="group flex w-full items-start justify-between gap-4 rounded-[24px] border border-slate-200/80 bg-slate-50/80 px-4 py-4 text-left transition-all duration-200 hover:border-primary/50 hover:bg-white dark:border-slate-700 dark:bg-slate-900/60 dark:hover:bg-slate-900"
              >
                <div class="flex items-start gap-4">
                  <span
                    class="flex h-11 w-11 items-center justify-center rounded-[18px] bg-emerald-500/10 text-emerald-600"
                  >
                    <span class="material-symbols-outlined text-[22px]">phone_iphone</span>
                  </span>
                  <div>
                    <div class="flex items-center gap-2">
                      <h3 class="text-sm font-bold text-text-main dark:text-white">
                        {{ userStore.phone ? '更新手机号' : t('settings.bindPhone') }}
                      </h3>
                      <span
                        class="rounded-full px-2.5 py-1 text-[11px] font-semibold"
                        :class="
                          userStore.phone
                            ? 'bg-emerald-100 text-emerald-700 dark:bg-emerald-500/10 dark:text-emerald-300'
                            : 'bg-slate-200 text-slate-500 dark:bg-slate-700 dark:text-slate-300'
                        "
                      >
                        {{ userStore.phone ? '已记录' : '待补充' }}
                      </span>
                    </div>
                    <p class="mt-2 text-sm leading-6 text-text-sub dark:text-slate-400">
                      {{
                        userStore.phone
                          ? '当前手机号已记录在资料中，可进入编辑资料面板进行更新。'
                          : '补充手机号后，后续可以承接更多账户提醒与安全通知。'
                      }}
                    </p>
                  </div>
                </div>
                <span class="material-symbols-outlined text-slate-400 transition-transform group-hover:translate-x-1">
                  arrow_forward
                </span>
              </button>
            </div>

            <div class="space-y-3">
              <div
                v-for="item in securityFacts"
                :key="item.label"
                class="rounded-[24px] border border-slate-200/80 bg-slate-50/80 px-4 py-4 dark:border-slate-700 dark:bg-slate-900/60"
              >
                <p class="text-xs font-semibold uppercase tracking-[0.18em] text-slate-400">
                  {{ item.label }}
                </p>
                <p class="mt-3 text-base font-bold text-text-main dark:text-white">
                  {{ item.value }}
                </p>
                <p class="mt-2 text-xs leading-6 text-text-sub dark:text-slate-400">
                  {{ item.helper }}
                </p>
              </div>
            </div>
          </div>
        </section>
      </main>
    </div>
  </div>

  <transition name="modal">
    <div
      v-if="showEditProfile"
      class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/45 px-4 py-6 backdrop-blur-sm"
      @click.self="closeEditProfile"
    >
      <div
        class="panel-pop max-h-[92vh] w-full max-w-3xl overflow-y-auto rounded-[32px] border border-white/70 bg-white p-6 shadow-2xl dark:border-slate-700 dark:bg-slate-800 sm:p-7"
      >
        <div
          class="sticky top-0 z-10 flex items-start justify-between gap-4 border-b border-slate-200 bg-white/95 pb-5 backdrop-blur dark:border-slate-700 dark:bg-slate-800/95"
        >
          <div>
            <p class="text-xs font-semibold uppercase tracking-[0.24em] text-primary">Profile Edit</p>
            <h3 class="mt-2 text-2xl font-black tracking-[-0.04em] text-text-main dark:text-white">
              {{ t('settings.editProfile') }}
            </h3>
            <p class="mt-2 text-sm leading-7 text-text-sub dark:text-slate-400">
              资料项集中在一个弹窗里完成编辑，避免在多个设置卡片之间来回跳转。
            </p>
          </div>
          <button
            @click="closeEditProfile"
            class="rounded-2xl border border-slate-200 p-2 text-slate-500 transition-colors hover:border-slate-300 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-700"
          >
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>

        <form @submit.prevent="saveProfile" class="space-y-6 pt-6">
          <section class="space-y-4">
            <div class="flex items-center gap-2">
              <span class="material-symbols-outlined text-primary">person</span>
              <h4 class="text-sm font-bold text-text-main dark:text-white">基本信息</h4>
            </div>

            <div class="grid gap-4 md:grid-cols-2">
              <div class="space-y-2">
                <label class="text-sm font-medium text-text-main dark:text-white">
                  昵称 <span class="text-rose-500">*</span>
                </label>
                <input
                  v-model="editForm.nickname"
                  type="text"
                  required
                  class="w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-text-main outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-white"
                  placeholder="请输入昵称"
                />
              </div>

              <div class="space-y-2">
                <label class="text-sm font-medium text-text-main dark:text-white">真实姓名</label>
                <input
                  v-model="editForm.realName"
                  type="text"
                  class="w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-text-main outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-white"
                  placeholder="请输入真实姓名"
                />
              </div>

              <div class="space-y-2">
                <label class="text-sm font-medium text-text-main dark:text-white">性别</label>
                <div class="flex flex-wrap gap-3">
                  <label
                    class="inline-flex cursor-pointer items-center gap-2 rounded-full border border-slate-200 px-4 py-2 text-sm text-text-main dark:border-slate-600 dark:text-white"
                  >
                    <input v-model="editForm.gender" type="radio" :value="0" class="text-primary" />
                    未知
                  </label>
                  <label
                    class="inline-flex cursor-pointer items-center gap-2 rounded-full border border-slate-200 px-4 py-2 text-sm text-text-main dark:border-slate-600 dark:text-white"
                  >
                    <input v-model="editForm.gender" type="radio" :value="1" class="text-primary" />
                    男
                  </label>
                  <label
                    class="inline-flex cursor-pointer items-center gap-2 rounded-full border border-slate-200 px-4 py-2 text-sm text-text-main dark:border-slate-600 dark:text-white"
                  >
                    <input v-model="editForm.gender" type="radio" :value="2" class="text-primary" />
                    女
                  </label>
                </div>
              </div>

              <div class="space-y-2">
                <label class="text-sm font-medium text-text-main dark:text-white">生日</label>
                <input
                  v-model="editForm.birthday"
                  type="date"
                  class="w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-text-main outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-white"
                />
              </div>
            </div>
          </section>

          <section class="space-y-4">
            <div class="flex items-center gap-2">
              <span class="material-symbols-outlined text-primary">contact_mail</span>
              <h4 class="text-sm font-bold text-text-main dark:text-white">联系方式</h4>
            </div>

            <div class="grid gap-4 md:grid-cols-2">
              <div class="space-y-2">
                <label class="text-sm font-medium text-text-main dark:text-white">邮箱</label>
                <input
                  v-model="editForm.email"
                  type="email"
                  class="w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-text-main outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-white"
                  placeholder="请输入邮箱"
                />
              </div>

              <div class="space-y-2">
                <label class="text-sm font-medium text-text-main dark:text-white">手机号</label>
                <input
                  v-model="editForm.phone"
                  type="tel"
                  class="w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-text-main outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-white"
                  placeholder="请输入手机号"
                />
              </div>
            </div>
          </section>

          <section class="space-y-4">
            <div class="flex items-center gap-2">
              <span class="material-symbols-outlined text-primary">image</span>
              <h4 class="text-sm font-bold text-text-main dark:text-white">头像与简介</h4>
            </div>

            <div class="space-y-2">
              <label class="text-sm font-medium text-text-main dark:text-white">头像 URL</label>
              <input
                v-model="editForm.avatar"
                type="url"
                class="w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-text-main outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-white"
                placeholder="请输入头像链接"
              />
              <p class="text-xs text-text-sub dark:text-slate-400">
                支持 `http://` 或 `https://` 开头的图片链接。
              </p>
            </div>

            <div v-if="editForm.avatar" class="flex items-center gap-4 rounded-3xl bg-slate-50 p-4 dark:bg-slate-700/40">
              <img
                :src="editForm.avatar"
                alt="头像预览"
                class="h-20 w-20 rounded-full object-cover ring-2 ring-white dark:ring-slate-700"
                @error="() => (editForm.avatar = '')"
              />
              <div>
                <p class="text-sm font-semibold text-text-main dark:text-white">头像预览</p>
                <p class="mt-1 text-xs leading-6 text-text-sub dark:text-slate-400">
                  如果链接无效，系统会自动清空预览。
                </p>
              </div>
            </div>

            <div class="space-y-2">
              <label class="text-sm font-medium text-text-main dark:text-white">个人简介</label>
              <textarea
                v-model="editForm.remark"
                rows="4"
                class="w-full resize-none rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm leading-7 text-text-main outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-white"
                placeholder="介绍一下你的健康目标、生活方式或长期关注点"
              ></textarea>
            </div>
          </section>

          <div
            class="sticky bottom-0 flex flex-col gap-3 border-t border-slate-200 bg-white/95 pt-5 backdrop-blur dark:border-slate-700 dark:bg-slate-800/95 sm:flex-row"
          >
            <button
              type="button"
              @click="closeEditProfile"
              class="flex-1 rounded-2xl border border-slate-200 px-4 py-3 text-sm font-semibold text-text-main transition-colors hover:bg-slate-50 dark:border-slate-600 dark:text-white dark:hover:bg-slate-700"
            >
              取消
            </button>
            <button
              type="submit"
              :disabled="saving"
              class="inline-flex flex-1 items-center justify-center gap-2 rounded-2xl bg-primary px-4 py-3 text-sm font-semibold text-white shadow-lg shadow-primary/20 transition-all hover:bg-primary/90 disabled:cursor-not-allowed disabled:opacity-60"
            >
              <span v-if="saving" class="material-symbols-outlined animate-spin text-lg">progress_activity</span>
              <span v-else class="material-symbols-outlined text-lg">save</span>
              {{ saving ? '保存中...' : '保存资料' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </transition>

  <transition name="modal">
    <div
      v-if="showChangePassword"
      class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/45 px-4 py-6 backdrop-blur-sm"
      @click.self="closeChangePassword"
    >
      <div
        class="panel-pop w-full max-w-lg rounded-[32px] border border-white/70 bg-white p-6 shadow-2xl dark:border-slate-700 dark:bg-slate-800"
      >
        <div class="flex items-start justify-between gap-4 border-b border-slate-200 pb-5 dark:border-slate-700">
          <div>
            <p class="text-xs font-semibold uppercase tracking-[0.24em] text-primary">Security Update</p>
            <h3 class="mt-2 text-2xl font-black tracking-[-0.04em] text-text-main dark:text-white">
              {{ t('settings.changePassword') }}
            </h3>
            <p class="mt-2 text-sm leading-7 text-text-sub dark:text-slate-400">
              新密码至少 6 位。修改成功后，下次登录将使用新密码。
            </p>
          </div>
          <button
            @click="closeChangePassword"
            class="rounded-2xl border border-slate-200 p-2 text-slate-500 transition-colors hover:border-slate-300 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-700"
          >
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>

        <div
          v-if="pwdError"
          class="mt-5 flex items-center gap-2 rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-600 dark:border-rose-500/20 dark:bg-rose-500/10 dark:text-rose-300"
        >
          <span class="material-symbols-outlined text-lg">error</span>
          {{ pwdError }}
        </div>

        <form @submit.prevent="submitChangePassword" class="space-y-4 pt-5">
          <div class="space-y-2">
            <label class="text-sm font-medium text-text-main dark:text-white">原密码</label>
            <input
              v-model="pwdForm.oldPassword"
              type="password"
              placeholder="请输入原密码"
              class="w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-text-main outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-white"
            />
          </div>

          <div class="space-y-2">
            <label class="text-sm font-medium text-text-main dark:text-white">新密码</label>
            <input
              v-model="pwdForm.newPassword"
              type="password"
              placeholder="请输入新密码（至少 6 位）"
              class="w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-text-main outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-white"
            />
          </div>

          <div class="space-y-2">
            <label class="text-sm font-medium text-text-main dark:text-white">确认新密码</label>
            <input
              v-model="pwdForm.confirmPassword"
              type="password"
              placeholder="请再次输入新密码"
              class="w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-sm text-text-main outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-white"
            />
          </div>

          <div class="flex flex-col gap-3 pt-2 sm:flex-row">
            <button
              type="button"
              @click="closeChangePassword"
              class="flex-1 rounded-2xl border border-slate-200 px-4 py-3 text-sm font-semibold text-text-main transition-colors hover:bg-slate-50 dark:border-slate-600 dark:text-white dark:hover:bg-slate-700"
            >
              取消
            </button>
            <button
              type="submit"
              :disabled="pwdSaving"
              class="inline-flex flex-1 items-center justify-center gap-2 rounded-2xl bg-primary px-4 py-3 text-sm font-semibold text-white shadow-lg shadow-primary/20 transition-all hover:bg-primary/90 disabled:cursor-not-allowed disabled:opacity-60"
            >
              <span v-if="pwdSaving" class="material-symbols-outlined animate-spin text-lg">progress_activity</span>
              {{ pwdSaving ? '提交中...' : '确认修改' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </transition>
</template>

<style scoped>
.toast-enter-active,
.toast-leave-active,
.modal-enter-active,
.modal-leave-active {
  transition: all 0.22s ease;
}

.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

.modal-enter-from,
.modal-leave-to {
  opacity: 0;
}

.panel-pop {
  animation: panel-pop 0.24s ease-out both;
}

@keyframes panel-pop {
  from {
    opacity: 0;
    transform: translateY(14px) scale(0.98);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}
</style>
