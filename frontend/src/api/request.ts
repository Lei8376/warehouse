import axios, { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/store/auth'
import router from '@/router'

const BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'
const request = axios.create({
  baseURL: BASE_URL,
  withCredentials: true,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
})

type SessionRequest = InternalAxiosRequestConfig & { csrfRetried?: boolean }
let csrf: Promise<string> | undefined

request.interceptors.request.use(
  async (config) => {
    if (!['get', 'head', 'options'].includes(config.method ?? 'get')) {
      csrf ??= request.get<unknown, { data: string }>('/auth/csrf').then(result => result.data).catch(error => {
        csrf = undefined
        throw error
      })
      config.headers.set('X-XSRF-TOKEN', await csrf)
    }
    return config
  },
  (error) => Promise.reject(error),
)

// 响应拦截器：统一处理错误
request.interceptors.response.use(
  (response: AxiosResponse) => {
    const data = response.data
    if (data.code === 200) {
      const { method, url } = response.config
      if (method && ['post', 'put', 'patch', 'delete'].includes(method)
        && url && /^\/admin\/(?:ops\/(?:orders|packages|stock|parcel-cancellations|config\/package-sign)|wms)(?:\/|$)/.test(url)) {
        window.dispatchEvent(new Event('warehouse-counts'))
      }
      return data
    }
    // 业务层错误
    ElMessage.error(data.message || '请求失败')
    return Promise.reject(new Error(data.message))
  },
  (error: AxiosError<{ code?: number; message?: string }>) => {
    const status = error.response?.status
    const config = error.config as SessionRequest | undefined
    if (status === 403 && error.response?.data?.code === 40301 && config && !config.csrfRetried) {
      config.csrfRetried = true
      csrf = undefined
      return request(config)
    }
    if (status === 401) {
      if (config?.url !== '/account/access') {
        ElMessage.error('登录已过期，请重新登录')
        useAuthStore().clearAuth()
        router.replace('/login')
      }
    } else if (status === 403) {
      ElMessage.error('无权限访问')
    } else {
      ElMessage.error(error.response?.data?.message || (error.response ? '请求失败，请稍后重试' : '网络连接失败，请检查连接后重试'))
    }
    return Promise.reject(error)
  },
)

export default request
