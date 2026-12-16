import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi, type LoginParams, type LoginResult } from '@/api/auth'
import { accountApi } from '@/api/account'
import router from '@/router'
import { adminHome } from '@/companyAccess'

export const useAuthStore = defineStore('auth', () => {
  const userInfo = ref<LoginResult | null>(null)
  for (const key of ['access_token', 'refresh_token', 'user_info']) localStorage.removeItem(key)

  const isLoggedIn = computed(() => !!userInfo.value)
  const role = computed(() => userInfo.value?.role || '')
  const isAdmin = computed(() => role.value === 'ADMIN')
  const isAgent = computed(() => role.value === 'AGENT')
  const isUser = computed(() => role.value === 'USER')

  async function login(params: LoginParams) {
    const { data } = await authApi.login(params)
    userInfo.value = data

    // 根据角色跳转不同后台
    if (data.role === 'ADMIN' || data.role === 'COMPANY_STAFF') {
      router.push(adminHome(data.modules))
    } else if (data.role === 'AGENT') {
      router.push('/agent/dashboard')
    } else {
      router.push('/user/home')
    }
  }

  async function logout() {
    try {
      await authApi.logout()
    } catch {
      return
    }
    clearAuth()
    router.replace('/login')
  }

  async function verifySession() {
    const { data } = await accountApi.access()
    userInfo.value = data
    return data
  }

  function updateName(realName: string) {
    if (!userInfo.value) return
    userInfo.value = { ...userInfo.value, realName }
  }

  function clearAuth() {
    userInfo.value = null
  }

  return { userInfo, isLoggedIn, role, isAdmin, isAgent, isUser, login, logout, updateName, verifySession, clearAuth }
})
