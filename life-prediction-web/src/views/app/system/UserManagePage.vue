<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { authApi } from '@/api/auth'
import { systemApi, type RoleItem, type UserImportResult, type UserItem } from '@/api/system'
import { showRequestError, showSuccess, showWarning } from '@/utils/message'

const loading = ref(false)
const importing = ref(false)
const exporting = ref(false)

const users = ref<UserItem[]>([])
const total = ref(0)
const pageNumber = ref(1)
const pageSize = ref(10)
const pageSizeOptions = [10, 20, 30, 50, 100]

const searchKeyword = ref('')
const filterStatus = ref('')
const fileInputRef = ref<HTMLInputElement | null>(null)

const showDialog = ref(false)
const formData = ref<Partial<UserItem>>({})

const roleOptions = ref<RoleItem[]>([])
const showRoleDialog = ref(false)
const roleTarget = ref<UserItem | null>(null)
const selectedRoleIds = ref<number[]>([])
const roleSaving = ref(false)

const showResetPwd = ref(false)
const resetTarget = ref<UserItem | null>(null)
const newPassword = ref('')
const resetError = ref('')
const resetSaving = ref(false)

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))

async function loadUsers() {
  loading.value = true
  try {
    const res = await systemApi.getUserPage({
      pageNum: pageNumber.value,
      pageSize: pageSize.value,
      username: searchKeyword.value || undefined,
      status: filterStatus.value === '' ? undefined : Number(filterStatus.value)
    })

    if (res.code === 200 && res.data) {
      users.value = res.data.records || []
      total.value = res.data.totalRow ?? res.data.total ?? 0

      if (pageNumber.value > 1 && users.value.length === 0 && total.value > 0) {
        pageNumber.value = Math.min(pageNumber.value - 1, totalPages.value)
        await loadUsers()
      }
    }
  } catch (error) {
    showRequestError(error, '加载用户列表失败')
  } finally {
    loading.value = false
  }
}

async function loadRoleOptions() {
  try {
    const res = await systemApi.getRoleList()
    if (res.code === 200 && res.data) {
      roleOptions.value = res.data
    }
  } catch (error) {
    showRequestError(error, '加载角色列表失败')
  }
}

function handleSearch() {
  pageNumber.value = 1
  loadUsers()
}

function handlePageChange(page: number) {
  const nextPage = Math.min(Math.max(1, page), totalPages.value)
  if (nextPage === pageNumber.value) {
    return
  }

  pageNumber.value = nextPage
  loadUsers()
}

function handlePageSizeChange() {
  pageNumber.value = 1
  loadUsers()
}

function getStatusText(status: number) {
  return status === 1 ? '正常' : '禁用'
}

function getStatusClass(status: number) {
  return status === 1
    ? 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-400'
    : 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-400'
}

function formatTime(time?: string) {
  return time ? new Date(time).toLocaleString('zh-CN') : '-'
}

function getRoleNames(user: UserItem) {
  return user.roleNames?.length ? user.roleNames.join('、') : '-'
}

async function handleToggleStatus(user: UserItem) {
  try {
    const nextStatus = user.status === 1 ? 0 : 1
    const res = await systemApi.updateUser({ id: user.id, status: nextStatus })
    if (res.code === 200) {
      user.status = nextStatus
      showSuccess(nextStatus === 1 ? '用户已启用' : '用户已禁用')
    } else {
      showWarning(res.message || '更新用户状态失败')
    }
  } catch (error) {
    showRequestError(error, '更新用户状态失败')
  }
}

function openEditDialog(user: UserItem) {
  formData.value = { ...user }
  showDialog.value = true
}

async function handleSubmit() {
  try {
    const res = await systemApi.updateUser(formData.value)
    if (res.code === 200) {
      showDialog.value = false
      showSuccess('用户信息已更新')
      await loadUsers()
    } else {
      showWarning(res.message || '保存失败')
    }
  } catch (error) {
    showRequestError(error, '保存用户失败')
  }
}

async function handleDelete(user: UserItem) {
  if (!window.confirm(`确定删除用户「${user.username}」吗？`)) {
    return
  }

  try {
    const res = await systemApi.deleteUser(user.id)
    if (res.code === 200) {
      showSuccess('用户已删除')
      await loadUsers()
    } else {
      showWarning(res.message || '删除失败')
    }
  } catch (error) {
    showRequestError(error, '删除用户失败')
  }
}

async function openRoleDialog(user: UserItem) {
  roleTarget.value = user
  selectedRoleIds.value = []
  showRoleDialog.value = true

  try {
    const res = await systemApi.getUserRoles(user.id)
    if (res.code === 200 && res.data) {
      selectedRoleIds.value = res.data.roleIds || []
      user.roleIds = res.data.roleIds || []
      user.roleNames = (res.data.roles || []).map(role => role.roleName)
    }
  } catch (error) {
    showRequestError(error, '加载用户角色失败')
  }
}

async function handleSaveRoles() {
  if (!roleTarget.value) {
    return
  }

  try {
    roleSaving.value = true
    const roleIds = [...selectedRoleIds.value]
    const res = await systemApi.updateUserRoles(roleTarget.value.id, roleIds)
    if (res.code === 200) {
      const selectedRoles = roleOptions.value.filter(role => roleIds.includes(Number(role.id)))
      roleTarget.value.roleIds = roleIds
      roleTarget.value.roleNames = selectedRoles.map(role => role.roleName)
      showRoleDialog.value = false
      showSuccess('用户角色已更新')
    } else {
      showWarning(res.message || '更新用户角色失败')
    }
  } catch (error) {
    showRequestError(error, '更新用户角色失败')
  } finally {
    roleSaving.value = false
  }
}

function openResetPwd(user: UserItem) {
  resetTarget.value = user
  newPassword.value = ''
  resetError.value = ''
  showResetPwd.value = true
}

async function handleResetPwd() {
  resetError.value = ''
  if (!newPassword.value || newPassword.value.length < 6) {
    resetError.value = '密码长度不能少于 6 位'
    return
  }

  try {
    resetSaving.value = true
    const res = await authApi.resetPassword(resetTarget.value!.id, newPassword.value)
    if (res.code === 200) {
      showResetPwd.value = false
      showSuccess('密码重置成功')
    } else {
      resetError.value = res.message || '重置失败'
    }
  } catch (error: any) {
    resetError.value = error?.message || '重置失败'
  } finally {
    resetSaving.value = false
  }
}

function triggerImport() {
  fileInputRef.value?.click()
}

function buildImportSummary(summary: UserImportResult) {
  return `导入完成：新增 ${summary.imported}，更新 ${summary.updated}，跳过 ${summary.skipped}`
}

async function handleImportChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) {
    return
  }

  try {
    importing.value = true
    const res = await systemApi.importUsers(file)
    if (res.code === 200 && res.data) {
      showSuccess(buildImportSummary(res.data))
      if (res.data.errors?.length) {
        showWarning(`部分记录未导入：${res.data.errors.slice(0, 3).join('；')}`)
      }
      await loadUsers()
    } else {
      showWarning(res.message || '导入失败')
    }
  } catch (error) {
    showRequestError(error, '导入用户失败')
  } finally {
    importing.value = false
    input.value = ''
  }
}

async function handleExport() {
  try {
    exporting.value = true
    const response = await systemApi.exportUsers({
      username: searchKeyword.value || undefined,
      status: filterStatus.value === '' ? undefined : Number(filterStatus.value)
    })

    const blob = response.data
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `users-${new Date().toISOString().slice(0, 10)}.csv`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    showSuccess('用户数据已导出')
  } catch (error) {
    showRequestError(error, '导出用户失败')
  } finally {
    exporting.value = false
  }
}

onMounted(() => {
  loadRoleOptions()
  loadUsers()
})
</script>

<template>
  <div class="flex h-full min-h-0 flex-col gap-6">
    <input
      ref="fileInputRef"
      type="file"
      accept=".csv,text/csv"
      class="hidden"
      @change="handleImportChange"
    >

    <div class="flex items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold text-text-main dark:text-white">用户管理</h1>
        <p class="mt-1 text-sm text-text-sub dark:text-slate-400">分页管理系统用户，并支持 CSV 导入导出</p>
      </div>

      <div class="flex items-center gap-3">
        <button
          class="rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm text-text-main transition-colors hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50 dark:border-slate-700 dark:bg-slate-800 dark:text-white dark:hover:bg-slate-700"
          :disabled="importing"
          @click="triggerImport"
        >
          {{ importing ? '导入中...' : '导入用户' }}
        </button>

        <button
          class="rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm text-text-main transition-colors hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50 dark:border-slate-700 dark:bg-slate-800 dark:text-white dark:hover:bg-slate-700"
          :disabled="exporting"
          @click="handleExport"
        >
          {{ exporting ? '导出中...' : '导出用户' }}
        </button>
      </div>
    </div>

    <div class="rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm text-text-sub dark:border-slate-700 dark:bg-slate-800 dark:text-slate-400">
      支持 CSV 导入，列名可使用 `username,nickname,realName,email,phone,status,userType,remark,password`。
      `password` 留空时默认使用 `123456`。
    </div>

    <div class="flex flex-wrap items-center gap-4">
      <div class="relative min-w-[240px] flex-1">
        <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-text-sub">search</span>
        <input
          v-model="searchKeyword"
          type="text"
          placeholder="搜索用户名或昵称"
          @keyup.enter="handleSearch"
          class="w-full rounded-lg border border-slate-200 bg-white py-2.5 pl-10 pr-4 text-text-main dark:border-slate-700 dark:bg-slate-800 dark:text-white"
        >
      </div>

      <select
        v-model="filterStatus"
        @change="handleSearch"
        class="rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-text-main dark:border-slate-700 dark:bg-slate-800 dark:text-white"
      >
        <option value="">全部状态</option>
        <option value="1">正常</option>
        <option value="0">禁用</option>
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
        <table class="min-w-[1280px] w-full table-auto">
          <thead class="sticky top-0 z-10 bg-slate-50 dark:bg-slate-900">
            <tr>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">用户名</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">昵称</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">邮箱</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">手机号</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">用户类型</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">状态</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">创建时间</th>
              <th class="px-4 py-3 text-left text-sm font-medium text-text-sub dark:text-slate-400">操作</th>
            </tr>
          </thead>

          <tbody class="divide-y divide-slate-100 dark:divide-slate-700">
            <tr v-if="loading">
              <td colspan="8" class="px-4 py-10 text-center text-text-sub dark:text-slate-400">加载中...</td>
            </tr>

            <tr v-else-if="users.length === 0">
              <td colspan="8" class="px-4 py-10 text-center text-text-sub dark:text-slate-400">暂无用户数据</td>
            </tr>

            <tr
              v-else
              v-for="user in users"
              :key="user.id"
              class="hover:bg-slate-50 dark:hover:bg-slate-700/50"
            >
              <td class="px-4 py-3">
                <div class="flex items-center gap-3">
                  <div class="flex h-8 w-8 items-center justify-center rounded-full bg-primary/10 font-medium text-primary">
                    {{ user.nickname?.charAt(0) || user.username?.charAt(0) || 'U' }}
                  </div>
                  <div>
                    <div class="font-medium text-text-main dark:text-white">{{ user.username }}</div>
                    <div class="text-xs text-text-sub dark:text-slate-400">{{ user.realName || '-' }}</div>
                  </div>
                </div>
              </td>

              <td class="px-4 py-3 text-text-main dark:text-slate-200">{{ user.nickname || '-' }}</td>
              <td class="px-4 py-3 text-text-sub dark:text-slate-400">{{ user.email || '-' }}</td>
              <td class="px-4 py-3 text-text-sub dark:text-slate-400">{{ user.phone || '-' }}</td>
              <td class="px-4 py-3 text-text-sub dark:text-slate-400">
                <div>{{ user.userType || '-' }}</div>
                <div class="mt-1 text-xs text-slate-400 line-clamp-2">{{ getRoleNames(user) }}</div>
              </td>
              <td class="px-4 py-3">
                <span class="rounded-full px-2 py-0.5 text-xs" :class="getStatusClass(user.status)">
                  {{ getStatusText(user.status) }}
                </span>
              </td>
              <td class="px-4 py-3 text-sm text-text-sub dark:text-slate-400">{{ formatTime(user.createTime) }}</td>
              <td class="px-4 py-3">
                <div class="flex items-center gap-2">
                  <button
                    class="rounded p-1.5 transition-colors hover:bg-slate-100 dark:hover:bg-slate-700"
                    title="配置角色"
                    @click="openRoleDialog(user)"
                  >
                    <span class="material-symbols-outlined text-lg text-violet-500">admin_panel_settings</span>
                  </button>
                  <button
                    class="rounded p-1.5 transition-colors hover:bg-slate-100 dark:hover:bg-slate-700"
                    title="编辑"
                    @click="openEditDialog(user)"
                  >
                    <span class="material-symbols-outlined text-lg text-text-sub">edit</span>
                  </button>

                  <button
                    class="rounded p-1.5 transition-colors hover:bg-slate-100 dark:hover:bg-slate-700"
                    title="重置密码"
                    @click="openResetPwd(user)"
                  >
                    <span class="material-symbols-outlined text-lg text-blue-500">key</span>
                  </button>

                  <button
                    class="rounded p-1.5 transition-colors hover:bg-slate-100 dark:hover:bg-slate-700"
                    :title="user.status === 1 ? '禁用用户' : '启用用户'"
                    @click="handleToggleStatus(user)"
                  >
                    <span
                      class="material-symbols-outlined text-lg"
                      :class="user.status === 1 ? 'text-orange-500' : 'text-green-500'"
                    >
                      {{ user.status === 1 ? 'block' : 'check_circle' }}
                    </span>
                  </button>

                  <button
                    class="rounded p-1.5 transition-colors hover:bg-slate-100 dark:hover:bg-slate-700"
                    title="删除"
                    @click="handleDelete(user)"
                  >
                    <span class="material-symbols-outlined text-lg text-red-500">delete</span>
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="flex flex-wrap items-center justify-between gap-4 border-t border-slate-200 px-4 py-3 dark:border-slate-700">
        <div class="text-sm text-text-sub dark:text-slate-400">
          共 {{ total }} 条，当前第 {{ pageNumber }} / {{ totalPages }} 页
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
            @click="handlePageChange(pageNumber - 1)"
            :disabled="pageNumber <= 1"
            class="rounded-lg border border-slate-200 px-3 py-2 text-sm text-text-main disabled:cursor-not-allowed disabled:opacity-40 dark:border-slate-700 dark:text-white"
          >
            上一页
          </button>

          <button
            @click="handlePageChange(pageNumber + 1)"
            :disabled="pageNumber >= totalPages"
            class="rounded-lg border border-slate-200 px-3 py-2 text-sm text-text-main disabled:cursor-not-allowed disabled:opacity-40 dark:border-slate-700 dark:text-white"
          >
            下一页
          </button>
        </div>
      </div>
    </div>
  </div>

  <div v-if="showDialog" class="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
    <div class="mx-4 w-full max-w-lg rounded-xl bg-white shadow-xl dark:bg-slate-800">
      <div class="flex items-center justify-between border-b border-slate-200 px-6 py-4 dark:border-slate-700">
        <h3 class="text-lg font-semibold text-text-main dark:text-white">编辑用户</h3>
        <button class="rounded p-1 hover:bg-slate-100 dark:hover:bg-slate-700" @click="showDialog = false">
          <span class="material-symbols-outlined">close</span>
        </button>
      </div>

      <div class="space-y-4 p-6">
        <div>
          <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">用户名</label>
          <input
            v-model="formData.username"
            type="text"
            disabled
            class="w-full rounded-lg border border-slate-200 bg-slate-100 px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
          >
        </div>

        <div>
          <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">昵称</label>
          <input
            v-model="formData.nickname"
            type="text"
            class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
          >
        </div>

        <div class="grid grid-cols-2 gap-4">
          <div>
            <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">邮箱</label>
            <input
              v-model="formData.email"
              type="email"
              class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            >
          </div>

          <div>
            <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">手机号</label>
            <input
              v-model="formData.phone"
              type="text"
              class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            >
          </div>
        </div>

        <div class="grid grid-cols-2 gap-4">
          <div>
            <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">用户类型</label>
            <input
              v-model="formData.userType"
              type="text"
              class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            >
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
          class="rounded-lg border border-slate-200 px-4 py-2 hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-700"
          @click="showDialog = false"
        >
          取消
        </button>
        <button class="rounded-lg bg-primary px-4 py-2 text-white hover:bg-blue-600" @click="handleSubmit">
          保存
        </button>
      </div>
    </div>
  </div>

  <div v-if="showRoleDialog" class="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
    <div class="mx-4 w-full max-w-xl rounded-xl bg-white shadow-xl dark:bg-slate-800">
      <div class="flex items-center justify-between border-b border-slate-200 px-6 py-4 dark:border-slate-700">
        <h3 class="text-lg font-semibold text-text-main dark:text-white">配置角色 - {{ roleTarget?.username }}</h3>
        <button class="rounded p-1 hover:bg-slate-100 dark:hover:bg-slate-700" @click="showRoleDialog = false">
          <span class="material-symbols-outlined">close</span>
        </button>
      </div>

      <div class="space-y-4 p-6">
        <div class="rounded-lg bg-slate-50 px-4 py-3 text-sm text-text-sub dark:bg-slate-900 dark:text-slate-400">
          已选角色：{{ selectedRoleIds.length }} 个
        </div>

        <div class="grid max-h-[360px] gap-3 overflow-auto sm:grid-cols-2">
          <label
            v-for="role in roleOptions"
            :key="role.id"
            class="flex cursor-pointer items-start gap-3 rounded-lg border border-slate-200 px-4 py-3 transition-colors hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-700"
          >
            <input
              v-model="selectedRoleIds"
              :value="Number(role.id)"
              type="checkbox"
              class="mt-1 h-4 w-4 rounded border-slate-300 text-primary focus:ring-primary"
            >
            <div class="min-w-0">
              <div class="font-medium text-text-main dark:text-white">{{ role.roleName }}</div>
              <div class="text-xs text-text-sub dark:text-slate-400">{{ role.roleCode }}</div>
            </div>
          </label>
        </div>
      </div>

      <div class="flex justify-end gap-3 border-t border-slate-200 px-6 py-4 dark:border-slate-700">
        <button
          class="rounded-lg border border-slate-200 px-4 py-2 hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-700"
          @click="showRoleDialog = false"
        >
          取消
        </button>
        <button
          class="rounded-lg bg-primary px-4 py-2 text-white hover:bg-blue-600 disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="roleSaving"
          @click="handleSaveRoles"
        >
          {{ roleSaving ? '保存中...' : '保存角色' }}
        </button>
      </div>
    </div>
  </div>

  <div v-if="showResetPwd" class="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
    <div class="mx-4 w-full max-w-sm rounded-xl bg-white shadow-xl dark:bg-slate-800">
      <div class="flex items-center justify-between border-b border-slate-200 px-6 py-4 dark:border-slate-700">
        <h3 class="text-lg font-semibold text-text-main dark:text-white">重置密码 - {{ resetTarget?.username }}</h3>
        <button class="rounded p-1 hover:bg-slate-100 dark:hover:bg-slate-700" @click="showResetPwd = false">
          <span class="material-symbols-outlined">close</span>
        </button>
      </div>

      <div class="space-y-4 p-6">
        <div
          v-if="resetError"
          class="rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-600 dark:border-red-500/20 dark:bg-red-500/10 dark:text-red-400"
        >
          {{ resetError }}
        </div>

        <div>
          <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">新密码</label>
          <input
            v-model="newPassword"
            type="password"
            placeholder="请输入新密码，至少 6 位"
            class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
          >
        </div>
      </div>

      <div class="flex justify-end gap-3 border-t border-slate-200 px-6 py-4 dark:border-slate-700">
        <button
          class="rounded-lg border border-slate-200 px-4 py-2 hover:bg-slate-50 dark:border-slate-700 dark:hover:bg-slate-700"
          @click="showResetPwd = false"
        >
          取消
        </button>
        <button
          class="rounded-lg bg-primary px-4 py-2 text-white hover:bg-blue-600 disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="resetSaving"
          @click="handleResetPwd"
        >
          {{ resetSaving ? '提交中...' : '确认重置' }}
        </button>
      </div>
    </div>
  </div>
</template>
