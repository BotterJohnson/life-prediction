export interface UserInfo {
  id: string | number
  username: string
  nickname?: string
  realName?: string
  phone?: string
  email?: string
  avatar?: string
  gender?: number
  birthday?: string
  remark?: string
}

export interface UpdateProfileParams {
  nickname?: string
  realName?: string
  email?: string
  phone?: string
  gender?: number
  birthday?: string
  avatar?: string
  remark?: string
}

export interface LoginParams {
  username?: string
  phone?: string
  email?: string
  password: string
}

export interface RegisterParams {
  username: string
  password: string
  phone: string
  email?: string
  nickname?: string
}

export interface UserRolePermission {
  userId: string | number
  username: string
  nickname: string
  realName?: string
  email?: string
  phone?: string
  avatar?: string
  gender?: number
  birthday?: string
  remark?: string
  roles: string[]
  permissions: string[]
}
