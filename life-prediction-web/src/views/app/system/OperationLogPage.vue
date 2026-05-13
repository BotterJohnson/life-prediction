<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { systemApi, type OperationLogItem } from '@/api/system'
import { showRequestError } from '@/utils/message'

const loading = ref(false)
const logs = ref<OperationLogItem[]>([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const modules = ref<string[]>([])
const searchUsername = ref('')
const filterModule = ref('')
const filterStatus = ref<number | ''>('')

const pageSizeOptions = [10, 20, 30, 50, 100]

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))

async function loadModules() {
  try {
    const res = await systemApi.getOperationLogModules()
    if (res.code === 200) {
      modules.value = res.data || []
    }
  } catch (error) {
    console.error('加载操作日志模块失败:', error)
  }
}

async function loadLogs() {
  loading.value = true
  try {
    const res = await systemApi.getOperationLogPage({
      pageNumber: pageNum.value,
      pageSize: pageSize.value,
      username: searchUsername.value || undefined,
      module: filterModule.value || undefined,
      status: filterStatus.value !== '' ? filterStatus.value : undefined
    })

    if (res.code === 200 && res.data) {
      logs.value = res.data.records || []
      total.value = res.data.totalRow || res.data.total || 0
    }
  } catch (error) {
    console.error('加载操作日志失败:', error)
    showRequestError(error, '加载操作日志失败')
  } finally {
    loading.value = false
  }
}

function getStatusText(status: number) {
  return status === 1 ? '成功' : '失败'
}

function getStatusClass(status: number) {
  return status === 1
    ? 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-400'
    : 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-400'
}

function formatTime(time: string) {
  return time ? new Date(time).toLocaleString('zh-CN') : '-'
}

function handleSearch() {
  pageNum.value = 1
  loadLogs()
}

function handlePageChange(page: number) {
  const nextPage = Math.min(Math.max(1, page), totalPages.value)
  if (nextPage === pageNum.value) {
    return
  }

  pageNum.value = nextPage
  loadLogs()
}

function handlePageSizeChange() {
  pageNum.value = 1
  loadLogs()
}

onMounted(() => {
  loadModules()
  loadLogs()
})
</script>

<template>
  <div class="flex h-full min-h-0 flex-col gap-6">
    <div class="flex items-center justify-between">
      <div>
        <h1 class="text-2xl font-bold text-text-main dark:text-white">操作日志</h1>
        <p class="mt-1 text-sm text-text-sub dark:text-slate-400">查看系统操作记录</p>
      </div>
    </div>

    <div class="flex flex-wrap items-center gap-4">
      <div class="relative min-w-[220px] flex-1">
        <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-text-sub">search</span>
        <input
          v-model="searchUsername"
          type="text"
          placeholder="搜索操作人..."
          @keyup.enter="handleSearch"
          class="w-full rounded-lg border border-slate-200 bg-white py-2.5 pl-10 pr-4 text-text-main dark:border-slate-700 dark:bg-slate-800 dark:text-white"
        />
      </div>

      <select
        v-model="filterModule"
        @change="handleSearch"
        class="rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-text-main dark:border-slate-700 dark:bg-slate-800 dark:text-white"
      >
        <option value="">全部模块</option>
        <option v-for="module in modules" :key="module" :value="module">{{ module }}</option>
      </select>

      <select
        v-model="filterStatus"
        @change="handleSearch"
        class="rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-text-main dark:border-slate-700 dark:bg-slate-800 dark:text-white"
      >
        <option value="">全部状态</option>
        <option :value="1">成功</option>
        <option :value="0">失败</option>
      </select>

      <button
        @click="handleSearch"
        class="rounded-lg bg-primary px-4 py-2.5 text-white transition-colors hover:bg-blue-600"
      >
        搜索
      </button>
    </div>

    <div class="flex min-h-0 flex-1 flex-col overflow-hidden rounded-xl border border-slate-200 bg-white dark:border-slate-700 dark:bg-slate-800">
      <div class="min-h-0 flex-1 overflow-auto">
        <table class="min-w-[1080px] w-full table-auto">
          <thead class="sticky top-0 z-10 bg-slate-50 dark:bg-slate-900">
            <tr>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">操作人</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">模块</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">操作</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">IP</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">耗时</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">状态</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">时间</th>
            </tr>
          </thead>

          <tbody class="divide-y divide-slate-100 dark:divide-slate-700">
            <tr v-if="loading">
              <td colspan="7" class="px-4 py-10 text-center text-text-sub dark:text-slate-400">加载中...</td>
            </tr>

            <tr v-else-if="logs.length === 0">
              <td colspan="7" class="px-4 py-10 text-center text-text-sub dark:text-slate-400">暂无日志数据</td>
            </tr>

            <tr
              v-else
              v-for="log in logs"
              :key="log.id"
              class="hover:bg-slate-50 dark:hover:bg-slate-700/50"
            >
              <td class="px-4 py-3 text-text-main dark:text-slate-200">{{ log.username || '-' }}</td>
              <td class="px-4 py-3">
                <span
                  v-if="log.module"
                  class="rounded-full bg-blue-100 px-2 py-0.5 text-xs text-blue-700 dark:bg-blue-900/30 dark:text-blue-400"
                >
                  {{ log.module }}
                </span>
                <span v-else>-</span>
              </td>
              <td class="px-4 py-3 text-text-main dark:text-slate-200">{{ log.operation }}</td>
              <td class="px-4 py-3 font-mono text-sm text-text-sub dark:text-slate-400">{{ log.ip || '-' }}</td>
              <td class="px-4 py-3 text-text-sub dark:text-slate-400">{{ log.costTime }}ms</td>
              <td class="px-4 py-3">
                <span class="rounded-full px-2 py-0.5 text-xs" :class="getStatusClass(log.status)">
                  {{ getStatusText(log.status) }}
                </span>
              </td>
              <td class="px-4 py-3 text-sm text-text-sub dark:text-slate-400">{{ formatTime(log.createTime) }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="flex flex-wrap items-center justify-between gap-4 border-t border-slate-200 px-4 py-3 dark:border-slate-700">
        <div class="text-sm text-text-sub dark:text-slate-400">
          共 {{ total }} 条，当前第 {{ pageNum }} / {{ totalPages }} 页
        </div>

        <div class="flex flex-wrap items-center gap-3">
          <label class="text-sm text-text-sub dark:text-slate-400">每页</label>
          <select
            v-model.number="pageSize"
            @change="handlePageSizeChange"
            class="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-text-main dark:border-slate-700 dark:bg-slate-800 dark:text-white"
          >
            <option v-for="size in pageSizeOptions" :key="size" :value="size">{{ size }} 条</option>
          </select>

          <button
            @click="handlePageChange(pageNum - 1)"
            :disabled="pageNum <= 1"
            class="rounded-lg border border-slate-200 px-3 py-2 text-sm text-text-main disabled:cursor-not-allowed disabled:opacity-40 dark:border-slate-700 dark:text-white"
          >
            上一页
          </button>

          <button
            @click="handlePageChange(pageNum + 1)"
            :disabled="pageNum >= totalPages"
            class="rounded-lg border border-slate-200 px-3 py-2 text-sm text-text-main disabled:cursor-not-allowed disabled:opacity-40 dark:border-slate-700 dark:text-white"
          >
            下一页
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
