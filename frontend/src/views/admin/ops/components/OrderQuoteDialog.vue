<template>
  <el-dialog :model-value="visible" width="90vw" @close="emit('update:visible', false)" destroy-on-close>
    <template #header>
      <span class="font-bold">订单报价：{{ detail?.orderNo || '-' }}</span>
    </template>
    <div class="space-y-4 overflow-y-auto" style="max-height: calc(100vh - 160px);">
      <template v-if="loading">
        <div class="py-20 text-center">加载报价信息中...</div>
      </template>
      <template v-else-if="detail">
      <section class="bg-surface-container rounded-xl p-3">
        <p class="text-sm font-bold mb-2">收货信息</p>
        <div class="grid grid-cols-2 gap-2 text-sm">
          <p>姓名：{{ detail?.receiverName || '-' }}</p>
          <p>电话：{{ detail?.receiverPhone || '-' }}</p>
          <p>邮编：{{ detail?.receiverPostCode || '-' }}</p>
          <p>护照：{{ detail?.receiverPassport || '-' }}</p>
          <p class="col-span-2">地址：{{ detail?.receiverAddress || '-' }}</p>
        </div>
      </section>

      <section>
        <p class="text-sm font-bold mb-2">包裹信息</p>
        <el-table :data="detail?.items || []" border :summary-method="packageSummary" show-summary>
          <el-table-column prop="trackingNo" label="包裹单号" min-width="160" />
          <el-table-column prop="shelfNo" label="货位" min-width="100" />
          <el-table-column label="入库时间" min-width="160">
            <template #default="{ row }">{{ formatDate(row.inboundTime) }}</template>
          </el-table-column>
          <el-table-column prop="inboundDays" label="入库天数" min-width="100" />
          <el-table-column prop="inspectionStatus" label="验货状态" min-width="100" />
          <el-table-column prop="inspectionInfo" label="验货信息" min-width="120" />
          <el-table-column prop="storageBillingDays" label="仓储计费" min-width="100" />
          <el-table-column prop="storageFee" label="仓储费用" min-width="100">
            <template #default="{ row }">{{ money(row.storageFee) }}</template>
          </el-table-column>
        </el-table>
      </section>

      <section>
        <div class="flex items-center justify-between mb-2">
          <p class="text-sm font-bold">打包信息</p>
          <el-button size="small" @click="addBox">添加件包</el-button>
        </div>
        <el-radio-group v-model="billingMethod" class="mb-2">
          <el-radio-button label="PACKAGE">件包计费</el-radio-button>
          <el-radio-button label="ORDER">订单计费</el-radio-button>
        </el-radio-group>
        <el-table :data="detail?.boxes || []" border>
          <el-table-column prop="boxNo" label="打包单号" min-width="120" />
          <el-table-column prop="actualWeight" label="实重(kg)" min-width="90" />
          <el-table-column prop="weight" label="重量(kg)" min-width="90" />
          <el-table-column prop="volumeM3" label="体积(m³)" min-width="90" />
          <el-table-column prop="volumeWeight" label="体积重(kg)" min-width="100" />
          <el-table-column prop="billingWeight" label="计费重(kg)" min-width="100" />
          <el-table-column prop="density" label="密度" min-width="90" />
          <el-table-column prop="routeName" label="路线名称" min-width="120" />
          <el-table-column prop="serviceOption" label="服务选项" min-width="100" />
          <el-table-column prop="customFee" label="自定义费用" min-width="100" />
          <el-table-column prop="routeFee" label="路线费用" min-width="100" />
          <el-table-column prop="operationFee" label="操作费" min-width="90" />
          <el-table-column prop="boxFee" label="箱子费" min-width="90" />
          <el-table-column prop="totalAmount" label="件包总价" min-width="100" />
          <el-table-column label="操作" min-width="80" fixed="right">
            <template #default="{ $index }">
              <el-button size="small" @click="editBox($index)">修改</el-button>
            </template>
          </el-table-column>
        </el-table>
      </section>

      <section class="space-y-2">
        <p class="text-sm font-bold">报价信息</p>
        <div class="grid grid-cols-4 gap-3">
          <div class="space-y-1">
            <p class="text-xs text-outline">件包总价</p>
            <el-input :model-value="money(detail?.packageTotalAmount)" readonly />
          </div>
          <div class="space-y-1">
            <p class="text-xs text-outline">偏远地区附加费</p>
            <el-input-number v-model="form.remoteFee" :min="0" :precision="2" class="w-full" />
          </div>
          <div class="space-y-1">
            <p class="text-xs text-outline">超重附加费</p>
            <el-input-number v-model="form.overweightFee" :min="0" :precision="2" class="w-full" />
          </div>
          <div class="space-y-1">
            <p class="text-xs text-outline">超长附加费</p>
            <el-input-number v-model="form.oversizeFee" :min="0" :precision="2" class="w-full" />
          </div>
          <div class="space-y-1">
            <p class="text-xs text-outline">附加费</p>
            <el-input-number v-model="form.extraFee" :min="0" :precision="2" class="w-full" />
          </div>
          <div class="space-y-1">
            <p class="text-xs text-outline">仓储费</p>
            <el-input-number v-model="form.storageFee" :min="0" :precision="2" class="w-full" />
          </div>
          <div class="space-y-1">
            <p class="text-xs text-outline">验货费用</p>
            <el-input-number v-model="form.inspectionFee" :min="0" :precision="2" class="w-full" />
          </div>
          <div class="space-y-1">
            <p class="text-xs text-outline">订单总价</p>
            <el-input :model-value="money(totalAmount)" readonly />
          </div>
          <div class="space-y-1">
            <p class="text-xs text-outline">实际报价</p>
            <el-input-number v-model="form.actualQuoteAmount" :min="0" :precision="2" class="w-full" @change="actualQuoteTouched = true" />
          </div>
        </div>

        <el-table :data="form.customFees" border>
          <el-table-column prop="feeName" label="名称" min-width="140">
            <template #default="{ row }"><el-input v-model="row.feeName" placeholder="名称" /></template>
          </el-table-column>
          <el-table-column prop="feeNameEn" label="名称(英文)" min-width="180">
            <template #default="{ row }"><el-input v-model="row.feeNameEn" placeholder="名称(英文)" /></template>
          </el-table-column>
          <el-table-column prop="amount" label="费用" min-width="120">
            <template #default="{ row }"><el-input-number v-model="row.amount" :min="0" :precision="2" /></template>
          </el-table-column>
          <el-table-column label="增加/删除" min-width="140">
            <template #default="{ $index }">
              <div class="flex gap-1">
                <el-button size="small" @click="addCustomFee">增加</el-button>
                <el-button size="small" type="danger" plain @click="removeCustomFee($index)">删除</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <div class="space-y-1">
          <p class="text-xs text-outline">报价备注</p>
          <el-input v-model="form.quoteRemark" type="textarea" :rows="2" />
        </div>
      </section>
      </template>
      <template v-else>
        <div class="py-20 text-center text-outline">暂无报价数据</div>
      </template>
    </div>
    <template #footer>
      <el-button @click="emit('update:visible', false)">取消</el-button>
      <el-button type="primary" :loading="submitting" :disabled="loading || !detail" @click="confirmQuote">确定报价</el-button>
    </template>
  </el-dialog>
  <el-dialog v-model="boxEditVisible" title="修改件包信息" width="980px">
    <div class="space-y-4">
      <div class="text-sm font-semibold">件包单号：{{ boxEdit.boxNo || '-' }}</div>
      <div class="space-y-1">
        <label class="text-sm font-medium">使用线路 <span class="text-error">*</span></label>
        <el-select v-model="boxEdit.routeId" clearable placeholder="请选择使用线路" class="w-full" @change="recalcBoxEdit">
          <el-option v-for="x in options.routes" :key="x.id" :label="x.routeName" :value="x.id" />
        </el-select>
      </div>

      <div class="space-y-2">
        <div class="flex items-center justify-between">
          <label class="text-sm font-medium">箱子信息</label>
          <el-button size="small" @click="addBoxItem">新建箱子信息</el-button>
        </div>
        <div class="grid grid-cols-12 gap-2 text-xs text-outline">
          <div class="col-span-3">重量(KG)</div>
          <div class="col-span-2">长(CM)</div>
          <div class="col-span-2">宽(CM)</div>
          <div class="col-span-2">高(CM)</div>
          <div class="col-span-3 text-center">删除</div>
        </div>
        <div v-for="(it, idx) in boxEdit.boxItems || []" :key="idx" class="grid grid-cols-12 gap-2">
          <el-input-number v-model="it.weight" class="col-span-3 !w-full" :min="0" :precision="3" @change="recalcLocalTotal" />
          <el-input-number v-model="it.lengthCm" class="col-span-2 !w-full" :min="0" :precision="2" @change="recalcLocalTotal" />
          <el-input-number v-model="it.widthCm" class="col-span-2 !w-full" :min="0" :precision="2" @change="recalcLocalTotal" />
          <el-input-number v-model="it.heightCm" class="col-span-2 !w-full" :min="0" :precision="2" @change="recalcLocalTotal" />
          <div class="col-span-3 flex justify-center">
            <el-button size="small" type="danger" plain @click="removeBoxItem(Number(idx))">删除</el-button>
          </div>
        </div>
      </div>

      <div class="space-y-1">
        <label class="text-sm font-medium">打包图片</label>
        <div class="flex items-center gap-2">
          <el-upload action="#" :auto-upload="false" :show-file-list="false" :on-change="onBoxImageChange">
            <el-button size="small">上传图片</el-button>
          </el-upload>
          <el-button size="small" disabled>摄像头拍照</el-button>
          <el-button size="small" @click="previewBoxImages">查看图片</el-button>
          <span class="text-xs text-outline">图片 {{ (boxEdit.images || []).length }} 张</span>
        </div>
      </div>

      <el-alert type="error" :closable="false">
        <template #default>计费方式：箱子实重跟体积取最大值先求和再进制</template>
      </el-alert>

      <div class="grid grid-cols-5 gap-2">
        <div class="space-y-1">
          <label class="text-xs text-outline">实重</label>
          <el-input :model-value="money(boxEdit.actualWeight)" readonly />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-outline">体积重</label>
          <el-input :model-value="money(boxEdit.volumeWeight)" readonly />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-outline">计费重</label>
          <el-input :model-value="money(boxEdit.billingWeight)" readonly />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-outline">体积</label>
          <el-input :model-value="money(boxEdit.volumeM3)" readonly />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-outline">密度</label>
          <el-input :model-value="String(boxEdit.density || 0)" readonly />
        </div>
      </div>

      <div class="grid grid-cols-3 gap-3">
        <div class="space-y-1">
          <label class="text-xs text-outline">箱子费</label>
          <el-input-number v-model="boxEdit.boxFee" class="!w-full" :min="0" :precision="2" @change="recalcLocalTotal" />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-outline">操作费</label>
          <el-input-number v-model="boxEdit.operationFee" class="!w-full" :min="0" :precision="2" @change="recalcLocalTotal" />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-outline">路线费用</label>
          <el-input-number v-model="boxEdit.routeFee" class="!w-full" :min="0" :precision="2" @change="recalcLocalTotal" />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-outline">保险费</label>
          <el-input-number v-model="boxEdit.insuranceFee" class="!w-full" :min="0" :precision="2" @change="recalcLocalTotal" />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-outline">自定义费用</label>
          <el-input-number v-model="boxEdit.customFee" class="!w-full" :min="0" :precision="2" @change="recalcLocalTotal" />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-outline">件包总费用</label>
          <el-input :model-value="money(boxEdit.totalAmount)" readonly />
        </div>
      </div>

      <div class="space-y-1">
        <label class="text-sm font-medium">备注</label>
        <el-input v-model="boxEdit.remark" type="textarea" :rows="2" placeholder="备注" />
      </div>
    </div>
    <template #footer>
      <el-button @click="boxEditVisible=false">取消</el-button>
      <el-button type="primary" @click="saveBoxEdit">保存件包</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'

const props = defineProps<{ visible: boolean; orderId?: number }>()
const emit = defineEmits<{ (e: 'update:visible', v: boolean): void; (e: 'done'): void }>()
const detail = ref<any>(null)
const loading = ref(false)
const submitting = ref(false)
const billingMethod = ref<'PACKAGE' | 'ORDER'>('PACKAGE')
const options = ref<any>({ boxSpecs: [], routes: [], packServiceFees: [], insuranceConfigs: [] })
const boxEditVisible = ref(false)
const boxEdit = ref<any>({})
const editingBoxIndex = ref<number>(-1)
const actualQuoteTouched = ref(false)
const form = ref<any>({
  remoteFee: 0, overweightFee: 0, oversizeFee: 0, extraFee: 0, storageFee: 0, inspectionFee: 0, quoteRemark: '',
  actualQuoteAmount: 0,
  customFees: [],
})

function resetQuoteState() {
  detail.value = null
  form.value = {
    remoteFee: 0,
    overweightFee: 0,
    oversizeFee: 0,
    extraFee: 0,
    storageFee: 0,
    inspectionFee: 0,
    quoteRemark: '',
    actualQuoteAmount: 0,
    customFees: [],
  }
  billingMethod.value = 'PACKAGE'
  actualQuoteTouched.value = false
}

const totalAmount = computed(() => {
  const base = Number(detail.value?.packageTotalAmount || 0)
  const add =
    Number(form.value.remoteFee || 0) +
    Number(form.value.overweightFee || 0) +
    Number(form.value.oversizeFee || 0) +
    Number(form.value.extraFee || 0) +
    Number(form.value.storageFee || 0) +
    Number(form.value.inspectionFee || 0) +
    (form.value.customFees || []).reduce((s: number, x: any) => s + Number(x.amount || 0), 0)
  return base + add
})

watch(() => props.visible, async (v) => {
  if (!v) {
    return
  }
  resetQuoteState()
  if (!props.orderId) {
    return
  }
  loading.value = true
  try {
    const [res, cfg] = await Promise.all([
      adminOpsApi.orderQuoteDetail(props.orderId),
      adminOpsApi.configOptions(),
    ])
    options.value = cfg.data || { boxSpecs: [], routes: [], packServiceFees: [], insuranceConfigs: [] }
    detail.value = res.data
    billingMethod.value = (res.data?.billingMethod || 'PACKAGE') === 'ORDER' ? 'ORDER' : 'PACKAGE'
    form.value.remoteFee = Number(res.data?.remoteFee || 0)
    form.value.overweightFee = Number(res.data?.overweightFee || 0)
    form.value.oversizeFee = Number(res.data?.oversizeFee || 0)
    form.value.extraFee = Number(res.data?.extraFee || 0)
    form.value.storageFee = Number(res.data?.storageFee || 0)
    form.value.inspectionFee = Number(res.data?.inspectionFee || 0)
    form.value.quoteRemark = res.data?.quoteRemark || ''
    form.value.actualQuoteAmount = Number(res.data?.actualQuoteAmount || res.data?.orderTotalAmount || 0)
    form.value.customFees = (res.data?.fees || [])
      .filter((f: any) => f.feeType === 'CUSTOM')
      .map((f: any) => ({
        feeType: 'CUSTOM',
        feeName: f.feeName || '',
        feeNameEn: f.feeNameEn || '',
        amount: Number(f.amount || 0),
        remark: f.remark || '',
      }))
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '加载报价信息失败')
  } finally {
    loading.value = false
  }
})
watch(totalAmount, (v) => {
  if (!actualQuoteTouched.value) {
    form.value.actualQuoteAmount = Number(v || 0)
  }
})

function editBox(index: number) {
  editingBoxIndex.value = index
  const source = detail.value?.boxes?.[index] || {}
  boxEdit.value = {
    ...source,
    routeId: source.routeId || undefined,
    boxItems: source.boxItems?.length ? source.boxItems : [{
      weight: Number(source.weight || source.actualWeight || 0),
      lengthCm: Number(source.lengthCm || 0),
      widthCm: Number(source.widthCm || 0),
      heightCm: Number(source.heightCm || 0),
    }],
    images: parseImages(source.imagesJson),
  }
  boxEditVisible.value = true
}
function addCustomFee() {
  form.value.customFees.push({ feeType: 'CUSTOM', feeName: '', feeNameEn: '', amount: 0, remark: '' })
}
function removeCustomFee(index: number) {
  form.value.customFees.splice(index, 1)
}
function packageSummary({ columns, data }: any) {
  const sums: string[] = []
  columns.forEach((col: any, idx: number) => {
    if (idx === 0) sums[idx] = '总价/合计'
    else if (col.property === 'storageFee') {
      sums[idx] = money(data.reduce((s: number, x: any) => s + Number(x.storageFee || 0), 0))
    } else if (col.property === 'inboundDays') {
      sums[idx] = String(data.reduce((s: number, x: any) => s + Number(x.inboundDays || 0), 0))
    } else {
      sums[idx] = ''
    }
  })
  return sums
}

async function confirmQuote() {
  if (!props.orderId || !detail.value || submitting.value) return
  const boxes = detail.value?.boxes || []
  if (!boxes.length) {
    ElMessage.warning('至少需要一个件包')
    return
  }
  const invalidBoxNo = boxes.find((b: any) => !String(b.boxNo || '').trim())
  if (invalidBoxNo) {
    ElMessage.warning('每个件包都必须填写打包单号')
    return
  }
  const invalidBillingWeight = boxes.find((b: any) => Number(b.billingWeight || 0) < 0)
  if (invalidBillingWeight) {
    ElMessage.warning('件包计费重不能小于 0')
    return
  }
  if (Number(form.value.actualQuoteAmount || 0) < 0) {
    ElMessage.warning('实际报价不能小于 0')
    return
  }
  submitting.value = true
  try {
    await adminOpsApi.orderQuoteConfirm(props.orderId, {
      ...form.value,
      customFees: (form.value.customFees || []).filter((x: any) => x.feeType === 'CUSTOM'),
      billingMethod: billingMethod.value,
      actualQuoteAmount: Number(form.value.actualQuoteAmount || totalAmount.value || 0),
      boxes: boxes.map((b: any) => ({
        id: b.id,
        boxNo: b.boxNo,
        trackingNo: b.trackingNo,
        boxSpecId: b.boxSpecId,
        routeId: b.routeId,
        serviceFeeId: b.serviceFeeId,
        insuranceConfigId: b.insuranceConfigId,
        actualWeight: b.actualWeight,
        weight: b.weight,
        lengthCm: b.lengthCm,
        widthCm: b.widthCm,
        heightCm: b.heightCm,
        serviceOption: b.serviceOption,
        routeFee: b.routeFee,
        operationFee: b.operationFee,
        boxFee: b.boxFee,
        insuranceFee: b.insuranceFee,
        customFee: b.customFee,
        totalAmount: b.totalAmount,
        boxItems: b.boxItems || [],
        images: parseImages(b.imagesJson),
        remark: b.remark,
      })),
    })
    ElMessage.success('报价完成，订单已进入待支付')
    emit('done')
    emit('update:visible', false)
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '报价提交失败')
  } finally {
    submitting.value = false
  }
}
function addBox() {
  if (!detail.value) return
  if (!detail.value.boxes) detail.value.boxes = []
  if (billingMethod.value === 'ORDER' && detail.value.boxes.length >= 1) {
    ElMessage.warning('订单计费模式只能有1个件包')
    return
  }
  const idx = detail.value.boxes.length + 1
  detail.value.boxes.push({
    id: null,
    boxNo: `${detail.value.orderNo || 'BOX'}-${idx}`,
    actualWeight: 0,
    weight: 0,
    volumeM3: 0,
    volumeWeight: 0,
    billingWeight: 0,
    density: 0,
    routeName: '',
    serviceOption: '',
    customFee: 0,
    routeFee: 0,
    operationFee: 0,
    boxFee: 0,
    insuranceFee: 0,
    totalAmount: 0,
    boxItems: [{ weight: 0, lengthCm: 0, widthCm: 0, heightCm: 0 }],
    imagesJson: '[]',
    remark: '',
  })
}

function money(v: any) {
  return Number(v || 0).toFixed(2)
}
function formatDate(v?: string) {
  return v ? new Date(v).toLocaleString('zh-CN') : '-'
}
function parseImages(v?: string) {
  if (!v) return []
  try { return JSON.parse(v) } catch { return [] }
}
async function recalcBoxEdit() {
  recalcLocalTotal()
  if (!boxEdit.value?.routeId) {
    recalcLocalTotal()
    return
  }
  const est = await adminOpsApi.routeEstimate(boxEdit.value.routeId, {
    actualWeight: Number(boxEdit.value.actualWeight || 0),
    lengthCm: Number(boxEdit.value.lengthCm || 0),
    widthCm: Number(boxEdit.value.widthCm || 0),
    heightCm: Number(boxEdit.value.heightCm || 0),
  })
  const d = est.data || {}
  boxEdit.value.routeFee = Number(d.routeFee || 0)
  boxEdit.value.routeName = (options.value.routes || []).find((x: any) => x.id === boxEdit.value.routeId)?.routeName || ''
  recalcLocalTotal()
}
function recalcLocalTotal() {
  const boxItems = Array.isArray(boxEdit.value.boxItems) ? boxEdit.value.boxItems : []
  const divisor = Number(
    (options.value.routes || []).find((x: any) => x.id === boxEdit.value.routeId)?.volumeWeightFactor || 6000,
  ) || 6000
  let sumWeight = 0
  let sumVolumeWeight = 0
  let sumBillingWeight = 0
  let sumVolumeM3 = 0
  let maxL = 0
  let maxW = 0
  let maxH = 0
  for (const it of boxItems) {
    const w = Number(it.weight || 0)
    const l = Number(it.lengthCm || 0)
    const wd = Number(it.widthCm || 0)
    const h = Number(it.heightCm || 0)
    const vw = (l * wd * h) / divisor
    const vm3 = (l * wd * h) / 1000000
    it.volumeM3 = Number(vm3.toFixed(6))
    it.volumeWeight = Number(vw.toFixed(3))
    it.billingWeight = Number(Math.max(w, vw).toFixed(3))
    sumWeight += w
    sumVolumeWeight += vw
    sumBillingWeight += Math.max(w, vw)
    sumVolumeM3 += vm3
    if (l > maxL) maxL = l
    if (wd > maxW) maxW = wd
    if (h > maxH) maxH = h
  }
  boxEdit.value.actualWeight = Number(sumWeight.toFixed(3))
  boxEdit.value.weight = Number(sumWeight.toFixed(3))
  boxEdit.value.volumeWeight = Number(sumVolumeWeight.toFixed(3))
  boxEdit.value.billingWeight = Number(sumBillingWeight.toFixed(3))
  boxEdit.value.lengthCm = maxL
  boxEdit.value.widthCm = maxW
  boxEdit.value.heightCm = maxH
  boxEdit.value.volumeM3 = Number(sumVolumeM3.toFixed(6))
  boxEdit.value.density = calcDensity(boxEdit.value.billingWeight, boxEdit.value.volumeM3)
  boxEdit.value.totalAmount =
    Number(boxEdit.value.routeFee || 0) +
    Number(boxEdit.value.operationFee || 0) +
    Number(boxEdit.value.boxFee || 0) +
    Number(boxEdit.value.insuranceFee || 0) +
    Number(boxEdit.value.customFee || 0)
}
function onBoxImageChange(file: any) {
  const raw = file.raw as File
  if (!raw) return
  const reader = new FileReader()
  reader.onload = (e) => {
    if (!boxEdit.value.images) boxEdit.value.images = []
    boxEdit.value.images.push(String(e.target?.result || ''))
    boxEdit.value.imagesJson = JSON.stringify(boxEdit.value.images)
  }
  reader.readAsDataURL(raw)
}
function saveBoxEdit() {
  if (editingBoxIndex.value < 0 || !detail.value?.boxes) return
  if (!boxEdit.value.routeId) {
    ElMessage.warning('请选择使用线路')
    return
  }
  const invalid = (boxEdit.value.boxItems || []).find((it: any) =>
    [it.weight, it.lengthCm, it.widthCm, it.heightCm].some((n: any) => Number(n || 0) < 0),
  )
  if (invalid) {
    ElMessage.warning('箱子重量和尺寸不能小于 0')
    return
  }
  const i = editingBoxIndex.value
  recalcLocalTotal()
  detail.value.boxes[i] = {
    ...detail.value.boxes[i],
    ...boxEdit.value,
    boxItems: boxEdit.value.boxItems || [],
    imagesJson: JSON.stringify(boxEdit.value.images || []),
  }
  const pTotal = (detail.value.boxes || []).reduce((s: number, b: any) => s + Number(b.totalAmount || 0), 0)
  detail.value.packageTotalAmount = pTotal
  boxEditVisible.value = false
}
function addBoxItem() {
  if (!Array.isArray(boxEdit.value.boxItems)) boxEdit.value.boxItems = []
  boxEdit.value.boxItems.push({ weight: 0, lengthCm: 0, widthCm: 0, heightCm: 0 })
  recalcLocalTotal()
}
function removeBoxItem(index: number) {
  if (!Array.isArray(boxEdit.value.boxItems)) return
  if (boxEdit.value.boxItems.length <= 1) {
    ElMessage.warning('至少保留一个箱子')
    return
  }
  boxEdit.value.boxItems.splice(index, 1)
  recalcLocalTotal()
}
function previewBoxImages() {
  const cnt = (boxEdit.value.images || []).length
  if (!cnt) {
    ElMessage.info('暂无打包图片')
    return
  }
  ElMessage.info(`当前共有 ${cnt} 张图片`)
}
watch(billingMethod, async (v, oldV) => {
  if (!detail.value || v === oldV) return
  if (v === 'ORDER' && (detail.value.boxes || []).length > 1) {
    try {
      await ElMessageBox.confirm('订单计费只能保留一个件包，是否只保留第一个？', '计费方式切换', {
        confirmButtonText: '保留第一个',
        cancelButtonText: '取消切换',
        type: 'warning',
      })
      detail.value.boxes = [detail.value.boxes[0]]
      detail.value.packageTotalAmount = Number(detail.value.boxes[0]?.totalAmount || 0)
    } catch {
      billingMethod.value = oldV || 'PACKAGE'
      return
    }
  }
})
function calcDensity(bw: any, vm3: any) {
  const v = Number(vm3 || 0)
  if (!v) return 0
  return Number((Number(bw || 0) / v).toFixed(4))
}
</script>
