import axios, { type AxiosInstance } from 'axios'
import router from '@/router'
import { useToast } from '@/composables/useToast'
import type { ApiResult } from '@/types/api'

const toast = useToast()

const request: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: 30000,
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('saas_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const body = response.data as ApiResult<unknown>
    if (body && typeof body === 'object' && 'code' in body && body.code !== 200) {
      toast.error(body.message || '请求失败')
      if (body.code === 401) {
        localStorage.removeItem('saas_token')
        void router.push('/login')
      }
      const failure = new Error(body.message || '请求失败') as Error & { code?: number }
      failure.code = body.code
      return Promise.reject(failure)
    }
    return response
  },
  (error) => {
    const status = error.response?.status
    const body = error.response?.data as { code?: number; message?: string } | undefined
    const failure = new Error(body?.message || error.message || '网络异常') as Error & { code?: number }
    failure.code = body?.code ?? status
    if (status === 401) {
      localStorage.removeItem('saas_token')
      void router.push('/login')
    }
    toast.error(failure.message)
    return Promise.reject(failure)
  },
)

export default request
