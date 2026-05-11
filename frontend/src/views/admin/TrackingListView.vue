<template>
  <div class="p-8 max-w-7xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">运单轨迹</h2>
      <button @click="batchSync" :disabled="syncing"
        class="btn-secondary flex items-center gap-2 ml-auto">
        <span :class="['material-symbols-outlined text-base', syncing ? 'animate-spin' : '']">sync</span>
        {{ syncing ? '同步中...' : '全量同步轨迹' }}
      </button>
    </header>

    <!-- 搜索 -->
    <div class="bg-surface-container-lowest rounded-2xl p-4 mb-5 flex gap-3 shadow-card">
      <input v-model="query.keyword" @keyup.enter="loadList" type="text"
        placeholder="输入订单号、运单号..." class="input-field h-9 text-sm flex-1" />
      <button @click="loadList" class="btn-primary h-9 px-6">搜索</button>
      <button @click="query.keyword=''; loadList()" class="btn-secondary h-9 px-4">重置</button>
    </div>

    <!-- 状态 Tab（对齐维斯特诺截图） -->
    <div class="flex flex-wrap gap-2 mb-5">
      <button v-for="tab in trackTabs" :key="tab.value ?? 'all'"
        @click="query.trackStatus = tab.value; query.current = 1; loadList()"
        :class="['px-4 py-2 rounded-xl text-sm font-bold transition-all',
          query.trackStatus === tab.value
            ? 'bg-primary text-white shadow-primary-sm'
            : 'bg-surface-container text-on-surface-variant hover:bg-surface-container-high']">
        {{ tab.label }}
        <span class="text-[10px] ml-1 opacity-70">{{ tab.count !== undefined ? tab.count : '' }}</span>
      </button>
      <div class="flex gap-2 ml-auto">
        <button class="btn-ghost h-9 px-3 flex items-center gap-1 text-sm">
          <span class="material-symbols-outlined text-sm">upload</span>上传签收凭证
        </button>
        <button class="btn-ghost h-9 px-3 flex items-center gap-1 text-sm">
          <span class="material-symbols-outlined text-sm">download</span>导出
        </button>
      </div>
    </div>

    <!-- 批量操作 -->
    <div class="flex gap-3 mb-3 text-xs">
      <button class="font-bold text-outline hover:text-primary">自定义标识</button>
      <button class="font-bold text-outline hover:text-primary">新增轨迹</button>
      <button class="font-bold text-error hover:underline">删除轨迹</button>
      <button class="font-bold text-outline hover:text-primary">编辑查件代码</button>
      <button class="font-bold text-outline hover:text-primary">转为异常件</button>
      <button class="font-bold text-outline hover:text-primary">取消异常原因</button>
      <button class="font-bold text-outline hover:text-primary">快速复制</button>
    </div>

    <!-- 轨迹列表 -->
    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-x-auto">
      <table class="data-table min-w-[900px]">
        <thead>
          <tr>
            <th class="w-8"><input type="checkbox" class="rounded" /></th>
            <th>客户单号</th>
            <th>服务商单号</th>
            <th>客户名称</th>
            <th>最新轨迹</th>
            <th>状态</th>
            <th>服务商</th>
            <th>重量/材积</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="9" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined animate-spin text-3xl block mx-auto mb-2">progress_activity</span>
            </td>
          </tr>
          <tr v-else-if="list.length === 0">
            <td colspan="9" class="text-center py-16">
              <span class="material-symbols-outlined text-5xl block mx-auto mb-3 text-primary/20">local_shipping</span>
              <p class="text-outline text-sm">暂无轨迹数据</p>
              <p class="text-outline text-xs mt-1">已发货订单的轨迹将自动同步显示</p>
            </td>
          </tr>
          <tr v-for="t in list" :key="t.orderId">
            <td><input type="checkbox" class="rounded" /></td>
            <td>
              <p class="font-mono text-sm font-bold text-primary cursor-pointer hover:underline" @click="openDetail(t)">
                {{ t.orderNo }}
              </p>
            </td>
            <td>
              <p v-if="t.internationalNo" class="font-mono text-xs text-on-surface">{{ t.internationalNo }}</p>
              <p v-if="t.shipperHawbCode" class="font-mono text-[10px] text-outline">{{ t.shipperHawbCode }}</p>
              <p v-if="!t.internationalNo && !t.shipperHawbCode" class="text-outline text-xs">—</p>
            </td>
            <td class="text-sm text-on-surface-variant">{{ t.username || '—' }}</td>
            <td>
              <p v-if="latestEvent(t)" class="text-xs text-on-surface">{{ latestEvent(t)?.trackContent }}</p>
              <p v-if="latestEvent(t)" class="text-[10px] text-outline">{{ formatDate(latestEvent(t)?.trackTime) }}</p>
              <p v-else class="text-outline text-xs">暂无轨迹</p>
            </td>
            <td>
              <span :class="['badge', trackStatusBadge(latestEvent(t)?.trackStatusCode)]">
                {{ latestEvent(t)?.trackStatus || trackTabLabel(query.trackStatus) || '未知' }}
              </span>
            </td>
            <td class="text-sm text-on-surface-variant">{{ t.carrier || '货满舱' }}</td>
            <td class="text-xs text-outline">{{ t.weight || '—' }}</td>
            <td>
              <div class="flex items-center gap-1">
                <button @click="syncOne(t)" :disabled="t.syncing"
                  class="text-xs font-bold text-primary hover:bg-primary/8 px-2.5 py-1.5 rounded-lg transition-colors">
                  <span :class="['material-symbols-outlined text-sm', t.syncing ? 'animate-spin' : '']">sync</span>
                </button>
                <button @click="openDetail(t)"
                  class="text-xs font-bold text-outline hover:text-on-surface hover:bg-surface-container px-2.5 py-1.5 rounded-lg transition-colors">
                  详情
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
      <!-- 分页 -->
      <div class="flex items-center justify-between px-5 py-4 border-t border-surface-container-low">
        <p class="text-xs text-outline">共 {{ total }} 条轨迹</p>
        <div class="flex items-center gap-1">
          <button @click="changePage(query.current-1)" :disabled="query.current<=1"
            class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30">
            <span class="material-symbols-outlined text-sm">chevron_left</span>
          </button>
          <span class="text-sm font-bold text-on-surface px-2">{{ query.current }} / {{ Math.ceil(total/query.size)||1 }}</span>
          <button @click="changePage(query.current+1)" :disabled="query.current*query.size>=total"
            class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30">
            <span class="material-symbols-outlined text-sm">chevron_right</span>
          </button>
        </div>
      </div>
    </div>

    <!-- 轨迹详情抽屉 -->
    <div v-if="detailDrawer" class="fixed inset-0 z-50 flex">
      <div class="flex-1 bg-black/30" @click="detailDrawer=false"></div>
      <div class="w-full max-w-md bg-surface-container-lowest shadow-primary-md overflow-y-auto">
        <div class="p-6 border-b border-surface-container-low flex items-center justify-between sticky top-0 bg-surface-container-lowest">
          <div>
            <h3 class="font-bold text-on-surface">轨迹详情</h3>
            <p class="text-xs text-outline font-mono">{{ selectedTracking?.orderNo }}</p>
          </div>
          <button @click="detailDrawer=false" class="text-outline hover:text-on-surface">
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>
        <div v-if="selectedTracking" class="p-6">
          <div class="flex items-center gap-3 mb-5">
            <button @click="syncOne(selectedTracking)" :disabled="selectedTracking.syncing"
              class="btn-secondary flex items-center gap-2 text-sm">
              <span :class="['material-symbols-outlined text-sm', selectedTracking.syncing ? 'animate-spin':'']">sync</span>
              同步最新轨迹
            </button>
            <p class="text-xs text-outline">最后同步：{{ formatDate(selectedTracking.trackSyncedAt) || '未同步' }}</p>
          </div>
          <!-- 轨迹时间线 -->
          <div v-if="selectedTracking.trackList?.length" class="space-y-0">
            <div v-for="(ev, idx) in selectedTracking.trackList" :key="idx"
              class="relative flex gap-4 pb-5">
              <div class="flex flex-col items-center">
                <div :class="['w-3 h-3 rounded-full flex-shrink-0 mt-0.5', idx===0 ? 'bg-primary' : 'bg-surface-container-high border-2 border-outline-variant']"></div>
                <div v-if="(idx as number) < ((selectedTracking.trackList as any[]).length - 1)" class="w-0.5 bg-outline-variant/30 flex-1 mt-1"></div>
              </div>
              <div class="flex-1 min-w-0 pb-1">
                <p :class="['text-sm font-bold', idx===0 ? 'text-primary' : 'text-on-surface']">{{ ev.trackContent }}</p>
                <p v-if="ev.trackArea" class="text-xs text-outline mt-0.5">{{ ev.trackArea }}</p>
                <p class="text-[10px] text-outline mt-1">{{ formatDate(ev.trackTime) }}</p>
              </div>
            </div>
          </div>
          <div v-else class="text-center py-8 text-outline text-sm">
            <span class="material-symbols-outlined text-3xl block mb-2 text-primary/20">timeline</span>
            暂无轨迹记录，请点击"同步最新轨迹"
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/api/request'

const loading = ref(false)
const syncing = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const detailDrawer = ref(false)
const selectedTracking = ref<any>(null)

const query = ref({ keyword: '', trackStatus: undefined as string | undefined, current: 1, size: 20 })

const trackTabs: Array<{ label: string; value: string | undefined; count?: number }> = [
  { label: '全部', value: undefined, count: 483 },
  { label: '未发运', value: 'NOT_SHIPPED', count: 46 },
  { label: '运输中', value: 'IN_TRANSIT', count: 109 },
  { label: '清关中', value: 'CUSTOMS', count: 0 },
  { label: '清关完成', value: 'CUSTOMS_DONE', count: 11 },
  { label: '清关异常', value: 'CUSTOMS_ABNORMAL', count: 0 },
  { label: '目的地转运', value: 'DEST_TRANSIT', count: 0 },
  { label: '派送中', value: 'DELIVERING', count: 4 },
  { label: '派送异常', value: 'DELIVERY_ABNORMAL', count: 1 },
  { label: '签收结案', value: 'SIGNED', count: 312 },
]

async function loadList() {
  loading.value = true
  try {
    // 轨迹是按订单来的，先获取已发货的订单列表，再挂载轨迹数据
    const res = await request.get('/admin/wms/parcels', {
      params: { status: 50, current: query.value.current, size: query.value.size, keyword: query.value.keyword || undefined }
    })
    const records = res.data?.records || res.data?.list || []
    list.value = records.map((p: any) => ({ ...p, trackList: [], syncing: false }))
    total.value = res.data?.total || 0
  } catch (e: any) {
    ElMessage.error('加载失败')
  } finally { loading.value = false }
}

function latestEvent(t: any) { return t.trackList?.[0] ?? null }
function trackTabLabel(v: string | undefined) {
  const m: Record<string, string> = { IN_TRANSIT: '运输中', SIGNED: '已签收', CUSTOMS: '清关中', CUSTOMS_DONE: '清关完成' }
  return v ? m[v] : undefined
}
function trackStatusBadge(code: string | undefined) {
  if (!code) return 'badge-grey'
  if (code === 'SIGNED') return 'badge-success'
  if (code?.includes('ABNORMAL')) return 'badge-error'
  if (code === 'DELIVERING') return 'badge-active'
  return 'badge-pending'
}

function changePage(p: number) { query.value.current = p; loadList() }

async function syncOne(t: any) {
  t.syncing = true
  try {
    const res = await request.post(`/admin/tracking/${t.id}/sync`)
    t.trackList = res.data?.trackList || []
    t.trackSyncedAt = res.data?.trackSyncedAt
    if (selectedTracking.value?.id === t.id) {
      selectedTracking.value = { ...t }
    }
    ElMessage.success('轨迹同步成功')
  } catch { ElMessage.error('同步失败') } finally { t.syncing = false }
}

async function batchSync() {
  syncing.value = true
  try {
    await request.post('/admin/tracking/batch-sync')
    ElMessage.success('全量轨迹同步已触发，稍后自动更新')
    await loadList()
  } catch { ElMessage.error('同步失败') } finally { syncing.value = false }
}

async function openDetail(t: any) {
  selectedTracking.value = { ...t }
  detailDrawer.value = true
    if (!t.trackList?.length && t.id as unknown) {
    t.syncing = true
    try {
      const res = await request.get(`/admin/tracking/${t.id}`)
      selectedTracking.value = { ...selectedTracking.value, ...res.data }
      t.trackList = res.data?.trackList || []
    } catch {} finally { t.syncing = false }
  }
}

function formatDate(d: any) {
  if (!d) return ''
  return new Date(d).toLocaleString('zh-CN', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}

onMounted(loadList)
</script>
