import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '@/api/auth'
import type { UserInfo, LoginParams, RegisterParams } from '@/types/user'
import { useMenuStore } from './menu'

export const useUserStore = defineStore(
  'user',
  () => {
    const token = ref<string>('')
    const userInfo = ref<UserInfo | null>(null)
    const roles = ref<string[]>([])
    const permissions = ref<string[]>([])

    const isLoggedIn = computed(() => !!token.value)
    const username = computed(() => userInfo.value?.username || '')
    const nickname = computed(() => userInfo.value?.nickname || username.value)
    const realName = computed(() => userInfo.value?.realName || '')
    const email = computed(() => userInfo.value?.email || '')
    const phone = computed(() => userInfo.value?.phone || '')
    const avatar = computed(() => userInfo.value?.avatar || '')
    const gender = computed(() => userInfo.value?.gender || 0)
    const birthday = computed(() => userInfo.value?.birthday || '')
    const remark = computed(() => userInfo.value?.remark || '')

    // 登录
    async function login(params: LoginParams) {
      const res = await authApi.login(params)
      if (res.code === 200) {
        token.value = res.data
        await fetchUserInfo()
        // 登录成功后获取菜单
        const menuStore = useMenuStore()
        await menuStore.fetchUserMenu()
        return true
      }
      throw new Error(res.message)
    }

    // 注册
    async function register(params: RegisterParams) {
      console.log(params)
      const res = await authApi.register(params)
      if (res.code === 200) {
        return true
      }
      throw new Error(res.message)
    }

    // 获取用户信息
    async function fetchUserInfo() {
      if (!token.value) return
      try {
        const res = await authApi.getCurrentUserRolePermission()
        if (res.code === 200) {
          userInfo.value = {
            id: String(res.data.userId),
            username: res.data.username,
            nickname: res.data.nickname,
            realName: res.data.realName,
            email: res.data.email,
            phone: res.data.phone,
            avatar: res.data.avatar,
            gender: res.data.gender,
            birthday: res.data.birthday,
            remark: res.data.remark
          }
          roles.value = res.data.roles || []
          permissions.value = res.data.permissions || []
        }
      } catch (error) {
        // Token 可能已过期，清除登录状态
        console.error('获取用户信息失败:', error)
        logout()
      }
    }

    // 更新用户资料
    function updateUserInfo(info: Partial<UserInfo>) {
      if (userInfo.value) {
        userInfo.value = { ...userInfo.value, ...info }
      }
    }

    // 登出
    function logout() {
      token.value = ''
      userInfo.value = null
      roles.value = []
      permissions.value = []
      // 清空菜单
      const menuStore = useMenuStore()
      menuStore.clearMenu()
    }

    // 检查权限
    function hasPermission(permission: string): boolean {
      return permissions.value.includes(permission) || roles.value.includes('root')
    }

    // 检查角色
    function hasRole(role: string): boolean {
      return roles.value.includes(role)
    }

    // 社交登录设置 Token 后的处理
    async function setSocialToken(newToken: string) {
      token.value = newToken
      await fetchUserInfo()
      const menuStore = useMenuStore()
      await menuStore.fetchUserMenu()
    }

    // 初始化：如果有token但没有userInfo，尝试获取用户信息和菜单
    async function init() {
      if (token.value && !userInfo.value) {
        await fetchUserInfo()
        const menuStore = useMenuStore()
        await menuStore.fetchUserMenu()
      }
    }

    return {
      token,
      userInfo,
      roles,
      permissions,
      isLoggedIn,
      username,
      nickname,
      realName,
      email,
      phone,
      avatar,
      gender,
      birthday,
      remark,
      login,
      register,
      setSocialToken,
      fetchUserInfo,
      updateUserInfo,
      logout,
      hasPermission,
      hasRole,
      init
    }
  },
  {
    persist: {
      key: 'life-prediction-user',
      paths: ['token', 'userInfo', 'roles', 'permissions']
    }
  }
)
