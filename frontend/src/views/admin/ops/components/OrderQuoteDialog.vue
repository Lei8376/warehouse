<template>
  <el-dialog :model-value="visible" :title="'订单报价 · ' + (detail?.orderNo || '集运订单')" width="min(1220px, 94vw)" top="4vh"
    :show-close="!submitting" :close-on-click-modal="false" :close-on-press-escape="!submitting" @close="emit('update:visible', false)" destroy-on-close>
    <div class="quote-body">
      <template v-if="loading">
        <div class="py-20 text-center">加载报价信息中...</div>
      </template>
      <template v-else-if="detail">
        <details class="quote-recipient quote-fold">
          <summary>
            <strong>{{ detail.receiverName || '收件人待补充' }}</strong>
            <span>{{ destination || '目的地待补充' }}</span>
            <span v-if="shipmentDetails.postCode">邮编 {{ shipmentDetails.postCode }}</span>
            <span class="quote-recipient-link">收货详情</span>
          </summary>
          <div class="quote-recipient-detail">
            <span>联系电话 {{ detail.receiverPhone || '—' }}</span>
            <span v-if="detail.receiverPassport">护照 {{ detail.receiverPassport }}</span>
            <span>详细地址 {{ detail.receiverAddress || '—' }}</span>
          </div>
        </details>

        <div class="quote-grid">
          <div class="quote-main">
            <section class="quote-card">
          <label for="quote-shipping-channel" class="block text-sm">发货渠道</label>
          <select id="quote-shipping-channel" v-model="channelId" class="input-field mt-1 w-full max-w-md" :disabled="detail.customerDeclarationConfirmed">
            <option :value="undefined">请选择启用的发货渠道</option>
            <option v-for="channel in detail.channels || []" :key="channel.id" :value="channel.id">
              {{ channel.name }}{{ channel.providerType === 'HUOMC' ? ' · 货满舱' : '' }}
            </option>
          </select>
            </section>

            <section class="quote-card quote-boxes">
              <div class="quote-section-heading">
                <h3>成品箱 <span>{{ detail.boxes?.length || 0 }} 箱</span></h3>
                <el-radio-group v-model="billingMethod">
                  <el-radio-button label="PACKAGE">按箱计费</el-radio-button>
                  <el-radio-button label="ORDER" :disabled="(detail.boxes?.length || 0) > 1">按订单计费</el-radio-button>
                </el-radio-group>
              </div>
              <el-table :data="detail.boxes || []">
                <el-table-column label="箱号" min-width="100">
                  <template #default="{ row, $index }">
                    <el-tooltip :content="row.boxNo || '暂无完整箱号'">
                      <el-button link type="primary" :aria-label="'查看第 ' + ($index + 1) + ' 箱详情'" @click="editBox($index)">第 {{ $index + 1 }} 箱</el-button>
                    </el-tooltip>
                  </template>
                </el-table-column>
                <el-table-column prop="actualWeight" label="实重 kg" min-width="95" />
                <el-table-column label="尺寸 cm" min-width="135">
                  <template #default="{ row }">{{ [row.lengthCm, row.widthCm, row.heightCm].every(v => Number(v) > 0) ? [row.lengthCm, row.widthCm, row.heightCm].join(' × ') : '—' }}</template>
                </el-table-column>
                <el-table-column prop="billingWeight" label="计费重 kg" min-width="105" />
                <el-table-column label="运费（元）" min-width="140">
                  <template #default="{ row, $index }">
                    <el-input-number v-model="row.routeFee" class="quote-freight-input"
                      :aria-label="'第 ' + ($index + 1) + ' 箱运费'" :min="0" :precision="2"
                      :controls="false" :value-on-clear="null" placeholder="0.00" :disabled="submitting"
                      @focus="selectOnFocus" />
                  </template>
                </el-table-column>
              </el-table>
            </section>
            <details class="quote-fold quote-fees quote-extra">
              <summary>附加费用</summary>
              <div class="quote-fee-inputs">
                <label v-for="[key, label] in boxFeeFields" :key="key">{{ label }}
                  <el-input-number v-model="boxFeeModels[key]" :min="0" :precision="2" :controls="false"
                    :value-on-clear="null" placeholder="0.00" @focus="selectOnFocus" />
                </label>
                <label v-for="[key, label] in extraFeeFields" :key="key">{{ label }}
                  <el-input-number v-model="form[key]" :min="0" :precision="2" :controls="false"
                    :value-on-clear="null" placeholder="0.00" @focus="selectOnFocus" />
                </label>
              </div>
              <el-button class="my-2" @click="addCustomFee">添加自定义费用</el-button>
        <el-table v-if="form.customFees.length" :data="form.customFees" border>
          <el-table-column prop="feeName" label="名称" min-width="140">
            <template #default="{ row }"><el-input v-model="row.feeName" placeholder="名称" /></template>
          </el-table-column>
          <el-table-column prop="feeNameEn" label="名称(英文)" min-width="180">
            <template #default="{ row }"><el-input v-model="row.feeNameEn" placeholder="名称(英文)" /></template>
          </el-table-column>
          <el-table-column prop="amount" label="费用" min-width="120">
            <template #default="{ row }"><el-input-number v-model="row.amount" :min="0" :precision="2"
              :value-on-clear="null" placeholder="0.00" @focus="selectOnFocus" /></template>
          </el-table-column>
          <el-table-column label="操作" min-width="140">
            <template #default="{ $index }">
              <div class="flex gap-1">
                
                <el-button size="small" type="danger" plain @click="removeCustomFee($index)">删除</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
              <label class="block">报价备注 <el-input v-model="form.quoteRemark" type="textarea" :rows="2" /></label>
            </details>
        <details v-if="detail.customerDeclarationConfirmed" class="quote-fold">
          <summary>商品申报 <span>{{ shipmentDetails.items.length }} 条 · {{ shipmentDetails.invoiceCurrencyCode }}</span></summary>
          <p class="text-sm text-on-surface-variant">
            申请时提交的商品申报 · {{ shipmentDetails.invoiceCurrencyCode }}
            <span v-if="shipmentDetails.declaredInvoiceCurrencyCode"> · 出口申报 {{ shipmentDetails.declaredInvoiceCurrencyCode }}</span>
          </p>
          <el-table :data="shipmentDetails.items" border>
            <el-table-column type="expand">
              <template #default="{ row }">
                <div class="grid gap-2 break-words px-4 text-sm sm:grid-cols-2">
                  <span>材质　{{ row.material || '—' }}</span>
                  <span>用途　{{ row.usage || '—' }}</span>
                  <span>品牌　{{ row.brand || '—' }}</span>
                  <span>海关编码　{{ row.hsCode || '—' }}</span>
                  <span v-if="row.isBattery">电池描述　{{ row.batteryDescription || '—' }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="boxNo" label="成品箱" min-width="155" />
            <el-table-column label="特殊属性" min-width="115">
              <template #default="{ row }">
                {{ [row.isBattery && '带电', row.isMagnet && '带磁', row.isLiquid && '液体', row.isPowder && '粉末'].filter(Boolean).join('、') || '—' }}
              </template>
            </el-table-column>
            <el-table-column prop="cnName" label="中文品名" min-width="125" />
            <el-table-column prop="enName" label="英文品名" min-width="125" />
            <el-table-column prop="quantity" label="数量" min-width="80" />
            <el-table-column prop="unitPrice" label="申报单价" min-width="110" />
            <el-table-column prop="declaredUnitPrice" label="出口申报单价" min-width="130" />
          </el-table>
          <p class="text-sm text-on-surface-variant">确认到账后自动生成货满舱面单，请在发货页打印。</p>
        </details>
        <HuomcDeclarationFields v-else-if="isHuomc" v-model="shipmentDetails" :address-locked="detail.customerAddressConfirmed" :boxes="(detail.boxes || []).map((box: { boxNo: string }) => box.boxNo)" />
      <details class="quote-fold">
        <summary>原小包裹 <span>{{ detail.items?.length || 0 }} 件</span></summary>
        <el-table :data="detail?.items || []" border :summary-method="packageSummary" show-summary>
          <el-table-column prop="trackingNo" label="包裹单号" min-width="160" />
          <el-table-column prop="shelfNo" label="货位" min-width="100" />
          <el-table-column label="入库时间" min-width="160">
            <template #default="{ row }">{{ formatDate(row.inboundTime) }}</template>
          </el-table-column>
          <el-table-column v-if="(detail?.boxes?.length || 0) > 1" prop="packedBoxNo" label="所属成品箱" min-width="145" />
          <el-table-column prop="inboundDays" label="入库天数" min-width="100" />
          <el-table-column prop="inspectionStatus" label="验货状态" min-width="100" />
          <el-table-column prop="inspectionInfo" label="验货信息" min-width="120" />
          <el-table-column prop="storageBillingDays" label="仓储计费" min-width="100" />
          <el-table-column prop="storageFee" label="仓储费用" min-width="100">
            <template #default="{ row }">{{ money(row.storageFee) }}</template>
          </el-table-column>
        </el-table>
      </details>


          </div>

          <aside class="quote-card quote-pricing">
            <h3>报价</h3>
            <dl class="quote-charges">
              <div><dt>线路运费</dt><dd>¥{{ money(feeTotals.routeFee) }}</dd></div>
              <div v-for="(item, idx) in feeBreakdown" :key="idx" class="quote-charge-item">
                <dt>{{ item.label }}</dt><dd>¥{{ money(item.amount) }}</dd>
              </div>
              <div class="quote-charges-subtotal">
                <dt>{{ feeBreakdown.length ? '附加费用小计' : '附加费用' }}</dt><dd>¥{{ money(additionalFees) }}</dd>
              </div>
            </dl>
            <div class="quote-amount" role="status" aria-live="polite">
              <span>客户应付（CNY）</span>
              <strong>¥{{ money(totalAmount) }}</strong>
            </div>
            <p class="quote-note">{{ isHuomc ? '确认报价后等待客户付款，到账后生成货满舱面单。' : '确认报价后等待客户付款。' }}</p>
          </aside>
        </div>

      </template>
      <template v-else>
        <div class="py-20 text-center text-outline">暂无报价数据</div>
      </template>
    </div>
    <template #footer>
      <el-button :disabled="submitting" @click="emit('update:visible', false)">稍后报价</el-button>
      <el-button type="primary" :loading="submitting" :disabled="loading || !detail" @click="confirmQuote">确认报价</el-button>
    </template>
  </el-dialog>
  <el-dialog v-model="boxEditVisible" title="修改件包信息" width="min(980px, 94vw)">
    <div class="space-y-4">
      <div class="text-sm font-semibold">件包单号：{{ boxEdit.boxNo || '-' }}</div>
      <div class="space-y-1">
        <label class="text-sm font-medium">使用线路 <span class="text-error">*</span></label>
        <el-select v-model="boxEdit.routeId" :disabled="!!detail?.linkedRouteId" clearable placeholder="请选择使用线路" class="w-full" @change="recalcBoxEdit">
          <el-option v-for="x in options.routes" :key="x.id" :label="x.routeName" :value="x.id" />
        </el-select>
      </div>

      <div class="space-y-2">
        <div class="flex items-center justify-between">
          <label class="text-sm font-medium">箱子信息</label>
          <el-button v-if="!boxEdit.id" size="small" @click="addBoxItem">新建箱子信息</el-button>
        </div>
        <div class="grid grid-cols-12 gap-2 text-xs text-outline">
          <div class="col-span-3">重量(KG)</div>
          <div class="col-span-2">长(CM)</div>
          <div class="col-span-2">宽(CM)</div>
          <div class="col-span-2">高(CM)</div>
          <div v-if="!boxEdit.id" class="col-span-3 text-center">删除</div>
        </div>
        <div v-for="(it, idx) in boxEdit.boxItems || []" :key="idx" class="grid grid-cols-12 gap-2">
          <el-input-number v-model="it.weight" class="col-span-3 !w-full" :min="0" :precision="3" @change="recalcLocalTotal" />
          <el-input-number v-model="it.lengthCm" class="col-span-2 !w-full" :min="0" :precision="2" @change="recalcLocalTotal" />
          <el-input-number v-model="it.widthCm" class="col-span-2 !w-full" :min="0" :precision="2" @change="recalcLocalTotal" />
          <el-input-number v-model="it.heightCm" class="col-span-2 !w-full" :min="0" :precision="2" @change="recalcLocalTotal" />
          <div v-if="!boxEdit.id" class="col-span-3 flex justify-center">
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
          <span class="text-xs text-outline">图片 {{ (boxEdit.images || []).length }} 张</span>
        </div>
        <div v-if="boxEdit.images?.length" class="flex flex-wrap gap-2">
          <el-image v-for="(photo, index) in boxEdit.images" :key="index" :src="photo" :initial-index="Number(index)"
            :preview-src-list="boxEdit.images" preview-teleported fit="cover" class="h-16 w-20 rounded-md"
            :alt="'封箱照片 ' + (Number(index) + 1)" />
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
          <label for="quote-box-freight" class="text-sm font-semibold">运费</label>
          <el-input-number id="quote-box-freight" v-model="boxEdit.routeFee" class="!w-full" :min="0" :precision="2" @change="recalcLocalTotal" />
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
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'
import HuomcDeclarationFields from './HuomcDeclarationFields.vue'
import { declarationPayload, initDeclaration } from './huomcDeclaration'

const props = defineProps<{ visible: boolean; orderId?: number }>()
const emit = defineEmits<{ (e: 'update:visible', v: boolean): void; (e: 'done'): void }>()
const detail = ref<any>(null)
const channelId = ref<number>()
const shipmentDetails = ref(initDeclaration())
const isHuomc = computed(() => detail.value?.channels?.find((channel: { id: number }) => channel.id === channelId.value)?.providerType === 'HUOMC')
const loading = ref(false)
const submitting = ref(false)
const billingMethod = ref<'PACKAGE' | 'ORDER'>('PACKAGE')
const options = ref<any>({ boxSpecs: [], routes: [], packServiceFees: [], insuranceConfigs: [] })
const boxEditVisible = ref(false)
const boxEdit = ref<any>({})
const editingBoxIndex = ref<number>(-1)
const form = ref<any>({
  remoteFee: null, overweightFee: null, oversizeFee: null, extraFee: null, storageFee: null, inspectionFee: null, quoteRemark: '',
  customFees: [],
})

function resetQuoteState() {
  detail.value = null
  channelId.value = undefined
  shipmentDetails.value = initDeclaration()
  form.value = {
    remoteFee: null,
    overweightFee: null,
    oversizeFee: null,
    extraFee: null,
    storageFee: null,
    inspectionFee: null,
    quoteRemark: '',
      customFees: [],
  }
  billingMethod.value = 'PACKAGE'
}

const destination = computed(() => [...new Set([shipmentDetails.value.countryCode,
  shipmentDetails.value.province, shipmentDetails.value.city].filter(Boolean))].join(' · '))
const boxFeeKeys = ['routeFee', 'boxFee', 'operationFee', 'insuranceFee', 'customFee'] as const
const boxFeeFields = [
  ['boxFee', '箱费'], ['operationFee', '打包服务费'], ['insuranceFee', '保险费'], ['customFee', '箱内其他费用'],
] as const

function cents(amount: unknown) {
  return Math.round(Number(amount || 0) * 100)
}

function feeOrNull(v: unknown) {
  const n = Number(v || 0)
  return n > 0 ? n : null
}

function selectOnFocus(event: FocusEvent) {
  (event.target as HTMLInputElement | null)?.select()
}

const feeTotals = computed(() => {
  const totals = { routeFee: 0, boxFee: 0, operationFee: 0, insuranceFee: 0, customFee: 0 }
  for (const box of detail.value?.boxes || []) {
    for (const key of boxFeeKeys) totals[key] += cents(box[key])
  }
  for (const key of boxFeeKeys) totals[key] /= 100
  return totals
})
function distributeBoxFee(key: 'boxFee' | 'operationFee' | 'insuranceFee' | 'customFee', total: number) {
  const boxes = detail.value?.boxes || []
  if (!boxes.length) return
  const totalCents = Math.round(total * 100)
  const base = Math.floor(totalCents / boxes.length)
  const remainder = totalCents - base * boxes.length
  boxes.forEach((box: any, i: number) => { box[key] = (base + (i < remainder ? 1 : 0)) / 100 })
}
const boxFeeModels = reactive(Object.fromEntries(boxFeeFields.map(([key]) => [key, computed({
  get: () => feeTotals.value[key] > 0 ? feeTotals.value[key] : null,
  set: (v: number | null) => distributeBoxFee(key, v ?? 0),
})])))
const additionalFees = computed(() => (
  cents(feeTotals.value.boxFee) + cents(feeTotals.value.operationFee)
  + cents(feeTotals.value.insuranceFee) + cents(feeTotals.value.customFee)
  + cents(orderFees.value)
) / 100)
const extraFeeFields = [
  ['remoteFee', '偏远附加费'], ['overweightFee', '超重附加费'], ['oversizeFee', '超长附加费'],
  ['extraFee', '其他附加费'], ['storageFee', '仓储费'], ['inspectionFee', '验货费'],
] as const

const orderFees = computed(() => (
  extraFeeFields.reduce((sum, [key]) => sum + cents(form.value[key]), 0)
  + form.value.customFees.reduce((sum: number, fee: { amount: number }) => sum + cents(fee.amount), 0)
) / 100)
const totalAmount = computed(() => (
  Object.values(feeTotals.value).reduce((sum, amount) => sum + cents(amount), 0) + cents(orderFees.value)
) / 100)
const feeBreakdown = computed(() => {
  const items: { label: string; amount: number }[] = []
  for (const [key, label] of boxFeeFields) {
    if (feeTotals.value[key] > 0) items.push({ label, amount: feeTotals.value[key] })
  }
  for (const [key, label] of extraFeeFields) {
    const amount = Number(form.value[key] || 0)
    if (amount > 0) items.push({ label, amount })
  }
  for (const fee of form.value.customFees || []) {
    const amount = Number(fee.amount || 0)
    if (amount > 0) items.push({ label: fee.feeName || '自定义费用', amount })
  }
  return items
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
    for (const box of detail.value?.boxes || []) box.routeFee = feeOrNull(box.routeFee)
    if (res.data.linkedRouteId) options.value.routes = options.value.routes.filter((x:any) => x.id === res.data.linkedRouteId)
    channelId.value = res.data?.channels?.some((channel: { id: number }) => channel.id === res.data.channelId)
      ? res.data.channelId : undefined
    shipmentDetails.value = initDeclaration({
      receiverName: res.data?.receiverName || '',
      receiverPhone: res.data?.receiverPhone || '',
      countryCode: res.data?.receiverCountry || '',
      province: res.data?.receiverProvince || '',
      city: res.data?.receiverCity || '',
      district: res.data?.receiverDistrict || '',
      postCode: res.data?.receiverPostCode || '',
      address: res.data?.receiverAddress || '',
      ...res.data?.shipmentDetails,
    })
    billingMethod.value = (res.data?.billingMethod || 'PACKAGE') === 'ORDER' ? 'ORDER' : 'PACKAGE'
    form.value.remoteFee = feeOrNull(res.data?.remoteFee)
    form.value.overweightFee = feeOrNull(res.data?.overweightFee)
    form.value.oversizeFee = feeOrNull(res.data?.oversizeFee)
    form.value.extraFee = feeOrNull(res.data?.extraFee)
    form.value.storageFee = feeOrNull(res.data?.storageFee)
    form.value.inspectionFee = feeOrNull(res.data?.inspectionFee)
    form.value.quoteRemark = res.data?.quoteRemark || ''
    form.value.customFees = (res.data?.fees || [])
      .filter((f: any) => f.feeType === 'CUSTOM')
      .map((f: any) => ({
        feeType: 'CUSTOM',
        feeName: f.feeName || '',
        feeNameEn: f.feeNameEn || '',
        amount: feeOrNull(f.amount),
        remark: f.remark || '',
      }))
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '加载报价信息失败')
  } finally {
    loading.value = false
  }
})
function editBox(index: number) {
  editingBoxIndex.value = index
  const source = detail.value?.boxes?.[index] || {}
  boxEdit.value = {
    ...source,
    routeId: detail.value?.linkedRouteId || source.routeId || undefined,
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
  form.value.customFees.push({ feeType: 'CUSTOM', feeName: '', feeNameEn: '', amount: null, remark: '' })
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
  if (!channelId.value) {
    ElMessage.warning('请选择发货渠道')
    return
  }
  if (isHuomc.value && !detail.value.customerDeclarationConfirmed) {
    const details = shipmentDetails.value
    if (!details.receiverName || !details.receiverPhone || !details.address
      || !/^[A-Z]{2}$/i.test(details.countryCode) || !/^[A-Z]{3}$/i.test(details.invoiceCurrencyCode)) {
      ElMessage.warning('请填写收件资料、两位国家码和三位申报币种')
      return
    }
    if (details.declaredInvoiceCurrencyCode && !/^[A-Z]{3}$/i.test(details.declaredInvoiceCurrencyCode)) {
      ElMessage.warning('出口申报币种须填写三位币种代码')
      return
    }
    const boxNos: string[] = (detail.value?.boxes || []).map((box: { boxNo: string }) => box.boxNo)
    if (boxNos.length > 1 && (details.items.some(item => !boxNos.includes(item.boxNo))
      || boxNos.some(boxNo => !details.items.some(item => item.boxNo === boxNo)))) {
      ElMessage.warning('请给每个成品箱至少填写一条商品申报')
      return
    }
    if (details.items.some(item => !item.cnName || !item.enName || !(Number(item.quantity) > 0)
      || item.unitPrice === '' || item.declaredUnitPrice === '')) {
      ElMessage.warning('请补全每种商品的中英文品名、数量和两种申报单价')
      return
    }
  }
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
  if (totalAmount.value <= 0) {
    ElMessage.warning('客户应付必须大于 0，请核对费用明细')
    return
  }
  submitting.value = true
  try {
    await adminOpsApi.orderQuoteConfirm(props.orderId, {
      ...form.value,
      ...Object.fromEntries(extraFeeFields.map(([key]) => [key, form.value[key] ?? 0])),
      channelId: channelId.value,
      shipmentDetails: isHuomc.value && !detail.value.customerDeclarationConfirmed ? declarationPayload(shipmentDetails.value) : undefined,
      customFees: (form.value.customFees || []).filter((x: any) => x.feeType === 'CUSTOM')
        .map((x: any) => ({ ...x, amount: x.amount ?? 0 })),
      billingMethod: billingMethod.value,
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
        routeFee: b.routeFee ?? 0,
        operationFee: b.operationFee,
        boxFee: b.boxFee,
        insuranceFee: b.insuranceFee,
        customFee: b.customFee,
        boxItems: b.boxItems || [],
        images: parseImages(b.imagesJson),
        remark: b.remark,
      })),
    })
    ElMessage.success('报价完成，订单已进入待支付')
    emit('done')
    emit('update:visible', false)
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || e?.message || '报价提交失败')
  } finally {
    submitting.value = false
  }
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
  const editingBox = boxEdit.value
  const routeId = editingBox.routeId
  const previousFee = editingBox.routeFee
  const est = await adminOpsApi.routeEstimate(routeId, {
    actualWeight: Number(boxEdit.value.actualWeight || 0),
    lengthCm: Number(boxEdit.value.lengthCm || 0),
    widthCm: Number(boxEdit.value.widthCm || 0),
    heightCm: Number(boxEdit.value.heightCm || 0),
  })
  if (!boxEditVisible.value || boxEdit.value !== editingBox || editingBox.routeId !== routeId
    || editingBox.routeFee !== previousFee) return
  const d = est.data || {}
  boxEdit.value.routeFee = Number(d.routeFee || 0)
  boxEdit.value.routeName = (options.value.routes || []).find((x: any) => x.id === boxEdit.value.routeId)?.routeName || ''
  recalcLocalTotal()
}
function recalcLocalTotal() {
  const boxItems = Array.isArray(boxEdit.value.boxItems) ? boxEdit.value.boxItems : []
  const route = (options.value.routes || []).find((x: any) => x.id === boxEdit.value.routeId)
  const divisor = Number(route?.volumeWeightFactor) || 6000
  const unit = Number(route?.roundingUnit) || 0.1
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
    const base = route?.billingMethod === 'VOLUME' ? it.volumeWeight : Math.max(w, it.volumeWeight)
    it.billingWeight = route ? Number((Math.ceil(base / unit - 1e-9) * unit).toFixed(3)) : base
    sumWeight += w
    sumVolumeWeight += vw
    sumBillingWeight += it.billingWeight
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
watch(billingMethod, value => {
  if (value === 'ORDER' && (detail.value?.boxes?.length || 0) > 1) {
    billingMethod.value = 'PACKAGE'
  }
})
function calcDensity(bw: any, vm3: any) {
  const v = Number(vm3 || 0)
  if (!v) return 0
  return Number((Number(bw || 0) / v).toFixed(4))
}
</script>

<style scoped>
.quote-body {
  max-height: calc(92dvh - 9rem);
  overflow-y: auto;
  color: #17212e;
  font-size: .9375rem;
}
.quote-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.8fr) minmax(19rem, 1fr);
  gap: 1rem;
  align-items: start;
  margin-top: .875rem;
}
.quote-main { display: grid; grid-template-columns: minmax(0, 1fr); gap: .75rem; min-width: 0; }
.quote-card, .quote-fold { min-width: 0; border: 1px solid #dce4ec; border-radius: .75rem; background: #fff; }
.quote-card { padding: 1rem; }
.quote-main > :is(.quote-card, .quote-fold) { overflow: hidden; }
.quote-main :deep(.el-table) { width: 100%; }
.quote-freight-input { width: 100%; max-width: 10rem; }
.quote-card h3 { font-size: 1rem; font-weight: 700; margin: 0; }
.quote-card h3 span, .quote-fold summary span { font-weight: 400; color: #53617a; }
.quote-fold summary { cursor: pointer; padding: .75rem 1rem; font-weight: 650; }
.quote-fold summary span { margin-inline-start: .5rem; }
.quote-fold[open] summary { border-bottom: 1px solid #e5ebf2; }
.quote-fold > p, .quote-fold > label { margin: .75rem 1rem; }
.quote-recipient { background: #f4f7fb; }
.quote-recipient summary { line-height: 1.6; }
.quote-recipient summary .quote-recipient-link { color: #005bbf; }
.quote-recipient-detail { display: grid; gap: .25rem; padding: .75rem 1rem; overflow-wrap: anywhere; }
.quote-section-heading { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: .5rem; margin-bottom: .625rem; }
.quote-amount { background: #edf5ff; border-radius: .625rem; padding: .75rem 1rem; margin-block: .75rem; color: #004a99; }
.quote-amount span { display: block; font-weight: 650; }
.quote-amount strong { display: block; font-size: 1.875rem; font-weight: 750; font-variant-numeric: tabular-nums; }
.quote-charges { margin-bottom: .75rem; }
.quote-charges div { display: flex; justify-content: space-between; gap: .75rem; padding: .375rem 0; }
.quote-charges-subtotal { border-top: 1px solid #e5ebf2; margin-top: .25rem; padding-top: .6rem; font-weight: 700; }
.quote-charge-item { color: #53617a; font-size: .875rem; }
.quote-charge-item dt { padding-left: .75rem; }
.quote-charges dd { font-variant-numeric: tabular-nums; white-space: nowrap; }
.quote-fee-inputs { display: flex; flex-wrap: wrap; gap: .625rem 1.25rem; padding: .75rem 1rem 0; }
.quote-fee-inputs label { display: flex; align-items: center; gap: .5rem; }
.quote-fee-inputs :deep(.el-input-number) { width: 8.5rem; }
.quote-fees[open] { padding-bottom: .75rem; }
.quote-fees > .el-button { margin-left: 1rem; }
.quote-fees > .el-table { margin: 0 1rem; width: calc(100% - 2rem); }
.quote-note { color: #53617a; margin-top: .75rem; font-size: .875rem; line-height: 1.5; }
@media (max-width: 850px) {
  .quote-grid { grid-template-columns: 1fr; }
}
</style>
