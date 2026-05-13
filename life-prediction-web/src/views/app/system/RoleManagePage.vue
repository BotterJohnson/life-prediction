<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { systemApi, type PermissionItem, type RoleItem } from '@/api/system'
import { showRequestError, showSuccess, showWarning } from '@/utils/message'

const loadingRoles = ref(false)
const loadingPermissions = ref(false)
const loadingRolePermissions = ref(false)
const savingPermissions = ref(false)

const roles = ref<RoleItem[]>([])
const permissions = ref<PermissionItem[]>([])

const selectedRoleId = ref('')
const assignedPermissionIds = ref<string[]>([])
const selectedAssignedIds = ref<string[]>([])
const selectedUnassignedIds = ref<string[]>([])

const roleSearchKeyword = ref('')
const assignedSearchKeyword = ref('')
const unassignedSearchKeyword = ref('')

const showDialog = ref(false)
const dialogTitle = ref('新增角色')
const isEdit = ref(false)
const formData = ref<Partial<RoleItem>>({
  roleCode: '',
  roleName: '',
  roleLevel: 10,
  status: 1,
  remark: ''
})

function normalizeId(value: string | number | undefined | null) {
  return value == null ? '' : String(value)
}

function sortPermissions(list: PermissionItem[]) {
  return [...list].sort((a, b) => {
    const codeA = a.permissionCode || ''
    const codeB = b.permissionCode || ''
    return codeA.localeCompare(codeB)
  })
}

const filteredRoles = computed(() => {
  const keyword = roleSearchKeyword.value.trim().toLowerCase()
  if (!keyword) {
    return roles.value
  }

  return roles.value.filter(role =>
    role.roleCode?.toLowerCase().includes(keyword) ||
    role.roleName?.toLowerCase().includes(keyword) ||
    role.remark?.toLowerCase().includes(keyword)
  )
})

const selectedRole = computed(() => {
  return roles.value.find(role => normalizeId(role.id) === selectedRoleId.value) || null
})

const assignedPermissionIdSet = computed(() => new Set(assignedPermissionIds.value))

const assignedPermissions = computed(() => {
  return sortPermissions(
    permissions.value.filter(permission => assignedPermissionIdSet.value.has(normalizeId(permission.id)))
  )
})

const unassignedPermissions = computed(() => {
  return sortPermissions(
    permissions.value.filter(permission => !assignedPermissionIdSet.value.has(normalizeId(permission.id)))
  )
})

const displayedAssignedPermissions = computed(() => {
  const keyword = assignedSearchKeyword.value.trim().toLowerCase()
  if (!keyword) {
    return assignedPermissions.value
  }

  return assignedPermissions.value.filter(permission =>
    permission.permissionCode?.toLowerCase().includes(keyword) ||
    permission.permissionName?.toLowerCase().includes(keyword)
  )
})

const displayedUnassignedPermissions = computed(() => {
  const keyword = unassignedSearchKeyword.value.trim().toLowerCase()
  if (!keyword) {
    return unassignedPermissions.value
  }

  return unassignedPermissions.value.filter(permission =>
    permission.permissionCode?.toLowerCase().includes(keyword) ||
    permission.permissionName?.toLowerCase().includes(keyword)
  )
})

const visibleRoles = computed(() => filteredRoles.value)
const visibleAssignedPermissions = computed(() => displayedAssignedPermissions.value)
const visibleUnassignedPermissions = computed(() => displayedUnassignedPermissions.value)

function clearTransferSelection() {
  selectedAssignedIds.value = []
  selectedUnassignedIds.value = []
}

async function loadRoles(preferredRoleId?: string, preferredRoleCode?: string) {
  loadingRoles.value = true
  try {
    const res = await systemApi.getRoleList()
    if (res.code === 200) {
      roles.value = res.data || []

      const nextSelectedRole =
        roles.value.find(role => normalizeId(role.id) === preferredRoleId) ||
        roles.value.find(role => role.roleCode === preferredRoleCode) ||
        roles.value.find(role => normalizeId(role.id) === selectedRoleId.value) ||
        roles.value[0]

      selectedRoleId.value = nextSelectedRole ? normalizeId(nextSelectedRole.id) : ''

      if (selectedRoleId.value) {
        await loadRolePermissions(selectedRoleId.value)
      } else {
        assignedPermissionIds.value = []
        clearTransferSelection()
      }
    }
  } catch (error) {
    console.error('加载角色列表失败:', error)
  } finally {
    loadingRoles.value = false
  }
}

async function loadPermissions() {
  loadingPermissions.value = true
  try {
    const res = await systemApi.getPermissionList()
    if (res.code === 200) {
      permissions.value = res.data || []
    }
  } catch (error) {
    console.error('加载权限列表失败:', error)
  } finally {
    loadingPermissions.value = false
  }
}

async function loadRolePermissions(roleId: string) {
  if (!roleId) {
    assignedPermissionIds.value = []
    clearTransferSelection()
    return
  }

  loadingRolePermissions.value = true
  try {
    const res = await systemApi.getRolePermissionIds(roleId)
    if (res.code === 200) {
      assignedPermissionIds.value = (res.data || []).map(item => String(item))
      clearTransferSelection()
    } else {
      assignedPermissionIds.value = []
    }
  } catch (error) {
    console.error('加载角色权限失败:', error)
    assignedPermissionIds.value = []
  } finally {
    loadingRolePermissions.value = false
  }
}

async function selectRole(roleId: string) {
  if (!roleId || roleId === selectedRoleId.value) {
    return
  }

  selectedRoleId.value = roleId
  await loadRolePermissions(roleId)
}

function isAssignedSelected(permissionId: string) {
  return selectedAssignedIds.value.includes(permissionId)
}

function isUnassignedSelected(permissionId: string) {
  return selectedUnassignedIds.value.includes(permissionId)
}

function toggleAssignedSelection(permissionId: string) {
  if (isAssignedSelected(permissionId)) {
    selectedAssignedIds.value = selectedAssignedIds.value.filter(id => id !== permissionId)
  } else {
    selectedAssignedIds.value = [...selectedAssignedIds.value, permissionId]
  }
}

function toggleUnassignedSelection(permissionId: string) {
  if (isUnassignedSelected(permissionId)) {
    selectedUnassignedIds.value = selectedUnassignedIds.value.filter(id => id !== permissionId)
  } else {
    selectedUnassignedIds.value = [...selectedUnassignedIds.value, permissionId]
  }
}

async function saveRolePermissions(nextIds: string[]) {
  if (!selectedRoleId.value) {
    return
  }

  savingPermissions.value = true
  try {
    const res = await systemApi.updateRolePermissions(
      selectedRoleId.value,
      nextIds.map(id => Number(id))
    )

    if (res.code === 200) {
      assignedPermissionIds.value = [...nextIds]
      clearTransferSelection()
      showSuccess('\u89d2\u8272\u6743\u9650\u5df2\u66f4\u65b0')
    } else {
      showWarning(res.message || '\u4fdd\u5b58\u89d2\u8272\u6743\u9650\u5931\u8d25')
    }
  } catch (error) {
    console.error('保存角色权限失败:', error)
    showRequestError(error, '\u4fdd\u5b58\u89d2\u8272\u6743\u9650\u5931\u8d25')
  } finally {
    savingPermissions.value = false
  }
}

async function moveToAssigned() {
  if (selectedUnassignedIds.value.length === 0) {
    return
  }

  const nextIds = Array.from(new Set([...assignedPermissionIds.value, ...selectedUnassignedIds.value]))
  await saveRolePermissions(nextIds)
}

async function moveToUnassigned() {
  if (selectedAssignedIds.value.length === 0) {
    return
  }

  const selectedSet = new Set(selectedAssignedIds.value)
  const nextIds = assignedPermissionIds.value.filter(id => !selectedSet.has(id))
  await saveRolePermissions(nextIds)
}

function getRoleIcon(roleCode: string) {
  if (roleCode === 'root') return 'shield_person'
  if (roleCode.endsWith('_admin')) return 'admin_panel_settings'
  if (roleCode === 'researcher') return 'science'
  return 'person'
}

function getRoleBadgeClass(role: RoleItem) {
  if (role.roleCode === 'root') {
    return 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-400'
  }
  if (role.roleCode.endsWith('_admin')) {
    return 'bg-purple-100 text-purple-700 dark:bg-purple-900/30 dark:text-purple-400'
  }
  return 'bg-blue-100 text-blue-700 dark:bg-blue-900/30 dark:text-blue-400'
}

function openAddDialog() {
  isEdit.value = false
  dialogTitle.value = '新增角色'
  formData.value = {
    roleCode: '',
    roleName: '',
    roleLevel: 10,
    status: 1,
    remark: ''
  }
  showDialog.value = true
}

function openEditDialog(role: RoleItem) {
  isEdit.value = true
  dialogTitle.value = '编辑角色'
  formData.value = {
    id: role.id,
    roleCode: role.roleCode,
    roleName: role.roleName,
    roleLevel: role.roleLevel,
    status: role.status,
    remark: role.remark
  }
  showDialog.value = true
}

async function handleSubmit() {
  if (!formData.value.roleCode || !formData.value.roleName) {
    showWarning('\u8bf7\u586b\u5199\u89d2\u8272\u7f16\u7801\u548c\u89d2\u8272\u540d\u79f0')
    return
  }

  const currentRoleCode = formData.value.roleCode
  const currentRoleId = normalizeId(formData.value.id as string | number | undefined)

  try {
    const res = isEdit.value
      ? await systemApi.updateRole({ ...formData.value })
      : await systemApi.addRole({ ...formData.value })

    if (res.code === 200) {
      showDialog.value = false
      await loadRoles(currentRoleId || undefined, currentRoleCode)
      showSuccess(isEdit.value ? '\u89d2\u8272\u5df2\u66f4\u65b0' : '\u89d2\u8272\u5df2\u65b0\u589e')
    } else {
      showWarning(res.message || '\u4fdd\u5b58\u89d2\u8272\u5931\u8d25')
    }
  } catch (error) {
    console.error('保存角色失败:', error)
    showRequestError(error, '\u4fdd\u5b58\u89d2\u8272\u5931\u8d25')
  }
}

async function handleDelete(role: RoleItem) {
  if (role.isSystem === 1) {
    showWarning('\u7cfb\u7edf\u89d2\u8272\u4e0d\u5141\u8bb8\u5220\u9664')
    return
  }

  if (!confirm(`确定要删除角色“${role.roleName}”吗？`)) {
    return
  }

  try {
    const res = await systemApi.deleteRole(String(role.id))
    if (res.code === 200) {
      const deletingCurrent = normalizeId(role.id) === selectedRoleId.value
      await loadRoles(deletingCurrent ? undefined : selectedRoleId.value)
      showSuccess('\u89d2\u8272\u5df2\u5220\u9664')
    } else {
      showWarning(res.message || '\u5220\u9664\u89d2\u8272\u5931\u8d25')
    }
  } catch (error) {
    console.error('删除角色失败:', error)
    showRequestError(error, '\u5220\u9664\u89d2\u8272\u5931\u8d25')
  }
}

onMounted(async () => {
  await Promise.all([loadPermissions(), loadRoles()])
})
</script>

<template>
  <div class="flex h-full min-h-0 flex-col gap-6 overflow-hidden">
    <div class="flex items-center justify-between">
      <div>
        <h1 class="text-2xl font-bold text-text-main dark:text-white">角色管理</h1>
        <p class="mt-1 text-sm text-text-sub dark:text-slate-400">
          横向三栏模式：左侧角色，中间已有权限，右侧未分配权限。
        </p>
      </div>
      <button
        @click="openAddDialog"
        class="flex items-center gap-2 rounded-lg bg-primary px-4 py-2 text-white transition-colors hover:bg-blue-600"
      >
        <span class="material-symbols-outlined text-lg">add</span>
        新增角色
      </button>
    </div>

    <div class="grid min-h-0 flex-1 grid-cols-1 gap-6 overflow-hidden xl:grid-cols-[280px_minmax(0,1fr)_minmax(0,1fr)]">
      <section class="flex min-h-0 flex-col overflow-hidden rounded-xl border border-slate-200 bg-white dark:border-slate-700 dark:bg-slate-800">
        <div class="border-b border-slate-200 px-4 py-4 dark:border-slate-700">
          <div class="flex items-center justify-between gap-3">
            <div>
              <h2 class="text-lg font-semibold text-text-main dark:text-white">角色列表</h2>
              <p class="mt-1 text-xs text-text-sub dark:text-slate-400">默认选中第一条角色</p>
            </div>
            <span class="rounded-full bg-slate-100 px-2 py-1 text-xs text-slate-600 dark:bg-slate-700 dark:text-slate-300">
              {{ filteredRoles.length }}
            </span>
          </div>

          <div class="relative mt-3">
            <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-lg text-text-sub">search</span>
            <input
              v-model="roleSearchKeyword"
              type="text"
              placeholder="搜索角色编码或名称"
              class="w-full rounded-lg border border-slate-200 bg-white py-2.5 pl-10 pr-4 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            />
          </div>
        </div>

        <div
          class="system-pane-scroll flex-1 min-h-0 overflow-y-scroll"
          style="scrollbar-gutter: stable;"
        >
          <div v-if="loadingRoles" class="px-4 py-10 text-center text-text-sub dark:text-slate-400">
            <span class="material-symbols-outlined animate-spin">progress_activity</span>
            <div class="mt-2">加载角色中...</div>
          </div>

          <div v-else-if="filteredRoles.length === 0" class="px-4 py-10 text-center text-text-sub dark:text-slate-400">
            暂无角色数据
          </div>

          <button
            v-else
            v-for="role in visibleRoles"
            :key="role.id"
            @click="selectRole(String(role.id))"
            class="w-full border-b border-slate-100 px-4 py-4 text-left transition-colors dark:border-slate-700/60"
            :class="normalizeId(role.id) === selectedRoleId ? 'bg-primary/10 dark:bg-primary/15' : 'hover:bg-slate-50 dark:hover:bg-slate-700/40'"
          >
            <div class="flex items-start gap-3">
              <div class="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-primary/10">
                <span class="material-symbols-outlined text-primary">{{ getRoleIcon(role.roleCode) }}</span>
              </div>
              <div class="min-w-0 flex-1">
                <div class="flex items-center gap-2">
                  <h3 class="truncate font-medium text-text-main dark:text-white">{{ role.roleName }}</h3>
                  <span class="rounded-full px-2 py-0.5 text-[11px]" :class="getRoleBadgeClass(role)">
                    {{ role.isSystem === 1 ? '系统角色' : '普通角色' }}
                  </span>
                </div>
                <p class="mt-1 truncate font-mono text-xs text-text-sub dark:text-slate-400">{{ role.roleCode }}</p>
                <p class="mt-2 line-clamp-2 text-xs text-text-sub dark:text-slate-400">
                  {{ role.remark || '暂无描述' }}
                </p>
              </div>
            </div>
          </button>
        </div>
      </section>

      <section class="flex min-h-0 flex-col overflow-hidden rounded-xl border border-slate-200 bg-white dark:border-slate-700 dark:bg-slate-800">
        <div class="border-b border-slate-200 px-4 py-4 dark:border-slate-700">
          <div class="flex items-start justify-between gap-4">
            <div>
              <h2 class="text-lg font-semibold text-text-main dark:text-white">
                已有权限
              </h2>
              <p class="mt-1 text-sm text-text-sub dark:text-slate-400">
                {{ selectedRole ? `${selectedRole.roleName} 当前已拥有的权限` : '请先选择角色' }}
              </p>
            </div>
            <div class="flex items-center gap-2">
              <span class="rounded-full bg-green-100 px-2 py-1 text-xs text-green-700 dark:bg-green-900/30 dark:text-green-400">
                {{ displayedAssignedPermissions.length }}
              </span>
              <button
                @click="moveToUnassigned"
                :disabled="selectedAssignedIds.length === 0 || savingPermissions"
                class="rounded-lg border border-slate-200 px-3 py-2 text-sm text-text-main transition-colors hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40 dark:border-slate-700 dark:text-white dark:hover:bg-slate-700"
              >
                移到右侧
              </button>
            </div>
          </div>

          <div class="relative mt-3">
            <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-lg text-text-sub">search</span>
            <input
              v-model="assignedSearchKeyword"
              type="text"
              placeholder="搜索已有权限"
              class="w-full rounded-lg border border-slate-200 bg-white py-2 pl-10 pr-4 text-sm text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            />
          </div>
        </div>

        <div v-if="loadingPermissions || loadingRolePermissions" class="px-4 py-16 text-center text-text-sub dark:text-slate-400">
          <span class="material-symbols-outlined animate-spin">progress_activity</span>
          <div class="mt-2">加载权限中...</div>
        </div>

        <div
          v-else
          class="system-pane-scroll min-h-0 flex-1 overflow-y-scroll divide-y divide-slate-100 dark:divide-slate-700"
          style="scrollbar-gutter: stable;"
        >
          <div v-if="displayedAssignedPermissions.length === 0" class="px-4 py-10 text-center text-sm text-text-sub dark:text-slate-400">
            当前没有已分配权限
          </div>

          <button
            v-else
            v-for="permission in visibleAssignedPermissions"
            :key="permission.id"
            @click="toggleAssignedSelection(normalizeId(permission.id))"
            class="w-full px-4 py-3 text-left transition-colors hover:bg-slate-50 dark:hover:bg-slate-700/40"
            :class="isAssignedSelected(normalizeId(permission.id)) ? 'bg-primary/10 dark:bg-primary/15' : ''"
          >
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <div class="truncate font-medium text-text-main dark:text-white">{{ permission.permissionName }}</div>
                <div class="mt-1 truncate font-mono text-xs text-text-sub dark:text-slate-400">{{ permission.permissionCode }}</div>
              </div>
              <span v-if="isAssignedSelected(normalizeId(permission.id))" class="material-symbols-outlined text-primary">check_circle</span>
            </div>
          </button>
        </div>
      </section>

      <section class="flex min-h-0 flex-col overflow-hidden rounded-xl border border-slate-200 bg-white dark:border-slate-700 dark:bg-slate-800">
        <div class="border-b border-slate-200 px-4 py-4 dark:border-slate-700">
          <div class="flex items-start justify-between gap-4">
            <div>
              <h2 class="text-lg font-semibold text-text-main dark:text-white">
                未分配权限
              </h2>
              <p class="mt-1 text-sm text-text-sub dark:text-slate-400">
                {{ selectedRole ? `${selectedRole.roleName} 还没有的权限` : '请先选择角色' }}
              </p>
            </div>
            <div class="flex items-center gap-2">
              <span class="rounded-full bg-slate-100 px-2 py-1 text-xs text-slate-600 dark:bg-slate-700 dark:text-slate-300">
                {{ displayedUnassignedPermissions.length }}
              </span>
              <button
                @click="moveToAssigned"
                :disabled="selectedUnassignedIds.length === 0 || savingPermissions"
                class="rounded-lg border border-slate-200 px-3 py-2 text-sm text-text-main transition-colors hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40 dark:border-slate-700 dark:text-white dark:hover:bg-slate-700"
              >
                加入左侧
              </button>
            </div>
          </div>

          <div class="relative mt-3">
            <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-lg text-text-sub">search</span>
            <input
              v-model="unassignedSearchKeyword"
              type="text"
              placeholder="搜索未分配权限"
              class="w-full rounded-lg border border-slate-200 bg-white py-2 pl-10 pr-4 text-sm text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            />
          </div>
        </div>

        <div v-if="loadingPermissions || loadingRolePermissions" class="px-4 py-16 text-center text-text-sub dark:text-slate-400">
          <span class="material-symbols-outlined animate-spin">progress_activity</span>
          <div class="mt-2">加载权限中...</div>
        </div>

        <div
          v-else
          class="system-pane-scroll min-h-0 flex-1 overflow-y-scroll divide-y divide-slate-100 dark:divide-slate-700"
          style="scrollbar-gutter: stable;"
        >
          <div v-if="displayedUnassignedPermissions.length === 0" class="px-4 py-10 text-center text-sm text-text-sub dark:text-slate-400">
            当前没有未分配权限
          </div>

          <button
            v-else
            v-for="permission in visibleUnassignedPermissions"
            :key="permission.id"
            @click="toggleUnassignedSelection(normalizeId(permission.id))"
            class="w-full px-4 py-3 text-left transition-colors hover:bg-slate-50 dark:hover:bg-slate-700/40"
            :class="isUnassignedSelected(normalizeId(permission.id)) ? 'bg-blue-50 dark:bg-blue-950/20' : ''"
          >
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <div class="truncate font-medium text-text-main dark:text-white">{{ permission.permissionName }}</div>
                <div class="mt-1 truncate font-mono text-xs text-text-sub dark:text-slate-400">{{ permission.permissionCode }}</div>
              </div>
              <span v-if="isUnassignedSelected(normalizeId(permission.id))" class="material-symbols-outlined text-primary">add_circle</span>
            </div>
          </button>
        </div>
      </section>
    </div>

    <div
      v-if="selectedRole"
      class="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm text-text-sub dark:border-slate-700 dark:bg-slate-800 dark:text-slate-400"
    >
      <div class="flex flex-wrap items-center gap-3">
        <span>当前角色：{{ selectedRole.roleName }}（{{ selectedRole.roleCode }}）</span>
        <span v-if="savingPermissions">正在保存权限变更...</span>
      </div>

      <div class="flex items-center gap-2">
        <button
          @click="openEditDialog(selectedRole)"
          class="rounded-lg border border-slate-200 px-3 py-1.5 text-text-main hover:bg-slate-50 dark:border-slate-700 dark:text-white dark:hover:bg-slate-700"
        >
          编辑角色
        </button>
        <button
          v-if="selectedRole.isSystem !== 1"
          @click="handleDelete(selectedRole)"
          class="rounded-lg border border-red-200 px-3 py-1.5 text-red-600 hover:bg-red-50 dark:border-red-900/50 dark:text-red-400 dark:hover:bg-red-950/30"
        >
          删除角色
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
            <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">角色编码 *</label>
            <input
              v-model="formData.roleCode"
              type="text"
              placeholder="例如：system_admin"
              class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            />
          </div>

          <div>
            <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">角色名称 *</label>
            <input
              v-model="formData.roleName"
              type="text"
              placeholder="请输入角色名称"
              class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            />
          </div>

          <div class="grid grid-cols-2 gap-4">
            <div>
              <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">角色等级</label>
              <input
                v-model.number="formData.roleLevel"
                type="number"
                class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
              />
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

          <div>
            <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">备注</label>
            <textarea
              v-model="formData.remark"
              rows="3"
              class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            ></textarea>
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

<style scoped>
.system-pane-scroll {
  scrollbar-width: auto;
  scrollbar-color: #93c5fd #e2e8f0;
}

.system-pane-scroll::-webkit-scrollbar {
  width: 12px;
}

.system-pane-scroll::-webkit-scrollbar-track {
  background: #e2e8f0;
  border-radius: 9999px;
}

.system-pane-scroll::-webkit-scrollbar-thumb {
  background: linear-gradient(180deg, #60a5fa 0%, #3b82f6 100%);
  border-radius: 9999px;
  border: 2px solid #e2e8f0;
}

.dark .system-pane-scroll {
  scrollbar-color: #60a5fa #1e293b;
}

.dark .system-pane-scroll::-webkit-scrollbar-track {
  background: #1e293b;
}

.dark .system-pane-scroll::-webkit-scrollbar-thumb {
  border-color: #1e293b;
}
</style>
