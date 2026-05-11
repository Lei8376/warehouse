<template>
  <div class="min-h-screen bg-background flex items-center justify-center p-6 relative overflow-hidden">
    <div class="absolute inset-0 bg-dot-pattern opacity-50 z-0 pointer-events-none"></div>
    <div class="absolute top-0 left-1/2 -translate-x-1/2 w-[60%] h-48 bg-primary/5 blur-3xl z-0 pointer-events-none"></div>

    <div class="w-full max-w-lg z-10 space-y-6">
      <!-- Back link -->
      <router-link to="/login" class="flex items-center gap-1.5 text-sm text-on-surface-variant hover:text-primary transition-colors w-fit">
        <span class="material-symbols-outlined text-base">arrow_back</span>
        返回登录
      </router-link>

      <div class="bg-surface-container-lowest p-8 rounded-[2rem] shadow-ambient border border-outline-variant/10">
        <!-- Header -->
        <div class="mb-8 space-y-1">
          <h2 class="text-2xl font-bold text-on-surface">创建账户</h2>
          <p class="text-sm text-on-surface-variant">填写以下信息完成注册</p>
        </div>

        <form @submit.prevent="handleRegister" class="space-y-5">
          <div class="grid grid-cols-2 gap-4">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant ml-1">用户名 *</label>
              <input v-model="form.username" type="text" placeholder="字母/数字"
                class="w-full px-4 py-3 bg-surface-container-high border-none rounded-xl text-sm
                       focus:ring-2 focus:ring-primary/20 focus:bg-surface-container-lowest
                       transition-all placeholder:text-outline outline-none" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant ml-1">真实姓名</label>
              <input v-model="form.realName" type="text" placeholder="将用于清关"
                class="w-full px-4 py-3 bg-surface-container-high border-none rounded-xl text-sm
                       focus:ring-2 focus:ring-primary/20 focus:bg-surface-container-lowest
                       transition-all placeholder:text-outline outline-none" />
            </div>
          </div>

          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant ml-1">手机号</label>
            <input v-model="form.phone" type="tel" placeholder="用于接收入库通知"
              class="w-full px-4 py-3 bg-surface-container-high border-none rounded-xl text-sm
                     focus:ring-2 focus:ring-primary/20 focus:bg-surface-container-lowest
                     transition-all placeholder:text-outline outline-none" />
          </div>

          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant ml-1">密码 *</label>
            <div class="relative">
              <input v-model="form.password" :type="showPwd ? 'text' : 'password'" placeholder="至少 8 位，包含字母和数字"
                class="w-full px-4 py-3 pr-12 bg-surface-container-high border-none rounded-xl text-sm
                       focus:ring-2 focus:ring-primary/20 focus:bg-surface-container-lowest
                       transition-all placeholder:text-outline outline-none" />
              <button type="button" @click="showPwd = !showPwd"
                class="absolute right-4 top-1/2 -translate-y-1/2 text-outline hover:text-on-surface">
                <span class="material-symbols-outlined text-xl">{{ showPwd ? 'visibility' : 'visibility_off' }}</span>
              </button>
            </div>
          </div>

          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant ml-1">货代邀请码 (选填)</label>
            <input v-model="form.inviteCode" type="text" placeholder="货代提供的邀请码"
              class="w-full px-4 py-3 bg-surface-container-high border-none rounded-xl text-sm
                     focus:ring-2 focus:ring-primary/20 focus:bg-surface-container-lowest
                     transition-all placeholder:text-outline outline-none" />
          </div>

          <!-- Password Strength -->
          <div v-if="form.password" class="space-y-1.5">
            <div class="flex gap-1">
              <div v-for="n in 4" :key="n"
                :class="['h-1.5 flex-1 rounded-full transition-colors', n <= pwdStrength ? strengthColors[pwdStrength - 1] : 'bg-surface-container-high']">
              </div>
            </div>
            <p class="text-[10px] font-medium ml-1" :class="strengthTextColors[pwdStrength - 1] || 'text-outline'">
              {{ strengthLabels[pwdStrength - 1] || '' }}
            </p>
          </div>

          <button type="submit" :disabled="loading"
            class="w-full py-3.5 bg-primary text-white font-bold rounded-xl
                   shadow-lg shadow-primary/25 hover:-translate-y-0.5
                   transition-all active:scale-95 disabled:opacity-60 text-sm">
            {{ loading ? '注册中...' : '创建账户' }}
          </button>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/api/request'

const router = useRouter()
const loading = ref(false)
const showPwd = ref(false)
const form = ref({ username: '', realName: '', phone: '', password: '', inviteCode: '' })

const pwdStrength = computed(() => {
  const p = form.value.password
  if (!p) return 0
  let s = 0
  if (p.length >= 8) s++
  if (/[A-Z]/.test(p)) s++
  if (/[0-9]/.test(p)) s++
  if (/[^A-Za-z0-9]/.test(p)) s++
  return Math.max(1, s)
})
const strengthColors = ['bg-error', 'bg-tertiary', 'bg-yellow-400', 'bg-green-500']
const strengthTextColors = ['text-error', 'text-tertiary', 'text-yellow-600', 'text-green-600']
const strengthLabels = ['太弱', '一般', '较强', '非常强']

async function handleRegister() {
  if (!form.value.username || !form.value.password) {
    ElMessage.warning('请填写必要信息')
    return
  }
  loading.value = true
  try {
    await request.post('/auth/register', form.value)
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '注册失败，请重试')
  } finally {
    loading.value = false
  }
}
</script>
