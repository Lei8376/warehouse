<template>
  <div class="p-10 max-w-7xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">发货管理</h2>
      <p class="page-subtitle">为已称重的打包订单分配国际运单号，完成出库</p>
    </header>

    <div class="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">

      <!-- 左：分配发货表单 -->
      <div class="lg:col-span-7 space-y-6">
        <div class="card space-y-5">
          <div class="section-label"><h3 class="section-title">分配发货单</h3></div>

          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">
              打包订单 ID *
              <span class="text-outline font-normal ml-1">（已称重/打包中的订单）</span>
            </label>
            <div class="flex gap-3">
              <input v-model.number="form.orderId" type="number" min="1" placeholder="输入订单 ID"
                class="input-field flex-1 text-lg font-bold" />
              <button @click="lookupOrder" :disabled="!form.orderId || lookingUp"
                class="btn-secondary px-5 flex items-center gap-2 whitespace-nowrap">
                <span class="material-symbols-outlined text-sm">search</span>查询
              </button>
            </div>
          </div>

          <!-- 订单信息 -->
          <transition name="slide-up">
            <div v-if="orderInfo" class="p-4 bg-surface-container-low rounded-2xl space-y-2">
              <div class="flex items-center justify-between">
                <p class="font-bold text-on-surface">{{ orderInfo.orderNo }}</p>
                <span class="badge badge-pending">待发货</span>
              </div>
              <div class="grid grid-cols-3 gap-3 text-xs">
                <div>
                  <p class="text-outline">用户</p>
                  <p class="font-bold text-on-surface mt-0.5">{{ orderInfo.username || '—' }}</p>
                </div>
                <div>
                  <p class="text-outline">计费重</p>
                  <p class="font-bold text-primary mt-0.5">{{ orderInfo.billingWeight ? orderInfo.billingWeight + ' kg' : '—' }}</p>
                </div>
                <div>
                  <p class="text-outline">应收金额</p>
                  <p class="font-bold text-primary mt-0.5">{{ orderInfo.totalAmount ? '¥' + orderInfo.totalAmount : '—' }}</p>
                </div>
              </div>
            </div>
          </transition>

          <div class="grid grid-cols-2 gap-4">
            <div class="col-span-2 space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">
                国际运单号
                <span class="text-outline font-normal ml-1">（货满舱/中邮渠道可留空，系统自动获取）</span>
              </label>
              <input v-model="form.internationalNo" type="text"
                placeholder="留空则自动对接货满舱获取运单号"
                class="input-field" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">承运商</label>
              <input v-model="form.carrier" type="text" placeholder="如：货满舱 / DHL" class="input-field" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">预计到达日期</label>
              <input v-model="form.estimatedArrival" type="date" class="input-field" />
            </div>
          </div>

          <div class="flex gap-3">
            <button @click="handleShip" :disabled="submitting || !form.orderId"
              class="btn-primary flex-1 flex items-center justify-center gap-2 py-4">
              <span class="material-symbols-outlined text-base">local_shipping</span>
              {{ submitting ? '处理中...' : '确认发货出库' }}
            </button>
          </div>
        </div>

        <!-- 发货成功结果 -->
        <transition name="slide-up">
          <div v-if="shipResult" class="card border border-green-200">
            <div class="flex items-center gap-3 mb-4">
              <div class="w-10 h-10 bg-green-100 rounded-xl flex items-center justify-center">
                <span class="material-symbols-outlined text-green-600 icon-filled text-xl">local_shipping</span>
              </div>
              <div>
                <p class="font-bold text-on-surface">发货成功</p>
                <p class="text-xs text-outline">订单已完成出库，状态更新为「已发货」</p>
              </div>
            </div>
            <div class="p-3 bg-surface-container-low rounded-xl">
              <p class="text-[10px] text-outline mb-1">国际运单号</p>
              <p class="text-xl font-black text-primary font-mono">{{ shipResult.internationalNo || '系统生成中...' }}</p>
            </div>
          </div>
        </transition>

        <!-- 发货历史 -->
        <div class="card">
          <div class="section-label"><h3 class="section-title">今日发货记录</h3></div>
          <div v-if="records.length === 0" class="text-center py-8 text-outline text-sm">
            <span class="material-symbols-outlined text-4xl block mb-2 text-primary/30">task_alt</span>
            暂无发货记录
          </div>
          <table v-else class="data-table">
            <thead><tr><th>订单ID</th><th>国际运单号</th><th>承运商</th><th>操作时间</th></tr></thead>
            <tbody>
              <tr v-for="r in records" :key="r.orderId">
                <td class="font-bold font-mono text-sm text-on-surface">{{ r.orderId }}</td>
                <td class="font-mono text-sm text-primary">{{ r.internationalNo || '待生成' }}</td>
                <td class="text-sm text-on-surface-variant">{{ r.carrier || '—' }}</td>
                <td class="text-xs text-outline">{{ r.time }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- 右：说明 + 待发货列表 -->
      <div class="lg:col-span-5 space-y-4">
        <div class="card space-y-4">
          <h4 class="font-bold text-on-surface text-sm">自动对接说明</h4>
          <div class="space-y-2 text-xs text-on-surface-variant">
            <div class="flex items-start gap-2 p-3 bg-surface-container-low rounded-xl">
              <span class="material-symbols-outlined text-primary text-sm mt-0.5">hub</span>
              <div>
                <p class="font-bold text-on-surface">货满舱渠道</p>
                <p class="mt-0.5">留空运单号，系统自动调用货满舱 OMS 接口下单，返回服务商运单号和面单</p>
              </div>
            </div>
            <div class="flex items-start gap-2 p-3 bg-surface-container-low rounded-xl">
              <span class="material-symbols-outlined text-tertiary text-sm mt-0.5">mail</span>
              <div>
                <p class="font-bold text-on-surface">中国邮政渠道</p>
                <p class="mt-0.5">自动调用中邮 API 获取运单号</p>
              </div>
            </div>
            <div class="flex items-start gap-2 p-3 bg-surface-container-low rounded-xl">
              <span class="material-symbols-outlined text-outline text-sm mt-0.5">edit</span>
              <div>
                <p class="font-bold text-on-surface">手工渠道</p>
                <p class="mt-0.5">手动填写国际运单号后提交</p>
              </div>
            </div>
          </div>
        </div>

        <!-- 待发货订单快查 -->
        <div class="card">
          <div class="flex items-center justify-between mb-4">
            <h4 class="font-bold text-on-surface text-sm">包裹列表（打包中）</h4>
            <button @click="loadPending" class="text-xs text-primary hover:underline font-bold">刷新</button>
          </div>
          <div v-if="loadingPending" class="text-center py-6 text-outline text-sm">
            <span class="material-symbols-outlined animate-spin block mb-1">progress_activity</span>
          </div>
          <div v-else-if="pendingList.length === 0" class="text-center py-6 text-outline text-sm">
            暂无待发货包裹
          </div>
          <div v-else class="space-y-2">
            <div v-for="p in pendingList.slice(0, 8)" :key="p.id"
              class="flex items-center justify-between p-3 bg-surface-container-low rounded-xl cursor-pointer hover:bg-surface-container transition-colors"
              @click="quickFill(p)">
              <div class="min-w-0">
                <p class="font-mono text-sm font-bold text-on-surface truncate">{{ p.trackingNo }}</p>
                <p class="text-[10px] text-outline">{{ p.username }}</p>
              </div>
              <span class="badge badge-pending text-[10px] ml-2 whitespace-nowrap">打包中</span>
            </div>
            <p v-if="pendingList.length > 8" class="text-xs text-center text-outline pt-1">
              还有 {{ pendingList.length - 8 }} 件，前往包裹列表查看
            </p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'
import { adminOpsApi } from '@/api/adminOps'
import { parcelApi } from '@/api/parcel'
import request from '@/api/request'

const route = useRoute()
const submitting = ref(false)
const lookingUp = ref(false)
const loadingPending = ref(false)
const orderInfo = ref<any>(null)
const shipResult = ref<any>(null)
const records = ref<any[]>([])
const pendingList = ref<any[]>([])

const form = ref({
  orderId: null as number | null,
  internationalNo: '',
  carrier: '',
  estimatedArrival: '',
})

async function loadPending() {
  loadingPending.value = true
  try {
    // 查状态=3（PACKING 打包中）的包裹列表
    const res = await parcelApi.parcelList({ status: 40, current: 1, size: 20 })
    pendingList.value = res.data?.records || res.data?.list || []
  } catch {} finally {
    loadingPending.value = false
  }
}

async function lookupOrder() {
  if (!form.value.orderId) return
  lookingUp.value = true
  try {
    const res = await request.get(`/user/order/${form.value.orderId}`)
    orderInfo.value = res.data
  } catch {
    ElMessage.error('未找到该订单')
    orderInfo.value = null
  } finally { lookingUp.value = false }
}

function quickFill(p: any) {
  // 包裹所属订单（通过包裹找订单目前需要后端补充接口，此处给提示）
  ElMessage.info(`包裹 ${p.trackingNo} 已选中，请填写对应打包订单 ID`)
}

async function handleShip() {
  if (!form.value.orderId) { ElMessage.warning('请填写订单ID'); return }
  submitting.value = true
  try {
    await parcelApi.assignShipment({
      orderId: form.value.orderId!,
      internationalNo: form.value.internationalNo || undefined,
      carrier: form.value.carrier || undefined,
      estimatedArrival: form.value.estimatedArrival || undefined,
    })
    shipResult.value = { internationalNo: form.value.internationalNo }
    try {
      await adminOpsApi.writeOperationLog({
        operationType: 'ORDER_SHIP',
        targetType: 'ORDER',
        targetId: form.value.orderId!,
        targetNo: orderInfo.value?.orderNo,
        description: '管理员完成发货出库',
      })
    } catch {
      // 一期预留日志契约
    }
    ElMessage.success('发货成功，订单状态已更新为已发货')
    records.value.unshift({
      orderId: form.value.orderId,
      internationalNo: form.value.internationalNo || '（自动生成）',
      carrier: form.value.carrier,
      time: new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }),
    })
    form.value = { orderId: null, internationalNo: '', carrier: '', estimatedArrival: '' }
    orderInfo.value = null
    await loadPending()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '发货失败，请检查订单状态（须为打包中）')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadPending()
  const orderId = route.query.orderId
  if (typeof orderId === 'string' && orderId) {
    form.value.orderId = Number(orderId)
    if (!Number.isNaN(form.value.orderId)) {
      lookupOrder()
    }
  }
})
</script>
