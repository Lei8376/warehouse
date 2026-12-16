import request from './request'
import type { CompanyModule } from '@/companyAccess'

export interface LoginParams {
  username: string
  password: string
}

export interface RegisterParams {
  username: string
  password: string
  realName?: string
  phone?: string
  agentCode?: string
}

export interface LoginResult {
  userId: number
  username: string
  realName?: string
  role: string
  modules: CompanyModule[]
}

export const authApi = {
  login: (params: LoginParams) =>
    request.post<any, { data: LoginResult }>('/auth/login', params),

  register: (params: RegisterParams) =>
    request.post('/auth/register', params),

  logout: () =>
    request.post('/auth/logout'),
}
