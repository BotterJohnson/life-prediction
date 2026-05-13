<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { systemApi, type PermissionItem } from '@/api/system'
import { showRequestError, showSuccess, showWarning } from '@/utils/message'

const loading = ref(false)
const permissions = ref<PermissionItem[]>([])
const searchKeyword = ref('')
const pageNumber = ref(1)
const pageSize = ref(10)

const showDialog = ref(false)
const dialogTitle = ref('新增权限')
const isEdit = ref(false)
const formData = ref<Partial<PermissionItem>>({
  permissionCode: '',
  permissionName: '',
  permissionType: 1,
  status: 1,
  visible: 1,
  remark: ''
})

function getTypeText(type: number) {
  switch (type) {
    case 1:
      return '菜单'
    case 2:
      return '按钮'
    case 3:
      return 'API'
    default:
      return '未知'
  }
}

function getTypeClass(type: number) {
  switch (type) {
    case 1:
      return 'bg-blue-100 text-blue-700 dark:bg-blue-900/30 dark:text-blue-400'
    case 2:
      return 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-400'
    case 3:
      return 'bg-purple-100 text-purple-700 dark:bg-purple-900/30 dark:text-purple-400'
    default:
      return 'bg-slate-100 text-slate-700 dark:bg-slate-700 dark:text-slate-300'
  }
}

function getStatusText(status: number) {
  return status === 1 ? '正常' : '禁用'
}

function getStatusClass(status: number) {
  return status === 1
    ? 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-400'
    : 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-400'
}

const filteredPermissions = computed(() => {
  const keyword = searchKeyword.value.trim().toLowerCase()
  if (!keyword) {
    return permissions.value
  }

  return permissions.value.filter(permission =>
    permission.permissionCode?.toLowerCase().includes(keyword) ||
    permission.permissionName?.toLowerCase().includes(keyword)
  )
})

const total = computed(() => filteredPermissions.value.length)

const totalPages = computed(() => {
  return Math.max(1, Math.ceil(total.value / pageSize.value))
})

const pagedPermissions = computed(() => {
  const start = (pageNumber.value - 1) * pageSize.value
  const end = start + pageSize.value
  return filteredPermissions.value.slice(start, end)
})

function clampPageNumber() {
  if (pageNumber.value > totalPages.value) {
    pageNumber.value = totalPages.value
  }
  if (pageNumber.value < 1) {
    pageNumber.value = 1
  }
}

async function loadPermissions() {
  loading.value = true
  try {
    const res = await systemApi.getPermissionList()
    if (res.code === 200) {
      permissions.value = res.data || []
      clampPageNumber()
    }
  } catch (error) {
    console.error('加载权限列表失败:', error)
  } finally {
    loading.value = false
  }
}

function goPage(page: number) {
  if (page < 1 || page > totalPages.value) {
    return
  }
  pageNumber.value = page
}

function openAddDialog() {
  isEdit.value = false
  dialogTitle.value = '新增权限'
  formData.value = {
    permissionCode: '',
    permissionName: '',
    permissionType: 1,
    status: 1,
    visible: 1,
    remark: ''
  }
  showDialog.value = true
}

function openEditDialog(permission: PermissionItem) {
  isEdit.value = true
  dialogTitle.value = '编辑权限'
  formData.value = { ...permission }
  showDialog.value = true
}

async function handleSubmit() {
  if (!formData.value.permissionCode || !formData.value.permissionName) {
    showWarning('\u8bf7\u586b\u5199\u6743\u9650\u7f16\u7801\u548c\u6743\u9650\u540d\u79f0')
    return
  }

  try {
    const res = isEdit.value
      ? await systemApi.updatePermission(formData.value)
      : await systemApi.addPermission(formData.value)

    if (res.code === 200) {
      showDialog.value = false
      await loadPermissions()
      showSuccess(isEdit.value ? '\u6743\u9650\u5df2\u66f4\u65b0' : '\u6743\u9650\u5df2\u65b0\u589e')
    } else {
      showWarning(res.message || '\u4fdd\u5b58\u6743\u9650\u5931\u8d25')
    }
  } catch (error) {
    console.error('保存权限失败:', error)
    showRequestError(error, '\u4fdd\u5b58\u6743\u9650\u5931\u8d25')
  }
}

async function handleDelete(permission: PermissionItem) {
  if (!confirm(`确定要删除权限“${permission.permissionName}”吗？`)) {
    return
  }

  try {
    const res = await systemApi.deletePermission(permission.id)
    if (res.code === 200) {
      await loadPermissions()
      showSuccess('\u6743\u9650\u5df2\u5220\u9664')
    } else {
      showWarning(res.message || '\u5220\u9664\u6743\u9650\u5931\u8d25')
    }
  } catch (error) {
    console.error('删除权限失败:', error)
    showRequestError(error, '\u5220\u9664\u6743\u9650\u5931\u8d25')
  }
}

watch(searchKeyword, () => {
  pageNumber.value = 1
})

watch(pageSize, () => {
  pageNumber.value = 1
})

watch(totalPages, () => {
  clampPageNumber()
})

onMounted(() => {
  loadPermissions()
})
</script>

<template>
  <div class="space-y-6">
    <div class="flex items-center justify-between">
      <div>
        <h1 class="text-2xl font-bold text-text-main dark:text-white">权限管理</h1>
        <p class="mt-1 text-sm text-text-sub dark:text-slate-400">支持搜索与分页查看权限数据</p>
      </div>
      <button
        @click="openAddDialog"
        class="flex items-center gap-2 rounded-lg bg-primary px-4 py-2 text-white hover:bg-blue-600"
      >
        <span class="material-symbols-outlined text-lg">add</span>
        新增权限
      </button>
    </div>

    <div class="flex gap-4">
      <div class="relative flex-1">
        <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-text-sub">search</span>
        <input
          v-model="searchKeyword"
          type="text"
          placeholder="搜索权限编码或权限名称"
          class="w-full rounded-lg border border-slate-200 bg-white py-2.5 pl-10 pr-4 text-text-main focus:outline-none focus:ring-2 focus:ring-primary/50 dark:border-slate-700 dark:bg-slate-800 dark:text-white"
        />
      </div>
    </div>

    <div class="overflow-hidden rounded-xl border border-slate-200 bg-white dark:border-slate-700 dark:bg-slate-800">
      <table class="w-full">
        <thead class="bg-slate-50 dark:bg-slate-900">
          <tr>
            <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">权限编码</th>
            <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">权限名称</th>
            <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">类型</th>
            <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">状态</th>
            <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">操作</th>
          </tr>
        </thead>

        <tbody class="divide-y divide-slate-100 dark:divide-slate-700">
          <tr v-if="loading" class="text-center">
            <td colspan="5" class="px-4 py-8 text-text-sub dark:text-slate-400">
              <span class="material-symbols-outlined animate-spin">progress_activity</span>
              加载中...
            </td>
          </tr>

          <tr v-else-if="pagedPermissions.length === 0" class="text-center">
            <td colspan="5" class="px-4 py-8 text-text-sub dark:text-slate-400">暂无权限数据</td>
          </tr>

          <tr
            v-else
            v-for="permission in pagedPermissions"
            :key="permission.id"
            class="hover:bg-slate-50 dark:hover:bg-slate-700/50"
          >
            <td class="px-4 py-3">
              <code class="rounded bg-slate-100 px-2 py-0.5 text-sm text-text-main dark:bg-slate-700 dark:text-slate-200">
                {{ permission.permissionCode }}
              </code>
            </td>
            <td class="px-4 py-3 text-text-main dark:text-slate-200">{{ permission.permissionName }}</td>
            <td class="px-4 py-3">
              <span class="rounded-full px-2 py-0.5 text-xs" :class="getTypeClass(permission.permissionType)">
                {{ getTypeText(permission.permissionType) }}
              </span>
            </td>
            <td class="px-4 py-3">
              <span class="rounded-full px-2 py-0.5 text-xs" :class="getStatusClass(permission.status)">
                {{ getStatusText(permission.status) }}
              </span>
            </td>
            <td class="px-4 py-3">
              <div class="flex gap-2">
                <button
                  @click="openEditDialog(permission)"
                  class="rounded p-1.5 hover:bg-slate-100 dark:hover:bg-slate-700"
                  title="编辑"
                >
                  <span class="material-symbols-outlined text-lg text-text-sub">edit</span>
                </button>
                <button
                  @click="handleDelete(permission)"
                  class="rounded p-1.5 hover:bg-slate-100 dark:hover:bg-slate-700"
                  title="删除"
                >
                  <span class="material-symbols-outlined text-lg text-red-500">delete</span>
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="flex flex-wrap items-center justify-between gap-3">
      <span class="text-sm text-text-sub dark:text-slate-400">
        共 {{ total }} 条，当前第 {{ pageNumber }} / {{ totalPages }} 页
      </span>

      <div class="flex items-center gap-2">
        <select
          v-model.number="pageSize"
          class="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-sm text-text-main dark:border-slate-700 dark:bg-slate-800 dark:text-white"
        >
          <option :value="10">10 条/页</option>
          <option :value="20">20 条/页</option>
          <option :value="50">50 条/页</option>
        </select>

        <button
          @click="goPage(pageNumber - 1)"
          :disabled="pageNumber <= 1"
          class="rounded-lg border border-slate-200 px-3 py-1.5 text-sm text-text-main disabled:cursor-not-allowed disabled:opacity-40 dark:border-slate-700 dark:text-white"
        >
          上一页
        </button>

        <button
          @click="goPage(pageNumber + 1)"
          :disabled="pageNumber >= totalPages"
          class="rounded-lg border border-slate-200 px-3 py-1.5 text-sm text-text-main disabled:cursor-not-allowed disabled:opacity-40 dark:border-slate-700 dark:text-white"
        >
          下一页
        </button>
      </div>
    </div>

    <div v-if="showDialog" class="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
      <div class="mx-4 w-full max-w-lg rounded-xl bg-white shadow-xl dark:bg-slate-800">
        <div class="flex items-center justify-between border-b border-slate-200 px-6 py-4 dark:border-slate-700">
          <h3 class="text-lg font-semibold text-text-main dark:text-white">{{ dialogTitle }}</h3>
          <button @click="showDialog = false" class="rounded p-1 hover:bg-slate-100 dark:hover:bg-slate-700">
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>

        <div class="space-y-4 p-6">
          <div>
            <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">权限编码 *</label>
            <input
              v-model="formData.permissionCode"
              type="text"
              placeholder="例如：system:user:view"
              class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            />
          </div>

          <div>
            <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">权限名称 *</label>
            <input
              v-model="formData.permissionName"
              type="text"
              placeholder="请输入权限名称"
              class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            />
          </div>

          <div class="grid grid-cols-2 gap-4">
            <div>
              <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">权限类型</label>
              <select
                v-model="formData.permissionType"
                class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
              >
                <option :value="1">菜单</option>
                <option :value="2">按钮</option>
                <option :value="3">API</option>
              </select>
            </div>

            <div>
              <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">状态</label>
              <select
                v-model="formData.status"
                class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
              >
                <option :value="1">正常</option>
                <option :value="0">禁用</option>
              </select>
            </div>
          </div>
        </div>

        <div class="flex justify-end gap-3 border-t border-slate-200 px-6 py-4 dark:border-slate-700">
          <button
            @click="showDialog = false"
            class="rounded-lg border border-slate-200 px-4 py-2 hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-700"
          >
            取消
          </button>
          <button
            @click="handleSubmit"
            class="rounded-lg bg-primary px-4 py-2 text-white hover:bg-blue-600"
          >
            确定
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
