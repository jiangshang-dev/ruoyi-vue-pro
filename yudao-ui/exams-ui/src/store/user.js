import { defineStore } from 'pinia'
import { TOKEN_KEY, USER_KEY } from '@/utils/request'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch {
    return null
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    userInfo: readUser()
  }),
  getters: {
    isLogin: (state) => !!state.token,
    nickname: (state) => state.userInfo?.nickname || state.userInfo?.email || '刷题同学',
    avatar: (state) => state.userInfo?.avatar || ''
  },
  actions: {
    setLogin({ accessToken, user }) {
      this.token = accessToken
      localStorage.setItem(TOKEN_KEY, accessToken)
      if (user) {
        this.setUser(user)
      }
    },
    setUser(user) {
      this.userInfo = user
      localStorage.setItem(USER_KEY, JSON.stringify(user || null))
    },
    logout() {
      this.token = ''
      this.userInfo = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
    }
  }
})
