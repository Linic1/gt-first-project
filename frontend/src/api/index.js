// API 门面：演示模式走本地 demo service，真实模式走 /api（统一契约）。
// 模式存 localStorage 'les_mode'，默认 demo，保证后端未启动也能完整演示。
import request from './request'
import { demoApi } from '../demo/service'

export const getMode = () => localStorage.getItem('les_mode') || 'demo'
export const setMode = m => localStorage.setItem('les_mode', m)
export const isDemo = () => getMode() === 'demo'

const real = {
  login: data => request.post('/auth/login', data, { silent: true }),
  me: () => request.get('/auth/me'),
  logout: () => request.post('/auth/logout'),
  changePassword: data => request.put('/auth/password', data),
  updateProfile: data => request.put('/auth/profile', data),
  dashboardStats: () => request.get('/dashboard/stats'),
  dashboardCharts: () => request.get('/dashboard/charts'),
  statsOverview: () => request.get('/stats/overview'),
  equipmentPage: params => request.get('/equipment', { params }),
  equipmentDetail: id => request.get(`/equipment/${id}`),
  equipmentCreate: data => request.post('/equipment', data),
  equipmentUpdate: (id, data) => request.put(`/equipment/${id}`, data),
  equipmentDelete: id => request.delete(`/equipment/${id}`),
  laboratories: params => request.get('/laboratories', { params }),
  laboratoryCreate: data => request.post('/laboratories', data),
  laboratoryUpdate: (id, data) => request.put(`/laboratories/${id}`, data),
  laboratoryDelete: id => request.delete(`/laboratories/${id}`),
  users: params => request.get('/users', { params }),
  roles: () => request.get('/roles'),
  userCreate: data => request.post('/users', data),
  userUpdate: (id, data) => request.put(`/users/${id}`, data),
  userDelete: id => request.delete(`/users/${id}`),
  userResetPassword: id => request.put(`/users/${id}/reset-password`),
  borrowApply: data => request.post('/borrow/apply', data),
  borrowMy: params => request.get('/borrow/my', { params }),
  borrowPage: params => request.get('/borrow/page', { params }),
  borrowAction: (id, action, data) => request.put(`/borrow/${id}/${action}`, data || {}),
  repairCreate: data => request.post('/repair', data),
  repairPage: params => request.get('/repair/page', { params }),
  repairAction: (id, action, data) => request.put(`/repair/${id}/${action}`, data || {}),
  consumables: params => request.get('/consumables', { params }),
  consumableCreate: data => request.post('/consumables', data),
  consumableUpdate: (id, data) => request.put(`/consumables/${id}`, data),
  consumableDelete: id => request.delete(`/consumables/${id}`),
  consumableFlow: (id, type, data) => request.post(`/consumables/${id}/${type}`, data),
  consumableFlows: params => request.get('/consumables/flows', { params }),
  consumableWarnings: () => request.get('/consumables/warnings'),
  announcements: params => request.get('/announcements', { params }),
  announcementCreate: data => request.post('/announcements', data),
  announcementUpdate: (id, data) => request.put(`/announcements/${id}`, data),
  announcementDelete: id => request.delete(`/announcements/${id}`),
  logsPage: params => request.get('/logs/page', { params }),
  settings: () => request.get('/settings'),
  settingsUpdate: data => request.put('/settings', data),
  // 真实模式无通知接口契约：返回空，避免冒充
  notifications: async () => [],
  notificationRead: async () => true,
  notificationsReadAll: async () => true,
  exportEquipmentBlob: () => request.get('/stats/export/equipment', { responseType: 'blob' }),
  exportBorrowBlob: () => request.get('/stats/export/borrow', { responseType: 'blob' })
}

export const api = new Proxy({}, {
  get(_, key) {
    return (...args) => (isDemo() ? demoApi[key](...args) : real[key](...args))
  }
})
export { real as realApi }
