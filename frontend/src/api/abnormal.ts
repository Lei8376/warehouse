import request from './request'

export const abnormalApi = {
  // User
  myList: (params?: object) => request.get('/user/abnormal/my', { params }),
  myDetail: (id: number) => request.get(`/user/abnormal/${id}`),

  // Admin
  create: (data: object) => request.post('/admin/abnormal/create', data),
  resolve: (data: object) => request.post('/admin/abnormal/resolve', data),
  list: (params?: object) => request.get('/admin/abnormal/list', { params }),
  detail: (id: number) => request.get(`/admin/abnormal/${id}`),
}
