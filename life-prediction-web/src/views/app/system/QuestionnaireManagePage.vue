<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { questionnaireApi, type Question } from '@/api/questionnaire'
import draggable from 'vuedraggable'

type EditableQuestion = Partial<Omit<Question, 'config'>> & { config?: string }

type AgeGroupOption = {
  value: string
  label: string
  id: number
}

type QuestionTypeOption = {
  value: Question['questionType']
  label: string
  icon: string
  tone: string
}

type StepSummary = {
  step: number
  title: string
  count: number
  requiredCount: number
}

const loading = ref(false)
const questions = ref<Question[]>([])
const stepQuestionLists = ref<Record<number, Question[]>>({})
const selectedAgeGroup = ref('0-29')
const questionnaireId = ref<number>(1)
const activeStep = ref<number | null>(1)
const searchKeyword = ref('')
const showEditDialog = ref(false)
const editingQuestion = ref<EditableQuestion | null>(null)
const isNewQuestion = ref(false)

const ageGroups: AgeGroupOption[] = [
  { value: '0-29', label: '青年组 (18-29岁)', id: 1 },
  { value: '30-59', label: '中年组 (30-59岁)', id: 2 },
  { value: '60+', label: '老年组 (60+岁)', id: 3 }
]

const questionTypes: QuestionTypeOption[] = [
  { value: 'slider', label: '滑块', icon: 'tune', tone: 'bg-blue-50 text-blue-600 border-blue-200 dark:bg-blue-950/40 dark:text-blue-300 dark:border-blue-800' },
  { value: 'radio', label: '单选', icon: 'radio_button_checked', tone: 'bg-emerald-50 text-emerald-600 border-emerald-200 dark:bg-emerald-950/40 dark:text-emerald-300 dark:border-emerald-800' },
  { value: 'checkbox', label: '多选', icon: 'check_box', tone: 'bg-amber-50 text-amber-600 border-amber-200 dark:bg-amber-950/40 dark:text-amber-300 dark:border-amber-800' },
  { value: 'input', label: '输入', icon: 'edit', tone: 'bg-violet-50 text-violet-600 border-violet-200 dark:bg-violet-950/40 dark:text-violet-300 dark:border-violet-800' }
]

const stepTitleMap: Record<number, string> = {
  1: '基础特征',
  2: '生活习惯与行为',
  3: '生理指标与健康',
  4: '遗传与深层病史',
  5: '环境与微观暴露',
  6: '医疗与防护干预'
}

function getStepTitle(step: number) {
  return stepTitleMap[step] || `步骤 ${step}`
}

function getQuestionTypeMeta(type?: Question['questionType']) {
  return questionTypes.find(item => item.value === type) || questionTypes[0]
}

function previewDefaultValue(value?: string) {
  if (!value) return '未设置'
  return value.length > 28 ? `${value.slice(0, 28)}...` : value
}

function buildStepQuestionLists(source: Question[]) {
  const grouped: Record<number, Question[]> = {}

  ;[...source]
    .sort((a, b) => a.stepNumber - b.stepNumber || a.sortOrder - b.sortOrder)
    .forEach(question => {
      if (!grouped[question.stepNumber]) {
        grouped[question.stepNumber] = []
      }
      grouped[question.stepNumber].push({ ...question })
    })

  stepQuestionLists.value = grouped
}

function syncQuestionsFromStepLists() {
  questions.value = Object.keys(stepQuestionLists.value)
    .map(Number)
    .sort((a, b) => a - b)
    .flatMap(step =>
      (stepQuestionLists.value[step] || []).map((question, index) => ({
        ...question,
        stepNumber: step,
        sortOrder: index + 1
      }))
    )
}

const steps = computed(() => Object.keys(stepQuestionLists.value).map(Number).sort((a, b) => a - b))

watch(steps, (newSteps) => {
  if (newSteps.length === 0) {
    activeStep.value = null
    return
  }

  if (activeStep.value === null || !newSteps.includes(activeStep.value)) {
    activeStep.value = newSteps[0]
  }
}, { immediate: true })

const stepSummaries = computed<StepSummary[]>(() =>
  steps.value.map(step => {
    const list = stepQuestionLists.value[step] || []
    return {
      step,
      title: getStepTitle(step),
      count: list.length,
      requiredCount: list.filter(question => question.required === 1).length
    }
  })
)

const currentAgeGroupLabel = computed(() =>
  ageGroups.find(group => group.value === selectedAgeGroup.value)?.label || selectedAgeGroup.value
)

const totalQuestions = computed(() => questions.value.length)
const requiredQuestions = computed(() => questions.value.filter(question => question.required === 1).length)
const optionalQuestions = computed(() => totalQuestions.value - requiredQuestions.value)

const currentStepSummary = computed(() =>
  stepSummaries.value.find(item => item.step === activeStep.value) || null
)

const activeStepQuestions = computed<Question[]>({
  get() {
    if (activeStep.value === null) return []
    return stepQuestionLists.value[activeStep.value] || []
  },
  set(value) {
    if (activeStep.value === null) return
    stepQuestionLists.value[activeStep.value] = value
  }
})

const normalizedKeyword = computed(() => searchKeyword.value.trim().toLowerCase())
const isSearching = computed(() => normalizedKeyword.value.length > 0)

const filteredQuestions = computed(() => {
  const list = activeStepQuestions.value
  if (!normalizedKeyword.value) return list

  return list.filter(question =>
    [
      question.questionKey,
      question.titleZh,
      question.titleEn,
      question.descriptionZh,
      question.descriptionEn
    ]
      .filter(Boolean)
      .join(' ')
      .toLowerCase()
      .includes(normalizedKeyword.value)
  )
})

async function loadQuestions() {
  loading.value = true
  try {
    const res = await questionnaireApi.getQuestions(questionnaireId.value)
    if (res.code === 200) {
      questions.value = res.data || []
      buildStepQuestionLists(questions.value)
    }
  } catch (error) {
    console.error('加载题目失败:', error)
  } finally {
    loading.value = false
  }
}

function changeAgeGroup(ageGroup: string) {
  selectedAgeGroup.value = ageGroup
  searchKeyword.value = ''
  const group = ageGroups.find(item => item.value === ageGroup)
  if (!group) return
  questionnaireId.value = group.id
  loadQuestions()
}

function selectStep(step: number) {
  activeStep.value = step
}

function clearSearch() {
  searchKeyword.value = ''
}

function openAddDialog() {
  const defaultStep = activeStep.value || 1
  isNewQuestion.value = true
  editingQuestion.value = {
    questionnaireId: questionnaireId.value,
    questionKey: '',
    questionType: 'slider',
    titleZh: '',
    titleEn: '',
    icon: 'help',
    iconColor: 'text-primary',
    required: 1,
    sortOrder: (stepQuestionLists.value[defaultStep] || []).length + 1,
    stepNumber: defaultStep,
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
    config: question.config ? JSON.stringify(question.config, null, 2) : '{}'
  }
  showEditDialog.value = true
}

function closeEditDialog() {
  showEditDialog.value = false
  editingQuestion.value = null
}

async function saveQuestion() {
  if (!editingQuestion.value) return

  loading.value = true
  try {
    const data: Partial<Question> = {
      ...editingQuestion.value,
      config: editingQuestion.value.config ? JSON.parse(editingQuestion.value.config) : {}
    }

    if (isNewQuestion.value) {
      const res = await questionnaireApi.addQuestion(data)
      if (res.code === 200) {
        showMessage('新增成功', 'success')
      }
    } else {
      const res = await questionnaireApi.updateQuestion(editingQuestion.value.id!, data)
      if (res.code === 200) {
        showMessage('更新成功', 'success')
      }
    }

    await loadQuestions()
    closeEditDialog()
  } catch (error: any) {
    showMessage(error.message || '保存失败', 'error')
  } finally {
    loading.value = false
  }
}

async function deleteQuestion(id: number) {
  if (!confirm('确定要删除这个题目吗？')) return

  loading.value = true
  try {
    const res = await questionnaireApi.deleteQuestion(id)
    if (res.code === 200) {
      showMessage('删除成功', 'success')
      await loadQuestions()
    }
  } catch (error: any) {
    showMessage(error.message || '删除失败', 'error')
  } finally {
    loading.value = false
  }
}

async function onDragEnd() {
  syncQuestionsFromStepLists()
  const orders = questions.value.map((question, index) => ({
    id: question.id,
    sortOrder: index + 1
  }))

  try {
    await questionnaireApi.reorderQuestions(orders)
    showMessage('排序已更新', 'success')
  } catch (error: any) {
    showMessage(error.message || '排序更新失败', 'error')
    await loadQuestions()
  }
}

function showMessage(message: string, type: 'success' | 'error') {
  const div = document.createElement('div')
  div.className = `fixed top-4 right-4 z-50 rounded-2xl px-5 py-3 shadow-xl ${
    type === 'success' ? 'bg-emerald-500 text-white' : 'bg-rose-500 text-white'
  }`
  div.textContent = message
  document.body.appendChild(div)

  setTimeout(() => {
    div.remove()
  }, 2600)
}

onMounted(() => {
  loadQuestions()
})
</script>

<template>
  <div class="flex flex-col gap-6 pb-8">
    <section class="flex flex-col gap-4 rounded-[2rem] bg-gradient-to-br from-slate-900 via-slate-800 to-blue-950 px-6 py-7 text-white shadow-[0_24px_60px_-28px_rgba(15,23,42,0.85)] animate-fade-up md:flex-row md:items-end md:justify-between">
      <div class="max-w-3xl space-y-3">
        <span class="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-3 py-1 text-[11px] font-bold uppercase tracking-[0.24em] text-slate-200">
          <span class="material-symbols-outlined text-base">tune</span>
          Questionnaire Studio
        </span>
        <div class="space-y-2">
          <h1 class="text-3xl font-black tracking-tight md:text-4xl">题目管理</h1>
          <p class="max-w-2xl text-sm leading-6 text-slate-300 md:text-base">
            支持搜索过滤和拖拽排序，编辑效率会高很多。
          </p>
        </div>
      </div>

      <button
        @click="openAddDialog"
        class="inline-flex items-center justify-center gap-2 rounded-2xl bg-white px-5 py-3 text-sm font-bold text-slate-900 transition-all hover:-translate-y-0.5 hover:shadow-xl"
      >
        <span class="material-symbols-outlined text-[20px]">add_circle</span>
        新增题目
      </button>
    </section>

    <section class="grid grid-cols-1 gap-4 md:grid-cols-3">
      <div class="rounded-[1.75rem] border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-700 dark:bg-slate-800 animate-fade-up" style="animation-delay: 80ms">
        <div class="flex items-start justify-between">
          <div class="space-y-1">
            <p class="text-[11px] font-black uppercase tracking-[0.2em] text-slate-400">Total Questions</p>
            <p class="text-3xl font-black text-slate-900 dark:text-white">{{ totalQuestions }}</p>
          </div>
          <div class="flex size-12 items-center justify-center rounded-2xl bg-blue-50 text-blue-600 dark:bg-blue-950/40 dark:text-blue-300">
            <span class="material-symbols-outlined">quiz</span>
          </div>
        </div>
        <p class="mt-3 text-sm text-slate-500 dark:text-slate-400">当前年龄段：{{ currentAgeGroupLabel }}</p>
      </div>

      <div class="rounded-[1.75rem] border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-700 dark:bg-slate-800 animate-fade-up" style="animation-delay: 140ms">
        <div class="flex items-start justify-between">
          <div class="space-y-1">
            <p class="text-[11px] font-black uppercase tracking-[0.2em] text-slate-400">Required</p>
            <p class="text-3xl font-black text-slate-900 dark:text-white">{{ requiredQuestions }}</p>
          </div>
          <div class="flex size-12 items-center justify-center rounded-2xl bg-rose-50 text-rose-600 dark:bg-rose-950/40 dark:text-rose-300">
            <span class="material-symbols-outlined">emergency_home</span>
          </div>
        </div>
        <p class="mt-3 text-sm text-slate-500 dark:text-slate-400">必答项数量，建议保持核心指标集中在前几步。</p>
      </div>

      <div class="rounded-[1.75rem] border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-700 dark:bg-slate-800 animate-fade-up" style="animation-delay: 200ms">
        <div class="flex items-start justify-between">
          <div class="space-y-1">
            <p class="text-[11px] font-black uppercase tracking-[0.2em] text-slate-400">Optional</p>
            <p class="text-3xl font-black text-slate-900 dark:text-white">{{ optionalQuestions }}</p>
          </div>
          <div class="flex size-12 items-center justify-center rounded-2xl bg-emerald-50 text-emerald-600 dark:bg-emerald-950/40 dark:text-emerald-300">
            <span class="material-symbols-outlined">checklist</span>
          </div>
        </div>
        <p class="mt-3 text-sm text-slate-500 dark:text-slate-400">可选题建议只保留高价值信息，避免问卷过长。</p>
      </div>
    </section>

    <section class="rounded-[2rem] border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-700 dark:bg-slate-800 animate-fade-up" style="animation-delay: 260ms">
      <div class="flex flex-col gap-4 xl:flex-row xl:items-center xl:justify-between">
        <div class="flex flex-wrap gap-3">
          <button
            v-for="group in ageGroups"
            :key="group.value"
            @click="changeAgeGroup(group.value)"
            class="rounded-2xl border px-4 py-3 text-sm font-bold transition-all"
            :class="selectedAgeGroup === group.value
              ? 'border-primary bg-primary text-white shadow-lg shadow-primary/20'
              : 'border-slate-200 bg-slate-50 text-slate-700 hover:border-primary/40 hover:bg-white dark:border-slate-600 dark:bg-slate-700/60 dark:text-slate-200 dark:hover:border-primary/50'"
          >
            {{ group.label }}
          </button>
        </div>

        <div class="relative w-full xl:max-w-sm">
          <span class="material-symbols-outlined pointer-events-none absolute left-4 top-1/2 -translate-y-1/2 text-slate-400">search</span>
          <input
            v-model="searchKeyword"
            type="text"
            placeholder="搜索题目标题、字段名"
            class="w-full rounded-2xl border border-slate-200 bg-slate-50 py-3 pl-12 pr-12 text-sm text-slate-800 outline-none transition-all focus:border-primary focus:bg-white focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700/60 dark:text-slate-100 dark:focus:bg-slate-700"
          />
          <button
            v-if="searchKeyword"
            @click="clearSearch"
            class="absolute right-3 top-1/2 flex size-8 -translate-y-1/2 items-center justify-center rounded-full text-slate-400 transition-colors hover:bg-slate-200 hover:text-slate-700 dark:hover:bg-slate-600 dark:hover:text-white"
          >
            <span class="material-symbols-outlined text-[18px]">close</span>
          </button>
        </div>
      </div>

      <div class="mt-5 flex gap-3 overflow-x-auto pb-1">
        <button
          v-for="summary in stepSummaries"
          :key="summary.step"
          @click="selectStep(summary.step)"
          class="min-w-[180px] rounded-[1.5rem] border px-4 py-4 text-left transition-all"
          :class="activeStep === summary.step
            ? 'border-primary bg-primary text-white shadow-lg shadow-primary/20'
            : 'border-slate-200 bg-slate-50 text-slate-700 hover:border-primary/40 hover:bg-white dark:border-slate-600 dark:bg-slate-700/60 dark:text-slate-200 dark:hover:border-primary/40'"
        >
          <div class="flex items-center justify-between">
            <span class="text-[11px] font-black uppercase tracking-[0.18em]" :class="activeStep === summary.step ? 'text-white/75' : 'text-slate-400'">
              Step {{ summary.step }}
            </span>
            <span class="rounded-full px-2 py-0.5 text-xs font-bold" :class="activeStep === summary.step ? 'bg-white/15 text-white' : 'bg-slate-200 text-slate-600 dark:bg-slate-600 dark:text-slate-100'">
              {{ summary.count }}
            </span>
          </div>
          <div class="mt-2 text-sm font-bold">{{ summary.title }}</div>
          <div class="mt-1 text-xs" :class="activeStep === summary.step ? 'text-white/75' : 'text-slate-500 dark:text-slate-400'">
            必答 {{ summary.requiredCount }} 题
          </div>
        </button>
      </div>
    </section>

    <section class="overflow-hidden rounded-[2rem] border border-slate-200 bg-white shadow-sm dark:border-slate-700 dark:bg-slate-800 animate-fade-up" style="animation-delay: 320ms">
      <div class="flex flex-col gap-4 border-b border-slate-100 px-5 py-5 dark:border-slate-700 lg:flex-row lg:items-center lg:justify-between">
        <div class="space-y-1">
          <div class="flex items-center gap-3">
            <span class="flex size-10 items-center justify-center rounded-2xl bg-primary/10 text-primary dark:bg-primary/20">
              <span class="material-symbols-outlined">view_agenda</span>
            </span>
            <div>
              <h2 class="text-xl font-black text-slate-900 dark:text-white">
                {{ currentStepSummary ? currentStepSummary.title : '暂无题目' }}
              </h2>
              <p class="text-sm text-slate-500 dark:text-slate-400">
                {{ currentStepSummary ? `步骤 ${currentStepSummary.step} · 共 ${currentStepSummary.count} 题` : '当前年龄段还没有题目配置' }}
              </p>
            </div>
          </div>
        </div>

        <div class="flex flex-wrap items-center gap-2">
          <span class="rounded-full bg-slate-100 px-3 py-1 text-xs font-bold text-slate-600 dark:bg-slate-700 dark:text-slate-200">
            当前显示 {{ filteredQuestions.length }} 题
          </span>
          <span v-if="!isSearching" class="rounded-full bg-blue-50 px-3 py-1 text-xs font-bold text-blue-600 dark:bg-blue-950/40 dark:text-blue-300">
            支持拖拽排序
          </span>
          <span v-else class="rounded-full bg-amber-50 px-3 py-1 text-xs font-bold text-amber-600 dark:bg-amber-950/40 dark:text-amber-300">
            搜索模式下仅浏览
          </span>
        </div>
      </div>

      <div v-if="loading" class="flex min-h-[320px] items-center justify-center">
        <div class="flex flex-col items-center gap-4 text-slate-500 dark:text-slate-400">
          <div class="h-12 w-12 animate-spin rounded-full border-4 border-primary border-t-transparent"></div>
          <p class="text-sm font-bold tracking-wide">正在加载题目数据</p>
        </div>
      </div>

      <div v-else-if="!currentStepSummary" class="flex min-h-[320px] flex-col items-center justify-center gap-3 px-6 text-center">
        <span class="material-symbols-outlined text-5xl text-slate-300 dark:text-slate-600">inbox</span>
        <h3 class="text-lg font-bold text-slate-800 dark:text-white">当前年龄段暂无题目</h3>
        <p class="max-w-md text-sm text-slate-500 dark:text-slate-400">可以先新增题目，或者切换到其他年龄段查看已有配置。</p>
      </div>

      <div v-else-if="filteredQuestions.length === 0" class="flex min-h-[320px] flex-col items-center justify-center gap-3 px-6 text-center">
        <span class="material-symbols-outlined text-5xl text-slate-300 dark:text-slate-600">search_off</span>
        <h3 class="text-lg font-bold text-slate-800 dark:text-white">没有匹配的题目</h3>
        <p class="max-w-md text-sm text-slate-500 dark:text-slate-400">换个关键词试试，或者清空搜索后查看当前步骤的全部题目。</p>
        <button
          @click="clearSearch"
          class="rounded-2xl bg-slate-100 px-4 py-2 text-sm font-bold text-slate-700 transition-colors hover:bg-slate-200 dark:bg-slate-700 dark:text-slate-100 dark:hover:bg-slate-600"
        >
          清空搜索
        </button>
      </div>

      <div v-else class="p-5">
        <draggable
          v-if="!isSearching"
          v-model="activeStepQuestions"
          item-key="id"
          handle=".drag-handle"
          class="space-y-3"
          @end="onDragEnd"
        >
          <template #item="{ element: question }">
            <div class="group rounded-[1.5rem] border border-slate-200 bg-slate-50/80 px-4 py-4 transition-all hover:border-primary/30 hover:bg-white hover:shadow-md dark:border-slate-700 dark:bg-slate-800/70 dark:hover:border-primary/40 dark:hover:bg-slate-800">
              <div class="flex flex-col gap-4 lg:flex-row lg:items-start">
                <div class="flex items-start gap-3 lg:flex-1">
                  <button class="drag-handle mt-0.5 flex size-10 flex-shrink-0 items-center justify-center rounded-2xl bg-white text-slate-400 shadow-sm transition-colors hover:text-primary dark:bg-slate-700">
                    <span class="material-symbols-outlined">drag_indicator</span>
                  </button>

                  <div class="flex size-11 flex-shrink-0 items-center justify-center rounded-2xl bg-primary/10 text-primary dark:bg-primary/20" :class="question.iconColor || 'text-primary'">
                    <span class="material-symbols-outlined text-[22px]">{{ question.icon || 'help' }}</span>
                  </div>

                  <div class="min-w-0 flex-1">
                    <div class="flex flex-wrap items-center gap-2">
                      <h3 class="text-base font-bold text-slate-900 dark:text-white">{{ question.titleZh }}</h3>
                      <span class="rounded-full border px-2.5 py-1 text-[11px] font-bold" :class="getQuestionTypeMeta(question.questionType).tone">
                        {{ getQuestionTypeMeta(question.questionType).label }}
                      </span>
                      <span v-if="question.required" class="rounded-full bg-rose-50 px-2.5 py-1 text-[11px] font-bold text-rose-600 dark:bg-rose-950/40 dark:text-rose-300">
                        必答
                      </span>
                    </div>

                    <div class="mt-2 flex flex-wrap items-center gap-x-4 gap-y-2 text-sm text-slate-500 dark:text-slate-400">
                      <span>字段：<code class="rounded bg-slate-200 px-2 py-1 text-[12px] text-slate-700 dark:bg-slate-700 dark:text-slate-100">{{ question.questionKey }}</code></span>
                      <span>排序：{{ question.sortOrder }}</span>
                      <span>默认值：{{ previewDefaultValue(question.defaultValue) }}</span>
                    </div>
                  </div>
                </div>

                <div class="flex items-center gap-2 lg:flex-shrink-0">
                  <button
                    @click="openEditDialog(question)"
                    class="inline-flex items-center gap-1 rounded-2xl px-3 py-2 text-sm font-bold text-primary transition-colors hover:bg-primary/10"
                  >
                    <span class="material-symbols-outlined text-[18px]">edit</span>
                    编辑
                  </button>
                  <button
                    @click="deleteQuestion(question.id)"
                    class="inline-flex items-center gap-1 rounded-2xl px-3 py-2 text-sm font-bold text-rose-500 transition-colors hover:bg-rose-50 dark:hover:bg-rose-950/30"
                  >
                    <span class="material-symbols-outlined text-[18px]">delete</span>
                    删除
                  </button>
                </div>
              </div>
            </div>
          </template>
        </draggable>

        <div v-else class="space-y-3">
          <div
            v-for="question in filteredQuestions"
            :key="question.id"
            class="rounded-[1.5rem] border border-slate-200 bg-slate-50/80 px-4 py-4 dark:border-slate-700 dark:bg-slate-800/70"
          >
            <div class="flex flex-col gap-4 lg:flex-row lg:items-start">
              <div class="flex items-start gap-3 lg:flex-1">
                <div class="flex size-11 flex-shrink-0 items-center justify-center rounded-2xl bg-primary/10 text-primary dark:bg-primary/20" :class="question.iconColor || 'text-primary'">
                  <span class="material-symbols-outlined text-[22px]">{{ question.icon || 'help' }}</span>
                </div>

                <div class="min-w-0 flex-1">
                  <div class="flex flex-wrap items-center gap-2">
                    <h3 class="text-base font-bold text-slate-900 dark:text-white">{{ question.titleZh }}</h3>
                    <span class="rounded-full border px-2.5 py-1 text-[11px] font-bold" :class="getQuestionTypeMeta(question.questionType).tone">
                      {{ getQuestionTypeMeta(question.questionType).label }}
                    </span>
                    <span v-if="question.required" class="rounded-full bg-rose-50 px-2.5 py-1 text-[11px] font-bold text-rose-600 dark:bg-rose-950/40 dark:text-rose-300">
                      必答
                    </span>
                  </div>

                  <div class="mt-2 flex flex-wrap items-center gap-x-4 gap-y-2 text-sm text-slate-500 dark:text-slate-400">
                    <span>字段：<code class="rounded bg-slate-200 px-2 py-1 text-[12px] text-slate-700 dark:bg-slate-700 dark:text-slate-100">{{ question.questionKey }}</code></span>
                    <span>排序：{{ question.sortOrder }}</span>
                    <span>默认值：{{ previewDefaultValue(question.defaultValue) }}</span>
                  </div>
                </div>
              </div>

              <div class="flex items-center gap-2 lg:flex-shrink-0">
                <button
                  @click="openEditDialog(question)"
                  class="inline-flex items-center gap-1 rounded-2xl px-3 py-2 text-sm font-bold text-primary transition-colors hover:bg-primary/10"
                >
                  <span class="material-symbols-outlined text-[18px]">edit</span>
                  编辑
                </button>
                <button
                  @click="deleteQuestion(question.id)"
                  class="inline-flex items-center gap-1 rounded-2xl px-3 py-2 text-sm font-bold text-rose-500 transition-colors hover:bg-rose-50 dark:hover:bg-rose-950/30"
                >
                  <span class="material-symbols-outlined text-[18px]">delete</span>
                  删除
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <div
      v-if="showEditDialog && editingQuestion"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-sm"
      @click.self="closeEditDialog"
    >
      <div class="max-h-[90vh] w-full max-w-3xl overflow-y-auto rounded-[2rem] bg-white shadow-2xl dark:bg-slate-800">
        <div class="sticky top-0 flex items-center justify-between border-b border-slate-200 bg-white px-6 py-5 dark:border-slate-700 dark:bg-slate-800">
          <div>
            <h3 class="text-xl font-black text-slate-900 dark:text-white">{{ isNewQuestion ? '新增题目' : '编辑题目' }}</h3>
            <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">修改字段、类型、步骤和 JSON 配置。</p>
          </div>
          <button
            @click="closeEditDialog"
            class="flex size-10 items-center justify-center rounded-2xl text-slate-400 transition-colors hover:bg-slate-100 hover:text-slate-700 dark:hover:bg-slate-700 dark:hover:text-white"
          >
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>

        <div class="space-y-5 p-6">
          <div class="grid grid-cols-1 gap-5 lg:grid-cols-2">
            <div class="lg:col-span-2">
              <label class="mb-2 block text-sm font-bold text-slate-800 dark:text-slate-100">题目标识 *</label>
              <input
                v-model="editingQuestion.questionKey"
                type="text"
                placeholder="例如：age、smoking、bmi"
                class="w-full rounded-2xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-800 outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-100"
              />
            </div>

            <div class="lg:col-span-2">
              <label class="mb-2 block text-sm font-bold text-slate-800 dark:text-slate-100">题目类型 *</label>
              <div class="grid grid-cols-2 gap-3 md:grid-cols-4">
                <button
                  v-for="type in questionTypes"
                  :key="type.value"
                  @click="editingQuestion.questionType = type.value"
                  class="rounded-2xl border px-3 py-4 transition-all"
                  :class="editingQuestion.questionType === type.value
                    ? 'border-primary bg-primary/10 shadow-sm'
                    : 'border-slate-200 bg-slate-50 hover:border-primary/40 hover:bg-white dark:border-slate-600 dark:bg-slate-700/60 dark:hover:border-primary/40'"
                >
                  <div class="flex flex-col items-center gap-2">
                    <span class="material-symbols-outlined text-[22px]" :class="editingQuestion.questionType === type.value ? 'text-primary' : 'text-slate-500'">{{ type.icon }}</span>
                    <span class="text-sm font-bold text-slate-800 dark:text-slate-100">{{ type.label }}</span>
                  </div>
                </button>
              </div>
            </div>

            <div>
              <label class="mb-2 block text-sm font-bold text-slate-800 dark:text-slate-100">中文标题 *</label>
              <input
                v-model="editingQuestion.titleZh"
                type="text"
                placeholder="例如：您的年龄"
                class="w-full rounded-2xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-800 outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-100"
              />
            </div>

            <div>
              <label class="mb-2 block text-sm font-bold text-slate-800 dark:text-slate-100">英文标题</label>
              <input
                v-model="editingQuestion.titleEn"
                type="text"
                placeholder="For example: Your age"
                class="w-full rounded-2xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-800 outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-100"
              />
            </div>

            <div>
              <label class="mb-2 block text-sm font-bold text-slate-800 dark:text-slate-100">图标名称</label>
              <input
                v-model="editingQuestion.icon"
                type="text"
                placeholder="例如：monitor_heart"
                class="w-full rounded-2xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-800 outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-100"
              />
            </div>

            <div>
              <label class="mb-2 block text-sm font-bold text-slate-800 dark:text-slate-100">图标颜色</label>
              <input
                v-model="editingQuestion.iconColor"
                type="text"
                placeholder="例如：text-primary"
                class="w-full rounded-2xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-800 outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-100"
              />
            </div>

            <div class="grid grid-cols-1 gap-5 md:grid-cols-3 lg:col-span-2">
              <div>
                <label class="mb-2 block text-sm font-bold text-slate-800 dark:text-slate-100">所属步骤 *</label>
                <input
                  v-model.number="editingQuestion.stepNumber"
                  type="number"
                  min="1"
                  class="w-full rounded-2xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-800 outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-100"
                />
              </div>

              <div>
                <label class="mb-2 block text-sm font-bold text-slate-800 dark:text-slate-100">排序号</label>
                <input
                  v-model.number="editingQuestion.sortOrder"
                  type="number"
                  min="1"
                  class="w-full rounded-2xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-800 outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-100"
                />
              </div>

              <div>
                <label class="mb-2 block text-sm font-bold text-slate-800 dark:text-slate-100">是否必答</label>
                <select
                  v-model.number="editingQuestion.required"
                  class="w-full rounded-2xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-800 outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-100"
                >
                  <option :value="1">是</option>
                  <option :value="0">否</option>
                </select>
              </div>
            </div>

            <div class="lg:col-span-2">
              <label class="mb-2 block text-sm font-bold text-slate-800 dark:text-slate-100">默认值</label>
              <input
                v-model="editingQuestion.defaultValue"
                type="text"
                placeholder="例如：30"
                class="w-full rounded-2xl border border-slate-300 bg-white px-4 py-3 text-sm text-slate-800 outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-100"
              />
            </div>

            <div class="lg:col-span-2">
              <label class="mb-2 block text-sm font-bold text-slate-800 dark:text-slate-100">配置 JSON</label>
              <textarea
                v-model="editingQuestion.config"
                rows="8"
                placeholder='例如：{"min":18,"max":100,"step":1,"unit":"岁"}'
                class="w-full rounded-2xl border border-slate-300 bg-white px-4 py-3 font-mono text-sm text-slate-800 outline-none transition-all focus:border-primary focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-100"
              ></textarea>
              <p class="mt-2 text-xs text-slate-500 dark:text-slate-400">滑块题通常配置 `min/max/step`，单选和多选题通常配置 `options` 数组。</p>
            </div>
          </div>
        </div>

        <div class="sticky bottom-0 flex items-center justify-end gap-3 border-t border-slate-200 bg-white px-6 py-4 dark:border-slate-700 dark:bg-slate-800">
          <button
            @click="closeEditDialog"
            class="rounded-2xl px-5 py-3 text-sm font-bold text-slate-600 transition-colors hover:bg-slate-100 hover:text-slate-900 dark:text-slate-300 dark:hover:bg-slate-700 dark:hover:text-white"
          >
            取消
          </button>
          <button
            @click="saveQuestion"
            :disabled="loading"
            class="rounded-2xl bg-primary px-5 py-3 text-sm font-bold text-white transition-all hover:bg-primary/90 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {{ loading ? '保存中...' : '保存题目' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
@keyframes fadeUp {
  0% {
    opacity: 0;
    transform: translateY(28px);
  }
  100% {
    opacity: 1;
    transform: translateY(0);
  }
}

.animate-fade-up {
  animation: fadeUp 0.7s ease-out both;
}
</style>
