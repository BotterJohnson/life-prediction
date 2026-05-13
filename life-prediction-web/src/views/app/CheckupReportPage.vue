<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { dataApi, type HealthCheckupReport } from '@/api/data'
import { hasMessageShown, showRequestError, showSuccess, showWarning } from '@/utils/message'

const { t } = useI18n()
const loading = ref(false)
const reportList = ref<HealthCheckupReport[]>([])
const showFormDialog = ref(false)
const showDetailDialog = ref(false)
const isEditing = ref(false)
const saving = ref(false)
const parsing = ref(false)
const selectedReport = ref<HealthCheckupReport | null>(null)
const formData = reactive<Partial<HealthCheckupReport>>({})
const fileInputRef = ref<HTMLInputElement | null>(null)

onMounted(() => loadData())

async function loadData() {
  loading.value = true
  try {
    const res = await dataApi.getCheckupList()
    if (res.code === 200) reportList.value = res.data || []
  } catch (e) { console.error(e) } finally { loading.value = false }
}

function openAddDialog() {
  isEditing.value = false
  Object.keys(formData).forEach(k => delete (formData as any)[k])
  showFormDialog.value = true
}

function openEditDialog(report: HealthCheckupReport) {
  isEditing.value = true
  Object.assign(formData, { ...report })
  showFormDialog.value = true
}

function openDetailDialog(report: HealthCheckupReport) {
  selectedReport.value = report
  showDetailDialog.value = true
}

function triggerFileUpload() {
  fileInputRef.value?.click()
}

async function onFileSelected(e: Event) {
  const file = (e.target as HTMLInputElement).files?.[0]
  if (!file) return
  // reset input so same file can be re-selected
  ;(e.target as HTMLInputElement).value = ''

  parsing.value = true
  try {
    const res = await dataApi.parseCheckupReport(file)
    if (res.code === 200 && res.data) {
      // merge parsed data into form, keeping existing values if parsed is null
      const parsed = res.data as Partial<HealthCheckupReport>
      Object.keys(parsed).forEach(k => {
        if ((parsed as any)[k] != null) (formData as any)[k] = (parsed as any)[k]
      })
      showSuccess('解析成功，请核对数据后保存')
    } else {
      showWarning('解析失败，请手动填写')
    }
  } catch (e: any) {
    if (String(e?.message || '').includes('AI服务未配置')) {
      if (!hasMessageShown(e)) {
        showWarning('AI识别功能暂未配置，当前可继续手动填写体检报告')
      }
      return
    }
    showRequestError(e, '解析失败，请手动填写')
  } finally {
    parsing.value = false
  }
}

async function saveReport() {
  if (!formData.checkupDate) {
    showWarning('请填写体检日期')
    return
  }
  saving.value = true
  try {
    const fn = isEditing.value ? dataApi.updateCheckupReport : dataApi.saveCheckupReport
    const res = await fn(formData)
    if (res.code === 200) {
      showSuccess(isEditing.value ? '更新成功' : '保存成功')
      showFormDialog.value = false
      loadData()
    }
  } catch (e: any) {
    showRequestError(e, '操作失败')
  } finally { saving.value = false }
}

async function deleteReport(id: number) {
  if (!confirm('确定要删除这份体检报告吗？')) return
  try {
    const res = await dataApi.deleteCheckupReport(id)
    if (res.code === 200) {
      showSuccess('删除成功')
      loadData()
    }
  } catch (e: any) {
    showRequestError(e, '删除失败')
  }
}

function getRiskStyle(level: string) {
  const map: Record<string, { text: string; cls: string; icon: string }> = {
    low:    { text: t('checkupReport.riskLevels.low'),    cls: 'bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-400',   icon: 'check_circle' },
    medium: { text: t('checkupReport.riskLevels.medium'), cls: 'bg-yellow-100 dark:bg-yellow-900/30 text-yellow-700 dark:text-yellow-400', icon: 'warning' },
    high:   { text: t('checkupReport.riskLevels.high'),   cls: 'bg-red-100 dark:bg-red-900/30 text-red-700 dark:text-red-400',           icon: 'error' }
  }
  return map[level] || { text: level || '未评估', cls: 'bg-slate-100 dark:bg-slate-700 text-slate-500', icon: 'help' }
}

function getScoreColor(score?: number) {
  if (!score) return 'text-slate-400'
  if (score >= 80) return 'text-green-500'
  if (score >= 60) return 'text-yellow-500'
  return 'text-red-500'
}

const detailGroups = computed(() => {
  if (!selectedReport.value) return []
  const r = selectedReport.value
  return [
    { title: '常规检查', icon: 'monitor_heart', items: [
      { label: '身高', value: r.height, unit: 'cm' }, { label: '体重', value: r.weight, unit: 'kg' },
      { label: 'BMI', value: r.bmi, unit: '' }, { label: '收缩压', value: r.systolicPressure, unit: 'mmHg' },
      { label: '舒张压', value: r.diastolicPressure, unit: 'mmHg' }, { label: '心率', value: r.heartRate, unit: 'bpm' },
    ]},
    { title: '血常规', icon: 'water_drop', items: [
      { label: '血红蛋白', value: r.hemoglobin, unit: 'g/L' },
      { label: '白细胞', value: r.whiteBloodCell, unit: '×10⁹/L' }, { label: '血小板', value: r.platelet, unit: '×10⁹/L' },
    ]},
    { title: '血脂', icon: 'bloodtype', items: [
      { label: '总胆固醇', value: r.totalCholesterol, unit: 'mmol/L' }, { label: '甘油三酯', value: r.triglyceride, unit: 'mmol/L' },
      { label: 'HDL', value: r.hdlCholesterol, unit: 'mmol/L' }, { label: 'LDL', value: r.ldlCholesterol, unit: 'mmol/L' },
    ]},
    { title: '血糖', icon: 'glucose', items: [
      { label: '空腹血糖', value: r.fastingBloodSugar, unit: 'mmol/L' }, { label: '糖化血红蛋白', value: r.hba1c, unit: '%' },
    ]},
    { title: '肝肾功能', icon: 'science', items: [
      { label: 'ALT', value: r.alt, unit: 'U/L' }, { label: 'AST', value: r.ast, unit: 'U/L' },
      { label: '肌酐', value: r.creatinine, unit: 'μmol/L' }, { label: '尿酸', value: r.uricAcid, unit: 'μmol/L' },
    ]},
  ]
})
</script>

<template>
  <div class="space-y-6 pb-8">
    <!-- 页面标题 -->
    <div class="flex flex-wrap justify-between items-end gap-4 animate-fade-up">
      <div class="flex flex-col gap-2">
        <h1 class="text-text-main dark:text-white text-4xl font-black leading-tight tracking-[-0.033em] flex items-center gap-3">
          <span class="material-symbols-outlined text-5xl text-primary">assignment</span>
          {{ t('checkupReport.title') }}
        </h1>
        <p class="text-text-sub dark:text-slate-400 text-base">{{ t('checkupReport.subtitle') }}</p>
      </div>
      <button @click="openAddDialog" class="flex items-center gap-2 px-6 py-3 bg-primary text-white rounded-xl hover:bg-primary/90 transition-all shadow-lg shadow-primary/20">
        <span class="material-symbols-outlined">add</span>
        <span>{{ t('checkupReport.uploadReport') }}</span>
      </button>
    </div>

    <!-- 加载 -->
    <div v-if="loading" class="flex items-center justify-center py-20">
      <div class="w-12 h-12 border-4 border-primary border-t-transparent rounded-full animate-spin"></div>
    </div>

    <!-- 空状态 -->
    <div v-else-if="reportList.length === 0" class="flex flex-col items-center justify-center py-20 animate-fade-up">
      <div class="w-24 h-24 bg-primary/10 rounded-2xl flex items-center justify-center mb-6">
        <span class="material-symbols-outlined text-6xl text-primary">description</span>
      </div>
      <h3 class="text-xl font-bold text-text-main dark:text-white mb-2">{{ t('checkupReport.noReports') }}</h3>
      <p class="text-text-sub dark:text-slate-400 mb-6">{{ t('checkupReport.uploadFirst') }}</p>
      <button @click="openAddDialog" class="flex items-center gap-2 px-6 py-3 bg-primary text-white rounded-xl hover:bg-primary/90 transition-all">
        <span class="material-symbols-outlined">add</span>
        <span>{{ t('checkupReport.uploadReport') }}</span>
      </button>
    </div>

    <!-- 报告列表 -->
    <div v-else class="grid md:grid-cols-2 lg:grid-cols-3 gap-6">
      <div
        v-for="(report, index) in reportList"
        :key="report.id"
        class="bg-white dark:bg-slate-800 rounded-xl border border-slate-100 dark:border-slate-700 p-6 hover:shadow-lg transition-all group animate-fade-up"
        :style="{ animationDelay: (index * 80) + 'ms' }"
      >
        <div class="flex items-start justify-between mb-4">
          <div class="flex items-center gap-3">
            <div class="w-12 h-12 bg-primary/10 rounded-xl flex items-center justify-center">
              <span class="material-symbols-outlined text-2xl text-primary">assignment</span>
            </div>
            <div>
              <div class="text-base font-bold text-text-main dark:text-white">{{ report.checkupDate }}</div>
              <div class="text-sm text-text-sub dark:text-slate-400">{{ report.checkupInstitution || '未填写机构' }}</div>
            </div>
          </div>
          <!-- 操作按钮 -->
          <div class="flex gap-1 opacity-0 group-hover:opacity-100 transition-opacity">
            <button @click.stop="openEditDialog(report)" class="p-1.5 text-primary hover:bg-primary/10 rounded-lg transition-colors">
              <span class="material-symbols-outlined text-base">edit</span>
            </button>
            <button @click.stop="deleteReport(report.id)" class="p-1.5 text-red-500 hover:bg-red-50 dark:hover:bg-red-900/20 rounded-lg transition-colors">
              <span class="material-symbols-outlined text-base">delete</span>
            </button>
          </div>
        </div>

        <!-- 风险等级 -->
        <div class="mb-4">
          <span class="inline-flex items-center gap-1 px-3 py-1 rounded-full text-sm font-medium" :class="getRiskStyle(report.riskLevel || '').cls">
            <span class="material-symbols-outlined text-base">{{ getRiskStyle(report.riskLevel || '').icon }}</span>
            {{ getRiskStyle(report.riskLevel || '').text }}
          </span>
        </div>

        <!-- 健康评分 -->
        <div class="flex items-center justify-between py-3 border-t border-b border-slate-100 dark:border-slate-700 mb-4">
          <span class="text-text-sub dark:text-slate-400 text-sm font-medium">{{ t('checkupReport.healthScore') }}</span>
          <div class="flex items-baseline gap-1">
            <span class="text-3xl font-black" :class="getScoreColor(report.healthScore)">{{ report.healthScore ?? '—' }}</span>
            <span v-if="report.healthScore" class="text-text-sub dark:text-slate-400 text-xs">/ 100</span>
          </div>
        </div>

        <!-- 建议摘要 -->
        <p class="text-sm text-text-sub dark:text-slate-400 line-clamp-2 mb-4 min-h-[2.5rem]">
          {{ report.suggestions || t('common.noData') }}
        </p>

        <button @click="openDetailDialog(report)" class="w-full flex items-center justify-center gap-2 py-2.5 text-primary hover:bg-primary/5 rounded-lg transition-all font-medium">
          <span>{{ t('checkupReport.viewDetail') }}</span>
          <span class="material-symbols-outlined text-xl group-hover:translate-x-1 transition-transform">arrow_forward</span>
        </button>
      </div>
    </div>

    <!-- 新增/编辑弹窗 -->
    <div v-if="showFormDialog" class="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" @click.self="showFormDialog = false">
      <div class="bg-white dark:bg-slate-800 rounded-xl shadow-2xl max-w-2xl w-full max-h-[90vh] overflow-y-auto">
        <div class="sticky top-0 bg-white dark:bg-slate-800 border-b border-slate-200 dark:border-slate-700 px-6 py-4 flex items-center justify-between">
          <h3 class="text-xl font-bold text-text-main dark:text-white">{{ isEditing ? '编辑体检报告' : '录入体检报告' }}</h3>
          <div class="flex items-center gap-2">
            <!-- 隐藏的文件输入 -->
            <input ref="fileInputRef" type="file" accept="image/jpeg,image/png,image/webp" class="hidden" @change="onFileSelected" />
            <!-- AI解析按钮 -->
            <button
              @click="triggerFileUpload"
              :disabled="parsing"
              class="flex items-center gap-2 px-4 py-2 bg-violet-500 text-white rounded-lg hover:bg-violet-600 transition-colors disabled:opacity-50 text-sm"
            >
              <span v-if="parsing" class="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin"></span>
              <span v-else class="material-symbols-outlined text-base">auto_awesome</span>
              {{ parsing ? 'AI解析中...' : '上传报告自动识别' }}
            </button>
            <button @click="showFormDialog = false" class="p-2 hover:bg-slate-100 dark:hover:bg-slate-700 rounded-lg">
              <span class="material-symbols-outlined">close</span>
            </button>
          </div>
        </div>
        <div class="p-6 space-y-5">
          <!-- 基本信息 -->
          <div class="grid grid-cols-2 gap-4">
            <div>
              <label class="block text-sm font-medium text-text-main dark:text-white mb-1">体检日期 *</label>
              <input v-model="formData.checkupDate" type="date" class="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none" />
            </div>
            <div>
              <label class="block text-sm font-medium text-text-main dark:text-white mb-1">体检机构</label>
              <input v-model="formData.checkupInstitution" type="text" placeholder="如：市人民医院" class="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none" />
            </div>
          </div>

          <!-- 常规检查 -->
          <div>
            <h4 class="flex items-center gap-2 text-sm font-bold text-text-main dark:text-white mb-3">
              <span class="material-symbols-outlined text-primary text-base">monitor_heart</span>常规检查
            </h4>
            <div class="grid grid-cols-3 gap-3">
              <div v-for="f in [['height','身高','cm'],['weight','体重','kg'],['bmi','BMI',''],['systolicPressure','收缩压','mmHg'],['diastolicPressure','舒张压','mmHg'],['heartRate','心率','bpm']]" :key="f[0]">
                <label class="block text-xs text-text-sub dark:text-slate-400 mb-1">{{ f[1] }}<span v-if="f[2]" class="text-slate-400"> ({{ f[2] }})</span></label>
                <input v-model.number="(formData as any)[f[0]]" type="number" step="0.1" class="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none text-sm" />
              </div>
            </div>
          </div>

          <!-- 血常规 -->
          <div>
            <h4 class="flex items-center gap-2 text-sm font-bold text-text-main dark:text-white mb-3">
              <span class="material-symbols-outlined text-red-400 text-base">water_drop</span>血常规
            </h4>
            <div class="grid grid-cols-3 gap-3">
              <div v-for="f in [['hemoglobin','血红蛋白','g/L'],['whiteBloodCell','白细胞','×10⁹/L'],['platelet','血小板','×10⁹/L']]" :key="f[0]">
                <label class="block text-xs text-text-sub dark:text-slate-400 mb-1">{{ f[1] }}<span class="text-slate-400"> ({{ f[2] }})</span></label>
                <input v-model.number="(formData as any)[f[0]]" type="number" step="0.01" class="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none text-sm" />
              </div>
            </div>
          </div>

          <!-- 血脂血糖 -->
          <div>
            <h4 class="flex items-center gap-2 text-sm font-bold text-text-main dark:text-white mb-3">
              <span class="material-symbols-outlined text-orange-400 text-base">bloodtype</span>血脂 / 血糖
            </h4>
            <div class="grid grid-cols-3 gap-3">
              <div v-for="f in [['totalCholesterol','总胆固醇','mmol/L'],['triglyceride','甘油三酯','mmol/L'],['hdlCholesterol','HDL','mmol/L'],['ldlCholesterol','LDL','mmol/L'],['fastingBloodSugar','空腹血糖','mmol/L'],['hba1c','糖化血红蛋白','%']]" :key="f[0]">
                <label class="block text-xs text-text-sub dark:text-slate-400 mb-1">{{ f[1] }}<span class="text-slate-400"> ({{ f[2] }})</span></label>
                <input v-model.number="(formData as any)[f[0]]" type="number" step="0.01" class="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none text-sm" />
              </div>
            </div>
          </div>

          <!-- 肝肾功能 -->
          <div>
            <h4 class="flex items-center gap-2 text-sm font-bold text-text-main dark:text-white mb-3">
              <span class="material-symbols-outlined text-purple-400 text-base">science</span>肝肾功能
            </h4>
            <div class="grid grid-cols-4 gap-3">
              <div v-for="f in [['alt','ALT','U/L'],['ast','AST','U/L'],['creatinine','肌酐','μmol/L'],['uricAcid','尿酸','μmol/L']]" :key="f[0]">
                <label class="block text-xs text-text-sub dark:text-slate-400 mb-1">{{ f[1] }}<span class="text-slate-400"> ({{ f[2] }})</span></label>
                <input v-model.number="(formData as any)[f[0]]" type="number" step="0.1" class="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none text-sm" />
              </div>
            </div>
          </div>

          <!-- 综合评估 -->
          <div class="grid grid-cols-2 gap-4">
            <div>
              <label class="block text-sm font-medium text-text-main dark:text-white mb-1">健康评分 (0-100)</label>
              <input v-model.number="formData.healthScore" type="number" min="0" max="100" class="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none" />
            </div>
            <div>
              <label class="block text-sm font-medium text-text-main dark:text-white mb-1">风险等级</label>
              <select v-model="formData.riskLevel" class="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none">
                <option value="">请选择</option>
                <option value="low">低风险</option>
                <option value="medium">中风险</option>
                <option value="high">高风险</option>
              </select>
            </div>
          </div>
          <div>
            <label class="block text-sm font-medium text-text-main dark:text-white mb-1">健康建议</label>
            <textarea v-model="formData.suggestions" rows="3" placeholder="医生建议或自我记录..." class="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none resize-none"></textarea>
          </div>
          <div>
            <label class="block text-sm font-medium text-text-main dark:text-white mb-1">备注</label>
            <input v-model="formData.remark" type="text" class="w-full px-3 py-2 rounded-lg border border-slate-300 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:border-primary focus:outline-none" />
          </div>
        </div>
        <div class="sticky bottom-0 bg-white dark:bg-slate-800 border-t border-slate-200 dark:border-slate-700 px-6 py-4 flex justify-end gap-3">
          <button @click="showFormDialog = false" class="px-6 py-2 text-text-main dark:text-white hover:bg-slate-100 dark:hover:bg-slate-700 rounded-lg transition-colors">取消</button>
          <button @click="saveReport" :disabled="saving" class="px-6 py-2 bg-primary text-white rounded-lg hover:bg-primary/90 transition-colors disabled:opacity-50">
            {{ saving ? '保存中...' : '保存' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 详情弹窗 -->
    <div v-if="showDetailDialog && selectedReport" class="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" @click.self="showDetailDialog = false">
      <div class="bg-white dark:bg-slate-800 rounded-xl shadow-2xl max-w-2xl w-full max-h-[90vh] overflow-y-auto">
        <div class="sticky top-0 bg-white dark:bg-slate-800 border-b border-slate-200 dark:border-slate-700 px-6 py-4 flex items-center justify-between">
          <div>
            <h3 class="text-xl font-bold text-text-main dark:text-white">体检报告详情</h3>
            <p class="text-sm text-text-sub dark:text-slate-400">{{ selectedReport.checkupDate }} · {{ selectedReport.checkupInstitution || '未填写机构' }}</p>
          </div>
          <button @click="showDetailDialog = false" class="p-2 hover:bg-slate-100 dark:hover:bg-slate-700 rounded-lg">
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>
        <div class="p-6 space-y-6">
          <!-- 综合评估卡片 -->
          <div class="flex items-center gap-6 p-4 bg-slate-50 dark:bg-slate-700/50 rounded-xl">
            <div class="text-center">
              <div class="text-4xl font-black" :class="getScoreColor(selectedReport.healthScore)">{{ selectedReport.healthScore ?? '—' }}</div>
              <div class="text-xs text-text-sub dark:text-slate-400 mt-1">健康评分</div>
            </div>
            <div class="w-px h-12 bg-slate-200 dark:bg-slate-600"></div>
            <div>
              <span class="inline-flex items-center gap-1 px-3 py-1 rounded-full text-sm font-medium" :class="getRiskStyle(selectedReport.riskLevel || '').cls">
                <span class="material-symbols-outlined text-base">{{ getRiskStyle(selectedReport.riskLevel || '').icon }}</span>
                {{ getRiskStyle(selectedReport.riskLevel || '').text }}
              </span>
            </div>
          </div>

          <!-- 各项指标 -->
          <div v-for="group in detailGroups" :key="group.title" class="space-y-2">
            <h4 class="flex items-center gap-2 text-sm font-bold text-text-main dark:text-white">
              <span class="material-symbols-outlined text-primary text-base">{{ group.icon }}</span>
              {{ group.title }}
            </h4>
            <div class="grid grid-cols-3 gap-2">
              <div v-for="item in group.items.filter(i => i.value != null)" :key="item.label"
                class="bg-slate-50 dark:bg-slate-700/50 rounded-lg p-3">
                <div class="text-xs text-text-sub dark:text-slate-400 mb-1">{{ item.label }}</div>
                <div class="font-bold text-text-main dark:text-white">{{ item.value }} <span class="text-xs font-normal text-text-sub dark:text-slate-400">{{ item.unit }}</span></div>
              </div>
            </div>
            <p v-if="group.items.every(i => i.value == null)" class="text-sm text-text-sub dark:text-slate-400 pl-1">暂无数据</p>
          </div>

          <!-- 建议 -->
          <div v-if="selectedReport.suggestions">
            <h4 class="flex items-center gap-2 text-sm font-bold text-text-main dark:text-white mb-2">
              <span class="material-symbols-outlined text-green-500 text-base">tips_and_updates</span>健康建议
            </h4>
            <p class="text-sm text-text-main dark:text-white bg-green-50 dark:bg-green-900/20 rounded-lg p-4 leading-relaxed">{{ selectedReport.suggestions }}</p>
          </div>
        </div>
        <div class="sticky bottom-0 bg-white dark:bg-slate-800 border-t border-slate-200 dark:border-slate-700 px-6 py-4 flex justify-end gap-3">
          <button @click="openEditDialog(selectedReport); showDetailDialog = false" class="flex items-center gap-2 px-4 py-2 text-primary border border-primary rounded-lg hover:bg-primary/5 transition-colors">
            <span class="material-symbols-outlined text-base">edit</span>编辑
          </button>
          <button @click="showDetailDialog = false" class="px-6 py-2 bg-primary text-white rounded-lg hover:bg-primary/90 transition-colors">关闭</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
@keyframes fadeUp {
  0% { opacity: 0; transform: translateY(20px); }
  100% { opacity: 1; transform: translateY(0); }
}
.animate-fade-up { animation: fadeUp 0.6s ease-out both; }
</style>
