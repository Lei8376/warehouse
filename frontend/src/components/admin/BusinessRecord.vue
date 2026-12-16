<template>
  <el-drawer :model-value="!!selected" @close="selected = null" append-to-body destroy-on-close
    :size="kind === 'order' ? 'min(680px, 100vw)' : 'min(560px, 100vw)'">
    <template #header>
      <button v-if="trail.length" class="text-primary" @click="trail.pop()">‹ 返回</button>
      <strong class="grow text-lg">{{ kind === 'order' ? '订单详情' : '包裹详情' }}</strong>
      <template v-if="!trail.length && rows.length > 1">
        <el-button :disabled="index <= 0" @click="selected = rows[index-1]">上一条</el-button>
        <el-button :disabled="index < 0 || index >= rows.length-1" @click="selected = rows[index+1]">下一条</el-button>
      </template>
    </template>
    <div v-if="selected" :key="path" class="business-record">
      <div class="record-lead">
        <button v-if="number" class="font-mono font-bold text-primary text-lg break-all" title="复制单号" @click="copy(number)">{{ number }} ⧉</button>
        <p>{{ record.customerName || record.username }}　{{ record.customerCode }}</p>
        <p>{{ record.statusLabel || states[record.status] || '' }}</p>
      </div>
      <p v-if="loading">正在读取详情…</p>
      <button v-if="failed" class="text-primary" @click="load">详情加载失败，点击重试</button>
      <dl class="admin-record-fields">
        <div v-for="[label,value] in fields" :key="label"><dt>{{ label }}</dt><dd>{{ value }}</dd></div>
      </dl>
      <details v-if="record.receiverAddress || record.receiverPhone" class="record-fold">
        <summary>收件资料</summary>
        <p>{{ record.receiverName }}　{{ record.receiverPhone }}</p>
        <p>{{ record.receiverAddress }} {{ record.receiverPostCode }}</p>
        <p v-if="record.receiverPassport">护照 {{ record.receiverPassport }}</p>
      </details>
      <section v-if="goodsFields.length || canShowWorkPhotos" class="record-fold">
        <h3 class="font-semibold">货物信息</h3>
        <dl v-if="goodsFields.length" class="admin-record-fields">
          <div v-for="[label,value] in goodsFields" :key="label"><dt>{{ label }}</dt><dd>{{ value }}</dd></div>
        </dl>
        <RecordPhotos v-if="canShowWorkPhotos" :kind="kind" :id="id" :number="number" />
      </section>
      <details v-if="data.items?.length" class="record-fold" :open="['PENDING_PICK','PENDING_PACK'].includes(record.status)">
        <summary>小包裹　{{ data.items.filter((x:any)=>x.pickStatus===1).length }} / {{ data.items.length }} 已拣货</summary>
        <div v-for="item in data.items" :key="item.itemId" class="py-2">
          <button class="text-primary" @click="follow(item.parcelId)">{{ item.trackingNo }}</button>
          <p v-if="item.itemWeight != null || item.pickWeight != null">入库实重 {{ kg(item.itemWeight) || '—' }}　拣货复称 {{ kg(item.pickWeight) || '—' }}</p>
          <p>{{ item.goodsName }}　{{ item.shelfNo }}　{{ item.pickStatus === 1 ? '已拣货' : '待拣货' }} {{ time(item.pickedAt) }}</p>
        </div>
      </details>
      <details v-if="data.orders?.length" class="record-fold">
        <summary>关联订单（{{ data.orders.length }}）</summary>
        <div v-for="order in data.orders" :key="order.id" class="py-2">
          <button class="text-primary" @click="follow(order.id)">{{ order.orderNo }}</button>
          <p v-if="order.packTime">打包 {{ time(order.packTime) }}</p>
          <p v-if="order.quoteTime">报价 {{ time(order.quoteTime) }}</p>
          <p v-if="order.payTime">付款 {{ time(order.payTime) }}</p>
          <p v-if="order.shipTime">发货 {{ time(order.shipTime) }}</p>
        </div>
      </details>
      <details v-if="data.boxes?.length" class="record-fold" :open="record.status === 'PENDING_QUOTE'">
        <summary>成品箱（{{ data.boxes.length }}）</summary>
        <div v-for="box in data.boxes" :key="box.boxNo" class="py-2">
          <button class="text-primary" title="复制箱号" @click="copy(box.boxNo)">{{ box.boxNo }} ⧉</button>
          <p v-if="box.actualWeight != null || box.sealedWeight != null">实重 {{ kg(box.actualWeight ?? box.sealedWeight) }}　计费重 {{ kg(box.billingWeight) || '—' }}</p>
          <p v-if="box.lengthCm">尺寸 {{ box.lengthCm }} × {{ box.widthCm }} × {{ box.heightCm }} cm</p>
          <p v-if="box.carrierTrackNo">运单 {{ box.carrierTrackNo }}　{{ time(box.dispatchedAt) }}</p>
        </div>
      </details>
      <details v-if="quoted && (data.boxes?.length || data.fees?.length)" class="record-fold">
        <summary>费用明细</summary>
        <div v-for="box in data.boxes" :key="box.boxNo">
          <strong>{{ box.boxNo }}</strong>
          <p v-for="(label,key) in charges" :key="key">{{ label }}　{{ money(box[key]) || '—' }}</p>
        </div>
        <p v-for="fee in data.fees" :key="fee.id">{{ fee.feeName || fee.feeType }}　{{ money(fee.amount) }}</p>
      </details>
      <details v-if="data.declaration?.items?.length" class="record-fold">
        <summary>商品申报（{{ data.declaration.items.length }}）</summary>
        <div v-for="(item,i) in data.declaration.items" :key="i" class="py-2">
          <strong>{{ item.cnName }} / {{ item.enName }} × {{ item.quantity }}</strong>
          <p>申报单价 {{ item.unitPrice }} {{ data.declaration.invoiceCurrencyCode }}　出口单价 {{ item.declaredUnitPrice }} {{ data.declaration.declaredInvoiceCurrencyCode }}</p>
          <p>{{ item.boxNo }}　{{ item.brand }}　{{ item.material }}　{{ item.hsCode }}</p>
        </div>
      </details>
      <RecordHistory :kind="kind" :id="id" />
    </div>
    <template v-if="!trail.length && selected && $slots.default" #footer><slot :row="selected"/></template>
  </el-drawer>
</template>
<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/api/request'
import RecordPhotos from './RecordPhotos.vue'
import RecordHistory from './RecordHistory.vue'
const props = defineProps<{type:'order'|'parcel'; rows:any[]}>()
const selected = defineModel<any>()
const trail = ref<number[]>([])
const data = ref<any>({})
const loading = ref(false)
const failed = ref(false)
const index = computed(()=>props.rows.findIndex(row=>row.id === selected.value?.id))
const kind = computed(()=>trail.value.length % 2 ? (props.type === 'order' ? 'parcel' : 'order') : props.type)
const id = computed(()=>trail.value.at(-1) ?? selected.value?.id)
const path = computed(()=>'/admin/ops/records/'+kind.value+'/'+id.value)
const record = computed(()=>data.value.record ?? (trail.value.length ? {} : selected.value ?? {}))
const quoted = computed(() => kind.value === 'order'
  && !['PENDING_PICK', 'PENDING_PACK', 'PENDING_QUOTE'].includes(record.value.status) && (
  record.value.quoteStatus === 1 || Boolean(record.value.quoteTime)
  || ['PENDING_PAY', 'PENDING_CONFIRM', 'PENDING_SHIP', 'SHIPPED', 'COMPLETED'].includes(record.value.status)
))
const paid = computed(() => quoted.value && (
  Boolean(record.value.payTime) || record.value.paymentStatus === 1 || record.value.payStatus === 1 || Number(record.value.paidAmount) > 0
))
const canShowWorkPhotos = computed(() => {
  if (kind.value === 'parcel') return Boolean(record.value.outboundTime)
  return Boolean(record.value.packTime || record.value.pickTime
    || data.value.boxes?.length || data.value.items?.some((item: any) => item.pickStatus === 1))
})
const number = computed(()=>record.value.orderNo || record.value.trackingNo)
const states:Record<string,string> = {PENDING_PICK:'待拣货',PENDING_PACK:'待合包',PENDING_QUOTE:'待报价',PENDING_PAY:'待支付',PENDING_CONFIRM:'待确认到账',PENDING_SHIP:'待发货',SHIPPED:'已发货',COMPLETED:'已完成',CANCELLED:'已取消',REFUNDING:'退款中',REFUNDED:'退款完成',OUTBOUND:'已出库'}
const charges = {routeFee:'运费',boxFee:'箱费',operationFee:'打包服务费',insuranceFee:'保险费',customFee:'其他费用'}
const time = (value?:string)=>value?.replace('T',' ').slice(0,19)
const money = (value?:number)=>value == null ? '' : '¥'+Number(value).toFixed(2)
const kg = (value?:number)=>value == null ? '' : Number(value)+' kg'
const goodsFields = computed(()=>{
  const r = record.value
  return [
    ['入库实重',kg(r.receivedWeight)],['拣货复称',kg(data.value.pickWeight)],['预报重量',kg(r.forecastWeight)],
    ['包裹尺寸',data.value.lengthCm && data.value.widthCm && data.value.heightCm ? [data.value.lengthCm,data.value.widthCm,data.value.heightCm].join(' × ')+' cm' : ''],
    ['成品实重',kg(data.value.actualWeight)],['计费重',kg(r.billingWeight)],['体积重',kg(data.value.volumeWeight)],
    ['商品名称',r.goodsName || r.chineseName],
  ].filter(([,value])=>value != null && value !== '')
})
const fields = computed(()=>{
  const r = record.value
  return [
    ['仓库',r.warehouseCode],['当前库位',r.shelfNo],['指定库位',r.preferredSlotCode],['系统包裹号',r.systemNo],
    ['问题说明',r.isAbnormal === 1 ? r.abnormalRemark || r.abnormalType : ''],
    ['预报时间',time(r.reportedAt)],['首次入库',data.value.firstInbound !== r.inTime ? time(data.value.firstInbound) : ''],['入库时间',time(r.inTime)],['在库天数',data.value.days],
    ['下架 / 拣出时间',time(r.outboundTime)],['提交时间',time(r.createdAt)],['运输线路',r.channelName],
    ['目的地',r.receiverCountry],['收件人',r.receiverName],['打包时间',time(r.packTime)],['报价时间',time(r.quoteTime)],
    ['客户应付',quoted.value ? money(r.payableAmount) : ''],['实收金额',paid.value ? money(r.paidAmount) : ''],['付款时间',time(r.payTime)],
    ['发货时间',time(r.shipTime)],['国际物流单号',r.internationalNo],['服务商单号',r.providerWaybillNo],
    ['渠道单号',r.channelWaybillNo],['货满舱单号',r.huomcWaybillNo],['客户备注',r.customerRemark || r.remark],
    ['内部备注',r.internalRemark || r.adminRemark],['报价备注',r.quoteRemark]
  ].filter(([,value])=>value != null && value !== '')
})
function follow(target:number) {
  if (!target) return
  const previous = trail.value.at(-2) ?? selected.value.id
  if (trail.value.length && target === previous) trail.value.pop()
  else trail.value.push(target)
}
async function copy(value:string) {
  try { await navigator.clipboard.writeText(value); ElMessage.success('已复制') }
  catch { ElMessage.warning('复制失败，请手动复制') }
}
let version = 0
async function load() {
  const current = ++version
  data.value = {}
  failed.value = false
  if (!id.value) return
  loading.value = true
  try {
    const res = await request.get(path.value)
    if (version === current) data.value = res.data
  } catch { if (version === current) failed.value = true }
  finally { if (version === current) loading.value = false }
}
watch(selected,()=>{ trail.value = [] })
watch(path,load,{immediate:true})
</script>
<style scoped>
.business-record { color:#17212e; font-size:15px; line-height:1.65; overflow-wrap:anywhere }
.record-lead { padding:16px; border-radius:10px; background:#eef5ff; }
</style>
