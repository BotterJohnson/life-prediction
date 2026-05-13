import request, { http } from '@/utils/request'
import type { AxiosResponse } from 'axios'

// ========== 用户管理 ==========
export interface UserItem {
  id: string
  username: string
  nickname: string
  realName?: string
  email: string
  phone?: string
  avatar?: string
  gender?: number
  status: number
  userType?: string
  roleIds?: number[]
  roleNames?: string[]
  createTime?: string
}

export interface UserPageParams {
  pageNum?: number
  pageSize?: number
  username?: string
  status?: number
}

export interface UserImportResult {
  imported: number
  updated: number
  skipped: number
  errors: string[]
}

export interface UserRoleInfo {
  roleIds: number[]
  roles: RoleItem[]
}

// ========== 角色管理 ==========
export interface RoleItem {
  id: string
  roleCode: string
  roleName: string
  roleLevel?: number
  scopeType?: number
  status: number
  isSystem?: number
  sort?: number
  remark?: string
  createTime?: string
}

// ========== 权限管理 ==========
export interface PermissionItem {
  id: string
  permissionCode: string
  permissionName: string
  permissionType: number
  parentId?: string
  path?: string
  icon?: string
  sort?: number
  status: number
  visible: number
  remark?: string
}

// ========== 菜单管理 ==========
export interface MenuItem {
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
  children?: MenuItem[]
}

// ========== 操作日志 ==========
export interface OperationLogItem {
  id: string
  traceId: string
  userId?: string
  username?: string
  module?: string
  operation: string
  method: string
  params?: string
  result?: string
  ip: string
  location?: string
  userAgent?: string
  status: number
  errorMsg?: string
  costTime: number
  createTime: string
}

export interface LogPageParams {
  pageNumber?: number
  pageSize?: number
  module?: string
  status?: number
  username?: string
}

export const systemApi = {
  // ========== 用户管理 ==========
  getUserList(params?: UserPageParams) {
    return http.post<UserItem[]>('/auth/user/getUserInfoByCondition', params || {})
  },

  getUserPage(params?: UserPageParams) {
    return http.get<{ records: UserItem[], total: number, totalRow: number }>('/auth/user/page', {
      params: {
        pageNumber: params?.pageNum || 1,
        pageSize: params?.pageSize || 10,
        username: params?.username,
        status: params?.status
      }
    })
  },
  
  updateUser(data: Partial<UserItem>) {
    return http.post<boolean>('/auth/user/update', data)
  },
  
  deleteUser(id: string) {
    return http.post<boolean>('/auth/user/delete', { id })
  },

  getUserRoles(userId: string) {
    return http.get<UserRoleInfo>(`/auth/user/${userId}/roles`)
  },

  updateUserRoles(userId: string, roleIds: number[]) {
    return http.put<boolean>(`/auth/user/${userId}/roles`, roleIds)
  },

  importUsers(file: File) {
    const formData = new FormData()
    formData.append('file', file)
    return http.post<UserImportResult>('/auth/user/import', formData)
  },

  exportUsers(params?: UserPageParams) {
    return request.get('/auth/user/export', {
      params: {
        username: params?.username,
        status: params?.status
      },
      responseType: 'blob'
    }) as Promise<AxiosResponse<Blob>>
  },

  // ========== 角色管理 ==========
  getRoleList() {
    return http.get<RoleItem[]>('/auth/role/list')
  },
  
  getRolePage(pageNum: number = 1, pageSize: number = 10) {
    return http.get<{ records: RoleItem[], total: number }>('/auth/role/page', { 
      params: { pageNumber: pageNum, pageSize } 
    })
  },
  
  addRole(data: Partial<RoleItem> & { permissionIds?: string[] | number[] }) {
    return http.post<boolean>('/auth/role/add', data)
  },
  
  updateRole(data: Partial<RoleItem> & { permissionIds?: string[] | number[] }) {
    return http.put<boolean>('/auth/role/update', data)
  },
  
  deleteRole(id: string) {
    return http.delete<boolean>(`/auth/role/remove/${id}`)
  },

  getRolePermissionIds(roleId: string) {
    return http.get<number[]>(`/auth/role/${roleId}/permissions`)
  },

  updateRolePermissions(roleId: string, permissionIds: number[]) {
    return http.put<boolean>(`/auth/role/${roleId}/permissions`, permissionIds)
  },

  // ========== 权限管理 ==========
  getPermissionList() {
    return http.get<PermissionItem[]>('/auth/permission/list')
  },
  
  addPermission(data: Partial<PermissionItem>) {
    return http.post<boolean>('/auth/permission/add', data)
  },
  
  updatePermission(data: Partial<PermissionItem>) {
    return http.put<boolean>('/auth/permission/update', data)
  },
  
  deletePermission(id: string) {
    return http.delete<boolean>(`/auth/permission/remove/${id}`)
  },

  // ========== 菜单管理 ==========
  getAllMenuTree() {
    return http.get<MenuItem[]>('/auth/menu/getAllMenuTree')
  },

  getMenuRoleIds(menuId: number) {
    return http.get<number[]>(`/auth/menu/${menuId}/roles`)
  },

  updateMenuRoles(menuId: number, roleIds: number[]) {
    return http.put<boolean>(`/auth/menu/${menuId}/roles`, roleIds)
  },
  
  addMenu(data: Partial<MenuItem> & { menuCodeUni?: string, roleIds?: number[] }) {
    return http.post<boolean>('/auth/menu/add', data)
  },
  
  updateMenu(data: Partial<MenuItem> & { menuCodeUni?: string, roleIds?: number[] }) {
    return http.post<boolean>('/auth/menu/update', data)
  },
  
  deleteMenu(id: number) {
    return http.post<boolean>(`/auth/menu/delete/${id}`)
  },

  // ========== 操作日志 ==========
  getOperationLogPage(params: LogPageParams) {
    return http.get<{ records: OperationLogItem[], total: number, totalRow: number }>('/auth/log/operation/page', { 
      params: {
        pageNumber: params.pageNumber || 1,
        pageSize: params.pageSize || 10,
        module: params.module,
        status: params.status,
        username: params.username
      }
    })
  },
  
  getOperationLogModules() {
    return http.get<string[]>('/auth/log/operation/modules')
  },
  
  exportOperationLog(params: LogPageParams) {
    return http.get('/auth/log/operation/export', { params, responseType: 'blob' })
  }
}
