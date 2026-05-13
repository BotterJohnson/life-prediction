import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi, type MenuTreeItem } from '@/api/auth'
import { addDynamicRoutes, resetRouter } from '@/router'

export const useMenuStore = defineStore('menu', () => {
  const menuTree = ref<MenuTreeItem[]>([])
  const loading = ref(false)

  // 扁平化菜单列表（用于路由匹配）
  const flatMenus = computed(() => {
    const result: MenuTreeItem[] = []
    const flatten = (items: MenuTreeItem[]) => {
      items.forEach(item => {
        result.push(item)
        if (item.children?.length) {
          flatten(item.children)
        }
      })
    }
    flatten(menuTree.value)
    return result
  })

  // 获取用户菜单
  async function fetchUserMenu() {
    loading.value = true
    try {
      const res = await authApi.getUserMenuTree()
      if (res.code === 200) {
        menuTree.value = res.data || []
        // 根据菜单动态添加路由
        if (menuTree.value.length > 0) {
          addDynamicRoutes(menuTree.value)
        }
      }
    } catch (error) {
      console.error('获取菜单失败:', error)
      menuTree.value = []
    } finally {
      loading.value = false
    }
  }

  // 清空菜单
  function clearMenu() {
    menuTree.value = []
    resetRouter()
  }

  // 根据路径查找菜单
  function findMenuByPath(path: string): MenuTreeItem | undefined {
    return flatMenus.value.find(m => m.path === path)
  }

  return {
    menuTree,
    flatMenus,
    loading,
    fetchUserMenu,
    clearMenu,
    findMenuByPath
  }
})
