import request from './request'

export const dictApi = {
  getByType: (dictType: string) => request.get(`/common/dict/${dictType}`),
  types: () => request.get('/admin/dict/types'),
  list: (params?: object) => request.get('/admin/dict/list', { params }),
  create: (data: object) => request.post('/admin/dict', data),
  update: (id: number, data: object) => request.put(`/admin/dict/${id}`, data),
  delete: (id: number) => request.delete(`/admin/dict/${id}`),
}
