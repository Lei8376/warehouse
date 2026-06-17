import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi, type LoginParams, type LoginResult } from '@/api/auth'
import router from '@/router'

export const useAuthStore = defineStore('auth', () => {
  const userInfo = ref<LoginResult | null>(
    JSON.parse(localStorage.getItem('user_info') || 'null'),
  )

  const isLoggedIn = computed(() => !!userInfo.value)
  const role = computed(() => userInfo.value?.role || '')
  const isAdmin = computed(() => role.value === 'ADMIN')
  const isAgent = computed(() => role.value === 'AGENT')
  const isUser = computed(() => role.value === 'USER')

  async function login(params: LoginParams) {
    clearAuth()
    const res = await authApi.login(params)
    const data = (res as any).data
    userInfo.value = data
    localStorage.setItem('access_token', data.accessToken)
    localStorage.setItem('refresh_token', data.refreshToken)
    localStorage.setItem('user_info', JSON.stringify(data))

    // 根据角色跳转不同后台
    if (data.role === 'ADMIN') {
      router.push('/admin/package-inbound')
    } else if (data.role === 'AGENT') {
      router.push('/agent/dashboard')
    } else {
      router.push('/user/home')
    }
  }

  async function logout() {
    try {
      await authApi.logout()
    } finally {
      clearAuth()
      router.push('/login')
    }
  }

  function clearAuth() {
    userInfo.value = null
    localStorage.removeItem('access_token')
    localStorage.removeItem('refresh_token')
    localStorage.removeItem('user_info')
  }

  return { userInfo, isLoggedIn, role, isAdmin, isAgent, isUser, login, logout, clearAuth }
})
