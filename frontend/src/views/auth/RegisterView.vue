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
              <input v-model.trim="form.username" type="text" autocomplete="username" maxlength="20" placeholder="3–20 个字符"
                class="w-full px-4 py-3 bg-surface-container-high border-none rounded-xl text-sm
                       focus:ring-2 focus:ring-primary/20 focus:bg-surface-container-lowest
                       transition-all placeholder:text-outline outline-none" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant ml-1">真实姓名</label>
              <input v-model.trim="form.realName" type="text" maxlength="50" autocomplete="name" placeholder="选填"
                class="w-full px-4 py-3 bg-surface-container-high border-none rounded-xl text-sm
                       focus:ring-2 focus:ring-primary/20 focus:bg-surface-container-lowest
                       transition-all placeholder:text-outline outline-none" />
            </div>
          </div>

          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant ml-1">手机号</label>
            <input v-model.trim="form.phone" type="tel" autocomplete="tel" maxlength="11" placeholder="选填，中国大陆手机号"
              class="w-full px-4 py-3 bg-surface-container-high border-none rounded-xl text-sm
                     focus:ring-2 focus:ring-primary/20 focus:bg-surface-container-lowest
                     transition-all placeholder:text-outline outline-none" />
          </div>

          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant ml-1">密码 *</label>
            <div class="relative">
              <input v-model="form.password" :type="showPwd ? 'text' : 'password'" autocomplete="new-password" maxlength="72" placeholder="至少 8 位"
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
            <label for="confirm-registration-password" class="text-xs font-bold text-on-surface-variant ml-1">确认密码 *</label>
            <input id="confirm-registration-password" v-model="form.confirmPassword" type="password" autocomplete="new-password"
              maxlength="72" class="input-field w-full" placeholder="再次输入密码" />
          </div>

          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant ml-1">货代邀请码 (选填)</label>
            <input v-model.trim="form.inviteCode" type="text" maxlength="32" placeholder="货代提供的邀请码"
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
const form = ref({ username: '', realName: '', phone: '', password: '', confirmPassword: '', inviteCode: '' })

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
  if (loading.value) return
  const { username, realName, phone, password, confirmPassword, inviteCode } = form.value
  if (username.length < 3 || username.length > 20 || /[\s\x00-\x1f\x7f]/.test(username)) {
    ElMessage.warning('用户名需要 3–20 个字符，且不能包含空格')
    return
  }
  if (Array.from(password).length < 8 || !password.trim()) {
    ElMessage.warning('请输入至少 8 位的新密码')
    return
  }
  if (new TextEncoder().encode(password).length > 72) {
    ElMessage.warning('密码最多 72 字节，中文和表情占多个字节')
    return
  }
  if (password !== confirmPassword) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  if (phone && !/^1[3-9]\d{9}$/.test(phone)) {
    ElMessage.warning('请填写 11 位中国大陆手机号，或者留空')
    return
  }
  loading.value = true
  try {
    await request.post('/auth/register', {
      username, password, realName: realName || undefined, phone: phone || undefined, agentCode: inviteCode || undefined,
    })
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch {
    // 请求层已经显示失败原因。
  } finally {
    loading.value = false
  }
}
</script>
