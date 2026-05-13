import { http } from '@/utils/request'

export interface HealthPlan {
  id?: number
  title: string
  description?: string
  status?: number
  source?: string
  createTime?: string
  updateTime?: string
}

export const planApi = {
  getList(pendingOnly: boolean = false) {
    return http.get<HealthPlan[]>('/data/plan/list', { params: { pendingOnly } })
  },
  add(data: HealthPlan) {
    return http.post<boolean>('/data/plan/add', data)
  },
  complete(id: number) {
    return http.post<boolean>(`/data/plan/complete/${id}`)
  },
  delete(id: number) {
    return http.delete<boolean>(`/data/plan/delete/${id}`)
  }
}
