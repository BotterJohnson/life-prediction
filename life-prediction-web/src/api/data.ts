import { http } from '@/utils/request'
import type { PageResult } from '@/types/common'

// 仪表盘概览数据
export interface DashboardOverview {
  hasPredictionData?: boolean
  predictedAge: number | null
  predictedAgeChange: number | null
  healthScore: number
  healthScoreChange: number
  lifespanBoost: number
  biologicalAge: number
  biologicalAgeGap: number
  lastSyncTime: string
}

// 健康趋势数据
export interface HealthTrendItem {
  month: number
  score: number
}

// 风险因子数据
export interface RiskFactor {
  key: string
  value: number
  status: 'excellent' | 'normal' | 'warning' | 'low'
}

// 寿命影响因素
export interface LifeFactor {
  key: string
  value: number
  color: string
}

// 健康建议
export interface HealthSuggestion {
  key: string
  title: string
  icon: string
  description: string
  impact: string | null
}

// 国家寿命数据（WHO life_expectancy_data 表）
export interface CountryLifeExpectancy {
  id: number
  country: string
  region: string
  year: number
  infantDeaths: number
  underFiveDeaths: number
  adultMortality: number
  alcoholConsumption: number
  hepatitisB: number
  measles: number
  bmi: number
  polio: number
  diphtheria: number
  incidentsHiv: number
  gdpPerCapita: number
  populationMln: number
  thinnessTenNineteenYears: number
  thinnessFiveNineYears: number
  schooling: number
  economyStatusDeveloped: number
  economyStatusDeveloping: number
  lifeExpectancy: number
  countryReq: string
  regionReq: string
}

// 个人健康数据
export interface PersonalHealthData {
  id: number
  userId?: number
  recordDate: string
  // 基础信息
  height?: number
  weight?: number
  bmi?: number
  waistCircumference?: number
  hipCircumference?: number
  // 血压血糖
  systolicPressure?: number
  diastolicPressure?: number
  heartRate?: number
  bloodSugar?: number
  bloodSugarType?: string
  // 生活习惯
  smoking?: number
  smokingYears?: number
  dailyCigarettes?: number
  drinking?: number
  drinkingFrequency?: string
  exerciseFrequency?: string
  exerciseDuration?: number
  sleepHours?: number
  sleepQuality?: string
  // 饮食习惯
  dietPreference?: string
  saltIntake?: string
  sugarIntake?: string
  // 心理健康
  stressLevel?: number
  mentalState?: string
  // 疾病史
  chronicDiseases?: string
  familyHistory?: string
  remark?: string
  dataSource?: string
  createTime?: string
  updateTime?: string
  deleted?: number
}

// 体检报告
export interface HealthCheckupReport {
  id: number
  userId?: number
  reportNo?: string
  checkupDate: string
  checkupInstitution?: string
  // 常规检查
  height?: number
  weight?: number
  bmi?: number
  systolicPressure?: number
  diastolicPressure?: number
  heartRate?: number
  // 血常规
  hemoglobin?: number
  whiteBloodCell?: number
  platelet?: number
  // 血脂
  totalCholesterol?: number
  triglyceride?: number
  hdlCholesterol?: number
  ldlCholesterol?: number
  // 血糖
  fastingBloodSugar?: number
  hba1c?: number
  // 肝肾功能
  alt?: number
  ast?: number
  creatinine?: number
  uricAcid?: number
  // 综合评估
  healthScore?: number
  riskLevel?: string
  abnormalItems?: string
  suggestions?: string
  reportFileUrl?: string
  remark?: string
  createTime?: string
  updateTime?: string
}

export const dataApi = {
  // ========== 国家寿命数据 ==========
  
  // 分页查询
  getCountryPage(params: { pageNum?: number; pageSize?: number; country?: string; region?: string; year?: number }) {
    return http.get<PageResult<CountryLifeExpectancy>>('/data/country/page', { params })
  },

  // 获取国家历史数据
  getCountryHistory(country: string) {
    return http.get<CountryLifeExpectancy[]>(`/data/country/history/${country}`)
  },

  // 获取所有区域
  getCountryRegions() {
    return http.get<string[]>('/data/country/regions')
  },

  // 获取所有年份
  getCountryYears() {
    return http.get<number[]>('/data/country/years')
  },

  // 国家对比
  compareCountries(countries: string[], year: number = 2015) {
    return http.post<CountryLifeExpectancy[]>(`/data/country/compare?year=${year}`, countries)
  },

  // 区域统计（全部国家数据）
  getRegionStats(year: number = 2015) {
    return http.get<any>('/data/country/region-stats', { params: { year } })
  },

  // ========== 个人健康数据 ==========
  
  // 分页查询
  getPersonalPage(params: { pageNum?: number; pageSize?: number }) {
    return http.get<PageResult<PersonalHealthData>>('/data/personal/page', { params })
  },

  // 获取最新数据
  getPersonalLatest() {
    return http.get<PersonalHealthData>('/data/personal/latest')
  },

  // 获取健康趋势
  getPersonalTrend(days: number = 30) {
    return http.get<PersonalHealthData[]>('/data/personal/trend', { params: { days } })
  },

  // 保存健康数据
  savePersonalData(data: Partial<PersonalHealthData>) {
    return http.post<boolean>('/data/personal/save', data)
  },

  // 更新健康数据
  updatePersonalData(data: Partial<PersonalHealthData>) {
    return http.put<boolean>('/data/personal/update', data)
  },

  // 删除健康数据
  deletePersonalData(id: number) {
    return http.delete<boolean>(`/data/personal/${id}`)
  },

  // ========== 体检报告 ==========
  
  // 分页查询
  getCheckupPage(params: { pageNum?: number; pageSize?: number }) {
    return http.get<PageResult<HealthCheckupReport>>('/data/checkup/page', { params })
  },

  // 获取最新报告
  getCheckupLatest() {
    return http.get<HealthCheckupReport>('/data/checkup/latest')
  },

  // 获取报告列表
  getCheckupList() {
    return http.get<HealthCheckupReport[]>('/data/checkup/list')
  },

  // 保存报告
  saveCheckupReport(data: Partial<HealthCheckupReport>) {
    return http.post<boolean>('/data/checkup/save', data)
  },

  // 更新报告
  updateCheckupReport(data: Partial<HealthCheckupReport>) {
    return http.put<boolean>('/data/checkup/update', data)
  },

  // 删除报告
  deleteCheckupReport(id: number) {
    return http.delete<boolean>(`/data/checkup/${id}`)
  },

  // 获取报告详情
  getCheckupById(id: number) {
    return http.get<HealthCheckupReport>(`/data/checkup/${id}`)
  },

  // 上传图片并AI解析体检报告（调用Python服务）
  parseCheckupReport(file: File) {
    const form = new FormData()
    form.append('file', file)
    return http.post<HealthCheckupReport>('/pre/v1/checkup/parse', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 60000,
      skipErrorHandler: true
    })
  },

  // ========== 仪表盘数据 ==========

  // 获取仪表盘概览
  getDashboardOverview() {
    return http.get<DashboardOverview>('/data/dashboard/overview')
  },

  // 获取健康趋势数据
  getHealthTrend(days: number = 365) {
    return http.get<HealthTrendItem[]>('/data/dashboard/trend', { params: { days } })
  },

  // 获取风险因子分析
  getRiskFactors() {
    return http.get<RiskFactor[]>('/data/dashboard/risk-factors')
  },

  // 获取寿命影响因素
  getLifeFactors() {
    return http.get<LifeFactor[]>('/data/dashboard/life-factors')
  },

  // 获取健康建议
  getSuggestions() {
    return http.get<HealthSuggestion[]>('/data/dashboard/suggestions')
  }
}
