<template>
  <div class="p-10 max-w-7xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header flex items-start justify-between">
      <div>
        <h2 class="page-title">货代管理</h2>
        <p class="page-subtitle">创建和管理系统货代账号及其配置</p>
      </div>
      <button v-if="auth.userInfo?.modules?.includes('PERSONNEL')" @click="openCreate" class="btn-primary flex items-center gap-2">
        <span class="material-symbols-outlined text-base">add_business</span>新增货代
      </button>
    </header>

    <!-- Table -->
    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-hidden">
      <table class="data-table">
        <thead>
          <tr><th>公司名称</th><th>账号</th><th>邀请码</th><th>结算费率</th><th>用户数</th><th>保证金</th><th>状态</th></tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="7" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined animate-spin text-3xl block mx-auto mb-2">progress_activity</span>
            </td>
          </tr>
          <tr v-else-if="list.length === 0">
            <td colspan="7" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined text-4xl block mx-auto mb-2 text-primary/30">business</span>暂无货代
            </td>
          </tr>
          <tr v-for="a in list" :key="a.id" data-detail @click="inspectEntry($event,a)" :class="{'is-selected': entry === a}" >
            <td>
              <div class="flex items-center gap-3">
                <div class="w-8 h-8 bg-teal-100 rounded-xl flex items-center justify-center">
                  <span class="material-symbols-outlined text-teal-600 text-sm icon-filled">business</span>
                </div>
                <div>
                  <p class="font-bold text-sm text-on-surface">{{ a.companyName }}</p>
                  <p class="text-[10px] text-outline">{{ a.contactName }}</p>
                </div>
              </div>
            </td>
            <td class="text-sm font-bold text-on-surface">{{ a.username }}</td>
            <td>
              <span class="font-mono text-sm text-primary font-bold">{{ a.inviteCode }}</span>
            </td>
            <td class="font-bold text-on-surface">{{ a.settlementRate }}%</td>
            <td class="font-bold text-on-surface">{{ a.userCount ?? 0 }}</td>
            <td class="font-bold text-on-surface">¥{{ a.deposit ?? 0 }}</td>
            <td>
              <span :class="['badge', a.status === 1 ? 'badge-success' : 'badge-grey']">
                {{ a.status === 1 ? '正常' : '停用' }}
              </span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- Create Dialog -->
    <div v-if="createDialog" class="fixed inset-0 bg-black/30 flex items-center justify-center z-50 p-4" @click.self="createDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-8 w-full max-w-md shadow-primary-md">
        <h3 class="font-bold text-on-surface text-xl mb-6">新增货代</h3>
        <div class="space-y-4">
          <div class="p-4 bg-secondary-container/15 rounded-xl text-sm text-on-secondary-container">
            <span class="material-symbols-outlined text-sm align-middle mr-1">info</span>
            请先在用户管理中创建角色为"货代"的账号，再在此绑定货代信息
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">用户 ID *</label>
            <input v-model.number="createForm.userId" type="number" class="input-field" placeholder="绑定的用户账号ID" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">公司名称 *</label>
            <input v-model="createForm.companyName" type="text" class="input-field" placeholder="货代公司全称" />
          </div>
          <div class="grid grid-cols-2 gap-4">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">联系人</label>
              <input v-model="createForm.contactName" type="text" class="input-field" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">联系电话</label>
              <input v-model="createForm.contactPhone" type="tel" class="input-field" />
            </div>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">结算费率 (%)</label>
            <input v-model.number="createForm.settlementRate" type="number" step="0.1" min="0" max="100" class="input-field" placeholder="0 ~ 100" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">备注</label>
            <textarea v-model="createForm.remark" rows="2" class="input-field resize-none" placeholder="可选"></textarea>
          </div>
          <div class="flex gap-3 pt-2">
            <button @click="handleCreate" :disabled="creating" class="btn-primary flex-1">
              {{ creating ? '创建中...' : '确认创建' }}
            </button>
            <button @click="createDialog = false" class="btn-secondary px-6">取消</button>
          </div>
        </div>
      </div>
    </div>
  </div>
  <AdminRecordDrawer :model-value="!!entry" @update:model-value="entry=null" title="货代详情"
    :fields="entryFields" :rows="list" :current="entry" @select="entry=$event" />
</template>

<script setup lang="ts">
import AdminRecordDrawer from '@/components/admin/AdminRecordDrawer.vue'
import { computed as deriveFields, ref as entryRef } from 'vue'
const entry = entryRef<any>(null)
function inspectEntry(event: MouseEvent, row: any) {
  if (!(event.target as Element).closest('button,input,select,textarea,a,label')) entry.value = row
}
const entryFields = deriveFields<[string, string | number | undefined][]>(() => {
  const row = entry.value
  if (!row) return []
  return [
    ['公司', row.companyName],
    ['联系人', row.contactName],
    ['用户名', row.username],
    ['邀请码', row.inviteCode],
    ['结算比例（%）', row.settlementRate],
    ['用户数量', row.userCount],
    ['保证金', row.deposit],
    ['状态', row.status === 1 ? '正常' : '停用'],
  ]
})

import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminAgentApi } from '@/api/agent'
import { useAuthStore } from '@/store/auth'

const auth = useAuthStore()

const loading = ref(false), creating = ref(false)
const list = ref<any[]>([])
const createDialog = ref(false)
const createForm = ref({ userId: null as number | null, companyName: '', contactName: '', contactPhone: '', settlementRate: 0, remark: '' })

async function loadList() {
  loading.value = true
  try {
    const res = await adminAgentApi.listAgents({})
    list.value = res.data || []
  } finally { loading.value = false }
}

function openCreate() {
  createForm.value = { userId: null, companyName: '', contactName: '', contactPhone: '', settlementRate: 0, remark: '' }
  createDialog.value = true
}

async function handleCreate() {
  if (!createForm.value.userId || !createForm.value.companyName) { ElMessage.warning('请填写必要信息'); return }
  creating.value = true
  try {
    await adminAgentApi.createAgent({ ...createForm.value, userId: createForm.value.userId as number })
    ElMessage.success('货代创建成功')
    createDialog.value = false
    await loadList()
  } catch (e: any) { ElMessage.error(e?.response?.data?.message || '创建失败') } finally { creating.value = false }
}

onMounted(loadList)
</script>
