<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { systemApi, type MenuItem, type RoleItem } from '@/api/system'
import { showRequestError, showSuccess, showWarning } from '@/utils/message'

const loadingMenus = ref(false)
const loadingRoles = ref(false)
const loadingMenuRoles = ref(false)
const savingMenuRoles = ref(false)

const menus = ref<MenuItem[]>([])
const roles = ref<RoleItem[]>([])

const expandedIds = ref<Set<number>>(new Set())
const selectedMenuId = ref<number | null>(null)
const assignedRoleIds = ref<string[]>([])
const selectedAssignedIds = ref<string[]>([])
const selectedUnassignedIds = ref<string[]>([])

const menuSearchKeyword = ref('')
const assignedSearchKeyword = ref('')
const unassignedSearchKeyword = ref('')

const showDialog = ref(false)
const dialogTitle = ref('新增菜单')
const isEdit = ref(false)
const formData = ref<Partial<MenuItem>>({
  parentId: 0,
  menuName: '',
  menuCode: '',
  type: 'menu',
  path: '',
  icon: '',
  sortLevel: 0,
  visible: 1,
  status: 1
})

function normalizeId(value: string | number | undefined | null) {
  return value == null ? '' : String(value)
}

function sortRoles(list: RoleItem[]) {
  return [...list].sort((a, b) => {
    const levelA = a.roleLevel ?? 9999
    const levelB = b.roleLevel ?? 9999
    if (levelA !== levelB) {
      return levelA - levelB
    }
    return (a.roleCode || '').localeCompare(b.roleCode || '')
  })
}

function flattenMenus(items: MenuItem[], level = 0): Array<MenuItem & { level: number; hasChildren: boolean }> {
  const result: Array<MenuItem & { level: number; hasChildren: boolean }> = []

  items.forEach(item => {
    const matches = !menuSearchKeyword.value.trim() ||
      item.menuName?.toLowerCase().includes(menuSearchKeyword.value.trim().toLowerCase()) ||
      item.menuCode?.toLowerCase().includes(menuSearchKeyword.value.trim().toLowerCase()) ||
      item.path?.toLowerCase().includes(menuSearchKeyword.value.trim().toLowerCase())

    const children = item.children || []
    const flattenedChildren = flattenMenus(children, level + 1)
    const shouldShow = matches || flattenedChildren.length > 0

    if (!shouldShow) {
      return
    }

    result.push({ ...item, level, hasChildren: children.length > 0 })
    if (children.length > 0 && expandedIds.value.has(item.id)) {
      result.push(...flattenedChildren)
    }
  })

  return result
}

const flatMenuTree = computed(() => flattenMenus(menus.value))

const selectedMenu = computed(() => {
  const targetId = selectedMenuId.value
  if (targetId == null) {
    return null
  }
  return flatMenuTree.value.find(menu => menu.id === targetId)
    || findMenuById(menus.value, targetId)
    || null
})

const assignedRoleIdSet = computed(() => new Set(assignedRoleIds.value))

const assignedRoles = computed(() => {
  return sortRoles(roles.value.filter(role => assignedRoleIdSet.value.has(normalizeId(role.id))))
})

const unassignedRoles = computed(() => {
  return sortRoles(roles.value.filter(role => !assignedRoleIdSet.value.has(normalizeId(role.id))))
})

const displayedAssignedRoles = computed(() => {
  const keyword = assignedSearchKeyword.value.trim().toLowerCase()
  if (!keyword) {
    return assignedRoles.value
  }
  return assignedRoles.value.filter(role =>
    role.roleCode?.toLowerCase().includes(keyword) ||
    role.roleName?.toLowerCase().includes(keyword)
  )
})

const displayedUnassignedRoles = computed(() => {
  const keyword = unassignedSearchKeyword.value.trim().toLowerCase()
  if (!keyword) {
    return unassignedRoles.value
  }
  return unassignedRoles.value.filter(role =>
    role.roleCode?.toLowerCase().includes(keyword) ||
    role.roleName?.toLowerCase().includes(keyword)
  )
})

const visibleMenus = computed(() => flatMenuTree.value)
const visibleAssignedRoles = computed(() => displayedAssignedRoles.value)
const visibleUnassignedRoles = computed(() => displayedUnassignedRoles.value)

const flatMenuList = computed(() => {
  const result: Array<{ id: number; menuName: string; level: number }> = []
  const walk = (items: MenuItem[], level = 0) => {
    items.forEach(item => {
      result.push({ id: item.id, menuName: item.menuName, level })
      if (item.children?.length) {
        walk(item.children, level + 1)
      }
    })
  }
  walk(menus.value)
  return result
})

function findMenuById(items: MenuItem[], targetId: number): MenuItem | null {
  for (const item of items) {
    if (item.id === targetId) {
      return item
    }
    if (item.children?.length) {
      const found = findMenuById(item.children, targetId)
      if (found) {
        return found
      }
    }
  }
  return null
}

function clearTransferSelection() {
  selectedAssignedIds.value = []
  selectedUnassignedIds.value = []
}

function expandAll(items: MenuItem[]) {
  items.forEach(item => {
    if (item.children?.length) {
      expandedIds.value.add(item.id)
      expandAll(item.children)
    }
  })
}

async function loadMenus(preferredMenuId?: number) {
  loadingMenus.value = true
  try {
    const res = await systemApi.getAllMenuTree()
    if (res.code === 200) {
      menus.value = res.data || []
      expandedIds.value = new Set()
      expandAll(menus.value)

      const nextSelectedId =
        preferredMenuId ??
        selectedMenuId.value ??
        flatMenuTree.value[0]?.id ??
        null

      selectedMenuId.value = nextSelectedId
      if (selectedMenuId.value != null) {
        await loadMenuRoles(selectedMenuId.value)
      } else {
        assignedRoleIds.value = []
      }
    }
  } catch (error: any) {
    console.error('加载菜单失败:', error)
    showRequestError(error, '\u52a0\u8f7d\u83dc\u5355\u5931\u8d25')
  } finally {
    loadingMenus.value = false
  }
}

async function loadRoles() {
  loadingRoles.value = true
  try {
    const res = await systemApi.getRoleList()
    if (res.code === 200) {
      roles.value = res.data || []
    }
  } catch (error) {
    console.error('加载角色失败:', error)
  } finally {
    loadingRoles.value = false
  }
}

async function loadMenuRoles(menuId: number) {
  loadingMenuRoles.value = true
  try {
    const res = await systemApi.getMenuRoleIds(menuId)
    if (res.code === 200) {
      assignedRoleIds.value = (res.data || []).map(item => String(item))
      clearTransferSelection()
    } else {
      assignedRoleIds.value = []
    }
  } catch (error) {
    console.error('加载菜单角色失败:', error)
    assignedRoleIds.value = []
  } finally {
    loadingMenuRoles.value = false
  }
}

async function selectMenu(menuId: number) {
  if (selectedMenuId.value === menuId) {
    return
  }
  selectedMenuId.value = menuId
  await loadMenuRoles(menuId)
}

function toggleExpand(id: number) {
  if (expandedIds.value.has(id)) {
    expandedIds.value.delete(id)
  } else {
    expandedIds.value.add(id)
  }
}

function toggleAssignedSelection(roleId: string) {
  if (selectedAssignedIds.value.includes(roleId)) {
    selectedAssignedIds.value = selectedAssignedIds.value.filter(id => id !== roleId)
  } else {
    selectedAssignedIds.value = [...selectedAssignedIds.value, roleId]
  }
}

function toggleUnassignedSelection(roleId: string) {
  if (selectedUnassignedIds.value.includes(roleId)) {
    selectedUnassignedIds.value = selectedUnassignedIds.value.filter(id => id !== roleId)
  } else {
    selectedUnassignedIds.value = [...selectedUnassignedIds.value, roleId]
  }
}

function isAssignedSelected(roleId: string) {
  return selectedAssignedIds.value.includes(roleId)
}

function isUnassignedSelected(roleId: string) {
  return selectedUnassignedIds.value.includes(roleId)
}

async function saveMenuRoles(nextIds: string[]) {
  if (selectedMenuId.value == null) {
    return
  }

  savingMenuRoles.value = true
  try {
    const res = await systemApi.updateMenuRoles(
      selectedMenuId.value,
      nextIds.map(id => Number(id))
    )

    if (res.code === 200) {
      assignedRoleIds.value = [...nextIds]
      clearTransferSelection()
      showSuccess('\u83dc\u5355\u89d2\u8272\u5df2\u66f4\u65b0')
    } else {
      showWarning(res.message || '\u4fdd\u5b58\u83dc\u5355\u89d2\u8272\u5931\u8d25')
    }
  } catch (error) {
    console.error('保存菜单角色失败:', error)
    showRequestError(error, '\u4fdd\u5b58\u83dc\u5355\u89d2\u8272\u5931\u8d25')
  } finally {
    savingMenuRoles.value = false
  }
}

async function moveToAssigned() {
  if (selectedUnassignedIds.value.length === 0) {
    return
  }

  const nextIds = Array.from(new Set([...assignedRoleIds.value, ...selectedUnassignedIds.value]))
  await saveMenuRoles(nextIds)
}

async function moveToUnassigned() {
  if (selectedAssignedIds.value.length === 0) {
    return
  }

  const selectedSet = new Set(selectedAssignedIds.value)
  const nextIds = assignedRoleIds.value.filter(id => !selectedSet.has(id))
  await saveMenuRoles(nextIds)
}

function getStatusText(status: number) {
  return status === 1 ? '正常' : '禁用'
}

function getStatusClass(status: number) {
  return status === 1
    ? 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-400'
    : 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-400'
}

function getRoleBadgeClass(role: RoleItem) {
  if (role.roleCode === 'root') {
    return 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-400'
  }
  if (role.roleCode?.endsWith('_admin')) {
    return 'bg-purple-100 text-purple-700 dark:bg-purple-900/30 dark:text-purple-400'
  }
  return 'bg-blue-100 text-blue-700 dark:bg-blue-900/30 dark:text-blue-400'
}

function openAddDialog(parentId = 0) {
  isEdit.value = false
  dialogTitle.value = parentId ? '新增子菜单' : '新增菜单'
  formData.value = {
    parentId,
    menuName: '',
    menuCode: '',
    type: 'menu',
    path: '',
    icon: '',
    sortLevel: 0,
    visible: 1,
    status: 1
  }
  showDialog.value = true
}

function openEditDialog(menu: MenuItem) {
  isEdit.value = true
  dialogTitle.value = '编辑菜单'
  formData.value = { ...menu }
  showDialog.value = true
}

async function handleSubmit() {
  if (!formData.value.menuName) {
    showWarning('\u8bf7\u8f93\u5165\u83dc\u5355\u540d\u79f0')
    return
  }

  if (!formData.value.menuCode) {
    showWarning('\u8bf7\u8f93\u5165\u83dc\u5355\u7f16\u7801')
    return
  }

  try {
    const data = {
      ...formData.value,
      menuCodeUni: formData.value.menuCode
    }

    const res = isEdit.value
      ? await systemApi.updateMenu(data)
      : await systemApi.addMenu(data)

    if (res.code === 200) {
      showDialog.value = false
      await loadMenus(selectedMenuId.value ?? undefined)
      showSuccess(isEdit.value ? '\u83dc\u5355\u5df2\u66f4\u65b0' : '\u83dc\u5355\u5df2\u65b0\u589e')
    } else {
      showWarning(res.message || '\u4fdd\u5b58\u83dc\u5355\u5931\u8d25')
    }
  } catch (error) {
    console.error('保存菜单失败:', error)
    showRequestError(error, '\u4fdd\u5b58\u83dc\u5355\u5931\u8d25')
  }
}

async function handleDelete(menu: MenuItem) {
  if (!confirm(`确定要删除菜单“${menu.menuName}”吗？`)) {
    return
  }

  try {
    const res = await systemApi.deleteMenu(menu.id)
    if (res.code === 200) {
      await loadMenus()
      showSuccess('\u83dc\u5355\u5df2\u5220\u9664')
    } else {
      showWarning(res.message || '\u5220\u9664\u83dc\u5355\u5931\u8d25')
    }
  } catch (error) {
    console.error('删除菜单失败:', error)
    showRequestError(error, '\u5220\u9664\u83dc\u5355\u5931\u8d25')
  }
}

onMounted(async () => {
  await Promise.all([loadRoles(), loadMenus()])
})
</script>

<template>
  <div class="flex h-full min-h-0 flex-col gap-6 overflow-hidden">
    <div class="flex items-center justify-between">
      <div>
        <h1 class="text-2xl font-bold text-text-main dark:text-white">菜单管理</h1>
        <p class="mt-1 text-sm text-text-sub dark:text-slate-400">
          横向三栏模式：左侧菜单，中间可见角色，右侧不可见角色。
        </p>
      </div>
      <button
        @click="openAddDialog(0)"
        class="flex items-center gap-2 rounded-lg bg-primary px-4 py-2 text-white transition-colors hover:bg-blue-600"
      >
        <span class="material-symbols-outlined text-lg">add</span>
        新增菜单
      </button>
    </div>

    <div class="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800 dark:border-amber-900/50 dark:bg-amber-950/30 dark:text-amber-200">
      菜单角色变更后，重新刷新页面即可验证效果；用户角色不变时，不需要重新登录。
    </div>

    <div class="flex min-h-0 flex-1 flex-col gap-6 overflow-hidden xl:flex-row xl:items-stretch">
      <section class="flex min-h-0 flex-col overflow-hidden rounded-xl border border-slate-200 bg-white dark:border-slate-700 dark:bg-slate-800 xl:w-80 xl:shrink-0">
        <div class="border-b border-slate-200 px-4 py-4 dark:border-slate-700">
          <div class="flex items-center justify-between gap-3">
            <div>
              <h2 class="text-lg font-semibold text-text-main dark:text-white">菜单列表</h2>
              <p class="mt-1 text-xs text-text-sub dark:text-slate-400">支持层级展开与搜索</p>
            </div>
            <span class="rounded-full bg-slate-100 px-2 py-1 text-xs text-slate-600 dark:bg-slate-700 dark:text-slate-300">
              {{ flatMenuTree.length }}
            </span>
          </div>

          <div class="relative mt-3">
            <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-lg text-text-sub">search</span>
            <input
              v-model="menuSearchKeyword"
              type="text"
              placeholder="搜索菜单名称、编码或路径"
              class="w-full rounded-lg border border-slate-200 bg-white py-2.5 pl-10 pr-4 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            />
          </div>
        </div>

        <div
          class="system-pane-scroll flex-1 min-h-0 overflow-y-scroll"
          style="scrollbar-gutter: stable;"
        >
          <div v-if="loadingMenus" class="px-4 py-10 text-center text-text-sub dark:text-slate-400">
            <span class="material-symbols-outlined animate-spin">progress_activity</span>
            <div class="mt-2">加载菜单中...</div>
          </div>

          <div v-else-if="flatMenuTree.length === 0" class="px-4 py-10 text-center text-text-sub dark:text-slate-400">
            暂无菜单数据
          </div>

          <button
            v-else
            v-for="menu in visibleMenus"
            :key="menu.id"
            @click="selectMenu(menu.id)"
            class="w-full border-b border-slate-100 px-4 py-3 text-left transition-colors dark:border-slate-700/60"
            :class="selectedMenuId === menu.id ? 'bg-primary/10 dark:bg-primary/15' : 'hover:bg-slate-50 dark:hover:bg-slate-700/40'"
          >
            <div class="flex items-center gap-2" :style="{ paddingLeft: `${menu.level * 20}px` }">
              <button
                v-if="menu.hasChildren"
                @click.stop="toggleExpand(menu.id)"
                class="rounded p-0.5 hover:bg-slate-200 dark:hover:bg-slate-600"
              >
                <span class="material-symbols-outlined text-sm transition-transform" :class="{ 'rotate-90': expandedIds.has(menu.id) }">
                  chevron_right
                </span>
              </button>
              <span v-else class="w-5"></span>

              <span v-if="menu.icon" class="material-symbols-outlined text-base text-text-sub">{{ menu.icon }}</span>
              <span class="truncate font-medium text-text-main dark:text-white">{{ menu.menuName }}</span>
            </div>
            <div class="mt-1 pl-7 text-xs text-text-sub dark:text-slate-400">
              {{ menu.menuCode }}<span v-if="menu.path"> · {{ menu.path }}</span>
            </div>
          </button>
        </div>
      </section>

      <section class="flex min-h-0 flex-col overflow-hidden rounded-xl border border-slate-200 bg-white dark:border-slate-700 dark:bg-slate-800 xl:min-w-0 xl:flex-1">
        <div class="border-b border-slate-200 px-4 py-4 dark:border-slate-700">
          <div class="flex items-start justify-between gap-4">
            <div>
              <h2 class="text-lg font-semibold text-text-main dark:text-white">可见角色</h2>
              <p class="mt-1 text-sm text-text-sub dark:text-slate-400">
                {{ selectedMenu ? `${selectedMenu.menuName} 当前可见的角色` : '请先选择菜单' }}
              </p>
            </div>
            <div class="flex items-center gap-2">
              <span class="rounded-full bg-green-100 px-2 py-1 text-xs text-green-700 dark:bg-green-900/30 dark:text-green-400">
                {{ displayedAssignedRoles.length }}
              </span>
              <button
                @click="moveToUnassigned"
                :disabled="selectedAssignedIds.length === 0 || savingMenuRoles"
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
              placeholder="搜索可见角色"
              class="w-full rounded-lg border border-slate-200 bg-white py-2 pl-10 pr-4 text-sm text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            />
          </div>
        </div>

        <div v-if="loadingRoles || loadingMenuRoles" class="px-4 py-16 text-center text-text-sub dark:text-slate-400">
          <span class="material-symbols-outlined animate-spin">progress_activity</span>
          <div class="mt-2">加载角色中...</div>
        </div>

        <div
          v-else
          class="system-pane-scroll min-h-0 flex-1 overflow-y-scroll divide-y divide-slate-100 dark:divide-slate-700"
          style="scrollbar-gutter: stable;"
        >
          <div v-if="displayedAssignedRoles.length === 0" class="px-4 py-10 text-center text-sm text-text-sub dark:text-slate-400">
            当前没有可见角色
          </div>

          <button
            v-else
            v-for="role in visibleAssignedRoles"
            :key="role.id"
            @click="toggleAssignedSelection(normalizeId(role.id))"
            class="w-full px-4 py-3 text-left transition-colors hover:bg-slate-50 dark:hover:bg-slate-700/40"
            :class="isAssignedSelected(normalizeId(role.id)) ? 'bg-primary/10 dark:bg-primary/15' : ''"
          >
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <div class="flex items-center gap-2">
                  <div class="truncate font-medium text-text-main dark:text-white">{{ role.roleName }}</div>
                  <span class="rounded-full px-2 py-0.5 text-[11px]" :class="getRoleBadgeClass(role)">
                    {{ role.roleCode }}
                  </span>
                </div>
                <div class="mt-1 truncate text-xs text-text-sub dark:text-slate-400">{{ role.remark || '暂无描述' }}</div>
              </div>
              <span v-if="isAssignedSelected(normalizeId(role.id))" class="material-symbols-outlined text-primary">check_circle</span>
            </div>
          </button>
        </div>
      </section>

      <section class="flex min-h-0 flex-col overflow-hidden rounded-xl border border-slate-200 bg-white dark:border-slate-700 dark:bg-slate-800 xl:min-w-0 xl:flex-1">
        <div class="border-b border-slate-200 px-4 py-4 dark:border-slate-700">
          <div class="flex items-start justify-between gap-4">
            <div>
              <h2 class="text-lg font-semibold text-text-main dark:text-white">不可见角色</h2>
              <p class="mt-1 text-sm text-text-sub dark:text-slate-400">
                {{ selectedMenu ? `${selectedMenu.menuName} 还没有分配的角色` : '请先选择菜单' }}
              </p>
            </div>
            <div class="flex items-center gap-2">
              <span class="rounded-full bg-slate-100 px-2 py-1 text-xs text-slate-600 dark:bg-slate-700 dark:text-slate-300">
                {{ displayedUnassignedRoles.length }}
              </span>
              <button
                @click="moveToAssigned"
                :disabled="selectedUnassignedIds.length === 0 || savingMenuRoles"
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
              placeholder="搜索不可见角色"
              class="w-full rounded-lg border border-slate-200 bg-white py-2 pl-10 pr-4 text-sm text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            />
          </div>
        </div>

        <div v-if="loadingRoles || loadingMenuRoles" class="px-4 py-16 text-center text-text-sub dark:text-slate-400">
          <span class="material-symbols-outlined animate-spin">progress_activity</span>
          <div class="mt-2">加载角色中...</div>
        </div>

        <div
          v-else
          class="system-pane-scroll min-h-0 flex-1 overflow-y-scroll divide-y divide-slate-100 dark:divide-slate-700"
          style="scrollbar-gutter: stable;"
        >
          <div v-if="displayedUnassignedRoles.length === 0" class="px-4 py-10 text-center text-sm text-text-sub dark:text-slate-400">
            当前没有未分配角色
          </div>

          <button
            v-else
            v-for="role in visibleUnassignedRoles"
            :key="role.id"
            @click="toggleUnassignedSelection(normalizeId(role.id))"
            class="w-full px-4 py-3 text-left transition-colors hover:bg-slate-50 dark:hover:bg-slate-700/40"
            :class="isUnassignedSelected(normalizeId(role.id)) ? 'bg-blue-50 dark:bg-blue-950/20' : ''"
          >
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <div class="flex items-center gap-2">
                  <div class="truncate font-medium text-text-main dark:text-white">{{ role.roleName }}</div>
                  <span class="rounded-full px-2 py-0.5 text-[11px]" :class="getRoleBadgeClass(role)">
                    {{ role.roleCode }}
                  </span>
                </div>
                <div class="mt-1 truncate text-xs text-text-sub dark:text-slate-400">{{ role.remark || '暂无描述' }}</div>
              </div>
              <span v-if="isUnassignedSelected(normalizeId(role.id))" class="material-symbols-outlined text-primary">add_circle</span>
            </div>
          </button>
        </div>
      </section>
    </div>

    <div
      v-if="selectedMenu"
      class="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm text-text-sub dark:border-slate-700 dark:bg-slate-800 dark:text-slate-400"
    >
      <div class="flex flex-wrap items-center gap-3">
        <span>当前菜单：{{ selectedMenu.menuName }}（{{ selectedMenu.menuCode }}）</span>
        <span>路径：{{ selectedMenu.path || '-' }}</span>
        <span class="rounded-full px-2 py-0.5 text-xs" :class="getStatusClass(selectedMenu.status)">
          {{ getStatusText(selectedMenu.status) }}
        </span>
        <span v-if="savingMenuRoles">正在保存角色分配...</span>
      </div>

      <div class="flex items-center gap-2">
        <button
          @click="openEditDialog(selectedMenu)"
          class="rounded-lg border border-slate-200 px-3 py-1.5 text-text-main hover:bg-slate-50 dark:border-slate-700 dark:text-white dark:hover:bg-slate-700"
        >
          编辑菜单
        </button>
        <button
          @click="openAddDialog(selectedMenu.id)"
          class="rounded-lg border border-slate-200 px-3 py-1.5 text-text-main hover:bg-slate-50 dark:border-slate-700 dark:text-white dark:hover:bg-slate-700"
        >
          新增子菜单
        </button>
        <button
          @click="handleDelete(selectedMenu)"
          class="rounded-lg border border-red-200 px-3 py-1.5 text-red-600 hover:bg-red-50 dark:border-red-900/50 dark:text-red-400 dark:hover:bg-red-950/30"
        >
          删除菜单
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
            <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">父级菜单</label>
            <select
              v-model="formData.parentId"
              class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            >
              <option :value="0">顶级菜单</option>
              <option v-for="menu in flatMenuList" :key="menu.id" :value="menu.id">
                {{ '　'.repeat(menu.level) }}{{ menu.menuName }}
              </option>
            </select>
          </div>

          <div>
            <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">菜单名称 *</label>
            <input
              v-model="formData.menuName"
              type="text"
              placeholder="请输入菜单名称"
              class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            />
          </div>

          <div>
            <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">菜单编码 *</label>
            <input
              v-model="formData.menuCode"
              type="text"
              placeholder="例如：system:user"
              class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
            />
          </div>

          <div class="grid grid-cols-2 gap-4">
            <div>
              <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">路径</label>
              <input
                v-model="formData.path"
                type="text"
                placeholder="/app/xxx"
                class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
              />
            </div>
            <div>
              <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">图标</label>
              <input
                v-model="formData.icon"
                type="text"
                placeholder="Material Symbol 名称"
                class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
              />
            </div>
          </div>

          <div class="grid grid-cols-3 gap-4">
            <div>
              <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">排序</label>
              <input
                v-model.number="formData.sortLevel"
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
            <div>
              <label class="mb-1 block text-sm font-medium text-text-main dark:text-slate-200">可见</label>
              <select
                v-model="formData.visible"
                class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-text-main dark:border-slate-700 dark:bg-slate-900 dark:text-white"
              >
                <option :value="1">显示</option>
                <option :value="0">隐藏</option>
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
