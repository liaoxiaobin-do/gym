import { defineStore } from 'pinia'
import { authApi } from '@/api/gym'
import { refreshAuthSession, setAccessToken } from '@/api/http'
import type { TokenResponse, UserInfo } from '@/types'

interface AuthState {
  user: UserInfo | null
  initialized: boolean
  bootstrapping: boolean
}

export const useAuthStore = defineStore('auth', {
  state: (): AuthState => ({
    user: null,
    initialized: false,
    bootstrapping: false,
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.user),
    roles: (state) => state.user?.roles ?? [],
    permissions: (state) => state.user?.permissions ?? [],
  },
  actions: {
    applySession(session: TokenResponse) {
      setAccessToken(session.accessToken)
      this.user = session.user
    },
    async login(payload: { username: string; password: string }) {
      const session = await authApi.login(payload)
      this.applySession(session)
      this.initialized = true
    },
    async bootstrap() {
      if (this.initialized || this.bootstrapping) return
      this.bootstrapping = true
      try {
        const session = await refreshAuthSession()
        if (session) this.user = session.user
      } finally {
        this.initialized = true
        this.bootstrapping = false
      }
    },
    async logout() {
      try {
        await authApi.logout()
      } finally {
        this.reset()
      }
    },
    reset() {
      setAccessToken(null)
      this.user = null
      this.initialized = true
    },
    hasRole(role: string) {
      return this.roles.includes(role)
    },
    hasPermission(required?: string | string[]) {
      if (!required) return true
      const list = Array.isArray(required) ? required : [required]
      return list.some((permission) => this.permissions.includes(permission))
    },
    homePath() {
      if (this.hasRole('ADMIN')) return '/admin/dashboard'
      if (this.hasRole('COACH')) return '/coach/schedules'
      if (this.hasRole('MEMBER')) return '/member/home'
      return '/forbidden'
    },
  },
})
