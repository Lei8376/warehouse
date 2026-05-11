import request from './request'

export interface FreightTrialPayload {
  countryCode: string
  province?: string
  city?: string
  postCode?: string
  weightKg: number
  lengthCm?: number
  widthCm?: number
  heightCm?: number
  hasBattery?: boolean
  hasMagnet?: boolean
  hasLiquid?: boolean
  hasPowder?: boolean
  productCode?: string
}

export const freightApi = {
  trial: (data: any) => request.post('/common/freight/trial', data),
}
