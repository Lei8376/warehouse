import request from './request'

export const userManageApi = {
  create: (data: object) => request.post('/admin/user/create', data),
  createUser: (data: object) => request.post('/admin/user/create', data),
  list: (params?: object) => request.get('/admin/user/list', { params }),
  listUsers: (params?: object) => request.get('/admin/user/list', { params }),
  updateRole: (id: number, role: string) => request.put(`/admin/user/${id}/role`, null, { params: { role } }),
  updateStatus: (id: number, status: number) => request.put(`/admin/user/${id}/status`, null, { params: { status } }),
  resetPassword: (id: number, _newPassword?: string) => request.put(`/admin/user/${id}/reset-password`, { newPassword: 'Admin@123' }),
  deleteCheck: (id: number) => request.get(`/admin/user/${id}/delete-check`),
  delete: (id: number, force?: boolean) => request.delete(`/admin/user/${id}`, { params: { force: !!force } }),
  deleteUser: (id: number, force?: boolean) => request.delete(`/admin/user/${id}`, { params: { force: !!force } }),
}
