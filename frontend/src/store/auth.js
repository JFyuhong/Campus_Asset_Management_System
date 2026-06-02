import { defineStore } from 'pinia'
import { login, logout, me } from '../api/modules'

const savedToken = localStorage.getItem('campus_asset_token')
const savedUser = localStorage.getItem('campus_asset_user')

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: savedToken || '',
    user: savedUser ? JSON.parse(savedUser) : null
  }),
  actions: {
    async login(payload) {
      const data = await login(payload)
      this.token = data.token
      this.user = data.user
      localStorage.setItem('campus_asset_token', data.token)
      localStorage.setItem('campus_asset_user', JSON.stringify(data.user))
    },
    async loadMe() {
      if (!this.token) return
      this.user = await me()
      localStorage.setItem('campus_asset_user', JSON.stringify(this.user))
    },
    async logout() {
      if (this.token) {
        await logout().catch(() => {})
      }
      this.token = ''
      this.user = null
      localStorage.removeItem('campus_asset_token')
      localStorage.removeItem('campus_asset_user')
    }
  }
})
