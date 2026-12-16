import request from './request'

export interface DictItem {
  id: number
  dictType: string
  dictCode: string
  dictName: string
  dictNameEn?: string
  sortOrder: number
  isSystem: number
}

export const dictApi = {
  getByType: (dictType: string) => request.get<unknown, { data: DictItem[] }>(`/common/dict/${dictType}`),
  types: () => request.get('/admin/dict/types'),
  list: (params?: object) => request.get<unknown, { data: DictItem[] }>('/admin/dict/list', { params }),
  create: (data: object) => request.post('/admin/dict', data),
  update: (id: number, data: object) => request.put(`/admin/dict/${id}`, data),
  delete: (id: number) => request.delete(`/admin/dict/${id}`),
}
