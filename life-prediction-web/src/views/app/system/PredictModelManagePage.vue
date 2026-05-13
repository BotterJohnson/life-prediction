<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { predictionApi, type PredictModelInfo } from '@/api/prediction'
import { showRequestError, showSuccess, showWarning } from '@/utils/message'

type ModelMetadata = {
  model_type: string
  metadata: Record<string, any>
}

type SchemaTab = 'input' | 'output'

const loading = ref(false)
const actionLoading = ref(false)
const modelList = ref<PredictModelInfo[]>([])
const selectedModel = ref<PredictModelInfo | null>(null)
const metadata = ref<ModelMetadata | null>(null)
const searchKeyword = ref('')
const schemaTab = ref<SchemaTab>('input')

const filteredModels = computed(() => {
  const keyword = searchKeyword.value.trim().toLowerCase()
  if (!keyword) return modelList.value
  return modelList.value.filter(model =>
    [model.name, model.version, model.description, model.model_type]
      .join(' ')
      .toLowerCase()
      .includes(keyword)
  )
})

const currentSchema = computed(() => {
  if (!selectedModel.value) return null
  return schemaTab.value === 'input'
    ? selectedModel.value.input_schema
    : selectedModel.value.output_schema
})

const currentSchemaLabel = computed(() => schemaTab.value === 'input' ? '输入参数' : '输出结果')

function pretty(value: any) {
  return JSON.stringify(value, null, 2)
}

function selectModel(model: PredictModelInfo) {
  selectedModel.value = model
  schemaTab.value = 'input'
}

function switchSchema(tab: SchemaTab) {
  schemaTab.value = tab
}

async function loadModels() {
  loading.value = true
  try {
    const res = await predictionApi.getModels()
    if (res.code === 200) {
      modelList.value = res.data?.models || []
      if (!selectedModel.value && modelList.value.length > 0) {
        selectModel(modelList.value[0])
      } else if (selectedModel.value) {
        const found = modelList.value.find(item => item.model_type === selectedModel.value?.model_type)
        if (found) selectedModel.value = found
      }
    } else {
      showWarning(res.message || '加载模型失败')
    }
  } catch (error) {
    showRequestError(error, '加载模型失败')
  } finally {
    loading.value = false
  }
}

async function loadMetadata() {
  try {
    const res = await predictionApi.getModelMetadata()
    if (res.code === 200) metadata.value = res.data
  } catch (error) {
    showRequestError(error, '加载元数据失败')
  }
}

async function withAction(action: () => Promise<void>) {
  actionLoading.value = true
  try {
    await action()
  } finally {
    actionLoading.value = false
  }
}

async function reloadSelected() {
  if (!selectedModel.value) return
  await withAction(async () => {
    const res = await predictionApi.reloadModels(selectedModel.value!.model_type)
    if (res.code === 200) {
      showSuccess('模型已重载')
      await loadModels()
    } else {
      showWarning(res.message || '重载失败')
    }
  })
}

async function reloadAll() {
  await withAction(async () => {
    const res = await predictionApi.reloadModels()
    if (res.code === 200) {
      showSuccess('所有模型已重载')
      await loadModels()
    } else {
      showWarning(res.message || '重载失败')
    }
  })
}

async function triggerTraining() {
  await withAction(async () => {
    const res = await predictionApi.triggerTraining()
    if (res.code === 200) {
      showSuccess('训练任务已触发')
    } else {
      showWarning(res.message || '训练触发失败')
    }
  })
}

onMounted(async () => {
  await loadModels()
  await loadMetadata()
})
</script>

<template>
  <div class="flex flex-col gap-6 pb-8">
    <section class="overflow-hidden rounded-[2rem] bg-gradient-to-br from-slate-950 via-slate-900 to-indigo-950 px-6 py-7 text-white shadow-[0_24px_60px_-28px_rgba(15,23,42,0.85)]">
      <div class="flex flex-col gap-5 md:flex-row md:items-end md:justify-between">
        <div class="max-w-3xl space-y-3">
          <span class="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-3 py-1 text-[11px] font-bold uppercase tracking-[0.24em] text-indigo-100">
            <span class="material-symbols-outlined text-base">hub</span>
            Prediction Model Control
          </span>
          <div class="space-y-2">
            <h1 class="text-3xl font-black tracking-tight md:text-4xl">预测模型管理</h1>
            <p class="max-w-2xl text-sm leading-6 text-slate-300 md:text-base">
              这里管理的是 <span class="font-semibold text-white">pre-py 预测服务</span> 的模型，不是大语言模型。
              你可以查看模型用途、输入输出参数、当前元数据，并手动重载或触发训练。
            </p>
          </div>
          <div class="flex flex-wrap gap-2 text-xs text-slate-300">
            <span class="rounded-full border border-white/10 bg-white/5 px-3 py-1">查看模型参数</span>
            <span class="rounded-full border border-white/10 bg-white/5 px-3 py-1">重载当前模型</span>
            <span class="rounded-full border border-white/10 bg-white/5 px-3 py-1">触发增量训练</span>
          </div>
        </div>

        <div class="flex flex-wrap gap-3">
          <button :disabled="actionLoading || loading" @click="reloadSelected" class="rounded-2xl bg-white px-4 py-3 text-sm font-bold text-slate-900 disabled:cursor-not-allowed disabled:opacity-60">
            {{ actionLoading ? '处理中...' : '重载当前' }}
          </button>
          <button :disabled="actionLoading || loading" @click="reloadAll" class="rounded-2xl bg-indigo-500 px-4 py-3 text-sm font-bold text-white disabled:cursor-not-allowed disabled:opacity-60">
            重载全部
          </button>
          <button :disabled="actionLoading || loading" @click="triggerTraining" class="rounded-2xl bg-amber-400 px-4 py-3 text-sm font-bold text-slate-950 disabled:cursor-not-allowed disabled:opacity-60">
            触发训练
          </button>
        </div>
      </div>
    </section>

    <section class="grid grid-cols-1 gap-4 md:grid-cols-3">
      <div class="rounded-[1.75rem] border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-700 dark:bg-slate-800">
        <p class="text-[11px] font-black uppercase tracking-[0.2em] text-slate-400">模型数量</p>
        <p class="mt-2 text-3xl font-black text-slate-900 dark:text-white">{{ modelList.length }}</p>
      </div>
      <div class="rounded-[1.75rem] border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-700 dark:bg-slate-800">
        <p class="text-[11px] font-black uppercase tracking-[0.2em] text-slate-400">当前模型</p>
        <p class="mt-2 text-xl font-black text-slate-900 dark:text-white">{{ selectedModel?.name || '未选择' }}</p>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">{{ selectedModel?.model_type || '请选择左侧模型' }}</p>
      </div>
      <div class="rounded-[1.75rem] border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-700 dark:bg-slate-800">
        <p class="text-[11px] font-black uppercase tracking-[0.2em] text-slate-400">元数据</p>
        <p class="mt-2 text-sm font-semibold text-slate-900 dark:text-white">
          {{ metadata?.metadata?.updated_at || metadata?.metadata?.version || '暂无' }}
        </p>
        <p class="mt-1 text-xs text-slate-500 dark:text-slate-400">可查看训练时间和样本统计</p>
      </div>
    </section>

    <section class="rounded-[2rem] border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-700 dark:bg-slate-800">
      <div class="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
        <div class="space-y-1">
          <h2 class="text-lg font-black text-slate-900 dark:text-white">模型列表</h2>
          <p class="text-sm text-slate-500 dark:text-slate-400">点击模型后，右侧会显示它的用途说明、输入参数和输出格式。</p>
        </div>
        <div class="relative w-full md:max-w-sm">
          <span class="material-symbols-outlined pointer-events-none absolute left-4 top-1/2 -translate-y-1/2 text-slate-400">search</span>
          <input
            v-model="searchKeyword"
            type="text"
            placeholder="搜索模型名称、类型、版本或描述"
            class="w-full rounded-2xl border border-slate-200 bg-slate-50 py-3 pl-12 pr-4 text-sm text-slate-800 outline-none focus:border-primary focus:bg-white focus:ring-4 focus:ring-primary/10 dark:border-slate-600 dark:bg-slate-700/60 dark:text-slate-100"
          />
        </div>
      </div>

      <div class="mt-5 grid grid-cols-1 gap-5 xl:grid-cols-[340px_1fr]">
        <div class="space-y-3">
          <button
            v-for="model in filteredModels"
            :key="model.model_type"
            @click="selectModel(model)"
            class="w-full rounded-[1.5rem] border px-4 py-4 text-left transition-all"
            :class="selectedModel?.model_type === model.model_type ? 'border-primary bg-primary/10 shadow-sm' : 'border-slate-200 bg-slate-50 hover:border-primary/40 hover:bg-white dark:border-slate-700 dark:bg-slate-900/40'"
          >
            <div class="flex items-center justify-between gap-3">
              <div class="min-w-0">
                <div class="truncate text-base font-bold text-slate-900 dark:text-white">{{ model.name }}</div>
                <div class="mt-1 text-xs text-slate-500 dark:text-slate-400">{{ model.model_type }}</div>
              </div>
              <span class="rounded-full bg-indigo-100 px-2 py-1 text-[11px] text-indigo-700 dark:bg-indigo-900/30 dark:text-indigo-300">
                v{{ model.version }}
              </span>
            </div>
            <p class="mt-2 line-clamp-2 text-sm text-slate-500 dark:text-slate-400">{{ model.description }}</p>
          </button>
        </div>

        <div class="space-y-5">
          <div v-if="selectedModel" class="rounded-[1.5rem] border border-slate-200 bg-slate-50 p-5 dark:border-slate-700 dark:bg-slate-900/40">
            <div class="flex flex-col gap-3 md:flex-row md:items-start md:justify-between">
              <div class="space-y-2">
                <div class="flex flex-wrap items-center gap-3">
                  <h2 class="text-xl font-black text-slate-900 dark:text-white">{{ selectedModel.name }}</h2>
                  <span class="rounded-full bg-white px-3 py-1 text-xs font-medium text-slate-600 dark:bg-slate-800 dark:text-slate-300">版本 {{ selectedModel.version }}</span>
                </div>
                <p class="max-w-3xl text-sm leading-6 text-slate-500 dark:text-slate-400">{{ selectedModel.description }}</p>
              </div>
            </div>

            <div class="mt-5 grid grid-cols-1 gap-4 lg:grid-cols-2">
              <div class="rounded-2xl bg-white p-4 dark:bg-slate-800">
                <div class="flex items-center justify-between">
                  <div>
                    <span class="text-sm font-bold text-slate-800 dark:text-slate-200">输入参数</span>
                    <p class="mt-1 text-xs text-slate-500 dark:text-slate-400">预测前需要提交的数据字段</p>
                  </div>
                  <button @click="switchSchema('input')" class="rounded-lg px-3 py-1 text-xs font-semibold" :class="schemaTab === 'input' ? 'bg-primary text-white' : 'bg-slate-100 dark:bg-slate-700'">查看</button>
                </div>
                <div class="mt-3 rounded-xl border border-slate-200 bg-slate-950 p-4 text-xs leading-5 text-slate-100">
                  <pre class="whitespace-pre-wrap break-words">{{ pretty(selectedModel.input_schema) }}</pre>
                </div>
              </div>

              <div class="rounded-2xl bg-white p-4 dark:bg-slate-800">
                <div class="flex items-center justify-between">
                  <div>
                    <span class="text-sm font-bold text-slate-800 dark:text-slate-200">输出结果</span>
                    <p class="mt-1 text-xs text-slate-500 dark:text-slate-400">模型返回的结果结构</p>
                  </div>
                  <button @click="switchSchema('output')" class="rounded-lg px-3 py-1 text-xs font-semibold" :class="schemaTab === 'output' ? 'bg-primary text-white' : 'bg-slate-100 dark:bg-slate-700'">查看</button>
                </div>
                <div class="mt-3 rounded-xl border border-slate-200 bg-slate-950 p-4 text-xs leading-5 text-slate-100">
                  <pre class="whitespace-pre-wrap break-words">{{ pretty(selectedModel.output_schema) }}</pre>
                </div>
              </div>
            </div>

            <div class="mt-5 rounded-2xl border border-dashed border-slate-300 bg-white p-4 dark:border-slate-600 dark:bg-slate-800">
              <div class="flex items-center justify-between gap-3">
                <div>
                  <h3 class="text-sm font-bold text-slate-900 dark:text-white">当前查看</h3>
                  <p class="mt-1 text-xs text-slate-500 dark:text-slate-400">{{ currentSchemaLabel }} 的详细 JSON 结构</p>
                </div>
                <span class="rounded-full bg-slate-100 px-3 py-1 text-xs text-slate-600 dark:bg-slate-700 dark:text-slate-200">{{ schemaTab === 'input' ? '输入' : '输出' }}</span>
              </div>
              <div class="mt-3 overflow-auto rounded-xl bg-slate-950 p-4 text-xs leading-5 text-slate-100">
                <pre>{{ pretty(currentSchema) }}</pre>
              </div>
            </div>
          </div>

          <div v-if="metadata" class="rounded-[1.5rem] border border-slate-200 bg-white p-5 dark:border-slate-700 dark:bg-slate-800">
            <div class="flex items-center justify-between gap-3">
              <div>
                <h3 class="text-lg font-bold text-slate-900 dark:text-white">模型元数据</h3>
                <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">训练版本、更新时间和样本分布</p>
              </div>
              <span class="rounded-full bg-indigo-100 px-3 py-1 text-xs text-indigo-700 dark:bg-indigo-900/30 dark:text-indigo-300">
                {{ metadata.model_type }}
              </span>
            </div>

            <div class="mt-4 grid grid-cols-1 gap-4 md:grid-cols-3">
              <div class="rounded-2xl bg-slate-50 p-4 dark:bg-slate-900/40">
                <p class="text-xs font-semibold text-slate-400">版本</p>
                <p class="mt-1 text-base font-bold text-slate-900 dark:text-white">{{ metadata.metadata.version || '暂无' }}</p>
              </div>
              <div class="rounded-2xl bg-slate-50 p-4 dark:bg-slate-900/40">
                <p class="text-xs font-semibold text-slate-400">创建时间</p>
                <p class="mt-1 text-base font-bold text-slate-900 dark:text-white">{{ metadata.metadata.created_at || '暂无' }}</p>
              </div>
              <div class="rounded-2xl bg-slate-50 p-4 dark:bg-slate-900/40">
                <p class="text-xs font-semibold text-slate-400">更新时间</p>
                <p class="mt-1 text-base font-bold text-slate-900 dark:text-white">{{ metadata.metadata.updated_at || '暂无' }}</p>
              </div>
            </div>

            <div class="mt-4 rounded-2xl bg-slate-950 p-4 text-xs leading-5 text-slate-100">
              <pre class="whitespace-pre-wrap break-words">{{ pretty(metadata) }}</pre>
            </div>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>
