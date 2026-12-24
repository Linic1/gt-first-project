import { defineStore } from 'pinia'
import { api, getMode, setMode } from '../api'
import { resetDemo } from '../demo/service'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('les_token') || '',
    user: JSON.parse(localStorage.getItem('les_user') || 'null'),
    mode: getMode()
  }),
  getters: {
    isLoggedIn: s => !!s.token && !!s.user,
    roleCode: s => s.user?.roleCode || '',
    isAdmin: s => s.user?.roleCode === 'SYSTEM_ADMIN',
    isLabAdmin: s => s.user?.roleCode === 'LAB_ADMIN',
    isBorrower: s => s.user?.roleCode === 'BORROWER',
    canManage: s => ['SYSTEM_ADMIN', 'LAB_ADMIN'].includes(s.user?.roleCode),
    isDemo: s => s.mode === 'demo'
  },
  actions: {
    setMode(m) { this.mode = m; setMode(m) },
    async login(username, password) {
      const data = await api.login({ username, password })
      this.token = data.token
      this.user = data.user
      localStorage.setItem('les_token', data.token)
      localStorage.setItem('les_user', JSON.stringify(data.user))
      return data.user
    },
    async logout() {
      try { await api.logout() } catch { /* 忽略 */ }
      this.token = ''; this.user = null
      localStorage.removeItem('les_token')
      localStorage.removeItem('les_user')
    },
    updateUser(user) {
      this.user = { ...this.user, ...user }
      localStorage.setItem('les_user', JSON.stringify(this.user))
    },
    resetDemoData() { resetDemo() }
  }
})
