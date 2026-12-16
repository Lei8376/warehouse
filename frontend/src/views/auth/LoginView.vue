<template>
  <div class="min-h-screen bg-background text-on-background flex flex-col items-center justify-center p-6 relative overflow-hidden">
    <!-- Background decoration -->
    <div class="absolute inset-0 bg-dot-pattern opacity-60 z-0 pointer-events-none"></div>
    <div class="absolute top-[-10%] right-[-5%] w-[40%] h-[40%] bg-primary/5 rounded-full blur-3xl z-0 pointer-events-none"></div>
    <div class="absolute bottom-[-5%] left-[-5%] w-[30%] h-[30%] bg-secondary/5 rounded-full blur-3xl z-0 pointer-events-none"></div>

    <main class="w-full max-w-6xl flex flex-col md:flex-row items-center gap-12 md:gap-24 z-10">
      <!-- Branding Section -->
      <section class="flex-1 space-y-8 text-center md:text-left">
        <div class="space-y-4">
          <div class="flex items-center justify-center md:justify-start gap-3">
            <div class="w-12 h-12 bg-primary rounded-xl flex items-center justify-center shadow-lg shadow-primary/20">
              <span class="material-symbols-outlined text-white text-3xl icon-filled">package_2</span>
            </div>
            <h1 class="text-4xl font-extrabold tracking-tighter text-primary">集运管家</h1>
          </div>
          <h2 class="text-5xl md:text-6xl font-bold text-on-surface leading-tight">
            您的数字集运管家<br/>
            <span class="text-primary/70">连接全球，简单高效</span>
          </h2>
        </div>
        <p class="text-lg text-on-surface-variant max-w-md mx-auto md:mx-0 font-medium leading-relaxed">
          专为留学生打造的极致物流体验。从入库到签收，每一环节都尽在掌握。
        </p>
        <div class="hidden md:grid grid-cols-2 gap-4 max-w-sm">
          <div class="p-4 rounded-xl bg-surface-container-low">
            <span class="material-symbols-outlined text-primary mb-2 block">speed</span>
            <p class="text-sm font-bold text-on-surface">极速清关</p>
            <p class="text-xs text-on-surface-variant mt-1">5-7 个工作日送达</p>
          </div>
          <div class="p-4 rounded-xl bg-surface-container-low">
            <span class="material-symbols-outlined text-primary mb-2 block">verified_user</span>
            <p class="text-sm font-bold text-on-surface">安全保障</p>
            <p class="text-xs text-on-surface-variant mt-1">全程实名追踪</p>
          </div>
          <div class="p-4 rounded-xl bg-surface-container-low">
            <span class="material-symbols-outlined text-primary mb-2 block">calculate</span>
            <p class="text-sm font-bold text-on-surface">透明计价</p>
            <p class="text-xs text-on-surface-variant mt-1">无隐藏费用</p>
          </div>
          <div class="p-4 rounded-xl bg-surface-container-low">
            <span class="material-symbols-outlined text-primary mb-2 block">support_agent</span>
            <p class="text-sm font-bold text-on-surface">专属客服</p>
            <p class="text-xs text-on-surface-variant mt-1">7×24 小时在线</p>
          </div>
        </div>
      </section>

      <!-- Login Card -->
      <section class="w-full max-w-md">
        <div class="bg-surface-container-lowest p-8 md:p-10 rounded-[2rem] shadow-ambient border border-outline-variant/10">
          <div class="mb-8">
            <h3 class="text-2xl font-bold text-on-surface">欢迎回来</h3>
            <p class="text-on-surface-variant mt-1.5 text-sm">请登录您的账户以管理包裹</p>
          </div>

          <form @submit.prevent="handleLogin" class="space-y-5">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant ml-1">用户名</label>
              <div class="relative group">
                <span class="material-symbols-outlined absolute left-4 top-1/2 -translate-y-1/2 text-outline group-focus-within:text-primary transition-colors text-xl">person</span>
                <input v-model="form.username" type="text" autocomplete="username" maxlength="50" placeholder="请输入您的账号"
                  class="w-full pl-12 pr-4 py-3.5 bg-surface-container-high border-none rounded-xl text-sm
                         focus:ring-2 focus:ring-primary/20 focus:bg-surface-container-lowest
                         transition-all placeholder:text-outline outline-none" />
              </div>
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant ml-1">密码</label>
              <div class="relative group">
                <span class="material-symbols-outlined absolute left-4 top-1/2 -translate-y-1/2 text-outline group-focus-within:text-primary transition-colors text-xl">lock</span>
                <input v-model="form.password" :type="showPwd ? 'text' : 'password'" autocomplete="current-password" maxlength="72" placeholder="请输入密码"
                  class="w-full pl-12 pr-12 py-3.5 bg-surface-container-high border-none rounded-xl text-sm
                         focus:ring-2 focus:ring-primary/20 focus:bg-surface-container-lowest
                         transition-all placeholder:text-outline outline-none" />
                <button type="button" @click="showPwd = !showPwd"
                  class="absolute right-4 top-1/2 -translate-y-1/2 text-outline hover:text-on-surface transition-colors">
                  <span class="material-symbols-outlined text-xl">{{ showPwd ? 'visibility' : 'visibility_off' }}</span>
                </button>
              </div>
            </div>

            <button type="submit" :disabled="loading"
              class="w-full py-3.5 bg-primary text-white font-bold rounded-xl
                     shadow-lg shadow-primary/25 hover:-translate-y-0.5
                     transition-all active:scale-95 disabled:opacity-60 disabled:translate-y-0 text-sm">
              {{ loading ? '登录中...' : '立即登录' }}
            </button>
          </form>

          <p class="mt-8 text-center text-sm text-on-surface-variant">
            还没有账号？
            <router-link to="/register" class="text-primary font-bold hover:underline ml-1">立即注册</router-link>
          </p>
        </div>
      </section>
    </main>

    <footer class="mt-12 text-outline text-xs z-10">© 2025 集运管家. 版权所有.</footer>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/store/auth'

const authStore = useAuthStore()
const loading = ref(false)
const showPwd = ref(false)
const form = ref({ username: '', password: '' })

async function handleLogin() {
  if (loading.value) return
  if (!form.value.username || !form.value.password) {
    ElMessage.warning('请填写用户名和密码')
    return
  }
  if (new TextEncoder().encode(form.value.password).length > 72) {
    ElMessage.warning('密码最多 72 字节，中文和表情占多个字节')
    return
  }
  loading.value = true
  try {
    // 跳转由 store 统一处理
    await authStore.login({ username: form.value.username, password: form.value.password })
  } catch {
    // 请求层已经显示失败原因。
  } finally {
    loading.value = false
  }
}
</script>
