<template>
  <div class="w-full p-4 md:p-6 animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <div>
        <h2 class="page-title">包裹入库</h2>
        <p class="page-subtitle">扫描快递单号，结合拍照、称重与库位分配完成入库。</p>
      </div>
      <button @click="openCreateDialog" class="btn-primary flex items-center gap-2">
        <span class="material-symbols-outlined text-base">add_box</span>
        新增待签收包裹
      </button>
    </header>

    <div class="flex flex-wrap gap-2 mb-5">
      <button
        v-for="mode in modes"
        :key="mode.value"
        @click="workMode = mode.value"
        :class="[
          'px-4 py-2 rounded-xl text-sm font-bold transition-all',
          workMode === mode.value ? 'bg-primary text-white shadow-primary-sm' : 'bg-surface-container text-on-surface-variant',
        ]"
      >
        {{ mode.label }}
      </button>
    </div>

    <div class="grid grid-cols-1 xl:grid-cols-12 gap-6 items-start">
      <section class="xl:col-span-8 space-y-6">
        <div class="card-section space-y-4">
          <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">快递单号</label>
              <input
                ref="scanRef"
                v-model="form.trackingNo"
                @keyup.enter="handleScan"
                type="text"
                class="input-field h-12 text-lg font-bold"
                placeholder="扫描或输入国内快递单号"
              />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">客户ID / 客户代码</label>
              <input v-model="form.customerRef" type="text" class="input-field h-12 text-sm" placeholder="可选，辅助认领与分配库位" />
            </div>
          </div>

          <div class="grid grid-cols-1 md:grid-cols-4 gap-4">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">收货实重 (kg)</label>
              <input v-model.number="form.receivedWeight" type="number" min="0" step="0.01" class="input-field h-10" placeholder="0.00" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">仓库代码</label>
              <input v-model="form.warehouseCode" type="text" class="input-field h-10" placeholder="WH-A1" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">建议库位</label>
              <input :value="recommendedShelf" disabled class="input-field h-10 text-primary font-bold" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">最终库位</label>
              <input v-model="form.shelfNo" type="text" class="input-field h-10" placeholder="A1-3-5" />
            </div>
          </div>

          <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">拍照占位</label>
              <textarea v-model="form.photoNote" rows="3" class="input-field resize-none" placeholder="记录拍照结果、照片编号或设备回调信息" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">异常备注 / 入库备注</label>
              <textarea v-model="form.remark" rows="3" class="input-field resize-none" placeholder="例如外箱破损、标签模糊、需二次验货等" />
            </div>
          </div>

          <div class="flex flex-wrap items-center gap-4">
            <label class="flex items-center gap-2 cursor-pointer">
              <input v-model="form.isAbnormal" type="checkbox" class="rounded" />
              <span class="text-sm font-medium text-error">标记为异常件</span>
            </label>
            <select v-if="form.isAbnormal" v-model="form.abnormalType" class="input-field h-10 text-sm w-56">
              <option value="OTHER">其他异常</option>
              <option value="PROHIBITED">违禁品</option>
              <option value="UNCLAIMED">无主包裹</option>
              <option value="DAMAGED">破损</option>
            </select>
            <button @click="handleScan" :disabled="processing" class="btn-primary ml-auto flex items-center gap-2">
              <span class="material-symbols-outlined text-base">warehouse</span>
              {{ processing ? '处理中...' : '保存入库' }}
            </button>
          </div>
        </div>

        <div v-if="result" class="card border border-primary/10">
          <div class="flex items-center justify-between gap-4">
            <div>
              <p class="text-xs uppercase tracking-widest text-outline font-bold">入库结果</p>
              <p class="text-2xl font-black text-primary font-mono mt-1">{{ result.trackingNo }}</p>
            </div>
            <span :class="['badge', result.isAbnormal ? 'badge-error' : 'badge-success']">
              {{ result.isAbnormal ? '异常件' : '已入库' }}
            </span>
          </div>
          <div class="grid grid-cols-1 md:grid-cols-4 gap-3 mt-4">
            <div class="bg-surface-container-low p-3 rounded-xl">
              <p class="text-[10px] text-outline mb-1">客户</p>
              <p class="text-sm font-bold text-on-surface">{{ result.username || result.customerRef || '待认领' }}</p>
            </div>
            <div class="bg-surface-container-low p-3 rounded-xl">
              <p class="text-[10px] text-outline mb-1">收货实重</p>
              <p class="text-sm font-bold text-on-surface">{{ result.receivedWeight || '—' }}</p>
            </div>
            <div class="bg-surface-container-low p-3 rounded-xl">
              <p class="text-[10px] text-outline mb-1">库位</p>
              <p class="text-sm font-bold text-primary">{{ result.shelfNo }}</p>
            </div>
            <div class="bg-surface-container-low p-3 rounded-xl">
              <p class="text-[10px] text-outline mb-1">设备模式</p>
              <p class="text-sm font-bold text-on-surface">{{ workModeLabel }}</p>
            </div>
          </div>
        </div>

        <div class="card">
          <div class="section-label">
            <h3 class="section-title">今日入库记录</h3>
            <span class="text-xs text-outline">{{ records.length }} 件</span>
          </div>
          <table v-if="records.length" class="data-table">
            <thead>
              <tr>
                <th>快递单号</th>
                <th>客户</th>
                <th>实重</th>
                <th>库位</th>
                <th>模式</th>
                <th>状态</th>
                <th>时间</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="record in records" :key="record.id">
                <td class="font-mono text-sm font-bold text-on-surface">{{ record.trackingNo }}</td>
                <td class="text-sm text-on-surface-variant">{{ record.customerName }}</td>
                <td class="text-sm text-on-surface">{{ record.receivedWeight || '—' }}</td>
                <td class="text-sm font-bold text-primary">{{ record.shelfNo }}</td>
                <td class="text-xs text-outline">{{ record.mode }}</td>
                <td><span :class="['badge', record.isAbnormal ? 'badge-error' : 'badge-success']">{{ record.isAbnormal ? '异常' : '正常' }}</span></td>
                <td class="text-xs text-outline">{{ record.time }}</td>
              </tr>
            </tbody>
          </table>
          <div v-else class="text-center py-8 text-outline text-sm">暂无入库记录</div>
        </div>
      </section>

      <aside class="xl:col-span-4 space-y-4">
        <div class="card space-y-4">
          <h3 class="section-title">设备接入预留</h3>
          <div class="space-y-3 text-sm text-on-surface-variant">
            <div class="p-3 bg-surface-container-low rounded-xl">
              <p class="font-bold text-on-surface">动态称</p>
              <p class="text-xs mt-1">可接坤宏动态称，一期先由手工录入实重模拟。</p>
            </div>
            <div class="p-3 bg-surface-container-low rounded-xl">
              <p class="font-bold text-on-surface">扫码摄像头</p>
              <p class="text-xs mt-1">可接海康扫码/拍照设备，一期先记录拍照备注与回调占位。</p>
            </div>
          </div>
        </div>

        <div class="card space-y-3">
          <h3 class="section-title">操作日志</h3>
          <div class="space-y-2">
            <div v-for="log in operationLogs" :key="log.id" class="p-3 bg-surface-container-low rounded-xl">
              <p class="text-sm font-bold text-on-surface">{{ log.title }}</p>
              <p class="text-xs text-outline mt-1">{{ log.detail }}</p>
            </div>
            <div v-if="!operationLogs.length" class="text-xs text-outline text-center py-4">暂无操作记录</div>
          </div>
        </div>
      </aside>
    </div>

    <!-- ===== 新增待签收包裹 弹窗 ===== -->
    <div
      v-if="createDialog.show"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/40"
      @click.self="closeCreateDialog"
    >
      <div class="bg-surface-container-lowest rounded-2xl shadow-2xl w-full max-w-lg mx-4 p-6 space-y-5">
        <div class="flex items-center justify-between">
          <h3 class="text-lg font-black text-on-surface">新增待签收包裹</h3>
          <button @click="closeCreateDialog" class="text-outline hover:text-on-surface transition-colors">
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>

        <!-- 客户搜索 -->
        <div class="space-y-1.5">
          <label class="text-xs font-bold text-on-surface-variant">客户 <span class="text-error">*</span></label>
          <div class="flex gap-2">
            <input
              v-model="createForm.userKeyword"
              type="text"
              class="input-field h-10 flex-1"
              placeholder="输入用户名 / 客户代码后搜索"
              @keyup.enter="searchUsers"
            />
            <button @click="searchUsers" :disabled="userSearching" class="btn-primary px-4 py-2 text-sm whitespace-nowrap">
              {{ userSearching ? '搜索中…' : '搜索' }}
            </button>
          </div>
          <div v-if="userResults.length" class="border border-outline-variant rounded-xl overflow-hidden mt-1">
            <button
              v-for="u in userResults"
              :key="u.id"
              @click="selectUser(u)"
              :class="[
                'w-full text-left px-4 py-2.5 text-sm hover:bg-surface-container-low transition-colors flex items-center justify-between',
                createForm.userId === u.id ? 'bg-primary/10 text-primary font-bold' : 'text-on-surface',
              ]"
            >
              <span>{{ u.realName || u.username }}</span>
              <span class="text-xs text-outline">{{ u.customerCode }}</span>
            </button>
          </div>
          <p v-if="createForm.userId" class="text-xs text-primary font-bold mt-1">
            已选：{{ createForm.selectedUserName }}（{{ createForm.customerCode }}）
          </p>
        </div>

        <!-- 基本信息 -->
        <div class="grid grid-cols-2 gap-4">
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">快递单号</label>
            <input v-model="createForm.trackingNo" type="text" class="input-field h-10" placeholder="无则留空，系统自动生成" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">快递公司</label>
            <input v-model="createForm.carrier" type="text" class="input-field h-10" placeholder="如：顺丰、韵达" />
          </div>
        </div>

        <div class="space-y-1.5">
          <label class="text-xs font-bold text-on-surface-variant">物品名称</label>
          <input v-model="createForm.goodsName" type="text" class="input-field h-10" placeholder="如：服装、3C、日用品" />
        </div>

        <div class="space-y-1.5">
          <label class="text-xs font-bold text-on-surface-variant">备注</label>
          <textarea v-model="createForm.remark" rows="2" class="input-field resize-none" placeholder="可选备注" />
        </div>

        <div class="flex justify-end gap-3 pt-2">
          <button @click="closeCreateDialog" class="btn-secondary px-5 py-2 text-sm">取消</button>
          <button
            @click="submitCreate"
            :disabled="!createForm.userId || createSubmitting"
            class="btn-primary px-5 py-2 text-sm disabled:opacity-50"
          >
            {{ createSubmitting ? '创建中…' : '创建包裹' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'
import { parcelApi } from '@/api/parcel'
import request from '@/api/request'

const route = useRoute()
const scanRef = ref<HTMLInputElement>()
const processing = ref(false)
const result = ref<any>(null)
const records = ref<any[]>([])
const operationLogs = ref<Array<{ id: number; title: string; detail: string }>>([])
const workMode = ref<'manual' | 'device'>('manual')

const modes = [
  { label: '手工入库', value: 'manual' as const },
  { label: '机器入库（预留）', value: 'device' as const },
]

const form = ref({
  trackingNo: '',
  customerRef: '',
  receivedWeight: null as number | null,
  warehouseCode: 'WH-A1',
  shelfNo: '',
  photoNote: '',
  remark: '',
  isAbnormal: false,
  abnormalType: 'OTHER',
})

// ===== 新增弹窗状态 =====
const createDialog = ref({ show: false })
const createSubmitting = ref(false)
const userSearching = ref(false)
const userResults = ref<any[]>([])
const createForm = ref({
  userId: null as number | null,
  selectedUserName: '',
  customerCode: '',
  userKeyword: '',
  trackingNo: '',
  carrier: '',
  goodsName: '',
  remark: '',
})

function openCreateDialog() {
  createDialog.value.show = true
  createForm.value = {
    userId: null,
    selectedUserName: '',
    customerCode: '',
    userKeyword: '',
    trackingNo: '',
    carrier: '',
    goodsName: '',
    remark: '',
  }
  userResults.value = []
}

function closeCreateDialog() {
  createDialog.value.show = false
  userResults.value = []
}

async function searchUsers() {
  const keyword = createForm.value.userKeyword.trim()
  if (!keyword) {
    ElMessage.warning('请输入用户名或客户代码')
    return
  }
  userSearching.value = true
  try {
    const res = await request.get('/admin/user/list', { params: { current: 1, size: 8, keyword } })
    userResults.value = res.data?.records || []
    if (!userResults.value.length) ElMessage.info('未找到匹配客户')
  } catch {
    ElMessage.error('搜索失败，请重试')
  } finally {
    userSearching.value = false
  }
}

function selectUser(u: any) {
  createForm.value.userId = u.id
  createForm.value.selectedUserName = u.realName || u.username
  createForm.value.customerCode = u.customerCode || ''
  userResults.value = []
}

async function submitCreate() {
  if (!createForm.value.userId) {
    ElMessage.warning('请先选择客户')
    return
  }
  createSubmitting.value = true
  try {
    const res = await adminOpsApi.createPendingSign({
      userId: createForm.value.userId,
      trackingNo: createForm.value.trackingNo || undefined,
      carrier: createForm.value.carrier || undefined,
      goodsName: createForm.value.goodsName || undefined,
      remark: createForm.value.remark || undefined,
    })

    const pkg = res.data
    records.value.unshift({
      id: Date.now(),
      trackingNo: pkg?.trackingNo || createForm.value.trackingNo || '自动生成',
      customerName: createForm.value.selectedUserName,
      receivedWeight: '待称重',
      shelfNo: '待分配',
      mode: '手工新增',
      isAbnormal: false,
      time: new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }),
    })

    appendLog('包裹创建成功', `${pkg?.trackingNo || '新包裹'} → 客户：${createForm.value.selectedUserName}`)
    ElMessage.success('待签收包裹创建成功')
    closeCreateDialog()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '创建失败，请重试')
  } finally {
    createSubmitting.value = false
  }
}

// ===== 原有入库逻辑 =====
const workModeLabel = computed(() => (workMode.value === 'manual' ? '手工入库' : '机器入库'))
const recommendedShelf = computed(() => {
  const warehouse = form.value.warehouseCode || 'WH-A1'
  const seed = form.value.customerRef || form.value.trackingNo || '0'
  const total = Array.from(seed).reduce((sum, char) => sum + char.charCodeAt(0), 0)
  return `${warehouse}-${(total % 6) + 1}-${(total % 4) + 1}`
})

function appendLog(title: string, detail: string) {
  operationLogs.value.unshift({ id: Date.now() + Math.random(), title, detail })
  operationLogs.value = operationLogs.value.slice(0, 8)
}

async function handleScan() {
  if (!form.value.trackingNo.trim()) {
    ElMessage.warning('请输入快递单号')
    return
  }
  processing.value = true
  try {
    const payload = {
      trackingNo: form.value.trackingNo.trim(),
      shelfNo: form.value.shelfNo || recommendedShelf.value,
      isAbnormal: form.value.isAbnormal,
      abnormalType: form.value.isAbnormal ? form.value.abnormalType : undefined,
      abnormalRemark: form.value.remark || undefined,
    }

    const res = await parcelApi.scanInbound(payload)
    result.value = {
      trackingNo: payload.trackingNo,
      shelfNo: payload.shelfNo,
      isAbnormal: payload.isAbnormal,
      username: res.data?.username || form.value.customerRef,
      receivedWeight: form.value.receivedWeight ? `${form.value.receivedWeight}kg` : '待称重',
      customerRef: form.value.customerRef,
    }

    records.value.unshift({
      id: Date.now(),
      trackingNo: payload.trackingNo,
      customerName: res.data?.username || form.value.customerRef || '待认领',
      receivedWeight: form.value.receivedWeight ? `${form.value.receivedWeight}kg` : '待补',
      shelfNo: payload.shelfNo,
      mode: workModeLabel.value,
      isAbnormal: payload.isAbnormal,
      time: new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }),
    })

    try {
      await adminOpsApi.writeOperationLog({
        operationType: 'PACKAGE_INBOUND',
        targetType: 'PACKAGE',
        targetNo: payload.trackingNo,
        description: `入库保存，模式：${workModeLabel.value}`,
        extra: {
          warehouseCode: form.value.warehouseCode,
          shelfNo: payload.shelfNo,
          receivedWeight: form.value.receivedWeight,
          photoNote: form.value.photoNote,
        },
      })
    } catch {
      // 操作日志失败不影响主流程
    }

    appendLog('包裹入库完成', `${payload.trackingNo} -> ${payload.shelfNo}，${workModeLabel.value}`)
    ElMessage.success(payload.isAbnormal ? '异常件已入库' : '入库成功')
    form.value = {
      trackingNo: '',
      customerRef: '',
      receivedWeight: null,
      warehouseCode: form.value.warehouseCode,
      shelfNo: '',
      photoNote: '',
      remark: '',
      isAbnormal: false,
      abnormalType: 'OTHER',
    }
    await nextTick()
    scanRef.value?.focus()
  } catch (e: any) {
    const message = e?.response?.data?.message || e?.message || '入库失败'
    appendLog('入库失败', `${form.value.trackingNo}：${message}`)
    ElMessage.error(message)
  } finally {
    processing.value = false
  }
}

onMounted(async () => {
  const trackingNo = route.query.trackingNo
  if (typeof trackingNo === 'string') {
    form.value.trackingNo = trackingNo
  }
  await nextTick()
  scanRef.value?.focus()
  appendLog('页面初始化', '已加载包裹入库页，并预留设备接入与日志能力')
})
</script>
