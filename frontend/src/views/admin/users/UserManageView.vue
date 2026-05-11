<template>
  <div class="p-10 max-w-7xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header flex items-start justify-between">
      <div>
        <h2 class="page-title">用户管理</h2>
        <p class="page-subtitle">管理系统内所有用户账号与权限</p>
      </div>
      <button @click="openCreate" class="btn-primary flex items-center gap-2">
        <span class="material-symbols-outlined text-base">person_add</span>新增用户
      </button>
    </header>

    <!-- Filter Bar -->
    <div class="flex gap-3 mb-6">
      <div class="relative flex-1 min-w-48">
        <span class="material-symbols-outlined absolute left-4 top-1/2 -translate-y-1/2 text-outline text-lg">search</span>
        <input v-model="keyword" @input="debouncedLoad" type="text" placeholder="搜索用户名、手机、真实姓名..."
          class="input-field pl-11 h-10 text-sm" />
      </div>
      <select v-model="roleFilter" @change="loadList" class="input-field h-10 text-sm w-36">
        <option value="">全部角色</option>
        <option value="USER">普通用户</option>
        <option value="AGENT">货代</option>
        <option value="ADMIN">管理员</option>
      </select>
      <button @click="loadList" class="btn-secondary h-10 px-5 flex items-center gap-1.5">
        <span class="material-symbols-outlined text-base">refresh</span>刷新
      </button>
    </div>

    <!-- Table -->
    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-hidden">
      <table class="data-table">
        <thead>
          <tr><th>用户名</th><th>真实姓名</th><th>客户代码</th><th>角色</th><th>手机</th><th>状态</th><th>注册时间</th><th>操作</th></tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="8" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined animate-spin text-3xl block mx-auto mb-2">progress_activity</span>
            </td>
          </tr>
          <tr v-else-if="list.length === 0">
            <td colspan="8" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined text-4xl block mx-auto mb-2 text-primary/30">group</span>暂无用户
            </td>
          </tr>
          <tr v-for="u in list" :key="u.id">
            <td>
              <div class="flex items-center gap-3">
                <div class="w-8 h-8 bg-primary/10 rounded-full flex items-center justify-center">
                  <span class="text-sm font-bold text-primary">{{ u.username?.[0]?.toUpperCase() }}</span>
                </div>
                <div>
                  <p class="font-bold text-sm text-on-surface">{{ u.username }}</p>
                  <p class="text-[10px] text-outline">ID: {{ u.id }}</p>
                </div>
              </div>
            </td>
            <td class="text-sm text-on-surface-variant">{{ u.realName || '—' }}</td>
            <td class="text-xs font-mono text-primary">{{ u.customerCode || '—' }}</td>
            <td>
              <span :class="['badge', roleClass(u.role)]">{{ roleLabel(u.role) }}</span>
            </td>
            <td class="text-sm font-mono text-on-surface-variant">{{ u.phone || '—' }}</td>
            <td>
              <button @click="toggleStatus(u)"
                :class="['badge cursor-pointer hover:opacity-80 transition-opacity', u.status === 1 ? 'badge-success' : 'badge-error']">
                {{ u.status === 1 ? '正常' : '禁用' }}
              </button>
            </td>
            <td class="text-xs text-outline">{{ formatDate(u.createdAt) }}</td>
            <td>
              <div class="flex items-center gap-1">
                <button @click="resetPwd(u)" class="p-1.5 rounded-lg text-outline hover:text-primary hover:bg-primary/8 transition-colors" title="重置密码">
                  <span class="material-symbols-outlined text-sm">lock_reset</span>
                </button>
                <button @click="editRole(u)" class="p-1.5 rounded-lg text-outline hover:text-primary hover:bg-primary/8 transition-colors" title="修改角色">
                  <span class="material-symbols-outlined text-sm">manage_accounts</span>
                </button>
                <button @click="deleteUser(u)" class="p-1.5 rounded-lg text-outline hover:text-error hover:bg-error-container/20 transition-colors" title="删除">
                  <span class="material-symbols-outlined text-sm">delete</span>
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
      <!-- Pagination -->
      <div class="flex items-center justify-between px-5 py-4 border-t border-surface-container-low">
        <p class="text-xs text-outline">共 {{ total }} 条</p>
        <div class="flex items-center gap-1">
          <button @click="changePage(page - 1)" :disabled="page <= 1"
            class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30">
            <span class="material-symbols-outlined text-sm">chevron_left</span>
          </button>
          <span class="text-sm font-bold text-on-surface px-2">{{ page }}</span>
          <button @click="changePage(page + 1)" :disabled="page * pageSize >= total"
            class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30">
            <span class="material-symbols-outlined text-sm">chevron_right</span>
          </button>
        </div>
      </div>
    </div>

    <!-- Create Dialog -->
    <div v-if="createDialog" class="fixed inset-0 bg-black/30 flex items-center justify-center z-50 p-4" @click.self="createDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-8 w-full max-w-md shadow-primary-md">
        <h3 class="font-bold text-on-surface text-xl mb-6">新增用户</h3>
        <div class="space-y-4">
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">用户名 *</label>
            <input v-model="createForm.username" type="text" class="input-field" placeholder="登录账号" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">初始密码 *</label>
            <input v-model="createForm.password" type="password" class="input-field" placeholder="至少6位" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">真实姓名</label>
            <input v-model="createForm.realName" type="text" class="input-field" placeholder="可选" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">手机号</label>
            <input v-model="createForm.phone" type="tel" class="input-field" placeholder="可选" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">角色 *</label>
            <select v-model="createForm.role" class="input-field">
              <option value="USER">普通用户</option>
              <option value="AGENT">货代</option>
              <option value="ADMIN">管理员</option>
            </select>
          </div>
          <div class="flex gap-3 pt-2">
            <button @click="handleCreate" :disabled="creating" class="btn-primary flex-1">
              {{ creating ? '创建中...' : '创建用户' }}
            </button>
            <button @click="createDialog = false" class="btn-secondary px-6">取消</button>
          </div>
        </div>
      </div>
    </div>

    <!-- Edit Role Dialog -->
    <div v-if="roleDialog" class="fixed inset-0 bg-black/30 flex items-center justify-center z-50 p-4" @click.self="roleDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-8 w-full max-w-sm shadow-primary-md">
        <h3 class="font-bold text-on-surface text-xl mb-6">修改角色 · {{ editingUser?.username }}</h3>
        <select v-model="newRole" class="input-field mb-4">
          <option value="USER">普通用户</option>
          <option value="AGENT">货代</option>
          <option value="ADMIN">管理员</option>
        </select>
        <div class="flex gap-3">
          <button @click="handleRoleUpdate" class="btn-primary flex-1">保存</button>
          <button @click="roleDialog = false" class="btn-secondary px-6">取消</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { userManageApi } from '@/api/userManage'

const loading = ref(false), creating = ref(false)
const list = ref<any[]>([]), total = ref(0), page = ref(1), pageSize = ref(15)
const keyword = ref(''), roleFilter = ref('')
const createDialog = ref(false), roleDialog = ref(false)
const editingUser = ref<any>(null), newRole = ref('USER')
const createForm = ref({ username: '', password: '', realName: '', phone: '', role: 'USER' })

async function loadList() {
  loading.value = true
  try {
    const res = await userManageApi.listUsers({ current: page.value, size: pageSize.value, keyword: keyword.value, role: roleFilter.value || undefined })
    list.value = res.data?.records || res.data?.list || []
    total.value = res.data?.total || 0
  } catch { list.value = []; total.value = 0 } finally { loading.value = false }
}

let timer: any
function debouncedLoad() { clearTimeout(timer); timer = setTimeout(loadList, 400) }
function changePage(p: number) { page.value = p; loadList() }

function openCreate() { createForm.value = { username: '', password: '', realName: '', phone: '', role: 'USER' }; createDialog.value = true }

async function handleCreate() {
  if (!createForm.value.username || !createForm.value.password) { ElMessage.warning('请填写必要信息'); return }
  creating.value = true
  try {
    await userManageApi.createUser(createForm.value)
    ElMessage.success('用户创建成功')
    createDialog.value = false
    await loadList()
  } catch (e: any) { ElMessage.error(e?.response?.data?.message || '创建失败') } finally { creating.value = false }
}

function editRole(u: any) { editingUser.value = u; newRole.value = u.role; roleDialog.value = true }

async function handleRoleUpdate() {
  try {
    await userManageApi.updateRole(editingUser.value.id, newRole.value)
    ElMessage.success('角色已更新')
    roleDialog.value = false
    await loadList()
  } catch (e: any) { ElMessage.error(e?.response?.data?.message || '操作失败') }
}

async function resetPwd(u: any) {
  try {
    await ElMessageBox.confirm(`确认重置用户 ${u.username} 的密码为默认值？`, '确认操作', { type: 'warning' })
    await userManageApi.resetPassword(u.id)
    ElMessage.success('密码已重置为：Admin@123')
  } catch {}
}

async function toggleStatus(u: any) {
  const newStatus = u.status === 1 ? 0 : 1
  try {
    await userManageApi.updateStatus(u.id, newStatus)
    u.status = newStatus
    ElMessage.success(newStatus === 1 ? '已启用' : '已禁用')
  } catch (e: any) { ElMessage.error('操作失败') }
}

async function deleteUser(u: any) {
  try {
    const checkRes = await userManageApi.deleteCheck(u.id)
    const check = checkRes.data || {}
    if (!check.canDelete) {
      const lines = (check.parcels || []).map((p: any) =>
        `- ${p.trackingNo || p.systemNo || p.id} | ${p.statusLabel || p.status} | ${p.warehouseCode || '-'} / ${p.shelfNo || '-'}`
      ).join('\n')
      await ElMessageBox.confirm(
        `该用户仍有关联未完成包裹（${check.activeParcelCount || 0} 件）：\n${lines || '-'}\n\n确认强制删除？将保留包裹数据，但后续用户名可能为空，请先评估是否需要转移包裹。`,
        '关联包裹拦截',
        { type: 'warning', confirmButtonText: '强制删除', cancelButtonText: '取消' }
      )
      await userManageApi.deleteUser(u.id, true)
    } else {
      await ElMessageBox.confirm(`确认删除用户 ${u.username}？此操作不可撤销。`, '确认删除', { type: 'error' })
      await userManageApi.deleteUser(u.id, false)
    }
    ElMessage.success('已删除')
    await loadList()
  } catch (e: any) {
    const msg = e?.response?.data?.message
    if (msg) ElMessage.error(msg)
  }
}

function roleLabel(r: string) {
  return { ADMIN: '管理员', AGENT: '货代', USER: '用户' }[r] || r
}
function roleClass(r: string) {
  return { ADMIN: 'badge-error', AGENT: 'badge-active', USER: 'badge-grey' }[r] || 'badge-grey'
}
function formatDate(d: string) {
  if (!d) return '—'
  return new Date(d).toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' })
}

onMounted(loadList)
</script>
