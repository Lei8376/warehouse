<template>
  <div class="w-full p-4 md:p-6 animate-[fadeIn_0.3s_ease]">
    <header class="page-header flex items-start justify-between gap-4 mb-6">
      <div>
        <h2 class="page-title">签收包裹</h2>
        <p class="page-subtitle">管理待签收包裹，点击签收后状态变为待入库</p>
      </div>
      <button @click="openCreate" class="btn-primary flex items-center gap-2">
        <span class="material-symbols-outlined text-base">add</span>新增包裹
      </button>
    </header>

    <form class="admin-query mb-3" @submit.prevent="loadList">
      <label class="admin-query-icon-field admin-query-main admin-query-wide">
        <span class="material-symbols-outlined" aria-hidden="true">barcode_reader</span>
        <input v-model="keyword" @input="debouncedLoad" class="admin-query-control" aria-label="查询包裹"
          placeholder="快递单号、系统单号或客户名称" />
      </label>
      <input v-model="customerKeyword" @input="debouncedLoad" class="admin-query-control admin-query-customer"
        aria-label="查询客户" placeholder="查询客户姓名或代码" />
      <button type="submit" class="admin-query-button admin-query-primary">查询</button>
      <button type="button" class="admin-query-button" @click="resetQuery">重置</button>
    </form>

    <!-- 表格 -->
    <div class="bg-surface-container-lowest rounded-2xl shadow-card overflow-x-auto">
      <table class="data-table w-full min-w-[820px]">
        <thead>
          <tr>
            <th class="w-8"><input type="checkbox" @change="toggleAll" :checked="allSelected" class="rounded" /></th>
            <th>用户信息</th>
            <th>快递单号</th>
            <th>系统单号</th>
            <th>货品名称</th>
            <th>报备时间</th>
            <th>备注</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="8" class="text-center py-16">
              <span class="material-symbols-outlined animate-spin text-3xl block mx-auto mb-2 text-primary">progress_activity</span>
            </td>
          </tr>
          <tr v-else-if="list.length === 0">
            <td colspan="8" class="text-center py-16">
              <span class="material-symbols-outlined text-5xl block mx-auto mb-3 text-primary/20">fact_check</span>
              <p class="text-outline text-sm">暂无待签收包裹</p>
            </td>
          </tr>
          <tr v-for="item in list" data-detail @click="inspectRow($event, item)" :class="{ 'is-selected': inspected?.id === item.id }" :key="item.id">
            <td><input type="checkbox" v-model="selectedIds" :value="item.id" class="rounded" /></td>
            <td>
              <div class="space-y-0.5">
                <p class="text-xs text-outline">ID: <span class="font-bold text-on-surface">{{ item.userId }}</span></p>
                <p class="text-sm font-bold text-on-surface">{{ item.customerName || '—' }}</p>
                <span :class="['badge text-[10px]', roleClass(item.userRole)]">{{ roleLabel(item.userRole) }}</span>
              </div>
            </td>
            <td class="font-mono text-sm font-bold text-primary">{{ item.trackingNo }}</td>
            <td class="font-mono text-xs text-on-surface-variant">{{ item.systemNo || '—' }}</td>
            <td class="text-sm text-on-surface-variant">{{ item.chineseName || '—' }}</td>
            <td class="text-xs text-outline">{{ formatDate(item.reportedAt) }}</td>
            <td class="text-xs text-on-surface-variant max-w-32 truncate">{{ item.remark || '—' }}</td>
            <td>
              <div class="flex items-center gap-1.5">
                <button @click="doSign(item)"
                  class="px-3 py-1 rounded-lg bg-primary text-white text-xs font-bold hover:bg-primary/90 transition-colors">
                  签收
                </button>
                <button @click="openEdit(item)"
                  class="p-1.5 rounded-lg text-outline hover:text-primary hover:bg-primary/8 transition-colors" title="修改">
                  <span class="material-symbols-outlined text-sm">edit</span>
                </button>
                <button @click="doDelete(item)" :aria-label="'删除包裹 ' + item.trackingNo"
                  class="p-1.5 rounded-lg text-outline hover:text-error hover:bg-error-container/20 transition-colors" title="删除">
                  <span class="material-symbols-outlined text-sm">delete</span>
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
      <!-- 分页 -->
      <div class="flex items-center justify-between px-5 py-3 border-t border-surface-container-low">
        <p class="text-xs text-outline">共 {{ total }} 条待签收包裹</p>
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

    <!-- 新增/编辑弹框 -->
    <div v-if="formDialog" class="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4" @click.self="formDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-8 w-full max-w-lg shadow-primary-md">
        <h3 class="font-bold text-on-surface text-xl mb-6">{{ editingId ? '编辑包裹' : '新增待签收包裹' }}</h3>
        <div class="space-y-4">
          <!-- 用户选择 -->
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">选择用户 *</label>
            <div class="flex gap-2">
              <div class="relative flex-1">
                <input v-model="userSearchKw" @input="searchUsers" type="text" placeholder="搜索用户名/手机/代码..."
                  class="input-field h-10 text-sm" />
                <!-- 用户下拉列表 -->
                <div v-if="userDropdownVisible && userOptions.length > 0"
                  class="absolute z-10 top-full left-0 right-0 mt-1 bg-surface-container-lowest border border-surface-container-low rounded-xl shadow-card max-h-48 overflow-y-auto">
                  <button v-for="u in userOptions" :key="u.id" @click="selectUser(u)"
                    class="w-full flex items-center gap-3 px-4 py-2.5 hover:bg-surface-container text-left transition-colors">
                    <div class="w-7 h-7 bg-primary/10 rounded-full flex items-center justify-center">
                      <span class="text-xs font-bold text-primary">{{ u.username?.[0]?.toUpperCase() }}</span>
                    </div>
                    <div>
                      <p class="text-sm font-bold text-on-surface">{{ u.username }}</p>
                      <p class="text-[10px] text-outline">{{ u.realName }} · {{ roleLabel(u.role) }} · {{ u.customerCode }}</p>
                    </div>
                  </button>
                </div>
              </div>
              <div v-if="form.selectedUser" class="flex items-center gap-2 px-3 bg-primary/8 rounded-xl text-sm">
                <span class="font-bold text-primary">{{ form.selectedUser.username }}</span>
                <button @click="form.selectedUser = null; userSearchKw = ''" class="text-outline hover:text-error">×</button>
              </div>
            </div>
          </div>

          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">快递单号</label>
            <input v-model="form.trackingNo" type="text" class="input-field" placeholder="可选，不填将自动生成临时单号" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">货品名称</label>
            <input v-model="form.goodsName" type="text" class="input-field" placeholder="可选" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">快递公司</label>
            <input v-model="form.carrier" type="text" class="input-field" placeholder="如：顺丰、韵达" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">备注</label>
            <textarea v-model="form.remark" rows="2" class="input-field resize-none" placeholder="可选"></textarea>
          </div>

          <div class="flex gap-3 pt-2">
            <button @click="handleSubmit" :disabled="submitting" class="btn-primary flex-1">
              {{ submitting ? '保存中...' : (editingId ? '保存修改' : '新增包裹') }}
            </button>
            <button @click="formDialog = false" class="btn-secondary px-6">取消</button>
          </div>
        </div>
      </div>
    </div>
  </div>
  <BusinessRecord v-model="inspected" type="parcel" :rows="list" />
</template>

<script setup lang="ts">
const inspected = ref<any>(null)
function inspectRow(event: MouseEvent, row: any) {
  if (!(event.target as Element).closest('input,button,a,label,select,textarea')) inspected.value = row
}
import BusinessRecord from '@/components/admin/BusinessRecord.vue' 
import { confirmDeletion } from '@/utils/confirmDeletion'
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'
import { userManageApi } from '@/api/userManage'

const loading = ref(false), submitting = ref(false)
const list = ref<any[]>([]), total = ref(0), page = ref(1), pageSize = ref(20)
const keyword = ref(''), customerKeyword = ref('')
const selectedIds = ref<number[]>([])
const formDialog = ref(false)
const editingId = ref<number | null>(null)

const form = ref({
  selectedUser: null as any,
  trackingNo: '',
  goodsName: '',
  carrier: '',
  remark: '',
})

const userSearchKw = ref('')
const userOptions = ref<any[]>([])
const userDropdownVisible = ref(false)

const allSelected = computed(() =>
  list.value.length > 0 && list.value.every(i => selectedIds.value.includes(i.id))
)

function toggleAll(e: Event) {
  const checked = (e.target as HTMLInputElement).checked
  selectedIds.value = checked ? list.value.map(i => i.id) : []
}

async function loadList() {
  loading.value = true
  try {
    const res = await adminOpsApi.packageList({
      current: page.value,
      size: pageSize.value,
      status: 5,
      keyword: keyword.value || undefined,
      customerKeyword: customerKeyword.value || undefined,
    } as any)
    list.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch { list.value = []; total.value = 0 }
  finally { loading.value = false }
}

let timer: any
function debouncedLoad() { clearTimeout(timer); timer = setTimeout(loadList, 400) }
function changePage(p: number) { page.value = p; loadList() }
function resetQuery() { keyword.value = ''; customerKeyword.value = ''; page.value = 1; loadList() }

let userTimer: any
async function searchUsers() {
  userDropdownVisible.value = true
  clearTimeout(userTimer)
  if (!userSearchKw.value) { userOptions.value = []; return }
  userTimer = setTimeout(async () => {
    try {
      const res = await userManageApi.searchCustomers(userSearchKw.value, 8)
      userOptions.value = res.data || []
    } catch { userOptions.value = [] }
  }, 300)
}

function selectUser(u: any) {
  form.value.selectedUser = u
  userSearchKw.value = u.username
  userDropdownVisible.value = false
}

function openCreate() {
  editingId.value = null
  form.value = { selectedUser: null, trackingNo: '', goodsName: '', carrier: '', remark: '' }
  userSearchKw.value = ''
  userDropdownVisible.value = false
  formDialog.value = true
}

function openEdit(item: any) {
  editingId.value = item.id
  form.value = {
    selectedUser: { id: item.userId, username: item.customerName },
    trackingNo: item.trackingNo || '',
    goodsName: item.chineseName || '',
    carrier: '',
    remark: item.remark || '',
  }
  userSearchKw.value = item.customerName || ''
  formDialog.value = true
}

async function handleSubmit() {
  if (!form.value.selectedUser?.id) { ElMessage.warning('请选择用户'); return }
  submitting.value = true
  try {
    await adminOpsApi.createPendingSign({
      userId: form.value.selectedUser.id,
      trackingNo: form.value.trackingNo || undefined,
      goodsName: form.value.goodsName || undefined,
      carrier: form.value.carrier || undefined,
      remark: form.value.remark || undefined,
    })
    ElMessage.success(editingId.value ? '保存成功' : '包裹已创建')
    formDialog.value = false
    await loadList()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  } finally { submitting.value = false }
}

async function doSign(item: any) {
  try {
    await ElMessageBox.confirm(`确认签收包裹 ${item.trackingNo}？签收后状态变为待入库。`, '签收确认', { type: 'success' })
    await adminOpsApi.confirmSign(item.id)
    ElMessage.success('签收成功，包裹已进入待入库')
    await loadList()
  } catch {}
}

async function doDelete(item: any) {
  try {
    await confirmDeletion(`待签收包裹「${item.trackingNo}」`)
    await adminOpsApi.batchDeletePackages({ ids: [item.id], reason: '待签收列表删除', force: false })
    ElMessage.success('已删除')
    await loadList()
  } catch {}
}

function roleLabel(r: string) {
  return { ADMIN: '管理员', AGENT: '货代', USER: '普通用户' }[r] || r || '—'
}
function roleClass(r: string) {
  return { ADMIN: 'badge-error', AGENT: 'badge-active', USER: 'badge-grey' }[r] || 'badge-grey'
}
function formatDate(d: string) {
  if (!d) return '—'
  return new Date(d).toLocaleString('zh-CN', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}

onMounted(loadList)
</script>
