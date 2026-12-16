import request from './request'

export const notificationsApi = {
  inbox: (before?: number) => request.get('/user/notifications', { params: { before } }),
  unread: () => request.get('/user/notifications/unread'),
  markRead: (id: number) => request.post(`/user/notifications/${id}/read`),
  binding: () => request.get('/user/notifications/wechat'),
  beginBinding: () => request.post('/user/notifications/wechat/start'),
  finishBinding: (code: string, state: string) => request.post('/user/notifications/wechat/bind', { code, state }),
}
