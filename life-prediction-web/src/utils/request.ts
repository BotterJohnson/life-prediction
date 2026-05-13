import axios from 'axios'
import type { AxiosInstance, AxiosRequestConfig, AxiosResponse } from 'axios'
import { useUserStore } from '@/stores/user'
import router from '@/router'
import { markMessageShown, showError } from '@/utils/message'

export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
  timestamp: number
}

export interface RequestConfig extends AxiosRequestConfig {
  skipErrorHandler?: boolean
}

const request: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json'
  }
})

request.interceptors.request.use(
  (config) => {
    const userStore = useUserStore()
    config.headers = config.headers ?? {}
    if (userStore.token) {
      config.headers['satoken'] = `Botter ${userStore.token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

request.interceptors.response.use(
  ((response: AxiosResponse<ApiResponse>) => {
    if (response.config.responseType === 'blob' || response.config.responseType === 'arraybuffer') {
      return response
    }

    const res = response.data

    if (res.code !== 200) {
      let message = res.message || '\u8bf7\u6c42\u5931\u8d25'
      const skipErrorHandler = Boolean((response.config as RequestConfig).skipErrorHandler)

      if (res.code === 401) {
        const userStore = useUserStore()
        userStore.logout()
        router.push({ name: 'Login' })
        message = res.message || '\u767b\u5f55\u72b6\u6001\u5df2\u5931\u6548\uff0c\u8bf7\u91cd\u65b0\u767b\u5f55'
      } else if (res.code === 403) {
        message = res.message || '\u6ca1\u6709\u6743\u9650'
      }

      const error = new Error(message) as Error & { code?: number }
      error.code = res.code
      if (!skipErrorHandler) {
        showError(message)
        markMessageShown(error)
      }
      return Promise.reject(error)
    }

    return res
  }) as any,
  (error) => {
    const status = error.response?.status
    let message = error.response?.data?.message || error.message || '\u8bf7\u6c42\u5931\u8d25\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5'

    if (status === 401) {
      const userStore = useUserStore()
      userStore.logout()
      router.push({ name: 'Login' })
      message = error.response?.data?.message || '\u767b\u5f55\u72b6\u6001\u5df2\u5931\u6548\uff0c\u8bf7\u91cd\u65b0\u767b\u5f55'
    } else if (status === 403) {
      message = error.response?.data?.message || '\u6ca1\u6709\u6743\u9650'
    } else if (!status) {
      message = '\u7f51\u7edc\u5f02\u5e38\uff0c\u8bf7\u68c0\u67e5\u670d\u52a1\u540e\u91cd\u8bd5'
    }

    showError(message)
    markMessageShown(error)
    return Promise.reject(error)
  }
)

export const http = {
  get<T = any>(url: string, config?: RequestConfig): Promise<ApiResponse<T>> {
    return request.get<any, ApiResponse<T>>(url, config)
  },

  post<T = any>(url: string, data?: any, config?: RequestConfig): Promise<ApiResponse<T>> {
    return request.post<any, ApiResponse<T>>(url, data, config)
  },

  put<T = any>(url: string, data?: any, config?: RequestConfig): Promise<ApiResponse<T>> {
    return request.put<any, ApiResponse<T>>(url, data, config)
  },

  delete<T = any>(url: string, config?: RequestConfig): Promise<ApiResponse<T>> {
    return request.delete<any, ApiResponse<T>>(url, config)
  }
}

export default request
