<script setup lang="ts">
import { ref, onMounted, reactive, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { dataApi, type PersonalHealthData } from '@/api/data'
import { aiApi } from '@/api/ai'
import { useUserStore } from '@/stores/user'

const { t } = useI18n()
const userStore = useUserStore()
const loading = ref(false)
const insightLoading = ref(false)
const insightText = ref('')
const insightError = ref('')
const showModal = ref(false)
const dataList = ref<PersonalHealthData[]>([])
const trendData = ref<PersonalHealthData[]>([])
const latestData = ref<PersonalHealthData | null>(null)
const previousData = ref<PersonalHealthData | null>(null)
const selectedChartMetric = ref<'weight' | 'bmi' | 'heartRate'>('weight')
const insightRequestId = ref(0)

const pagination = ref({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

const form = reactive({
  recordDate: new Date().toISOString().split('T')[0],
  height: null as number | null,
  weight: null as number | null,
  systolicPressure: null as number | null,
  diastolicPressure: null as number | null,
  heartRate: null as number | null,
  bloodSugar: null as number | null,
  smoking: 0,
  drinking: 0,
  exerciseFrequency: 'occasionally',
  sleepHours: null as number | null,
  sleepQuality: 'normal',
  stressLevel: 50
})

onMounted(() => {
  loadAllData()
})

async function loadAllData() {
  loading.value = true
  await Promise.all([loadData(), loadTrend()])
  await refreshInsight()
  loading.value = false
}

async function loadData() {
  try {
    const res = await dataApi.getPersonalPage({
      pageNum: pagination.value.pageNum,
      pageSize: pagination.value.pageSize
    })
    if (res.code === 200 && res.data) {
      dataList.value = res.data.records || []
      pagination.value.total = res.data.totalRow || 0
      
      if (dataList.value.length > 0) {
        latestData.value = dataList.value[0]
        if (dataList.value.length > 1) {
          previousData.value = dataList.value[1]
        }
      }
    }
  } catch (error) {
    console.error('Failed to load page data:', error)
  }
}

async function loadTrend() {
  try {
    const res = await dataApi.getPersonalTrend(30)
    if (res.code === 200 && res.data) {
      trendData.value = res.data // 移除 reverse()，保持原始顺序（最新的在前）
    }
  } catch (error) {
    console.error('Failed to load trend data:', error)
  }
}

async function handleSave() {
  try {
    const res = await dataApi.savePersonalData({
      ...form,
      height: form.height ?? undefined,
      weight: form.weight ?? undefined,
      systolicPressure: form.systolicPressure ?? undefined,
      diastolicPressure: form.diastolicPressure ?? undefined,
      heartRate: form.heartRate ?? undefined,
      bloodSugar: form.bloodSugar ?? undefined,
      sleepHours: form.sleepHours ?? undefined
    })
    if (res.code === 200) {
      showModal.value = false
      loadAllData()
      resetForm()
    }
  } catch (error) {
    console.error('Failed to save:', error)
  }
}

function resetForm() {
  Object.assign(form, {
    recordDate: new Date().toISOString().split('T')[0],
    height: null,
    weight: null,
    systolicPressure: null,
    diastolicPressure: null,
    heartRate: null,
    bloodSugar: null,
    smoking: 0,
    drinking: 0,
    exerciseFrequency: 'occasionally',
    sleepHours: null,
    sleepQuality: 'normal',
    stressLevel: 50
  })
}

async function handleDelete(id: number) {
  if (!confirm(t('common.confirm') + '?')) return
  try {
    const res = await dataApi.deletePersonalData(id)
    if (res.code === 200) {
      loadAllData()
    }
  } catch (error) {
    console.error('Failed to delete:', error)
  }
}

const getTrendInfo = (current?: number, previous?: number) => {
  if (current === undefined || previous === undefined) return null
  const diff = current - previous
  const percent = previous !== 0 ? (diff / previous) * 100 : 0
  return {
    diff: diff.toFixed(1),
    percent: Math.abs(percent).toFixed(1),
    isUp: diff > 0,
    isDown: diff < 0,
    isStable: diff === 0
  }
}

// 图表计算
const chartPoints = computed(() => {
  const data = trendData.value
  const width = 800
  const height = 150
  const padding = 20
  if (data.length === 0) return []
  
  const values = data.map(d => (d as any)[selectedChartMetric.value] || 0)
  const minVal = Math.min(...values) * 0.95
  const maxVal = Math.max(...values) * 1.05
  const range = maxVal - minVal || 1
  
  return data.map((item, index) => {
    const x = (index / (data.length - 1 || 1)) * (width - padding * 2) + padding
    const val = (item as any)[selectedChartMetric.value] || 0
    const y = height - ((val - minVal) / range) * (height - padding * 2) - padding
    return { x, y, value: val, date: item.recordDate }
  })
})

const chartPath = computed(() => {
  const points = chartPoints.value
  if (points.length < 2) return ''
  let path = `M ${points[0].x},${points[0].y}`
  for (let i = 1; i < points.length; i++) {
    const prev = points[i - 1]
    const curr = points[i]
    const cpx = (prev.x + curr.x) / 2
    path += ` Q ${cpx},${prev.y} ${cpx},${(prev.y + curr.y) / 2} T ${curr.x},${curr.y}`
  }
  return path
})

const formatDate = (dateStr: string) => {
  if (!dateStr) return '--'
  const d = new Date(dateStr)
  const now = new Date()
  const isToday = d.toDateString() === now.toDateString()
  if (isToday) return t('common.today')
  return dateStr.split('T')[0]
}

const formatDateTime = (dateStr: string) => {
  if (!dateStr) return '--'
  const d = new Date(dateStr)
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const hours = String(d.getHours()).padStart(2, '0')
  const minutes = String(d.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}`
}

function getBmiStatus(bmi: number): { text: string; class: string } {
  if (bmi < 18.5) return { text: t('prediction.bmiStatus.underweight'), class: 'bg-orange-100 text-orange-700 dark:bg-orange-900/30 dark:text-orange-400' }
  if (bmi < 24) return { text: t('prediction.bmiStatus.normal'), class: 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-400' }
  if (bmi < 28) return { text: t('prediction.bmiStatus.overweight'), class: 'bg-orange-100 text-orange-700 dark:bg-orange-900/30 dark:text-orange-400' }
  return { text: t('prediction.bmiStatus.obese'), class: 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-400' }
}

function getMetricLabel(metric: 'weight' | 'bmi' | 'heartRate') {
  return t(`personalHealth.${metric}`)
}

function getMetricUnit(metric: 'weight' | 'bmi' | 'heartRate') {
  if (metric === 'weight') return 'kg'
  if (metric === 'heartRate') return 'bpm'
  return ''
}

function formatMetricValue(value?: number | null, metric: 'weight' | 'bmi' | 'heartRate' = 'weight') {
  if (value === undefined || value === null) return '--'
  return metric === 'bmi' ? value.toFixed(1) : value.toFixed(0)
}

function buildInsightPrompt() {
  const metric = selectedChartMetric.value
  const label = getMetricLabel(metric)
  const unit = getMetricUnit(metric)
  const latestValue = latestData.value?.[metric]
  const previousValue = previousData.value?.[metric]
  const trendPreview = trendData.value.slice(0, 7).map(item => {
    const value = item[metric]
    return `${item.recordDate.split('T')[0]}=${value ?? '--'}${unit}`
  }).join('，')
  const diffText = latestValue !== undefined && latestValue !== null && previousValue !== undefined && previousValue !== null
    ? `最新值 ${formatMetricValue(latestValue, metric)}${unit}，较上一次变化 ${((latestValue || 0) - (previousValue || 0)).toFixed(metric === 'bmi' ? 1 : 0)}${unit}`
    : '暂无上一条数据可对比'

  return [
    '你是专业的健康数据分析助手，请基于以下个人健康数据，输出 2-4 句中文分析。',
    '不要使用标题、表格、列表或免责声明，只输出适合卡片展示的简洁结论和建议。',
    `当前分析指标：${label}`,
    `用户最新数据：${diffText}`,
    `最近趋势：${trendPreview || '暂无趋势数据'}`
  ].join('\n')
}

async function refreshInsight() {
  if (!latestData.value) {
    insightText.value = t('personalHealth.noDataInsight')
    insightError.value = ''
    return
  }

  const requestId = ++insightRequestId.value
  insightLoading.value = true
  insightError.value = ''

  try {
    const res = await aiApi.insight({
      question: buildInsightPrompt(),
      userId: userStore.userInfo?.id ? String(userStore.userInfo.id) : '0',
      lang: localStorage.getItem('locale') || 'zh-CN'
    })

    if (requestId !== insightRequestId.value) return
    insightText.value = res.code === 200 && res.data ? res.data : t('personalHealth.analysisFallback')
  } catch (error) {
    if (requestId !== insightRequestId.value) return
    insightError.value = t('personalHealth.analysisError')
    insightText.value = t('personalHealth.analysisFallback')
    console.error('Failed to load insight:', error)
  } finally {
    if (requestId === insightRequestId.value) {
      insightLoading.value = false
    }
  }
}

watch(selectedChartMetric, () => {
  refreshInsight()
})
</script>

<template>
  <div class="flex flex-col gap-8 pb-20">
    <!-- Page Header -->
    <div class="flex flex-wrap justify-between items-end gap-4 p-4 animate-fade-in relative z-10">
      <div class="flex flex-col gap-2">
        <div class="flex items-center gap-2 mb-1">
          <span class="px-3 py-1 rounded-full bg-primary/10 text-primary text-[10px] font-bold uppercase tracking-widest leading-none">{{ t('personalHealth.insightTitle') }}</span>
        </div>
        <h1 class="text-text-main dark:text-white text-4xl font-black leading-tight tracking-tight">
          {{ t('personalHealth.title') }}
        </h1>
        <p class="text-text-sub dark:text-slate-400 text-base font-normal leading-normal max-w-xl">
          {{ t('personalHealth.subtitle') }}
        </p>
      </div>
      <div class="flex items-center gap-3">
        <button 
          @click="showModal = true" 
          class="flex items-center gap-2 px-6 py-4 bg-primary text-white rounded-2xl hover:bg-primary/90 transition-all duration-300 hover:shadow-xl hover:shadow-primary/20 hover:-translate-y-1 font-bold"
        >
          <span class="material-symbols-outlined text-xl">add_circle</span>
          {{ t('personalHealth.addRecord') }}
        </button>
      </div>
    </div>

    <!-- Loading State -->
    <div v-if="loading && dataList.length === 0" class="flex items-center justify-center min-h-[400px]">
      <div class="flex flex-col items-center gap-4">
        <div class="animate-spin rounded-full h-12 w-12 border-4 border-primary border-t-transparent"></div>
        <p class="text-text-sub dark:text-slate-400 font-bold uppercase tracking-widest text-xs">{{ t('common.loading') }}</p>
      </div>
    </div>

    <template v-else>
      <!-- Health Cockpit Overview -->
      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6 px-4 animate-fade-up">
        <!-- BMI Gauge Card -->
        <div class="glass-card p-6 flex flex-col gap-4">
          <div class="flex justify-between items-start">
            <div class="flex flex-col gap-1">
              <span class="text-xs font-bold text-slate-400 uppercase tracking-widest">{{ t('prediction.bmi') }}</span>
              <div class="flex items-baseline gap-2">
                <span class="text-3xl font-black text-text-main dark:text-white">{{ latestData?.bmi?.toFixed(1) || '--' }}</span>
                <span v-if="latestData?.bmi" class="px-2 py-0.5 rounded-full text-[10px] font-bold" :class="getBmiStatus(latestData.bmi).class">
                  {{ getBmiStatus(latestData.bmi).text }}
                </span>
              </div>
            </div>
            <div class="size-12 rounded-2xl bg-emerald-50 dark:bg-emerald-900/20 flex items-center justify-center text-emerald-500">
              <span class="material-symbols-outlined text-2xl">scale</span>
            </div>
          </div>
          <div class="relative h-2 w-full bg-slate-100 dark:bg-slate-700 rounded-full mt-2 overflow-hidden">
            <div class="absolute inset-0 flex">
              <div class="h-full w-[45%] border-r border-white/20"></div>
              <div class="h-full w-[25%] border-r border-white/20 bg-emerald-500/10"></div>
              <div class="h-full w-[15%] border-r border-white/20 bg-orange-500/10"></div>
            </div>
            <div 
              class="absolute top-0 bottom-0 w-1 bg-primary rounded-full transition-all duration-1000 shadow-[0_0_8px_rgba(var(--color-primary),0.8)]"
              :style="{ left: (latestData?.bmi ? Math.min(100, Math.max(0, (latestData.bmi - 15) / 15 * 100)) : 0) + '%' }"
            ></div>
          </div>
        </div>

        <!-- Weight Trend Card -->
        <div class="glass-card p-6 flex flex-col gap-4">
          <div class="flex justify-between items-start">
            <div class="flex flex-col gap-1">
              <span class="text-xs font-bold text-slate-400 uppercase tracking-widest">{{ t('personalHealth.weight') }} (kg)</span>
              <div class="flex items-baseline gap-2">
                <span class="text-3xl font-black text-text-main dark:text-white">{{ latestData?.weight || '--' }}</span>
                <div v-if="latestData && previousData" class="flex items-center text-[11px] font-bold" 
                     :class="getTrendInfo(latestData.weight, previousData.weight)?.isDown ? 'text-emerald-500' : 'text-rose-500'">
                  <span class="material-symbols-outlined text-sm">
                    {{ getTrendInfo(latestData.weight, previousData.weight)?.isUp ? 'trending_up' : 'trending_down' }}
                  </span>
                  {{ getTrendInfo(latestData.weight, previousData.weight)?.diff }}
                </div>
              </div>
            </div>
            <div class="size-12 rounded-2xl bg-blue-50 dark:bg-blue-900/20 flex items-center justify-center text-blue-500">
              <span class="material-symbols-outlined text-2xl">monitor_weight</span>
            </div>
          </div>
          <p class="text-xs text-text-sub dark:text-slate-500 font-medium">{{ t('personalHealth.lastRecordOn') }} {{ formatDate(previousData?.recordDate || '') }}</p>
        </div>

        <!-- Blood Pressure Card -->
        <div class="glass-card p-6 flex flex-col gap-4">
          <div class="flex justify-between items-start">
            <div class="flex flex-col gap-1">
              <span class="text-xs font-bold text-slate-400 uppercase tracking-widest">{{ t('prediction.bloodPressure') }}</span>
              <div class="flex items-baseline gap-2">
                <span class="text-3xl font-black text-text-main dark:text-white">
                  {{ latestData ? `${latestData.systolicPressure}/${latestData.diastolicPressure}` : '--/--' }}
                </span>
                <span v-if="latestData?.systolicPressure && latestData?.systolicPressure > 130" class="px-2 py-0.5 rounded-full bg-rose-50 dark:bg-rose-900/20 text-rose-500 text-[10px] font-bold">{{ t('personalHealth.elevated') }}</span>
              </div>
            </div>
            <div class="size-12 rounded-2xl bg-rose-50 dark:bg-rose-900/20 flex items-center justify-center text-rose-500">
              <span class="material-symbols-outlined text-2xl">vital_signs</span>
            </div>
          </div>
          <div class="flex gap-2">
             <div class="px-2 py-0.5 rounded text-[10px] font-bold bg-slate-100 dark:bg-slate-700 text-slate-500 uppercase">SYS: {{ latestData?.systolicPressure || '--' }}</div>
             <div class="px-2 py-0.5 rounded text-[10px] font-bold bg-slate-100 dark:bg-slate-700 text-slate-500 uppercase">DIA: {{ latestData?.diastolicPressure || '--' }}</div>
          </div>
        </div>

        <!-- AI Insight Card -->
        <div class="relative overflow-hidden p-6 rounded-3xl bg-gradient-to-br from-primary to-blue-600 shadow-xl shadow-primary/20 text-white flex flex-col justify-between">
          <div class="absolute -right-4 -top-4 opacity-10 blur-xl size-32 bg-white rounded-full"></div>
          <div class="flex flex-col gap-2 relative z-10">
            <div class="flex items-center justify-between gap-2">
              <div class="flex items-center gap-2">
                <span class="material-symbols-outlined text-sm">auto_awesome</span>
                <span class="text-[10px] font-black uppercase tracking-[0.2em]">{{ t('personalHealth.insightTitle') }}</span>
              </div>
              <span class="px-3 py-1 rounded-full bg-white/15 text-[10px] font-bold backdrop-blur-sm">
                {{ getMetricLabel(selectedChartMetric) }}
              </span>
            </div>
            <p v-if="insightLoading" class="text-sm font-bold opacity-80">{{ t('personalHealth.analysisLoading') }}</p>
            <p v-else class="text-sm font-bold leading-snug whitespace-pre-line">
              {{ insightText || t('personalHealth.analysisFallback') }}
            </p>
            <p v-if="insightError" class="text-[11px] font-medium opacity-80">{{ insightError }}</p>
          </div>
          <button @click="showModal = true" class="w-full mt-4 py-2 bg-white/20 hover:bg-white/30 backdrop-blur-md rounded-xl text-xs font-bold transition-all">{{ t('personalHealth.updateStats') }}</button>
        </div>
      </div>

      <!-- Trend Center -->
      <div class="mx-4 glass-card p-8 animate-fade-up" style="animation-delay: 100ms">
        <div class="flex flex-wrap justify-between items-center gap-4 mb-10">
          <div>
            <h3 class="text-xl font-black text-text-main dark:text-white flex items-center gap-2">
              <span class="material-symbols-outlined text-primary">analytics</span>
              {{ t('dashboardNew.analytics.title') }}
            </h3>
            <p class="text-text-sub dark:text-slate-500 text-sm mt-1">{{ t('personalHealth.trendSubtitle') }}</p>
          </div>
          <div class="flex bg-slate-100 dark:bg-slate-800 p-1.5 rounded-2xl gap-1">
            <button 
              v-for="m in (['weight', 'bmi', 'heartRate'] as const)"
              :key="m"
              @click="selectedChartMetric = m"
              class="px-5 py-2 rounded-xl text-xs font-bold transition-all duration-300"
              :class="selectedChartMetric === m ? 'bg-white dark:bg-slate-700 text-primary shadow-sm' : 'text-text-sub hover:text-text-main'"
            >
              {{ t(`personalHealth.${m}`) }}
            </button>
          </div>
        </div>

        <div class="relative h-[200px] w-full" v-if="trendData.length > 1">
          <svg viewBox="0 0 800 150" class="w-full h-full">
            <defs>
              <linearGradient id="chartGradient" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stop-color="var(--color-primary)" stop-opacity="0.2" />
                <stop offset="100%" stop-color="var(--color-primary)" stop-opacity="0" />
              </linearGradient>
            </defs>
            <line v-for="i in 4" :key="i" x1="0" :y1="30 * i" x2="800" :y2="30 * i" stroke="currentColor" class="text-slate-100 dark:text-slate-800" stroke-width="1" />
            <path :d="chartPath + ' L 800,150 L 0,150 Z'" fill="url(#chartGradient)" />
            <path :d="chartPath" fill="none" class="stroke-primary" stroke-width="4" stroke-linecap="round" stroke-linejoin="round" />
            <circle 
              v-for="(p, i) in chartPoints" 
              :key="i" 
              :cx="p.x" 
              :cy="p.y" 
              r="4" 
              class="fill-white dark:fill-slate-900 stroke-primary" 
              stroke-width="2" 
            />
          </svg>
          <div class="absolute inset-0 flex">
             <div v-for="(p, i) in chartPoints" :key="i" class="flex-1 group relative cursor-pointer">
                <div class="invisible group-hover:visible absolute bottom-full left-1/2 -translate-x-1/2 mb-2 p-3 bg-white dark:bg-slate-800 rounded-xl shadow-2xl border border-slate-100 dark:border-slate-700 z-20 min-w-[100px]">
                   <div class="text-[10px] font-bold text-slate-400 uppercase tracking-widest mb-1">{{ formatDate(p.date) }}</div>
                   <div class="text-lg font-black text-primary">{{ p.value }} <span class="text-xs font-medium text-slate-500">{{ selectedChartMetric === 'weight' ? 'kg' : selectedChartMetric === 'heartRate' ? 'bpm' : '' }}</span></div>
                </div>
             </div>
          </div>
        </div>
        <div v-else class="flex items-center justify-center h-[200px] bg-slate-50 dark:bg-slate-800/50 rounded-3xl border-2 border-dashed border-slate-200 dark:border-slate-700">
           <p class="text-text-sub dark:text-slate-500 text-sm italic font-medium">{{ t('personalHealth.noTrendData') }}</p>
        </div>
        
        <div class="flex justify-between mt-4 px-2">
           <span v-for="(p, i) in (chartPoints.length > 8 ? chartPoints.filter((_, idx)=> idx % 4 === 0) : chartPoints)" :key="i" class="text-[10px] font-bold text-slate-400 uppercase tracking-widest">{{ formatDate(p.date) }}</span>
        </div>
      </div>

      <!-- History Timeline -->
      <div class="px-4 space-y-6 animate-fade-up" style="animation-delay: 200ms">
        <div class="flex items-center justify-between mb-2">
           <h3 class="text-xl font-black text-text-main dark:text-white uppercase tracking-tight">{{ t('personalHealth.history') }}</h3>
           <div class="flex items-center gap-2">
              <span class="text-xs font-bold text-slate-400">{{ dataList.length }} {{ t('personalHealth.entriesTotal') }}</span>
           </div>
        </div>

        <div class="space-y-4">
           <div 
             v-for="(item, index) in dataList" 
             :key="item.id"
             class="group relative pl-8 pb-4"
           >
             <div class="absolute left-[7px] top-[14px] bottom-0 w-0.5 bg-slate-100 dark:bg-slate-800 group-last:bg-transparent"></div>
             <div 
               class="absolute left-0 top-[10px] size-4 rounded-full border-2 border-white dark:border-slate-900 transition-all duration-300 z-10"
               :class="index === 0 ? 'bg-primary ring-4 ring-primary/20 scale-110' : 'bg-slate-300 dark:bg-slate-700'"
             ></div>

             <div class="glass-card hover:bg-white/80 dark:hover:bg-slate-800/80 transition-all duration-300 p-5 group-hover:shadow-lg lg:flex items-center gap-8">
                <div class="w-full lg:w-40 flex-shrink-0 mb-4 lg:mb-0">
                   <div class="text-[10px] font-black text-primary uppercase tracking-[0.1em] mb-1">{{ formatDate(item.recordDate) }}</div>
                   <div class="text-lg font-bold text-text-main dark:text-white">{{ formatDateTime(item.recordDate) }}</div>
                </div>

                <div class="grid grid-cols-2 sm:grid-cols-4 gap-6 flex-1">
                   <div class="flex flex-col">
                      <span class="text-[10px] font-bold text-slate-400 uppercase tracking-widest mb-1">{{ t('personalHealth.weight') }}</span>
                      <div class="flex items-center gap-1">
                         <span class="text-lg font-bold text-text-main dark:text-white">{{ item.weight }}</span>
                         <span class="text-[10px] text-slate-400">kg</span>
                      </div>
                   </div>
                   <div class="flex flex-col">
                      <span class="text-[10px] font-bold text-slate-400 uppercase tracking-widest mb-1">{{ t('prediction.bmi') }}</span>
                      <div class="flex items-center gap-2">
                         <span class="text-lg font-bold text-text-main dark:text-white">{{ item.bmi?.toFixed(1) }}</span>
                         <span class="px-2 py-0.5 rounded text-[8px] font-black uppercase" :class="getBmiStatus(item.bmi || 0).class">{{ getBmiStatus(item.bmi || 0).text }}</span>
                      </div>
                   </div>
                   <div class="flex flex-col">
                      <span class="text-[10px] font-bold text-slate-400 uppercase tracking-widest mb-1">{{ t('prediction.bloodPressure') }}</span>
                      <span class="text-lg font-bold text-text-main dark:text-white">{{ item.systolicPressure }}/{{ item.diastolicPressure }}</span>
                   </div>
                   <div class="flex flex-col">
                      <span class="text-[10px] font-bold text-slate-400 uppercase tracking-widest mb-1">{{ t('personalHealth.heartRate') }}</span>
                      <div class="flex items-center gap-1">
                         <span class="text-lg font-bold text-text-main dark:text-white">{{ item.heartRate || '--' }}</span>
                         <span class="text-[10px] text-slate-400">bpm</span>
                      </div>
                   </div>
                </div>

                <div class="flex items-center gap-2 mt-4 lg:mt-0">
                   <button 
                     @click="handleDelete(item.id)"
                     class="size-10 rounded-xl flex items-center justify-center text-slate-300 hover:text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-900/20 transition-all"
                   >
                      <span class="material-symbols-outlined text-xl">delete</span>
                   </button>
                </div>
             </div>
           </div>
        </div>

        <div v-if="pagination.total > pagination.pageSize" class="flex justify-center pt-8">
           <div class="flex bg-white dark:bg-slate-800 rounded-2xl shadow-sm border border-slate-100 dark:border-slate-700 p-1">
              <button 
                class="px-4 py-2 rounded-xl hover:bg-slate-50 dark:hover:bg-slate-700 text-xs font-bold text-slate-500 disabled:opacity-30"
                :disabled="pagination.pageNum === 1"
                @click="pagination.pageNum--; loadData()"
              >{{ t('countryData.prevPage') }}</button>
              <div class="px-4 flex items-center text-xs font-black text-primary">{{ pagination.pageNum }} / {{ Math.ceil(pagination.total / pagination.pageSize) }}</div>
              <button 
                class="px-4 py-2 rounded-xl hover:bg-slate-50 dark:hover:bg-slate-700 text-xs font-bold text-slate-500 disabled:opacity-30"
                :disabled="pagination.pageNum >= Math.ceil(pagination.total / pagination.pageSize)"
                @click="pagination.pageNum++; loadData()"
              >{{ t('countryData.nextPage') }}</button>
           </div>
        </div>
      </div>
    </template>
    
    <!-- 录入弹窗 -->
    <div v-if="showModal" class="fixed inset-0 z-[100] flex items-center justify-center p-4">
      <div class="absolute inset-0 bg-slate-900/40 backdrop-blur-md animate-fade-in" @click="showModal = false"></div>
      <div class="relative bg-white dark:bg-slate-900 rounded-[2.5rem] shadow-[0_32px_64px_-16px_rgba(0,0,0,0.3)] w-full max-w-2xl max-h-[90vh] overflow-hidden animate-spring-up border border-white/20">
        <button @click="showModal = false" class="absolute top-6 right-6 size-10 rounded-full bg-slate-100 dark:bg-slate-800 flex items-center justify-center text-slate-500 hover:text-text-main transition-all z-20">
          <span class="material-symbols-outlined text-xl">close</span>
        </button>

        <div class="flex flex-col h-full">
          <div class="p-10 pb-6">
            <span class="text-[10px] font-black text-primary uppercase tracking-[0.3em] mb-2 block">{{ t('personalHealth.dataEntry') }}</span>
            <h2 class="text-3xl font-black text-text-main dark:text-white leading-none">{{ t('personalHealth.addRecord') }}</h2>
            <p class="text-text-sub dark:text-slate-400 mt-2 font-medium">{{ t('personalHealth.dataEntrySubtitle') }}</p>
          </div>
          
          <div class="flex-1 overflow-y-auto px-10 pb-10 custom-scrollbar">
            <form @submit.prevent="handleSave" class="space-y-10">
              <div class="grid grid-cols-1 md:grid-cols-2 gap-8">
                <div class="space-y-6">
                  <div class="rounded-3xl p-6 bg-slate-50 dark:bg-slate-800/50">
                    <label class="text-[10px] font-black text-slate-400 uppercase tracking-widest mb-4 block">{{ t('personalHealth.recordDate') }}</label>
                    <input v-model="form.recordDate" type="date" class="w-full bg-transparent text-lg font-bold border-none focus:ring-0 p-0" />
                  </div>
                  
                  <div class="rounded-3xl p-6 bg-slate-50 dark:bg-slate-800/50">
                    <label class="text-[10px] font-black text-slate-400 uppercase tracking-widest mb-4 block">{{ t('personalHealth.height') }} (cm)</label>
                    <input v-model.number="form.height" type="number" placeholder="175" class="w-full bg-transparent text-lg font-bold border-none focus:ring-0 p-0" />
                  </div>

                  <div class="rounded-3xl p-6 bg-slate-50 dark:bg-slate-800/50">
                    <label class="text-[10px] font-black text-slate-400 uppercase tracking-widest mb-4 block">{{ t('personalHealth.weight') }} (kg)</label>
                    <input v-model.number="form.weight" type="number" step="0.1" placeholder="70" class="w-full bg-transparent text-lg font-bold border-none focus:ring-0 p-0" />
                  </div>
                </div>

                <div class="space-y-6">
                  <div class="rounded-3xl p-6 bg-slate-50 dark:bg-slate-800/50">
                    <label class="text-[10px] font-black text-slate-400 uppercase tracking-widest mb-4 block">{{ t('prediction.bloodPressure') }} (S/D)</label>
                    <div class="flex items-center gap-2">
                       <input v-model.number="form.systolicPressure" type="number" placeholder="120" class="w-20 bg-transparent text-lg font-bold border-none focus:ring-0 p-0 text-center" />
                       <span class="text-slate-300">/</span>
                       <input v-model.number="form.diastolicPressure" type="number" placeholder="80" class="w-20 bg-transparent text-lg font-bold border-none focus:ring-0 p-0 text-center" />
                    </div>
                  </div>

                  <div class="rounded-3xl p-6 bg-slate-50 dark:bg-slate-800/50">
                    <label class="text-[10px] font-black text-slate-400 uppercase tracking-widest mb-4 block">{{ t('personalHealth.heartRate') }} (bpm)</label>
                    <input v-model.number="form.heartRate" type="number" placeholder="72" class="w-full bg-transparent text-lg font-bold border-none focus:ring-0 p-0" />
                  </div>

                  <div class="rounded-3xl p-6 bg-slate-50 dark:bg-slate-800/50">
                    <label class="text-[10px] font-black text-slate-400 uppercase tracking-widest mb-4 block">{{ t('personalHealth.sleepHours') }} (h)</label>
                    <input v-model.number="form.sleepHours" type="number" step="0.5" placeholder="7.5" class="w-full bg-transparent text-lg font-bold border-none focus:ring-0 p-0" />
                  </div>
                </div>
              </div>

              <div class="bg-primary/5 rounded-3xl p-8 space-y-6">
                <h4 class="text-xs font-black text-primary uppercase tracking-widest flex items-center gap-2">
                  <span class="material-symbols-outlined text-sm">settings_accessibility</span>
                  {{ t('personalHealth.lifestyleHabits') }}
                </h4>
                <div class="grid grid-cols-1 sm:grid-cols-2 gap-6">
                  <div class="flex flex-col gap-2">
                    <label class="text-[10px] font-bold text-slate-400 uppercase">{{ t('personalHealth.exerciseFrequency') }}</label>
                    <select v-model="form.exerciseFrequency" class="bg-white dark:bg-slate-900 border-none rounded-xl text-sm font-bold p-3">
                      <option value="never">{{ t('personalHealth.exerciseOptions.never') }}</option>
                      <option value="occasionally">{{ t('personalHealth.exerciseOptions.occasionally') }}</option>
                      <option value="weekly">{{ t('personalHealth.exerciseOptions.weekly') }}</option>
                      <option value="daily">{{ t('personalHealth.exerciseOptions.daily') }}</option>
                    </select>
                  </div>
                  <div class="flex flex-col gap-2">
                    <label class="text-[10px] font-bold text-slate-400 uppercase">{{ t('personalHealth.sleepQuality') }}</label>
                    <select v-model="form.sleepQuality" class="bg-white dark:bg-slate-900 border-none rounded-xl text-sm font-bold p-3">
                      <option value="good">{{ t('personalHealth.sleepOptions.good') }}</option>
                      <option value="normal">{{ t('personalHealth.sleepOptions.normal') }}</option>
                      <option value="poor">{{ t('personalHealth.sleepOptions.poor') }}</option>
                    </select>
                  </div>
                </div>
              </div>
              
              <div class="flex gap-4 pt-6">
                <button type="button" @click="showModal = false" class="flex-1 py-5 rounded-2xl bg-slate-100 dark:bg-slate-800 text-text-sub font-bold hover:bg-slate-200 transition-all">
                  {{ t('common.cancel') }}
                </button>
                <button type="submit" class="flex-[2] py-5 rounded-2xl bg-primary text-white font-black shadow-xl shadow-primary/20 hover:scale-[1.02] active:scale-[0.98] transition-all">
                  {{ t('common.save') }}
                </button>
              </div>
            </form>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.glass-card {
  @apply bg-white/70 dark:bg-slate-800/70 backdrop-blur-xl border border-white/20 dark:border-slate-700/30 rounded-[2rem] shadow-xl shadow-slate-200/40 dark:shadow-none;
}

@keyframes fadeIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

@keyframes fadeUp {
  0% { opacity: 0; transform: translateY(40px) scale(0.95); }
  100% { opacity: 1; transform: translateY(0) scale(1); }
}

@keyframes springUp {
  0% { opacity: 0; transform: translateY(100px) scale(0.9); }
  70% { transform: translateY(-10px) scale(1.02); }
  100% { opacity: 1; transform: translateY(0) scale(1); }
}

.animate-fade-in { animation: fadeIn 0.8s ease-out both; }
.animate-fade-up { animation: fadeUp 1s cubic-bezier(0.16, 1, 0.3, 1) both; }
.animate-spring-up { animation: springUp 0.8s cubic-bezier(0.175, 0.885, 0.32, 1.275) both; }

.custom-scrollbar::-webkit-scrollbar {
  width: 6px;
}
.custom-scrollbar::-webkit-scrollbar-track {
  background: transparent;
}
.custom-scrollbar::-webkit-scrollbar-thumb {
  @apply bg-slate-200 dark:bg-slate-700 rounded-full;
}
</style>
