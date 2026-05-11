import request from './request'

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
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
  userId: number
  username: string
  realName: string
  role: string
}

export const authApi = {
  login: (params: LoginParams) =>
    request.post<any, { data: LoginResult }>('/auth/login', params),

  register: (params: RegisterParams) =>
    request.post('/auth/register', params),

  logout: () =>
    request.post('/auth/logout'),

  refreshToken: (refreshToken: string) =>
    request.post<any, { data: LoginResult }>('/auth/refresh', null, {
      headers: { 'Refresh-Token': refreshToken },
    }),
}
