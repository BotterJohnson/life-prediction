import { http } from '@/utils/request'

export interface QuestionConfig {
  min?: number
  max?: number
  step?: number
  unit?: string
  unit_en?: string
  options?: Array<{
    value: any
    label_zh: string
    label_en: string
    icon?: string
    icon_color?: string
  }>
  showIf?: {
    field: string
    value: any
  }
}

export interface Question {
  id: number
  questionnaireId: number
  questionKey: string
  questionType: 'slider' | 'radio' | 'checkbox' | 'input'
  titleZh: string
  titleEn?: string
  descriptionZh?: string
  descriptionEn?: string
  icon?: string
  iconColor?: string
  required: number
  sortOrder: number
  stepNumber: number
  config?: QuestionConfig
  defaultValue?: string
  validationRule?: string
  status: number
}

export interface Questionnaire {
  id: number
  title: string
  description?: string
  ageGroup: string
  status: number
  version: number
  questions: Question[]
}

export const questionnaireApi = {
  // 用户端：根据年龄段获取问卷
  getByAgeGroup: (ageGroup: string) => {
    return http.get<Questionnaire>(`/data/api/v1/questionnaire/by-age-group/${ageGroup}`)
  },
  
  // 管理员：获取问卷题目列表
  getQuestions: (questionnaireId: number) => {
    return http.get<Question[]>(`/data/api/v1/admin/questionnaire/${questionnaireId}/questions`)
  },
  
  // 管理员：新增题目
  addQuestion: (question: Partial<Question>) => {
    return http.post<Question>('/data/api/v1/admin/questionnaire/question', question)
  },
  
  // 管理员：更新题目
  updateQuestion: (id: number, question: Partial<Question>) => {
    return http.put<boolean>(`/data/api/v1/admin/questionnaire/question/${id}`, question)
  },
  
  // 管理员：删除题目
  deleteQuestion: (id: number) => {
    return http.delete<boolean>(`/data/api/v1/admin/questionnaire/question/${id}`)
  },
  
  // 管理员：批量更新排序
  reorderQuestions: (orders: Array<{ id: number; sortOrder: number }>) => {
    return http.put<boolean>('/data/api/v1/admin/questionnaire/questions/reorder', orders)
  }
}
