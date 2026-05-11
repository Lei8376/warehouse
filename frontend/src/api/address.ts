import request from './request'

export interface AddressPayload {
  receiverName: string
  receiverPhone: string
  receiverNation: string
  receiverProvince: string
  receiverCity: string
  receiverAddress: string
  receiverPostCode?: string
  receiverPassport?: string
  isDefault?: number | boolean
}

export function normalizeAddress(addr: any) {
  return {
    id: addr?.id,
    receiverName: addr?.receiverName ?? addr?.name ?? '',
    receiverPhone: addr?.receiverPhone ?? addr?.mobile ?? addr?.phone ?? '',
    receiverNation: addr?.receiverNation ?? addr?.nation ?? '',
    receiverProvince: addr?.receiverProvince ?? addr?.province ?? '',
    receiverCity: addr?.receiverCity ?? addr?.city ?? '',
    receiverAddress: addr?.receiverAddress ?? addr?.address ?? '',
    receiverPostCode: addr?.receiverPostCode ?? addr?.postCode ?? '',
    receiverPassport: addr?.receiverPassport ?? addr?.taxId ?? '',
    isDefault: Number(addr?.isDefault || 0),
  }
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
