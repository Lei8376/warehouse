import request from './request'
import type { LoginResult } from './auth'

export interface AccountProfile {
  username: string
  role: string
  realName?: string
  email?: string
  phone?: string
  phoneVerified: boolean
  smsAvailable: boolean
}

export const accountApi = {
  access: () => request.get<unknown, { data: LoginResult }>('/account/access'),
  profile: () => request.get<unknown, { data: AccountProfile }>('/account/profile'),
  saveProfile: (input: { realName: string; email: string }) =>
    request.put<unknown, { data: AccountProfile }>('/account/profile', input),
  changePassword: (input: { currentPassword: string; newPassword: string }) =>
    request.put('/account/password', input),
  sendPhoneCode: (input: { currentPassword: string; phone: string }) =>
    request.post('/account/phone/code', input),
  changePhone: (input: { currentPassword: string; phone: string; code: string }) =>
    request.put<unknown, { data: AccountProfile }>('/account/phone', input),
}
