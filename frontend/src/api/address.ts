import request from './request'

export interface AddressPayload {
  receiverName: string
  receiverPhone: string
  receiverNation: string
  receiverProvince: string
  receiverCity: string
  receiverDistrict?: string
  receiverAddress: string
  receiverPostCode?: string
  receiverPassport?: string
  isDefault?: number | boolean
}

export function normalizeAddress(addr: any) {
  return {
    id: addr?.id,
    receiverName: addr?.receiverName ?? addr?.name ?? '',
    receiverPhone: addr?.receiverPhone || addr?.mobile || addr?.phone || '',
    receiverNation: addr?.receiverNation ?? addr?.nation ?? '',
    receiverProvince: addr?.receiverProvince ?? addr?.province ?? '',
    receiverCity: addr?.receiverCity ?? addr?.city ?? '',
    receiverDistrict: addr?.receiverDistrict ?? addr?.county ?? '',
    receiverAddress: addr?.receiverAddress ?? addr?.address ?? '',
    receiverPostCode: addr?.receiverPostCode ?? addr?.postCode ?? '',
    receiverPassport: addr?.receiverPassport ?? addr?.taxId ?? '',
    isDefault: Number(addr?.isDefault || 0),
  }
}

export function recipientPhone(value: string) {
  const text = value.trim()
  if (!/^[+0-9 ().-]+$/.test(text)) return ''
  const normalized = text.replace(/[ ().-]/g, '')
  return /^\+?[0-9]{5,15}$/.test(normalized) ? normalized : ''
}

export function validateAddress(data: AddressPayload) {
  if (!data.receiverName.trim() || data.receiverName.trim().length > 100) return '请填写收件人姓名（最多 100 字）'
  if (!recipientPhone(data.receiverPhone)) return '请填写有效的收件电话，支持区号和国际前缀 +'
  if (!/^[A-Z]{2}$/i.test(data.receiverNation.trim())) return '请选择收件国家或地区'
  if (!data.receiverCity.trim()) return '请填写收件城市'
  if (!data.receiverAddress.trim() || data.receiverAddress.trim().length > 200) return '请填写详细地址（最多 200 字）'
  if ((data.receiverPostCode?.trim().length ?? 0) > 20) return '邮编最多 20 个字符'
  return ''
}

export const addressApi = {
  list: () =>
    request.get('/user/address/list').then((res: any) => ({
      ...res,
      data: Array.isArray(res?.data) ? res.data.map(normalizeAddress) : [],
    })),
  create: (data: AddressPayload) => request.post('/user/address/add', data),
  update: (id: number, data: AddressPayload) => request.put(`/user/address/${id}`, data),
  delete: (id: number) => request.delete(`/user/address/${id}`),
  setDefault: (id: number) => request.post(`/user/address/${id}/default`),
}
