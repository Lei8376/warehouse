export interface DraftParcel {
  id: number
  trackingNo: string
  warehouseCode?: string
}

export const MAX_PACK_PARCELS = 100

function key(userId: number) {
  return `user_pack_apply_parcels:${userId}`
}

export function readPackDraft(userId: number): DraftParcel[] {
  try {
    const raw: unknown = JSON.parse(sessionStorage.getItem(key(userId)) || '[]')
    if (!Array.isArray(raw)) return []
    return raw.filter((parcel): parcel is DraftParcel => Number.isSafeInteger(parcel?.id)
      && parcel.id > 0 && typeof parcel.trackingNo === 'string').slice(0, MAX_PACK_PARCELS)
  } catch {
    return []
  }
}

export function writePackDraft(userId: number, parcels: DraftParcel[]) {
  if (!parcels.length) {
    sessionStorage.removeItem(key(userId))
    return
  }
  sessionStorage.setItem(key(userId), JSON.stringify(parcels))
}
