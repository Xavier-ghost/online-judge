import { defineStore } from 'pinia'
import { get, post } from '../api/http'
import type { AuthResponse, UserView } from '../api/types'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('oj_token') || '',
    user: null as UserView | null
  }),
  getters: {
    loggedIn: (state) => Boolean(state.token && state.user),
    isAdmin: (state) => state.user?.role === 'ADMIN'
  },
  actions: {
    async login(username: string, password: string) {
      const data = await post<AuthResponse>('/auth/login', { username, password })
      this.token = data.token
      this.user = data.user
      localStorage.setItem('oj_token', data.token)
    },
    async register(username: string, password: string, realName: string) {
      const data = await post<AuthResponse>('/auth/register', { username, password, realName })
      this.token = data.token
      this.user = data.user
      localStorage.setItem('oj_token', data.token)
    },
    async loadMe() {
      if (!this.token) return
      try {
        this.user = await get<UserView>('/auth/me')
      } catch {
        this.logout()
      }
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('oj_token')
    }
  }
})

