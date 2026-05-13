import { http } from '@/utils/request'
import type { LoginParams, RegisterParams, UserRolePermission, UpdateProfileParams } from '@/types/user'

// 菜单树类型
export interface MenuTreeItem {
  id: number
  parentId: number
  menuName: string
  menuCode: string
  type: string
  path: string
  icon: string
  sortLevel: number
  visible: number
  status: number
  translateEn?: string
  children?: MenuTreeItem[]
}

// 菜单 DTO
export interface MenuDTO {
  id?: number
  parentId?: number
  menuName: string
  menuCodeUni: string
  type?: string
  path?: string
  sortLevel?: number
  icon?: string
  visible?: number
  status?: number
  roleIds?: number[]
}

export const authApi = {
  // 用户登录
  login(params: LoginParams) {
    return http.post<string>('/auth/user/login', params)
  },

  // 用户注册
  register(params: RegisterParams) {
    return http.post<boolean>('/auth/user/register', params)
  },

  // 检查登录状态
  checkLogin(loginId: string) {
    return http.get<boolean>('/auth/user/checkLogin', { params: { loginId } })
  },

  // 获取当前用户角色权限
  getCurrentUserRolePermission() {
    return http.get<UserRolePermission>('/auth/user/getCurrentUserRolePermission')
  },

  // 更新用户信息（管理员）
  updateUser(data: any) {
    return http.post<boolean>('/auth/user/update', data)
  },

  // 更新当前用户资料
  updateProfile(data: UpdateProfileParams) {
    return http.post<boolean>('/auth/user/updateProfile', data)
  },

  // 修改当前用户密码
  changePassword(oldPassword: string, newPassword: string) {
    return http.post<boolean>('/auth/user/changePassword', { oldPassword, newPassword })
  },

  // 管理员重置用户密码
  resetPassword(userId: string, newPassword: string) {
    return http.post<boolean>('/auth/user/resetPassword', { userId, newPassword })
  },

  // 获取当前用户菜单树
  getUserMenuTree() {
    return http.get<MenuTreeItem[]>('/auth/menu/getUserMenuTree')
  },

  // 获取所有菜单树（管理员）
  getAllMenuTree() {
    return http.get<MenuTreeItem[]>('/auth/menu/getAllMenuTree')
  },

  // 新增菜单（管理员）
  addMenu(data: MenuDTO) {
    return http.post<boolean>('/auth/menu/add', data)
  },

  // 更新菜单（管理员）
  updateMenu(data: MenuDTO) {
    return http.post<boolean>('/auth/menu/update', data)
  },

  // 删除菜单（管理员）
  deleteMenu(menuId: number) {
    return http.post<boolean>(`/auth/menu/delete/${menuId}`)
  }
}
