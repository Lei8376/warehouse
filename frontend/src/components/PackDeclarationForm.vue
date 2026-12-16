<template>
  <section class="space-y-2 rounded-xl bg-surface-container-lowest p-4 shadow-card">
    <label for="shipping-option" class="block font-bold">运输线路 <span class="text-xs font-normal text-slate-500">【必填】</span></label>
    <select id="shipping-option" v-model="channelId" class="input-field w-full sm:max-w-md"
      required :disabled="loadingChannels || submitting || !channels.length">
      <option :value="undefined">
        {{ loadingChannels ? '正在查询运输线路…' : '请选择运输线路' }}
      </option>
      <option v-for="channel in channels" :key="channel.id" :value="channel.id">{{ channel.name }}</option>
    </select>
    <p v-if="selected?.transitDays || selected?.description" class="text-sm text-on-surface-variant">{{ selected.transitDays }} {{ selected.description }}</p>
    <p v-if="country && !loadingChannels && !channels.length" class="text-sm text-on-surface-variant">
      {{ channelError ? '运输线路加载失败，请重试。' : '当前仓库、目的地或商品属性暂无匹配线路。' }}
    </p>
    <button v-if="channelError" type="button" class="text-sm font-semibold text-primary" @click="loadChannels(country)">重新加载</button>
  </section>

  <section class="space-y-4 rounded-xl bg-surface-container-lowest p-4 shadow-card">
    <div>
      <h3 class="font-bold">商品申报 · {{ parcels.length }} 个小包裹 · {{ itemCount }} / 200 项</h3>
      <p class="mt-1 text-sm font-semibold text-primary" aria-live="polite">
        申报总价 {{ total === null ? '待填写数量和单价' : currencies.invoiceCurrencyCode.toUpperCase() + ' ' + total }}
      </p>
      <p class="text-sm text-on-surface-variant">按快递单号填写实际商品。每个包裹至少填写一项，多种商品请逐项添加。申报单价不含运费。</p>
    </div>
    <fieldset :disabled="submitting" class="space-y-4">
      <div class="grid gap-3 sm:max-w-md sm:grid-cols-2">
        <label v-for="field in currencyFields" :key="field.key" class="text-sm">
          {{ field.label }} <span class="text-xs text-slate-500">【{{ field.required ? '必填' : '选填' }}】</span>
          <input v-model.trim="currencies[field.key]" class="input-field mt-1 w-full uppercase" list="shipping-currencies"
            maxlength="3" pattern="[A-Za-z]{3}" :required="field.required"
            :placeholder="field.key === 'invoiceCurrencyCode' ? '例如 USD' : '可留空，默认同申报币种'" />
        </label>
        <datalist id="shipping-currencies">
          <option value="CNY">人民币</option>
          <option value="USD">美元</option>
          <option value="EUR">欧元</option>
          <option value="GBP">英镑</option>
          <option value="CAD">加元</option>
          <option value="AUD">澳元</option>
          <option value="JPY">日元</option>
          <option value="RUB">俄罗斯卢布</option>
        </datalist>
      </div>

      <fieldset v-for="parcel in parcels" :key="parcel.id" class="space-y-3 rounded-lg border border-outline-variant p-3">
        <legend class="px-1 text-sm font-semibold">{{ parcel.trackingNo }}</legend>
        <div v-for="(item, index) in declaredItems[parcel.id]" :key="item.key" class="space-y-2 rounded-lg bg-surface-container-low p-3">
          <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
            <label v-for="field in itemFields" :key="field.key" class="text-sm">
              {{ field.label }} <span class="text-xs text-slate-500">【必填】</span>
              <input v-model.trim="item[field.key]" class="input-field mt-1 w-full" required
                :type="field.type" :maxlength="field.type === 'text' ? 100 : undefined"
                :min="'min' in field ? field.min : undefined" :step="'step' in field ? field.step : undefined"
                :max="'max' in field ? field.max : undefined"/>
            </label>
          </div>
          <div class="flex flex-wrap items-center gap-x-4 gap-y-2 text-sm">
            <span class="text-sm font-medium">商品 {{ index + 1 }} · 属性 <span class="text-xs font-normal text-slate-500">【选填】</span></span>
            <label v-for="flag in itemFlags" :key="flag.key" class="inline-flex items-center gap-1.5">
              <input v-model="item[flag.key]" type="checkbox" />{{ flag.label }}
            </label>
            <div v-if="itemCount > 1" class="ml-auto flex flex-wrap items-center gap-3">
              <button type="button" class="btn-secondary px-3 py-1.5 text-sm"
                :disabled="applyingToAll || !hasCoreDeclaration(item)" @click="applyToAll(item)">应用到全部商品</button>
              <button v-if="declaredItems[parcel.id].length > 1" type="button" class="text-primary"
                @click="declaredItems[parcel.id].splice(index, 1)">移除此商品</button>
            </div>
          </div>
          <label v-if="item.isBattery" class="block text-sm">电池描述 <span class="text-xs text-slate-500">【选填】</span>
            <input v-model.trim="item.batteryDescription" maxlength="100" class="input-field mt-1 w-full" />
          </label>
          <component :is="mandatory.length ? 'div' : 'details'" class="text-sm">
            <p v-if="mandatory.length" class="font-medium">线路申报要求</p>
            <summary v-else class="cursor-pointer text-primary">更多申报信息 <span class="text-xs text-slate-500">【选填】</span></summary>
            <div class="mt-2 grid gap-3 sm:grid-cols-2">
              <label v-for="field in extras" :key="field.key">{{ field.label }} <span class="text-xs text-slate-500">【{{ mandatory.includes(field.key) ? '必填' : '选填' }}】</span>
                <input v-model.trim="item[field.key]" :required="mandatory.includes(field.key)" :maxlength="field.max" class="input-field mt-1 w-full" />
              </label>
            </div>
          </component>
        </div>
        <button type="button" class="btn-secondary px-3 py-2 text-sm" :disabled="itemCount >= 200"
          @click="declaredItems[parcel.id].push(emptyItem())">添加商品</button>
      </fieldset>
    </fieldset>
  </section>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { CreateOrderPayload, CustomerDeclarationItem } from '@/api/order'

const props = defineProps<{
  parcels: { id: number; trackingNo: string; warehouseCode?: string }[]
  country?: string
  submitting: boolean
  loadOptions: (country: string) => Promise<{ data: { id: number; name: string }[] }>
}>()
const channelId = defineModel<number>('channelId')
const extras = [
  { key: 'material', label: '材质', max: 150 },
  { key: 'usage', label: '用途', max: 150 },
  { key: 'brand', label: '品牌', max: 150 },
  { key: 'hsCode', label: '海关编码', max: 30 },
] as const
type Option = {id:number; name:string; warehouseCodes?:string; restrictedFlags?:string; requiredFields?:string; description?:string; transitDays?:string}
const available = ref<Option[]>([])
const loadingChannels = ref(false)
const channelError = ref(false)
let channelRequest = 0
let nextItemKey = 0
type DraftItem = Omit<CustomerDeclarationItem, 'quantity' | 'unitPrice' | 'declaredUnitPrice'>
  & { key: number; quantity: string | number; unitPrice: string | number; declaredUnitPrice: string | number }

const declaredItems = ref<Record<number, DraftItem[]>>({})
const itemCount = computed(() => Object.values(declaredItems.value).reduce((sum, items) => sum + items.length, 0))
const currencies = ref({ invoiceCurrencyCode: 'USD', declaredInvoiceCurrencyCode: '' })
// Match the server's per-line HALF_UP rounding to three decimal places.
const total = computed(() => {
  let sum = 0n
  for (const items of Object.values(declaredItems.value)) {
    for (const { quantity, unitPrice } of items) {
      const q = Number(quantity)
      const price = Number(unitPrice)
      if (unitPrice === '' || !(q > 0 && q < 1e11 && price >= 0 && price < 1e9)) return null
      const product = BigInt(Math.round(q * 100)) * BigInt(Math.round(price * 1000))
      sum += (product + 50n) / 100n
    }
  }
  return (sum / 1000n).toString() + '.' + (sum % 1000n).toString().padStart(3, '0')
})
const currencyFields = [
  { key: 'invoiceCurrencyCode', label: '申报币种', required: true },
  { key: 'declaredInvoiceCurrencyCode', label: '出口申报币种', required: false },
] as const
const itemFields = [
  { key: 'cnName', label: '中文品名', type: 'text' },
  { key: 'enName', label: '英文品名', type: 'text' },
  { key: 'quantity', label: '数量', type: 'number', min: '0.01', step: '0.01', max: '99999999999.99' },
  { key: 'unitPrice', label: '申报单价', type: 'number', min: '0', step: '0.001', max: '999999999.999' },
  { key: 'declaredUnitPrice', label: '出口申报单价', type: 'number', min: '0', step: '0.001', max: '999999999.999' },
] as const
const itemFlags = [
  { key: 'isBattery', label: '带电' }, { key: 'isMagnet', label: '带磁' },
  { key: 'isLiquid', label: '液体' }, { key: 'isPowder', label: '粉末' },
] as const

const channels = computed(() => available.value.filter(option => {
  const codes = option.warehouseCodes?.split(',')
  const flags = option.restrictedFlags?.split(',')
  return (!option.warehouseCodes || props.parcels.every(p => codes?.includes(p.warehouseCode || '')))
    && !Object.values(declaredItems.value).flat().some(item => itemFlags.some(f => item[f.key] && flags?.includes(f.key)))
}))
const selected = computed(() => channels.value.find(c => c.id === channelId.value))
const mandatory = computed(() => selected.value?.requiredFields?.split(',').filter(Boolean) || [])
watch(channels, () => { if (!selected.value) channelId.value = undefined })

function emptyItem(): DraftItem {
  return { key: ++nextItemKey, cnName: '', enName: '', quantity: '', unitPrice: '', declaredUnitPrice: '',
    isBattery: false, isMagnet: false, isLiquid: false, isPowder: false }
}

const applyingToAll = ref(false)

function hasCoreDeclaration(item: DraftItem) {
  return Boolean(item.cnName.trim() && item.enName.trim() && Number(item.quantity) > 0
    && item.unitPrice !== '' && item.declaredUnitPrice !== ''
    && Number(item.unitPrice) >= 0 && Number(item.declaredUnitPrice) >= 0)
}

async function applyToAll(source: DraftItem) {
  if (applyingToAll.value || props.submitting || !hasCoreDeclaration(source)) return
  const { key: sourceKey, ...values } = source
  const targets = Object.values(declaredItems.value).flat().filter(item => item.key !== sourceKey)
  if (!targets.length) return

  const overwrites = targets.some(({ key, ...current }) =>
    Object.entries(current).some(([field, value]) => value !== '' && value != null && value !== false
      && value !== values[field as keyof typeof values]))
  applyingToAll.value = true
  try {
    if (overwrites && !await ElMessageBox.confirm(
      `将这条申报复制到其余 ${targets.length} 条商品，覆盖其中已填写的不同内容。请确认这些商品的品名、数量、价格和属性相同。`,
      '应用到全部商品',
      { type: 'warning', confirmButtonText: '确认覆盖', cancelButtonText: '取消' },
    ).catch(() => false)) return

    if (props.submitting) return
    for (const [parcelId, items] of Object.entries(declaredItems.value)) {
      declaredItems.value[Number(parcelId)] = items.map(item =>
        item.key === sourceKey ? item : { ...values, key: item.key })
    }
    ElMessage.success('已应用到全部商品，请核对申报内容')
  } finally {
    applyingToAll.value = false
  }
}

async function loadChannels(country?: string) {
  const requestId = ++channelRequest
  available.value = []
  channelId.value = undefined
  channelError.value = false
  loadingChannels.value = Boolean(country)
  if (!country) return
  try {
    const response = await props.loadOptions(country)
    if (requestId === channelRequest) available.value = response.data
  } catch {
    if (requestId === channelRequest) channelError.value = true
  } finally {
    if (requestId === channelRequest) loadingChannels.value = false
  }
}
watch(() => props.country, loadChannels, { immediate: true })
watch(() => props.parcels.map(p => p.id), ids => {
  declaredItems.value = Object.fromEntries(ids.map(id => [id, declaredItems.value[id] ?? [emptyItem()]]))
}, { immediate: true })

function declaration(): CreateOrderPayload['declaration'] {
  return {
    invoiceCurrencyCode: currencies.value.invoiceCurrencyCode.toUpperCase(),
    declaredInvoiceCurrencyCode: (currencies.value.declaredInvoiceCurrencyCode || currencies.value.invoiceCurrencyCode).toUpperCase(),
    parcels: props.parcels.map(parcel => ({
      parcelId: parcel.id,
      items: declaredItems.value[parcel.id].map(({ key, quantity, unitPrice, declaredUnitPrice, ...item }) => ({
        ...item, batteryDescription: item.isBattery ? item.batteryDescription : undefined, quantity: String(quantity), unitPrice: String(unitPrice), declaredUnitPrice: String(declaredUnitPrice),
      })),
    })),
  }
}
defineExpose({ declaration })
</script>
