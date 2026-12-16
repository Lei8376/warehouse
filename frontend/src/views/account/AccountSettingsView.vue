<template>
  <div class="mx-auto max-w-4xl space-y-5 p-4 md:p-6">
    <header class="flex flex-wrap items-center justify-between gap-3">
      <h2 class="text-2xl font-bold">个人设置</h2>
      <button type="button" class="btn-secondary px-3 py-2" @click="authStore.logout()">退出登录</button>
    </header>
    <p v-if="loading" role="status" class="card">正在读取账号资料…</p>
    <div v-else-if="!profile" class="card space-y-3">
      <p role="alert">暂时无法读取账号资料。</p>
      <button type="button" class="btn-secondary px-3 py-2" @click="load">重新加载</button>
    </div>
    <template v-else>
      <section class="card space-y-4" aria-labelledby="profile-heading">
        <h3 id="profile-heading" class="font-bold">个人资料</h3>
        <dl class="flex flex-wrap gap-x-6 gap-y-2 text-sm">
          <div><dt class="text-outline">登录账号</dt><dd>{{ profile.username }}</dd></div>
          <div><dt class="text-outline">账号角色</dt><dd>{{ roleNames[profile.role] || profile.role }}</dd></div>
        </dl>
        <form class="space-y-3" @submit.prevent="saveProfile">
          <div class="grid gap-3 sm:grid-cols-2">
            <label class="block text-sm">姓名
              <input v-model.trim="details.realName" class="input-field mt-1 w-full" maxlength="50" autocomplete="name" />
            </label>
            <label class="block text-sm">联系邮箱
              <input v-model.trim="details.email" class="input-field mt-1 w-full" type="email" maxlength="100" autocomplete="email" />
            </label>
          </div>
          <button type="submit" class="btn-primary px-4 py-2" :disabled="savingProfile || !profileChanged">保存资料</button>
        </form>
      </section>

      <section class="card space-y-4" aria-labelledby="password-heading">
        <h3 id="password-heading" class="font-bold">修改密码</h3>
        <p class="text-sm text-outline">新密码至少 8 个字符，最多 72 个字节。修改成功后需重新登录。</p>
        <form class="space-y-3" novalidate @submit.prevent="changePassword">
          <div class="grid gap-3 sm:grid-cols-3">
            <label class="block text-sm">当前密码
              <input v-model="password.currentPassword" class="input-field mt-1 w-full" type="password" required maxlength="72" autocomplete="current-password" />
            </label>
            <label class="block text-sm">新密码
              <input v-model="password.newPassword" class="input-field mt-1 w-full" type="password" required maxlength="72" autocomplete="new-password" />
            </label>
            <label class="block text-sm">确认新密码
              <input v-model="password.confirm" class="input-field mt-1 w-full" type="password" required maxlength="72" autocomplete="new-password" />
            </label>
          </div>
          <p v-if="passwordError" role="alert" class="text-sm text-error">{{ passwordError }}</p>
          <button type="submit" class="btn-primary px-4 py-2" :disabled="savingPassword">{{ savingPassword ? '正在修改…' : '确认修改密码' }}</button>
        </form>
      </section>

      <section class="card space-y-4" aria-labelledby="phone-heading">
        <h3 id="phone-heading" class="font-bold">手机号</h3>
        <p class="text-sm">当前手机号 {{ maskedPhone }}
          <span v-if="profile.phone" :class="['ml-2 badge', profile.phoneVerified ? 'badge-success' : 'badge-pending']">
            {{ profile.phoneVerified ? '已验证' : '未验证' }}
          </span>
        </p>
        <p v-if="!profile.smsAvailable" role="status" class="text-sm text-outline">短信服务尚未开通，暂时无法验证或更换手机号。</p>
        <button v-else-if="!editingPhone" type="button" class="btn-secondary px-4 py-2" @click="editingPhone = true">
          {{ profile.phone ? '验证或更换手机号' : '绑定手机号' }}
        </button>
        <form v-else class="space-y-3" @submit.prevent="changePhone">
          <div class="grid gap-3 sm:grid-cols-2">
            <label class="block text-sm">当前密码
              <input v-model="phone.currentPassword" class="input-field mt-1 w-full" required maxlength="72" type="password" autocomplete="current-password" />
            </label>
            <label class="block text-sm">要验证的手机号
              <input v-model.trim="phone.phone" class="input-field mt-1 w-full" required maxlength="11" type="tel" autocomplete="tel-national" />
            </label>
            <label class="block text-sm">短信验证码
              <input v-model.trim="phone.code" class="input-field mt-1 w-full" required maxlength="6" inputmode="numeric" autocomplete="one-time-code" />
            </label>
            <button type="button" class="btn-secondary self-end px-4 py-2" :disabled="sending || savingPhone || cooldown > 0" @click="sendCode">
              {{ cooldown ? cooldown + ' 秒后重发' : '发送验证码' }}
            </button>
          </div>
          <p v-if="phoneError" role="alert" class="text-sm text-error">{{ phoneError }}</p>
          <div class="flex gap-2">
            <button type="submit" class="btn-primary px-4 py-2" :disabled="sending || savingPhone">验证并保存</button>
            <button type="button" class="btn-secondary px-4 py-2" :disabled="sending || savingPhone" @click="cancelPhoneEdit">取消</button>
          </div>
        </form>
      </section>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { accountApi, type AccountProfile } from '@/api/account'
import { useAuthStore } from '@/store/auth'

const router = useRouter()
const authStore = useAuthStore()
const profile = ref<AccountProfile>()
const loading = ref(false)
const savingProfile = ref(false)
const savingPassword = ref(false)
const sending = ref(false)
const editingPhone = ref(false)
const savingPhone = ref(false)
const cooldown = ref(0)
let countdown: number | undefined

const roleNames: Record<string, string> = { ADMIN: '公司管理员', COMPANY_STAFF: '公司员工', USER: '普通用户', AGENT: '货代' }
const details = reactive({ realName: '', email: '' })
const password = reactive({ currentPassword: '', newPassword: '', confirm: '' })
const phone = reactive({ currentPassword: '', phone: '', code: '' })
const passwordError = ref('')
const phoneError = ref('')
const profileChanged = computed(() => details.realName !== (profile.value?.realName ?? '')
  || details.email !== (profile.value?.email ?? ''))
const maskedPhone = computed(() => {
  const number = profile.value?.phone
  if (!number) return '未填写'
  return number.length >= 7 ? number.slice(0, 3) + '****' + number.slice(-4) : '已填写'
})

function applyProfile(data: AccountProfile) {
  profile.value = data
  details.realName = data.realName ?? ''
  details.email = data.email ?? ''
  authStore.updateName(details.realName)
}

async function load() {
  loading.value = true
  try {
    applyProfile((await accountApi.profile()).data)
  } catch {
    profile.value = undefined
  } finally {
    loading.value = false
  }
}

async function saveProfile() {
  if (savingProfile.value || !profileChanged.value) return
  savingProfile.value = true
  try {
    applyProfile((await accountApi.saveProfile({ ...details })).data)
    ElMessage.success('个人资料已保存')
  } catch {
    // The request layer displays the reason.
  } finally {
    savingProfile.value = false
  }
}

function clearPasswordFields() {
  Object.assign(password, { currentPassword: '', newPassword: '', confirm: '' })
}

async function changePassword() {
  if (savingPassword.value) return
  passwordError.value = ''
  if (!password.currentPassword.trim() || !password.newPassword.trim() || !password.confirm.trim()) {
    passwordError.value = '请填写当前密码、新密码和确认新密码'
  } else if ([...password.newPassword].length < 8 || new TextEncoder().encode(password.newPassword).length > 72) {
    passwordError.value = '新密码至少 8 个字符，最多 72 个字节'
  } else if (password.newPassword !== password.confirm) {
    passwordError.value = '两次输入的新密码不一致'
  } else if (password.newPassword === password.currentPassword) {
    passwordError.value = '新密码需与当前密码不同'
  }
  if (passwordError.value) {
    clearPasswordFields()
    return
  }
  savingPassword.value = true
  try {
    await accountApi.changePassword({ currentPassword: password.currentPassword, newPassword: password.newPassword })
    clearPasswordFields()
    authStore.clearAuth()
    ElMessage.success('密码已修改，请重新登录')
    await router.replace('/login')
  } catch (e) {
    clearPasswordFields()
    passwordError.value = e instanceof Error ? e.message : '修改密码失败'
  } finally {
    savingPassword.value = false
  }
}

function validPhoneInput() {
  if (!phone.currentPassword || !/^1[3-9][0-9]{9}$/.test(phone.phone)) {
    phoneError.value = '请填写当前密码及有效的中国大陆手机号'
    return false
  }
  return true
}

function startCountdown() {
  window.clearInterval(countdown)
  cooldown.value = 60
  countdown = window.setInterval(() => {
    if (--cooldown.value <= 0) window.clearInterval(countdown)
  }, 1000)
}

async function sendCode() {
  if (sending.value || cooldown.value || !profile.value?.smsAvailable) return
  phoneError.value = ''
  if (!validPhoneInput()) return
  sending.value = true
  try {
    await accountApi.sendPhoneCode({ phone: phone.phone, currentPassword: phone.currentPassword })
    startCountdown()
    ElMessage.success('验证码已发送')
  } catch (e) {
    phoneError.value = e instanceof Error ? e.message : '发送验证码失败'
  } finally {
    sending.value = false
  }
}

function cancelPhoneEdit() {
  Object.assign(phone, { phone: '', code: '', currentPassword: '' })
  phoneError.value = ''
  editingPhone.value = false
}

async function changePhone() {
  if (sending.value || savingPhone.value || !profile.value?.smsAvailable) return
  phoneError.value = ''
  if (!validPhoneInput()) return
  if (!/^[0-9]{6}$/.test(phone.code)) {
    phoneError.value = '请输入 6 位短信验证码'
    return
  }
  savingPhone.value = true
  try {
    profile.value = (await accountApi.changePhone({ ...phone })).data
    cancelPhoneEdit()
    ElMessage.success('手机号已验证并保存')
  } catch (e) {
    phoneError.value = e instanceof Error ? e.message : '验证手机号失败'
  } finally {
    savingPhone.value = false
  }
}

onMounted(load)
onBeforeUnmount(() => window.clearInterval(countdown))
</script>
