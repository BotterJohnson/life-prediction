import { http } from '@/utils/request'

export interface PredictionParams {
  model_type: string
  data: {
    age: number
    smoking: boolean
    sbp: number
    activity_level: number
    bmi: number
    [key: string]: any
  }
}

export interface PredictionSuggestion {
  period?: string
  title?: string
  tasks?: string[]
}

export interface PredictionResult {
  model_type: string
  model_version: string
  prediction: {
    predicted_lifespan: number
    unit: string
    age_group: string
    risk_score?: number
    risk_level?: string
    remaining_years?: number
    cox_risk_score?: number
  }
  confidence: number
  details: {
    risk_factors: string[]
    suggestions: Array<string | PredictionSuggestion>
    health_score: number
    model_used: string
    missing_params?: string[]
    confidence_tips?: string[]
    params_completeness?: string
    radar_scores?: Record<string, number>
  }
}

export interface PredictModelInfo {
  model_type: string
  name: string
  version: string
  description: string
  input_schema: Record<string, any>
  output_schema: Record<string, any>
}

export interface PredictModelsResponse {
  models: PredictModelInfo[]
  total: number
}

export const predictionApi = {
  // 同步预测
  predict(params: PredictionParams) {
    return http.post<PredictionResult>('/pre/v1/predict', params)
  },

  // 异步预测
  predictAsync(params: PredictionParams) {
    return http.post<{ task_id: string }>('/pre/v1/predict/async', params)
  },

  // 查询异步结果
  getPredictResult(taskId: string) {
    return http.get<PredictionResult>(`/pre/v1/predict/result/${taskId}`)
  },

  // 获取预测历史
  getPredictHistory() {
    return http.get<any[]>('/pre/v1/predict/history')
  },

  // 获取可用模型
  getModels() {
    return http.get<PredictModelsResponse>('/pre/v1/models')
  },

  getModelInfo(modelType: string) {
    return http.get<PredictModelInfo>(`/pre/v1/models/${modelType}`)
  },

  reloadModels(modelType?: string) {
    return http.post<any>('/pre/v1/models/reload', modelType ? { model_type: modelType } : {})
  },

  getModelSchema(modelType: string) {
    return http.get<{ model_type: string; input_schema: Record<string, any>; output_schema: Record<string, any> }>(`/pre/v1/models/${modelType}/schema`)
  },

  triggerTraining() {
    return http.post<{ status: string }>('/pre/v1/models/train')
  },

  getModelMetadata() {
    return http.get<{ model_type: string; metadata: Record<string, any> }>('/pre/v1/models/metadata')
  },

  // 健康检查
  healthCheck() {
    return http.get<any>('/pre/v1/health')
  }
}
