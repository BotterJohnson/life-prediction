<script setup lang="ts">
import { ref, onMounted, computed, onUnmounted, nextTick, watch } from 'vue'
import { useLocalStorage } from '@vueuse/core'
import { useI18n } from 'vue-i18n'
import { dataApi } from '@/api/data'
import { planApi, type HealthPlan } from '@/api/plan'
import confetti from 'canvas-confetti'
import dayjs from 'dayjs'
import 'dayjs/locale/zh-cn'
import 'dayjs/locale/en'

const { t, locale } = useI18n()

// 监听语言变化更新 dayjs 语言
watch(locale, (val) => {
  dayjs.locale(val === 'zh-CN' ? 'zh-cn' : 'en')
}, { immediate: true })

const subtaskProgress = useLocalStorage<Record<number, number[]>>('health_plan_subtasks_v2', {})
const subtaskProgressMarkers = useLocalStorage<Record<number, string>>('health_plan_subtask_markers_v1', {})

function parsePlan(plan: HealthPlan) {
  let type = ''
  let typeColor = 'bg-slate-100 text-slate-700 border border-slate-200'
  let cleanTitle = plan.title

  if (cleanTitle.includes('【日计划】')) {
    type = '日计划'
    typeColor = 'bg-emerald-100 text-emerald-700 border border-emerald-200 dark:bg-emerald-900/30'
    cleanTitle = cleanTitle.replace('【日计划】', '').trim()
  } else if (cleanTitle.includes('【周计划】')) {
    type = '周计划'
    typeColor = 'bg-blue-100 text-blue-700 border border-blue-200 dark:bg-blue-900/30'
    cleanTitle = cleanTitle.replace('【周计划】', '').trim()
  } else if (cleanTitle.includes('【月计划】')) {
    type = '月计划'
    typeColor = 'bg-purple-100 text-purple-700 border border-purple-200 dark:bg-purple-900/30'
    cleanTitle = cleanTitle.replace('【月计划】', '').trim()
  } else if (cleanTitle.includes('【年计划】')) {
    type = '年计划'
    typeColor = 'bg-amber-100 text-amber-700 border border-amber-200 dark:bg-amber-900/30'
    cleanTitle = cleanTitle.replace('【年计划】', '').trim()
  }

  const subtasks = plan.description ? plan.description.split('\n').map(s => s.trim()).filter(s => s.startsWith('•') || s.startsWith('-')).map(s => s.substring(1).trim()) : []
  
  return { type, typeColor, cleanTitle, subtasks }
}

function toggleSubtask(planId: number, index: number) {
  if (!subtaskProgress.value[planId]) subtaskProgress.value[planId] = []
  const arr = subtaskProgress.value[planId]
  const pos = arr.indexOf(index)
  if (pos !== -1) arr.splice(pos, 1)
  else arr.push(index)
}

function isSubtaskChecked(planId: number, index: number) {
  return subtaskProgress.value[planId]?.includes(index)
}

function canComplete(planId: number, totalSub: number) {
  if (totalSub === 0) return true
  const arr = subtaskProgress.value[planId]
  return arr && arr.length >= totalSub
}

function syncRecurringPlanProgress(plans: HealthPlan[]) {
  const validPlanIds = new Set<number>()

  plans.forEach(plan => {
    if (!plan.id) {
      return
    }

    validPlanIds.add(plan.id)

    if (plan.status !== 0) {
      return
    }

    const marker = plan.updateTime || plan.createTime || ''
    if (!marker) {
      return
    }

    if (subtaskProgressMarkers.value[plan.id] !== marker) {
      subtaskProgress.value[plan.id] = []
      subtaskProgressMarkers.value[plan.id] = marker
    }
  })

  Object.keys(subtaskProgress.value).forEach(key => {
    const planId = Number(key)
    if (!validPlanIds.has(planId)) {
      delete subtaskProgress.value[planId]
    }
  })

  Object.keys(subtaskProgressMarkers.value).forEach(key => {
    const planId = Number(key)
    if (!validPlanIds.has(planId)) {
      delete subtaskProgressMarkers.value[planId]
    }
  })
}

const sortedPendingPlans = computed(() => {
  const getWeight = (plan: HealthPlan) => {
    const title = plan.title || ''
    if (title.includes('【日计划】')) return 1
    if (title.includes('【周计划】')) return 2
    if (title.includes('【月计划】')) return 3
    if (title.includes('【年计划】')) return 4
    return 5
  }
  
  return [...pendingPlans.value].sort((a, b) => {
    const weightA = getWeight(a)
    const weightB = getWeight(b)
    if (weightA !== weightB) {
      return weightA - weightB
    }
    return (b.id || 0) - (a.id || 0)
  })
})

function markPlanCompleteWrapper(plan: HealthPlan) {
  const meta = parsePlan(plan)
  if (canComplete(plan.id!, meta.subtasks.length)) {
     markPlanComplete(plan.id!)
  }
}

const loading = ref(true)
const selectedPeriod = ref('year')

// 动画状�?- 使用响应式对象追踪每个区域的可见状�?
const visibleSections = ref<Set<string>>(new Set())
const chartAnimated = ref(false)
const riskBarsAnimated = ref(false)
const donutAnimated = ref(false)

// 图表悬停状态
const hoveredRiskFactor = ref<string | null>(null)
const hoveredLifeFactor = ref<string | null>(null)

// Intersection Observer
let observer: IntersectionObserver | null = null

// 重置特定区域的动画状�?
function resetSectionAnimation(sectionId: string) {
  if (sectionId === 'chart') {
    chartAnimated.value = false
  } else if (sectionId === 'risk-bars') {
    riskBarsAnimated.value = false
  } else if (sectionId === 'donut') {
    donutAnimated.value = false
  }
}

// 触发特定区域的动�?
function triggerSectionAnimation(sectionId: string) {
  // 使用 requestAnimationFrame 确保重置后再触发动画
  requestAnimationFrame(() => {
    if (sectionId === 'chart') {
      chartAnimated.value = true
    } else if (sectionId === 'risk-bars') {
      riskBarsAnimated.value = true
    } else if (sectionId === 'donut') {
      donutAnimated.value = true
    }
  })
}

function setupIntersectionObserver() {
  observer = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        const sectionId = entry.target.getAttribute('data-animate')
        if (!sectionId) return

        if (entry.isIntersecting) {
          // 元素进入视口 - 触发动画
          if (!visibleSections.value.has(sectionId)) {
            visibleSections.value.add(sectionId)
            triggerSectionAnimation(sectionId)
          }
        } else {
          // 元素离开视口 - 重置动画状�?
          if (visibleSections.value.has(sectionId)) {
            visibleSections.value.delete(sectionId)
            resetSectionAnimation(sectionId)
          }
        }
      })
    },
    { threshold: 0.15, rootMargin: '0px 0px -80px 0px' }
  )
}

function observeElements() {
  nextTick(() => {
    const elements = document.querySelectorAll('[data-animate]')
    elements.forEach((el) => observer?.observe(el))
  })
}

// 图表数据点位置计算
const planExecuteData = computed(() => {
  const data = []
  const today = new Date()
  let currentMonth = today.getMonth() + 1
  
  const span = selectedPeriod.value === 'year' ? 12 : selectedPeriod.value === 'half' ? 6 : 1
  const actualCompletionsCount = allPlans.value ? allPlans.value.filter(p => p.status === 1).length : 0
  
  if (span === 1) {
    // 每日打卡趋势模拟
    for (let i = 14; i >= 0; i--) {
       let d = new Date()
       d.setDate(d.getDate() - i)
       let label = `${d.getMonth()+1}/${d.getDate()}`
       if (i === 0) {
          data.push({ label: label, count: actualCompletionsCount, desc: t('dashboardNew.planExecution.todayTotal') })
       } else {
          let mock = Math.max(0, Math.floor(Math.random() * 5))
          data.push({ label: label, count: mock, desc: t('dashboardNew.planExecution.historyRecords') })
       }
    }
  } else {
    for (let i = span - 1; i >= 0; i--) {
       let m = currentMonth - i
       if (m <= 0) m += 12
       
       const monthLabel = locale.value === 'zh-CN' ? `${m}月` : dayjs().month(m-1).format('MMM')

       if (i === 0) {
          data.push({ label: monthLabel, count: actualCompletionsCount, desc: t('dashboardNew.planExecution.monthlyTotal') })
       } else {
          // Mock progression
          let mockCount = Math.max(0, Math.floor(actualCompletionsCount * 0.4) + Math.floor(Math.random() * 8) + (span - 1 - i))
          data.push({ label: monthLabel, count: mockCount, desc: t('dashboardNew.planExecution.historyRecords') })
       }
    }
  }
  return data
})
void planExecuteData

// 生成平滑曲线路径
// 生成填充区域路径
// 统计数据 - 从后端获取
const statsData = ref({
  hasPredictionData: false,
  predictedAge: null as number | null,
  predictedAgeChange: null as number | null,
  healthScore: 0,
  healthScoreChange: 0,
  lifespanBoost: 0,
  biologicalAge: 0,
  biologicalAgeGap: 0
})

// 最后同步时间 - 从后端获取
const lastSyncTime = ref('--:--')

// 健康趋势数据 - 从后端获取
const trendData = ref<Array<{month: number, score: number}>>([])

// 是否有数据
const hasData = computed(() => statsData.value.hasPredictionData || trendData.value.length > 0)

// 风险因子数据 - 从后端获取
const riskFactorsData = ref<Array<{key: string, value: number, status: string}>>([])

const riskFactors = computed(() => {
  const statusMap: Record<string, {statusText: string, statusClass: string, barClass: string}> = {
    excellent: { statusText: t('dashboardNew.riskStatus.excellent'), statusClass: 'text-primary bg-blue-50', barClass: 'bg-primary' },
    normal: { statusText: t('dashboardNew.riskStatus.normal'), statusClass: 'text-text-sub bg-slate-100', barClass: 'bg-blue-300' },
    warning: { statusText: t('dashboardNew.riskStatus.needAttention'), statusClass: 'text-warning bg-orange-50', barClass: 'bg-orange-400' },
    low: { statusText: t('dashboardNew.riskStatus.lowRisk'), statusClass: 'text-success bg-green-50', barClass: 'bg-emerald-400' }
  }
  
  const labelMap: Record<string, string> = {
    cardiovascular: t('dashboardNew.riskFactors.cardiovascular'),
    sleep: t('dashboardNew.riskFactors.sleepDeficiency'),
    exercise: t('dashboardNew.riskFactors.dailyExercise'),
    sugar: t('dashboardNew.riskFactors.sugarIntake')
  }

  return riskFactorsData.value.map(item => {
    const statusInfo = statusMap[item.status] || statusMap.normal
    return {
      key: item.key,
      label: labelMap[item.key] || item.key,
      value: item.value,
      status: item.status,
      ...statusInfo,
      note: item.key === 'sleep' && item.value < 60 ? t('dashboardNew.riskAnalysis.sleepNote') : undefined
    }
  })
})

// 寿命影响因素 - 固定数据
const lifeFactors = computed(() => [
  { key: 'lifestyle', label: t('dashboardNew.lifeFactors.lifestyle'), value: 40, color: 'bg-primary' },
  { key: 'genetics', label: t('dashboardNew.lifeFactors.genetics'), value: 25, color: 'bg-secondary' },
  { key: 'environment', label: t('dashboardNew.lifeFactors.environment'), value: 20, color: 'bg-emerald-400' },
  { key: 'healthcare', label: t('dashboardNew.lifeFactors.healthcare'), value: 15, color: 'bg-pink-400' }
])

// 健康建议 - 从后端获取
const suggestionsData = ref<Array<{key: string, title?: string, icon?: string, description?: string, impact?: string | null}>>([])
const pendingPlans = ref<HealthPlan[]>([])

const allPlans = ref<HealthPlan[]>([])
const completedPlans = computed(() => allPlans.value.filter(p => p.status === 1))

async function loadPlans() {
  try {
    // 获取待办任务
    const res = await planApi.getList(true)
    if (res.code === 200 && res.data) {
      pendingPlans.value = res.data
    }
    // 获取全部任务历史（用于过滤已经完成的建议）
    const resAll = await planApi.getList(false)
    if (resAll.code === 200 && resAll.data) {
      allPlans.value = resAll.data
      syncRecurringPlanProgress(resAll.data)
    }
  } catch (err) {}
}

async function markPlanComplete(id: number) {
  try {
    const res = await planApi.complete(id)
    if (res.code === 200) {
      confetti({
        particleCount: 150,
        spread: 120,
        origin: { y: 0.6 }
      });
      loadPlans()
    }
  } catch (err) {}
}

function extractSuggestionContent(raw: unknown) {
  const fallback = {
    title: '',
    description: ''
  }

  if (typeof raw !== 'string') {
    return fallback
  }

  const text = raw.trim()
  if (!text) {
    return fallback
  }

  if (!text.startsWith('{')) {
    return {
      title: '',
      description: text
    }
  }

  try {
    const parsed = JSON.parse(text) as { title?: string; tasks?: unknown }
    const tasks = Array.isArray(parsed.tasks)
      ? parsed.tasks.map(item => String(item).trim()).filter(Boolean)
      : []

    return {
      title: typeof parsed.title === 'string' ? parsed.title.trim() : '',
      description: tasks.join('；') || text
    }
  } catch {
    return {
      title: '',
      description: text
    }
  }
}

const healthSuggestions = computed(() => {
  const styleMap: Record<string, {iconClass: string, bgClass: string}> = {
    sleep: { iconClass: 'text-primary', bgClass: 'bg-blue-50/50 hover:bg-blue-50 border-blue-100' },
    exercise: { iconClass: 'text-success', bgClass: 'bg-green-50/50 hover:bg-green-50 border-green-100' },
    hydration: { iconClass: 'text-purple-500', bgClass: 'bg-purple-50/50 hover:bg-purple-50 border-purple-100' },
    smoking: { iconClass: 'text-red-500', bgClass: 'bg-red-50/50 hover:bg-red-50 border-red-100' },
    diet: { iconClass: 'text-orange-500', bgClass: 'bg-orange-50/50 hover:bg-orange-50 border-orange-100' },
    stress: { iconClass: 'text-indigo-500', bgClass: 'bg-indigo-50/50 hover:bg-indigo-50 border-indigo-100' },
    checkup: { iconClass: 'text-teal-500', bgClass: 'bg-teal-50/50 hover:bg-teal-50 border-teal-100' },
    health: { iconClass: 'text-cyan-500', bgClass: 'bg-cyan-50/50 hover:bg-cyan-50 border-cyan-100' }
  }

  return suggestionsData.value.map(item => {
    const style = styleMap[item.key] || styleMap.health
    const parsed = extractSuggestionContent(item.description)
    
    // 检查此建议是否关联在任何已完成的计划中
    const isCompleted = allPlans.value.some(p => p.status === 1 && p.description === item.description)
    // 检查是否在待办中
    const isPending = allPlans.value.some(p => p.status === 0 && p.description === item.description)

    return {
      icon: isCompleted ? 'task_alt' : (item.icon || 'lightbulb'),
      iconClass: isCompleted ? 'text-green-500' : style.iconClass,
      bgClass: isCompleted ? 'bg-green-50 opacity-60' : style.bgClass,
      title: item.title || parsed.title || t('dashboardNew.suggestions.title'),
      description: parsed.description || '',
      impact: item.impact ?? undefined,
      isCompleted,
      isPending
    }
  })
})

const predictedAgeDisplay = computed(() => {
  if (!statsData.value.hasPredictionData || statsData.value.predictedAge == null) {
    return '-'
  }
  return statsData.value.predictedAge
})

// 加载数据
async function loadDashboardData() {
  loading.value = true
  try {
    const results = await Promise.allSettled([
      dataApi.getDashboardOverview(),
      dataApi.getHealthTrend(365),
      dataApi.getRiskFactors(),
      dataApi.getSuggestions()
    ])

    // 概览数据
    if (results[0].status === 'fulfilled' && results[0].value?.code === 200 && results[0].value.data) {
      const data = results[0].value.data
      statsData.value = {
        hasPredictionData: !!data.hasPredictionData,
        predictedAge: data.predictedAge ?? null,
        predictedAgeChange: data.predictedAgeChange ?? null,
        healthScore: data.healthScore ?? 0,
        healthScoreChange: data.healthScoreChange ?? 0,
        lifespanBoost: data.lifespanBoost ?? 0,
        biologicalAge: data.biologicalAge ?? 0,
        biologicalAgeGap: data.biologicalAgeGap ?? 0
      }
      if (data.lastSyncTime) {
        lastSyncTime.value = new Date(data.lastSyncTime).toLocaleTimeString(locale.value === 'zh-CN' ? 'zh-CN' : 'en-US', { hour: '2-digit', minute: '2-digit' })
      }
    }

    // 健康趋势数据
    if (results[1].status === 'fulfilled' && results[1].value?.code === 200 && results[1].value.data) {
      trendData.value = results[1].value.data
    }

    // 风险因子数据
    if (results[2].status === 'fulfilled' && results[2].value?.code === 200 && results[2].value.data) {
      riskFactorsData.value = results[2].value.data
    }

    // 健康建议数据
    if (results[3].status === 'fulfilled' && results[3].value?.code === 200 && results[3].value.data) {
      suggestionsData.value = results[3].value.data
    }
  } catch (error) {
    console.error(t('common.failed') + ':', error)
  } finally {
    loading.value = false
    // 数据加载完成后，延迟触发动画（确保DOM已渲染）
    nextTick(() => {
      setTimeout(() => {
        riskBarsAnimated.value = true
        donutAnimated.value = true
        chartAnimated.value = true
      }, 100)
    })
  }
}

onMounted(() => {
  loadDashboardData()
  loadPlans()
  setupIntersectionObserver()
  observeElements()
})

onUnmounted(() => {
  observer?.disconnect()
})
</script>

<template>
  <div class="flex flex-col gap-8">
    <!-- Loading State -->
    <div v-if="loading" class="flex items-center justify-center min-h-[400px]">
      <div class="flex flex-col items-center gap-4">
        <div class="animate-spin rounded-full h-12 w-12 border-4 border-primary border-t-transparent"></div>
        <p class="text-text-sub dark:text-slate-400">{{ t('common.loading') }}</p>
      </div>
    </div>

    <!-- Empty State - 无预测数据 -->
    <div v-else-if="!hasData" class="flex items-center justify-center min-h-[400px] px-4">
      <div class="text-center max-w-md">
        <span class="material-symbols-outlined text-6xl text-slate-300 dark:text-slate-600 mb-4">analytics</span>
        <h3 class="text-xl font-bold text-text-main dark:text-white mb-2">{{ t('dashboardNew.noData.title') }}</h3>
        <p class="text-text-sub dark:text-slate-400 mb-6">{{ t('dashboardNew.noData.description') }}</p>
        <router-link 
          to="/app/prediction" 
          class="inline-flex items-center gap-2 px-6 py-3 bg-primary text-white rounded-lg hover:bg-primary/90 transition-colors"
        >
          <span class="material-symbols-outlined">play_arrow</span>
          {{ t('dashboardNew.noData.action') }}
        </router-link>
      </div>
    </div>

    <!-- Main Content -->
    <template v-else>
    <!-- Page Heading -->
    <div class="flex flex-wrap justify-between items-end gap-4 p-4 animate-section" data-animate="header">
      <div class="flex flex-col gap-2">
        <h1 class="text-text-main dark:text-white text-4xl font-black leading-tight tracking-[-0.033em]">
          {{ t('dashboardNew.title') }}
        </h1>
        <p class="text-text-sub dark:text-slate-400 text-base font-normal leading-normal">
          {{ t('dashboardNew.subtitle') }}
        </p>
      </div>
      <div class="text-right hidden sm:block">
        <p class="text-xs text-text-sub dark:text-slate-400 font-medium">{{ t('dashboardNew.lastSync') }}</p>
        <p class="text-sm font-bold text-text-main dark:text-white flex items-center justify-end gap-1">
          <span class="material-symbols-outlined text-sm text-green-500">check_circle</span>
          {{ t('dashboardNew.today') }} {{ lastSyncTime }}
        </p>
      </div>
    </div>

    <!-- Key Stats Grid -->
    <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4 px-4" data-animate="stats">
      <!-- Stat 1: 预测寿命 -->
      <div 
        class="stat-card flex flex-col gap-3 rounded-xl p-6 bg-white dark:bg-slate-800 border border-slate-100 dark:border-slate-700 shadow-sm hover:shadow-lg transition-all duration-300 hover:-translate-y-1"
        :class="{ 'animate-fade-up': visibleSections.has('stats') }"
        :style="{ animationDelay: '0ms' }"
      >
        <div class="flex justify-between items-start">
          <p class="text-text-sub dark:text-slate-400 text-sm font-medium uppercase tracking-wider">{{ t('dashboardNew.stats.predictedAge') }}</p>
          <span class="material-symbols-outlined text-primary bg-primary/10 p-1.5 rounded-md icon-bounce">hourglass_top</span>
        </div>
        <div>
          <p class="text-text-main dark:text-white text-3xl font-bold leading-tight counter-value">
            {{ predictedAgeDisplay }}
            <span v-if="statsData.hasPredictionData" class="text-lg font-medium text-text-sub dark:text-slate-400">{{ t('dashboardNew.stats.years') }}</span>
          </p>
          <div v-if="statsData.hasPredictionData && statsData.predictedAgeChange !== null" class="flex items-center gap-1 mt-1">
            <span 
              class="material-symbols-outlined text-sm"
              :class="statsData.predictedAgeChange >= 0 ? 'text-success' : 'text-warning'"
            >{{ statsData.predictedAgeChange >= 0 ? 'trending_up' : 'trending_down' }}</span>
            <p 
              class="text-sm font-bold"
              :class="statsData.predictedAgeChange >= 0 ? 'text-success' : 'text-warning'"
            >{{ statsData.predictedAgeChange >= 0 ? '+' : '' }}{{ statsData.predictedAgeChange }}%</p>
            <span class="text-text-sub dark:text-slate-400 text-xs ml-1">{{ t('dashboardNew.stats.vsLastMonth') }}</span>
          </div>
        </div>
        <div class="w-full bg-slate-100 dark:bg-slate-700 rounded-full h-1.5 mt-2 overflow-hidden">
          <div 
            class="bg-primary h-1.5 rounded-full progress-bar-animate" 
            :style="{ '--target-width': (statsData.hasPredictionData && statsData.predictedAge !== null ? statsData.predictedAge : 0) + '%', width: visibleSections.has('stats') && statsData.hasPredictionData && statsData.predictedAge !== null ? statsData.predictedAge + '%' : '0%' }"
          ></div>
        </div>
      </div>

      <!-- Stat 2: 综合健康分 -->
      <div 
        class="stat-card flex flex-col gap-3 rounded-xl p-6 bg-white dark:bg-slate-800 border border-slate-100 dark:border-slate-700 shadow-sm hover:shadow-lg transition-all duration-300 hover:-translate-y-1"
        :class="{ 'animate-fade-up': visibleSections.has('stats') }"
        :style="{ animationDelay: '100ms' }"
      >
        <div class="flex justify-between items-start">
          <p class="text-text-sub dark:text-slate-400 text-sm font-medium uppercase tracking-wider">{{ t('dashboardNew.stats.healthScore') }}</p>
          <span class="material-symbols-outlined text-purple-500 bg-purple-50 dark:bg-purple-900/30 p-1.5 rounded-md icon-bounce">health_and_safety</span>
        </div>
        <div>
          <p class="text-text-main dark:text-white text-3xl font-bold leading-tight counter-value">
            {{ statsData.healthScore }}<span class="text-lg font-medium text-text-sub dark:text-slate-400">/100</span>
          </p>
          <div class="flex items-center gap-1 mt-1">
            <span 
              class="material-symbols-outlined text-sm"
              :class="statsData.healthScoreChange >= 0 ? 'text-success' : 'text-warning'"
            >{{ statsData.healthScoreChange >= 0 ? 'trending_up' : 'trending_down' }}</span>
            <p 
              class="text-sm font-bold"
              :class="statsData.healthScoreChange >= 0 ? 'text-success' : 'text-warning'"
            >{{ statsData.healthScoreChange >= 0 ? '+' : '' }}{{ statsData.healthScoreChange }}%</p>
            <span class="text-text-sub dark:text-slate-400 text-xs ml-1">{{ t('dashboardNew.stats.stateStable') }}</span>
          </div>
        </div>
        <div class="w-full bg-slate-100 dark:bg-slate-700 rounded-full h-1.5 mt-2 overflow-hidden">
          <div 
            class="bg-purple-500 h-1.5 rounded-full progress-bar-animate" 
            :style="{ width: visibleSections.has('stats') ? statsData.healthScore + '%' : '0%' }"
          ></div>
        </div>
      </div>

      <!-- Stat 3: 潜在寿命提升 -->
      <div 
        class="stat-card flex flex-col gap-3 rounded-xl p-6 bg-white dark:bg-slate-800 border border-slate-100 dark:border-slate-700 shadow-sm hover:shadow-lg transition-all duration-300 hover:-translate-y-1"
        :class="{ 'animate-fade-up': visibleSections.has('stats') }"
        :style="{ animationDelay: '200ms' }"
      >
        <div class="flex justify-between items-start">
          <p class="text-text-sub dark:text-slate-400 text-sm font-medium uppercase tracking-wider">{{ t('dashboardNew.stats.lifespanBoost') }}</p>
          <span class="material-symbols-outlined text-green-500 bg-green-50 dark:bg-green-900/30 p-1.5 rounded-md icon-bounce">upgrade</span>
        </div>
        <div>
          <p class="text-text-main dark:text-white text-3xl font-bold leading-tight text-primary counter-value">
            +{{ statsData.lifespanBoost }} <span class="text-lg font-medium text-text-sub dark:text-slate-400">{{ t('dashboardNew.stats.years') }}</span>
          </p>
          <div class="flex items-center gap-1 mt-1">
            <p class="text-text-sub dark:text-slate-400 text-xs">{{ t('dashboardNew.stats.lifespanBoostDesc') }}</p>
          </div>
        </div>
        <div class="flex gap-1 mt-2">
          <span class="px-2 py-0.5 rounded text-[10px] font-bold bg-blue-50 dark:bg-blue-900/30 text-blue-600 dark:text-blue-400 tag-pop">{{ t('dashboardNew.stats.exercise') }}</span>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold bg-green-50 dark:bg-green-900/30 text-green-600 dark:text-green-400 tag-pop" style="animation-delay: 100ms">{{ t('dashboardNew.stats.diet') }}</span>
        </div>
      </div>

      <!-- Stat 4: 生理年龄 -->
      <div 
        class="stat-card flex flex-col gap-3 rounded-xl p-6 bg-white dark:bg-slate-800 border border-slate-100 dark:border-slate-700 shadow-sm hover:shadow-lg transition-all duration-300 hover:-translate-y-1"
        :class="{ 'animate-fade-up': visibleSections.has('stats') }"
        :style="{ animationDelay: '300ms' }"
      >
        <div class="flex justify-between items-start">
          <p class="text-text-sub dark:text-slate-400 text-sm font-medium uppercase tracking-wider">{{ t('dashboardNew.stats.biologicalAge') }}</p>
          <span class="material-symbols-outlined text-orange-500 bg-orange-50 dark:bg-orange-900/30 p-1.5 rounded-md icon-bounce">genetics</span>
        </div>
        <div>
          <p class="text-text-main dark:text-white text-3xl font-bold leading-tight counter-value">
            {{ statsData.biologicalAge }} <span class="text-lg font-medium text-text-sub dark:text-slate-400">{{ t('dashboardNew.stats.years') }}</span>
          </p>
          <div class="flex items-center gap-1 mt-1">
            <span 
              class="material-symbols-outlined text-sm"
              :class="statsData.biologicalAgeGap <= 0 ? 'text-success' : 'text-warning'"
            >{{ statsData.biologicalAgeGap <= 0 ? 'arrow_downward' : 'arrow_upward' }}</span>
            <p 
              class="text-sm font-bold"
              :class="statsData.biologicalAgeGap <= 0 ? 'text-success' : 'text-warning'"
            >{{ statsData.biologicalAgeGap }} {{ t('dashboardNew.stats.years') }}</p>
            <span class="text-text-sub dark:text-slate-400 text-xs ml-1">{{ statsData.biologicalAgeGap <= 0 ? t('dashboardNew.stats.youngerThanActual') : t('dashboardNew.stats.olderThanActual') }}</span>
          </div>
        </div>
        <div class="w-full bg-slate-100 dark:bg-slate-700 rounded-full h-1.5 mt-2 overflow-hidden">
          <div 
            class="bg-gradient-to-r from-orange-400 to-green-400 h-1.5 rounded-full progress-bar-animate" 
            :style="{ width: visibleSections.has('stats') ? '30%' : '0%' }"
          ></div>
        </div>
      </div>
    </div>

    <!-- 计划执行总览看板 (Real Data) -->
    <div 
      class="bg-white dark:bg-slate-800 rounded-xl border border-slate-100 dark:border-slate-700 shadow-sm mx-4 p-6"
      :class="{ 'animate-fade-up': visibleSections.has('chart') }"
      data-animate="chart"
    >
      <div class="flex justify-between items-center mb-6">
        <div>
          <h3 class="text-text-main dark:text-white text-[18px] font-bold flex items-center gap-2">
             <span class="material-symbols-outlined text-primary text-[20px]">assignment</span> {{ t('dashboardNew.planExecution.title') }}
          </h3>
          <p class="text-slate-500 text-[13px] mt-1">{{ t('dashboardNew.planExecution.subtitle') }}</p>
        </div>
      </div>
      
      <!-- 顶部统计卡片行 -->
      <div class="grid grid-cols-2 md:grid-cols-4 gap-4 mb-8">
        <!-- 总计划数 -->
        <div class="relative bg-gradient-to-br from-blue-50 to-blue-100/50 dark:from-blue-900/20 dark:to-blue-800/10 rounded-xl p-5 border border-blue-100 dark:border-blue-800/30 overflow-hidden">
          <div class="absolute -right-3 -top-3 text-blue-200 dark:text-blue-800/30 material-symbols-outlined text-[60px] opacity-30 pointer-events-none">inventory_2</div>
          <p class="text-[11px] font-bold text-blue-500 dark:text-blue-400 uppercase tracking-wider mb-2">{{ t('dashboardNew.planExecution.totalPlans') }}</p>
          <p class="text-3xl font-black text-slate-800 dark:text-white">{{ allPlans.length }}</p>
          <p class="text-[11px] text-slate-500 mt-1">{{ t('dashboardNew.planExecution.totalPlansDesc') }}</p>
        </div>
        <!-- 待执行 -->
        <div class="relative bg-gradient-to-br from-amber-50 to-amber-100/50 dark:from-amber-900/20 dark:to-amber-800/10 rounded-xl p-5 border border-amber-100 dark:border-amber-800/30 overflow-hidden">
          <div class="absolute -right-3 -top-3 text-amber-200 dark:text-amber-800/30 material-symbols-outlined text-[60px] opacity-30 pointer-events-none">pending_actions</div>
          <p class="text-[11px] font-bold text-amber-500 dark:text-amber-400 uppercase tracking-wider mb-2">{{ t('dashboardNew.planExecution.pending') }}</p>
          <p class="text-3xl font-black text-slate-800 dark:text-white">{{ pendingPlans.length }}</p>
          <p class="text-[11px] text-slate-500 mt-1">{{ t('dashboardNew.planExecution.pendingDesc') }}</p>
        </div>
        <!-- 已完成 -->
        <div class="relative bg-gradient-to-br from-emerald-50 to-emerald-100/50 dark:from-emerald-900/20 dark:to-emerald-800/10 rounded-xl p-5 border border-emerald-100 dark:border-emerald-800/30 overflow-hidden">
          <div class="absolute -right-3 -top-3 text-emerald-200 dark:text-emerald-800/30 material-symbols-outlined text-[60px] opacity-30 pointer-events-none">task_alt</div>
          <p class="text-[11px] font-bold text-emerald-500 dark:text-emerald-400 uppercase tracking-wider mb-2">{{ t('dashboardNew.planExecution.completed') }}</p>
          <p class="text-3xl font-black text-slate-800 dark:text-white">{{ completedPlans.length }}</p>
          <p class="text-[11px] text-slate-500 mt-1">{{ t('dashboardNew.planExecution.completedDesc') }}</p>
        </div>
        <!-- 完成率 -->
        <div class="relative bg-gradient-to-br from-purple-50 to-purple-100/50 dark:from-purple-900/20 dark:to-purple-800/10 rounded-xl p-5 border border-purple-100 dark:border-purple-800/30 overflow-hidden">
          <div class="absolute -right-3 -top-3 text-purple-200 dark:text-purple-800/30 material-symbols-outlined text-[60px] opacity-30 pointer-events-none">donut_large</div>
          <p class="text-[11px] font-bold text-purple-500 dark:text-purple-400 uppercase tracking-wider mb-2">{{ t('dashboardNew.planExecution.rate') }}</p>
          <p class="text-3xl font-black text-slate-800 dark:text-white">{{ allPlans.length > 0 ? Math.round(completedPlans.length / allPlans.length * 100) : 0 }}<span class="text-lg font-medium text-slate-400 ml-0.5">%</span></p>
          <div class="w-full bg-slate-200 dark:bg-slate-700 rounded-full h-1.5 mt-2 overflow-hidden">
             <div class="h-1.5 rounded-full bg-gradient-to-r from-purple-500 to-pink-500 transition-all duration-700" :style="{ width: (allPlans.length > 0 ? (completedPlans.length / allPlans.length * 100) : 0) + '%' }"></div>
          </div>
        </div>
      </div>

      <!-- 按周期类型分布 -->
      <div class="mt-2">
        <h4 class="text-sm font-bold text-slate-600 dark:text-slate-300 mb-4 flex items-center gap-2">
           <span class="material-symbols-outlined text-[16px] text-slate-400">stacked_bar_chart</span> {{ t('dashboardNew.planExecution.distribution') }}
        </h4>
        <div class="space-y-4">
          <!-- 日计划 -->
          <div class="flex items-center gap-4">
            <div class="flex items-center gap-2 w-20 flex-shrink-0">
              <span class="w-3 h-3 rounded-full bg-emerald-400 flex-shrink-0"></span>
              <span class="text-sm font-bold text-slate-700 dark:text-slate-200">{{ t('dashboardNew.planExecution.daily') }}</span>
            </div>
            <div class="flex-1 bg-slate-100 dark:bg-slate-700 rounded-full h-7 overflow-hidden relative">
              <div class="h-full bg-gradient-to-r from-emerald-400 to-emerald-500 rounded-full transition-all duration-1000 flex items-center justify-end pr-3" 
                   :style="{ width: allPlans.length > 0 ? Math.max(8, allPlans.filter(p => p.title?.includes('【日计划】')).length / allPlans.length * 100) + '%' : '0%' }">
                <span class="text-[11px] font-black text-white drop-shadow-sm" v-if="allPlans.filter(p => p.title?.includes('【日计划】')).length > 0">{{ allPlans.filter(p => p.title?.includes('【日计划】')).length }}</span>
              </div>
            </div>
            <span class="text-xs font-bold text-slate-500 w-24 text-right">
              {{ t('dashboardNew.planExecution.pending') }}: {{ pendingPlans.filter(p => p.title?.includes('【日计划】')).length }} {{ t('dashboardNew.planExecution.pendingItems') }}
            </span>
          </div>
          <!-- 周计划 -->
          <div class="flex items-center gap-4">
            <div class="flex items-center gap-2 w-20 flex-shrink-0">
              <span class="w-3 h-3 rounded-full bg-blue-400 flex-shrink-0"></span>
              <span class="text-sm font-bold text-slate-700 dark:text-slate-200">{{ t('dashboardNew.planExecution.weekly') }}</span>
            </div>
            <div class="flex-1 bg-slate-100 dark:bg-slate-700 rounded-full h-7 overflow-hidden relative">
              <div class="h-full bg-gradient-to-r from-blue-400 to-blue-500 rounded-full transition-all duration-1000 flex items-center justify-end pr-3" 
                   :style="{ width: allPlans.length > 0 ? Math.max(8, allPlans.filter(p => p.title?.includes('【周计划】')).length / allPlans.length * 100) + '%' : '0%' }">
                <span class="text-[11px] font-black text-white drop-shadow-sm" v-if="allPlans.filter(p => p.title?.includes('【周计划】')).length > 0">{{ allPlans.filter(p => p.title?.includes('【周计划】')).length }}</span>
              </div>
            </div>
            <span class="text-xs font-bold text-slate-500 w-24 text-right">
              {{ t('dashboardNew.planExecution.pending') }}: {{ pendingPlans.filter(p => p.title?.includes('【周计划】')).length }} {{ t('dashboardNew.planExecution.pendingItems') }}
            </span>
          </div>
          <!-- 月计划 -->
          <div class="flex items-center gap-4">
            <div class="flex items-center gap-2 w-20 flex-shrink-0">
              <span class="w-3 h-3 rounded-full bg-purple-400 flex-shrink-0"></span>
              <span class="text-sm font-bold text-slate-700 dark:text-slate-200">{{ t('dashboardNew.planExecution.monthly') }}</span>
            </div>
            <div class="flex-1 bg-slate-100 dark:bg-slate-700 rounded-full h-7 overflow-hidden relative">
              <div class="h-full bg-gradient-to-r from-purple-400 to-purple-500 rounded-full transition-all duration-1000 flex items-center justify-end pr-3" 
                   :style="{ width: allPlans.length > 0 ? Math.max(8, allPlans.filter(p => p.title?.includes('【月计划】')).length / allPlans.length * 100) + '%' : '0%' }">
                <span class="text-[11px] font-black text-white drop-shadow-sm" v-if="allPlans.filter(p => p.title?.includes('【月计划】')).length > 0">{{ allPlans.filter(p => p.title?.includes('【月计划】')).length }}</span>
              </div>
            </div>
            <span class="text-xs font-bold text-slate-500 w-24 text-right">
              {{ t('dashboardNew.planExecution.pending') }}: {{ pendingPlans.filter(p => p.title?.includes('【月计划】')).length }} {{ t('dashboardNew.planExecution.pendingItems') }}
            </span>
          </div>
          <!-- 年计划 -->
          <div class="flex items-center gap-4">
            <div class="flex items-center gap-2 w-20 flex-shrink-0">
              <span class="w-3 h-3 rounded-full bg-amber-400 flex-shrink-0"></span>
              <span class="text-sm font-bold text-slate-700 dark:text-slate-200">{{ t('dashboardNew.planExecution.yearly') }}</span>
            </div>
            <div class="flex-1 bg-slate-100 dark:bg-slate-700 rounded-full h-7 overflow-hidden relative">
              <div class="h-full bg-gradient-to-r from-amber-400 to-amber-500 rounded-full transition-all duration-1000 flex items-center justify-end pr-3" 
                   :style="{ width: allPlans.length > 0 ? Math.max(8, allPlans.filter(p => p.title?.includes('【年计划】')).length / allPlans.length * 100) + '%' : '0%' }">
                <span class="text-[11px] font-black text-white drop-shadow-sm" v-if="allPlans.filter(p => p.title?.includes('【年计划】')).length > 0">{{ allPlans.filter(p => p.title?.includes('【年计划】')).length }}</span>
              </div>
            </div>
            <span class="text-xs font-bold text-slate-500 w-24 text-right">
              {{ t('dashboardNew.planExecution.pending') }}: {{ pendingPlans.filter(p => p.title?.includes('【年计划】')).length }} {{ t('dashboardNew.planExecution.pendingItems') }}
            </span>
          </div>
        </div>
      </div>
    </div>

    <!-- Secondary Charts Grid -->
    <div class="grid grid-cols-1 lg:grid-cols-2 gap-4 px-4">
      <!-- Bar Chart: Risk Factors -->
      <div 
        class="bg-white dark:bg-slate-800 rounded-xl border border-slate-100 dark:border-slate-700 shadow-sm p-6 flex flex-col"
        :class="{ 'animate-fade-up': visibleSections.has('risk-bars') }"
        data-animate="risk-bars"
      >
        <div class="flex justify-between items-start mb-6">
          <div>
            <h3 class="text-text-main dark:text-white text-lg font-bold">{{ t('dashboardNew.riskAnalysis.title') }}</h3>
            <p class="text-text-sub dark:text-slate-400 text-sm">{{ t('dashboardNew.riskAnalysis.subtitle') }}</p>
          </div>
          <button class="p-2 hover:bg-slate-50 dark:hover:bg-slate-700 rounded-full text-text-sub dark:text-slate-400 transition-colors">
            <span class="material-symbols-outlined">more_horiz</span>
          </button>
        </div>
        
        <div class="flex-1 flex flex-col justify-end gap-4">
          <div 
            v-for="(factor, index) in riskFactors" 
            :key="factor.key" 
            class="group cursor-pointer"
            @mouseenter="hoveredRiskFactor = factor.key"
            @mouseleave="hoveredRiskFactor = null"
          >
            <div class="flex justify-between text-sm mb-1">
              <span class="font-medium text-text-main dark:text-white group-hover:text-primary transition-colors">{{ factor.label }}</span>
              <div class="flex items-center gap-2">
                <span 
                  v-if="hoveredRiskFactor === factor.key" 
                  class="text-xs font-bold text-primary animate-fade-in"
                >
                  {{ factor.value }}%
                </span>
                <span class="font-bold text-xs px-2 py-0.5 rounded transition-transform group-hover:scale-105" :class="factor.statusClass">{{ factor.statusText }}</span>
              </div>
            </div>
            <div class="w-full h-3 bg-slate-100 dark:bg-slate-700 rounded-full overflow-hidden relative group-hover:h-4 transition-all">
              <div 
                class="h-full rounded-full transition-all duration-700 ease-out" 
                :class="[factor.barClass, { 'brightness-110': hoveredRiskFactor === factor.key }]" 
                :style="{ width: riskBarsAnimated ? factor.value + '%' : '0%', transitionDelay: (index * 150) + 'ms' }"
              ></div>
              <div v-if="factor.key === 'sleep'" class="absolute top-0 bottom-0 w-0.5 bg-slate-400 left-[50%] opacity-50"></div>
            </div>
            <p v-if="factor.note" class="text-[10px] text-text-sub dark:text-slate-400 mt-1">{{ factor.note }}</p>
          </div>
        </div>
      </div>

      <!-- Pie Chart: Lifestyle Breakdown -->
      <div 
        class="bg-white dark:bg-slate-800 rounded-xl border border-slate-100 dark:border-slate-700 shadow-sm p-6 flex flex-col"
        :class="{ 'animate-fade-up': visibleSections.has('donut') }"
        data-animate="donut"
      >
        <div class="flex justify-between items-start mb-2">
          <div>
            <h3 class="text-text-main dark:text-white text-lg font-bold">{{ t('dashboardNew.lifeFactorsChart.title') }}</h3>
            <p class="text-text-sub dark:text-slate-400 text-sm">{{ t('dashboardNew.lifeFactorsChart.subtitle') }}</p>
          </div>
          <span class="material-symbols-outlined text-text-sub dark:text-slate-400">pie_chart</span>
        </div>
        
        <div class="flex flex-col sm:flex-row items-center justify-center gap-8 flex-1">
          <!-- CSS Donut Chart with Animation -->
          <div 
            class="relative size-48 rounded-full donut-chart transition-transform duration-300"
            :class="{ 'donut-animate': donutAnimated, 'scale-105': hoveredLifeFactor !== null }"
            :style="{
              background: donutAnimated 
                ? `conic-gradient(
                    ${hoveredLifeFactor === 'lifestyle' ? '#1e6fc2' : '#2b8cee'} 0% 40%, 
                    ${hoveredLifeFactor === 'genetics' ? '#4a9af0' : '#6ab0f3'} 40% 65%, 
                    ${hoveredLifeFactor === 'environment' ? '#22c55e' : '#34d399'} 65% 85%, 
                    ${hoveredLifeFactor === 'healthcare' ? '#ec4899' : '#f472b6'} 85% 100%
                  )`
                : 'conic-gradient(#e2e8f0 0% 100%)'
            }"
          >
            <div class="absolute inset-4 bg-white dark:bg-slate-800 rounded-full flex items-center justify-center flex-col shadow-inner">
              <span class="text-3xl font-bold text-text-main dark:text-white">
                {{ hoveredLifeFactor ? lifeFactors.find(f => f.key === hoveredLifeFactor)?.value + '%' : '100%' }}
              </span>
              <span class="text-xs text-text-sub dark:text-slate-400">
                {{ hoveredLifeFactor ? lifeFactors.find(f => f.key === hoveredLifeFactor)?.label : t('dashboardNew.lifeFactorsChart.totalFactors') }}
              </span>
            </div>
          </div>
          
          <!-- Legend with Hover -->
          <div class="flex flex-col gap-3 w-full sm:w-auto">
            <div 
              v-for="factor in lifeFactors" 
              :key="factor.key" 
              class="flex items-center gap-3 cursor-pointer p-2 -m-2 rounded-lg transition-all hover:bg-slate-50 dark:hover:bg-slate-700"
              :class="{ 'bg-slate-50 dark:bg-slate-700': hoveredLifeFactor === factor.key }"
              @mouseenter="hoveredLifeFactor = factor.key"
              @mouseleave="hoveredLifeFactor = null"
            >
              <div 
                class="size-3 rounded-full transition-transform" 
                :class="[factor.color, { 'scale-150': hoveredLifeFactor === factor.key }]"
              ></div>
              <span 
                class="text-sm font-medium text-text-main dark:text-white transition-colors"
                :class="{ 'text-primary': hoveredLifeFactor === factor.key }"
              >
                {{ factor.label }} ({{ factor.value }}%)
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Actionable Insights -->
    <div class="px-4" data-animate="suggestions">
      <h3 class="text-text-main dark:text-white text-lg font-bold mb-3">{{ t('dashboardNew.suggestions.title') }}</h3>
      <div class="grid grid-cols-1 md:grid-cols-2 gap-2">
        <div 
          v-for="(suggestion, index) in healthSuggestions" 
          :key="suggestion.title"
          class="border rounded-lg px-4 py-3 transition-all duration-300 cursor-pointer group hover:shadow-md"
          :class="[suggestion.bgClass, { 'animate-fade-up': visibleSections.has('suggestions') }]"
          :style="{ animationDelay: (index * 80) + 'ms' }"
        >
          <div class="flex items-center gap-3">
            <div class="bg-white dark:bg-slate-700 p-1.5 rounded-md shadow-sm group-hover:scale-105 transition-transform" :class="suggestion.iconClass">
              <span class="material-symbols-outlined text-xl">{{ suggestion.icon }}</span>
            </div>
            <div class="flex-1 min-w-0">
              <div class="flex items-center gap-2">
                <h4 class="font-bold text-text-main dark:text-white text-sm group-hover:text-primary transition-colors">{{ suggestion.title }}</h4>
                <span v-if="suggestion.impact" class="text-xs font-medium text-success bg-green-50 dark:bg-green-900/30 px-1.5 py-0.5 rounded">{{ suggestion.impact }}岁</span>
              </div>
              <p class="text-text-sub dark:text-slate-400 text-xs leading-relaxed truncate" :class="{ 'line-through text-slate-300': suggestion.isCompleted }">{{ suggestion.description }}</p>
              <div v-if="suggestion.isCompleted" class="mt-2 text-[10px] text-green-600 font-bold tracking-wide">已攻克该风险目标！</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 我的健康计划 (My Health Plans) -->
    <div v-if="sortedPendingPlans.length > 0" class="px-4" data-animate="plans">
      <h3 class="text-text-main dark:text-white text-lg font-bold mb-3 flex items-center justify-between">
        <span class="flex items-center gap-2"><span class="material-symbols-outlined text-primary text-xl">account_tree</span> 正在进行的健康目标体系</span>
      </h3>
      <div class="flex flex-col gap-4">
        <div 
          v-for="plan in sortedPendingPlans" 
          :key="plan.id"
          class="bg-white dark:bg-slate-800 rounded-xl border border-slate-200 dark:border-slate-700 shadow-[0_2px_10px_rgba(0,0,0,0.03)] p-5 hover:shadow-md hover:border-blue-200 transition-all relative overflow-hidden flex flex-col gap-4"
        >
           <!-- 左边标色识别条 -->
           <div class="absolute left-0 top-0 bottom-0 w-1.5" :class="parsePlan(plan).type === '日计划' ? 'bg-emerald-400' : parsePlan(plan).type === '周计划' ? 'bg-blue-400' : parsePlan(plan).type === '月计划' ? 'bg-purple-400' : parsePlan(plan).type === '年计划' ? 'bg-amber-400' : 'bg-slate-400'"></div>
           
           <div class="pl-2">
             <div class="flex items-center justify-between mb-3">
                <div class="flex items-center gap-3">
                   <span v-if="parsePlan(plan).type" class="px-2.5 py-0.5 rounded text-xs font-bold tracking-wider whitespace-nowrap" :class="parsePlan(plan).typeColor">{{ parsePlan(plan).type }}</span>
                   <h4 class="font-bold text-slate-800 dark:text-white text-[16px] leading-snug">{{ parsePlan(plan).cleanTitle }}</h4>
                </div>
             </div>
             
             <!-- Has Subtasks -->
             <div v-if="parsePlan(plan).subtasks.length > 0" class="mt-4 space-y-2.5 bg-slate-50 dark:bg-slate-900/30 rounded-xl p-4 border border-slate-100 dark:border-slate-700/50">
                <div class="flex flex-col gap-2">
                   <!-- Progress bar -->
                   <div class="flex items-center justify-between text-[11px] text-slate-500 mb-2 font-bold px-1 uppercase tracking-wider">
                      <span>子任务进度 / SUB-TASKS PROGRESS</span>
                      <span :class="canComplete(plan.id!, parsePlan(plan).subtasks.length) ? 'text-green-500' : 'text-blue-500'">
                         {{ subtaskProgress[plan.id!]?.length || 0 }} / {{ parsePlan(plan).subtasks.length }}
                      </span>
                   </div>
                   <div class="w-full bg-slate-200 dark:bg-slate-700 rounded-full h-1.5 mb-3 overflow-hidden">
                      <div class="h-1.5 rounded-full transition-all duration-500" 
                           :class="canComplete(plan.id!, parsePlan(plan).subtasks.length) ? 'bg-green-500' : 'bg-blue-500'" 
                           :style="{ width: ((subtaskProgress[plan.id!]?.length || 0) / parsePlan(plan).subtasks.length) * 100 + '%' }"></div>
                   </div>

                   <!-- Subtask check items -->
                   <div v-for="(task, idx) in parsePlan(plan).subtasks" :key="idx" 
                        @click="toggleSubtask(plan.id!, idx)"
                        class="flex items-start gap-3.5 p-2.5 rounded-lg hover:bg-white dark:hover:bg-slate-800 cursor-pointer transition-all border border-transparent hover:border-slate-200 dark:hover:border-slate-700/50 hover:shadow-sm group mt-1"
                        :class="isSubtaskChecked(plan.id!, idx) ? 'opacity-60 bg-white dark:bg-slate-800' : ''">
                      
                      <div class="mt-0.5 w-5 h-5 flex-shrink-0 rounded border flex items-center justify-center transition-all duration-300"
                              :class="isSubtaskChecked(plan.id!, idx) ? 'bg-primary border-primary text-white scale-110 shadow-sm shadow-blue-500/30' : 'border-slate-300 dark:border-slate-600 bg-slate-100 dark:bg-slate-700 text-transparent group-hover:border-primary'">
                         <span class="material-symbols-outlined text-[14px]">check</span>
                      </div>
                      
                      <span class="text-[14px] font-medium transition-all duration-300 leading-relaxed"
                            :class="isSubtaskChecked(plan.id!, idx) ? 'text-slate-400 line-through' : 'text-slate-700 dark:text-slate-200 group-hover:text-blue-700 dark:group-hover:text-blue-300'">
                         {{ task }}
                      </span>
                   </div>
                </div>
             </div>
             
             <!-- No Subtasks (Fallback) -->
             <p v-else class="text-slate-600 dark:text-slate-400 text-[14px] leading-relaxed pt-2">{{ plan.description }}</p>
           </div>
           
           <div class="pl-2 pt-3 border-t border-slate-100 dark:border-slate-700 mt-2 flex justify-between items-center">
              <span class="text-[11px] font-medium text-slate-400"><span class="mr-1">发布时间:</span> {{ plan.createTime ? dayjs(plan.createTime).format('YYYY-MM-DD HH:mm') : '刚刚' }}</span>
              <button @click="markPlanCompleteWrapper(plan)" 
                      :disabled="!canComplete(plan.id!, parsePlan(plan).subtasks.length)"
                      class="text-sm px-5 py-2.5 rounded-xl font-bold transition-all duration-300 flex items-center gap-1.5"
                      :class="canComplete(plan.id!, parsePlan(plan).subtasks.length) ? 'bg-gradient-to-r from-emerald-500 to-green-500 text-white hover:shadow-lg hover:-translate-y-0.5 ring-2 ring-green-100 dark:ring-green-900/30' : 'bg-slate-100 text-slate-400 dark:bg-slate-800 dark:text-slate-500 cursor-not-allowed'">
                 <span class="material-symbols-outlined text-[18px]">{{ canComplete(plan.id!, parsePlan(plan).subtasks.length) ? 'task_alt' : 'hourglass_empty' }}</span> 
                 {{ canComplete(plan.id!, parsePlan(plan).subtasks.length) ? '标记计划完成' : '完成全部子任务后即可完成计划' }}
              </button>
           </div>
        </div>
      </div>
    </div>

    <!-- Footer Spacer -->
    <div class="h-10"></div>
    </template>
  </div>
</template>


<style scoped>
/* Fade up animation - 可重复播放 */
@keyframes fadeUp {
  0% {
    opacity: 0;
    transform: translateY(30px);
  }
  100% {
    opacity: 1;
    transform: translateY(0);
  }
}

.animate-fade-up {
  animation: fadeUp 0.7s ease-out both;
}

/* Fade in animation */
@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

.animate-fade-in {
  animation: fadeIn 0.3s ease-out both;
}

/* Progress bar animation - 使用 transition 实现可重复 */
.progress-bar-animate {
  transition: width 1.2s cubic-bezier(0.25, 0.46, 0.45, 0.94);
}

/* Icon bounce on hover */
.stat-card:hover .icon-bounce {
  animation: iconBounce 0.6s ease-out;
}

@keyframes iconBounce {
  0%, 100% { transform: translateY(0) scale(1); }
  30% { transform: translateY(-6px) scale(1.1); }
  50% { transform: translateY(-3px) scale(1.05); }
}

/* Tag pop animation */
.tag-pop {
  animation: tagPop 0.5s ease-out both;
}

@keyframes tagPop {
  0% {
    opacity: 0;
    transform: scale(0.6);
  }
  60% {
    transform: scale(1.15);
  }
  100% {
    opacity: 1;
    transform: scale(1);
  }
}

/* Chart line draw animation - 使用 transition 实现可重复 */
.chart-line-animate {
  transition: stroke-dashoffset 2s cubic-bezier(0.4, 0, 0.2, 1);
}

/* Chart area fade in - 可重复 */
@keyframes areaFadeIn {
  0% {
    opacity: 0;
    transform: scaleY(0);
    transform-origin: bottom;
  }
  100% {
    opacity: 1;
    transform: scaleY(1);
  }
}

.chart-area-animate {
  animation: areaFadeIn 1.2s ease-out both;
}

/* Chart point animation - 可重复 */
@keyframes pointPop {
  0% {
    opacity: 0;
    transform: scale(0);
  }
  60% {
    transform: scale(1.3);
  }
  100% {
    opacity: 1;
    transform: scale(1);
  }
}

.chart-point-animate {
  animation: pointPop 0.5s ease-out both;
}

/* Tooltip animation */
@keyframes tooltipFadeIn {
  from {
    opacity: 0;
    transform: translateY(8px) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

.tooltip-animate {
  animation: tooltipFadeIn 0.25s ease-out both;
}

/* Donut chart animation - 可重复 */
@keyframes donutSpin {
  0% {
    transform: rotate(-180deg) scale(0.8);
    opacity: 0;
  }
  100% {
    transform: rotate(0deg) scale(1);
    opacity: 1;
  }
}

.donut-chart {
  transition: background 0.5s ease-out, transform 0.3s ease;
}

.donut-animate {
  animation: donutSpin 1s cubic-bezier(0.34, 1.56, 0.64, 1) both;
}

/* Counter value animation */
.counter-value {
  transition: transform 0.3s ease;
}

.stat-card:hover .counter-value {
  transform: scale(1.03);
}

/* Smooth transitions for interactive elements */
.stat-card {
  will-change: transform, box-shadow;
}

/* Risk bar hover effect */
.group:hover .brightness-110 {
  filter: brightness(1.15);
}

/* 数据点脉冲效果 */
@keyframes pulse {
  0%, 100% {
    box-shadow: 0 0 0 0 rgba(43, 140, 238, 0.4);
  }
  50% {
    box-shadow: 0 0 0 8px rgba(43, 140, 238, 0);
  }
}

/* 卡片入场动画增强 */
.stat-card {
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.stat-card:hover {
  transform: translateY(-4px);
}
</style>
