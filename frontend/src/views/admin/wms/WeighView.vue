<template>
  <div class="p-10 max-w-7xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">称重出库</h2>
      <p class="page-subtitle">输入订单号和尺寸重量，系统自动生成计费快照</p>
    </header>

    <div class="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
      <div class="lg:col-span-8 space-y-6">

        <!-- 称重表单 -->
        <div class="card space-y-6">
          <div class="section-label"><h3 class="section-title">称重数据录入</h3></div>

          <!-- 订单ID输入 -->
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">
              打包订单 ID *
              <span class="text-outline font-normal ml-2">（用户下单后生成，在包裹列表或订单列表中查找）</span>
            </label>
            <div class="flex gap-3">
              <input v-model.number="form.orderId" type="number" min="1" placeholder="请输入订单 ID"
                class="input-field flex-1 text-lg font-bold" />
              <button @click="lookupOrder" :disabled="!form.orderId || lookingUp"
                class="btn-secondary px-5 flex items-center gap-2 whitespace-nowrap">
                <span class="material-symbols-outlined text-sm">search</span>
                查询订单
              </button>
            </div>
          </div>

          <!-- 订单信息预览 -->
          <transition name="slide-up">
            <div v-if="orderInfo" class="p-4 bg-primary/5 rounded-2xl border border-primary/10">
              <div class="grid grid-cols-2 md:grid-cols-4 gap-3 text-sm">
                <div>
                  <p class="text-[10px] text-outline mb-0.5">订单号</p>
                  <p class="font-bold text-on-surface font-mono">{{ orderInfo.orderNo }}</p>
                </div>
                <div>
                  <p class="text-[10px] text-outline mb-0.5">用户</p>
                  <p class="font-bold text-on-surface">{{ orderInfo.username || '—' }}</p>
                </div>
                <div>
                  <p class="text-[10px] text-outline mb-0.5">渠道</p>
                  <p class="font-bold text-on-surface">{{ orderInfo.channelName || '—' }}</p>
                </div>
                <div>
                  <p class="text-[10px] text-outline mb-0.5">状态</p>
                  <span class="badge badge-active text-xs">已支付</span>
                </div>
              </div>
            </div>
          </transition>

          <!-- 重量尺寸 -->
          <div class="grid grid-cols-2 md:grid-cols-4 gap-4">
            <div class="col-span-2 md:col-span-4 space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">实际重量 (kg) *</label>
              <input v-model.number="form.actualWeight" type="number" step="0.01" min="0.01"
                placeholder="0.00" class="input-field text-2xl font-black" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">长 (cm)</label>
              <input v-model.number="form.lengthCm" type="number" min="1" placeholder="0" class="input-field" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">宽 (cm)</label>
              <input v-model.number="form.widthCm" type="number" min="1" placeholder="0" class="input-field" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">高 (cm)</label>
              <input v-model.number="form.heightCm" type="number" min="1" placeholder="0" class="input-field" />
            </div>
            <div v-if="volumeWeight" class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">体积重 (kg)</label>
              <div class="input-field flex items-center text-secondary font-bold">
                {{ volumeWeight }}
              </div>
            </div>
          </div>

          <!-- 计费重预览 -->
          <div v-if="billingWeightPreview" class="p-4 bg-secondary-container/20 rounded-2xl flex items-center justify-between">
            <div>
              <p class="text-xs text-on-secondary-container font-bold">预计计费重</p>
              <p class="text-xs text-outline mt-0.5">取实重与体积重中的较大值</p>
            </div>
            <p class="text-3xl font-black text-secondary">{{ billingWeightPreview }} <span class="text-base font-normal">kg</span></p>
          </div>

          <button @click="handleWeigh" :disabled="submitting || !form.orderId || !form.actualWeight"
            class="btn-primary w-full flex items-center justify-center gap-2 py-4">
            <span class="material-symbols-outlined text-base">scale</span>
            {{ submitting ? '处理中...' : '确认称重 · 生成计费快照' }}
          </button>
        </div>

        <!-- 称重结果 -->
        <transition name="slide-up">
          <div v-if="weighResult" class="card space-y-4">
            <div class="flex items-center gap-3">
              <div class="w-10 h-10 bg-green-100 rounded-xl flex items-center justify-center">
                <span class="material-symbols-outlined text-green-600 icon-filled">check_circle</span>
              </div>
              <div>
                <p class="font-bold text-on-surface">计费快照已生成</p>
                <p class="text-xs text-outline">订单号：{{ weighResult.orderNo }}</p>
              </div>
            </div>
            <div class="grid grid-cols-2 md:grid-cols-4 gap-3">
              <div class="p-3 bg-surface-container-low rounded-xl text-center">
                <p class="text-[10px] text-outline mb-1">实际重量</p>
                <p class="font-bold text-on-surface">{{ weighResult.actualWeight }} kg</p>
              </div>
              <div class="p-3 bg-surface-container-low rounded-xl text-center">
                <p class="text-[10px] text-outline mb-1">计费重</p>
                <p class="font-black text-primary">{{ weighResult.billingWeight }} kg</p>
              </div>
              <div class="p-3 bg-surface-container-low rounded-xl text-center">
                <p class="text-[10px] text-outline mb-1">底价运费</p>
                <p class="font-bold text-on-surface">¥{{ weighResult.baseFreight }}</p>
              </div>
              <div class="p-3 bg-primary/5 rounded-xl text-center border border-primary/10">
                <p class="text-[10px] text-primary mb-1 font-bold">应收总额</p>
                <p class="font-black text-primary text-lg">¥{{ weighResult.totalAmount }}</p>
              </div>
            </div>
            <div v-if="weighResult.agentMarkup > 0" class="text-xs text-outline">
              货代加价：¥{{ weighResult.agentMarkup }}
              <span v-if="weighResult.valueAddedFee > 0"> · 增值服务：¥{{ weighResult.valueAddedFee }}</span>
            </div>
            <div class="p-3 bg-surface-container-low rounded-xl text-xs text-on-surface-variant">
              快照已锁定，费用不可更改。下一步：前往
              <router-link to="/admin/shipment" class="text-primary font-bold hover:underline">发货管理</router-link>
              为此订单分配运单号完成出库。
            </div>
          </div>
        </transition>

        <!-- 最近称重记录 -->
        <div class="card">
          <div class="section-label"><h3 class="section-title">最近称重记录</h3></div>
          <div v-if="records.length === 0" class="text-center py-8 text-outline text-sm">暂无记录</div>
          <table v-else class="data-table">
            <thead><tr><th>订单号</th><th>实重</th><th>计费重</th><th>总金额</th><th>时间</th></tr></thead>
            <tbody>
              <tr v-for="r in records" :key="r.orderId">
                <td class="font-mono text-sm font-bold">{{ r.orderNo }}</td>
                <td class="text-sm">{{ r.actualWeight }} kg</td>
                <td class="font-bold text-primary text-sm">{{ r.billingWeight }} kg</td>
                <td class="font-bold text-primary">¥{{ r.totalAmount }}</td>
                <td class="text-xs text-outline">{{ r.time }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- 右侧：公式说明 -->
      <div class="lg:col-span-4 space-y-4">
        <div class="card space-y-4">
          <h4 class="font-bold text-on-surface text-sm">体积重计算</h4>
          <div class="bg-surface-container-low rounded-2xl p-4 font-mono text-sm text-on-surface-variant space-y-1">
            <p>体积重 = L × W × H / 6000</p>
            <p class="text-outline text-xs mt-2">L / W / H 单位均为 cm，结果单位 kg</p>
          </div>
          <div v-if="form.actualWeight || volumeWeight" class="mt-4 p-4 bg-primary/5 rounded-2xl">
            <p class="text-xs text-outline mb-1">最终计费重（取大值）</p>
            <p class="text-3xl font-black text-primary">
              {{ billingWeightPreview || '—' }}
              <span v-if="billingWeightPreview" class="text-base font-normal text-outline">kg</span>
            </p>
          </div>
        </div>

        <div class="card space-y-3">
          <h4 class="font-bold text-on-surface text-sm">前置条件</h4>
          <div class="space-y-2 text-xs text-on-surface-variant">
            <div class="flex items-start gap-2">
              <span class="material-symbols-outlined text-green-500 text-sm mt-0.5">check_circle</span>
              <p>用户包裹已扫码入库</p>
            </div>
            <div class="flex items-start gap-2">
              <span class="material-symbols-outlined text-green-500 text-sm mt-0.5">check_circle</span>
              <p>用户已创建打包订单并完成支付</p>
            </div>
            <div class="flex items-start gap-2">
              <span class="material-symbols-outlined text-primary text-sm mt-0.5">arrow_forward</span>
              <p>称重后状态变为「打包中」，等待发货</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'
import { adminOpsApi } from '@/api/adminOps'
import { parcelApi } from '@/api/parcel'
import request from '@/api/request'

const route = useRoute()
const submitting = ref(false)
const lookingUp = ref(false)
const orderInfo = ref<any>(null)
const weighResult = ref<any>(null)
const records = ref<any[]>([])

const form = ref({
  orderId: null as number | null,
  actualWeight: null as number | null,
  lengthCm: null as number | null,
  widthCm: null as number | null,
  heightCm: null as number | null,
})

const volumeWeight = computed(() => {
  const { lengthCm, widthCm, heightCm } = form.value
  if (lengthCm && widthCm && heightCm) {
    return (lengthCm * widthCm * heightCm / 6000).toFixed(3)
  }
  return null
})

const billingWeightPreview = computed(() => {
  const actual = form.value.actualWeight
  const vol = volumeWeight.value ? Number(volumeWeight.value) : 0
  if (!actual) return null
  return Math.max(actual, vol).toFixed(3)
})

async function lookupOrder() {
  if (!form.value.orderId) return
  lookingUp.value = true
  try {
    const res = await request.get(`/user/order/${form.value.orderId}`)
    orderInfo.value = res.data
  } catch {
    ElMessage.error('未找到该订单，请确认订单ID是否正确')
    orderInfo.value = null
  } finally {
    lookingUp.value = false
  }
}

async function handleWeigh() {
  if (!form.value.orderId) { ElMessage.warning('请填写订单ID'); return }
  if (!form.value.actualWeight) { ElMessage.warning('请填写实际重量'); return }
  if (!form.value.lengthCm || !form.value.widthCm || !form.value.heightCm) {
    ElMessage.warning('请填写包裹尺寸（长宽高）')
    return
  }
  submitting.value = true
  try {
    const res = await parcelApi.weighAndBill({
      orderId: form.value.orderId!,
      actualWeight: form.value.actualWeight!,
      lengthCm: form.value.lengthCm!,
      widthCm: form.value.widthCm!,
      heightCm: form.value.heightCm!,
    })
    weighResult.value = res.data
    try {
      await adminOpsApi.writeOperationLog({
        operationType: 'ORDER_WEIGH',
        targetType: 'ORDER',
        targetId: form.value.orderId!,
        targetNo: weighResult.value?.orderNo,
        description: '管理员完成称重并生成计费快照',
      })
    } catch {
      // 一期预留日志契约
    }
    ElMessage.success('称重成功，计费快照已生成')
    records.value.unshift({
      orderId: form.value.orderId,
      orderNo: res.data?.orderNo || `#${form.value.orderId}`,
      actualWeight: form.value.actualWeight,
      billingWeight: res.data?.billingWeight,
      totalAmount: res.data?.totalAmount,
      time: new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }),
    })
    // 重置表单
    form.value = { orderId: null, actualWeight: null, lengthCm: null, widthCm: null, heightCm: null }
    orderInfo.value = null
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '称重失败，请检查订单状态')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  const orderId = route.query.orderId
  if (typeof orderId === 'string' && orderId) {
    form.value.orderId = Number(orderId)
    if (!Number.isNaN(form.value.orderId)) {
      lookupOrder()
    }
  }
})
</script>
