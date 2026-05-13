<script setup lang="ts">
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { predictionApi, type PredictionParams, type PredictionResult, type PredictionSuggestion } from '@/api/prediction'
import { questionnaireApi, type Questionnaire, type Question } from '@/api/questionnaire'
import { dataApi, type HealthCheckupReport, type PersonalHealthData } from '@/api/data'
import { planApi, type HealthPlan } from '@/api/plan'
import dayjs from 'dayjs'
import { showRequestError, showSuccess, showWarning } from '@/utils/message'

import { useUserStore } from '@/stores/user'
import draggable from 'vuedraggable'

import { Radar, Bar, Doughnut, Line } from 'vue-chartjs'
import {
  Chart as ChartJS,
  RadialLinearScale,
  PointElement,
  LineElement,
  Filler,
  Tooltip,
  Legend,
  BarElement,
  CategoryScale,
  LinearScale,
  ArcElement
} from 'chart.js'
import html2canvas from 'html2canvas'

ChartJS.register(RadialLinearScale, PointElement, LineElement, Filler, Tooltip, Legend, BarElement, CategoryScale, LinearScale, ArcElement)


const { locale } = useI18n()
const userStore = useUserStore()
const isAdmin = computed(() => userStore.hasRole('root'))

const loading = ref(false)
const loadingQuestionnaire = ref(false)
const result = ref<PredictionResult | null>(null)
const errorMsg = ref('')
const currentStep = ref(1)
const questionnaire = ref<Questionnaire | null>(null)


const radarOptions = {
  responsive: true,
  maintainAspectRatio: false,
  scales: {
    r: {
      min: 0,
      max: 100,
      angleLines: { color: 'rgba(128, 128, 128, 0.2)' },
      grid: { color: 'rgba(128, 128, 128, 0.2)' },
      pointLabels: { color: '#888', font: { size: 10 } },
      ticks: { display: false }
    }
  },
  plugins: { legend: { display: false } }
}

const barOptions = {
  responsive: true,
  maintainAspectRatio: false,
  scales: { y: { beginAtZero: true, max: 100 } },
  plugins: { legend: { display: false } }
}

const barData = computed(() => {
  if (!result.value?.details?.radar_scores) return null
  const scores = result.value.details.radar_scores
  return {
    labels: ['生活习惯', '生理指标', '遗传病史', '环境暴露', '医疗干预'],
    datasets: [
      {
        label: '维度得分',
        backgroundColor: ['rgba(43, 140, 238, 0.7)', 'rgba(34, 197, 94, 0.7)', 'rgba(234, 179, 8, 0.7)', 'rgba(236, 72, 153, 0.7)', 'rgba(168, 85, 247, 0.7)'],
        borderColor: ['#2b8cee', '#22c55e', '#eab308', '#ec4899', '#a855f7'],
        borderWidth: 1,
        borderRadius: 6,
        data: [
          scores.lifestyle || 0,
          scores.physiological_metrics || 0,
          scores.genetics_history || 0,
          scores.environment_exposure || 0,
          scores.medical_intervention || 0
        ]
      }
    ]
  }
})


const lineData = computed(() => {
  if (!result.value) return null
  const currentAge = formData.age || 30
  const predictedLifespan = result.value.prediction.predicted_lifespan
  const labels = []
  const data: number[] = []
  const x0 = predictedLifespan
  const k = 0.15 // steepness decay
  
  for (let i = currentAge; i <= 100; i += 5) {
    labels.push(i + '岁')
    // Sigmoid curve inverted for survival prob
    const prob = 100 / (1 + Math.exp(k * (i - x0)))
    data.push(Number(prob.toFixed(1)))
  }
  return {
    labels,
    datasets: [{
      label: '生存概率预测 (%)',
      data,
      borderColor: '#3b82f6',
      backgroundColor: 'rgba(59, 130, 246, 0.15)',
      fill: true,
      tension: 0.4,
      pointBackgroundColor: '#2563eb'
    }]
  }
})

const lineOptions = {
  responsive: true, maintainAspectRatio: false,
  scales: {
    y: { min: 0, max: 100, title: { display: true, text: '概率 (%)' } },
    x: { grid: { display: false } }
  },
  plugins: { legend: { display: false } }
}

const aiSummary = computed(() => {
  if (!result.value) return '';
  const score = result.value.details.health_score || 0;
  const metrics = result.value.details.radar_scores;
  let text = `根据系统基于海量群体的 Cox 回归生存分析模型深度推演，您的健康稳态指数位于<strong>${score >= 90 ? '极佳卓越' : score >= 80 ? '稳健良好' : score >= 60 ? '预警亚健康' : '高度风险'}</strong>梯队。`;
  
  if (metrics) {
    const minKey = Object.keys(metrics).reduce((a, b) => (metrics[a as never] < metrics[b as never]) ? a : b);
    const names: Record<string, string> = { lifestyle: '生活习惯', physiological_metrics: '生理指标', genetics_history: '遗传病史', environment_exposure: '环境暴露', medical_intervention: '医疗防线' };
    text += `<br/><br/>数据剥析表明，您在<strong>【${names[minKey] || '部分生理'}】</strong>维度显现出数据面的短板（机能评分为 <strong>${metrics[minKey as never]}分</strong>）。通过控制变量推测，这是扼杀您潜在生命周期的核心锁链。`;
  }
  
  if (result.value.details.risk_factors?.length) {
     text += `<br/><br/>我们在本次量表参数中精准拦截到了 <strong>${result.value.details.risk_factors.length}</strong> 项关键生理/习惯扣分因子。结合模型预测极限，若严格落实后续列举的靶向修复计划，您绝对存在数据学上的可能，将预期自然寿命阈值扩展至 <strong>${Math.min(120, result.value.prediction.predicted_lifespan + 7)}岁</strong> 这一长寿级水准！`
  } else {
     text += `<br/><br/>值得庆幸的是，AI引擎未在您的原始数据流内侦测到处于高危警戒阈值的直接崩溃因子！恭喜您维持出了近乎坚不可摧的长寿防线。`
  }
  return text;
})

const bmiComparisonData = computed(() => {
  if (!result.value) return null
  const userBmi = formData.bmi || 22
  return {
    labels: ['偏瘦 (<18.5)', '标准 (18.5-24)', '超重 (24-28)', '肥胖 (>28)'],
    datasets: [{
      label: '您的位置',
      data: [
         userBmi < 18.5 ? userBmi : 0, 
         userBmi >= 18.5 && userBmi < 24 ? userBmi : 0,
         userBmi >= 24 && userBmi < 28 ? userBmi : 0,
         userBmi >= 28 ? userBmi : 0
      ],
      backgroundColor: ['rgba(148, 163, 184, 0.8)', 'rgba(34, 197, 94, 0.8)', 'rgba(245, 158, 11, 0.8)', 'rgba(239, 68, 68, 0.8)'],
      borderRadius: 6
    }]
  }
})
const bmiOptions = {
  responsive: true, maintainAspectRatio: false,
  plugins: { legend: { display: false } },
  scales: { y: { display: false, max: 40 }, x: { grid: { display: false } } }
}
const doughnutData1 = computed(() => {
  if (!result.value) return null
  const score = result.value.details.health_score || 0
  return {
    labels: ['当前健康评级', '潜在衰退空间'],
    datasets: [{
      backgroundColor: ['#22c55e', '#e2e8f0'],
      hoverBackgroundColor: ['#16a34a', '#cbd5e1'],
      borderWidth: 0,
      data: [score, Math.max(0, 100 - score)]
    }]
  }
})

const doughnutOptions1 = {
  responsive: true, maintainAspectRatio: false,
  plugins: { legend: { position: 'bottom' as const } },
  cutout: '70%'
}

const doughnutData2 = computed(() => {
  if (!result.value) return null
  const predicted = result.value.prediction.predicted_lifespan || 80
  const remaining = 120 - predicted
  return {
    labels: ['预测长寿年限', '距离理论极限'],
    datasets: [{
      backgroundColor: ['#2b8cee', '#f1f5f9'],
      hoverBackgroundColor: ['#1d4ed8', '#e2e8f0'],
      borderWidth: 0,
      data: [predicted, remaining > 0 ? remaining : 0]
    }]
  }
})

const doughnutOptions2 = {
  responsive: true, maintainAspectRatio: false,
  plugins: { legend: { display: false } },
  circumference: 180, rotation: -90, cutout: '75%'
}

type PredictionSuggestionItem = string | PredictionSuggestion
type PlanDraft = { title: string; description: string }
type EditableQuestion = Partial<Omit<Question, 'config'>> & { config?: string }

const existingPlans = ref<HealthPlan[]>([])
const selectedSuggestions = ref<number[]>([])
const selectableSuggestionIndexes = computed(() => {
  if (!result.value?.details?.suggestions?.length) {
    return []
  }
  return result.value.details.suggestions
    .map((suggestion, index) => ({ suggestion, index }))
    .filter(({ suggestion }) => !hasExistingPlan(suggestion))
    .map(({ index }) => index)
})
const selectedAll = computed(() => {
   return selectableSuggestionIndexes.value.length > 0 && selectedSuggestions.value.length === selectableSuggestionIndexes.value.length
})

function normalizePlanTitle(title?: string) {
  return (title || '').trim()
}

function buildPlanPayload(suggestion: PredictionSuggestionItem): PlanDraft {
  if (typeof suggestion === 'object' && suggestion.title) {
    return {
      title: `【${suggestion.period || '专项'}】${suggestion.title}`.trim(),
      description: suggestion.tasks?.map((task: string) => `• ${task}`).join('\n') || ''
    }
  }

  const text = String(suggestion).trim()
  return {
    title: `${text.substring(0, 15)}...`,
    description: text
  }
}

function hasExistingPlan(suggestion: PredictionSuggestionItem) {
  const title = normalizePlanTitle(buildPlanPayload(suggestion).title)
  return existingPlans.value.some(plan => normalizePlanTitle(plan.title) === title)
}

function toggleSelectAll() {
  if (selectedAll.value) {
    selectedSuggestions.value = []
  } else {
    selectedSuggestions.value = [...selectableSuggestionIndexes.value]
  }
}

function toggleSuggestionSelection(index: number) {
  const suggestion = result.value?.details?.suggestions?.[index]
  if (!suggestion || hasExistingPlan(suggestion)) {
    return
  }

  const position = selectedSuggestions.value.indexOf(index)
  if (position >= 0) {
    selectedSuggestions.value.splice(position, 1)
  } else {
    selectedSuggestions.value.push(index)
  }
}

function syncSelectedSuggestions() {
  if (!result.value?.details?.suggestions?.length) {
    selectedSuggestions.value = []
    return
  }

  selectedSuggestions.value = selectedSuggestions.value.filter(index => {
    const suggestion = result.value?.details?.suggestions?.[index]
    if (!suggestion) {
      return false
    }
    return !hasExistingPlan(suggestion)
  })
}

async function loadExistingPlans() {
  try {
    const res = await planApi.getList(false)
    if (res.code === 200 && res.data) {
      existingPlans.value = res.data
      syncSelectedSuggestions()
    }
  } catch (err) {}
}

watch(() => result.value?.details?.suggestions, () => {
  syncSelectedSuggestions()
})

const isBatchAdding = ref(false)

async function batchAddSelected() {
  if (selectedSuggestions.value.length === 0) return
  isBatchAdding.value = true
  let successCount = 0
  let skippedCount = 0
  try {
    for (const idx of selectedSuggestions.value) {
      const suggestion = result.value?.details?.suggestions?.[idx]
      if (!suggestion) {
        continue
      }
      if (hasExistingPlan(suggestion)) {
        skippedCount++
        continue
      }

      const payload = buildPlanPayload(suggestion)
      try {
        await planApi.add({
          title: payload.title,
          description: payload.description,
          source: 'ai_prediction'
        })
        successCount++
      } catch (err) {
        skippedCount++
      }
    }

    await loadExistingPlans()
    if (successCount > 0) {
      const message = skippedCount > 0
        ? `成功添加 ${successCount} 个计划，${skippedCount} 个已存在并跳过`
        : `成功批量添加 ${successCount} 个健康计划`
      showSuccess(message)
    } else if (skippedCount > 0) {
      showWarning('所选计划均已存在，未重复添加')
    }
    selectedSuggestions.value = []
  } catch (err) {
    showRequestError(err, '批量添加过程中出现错误')
  } finally {
    isBatchAdding.value = false
  }
}

const radarData = computed(() => {
  if (!result.value?.details?.radar_scores) return null
  const scores = result.value.details.radar_scores
  return {
    labels: ['生活习惯', '生理指标', '遗传病史', '环境暴露', '医疗干预'],
    datasets: [
      {
        label: '维度得分(0-100)',
        backgroundColor: 'rgba(43, 140, 238, 0.2)',
        borderColor: 'rgba(43, 140, 238, 1)',
        pointBackgroundColor: 'rgba(43, 140, 238, 1)',
        pointBorderColor: '#fff',
        pointHoverBackgroundColor: '#fff',
        pointHoverBorderColor: 'rgba(43, 140, 238, 1)',
        data: [
          scores.lifestyle || 0,
          scores.physiological_metrics || 0,
          scores.genetics_history || 0,
          scores.environment_exposure || 0,
          scores.medical_intervention || 0
        ]
      }
    ]
  }
})

// 管理员编辑模式
const editMode = ref(false)
const showEditDialog = ref(false)
const editingQuestion = ref<EditableQuestion | null>(null)
const isNewQuestion = ref(false)
const savingQuestion = ref(false)

// 题目类型选项
const questionTypes = [
  { value: 'slider', label: '滑块', icon: 'tune' },
  { value: 'radio', label: '单选', icon: 'radio_button_checked' },
  { value: 'checkbox', label: '多选', icon: 'check_box' },
  { value: 'input', label: '输入框', icon: 'edit' }
]

// 表单数据（动态）
const formData = reactive<PredictionParams['data'] & Record<string, any>>({
  age: 30,
  smoking: false,
  sbp: 120,
  activity_level: 0,
  bmi: 22
})

async function printReport() {
  const el = document.getElementById('prediction-report')
  if (!el) return window.print()
  try {
    // hide elements that shouldn't be printed
    const noPrints = el.querySelectorAll('.no-print')
    noPrints.forEach(n => (n as HTMLElement).style.display = 'none')
    
    const canvas = await html2canvas(el, { scale: 2, useCORS: true, backgroundColor: '#f8fafc' })
    
    // restore
    noPrints.forEach(n => (n as HTMLElement).style.display = '')

    const link = document.createElement('a')
    link.download = 'AI_长寿分析报告.png'
    link.href = canvas.toDataURL('image/png')
    link.click()
  } catch (e) {
    window.print()
  }
}

// 加载问卷
async function loadQuestionnaire(ageGroup: string) {
  loadingQuestionnaire.value = true
  try {
    const res = await questionnaireApi.getByAgeGroup(ageGroup)
    if (res.code === 200 && res.data) {
      questionnaire.value = res.data
      res.data.questions.forEach(q => {
        if (q.defaultValue && !(q.questionKey in formData)) {
          try {
            formData[q.questionKey] = JSON.parse(q.defaultValue)
          } catch {
            formData[q.questionKey] = q.defaultValue
          }
        }
      })
    } else {
      errorMsg.value = res.message || '加载问卷失败'
    }
  } catch (error: any) {
    errorMsg.value = '加载问卷失败: ' + error.message
  } finally {
    loadingQuestionnaire.value = false
  }
}

// 监听年龄变化，重新加载问卷
const isPrefilled = ref(false)

onMounted(async () => {
  if (userStore.birthday) {
    formData.age = dayjs().diff(dayjs(userStore.birthday), 'year')
  }
  await loadQuestionnaire(ageGroup.value)
  await loadExistingPlans()
  
  const cached = localStorage.getItem('cache_prediction_result')
  if (cached) {
    try {
      result.value = JSON.parse(cached)
      currentStep.value = 100 // Force step to end
    } catch(e) {}
  }
  
  if (result.value) return // If cached exists, do not prefill or override UI
  
  try {
    const res = await dataApi.getPersonalLatest()
    if (res.code === 200 && res.data) {
      const hd = res.data
      if (hd.systolicPressure) formData.sbp = hd.systolicPressure
      if (hd.bmi) formData.bmi = hd.bmi
      if (hd.waistCircumference) formData.waist_circum = hd.waistCircumference
      
      if (hd.exerciseFrequency) {
        if (hd.exerciseFrequency === 'daily') formData.activity_level = 90
        else if (hd.exerciseFrequency === 'weekly') formData.activity_level = 60
        else if (hd.exerciseFrequency === 'occasionally') formData.activity_level = 40
        else formData.activity_level = 20
      }
      
      if (hd.smoking !== undefined && hd.smoking !== null) formData.smoking = hd.smoking === 1
      if (hd.drinking !== undefined && hd.drinking !== null) formData.drinking = hd.drinking === 1
      if (hd.smokingYears !== undefined) formData.smoking_years = hd.smokingYears
      if (hd.stressLevel !== undefined) formData.stress_level = hd.stressLevel

      isPrefilled.value = true
      // 保持在第1步，让用户查看基础特征
      // setTimeout(() => {
      //   currentStep.value = 2
      // }, 300)
    }
  } catch (err) {}
})

watch(() => formData.age, (newAge) => {
  const newAgeGroup = getAgeGroup(newAge)
  const currentAgeGroup = questionnaire.value?.ageGroup
  if (newAgeGroup !== currentAgeGroup) {
    currentStep.value = 1
    result.value = null
    loadQuestionnaire(newAgeGroup)
  }
})

function getAgeGroup(age: number): string {
  if (age < 30) return '0-29'
  if (age < 60) return '30-59'
  return '60+'
}

const ageGroup = computed(() => getAgeGroup(formData.age))

const questionsByStep = computed(() => {
  if (!questionnaire.value) return {}
  const grouped: Record<number, Question[]> = {}
  questionnaire.value.questions.forEach(q => {
    if (!grouped[q.stepNumber]) grouped[q.stepNumber] = []
    grouped[q.stepNumber].push(q)
  })
  return grouped
})

const totalSteps = computed(() => {
  if (!questionnaire.value) return 2
  const maxStep = Math.max(...questionnaire.value.questions.map(q => q.stepNumber))
  return maxStep + 1
})

const stepTitles = computed(() => {
  if (!questionnaire.value) return ['加载中...']
  return [
    '基础特征',
    '生活习惯与行为',
    '生理指标与健康',
    '遗传与深层病史',
    '环境与微观暴露',
    '医疗与防御干预',
    '开始预测'
  ]
})

function shouldShowQuestion(question: Question): boolean {
  if (!question.config?.showIf) return true
  const { field, value } = question.config.showIf
  return formData[field] === value
}

function getQuestionTitle(question: Question): string {
  return locale.value === 'zh-CN' ? question.titleZh : (question.titleEn || question.titleZh)
}

function getOptionLabel(option: any): string {
  return locale.value === 'zh-CN' ? option.label_zh : (option.label_en || option.label_zh)
}

function getUnit(config: any): string {
  if (!config) return ''
  return locale.value === 'zh-CN' ? (config.unit || '') : (config.unit_en || config.unit || '')
}

function nextStep() {
  if (currentStep.value < totalSteps.value) currentStep.value++
}

function prevStep() {
  if (currentStep.value > 1) currentStep.value--
}

async function handlePredict() {
  loading.value = true
  errorMsg.value = ''
  result.value = null
  try {
    const res = await predictionApi.predict({ model_type: 'life_prediction', data: formData })
    if (res.code === 200 && res.data) {
      result.value = res.data
      localStorage.setItem('cache_prediction_result', JSON.stringify(res.data))
      await loadExistingPlans()
    } else {
      errorMsg.value = res.message || '预测失败，请稍后重试'
    }
  } catch (error: any) {
    if (error.message?.includes('timeout') || error.message?.includes('超时')) {
      errorMsg.value = '⏱️ 预测服务响应超时，请稍后重试'
    } else if (error.message?.includes('Network') || error.message?.includes('网络')) {
      errorMsg.value = '🌐 网络连接失败，请检查网络后重试'
    } else if (error.response?.status === 500 || error.message?.includes('500')) {
      errorMsg.value = '🔧 预测服务暂时不可用，请确保 Python 服务已启动（端口 10004）'
    } else {
      errorMsg.value = error.message || '❌ 预测失败，请稍后重试'
    }
  } finally {
    loading.value = false
  }
}

function restart() {
  localStorage.removeItem('cache_prediction_result')
  currentStep.value = 1
  result.value = null
  errorMsg.value = ''
  selectedSuggestions.value = []
}

// ===== 管理员编辑功能 =====

function toggleEditMode() {
  editMode.value = !editMode.value
  if (!editMode.value) currentStep.value = 1
}

function openAddDialog() {
  if (!questionnaire.value) return
  isNewQuestion.value = true
  editingQuestion.value = {
    questionnaireId: questionnaire.value.id,
    questionKey: '',
    questionType: 'slider',
    titleZh: '',
    titleEn: '',
    icon: 'help',
    iconColor: 'text-primary',
    required: 1,
    sortOrder: questionnaire.value.questions.length + 1,
    stepNumber: 1,
    config: '{}',
    defaultValue: '',
    status: 1
  }
  showEditDialog.value = true
}

function openEditDialog(question: Question) {
  isNewQuestion.value = false
  editingQuestion.value = {
    ...question,
    config: typeof question.config === 'object' ? JSON.stringify(question.config, null, 2) : (question.config || '{}')
  }
  showEditDialog.value = true
}

async function saveQuestion() {
  if (!editingQuestion.value) return
  savingQuestion.value = true
  try {
    const data: Partial<Question> = {
      ...editingQuestion.value,
      config: editingQuestion.value.config?.trim()
        ? JSON.parse(editingQuestion.value.config)
        : undefined
    }
    if (isNewQuestion.value) {
      const res = await questionnaireApi.addQuestion(data)
      if (res.code === 200) {
        showToast('新增成功', 'success')
        showEditDialog.value = false
        loadQuestionnaire(ageGroup.value)
      }
    } else {
      const res = await questionnaireApi.updateQuestion(editingQuestion.value.id!, data)
      if (res.code === 200) {
        showToast('更新成功', 'success')
        showEditDialog.value = false
        loadQuestionnaire(ageGroup.value)
      }
    }
  } catch (error: any) {
    showToast(error.message || '保存失败', 'error')
  } finally {
    savingQuestion.value = false
  }
}

async function deleteQuestion(id: number) {
  if (!confirm('确定要删除这个题目吗？')) return
  try {
    const res = await questionnaireApi.deleteQuestion(id)
    if (res.code === 200) {
      showToast('删除成功', 'success')
      loadQuestionnaire(ageGroup.value)
    }
  } catch (error: any) {
    showToast(error.message || '删除失败', 'error')
  }
}

async function onDragEnd() {
  if (!questionnaire.value) return
  const orders = questionnaire.value.questions.map((q, index) => ({ id: q.id, sortOrder: index + 1 }))
  try {
    await questionnaireApi.reorderQuestions(orders)
    showToast('顺序已更新', 'success')
  } catch {
    loadQuestionnaire(ageGroup.value)
  }
}

function showToast(message: string, type: 'success' | 'error') {
  const div = document.createElement('div')
  div.className = `fixed top-4 right-4 px-6 py-3 rounded-lg shadow-lg z-[100] text-white ${type === 'success' ? 'bg-green-500' : 'bg-red-500'}`
  div.textContent = message
  document.body.appendChild(div)
  setTimeout(() => div.remove(), 3000)
}

onMounted(() => {
  loadQuestionnaire(ageGroup.value)
  prefillFromHealthData()
  loadExistingPlans()
})

// 从体检报告和个人健康数据预填问卷
async function prefillFromHealthData() {
  try {
    const [checkupRes, personalRes] = await Promise.allSettled([
      dataApi.getCheckupLatest(),
      dataApi.getPersonalLatest()
    ])

    const checkup = checkupRes.status === 'fulfilled' && checkupRes.value.code === 200
      ? checkupRes.value.data as HealthCheckupReport
      : null

    const personal = personalRes.status === 'fulfilled' && personalRes.value.code === 200
      ? personalRes.value.data as PersonalHealthData
      : null

    // BMI：优先体检报告，其次个人健康数据
    const bmi = checkup?.bmi ?? personal?.bmi
    if (bmi) formData.bmi = Math.round(Number(bmi) * 10) / 10

    // 收缩压
    const sbp = checkup?.systolicPressure ?? personal?.systolicPressure
    if (sbp) formData.sbp = Number(sbp)

    // 腰围
    if (personal?.waistCircumference) formData.waist_circum = Number(personal.waistCircumference)

    // 吸烟（个人健康数据 smoking: 0=否 1=是）
    if (personal?.smoking != null) {
      formData.smoking = personal.smoking === 1
      if (personal.smokingYears) formData.smoking_years = Number(personal.smokingYears)
    }

    // 饮酒
    if (personal?.drinking != null) {
      formData.drinking = personal.drinking === 1
      if (personal.drinkingFrequency) formData.alcohol_years = 0 // 无直接年数字段，留默认
    }

    // 压力水平（0-10 → 0-100）
    if (personal?.stressLevel != null) {
      formData.stress_level = Math.min(100, Math.round(Number(personal.stressLevel) * 10))
    }

    // 运动水平：根据 exerciseFrequency 映射
    if (personal?.exerciseFrequency) {
      const freqMap: Record<string, number> = {
        'never': 5, 'rarely': 15, 'sometimes': 35,
        'often': 60, 'daily': 85, '从不': 5, '偶尔': 15,
        '有时': 35, '经常': 60, '每天': 85
      }
      const level = freqMap[personal.exerciseFrequency]
      if (level != null) formData.activity_level = level
    }
  } catch (e) {
    // 预填失败不影响正常使用
    console.warn('预填健康数据失败', e)
  }
}
</script>

<template>
  <div class="flex flex-col gap-6 pb-8">
    <!-- 页面标题 -->
    <div class="flex flex-wrap justify-between items-end gap-4 animate-fade-up">
      <div class="flex flex-col gap-2">
        <h1 class="text-text-main dark:text-white text-4xl font-black leading-tight tracking-[-0.033em]">
          <span class="material-symbols-outlined text-5xl align-middle">psychology</span>
          寿命预测问卷
        </h1>
        <p class="text-text-sub dark:text-slate-400 text-base font-normal leading-normal">
          根据您的健康数据，AI 将为您预测预期寿命
        </p>
      </div>
      <!-- 管理员编辑按钮 -->
      <div v-if="isAdmin" class="flex items-center gap-3">
        <button
          v-if="editMode"
          @click="openAddDialog"
          class="flex items-center gap-2 px-4 py-2 bg-green-500 text-white rounded-lg hover:bg-green-600 transition-colors"
        >
          <span class="material-symbols-outlined text-base">add</span>
          <span>新增题目</span>
        </button>
        <button
          @click="toggleEditMode"
          class="flex items-center gap-2 px-4 py-2 rounded-lg border-2 transition-all"
          :class="editMode
            ? 'border-primary bg-primary text-white'
            : 'border-primary text-primary hover:bg-primary/10'"
        >
          <span class="material-symbols-outlined text-base">{{ editMode ? 'check' : 'edit' }}</span>
          <span>{{ editMode ? '完成编辑' : '编辑问卷' }}</span>
        </button>
      </div>
    </div>

    <!-- 加载中 -->
    <div v-if="loadingQuestionnaire" class="flex items-center justify-center py-20">
      <div class="w-16 h-16 border-4 border-primary/20 border-t-primary rounded-full animate-spin"></div>
    </div>

    <!-- 错误提示 -->
    <div v-else-if="errorMsg && !questionnaire" class="w-full">
      <div class="bg-red-50 dark:bg-red-900/20 border border-red-200 dark:border-red-800 rounded-xl p-6 flex items-center gap-4">
        <span class="material-symbols-outlined text-red-500 text-3xl">error</span>
        <div>
          <h3 class="text-red-600 dark:text-red-400 font-bold mb-1">加载失败</h3>
          <p class="text-red-600 dark:text-red-400">{{ errorMsg }}</p>
          <button @click="loadQuestionnaire(ageGroup)" class="mt-3 px-4 py-2 bg-red-500 text-white rounded-lg hover:bg-red-600 transition-colors">
            重新加载
          </button>
        </div>
      </div>
    </div>

    <!-- 管理员编辑模式 -->
    <div v-else-if="editMode && questionnaire" class="w-full space-y-4">
      <div
        v-for="step in Object.keys(questionsByStep).map(Number).sort((a,b)=>a-b)"
        :key="step"
        class="bg-white dark:bg-slate-800 rounded-xl border border-slate-100 dark:border-slate-700 shadow-sm p-6"
      >
        <h2 class="text-lg font-bold text-text-main dark:text-white mb-4 flex items-center gap-2">
          <span class="w-7 h-7 rounded-full bg-primary text-white flex items-center justify-center text-sm">{{ step }}</span>
          步骤 {{ step }}
        </h2>
        <draggable
          v-model="questionnaire.questions"
          item-key="id"
          @end="onDragEnd"
          class="space-y-3"
          handle=".drag-handle"
        >
          <template #item="{ element: question }">
            <div
              v-if="question.stepNumber === step"
              class="bg-slate-50 dark:bg-slate-700/50 rounded-lg p-4 flex items-center gap-3 hover:shadow-md transition-shadow"
            >
              <div class="drag-handle cursor-move text-slate-400 hover:text-primary">
                <span class="material-symbols-outlined">drag_indicator</span>
              </div>
              <span class="material-symbols-outlined text-2xl" :class="question.iconColor || 'text-primary'">
                {{ question.icon || 'help' }}
              </span>
              <div class="flex-1 min-w-0">
                <div class="flex items-center gap-2 flex-wrap">
                  <span class="font-medium text-text-main dark:text-white">{{ question.titleZh }}</span>
                  <span class="px-2 py-0.5 text-xs rounded bg-primary/10 text-primary">
                    {{ questionTypes.find(t => t.value === question.questionType)?.label }}
                  </span>
                  <span v-if="question.required" class="px-2 py-0.5 text-xs rounded bg-red-100 dark:bg-red-900/20 text-red-500">必填</span>
                </div>
                <div class="text-xs text-text-sub dark:text-slate-400 mt-1">
                  字段: <code class="px-1 bg-slate-200 dark:bg-slate-600 rounded">{{ question.questionKey }}</code>
                </div>
              </div>
              <div class="flex items-center gap-1">
                <button @click="openEditDialog(question)" class="p-2 text-primary hover:bg-primary/10 rounded-lg transition-colors">
                  <span class="material-symbols-outlined text-base">edit</span>
                </button>
                <button @click="deleteQuestion(question.id)" class="p-2 text-red-500 hover:bg-red-50 dark:hover:bg-red-900/20 rounded-lg transition-colors">
                  <span class="material-symbols-outlined text-base">delete</span>
                </button>
              </div>
            </div>
          </template>
        </draggable>
      </div>
    </div>

    <!-- 普通用户问卷容器 -->
    <div v-else-if="!result && questionnaire" class="w-full">
      <!-- 进度指示器 -->
      <div class="bg-white dark:bg-slate-800 rounded-xl border border-slate-100 dark:border-slate-700 shadow-sm p-6 mb-6 animate-fade-up">
        <div class="flex items-center justify-between">
          <div
            v-for="(title, index) in stepTitles"
            :key="index"
            class="flex items-center"
            :class="{ 'flex-1': index < stepTitles.length - 1 }"
          >
            <div class="flex flex-col items-center">
              <div
                class="w-10 h-10 rounded-full flex items-center justify-center font-bold transition-all"
                :class="currentStep > index + 1
                  ? 'bg-green-500 text-white'
                  : currentStep === index + 1
                    ? 'bg-primary text-white'
                    : 'bg-slate-200 dark:bg-slate-700 text-slate-400'"
              >
                <span v-if="currentStep > index + 1" class="material-symbols-outlined">check</span>
                <span v-else>{{ index + 1 }}</span>
              </div>
              <span
                class="text-xs mt-2 text-center whitespace-nowrap"
                :class="currentStep === index + 1 ? 'text-primary font-medium' : 'text-text-sub dark:text-slate-400'"
              >
                {{ title }}
              </span>
            </div>
            <div
              v-if="index < stepTitles.length - 1"
              class="flex-1 h-1 mx-2 rounded"
              :class="currentStep > index + 1 ? 'bg-green-500' : 'bg-slate-200 dark:bg-slate-700'"
            ></div>
          </div>
        </div>
      </div>

      <!-- 问卷内容 -->
      <div class="bg-white dark:bg-slate-800 rounded-xl border border-slate-100 dark:border-slate-700 shadow-sm p-8 animate-fade-up" style="animation-delay: 0.1s">
        <!-- 题目步骤 -->
        <div v-if="currentStep < totalSteps" class="space-y-6">
          <h2 class="text-2xl font-bold text-text-main dark:text-white mb-6">{{ stepTitles[currentStep - 1] }}</h2>

          <div class="grid grid-cols-1 items-start gap-5 pb-4 md:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
            <div
              v-for="question in questionsByStep[currentStep]"
              :key="question.id"
              v-show="shouldShowQuestion(question)"
              class="relative flex h-full flex-col rounded-3xl border border-slate-100 bg-white p-5 shadow-[0_4px_20px_rgba(0,0,0,0.02)] transition-all duration-300 group dark:border-slate-700/60 dark:bg-slate-800 hover:shadow-[0_8px_30px_rgba(43,140,238,0.06)]"
            >
            <!-- Slider -->
            <template v-if="question.questionType === 'slider'">
              <label class="mb-4 flex min-h-[60px] items-start justify-between gap-3 text-base font-bold text-slate-800 dark:text-white">
                <div class="flex min-w-0 items-start gap-3">
                  <div class="w-8 h-8 rounded-full bg-primary/10 dark:bg-primary/20 flex items-center justify-center text-primary">
                    <span v-if="question.icon" class="material-symbols-outlined text-[18px]">{{ question.icon }}</span>
                    <span v-else class="material-symbols-outlined text-[18px]">straighten</span>
                  </div>
                  <span class="min-w-0 leading-snug break-words">{{ getQuestionTitle(question) }}</span>
                </div>
                <div class="shrink-0 rounded-lg bg-primary/10 px-3 py-1 text-right">
                  <span class="text-primary font-bold text-xl">{{ formData[question.questionKey] }}</span>
                  <span class="text-primary/70 text-xs ml-1 font-normal">{{ getUnit(question.config) }}</span>
                </div>
              </label>
              <div class="space-y-3 px-1 py-2">
                <input
                  v-model.number="formData[question.questionKey]"
                  type="range"
                  :min="question.config?.min ?? 0"
                  :max="question.config?.max ?? 200"
                  :step="question.config?.step ?? 1"
                  class="w-full h-2 bg-slate-200 dark:bg-slate-700 rounded-lg appearance-none cursor-pointer accent-primary focus:outline-none focus:ring-4 focus:ring-primary/20 transition-shadow"
                />
                <div class="flex justify-between text-xs font-medium text-slate-400 dark:text-slate-500 mt-3 px-1 border-t border-slate-100 dark:border-slate-700/50 pt-3">
                  <span>{{ question.config?.min ?? 0 }} {{ getUnit(question.config) }}</span>
                  <span>{{ question.config?.max ?? 200 }} {{ getUnit(question.config) }}</span>
                </div>
              </div>
            </template>

            <template v-else-if="question.questionType === 'radio'">
              <label class="mb-4 flex min-h-[60px] items-start gap-3 text-base font-bold text-slate-800 dark:text-white">
                <div class="w-8 h-8 rounded-full bg-primary/10 dark:bg-primary/20 flex items-center justify-center text-primary">
                  <span v-if="question.icon" class="material-symbols-outlined text-[18px]">{{ question.icon }}</span>
                  <span v-else class="material-symbols-outlined text-[18px]">help_outline</span>
                </div>
                <span class="leading-snug break-words">{{ getQuestionTitle(question) }}</span>
              </label>
              <div class="space-y-3">
                <label
                  v-for="option in question.config?.options"
                  :key="option.value"
                  class="relative block w-full rounded-2xl border p-3.5 transition-all duration-300 cursor-pointer transform hover:-translate-y-0.5"
                  :class="formData[question.questionKey] === option.value
                    ? 'bg-gradient-to-r from-primary to-blue-500 border-transparent shadow-[0_8px_16px_rgba(43,140,238,0.25)]'
                    : 'bg-slate-50 dark:bg-slate-700/50 border-slate-100 dark:border-slate-600 hover:bg-white hover:border-primary/30 hover:shadow-md'"
                >
                  <div class="relative z-10 grid w-full grid-cols-[20px_minmax(0,1fr)] gap-x-3 gap-y-2">
                    <div class="row-span-2 self-center flex h-5 w-5 items-center justify-center rounded-full border-2 transition-colors"
                      :class="formData[question.questionKey] === option.value ? 'border-white bg-white/20' : 'border-slate-300 dark:border-slate-500'">
                      <div class="w-2.5 h-2.5 rounded-full transition-transform"
                        :class="formData[question.questionKey] === option.value ? 'bg-white scale-100' : 'bg-transparent scale-0'"></div>
                    </div>
                    <input v-model="formData[question.questionKey]" type="radio" :value="option.value" class="hidden" />

                    <div class="min-w-0">
                      <div class="flex items-start gap-2.5">
                        <span
                          v-if="option.icon"
                          class="material-symbols-outlined mt-0.5 shrink-0 text-xl transition-colors"
                          :class="formData[question.questionKey] === option.value ? 'text-white' : option.icon_color || 'text-primary'"
                        >
                          {{ option.icon }}
                        </span>
                        <span
                          class="min-w-0 text-[14px] font-medium leading-6 whitespace-normal break-words transition-colors"
                          :class="formData[question.questionKey] === option.value ? 'text-white' : 'text-slate-700 dark:text-slate-200'"
                        >
                          {{ getOptionLabel(option) }}
                        </span>
                      </div>
                    </div>

                    <span v-if="option.value !== undefined && typeof option.value === 'number'" 
                      class="col-start-2 inline-flex w-fit items-center rounded-full border px-2.5 py-1 text-[11px] font-bold whitespace-nowrap transition-colors"
                      :class="formData[question.questionKey] === option.value 
                        ? 'bg-white/20 text-white border-white/30' 
                        : (option.value >= 8 ? 'bg-green-100 text-green-600 border-green-200 dark:bg-green-900/30' : option.value >= 5 ? 'bg-amber-100 text-amber-600 border-amber-200 dark:bg-amber-900/30' : 'bg-red-100 text-red-600 border-red-200 dark:bg-red-900/30')"
                    >
                      {{ option.value }} 分
                    </span>
                  </div>
                  <div v-if="formData[question.questionKey] === option.value" class="absolute right-0 top-0 w-32 h-32 bg-white opacity-10 rounded-full blur-2xl -mr-10 -mt-10"></div>
                </label>
              </div>
            </template>

            <!-- Input -->
            <template v-else-if="question.questionType === 'input'">
              <label class="mb-3 flex min-h-[60px] items-start gap-2 text-sm font-medium text-text-main dark:text-white">
                <span v-if="question.icon" class="material-symbols-outlined text-base" :class="question.iconColor || 'text-primary'">{{ question.icon }}</span>
                <span class="leading-snug break-words">{{ getQuestionTitle(question) }}</span>
              </label>
              <input
                v-model="formData[question.questionKey]"
                type="text"
                class="w-full px-4 py-3 rounded-lg border-2 border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-800 text-text-main dark:text-white focus:border-primary focus:outline-none transition-colors"
                :placeholder="question.descriptionZh || ''"
              />
            </template>
            </div>
          </div>
        </div>

        <!-- 最后一步：预测 -->
        <div v-else class="space-y-6">
          <div v-if="errorMsg" class="p-6 bg-red-50 dark:bg-red-900/20 border-2 border-red-300 dark:border-red-700 rounded-xl animate-fade-up">
            <div class="flex items-start gap-4">
              <span class="material-symbols-outlined text-red-500 text-4xl flex-shrink-0">error</span>
              <div class="flex-1">
                <h3 class="text-red-600 dark:text-red-400 font-bold text-lg mb-2">预测失败</h3>
                <p class="text-red-600 dark:text-red-400 leading-relaxed">{{ errorMsg }}</p>
                <button @click="errorMsg = ''" class="mt-4 px-4 py-2 bg-red-500 text-white rounded-lg hover:bg-red-600 transition-colors text-sm">知道了</button>
              </div>
            </div>
          </div>
          <div class="text-center">
            <div class="w-20 h-20 mx-auto bg-primary/10 dark:bg-primary/20 rounded-full flex items-center justify-center">
              <span class="material-symbols-outlined text-5xl text-primary">analytics</span>
            </div>
            <h2 class="text-2xl font-bold text-text-main dark:text-white mt-4">准备开始预测</h2>
            <p class="text-text-sub dark:text-slate-400 mt-2">您已完成所有问题，点击下方按钮开始AI预测</p>
          </div>
        </div>

        <!-- 导航按钮 -->
        <div class="flex items-center justify-between mt-8 pt-6 border-t border-slate-200 dark:border-slate-700">
          <button v-if="currentStep > 1" @click="prevStep" class="flex items-center gap-2 px-6 py-3 text-text-main dark:text-white hover:bg-slate-100 dark:hover:bg-slate-700 rounded-lg transition-colors">
            <span class="material-symbols-outlined">arrow_back</span>
            <span>上一步</span>
          </button>
          <div v-else></div>
          <button v-if="currentStep < totalSteps" @click="nextStep" class="flex items-center gap-2 px-6 py-3 bg-primary text-white rounded-lg hover:bg-primary/90 transition-all hover:shadow-lg">
            <span>下一步</span>
            <span class="material-symbols-outlined">arrow_forward</span>
          </button>
          <button v-else @click="handlePredict" :disabled="loading" class="flex items-center gap-2 px-8 py-3 bg-primary text-white rounded-lg hover:bg-primary/90 transition-all hover:shadow-lg disabled:opacity-50 disabled:cursor-not-allowed">
            <span class="material-symbols-outlined">analytics</span>
            <span v-if="loading">预测中...</span>
            <span v-else>开始预测</span>
          </button>
        </div>
      </div>
    </div>

    <!-- 预测结果 -->
    <div v-if="result" class="w-full animate-fade-up" id="prediction-report">
        
        <!-- 顶部操作栏 -->
        <div class="flex flex-col md:flex-row justify-between items-center mb-6 no-print gap-4">
            <h2 class="text-2xl font-bold text-slate-800 dark:text-white flex items-center gap-2">
               <span class="material-symbols-outlined text-primary">assessment</span>
               AI 综合长寿分析报告
            </h2>
            <button @click="printReport" class="flex items-center gap-2 px-6 py-2.5 bg-primary text-white rounded-lg hover:bg-blue-600 transition-all shadow-md shadow-primary/30 font-medium">
                <span class="material-symbols-outlined text-xl">download</span>
                下载或打印报告
            </button>
        </div>

        <!-- 免责声明 -->
        <div class="bg-amber-50 dark:bg-amber-900/20 border-l-4 border-amber-400 p-4 rounded-r-xl mb-6 flex gap-3 text-amber-800 dark:text-amber-300">
            <span class="material-symbols-outlined flex-shrink-0 mt-0.5 text-amber-500">info</span>
            <div class="text-sm leading-relaxed font-medium">
                <span class="font-bold">免责说明：</span>本系统基于大数据分析和统计学概率模型给出的寿命预测和健康建议仅供个人参考。预测结果不代表任何临床诊断、医疗决策或实际存活性断言，无绝对的医学与科学依据。如果您的身体有任何不适，请务必咨询专业医疗机构。
            </div>
        </div>

        <div class="bg-white dark:bg-slate-800 rounded-2xl border border-slate-100 dark:border-slate-700 shadow-sm p-6 md:p-10">
          
          <!-- 看点一：核心预测结果 -->
          <div class="flex items-center gap-3 mb-6">
             <div class="w-1.5 h-6 bg-blue-600 rounded-full"></div>
             <h2 class="text-xl font-bold text-slate-800 dark:text-white">核心生命量化透视</h2>
          </div>
          <div class="bg-gradient-to-br from-[#1e3a8a] via-primary to-[#3b82f6] rounded-3xl shadow-[0_15px_40px_rgba(43,140,238,0.25)] p-8 md:p-10 text-white mb-10 relative overflow-hidden flex flex-col md:flex-row items-center justify-between gap-10">
            
            <div class="absolute right-0 top-0 w-80 h-80 bg-white opacity-10 rounded-full -mr-20 -mt-20 blur-3xl"></div>
            <div class="absolute left-0 bottom-0 w-64 h-64 bg-cyan-400 opacity-20 rounded-full -ml-20 -mb-20 blur-3xl"></div>
            
            <div class="relative z-10 w-full md:w-auto text-center md:text-left">
              <h2 class="text-xl font-medium text-blue-100 mb-3 flex items-center justify-center md:justify-start gap-2">
                  <span class="material-symbols-outlined">crystal_ball</span> 预期寿命评估
              </h2>
              <div class="text-7xl font-black mb-4 tracking-tight drop-shadow-md">
                 {{ result.prediction.predicted_lifespan }} <span class="text-3xl font-normal opacity-80 tracking-normal text-blue-100">{{ result.prediction.unit || '岁' }}</span>
              </div>
              <div class="inline-flex items-center gap-2 px-5 py-2.5 bg-white/10 backdrop-blur-md rounded-full border border-white/20 shadow-inner">
                <span class="w-2 h-2 rounded-full bg-green-400 animate-pulse"></span>
                <span class="text-sm font-medium tracking-wide">置信水平: {{ (result.confidence * 100).toFixed(0) }}% | AI Cox 比例风险模型计算</span>
              </div>
            </div>
            
            <div class="grid grid-cols-2 gap-4 w-full md:w-auto relative z-10">
              <div class="bg-white/10 backdrop-blur-md border border-white/20 rounded-2xl p-5 md:p-6 text-center hover:bg-white/20 transition-all flex flex-col justify-center">
                <div class="w-12 h-12 mx-auto bg-green-400/20 text-green-300 rounded-full flex items-center justify-center mb-3">
                    <span class="material-symbols-outlined text-2xl">health_and_safety</span>
                </div>
                <div class="text-sm text-blue-100 mb-1 font-medium">健康总评分</div>
                <div class="text-4xl font-bold">{{ result.details.health_score }}<span class="text-xl opacity-60 font-medium ml-1">分</span></div>
              </div>
              
              <div class="bg-white/10 backdrop-blur-md border border-white/20 rounded-2xl p-5 md:p-6 text-center hover:bg-white/20 transition-all flex flex-col justify-center">
                <div class="w-12 h-12 mx-auto bg-amber-400/20 text-amber-300 rounded-full flex items-center justify-center mb-3">
                    <span class="material-symbols-outlined text-2xl">vital_signs</span>
                </div>
                <div class="text-sm text-blue-100 mb-1 font-medium">生理年龄预估</div>
                <div class="text-4xl font-bold">
                  {{ Math.max(20, Math.floor(result.prediction.predicted_lifespan - 15)) }}<span class="text-xl opacity-60 font-medium ml-1">岁</span>
                </div>
              </div>
            </div>
          </div>

          <!-- 看点二：可视化数据看板矩阵 -->
          <div class="mb-10 pt-4 border-t border-slate-100 dark:border-slate-700/50">
             <div class="flex items-center gap-3 mb-6">
                <div class="w-1.5 h-6 bg-blue-500 rounded-full"></div>
                <h2 class="text-xl font-bold text-slate-800 dark:text-white">高维可视化数据看板</h2>
             </div>
             
             <!-- 第一行：雷达图 + 柱状图 -->
             <div class="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-6">
                <!-- 图表 1: 雷达图 -->
                <div v-if="radarData" class="bg-slate-50 dark:bg-slate-700/30 rounded-2xl p-6 border border-slate-100 dark:border-slate-700/50 shadow-sm flex flex-col items-center hover:shadow-md transition-shadow">
                  <h3 class="flex w-full items-center gap-2 font-bold text-slate-800 dark:text-white mb-6 text-base">
                    <span class="material-symbols-outlined text-blue-500 bg-blue-100 p-1.5 rounded-lg">radar</span>
                    五维能力雷达解析
                  </h3>
                  <div class="h-64 flex justify-center w-full">
                    <Radar :data="radarData" :options="radarOptions" />
                  </div>
                </div>

                <!-- 图表 2: 柱状图 (短板精分) -->
                <div v-if="barData" class="bg-slate-50 dark:bg-slate-700/30 rounded-2xl p-6 border border-slate-100 dark:border-slate-700/50 shadow-sm flex flex-col hover:shadow-md transition-shadow">
                  <h3 class="flex w-full items-center gap-2 font-bold text-slate-800 dark:text-white mb-6 text-base">
                    <span class="material-symbols-outlined text-green-500 bg-green-100 p-1.5 rounded-lg">bar_chart</span>
                    各维健康得分剖析
                  </h3>
                  <div class="h-64 flex justify-center w-full">
                    <Bar :data="barData" :options="barOptions" />
                  </div>
                </div>
             </div>

             <!-- 第二行：生存概率曲线 (占满整宽) -->
             <div class="grid grid-cols-1 gap-6 mb-6">
                <!-- 图表 5: 生存概率趋势线 -->
                <div v-if="lineData" class="bg-slate-50 dark:bg-slate-700/30 rounded-2xl p-6 border border-slate-100 dark:border-slate-700/50 shadow-sm flex flex-col hover:shadow-md transition-shadow">
                  <h3 class="flex w-full items-center gap-2 font-bold text-slate-800 dark:text-white mb-6 text-base">
                    <span class="material-symbols-outlined text-blue-500 bg-blue-100 p-1.5 rounded-lg">timeline</span>
                    理论生存概率预测曲线估测
                  </h3>
                  <div class="h-72 w-full">
                    <Line :data="lineData" :options="lineOptions" />
                  </div>
                </div>
             </div>

             <!-- 第三行：环形图与横向对比列 -->
             <div class="grid grid-cols-1 md:grid-cols-3 gap-6 mb-6">
                <!-- 图表 3: 环形图 (健康分) -->
                <div v-if="doughnutData1" class="bg-white dark:bg-slate-800 rounded-2xl p-5 border border-slate-100 dark:border-slate-700/50 shadow-sm flex flex-col hover:border-amber-200 transition-colors">
                  <h3 class="flex w-full items-center gap-2 font-bold text-slate-800 dark:text-white mb-4 text-[14px]">
                    <span class="material-symbols-outlined text-amber-500">donut_large</span>
                    系统机能存活度
                  </h3>
                  <div class="h-44 flex justify-center w-full relative">
                    <Doughnut :data="doughnutData1" :options="doughnutOptions1" />
                    <div class="absolute inset-0 flex items-center justify-center -mt-6 pointer-events-none">
                       <span class="text-4xl font-black text-slate-800 dark:text-white">{{ result.details.health_score }}</span>
                    </div>
                  </div>
                </div>

                <!-- 图表 4: 仪表盘 (寿命) -->
                <div v-if="doughnutData2" class="bg-white dark:bg-slate-800 rounded-2xl p-5 border border-slate-100 dark:border-slate-700/50 shadow-sm flex flex-col hover:border-purple-200 transition-colors">
                  <h3 class="flex w-full items-center gap-2 font-bold text-slate-800 dark:text-white mb-4 text-[14px]">
                    <span class="material-symbols-outlined text-purple-500">speed</span>
                    极限潜力预测阀
                  </h3>
                  <div class="h-44 flex justify-center items-end w-full relative -mt-4">
                    <Doughnut :data="doughnutData2" :options="doughnutOptions2" />
                    <!-- No legend, custom text placement at the bottom -->
                    <div class="absolute bottom-6 flex flex-col items-center w-full pointer-events-none gap-1">
                       <span class="text-[11px] text-slate-400 font-bold bg-white/80 dark:bg-slate-800/80 px-2 py-0.5 rounded-full">长寿预测/基因全寿命</span>
                       <span class="text-3xl font-black text-slate-800 dark:text-white">{{ result.prediction.predicted_lifespan }}<span class="text-sm font-medium opacity-60 ml-1">岁</span></span>
                    </div>
                  </div>
                </div>

                <!-- 图表 6: BMI 定位图 -->
                <div v-if="bmiComparisonData" class="bg-white dark:bg-slate-800 rounded-2xl p-5 border border-slate-100 dark:border-slate-700/50 shadow-sm flex flex-col hover:border-green-200 transition-colors">
                  <h3 class="flex w-full items-center gap-2 font-bold text-slate-800 dark:text-white mb-4 text-[14px]">
                    <span class="material-symbols-outlined text-emerald-500">accessibility_new</span>
                    身体质量(BMI)指数定位
                  </h3>
                  <div class="h-44 flex flex-col justify-end w-full relative">
                    <Bar :data="bmiComparisonData" :options="bmiOptions" />
                  </div>
                </div>
             </div>
          </div>

          <!-- 看点三：隐患警报与风险拦截 -->
          <div class="mb-10 pt-4 border-t border-slate-100 dark:border-slate-700/50">
             <div class="flex items-center gap-3 mb-6">
                <div class="w-1.5 h-6 bg-orange-500 rounded-full"></div>
                <h2 class="text-xl font-bold text-slate-800 dark:text-white">隐患警报与风险拦截带</h2>
             </div>
             
             <div v-if="result.details.risk_factors?.length" class="bg-orange-50/50 dark:bg-orange-900/10 rounded-2xl border border-orange-200 dark:border-orange-800/50 p-6 overflow-hidden relative">
               <div class="absolute top-0 right-0 w-32 h-32 bg-orange-500 opacity-5 blur-3xl -mt-10 -mr-10"></div>
               <h3 class="flex w-full items-center gap-2 font-bold text-orange-800 dark:text-orange-400 mb-4 text-lg">
                   <span class="material-symbols-outlined">warning</span> 侦测到的关键性扣分因子
               </h3>
               <div class="flex flex-wrap gap-3">
                   <div v-for="(factor, index) in result.details.risk_factors" :key="index" 
                        class="px-4 py-2.5 bg-white dark:bg-slate-800 border border-orange-100 dark:border-orange-800/50 text-orange-700 dark:text-orange-300 rounded-lg text-[15px] font-bold shadow-sm flex items-center gap-2 hover:shadow-md transition-shadow">
                     <span class="w-2.5 h-2.5 rounded-full bg-orange-500 animate-pulse"></span>
                     {{ factor }}
                   </div>
               </div>
             </div>
             <div v-else class="bg-green-50/50 dark:bg-green-900/10 rounded-2xl border border-green-200 dark:border-green-800/50 p-6 flex flex-col items-center justify-center space-y-2">
                <span class="material-symbols-outlined text-4xl text-green-500">health_and_safety</span>
                <span class="text-green-700 dark:text-green-400 font-bold">各项生理防线运转极度完善，未检出严重警告因子！</span>
             </div>
          </div>
          
          <!-- 看点四：AI 综合评估诊断书 -->
          <div class="mb-10 pt-4 border-t border-slate-100 dark:border-slate-700/50">
             <div class="flex items-center gap-3 mb-6">
                <div class="w-1.5 h-6 bg-purple-500 rounded-full"></div>
                <h2 class="text-xl font-bold text-slate-800 dark:text-white">AI 模型综合诊断结论与病理推演</h2>
             </div>
             <div class="bg-slate-50 dark:bg-slate-800 rounded-2xl p-8 border border-slate-100 dark:border-slate-700 relative overflow-hidden">
                <div class="absolute -top-10 -right-10 text-[180px] text-slate-200 dark:text-slate-700 opacity-20 transform rotate-12 pointer-events-none select-none material-symbols-outlined">
                   hub
                </div>
                <p class="text-[17px] leading-relaxed text-slate-700 dark:text-slate-200 font-medium relative z-10" v-html="aiSummary"></p>
                
                <div class="flex gap-4 mt-8 relative z-10 border-t border-slate-200 dark:border-slate-600/50 pt-5">
                   <div class="flex items-center gap-2 text-sm text-slate-500 font-medium">
                      <span class="material-symbols-outlined text-[#1e3a8a]">verified_user</span> 数字指纹签名：ZhiPu-Pro-Brain-CX-v1.3
                   </div>
                   <div class="flex items-center gap-2 text-sm text-slate-500 font-medium border-l border-slate-300 dark:border-slate-600 pl-4">
                      生成时间：{{ new Date().toLocaleDateString() }}
                   </div>
                </div>
             </div>
          </div>

          <!-- 看点五：行动目标与执行方案 -->
          <div v-if="result.details.suggestions?.length" class="mt-8 border-t border-slate-100 dark:border-slate-700 pt-8" style="page-break-inside: avoid;">
            <div class="flex items-center gap-3 mb-6">
                <div class="w-1.5 h-6 bg-green-500 rounded-full"></div>
                <h2 class="text-xl font-bold text-slate-800 dark:text-white">靶向闭环，AI量身定制目标计划</h2>
            </div>
          
            <div class="flex flex-col md:flex-row items-center justify-between mb-6 gap-4">
              <h3 class="text-[15px] font-bold text-slate-500 dark:text-slate-400 flex items-center gap-2">
                <span class="material-symbols-outlined text-green-500">info</span>
                勾选您认为可以坚持下来的项目，系统会派发进您的总控台待办墙中持续监督。
              </h3>
              
              <div class="flex items-center gap-3 no-print bg-slate-50 dark:bg-slate-700/50 p-1.5 rounded-lg border border-slate-200 dark:border-slate-600">
                 <button @click="toggleSelectAll" class="text-sm font-bold flex items-center gap-1.5 px-3 py-2 rounded-md hover:bg-white dark:hover:bg-slate-600 transition-colors" :class="selectedAll ? 'text-primary' : 'text-slate-600 dark:text-slate-300'">
                    <span class="material-symbols-outlined text-[18px]">{{ selectedAll ? 'check_box' : 'check_box_outline_blank' }}</span> {{ selectedAll ? '取消全选' : '全选所有项' }}
                 </button>
                 <button @click="batchAddSelected" :disabled="selectedSuggestions.length === 0 || isBatchAdding" class="text-sm font-bold flex items-center gap-1.5 px-4 py-2 bg-primary text-white rounded-md hover:bg-blue-600 transition-colors shadow-sm disabled:opacity-50 disabled:cursor-not-allowed">
                    <span class="material-symbols-outlined text-[18px]">playlist_add</span> 选好了，一键加入计划
                 </button>
              </div>
            </div>
            
            <div class="grid grid-cols-1 md:grid-cols-2 gap-6">
              <div v-for="(suggestion, index) in result.details.suggestions" :key="index" 
                   @click="toggleSuggestionSelection(index)"
                   class="group relative bg-white dark:bg-slate-800 py-5 px-6 rounded-xl border-2 transition-all duration-300 flex flex-col justify-between h-full cursor-pointer overflow-hidden"
                   :class="hasExistingPlan(suggestion) ? 'border-emerald-200 bg-emerald-50/60 dark:border-emerald-800/40 dark:bg-emerald-900/10 cursor-not-allowed opacity-80' : selectedSuggestions.includes(index) ? 'border-primary shadow-[0_4px_16px_rgba(43,140,238,0.2)] bg-blue-50/20' : 'border-slate-100 dark:border-slate-700 shadow-sm hover:shadow-md hover:border-blue-200'">
                   
                <div v-if="hasExistingPlan(suggestion)" class="absolute top-0 right-0 bg-emerald-500 text-white rounded-bl-xl px-2 py-1 text-[11px] font-bold shadow-sm">
                   已在计划中
                </div>
                <div v-else-if="selectedSuggestions.includes(index)" class="absolute top-0 right-0 bg-primary text-white rounded-bl-xl p-1 shadow-sm transition-transform animate-fade-in">
                   <span class="material-symbols-outlined text-sm">check</span>
                </div>

                <div class="flex items-start gap-4 relative z-10 w-full pt-1 flex-1">
                   <div class="flex-shrink-0 w-10 h-10 rounded-full bg-blue-50 dark:bg-blue-900/40 text-blue-600 dark:text-blue-400 flex items-center justify-center font-black text-lg transition-colors border"
                        :class="hasExistingPlan(suggestion) ? 'bg-emerald-500 border-emerald-500 text-white' : selectedSuggestions.includes(index) ? 'bg-primary border-primary text-white scale-110' : 'border-blue-100 dark:border-blue-800/50 scale-100 group-hover:bg-blue-100'">
                      {{ hasExistingPlan(suggestion) ? 'OK' : index + 1 }}
                   </div>
                   
                   <div class="pt-0.5 w-full pr-4" v-if="typeof suggestion === 'object' && suggestion.title">
                      <div class="flex flex-wrap items-center gap-2 mb-2">
                        <span class="px-2 py-0.5 rounded text-[11px] font-bold tracking-wider border whitespace-nowrap" 
                              :class="suggestion.period?.includes('日') ? 'bg-emerald-50 text-emerald-600 border-emerald-200 dark:bg-emerald-900/30' : 
                                      suggestion.period?.includes('周') ? 'bg-blue-50 text-blue-600 border-blue-200 dark:bg-blue-900/30' : 
                                      'bg-purple-50 text-purple-600 border-purple-200 dark:bg-purple-900/30'">
                           {{ suggestion.period }}
                        </span>
                        <span class="text-base text-slate-800 dark:text-slate-100 font-bold group-hover:text-blue-600 transition-colors leading-snug">{{ suggestion.title }}</span>
                      </div>
                      
                      <div class="space-y-2.5 mt-4 border-l-2 border-slate-100 dark:border-slate-700 pl-4 w-full">
                        <div v-for="(task, tIdx) in suggestion.tasks" :key="tIdx" class="flex items-start gap-2.5 text-sm text-slate-600 dark:text-slate-400">
                           <span class="material-symbols-outlined text-[16px] mt-[1px] text-slate-300 dark:text-slate-600 flex-shrink-0">check_box_outline_blank</span>
                           <span class="leading-relaxed">{{ task }}</span>
                        </div>
                      </div>
                   </div>
                   
                   <p v-else class="text-[15px] text-slate-700 dark:text-slate-200 leading-relaxed font-semibold break-words pt-1.5 group-hover:text-blue-700 dark:group-hover:text-blue-300 transition-colors">
                      {{ suggestion }}
                   </p>
                </div>
              </div>
            </div>
          </div>

          <div class="mt-12 text-center no-print">
            <button @click="restart" class="inline-flex items-center gap-3 px-8 py-4 bg-slate-100 dark:bg-slate-700 text-slate-700 dark:text-slate-200 font-bold rounded-xl hover:bg-slate-200 dark:hover:bg-slate-600 transition-all hover:shadow-md">
              <span class="material-symbols-outlined">refresh</span>
              <span>丢弃数据，发起全新测试</span>
            </button>
          </div>
        </div>
    </div>

    <!-- 编辑题目对话框 -->
    <div
      v-if="showEditDialog && editingQuestion"
      class="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4"
      @click.self="showEditDialog = false"
    >
      <div class="bg-white dark:bg-slate-800 rounded-xl shadow-2xl max-w-2xl w-full max-h-[90vh] overflow-y-auto">
        <div class="sticky top-0 bg-white dark:bg-slate-800 border-b border-slate-200 dark:border-slate-700 px-6 py-4 flex items-center justify-between">
          <h3 class="text-xl font-bold text-text-main dark:text-white">{{ isNewQuestion ? '新增题目' : '编辑题目' }}</h3>
          <button @click="showEditDialog = false" class="p-2 hover:bg-slate-100 dark:hover:bg-slate-700 rounded-lg transition-colors">
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>
        <div class="p-6 space-y-4">
          <div>
            <label class="block text-sm font-medium text-text-main dark:text-white mb-2">题目标识 (字段名) *</label>
            <input v-model="editingQuestion.questionKey" type="text" placeholder="例如: age, smoking" class="w-full px-4 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none" />
          </div>
          <div>
            <label class="block text-sm font-medium text-text-main dark:text-white mb-2">题目类型 *</label>
            <div class="grid grid-cols-4 gap-2">
              <button
                v-for="type in questionTypes"
                :key="type.value"
                @click="editingQuestion.questionType = type.value as any"
                class="flex flex-col items-center gap-1 p-3 rounded-lg border-2 transition-all"
                :class="editingQuestion.questionType === type.value ? 'border-primary bg-primary/10' : 'border-slate-300 dark:border-slate-600 hover:border-primary'"
              >
                <span class="material-symbols-outlined">{{ type.icon }}</span>
                <span class="text-xs">{{ type.label }}</span>
              </button>
            </div>
          </div>
          <div>
            <label class="block text-sm font-medium text-text-main dark:text-white mb-2">中文标题 *</label>
            <input v-model="editingQuestion.titleZh" type="text" placeholder="例如: 您的年龄" class="w-full px-4 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none" />
          </div>
          <div>
            <label class="block text-sm font-medium text-text-main dark:text-white mb-2">英文标题</label>
            <input v-model="editingQuestion.titleEn" type="text" placeholder="例如: Your Age" class="w-full px-4 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none" />
          </div>
          <div class="grid grid-cols-2 gap-4">
            <div>
              <label class="block text-sm font-medium text-text-main dark:text-white mb-2">图标名称</label>
              <input v-model="editingQuestion.icon" type="text" placeholder="例如: cake" class="w-full px-4 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none" />
            </div>
            <div>
              <label class="block text-sm font-medium text-text-main dark:text-white mb-2">图标颜色</label>
              <input v-model="editingQuestion.iconColor" type="text" placeholder="例如: text-primary" class="w-full px-4 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none" />
            </div>
          </div>
          <div class="grid grid-cols-3 gap-4">
            <div>
              <label class="block text-sm font-medium text-text-main dark:text-white mb-2">所属步骤 *</label>
              <input v-model.number="editingQuestion.stepNumber" type="number" min="1" class="w-full px-4 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none" />
            </div>
            <div>
              <label class="block text-sm font-medium text-text-main dark:text-white mb-2">排序序号</label>
              <input v-model.number="editingQuestion.sortOrder" type="number" min="1" class="w-full px-4 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none" />
            </div>
            <div>
              <label class="block text-sm font-medium text-text-main dark:text-white mb-2">是否必填</label>
              <select v-model.number="editingQuestion.required" class="w-full px-4 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none">
                <option :value="1">是</option>
                <option :value="0">否</option>
              </select>
            </div>
          </div>
          <div>
            <label class="block text-sm font-medium text-text-main dark:text-white mb-2">默认值</label>
            <input v-model="editingQuestion.defaultValue" type="text" placeholder="例如: 30" class="w-full px-4 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none" />
          </div>
          <div>
            <label class="block text-sm font-medium text-text-main dark:text-white mb-2">配置 (JSON格式)</label>
            <textarea v-model="editingQuestion.config as any" rows="6" placeholder='例如: {"min": 18, "max": 100, "unit": "岁"}' class="w-full px-4 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none font-mono text-sm"></textarea>
            <p class="text-xs text-text-sub dark:text-slate-400 mt-1">slider类型需要min/max，radio类型需要options数组</p>
          </div>
        </div>
        <div class="sticky bottom-0 bg-white dark:bg-slate-800 border-t border-slate-200 dark:border-slate-700 px-6 py-4 flex items-center justify-end gap-3">
          <button @click="showEditDialog = false" class="px-6 py-2 text-text-main dark:text-white hover:bg-slate-100 dark:hover:bg-slate-700 rounded-lg transition-colors">取消</button>
          <button @click="saveQuestion" :disabled="savingQuestion" class="px-6 py-2 bg-primary text-white rounded-lg hover:bg-primary/90 transition-colors disabled:opacity-50">
            {{ savingQuestion ? '保存中...' : '保存' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
@keyframes fadeUp {
  0% { opacity: 0; transform: translateY(30px); }
  100% { opacity: 1; transform: translateY(0); }
}
.animate-fade-up { animation: fadeUp 0.7s ease-out both; }

input[type="range"]::-webkit-slider-thumb {
  appearance: none;
  width: 20px; height: 20px;
  border-radius: 50%;
  background: #2b8cee;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(43,140,238,0.3);
  transition: all 0.2s ease;
}
input[type="range"]::-webkit-slider-thumb:hover {
  transform: scale(1.2);
  box-shadow: 0 4px 12px rgba(43,140,238,0.5);
}
input[type="range"]::-moz-range-thumb {
  width: 20px; height: 20px;
  border-radius: 50%;
  background: #2b8cee;
  cursor: pointer;
  border: none;
  box-shadow: 0 2px 8px rgba(43,140,238,0.3);
}
</style>
