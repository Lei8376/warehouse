<template>
  <el-dialog :model-value="visible" :title="'拣货与合包 · ' + (detail?.orderNo || '集运订单')"
    width="min(920px, 96vw)" :show-close="!saving" :close-on-click-modal="false" :close-on-press-escape="!saving"
    @opened="focusScanner" @keydown.enter="onOrderEnter" @update:model-value="emit('update:visible', $event)">
    <p v-if="loading" class="py-5 text-center">加载包裹中…</p>
    <template v-else-if="detail">
      <div class="mb-4 flex flex-wrap items-center justify-between gap-2 rounded-xl bg-surface-container-low p-3">
        <span>收件人 {{ detail.receiverName || '—' }}</span>
        <strong>{{ completedCount }} / {{ detail.items.length }} 件拣货完成</strong>
      </div>
      <TrackingScanInput v-if="!selected && !packing && !imagesVisible" ref="scanner"
        class="mb-4" label="查找小包裹" placeholder="扫码或输入完整快递单号" :auto-lookup="hasUnambiguousMatch" @scan="openScannedParcel" />
      <p v-if="scanMessage" role="status" class="mb-3 text-sm text-primary">{{ scanMessage }}</p>
      <div class="max-h-72 overflow-auto">
        <table class="data-table w-full">
          <thead><tr><th>小包裹单号</th><th>物品</th><th>库位</th><th>复称（kg）</th><th>状态</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="item in detail.items" :key="item.itemId">
              <td class="font-mono">{{ item.trackingNo }}</td>
              <td>{{ item.goodsName || '—' }}</td>
              <td>{{ item.shelfNo || '—' }}</td>
              <td>{{ item.pickWeight ?? '—' }}</td>
              <td>{{ item.pickStatus !== 1 ? '待拣货' : needsPick(item) ? '已下架，待补录' : '拣货完成' }}</td>
              <td>
                <button v-if="needsPick(item)" type="button" class="text-primary hover:underline" @click="openParcel(item)">
                  {{ item.pickStatus === 1 ? '补录资料' : '拣货' }}
                </button>
                <button v-else type="button" class="text-primary hover:underline" @click="viewPhotos(item)">查看拣货照片</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </template>
    <p v-if="error" role="alert" class="mt-3 text-sm text-error">{{ error }}</p>
    <template #footer>
      <el-button @click="emit('update:visible', false)">关闭</el-button>
      <el-button type="primary" aria-keyshortcuts="Enter" :disabled="!canOpenPack" @click="openPack">打包（Enter）</el-button>
    </template>
  </el-dialog>

  <el-dialog v-if="selected" :model-value="true" append-to-body width="min(580px, 94vw)" :close-on-click-modal="false"
    :title="'小包裹 · ' + selected.trackingNo" :show-close="!saving && !photoBusy" :close-on-press-escape="!saving && !photoBusy"
    @opened="focusWeight" @update:model-value="closeParcel">
    <form ref="pickForm" tabindex="-1" class="space-y-4" @submit.prevent="advancePick" @keydown.enter="onPickEnter">
      <p class="text-sm text-on-surface-variant">物品 {{ selected.goodsName || '—' }} · 原库位 {{ selected.shelfNo || '—' }} · 入库重量 {{ selected.itemWeight ?? '—' }} kg</p>
      <label class="block text-sm">
        拣货复称重量（kg）
        <input ref="weightInput" v-model.number="pickWeight" type="number" min="0.001" max="9999999.999" step="0.001"
          class="input-field mt-1 w-full" required :disabled="saving || weightConfirmed" />
      </label>
      <p v-if="!weightConfirmed" class="text-sm text-on-surface-variant">测试阶段手动输入实重，按回车确认重量。</p>
      <template v-else>
        <button v-if="!saving" type="button" class="text-sm text-primary" @click="editWeight">重新称重</button>
        <p class="text-sm text-on-surface-variant">请拍到拆包内容，尽量把原面单放在同一画面。拍摄完成后自动保存本件。</p>
        <WorkPhotoCapture ref="pickCamera" :model-value="pickPhoto" label="拆包留证照片" :disabled="saving"
          @update:model-value="acceptPickPhoto" @busy-change="photoBusy = $event" />
      </template>
      <p v-if="operationError" role="alert" class="text-sm text-error">{{ operationError }}</p>
      <el-button v-if="!weightConfirmed || pickPhoto || operationError" native-type="submit" type="primary"
        :loading="saving" :disabled="photoBusy || (weightConfirmed && !pickPhoto)">
        {{ weightConfirmed ? '重试保存' : '确认重量' }}
      </el-button>
    </form>
  </el-dialog>

  <el-dialog v-if="packing && detail" :model-value="true" append-to-body width="min(650px, 94vw)" :close-on-click-modal="false"
    :title="'成品打包 · ' + detail.orderNo" :show-close="!saving && !photoBusy" :close-on-press-escape="!saving && !photoBusy"
    @opened="openPackCamera" @update:model-value="closePack">
    <form ref="packForm" tabindex="-1" class="space-y-4" @submit.prevent="advancePack" @keydown.enter="onPackEnter">
      <div class="flex flex-wrap items-center gap-2" aria-label="成品箱">
        <button v-for="(entry, index) in packBoxes" :key="entry.key" type="button"
          :class="activeBox === index ? 'admin-query-button admin-query-primary' : 'admin-query-button'"
          :aria-pressed="activeBox === index" :disabled="saving || photoBusy" @click="selectBox(index)">
          第 {{ index + 1 }} 箱 · {{ entry.itemIds.length }} 件{{ boxReady(entry) ? ' · 已录齐' : '' }}
        </button>
        <button v-if="!detail.singleBox" type="button" class="admin-query-button admin-query-outline"
          :disabled="saving || photoBusy || packBoxes.length >= detail.items.length" @click="addPackBox">新增成品箱</button>
        <button v-if="packBoxes.length > 1 && !box.itemIds.length" type="button" class="admin-query-button"
          :disabled="saving || photoBusy" @click="removeEmptyBox">移除空箱</button>
      </div>
      <div v-if="packBoxes.length > 1" class="max-h-40 space-y-1 overflow-auto rounded-lg bg-surface-container-low p-2">
        <label v-for="item in detail.items" :key="item.itemId" class="flex items-center justify-between gap-2 text-sm">
          <span class="break-all">{{ item.trackingNo }}</span>
          <select :value="boxIndexFor(item.itemId)" :aria-label="item.trackingNo + '所属成品箱'" class="admin-query-control"
            :disabled="saving || photoBusy" @change="assignToBox(item.itemId, Number(($event.target as HTMLSelectElement).value))">
            <option v-for="(_, index) in packBoxes" :key="index" :value="index">第 {{ index + 1 }} 箱</option>
          </select>
        </label>
      </div>
      <p class="text-sm text-on-surface-variant">本箱小包裹复称合计 {{ pickedWeightTotal.toFixed(3) }} kg，请以封箱实称为准。</p>
      <div class="grid gap-3 sm:grid-cols-3 text-sm">
        <label>包装箱<select class="input-field w-full mt-1" v-model="box.boxSpecId" :disabled="saving" @change="fillDimensions"><option :value="undefined">手填尺寸</option><option v-for="x in supplies.boxSpecs" :key="x.id" :value="x.id">{{ x.boxName }} · ¥{{ x.price }}</option></select></label>
        <label>打包服务<select class="input-field w-full mt-1" v-model="box.serviceFeeId" :disabled="saving"><option :value="undefined">无</option><option v-for="x in supplies.packServiceFees" :key="x.id" :value="x.id">{{ x.name }} · ¥{{ x.price }}</option></select></label>
        <label>保险<select class="input-field w-full mt-1" v-model="box.insuranceConfigId" :disabled="saving"><option :value="undefined">无</option><option v-for="x in supplies.insuranceConfigs" :key="x.id" :value="x.id">{{ x.name }}</option></select></label>
      </div>
      <div class="grid grid-cols-2 gap-3 md:grid-cols-4">
        <label v-for="field in measurements" :key="field.key" class="text-sm">
          {{ field.label }}
          <input v-model.number="box[field.key]" type="number" required :min="field.step" :step="field.step"
            class="input-field mt-1 w-full" :disabled="saving" />
        </label>
      </div>
      <p class="text-sm text-on-surface-variant">{{ detail.packPhotoRequired === false ? '封箱照片选填。' : '摄像头就绪后，按 ' + workflow.photoShortcutLabel + ' 拍摄封箱照片。' }}保存前请填写成品实重和尺寸。</p>
      <WorkPhotoCapture ref="packCamera" :key="box.key" v-model="box.photo" label="封箱后的成品照片" :disabled="saving" @busy-change="photoBusy = $event" />
      <label class="block text-sm">打包备注
        <input v-model.trim="box.remark" class="input-field mt-1 w-full" maxlength="200" :disabled="saving" />
      </label>
      <p v-if="operationError" role="alert" class="text-sm text-error">{{ operationError }}</p>
      <el-button native-type="submit" type="primary" :loading="saving" :disabled="!canSavePack || photoBusy">
        确认完成打包
      </el-button>
    </form>
  </el-dialog>
  <FlowImagesDialog v-model:visible="imagesVisible" :groups="imageGroups" :biz-no="imageTrackingNo" biz-type="PARCEL" />
</template>

<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'
import FlowImagesDialog from './FlowImagesDialog.vue'
import { useWarehouseWorkflowStore } from '@/store/warehouseWorkflow'
import WorkPhotoCapture from './WorkPhotoCapture.vue'
import TrackingScanInput from './TrackingScanInput.vue'

interface PickItem {
  itemId: number
  parcelId: number
  trackingNo: string
  goodsName?: string
  shelfNo?: string
  itemWeight?: number
  pickWeight?: number
  pickStatus: number
  hasOutboundPhoto: boolean
}
interface PickOrder {
  warehouseCode?: string
  packPhotoRequired?: boolean
  singleBox?: boolean
  orderNo: string
  receiverName?: string
  items: PickItem[]
}

const workflow = useWarehouseWorkflowStore()
const props = defineProps<{ visible: boolean; orderId?: number; initialTrackingNo?: string }>()
const emit = defineEmits<{ 'update:visible': [visible: boolean]; 'done': []; 'packed': [orderNo: string] }>()
const detail = ref<PickOrder>()
const loading = ref(false)
const saving = ref(false)
const photoBusy = ref(false)
const error = ref('')
const operationError = ref('')
const scanner = ref<InstanceType<typeof TrackingScanInput>>()
const scanMessage = ref('')
const selected = ref<PickItem>()
const pickWeight = ref<number | string>('')
const pickPhoto = ref('')
const weightConfirmed = ref(false)
const weightInput = ref<HTMLInputElement>()
const pickForm = ref<HTMLFormElement>()
const packForm = ref<HTMLFormElement>()
const pickCamera = ref<InstanceType<typeof WorkPhotoCapture>>()
const packCamera = ref<InstanceType<typeof WorkPhotoCapture>>()
const packing = ref(false)
const imagesVisible = ref(false)
const imageGroups = ref([])
const imageTrackingNo = ref('')
let orderRequest = 0
let imageRequest = 0

let nextBoxKey = 0
const emptyBox = (itemIds: number[] = []) => ({
  boxSpecId: undefined as number|undefined, serviceFeeId: undefined as number|undefined, insuranceConfigId: undefined as number|undefined,
  key: nextBoxKey++, itemIds, photo: '', actualWeight: '', lengthCm: '', widthCm: '', heightCm: '', remark: '',
})
const packBoxes = ref([emptyBox()])
const activeBox = ref(0)
const box = computed(() => packBoxes.value[activeBox.value]!)
const measurements = [
  { key: 'actualWeight', label: '成品实重（kg）', step: 0.001 },
  { key: 'lengthCm', label: '长（cm）', step: 0.01 },
  { key: 'widthCm', label: '宽（cm）', step: 0.01 },
  { key: 'heightCm', label: '高（cm）', step: 0.01 },
] as const

function needsPick(item: PickItem) {
  return item.pickStatus !== 1 || !item.hasOutboundPhoto || !(Number(item.pickWeight) > 0)
}

const completedCount = computed(() => detail.value?.items.filter(item => !needsPick(item)).length ?? 0)
watch(imagesVisible, visible => { if (!visible) focusScanner() })
const allPicked = computed(() => !!detail.value?.items.length && detail.value.items.length === completedCount.value)
const canOpenPack = computed(() => props.visible && allPicked.value && !loading.value
  && !selected.value && !packing.value && !imagesVisible.value && !saving.value)
const pickedWeightTotal = computed(() => detail.value?.items
  .filter(item => box.value.itemIds.includes(item.itemId))
  .reduce((sum, item) => sum + Number(item.pickWeight || 0), 0) ?? 0)
const canSavePick = computed(() => weightConfirmed.value && !!pickPhoto.value)
function boxReady(entry: ReturnType<typeof emptyBox>) {
  return entry.itemIds.length > 0 && (detail.value?.packPhotoRequired === false || !!entry.photo) && measurements.every(field => Number(entry[field.key]) > 0)
}

const canSavePack = computed(() => packBoxes.value.every(boxReady))

watch(() => [props.visible, props.orderId] as const, async ([visible, orderId]) => {
  const request = ++orderRequest
  imageRequest++
  detail.value = undefined
  selected.value = undefined
  packing.value = false
  imagesVisible.value = false
  scanMessage.value = ''
  error.value = ''
  loading.value = false
  if (!visible || !orderId) return
  loading.value = true
  try {
    const res = await adminOpsApi.orderPickDetail(orderId)
    if (request === orderRequest) {
      detail.value = res.data
      if (props.initialTrackingNo) openScannedParcel(props.initialTrackingNo)
    }
  } catch (cause) {
    if (request === orderRequest) error.value = errorMessage(cause, '加载包裹失败')
  } finally {
    if (request === orderRequest) {
      loading.value = false
      focusScanner()
    }
  }
}, { immediate: true })

function errorMessage(cause: unknown, fallback: string) {
  return cause instanceof Error ? cause.message : fallback
}

async function focusScanner() {
  await nextTick()
  if (props.visible && !selected.value && !packing.value && !imagesVisible.value) scanner.value?.focus()
}

function hasUnambiguousMatch(code: string) {
  const key = code.toUpperCase()
  const matches = detail.value?.items.filter(item => item.trackingNo.toUpperCase().startsWith(key))
  return matches?.length === 1 && matches[0]?.trackingNo.toUpperCase() === key
}

function openScannedParcel(value: string) {
  if (selected.value || packing.value || imagesVisible.value) return
  if (!value) return
  const matches = detail.value?.items.filter(item => item.trackingNo.toUpperCase() === value.toUpperCase()) ?? []
  if (matches.length !== 1) {
    scanMessage.value = matches.length ? '本订单有重复单号，请核对包裹资料后再操作' : `包裹 ${value} 不在本订单内`
  } else {
    const item = matches[0]
    if (!needsPick(item)) scanMessage.value = `包裹 ${item.trackingNo} 已拣货，未重复出库`
    else openParcel(item)
  }
  focusScanner()
}

function openParcel(item: PickItem) {
  if (!needsPick(item) || saving.value || packing.value) return
  if (detail.value?.items.filter(candidate => candidate.trackingNo.toUpperCase() === item.trackingNo.toUpperCase()).length !== 1) {
    scanMessage.value = '本订单有重复单号，请核对包裹资料后再操作'
    return
  }
  scanMessage.value = ''
  pickWeight.value = item.pickWeight ?? ''
  pickPhoto.value = ''
  weightConfirmed.value = false
  photoBusy.value = false
  operationError.value = ''
  selected.value = item
}

function closeParcel() {
  if (saving.value || photoBusy.value) return
  selected.value = undefined
  focusScanner()
}

function focusWeight() {
  weightInput.value?.focus()
  weightInput.value?.select()
}

async function editWeight() {
  weightConfirmed.value = false
  pickPhoto.value = ''
  operationError.value = ''
  await nextTick()
  focusWeight()
}

function isPlainEnter(event: KeyboardEvent) {
  return !event.isComposing && !event.repeat && !event.ctrlKey && !event.altKey && !event.shiftKey && !event.metaKey
}

function onOrderEnter(event: KeyboardEvent) {
  const target = event.target
  if (!canOpenPack.value || event.defaultPrevented || !isPlainEnter(event) || scanner.value?.hasActiveScan()) return
  if (!(target instanceof HTMLElement) || target.closest('button, a, select, textarea, [contenteditable], [role="button"]')) return
  event.preventDefault()
  openPack()
}

function onPickEnter(event: KeyboardEvent) {
  if (event.isComposing || (event.target as HTMLElement)?.closest('button')) return
  event.preventDefault()
  if (isPlainEnter(event)) void advancePick()
}

async function advancePick() {
  if (!selected.value || saving.value || photoBusy.value) return
  if (weightConfirmed.value) {
    if (pickPhoto.value) await confirmPick()
    return
  }
  if (!weightInput.value?.reportValidity()) return
  operationError.value = ''
  weightConfirmed.value = true
  await nextTick()
  pickForm.value?.focus()
  await pickCamera.value?.openCamera()
}

async function acceptPickPhoto(photo: string) {
  pickPhoto.value = photo
  await nextTick()
  await confirmPick()
}

async function confirmPick() {
  const item = selected.value
  if (!item || !props.orderId || !canSavePick.value || saving.value || photoBusy.value) return
  saving.value = true
  operationError.value = ''
  try {
    const weight = Number(pickWeight.value)
    await adminOpsApi.orderPickScan(props.orderId, {
      trackingNo: item.trackingNo,
      pickWeight: weight,
      images: pickPhoto.value ? [pickPhoto.value] : undefined,
    })
    item.pickStatus = 1
    item.pickWeight = weight
    item.hasOutboundPhoto = true
    selected.value = undefined
    scanMessage.value = allPicked.value ? '全部小包裹拣货完成，可以打包' : `包裹 ${item.trackingNo} 已完成，可继续扫码`
    emit('done')
  } catch (cause) {
    operationError.value = errorMessage(cause, '确认拣货失败')
  } finally {
    saving.value = false
    focusScanner()
  }
}

async function viewPhotos(item: PickItem) {
  const request = ++imageRequest
  error.value = ''
  try {
    const res = await adminOpsApi.parcelFlowImages(item.parcelId)
    if (request !== imageRequest) return
    imageGroups.value = (res.data?.groups ?? []).filter((group: { stage: string }) => group.stage === 'PICK' || group.stage === 'OUTBOUND')
    imageTrackingNo.value = item.trackingNo
    imagesVisible.value = true
  } catch (cause) {
    if (request === imageRequest) error.value = errorMessage(cause, '加载照片失败')
  }
}

const supplies = ref<any>({})
function fillDimensions() {
  const spec = supplies.value.boxSpecs?.find((x:any) => x.id === box.value.boxSpecId)
  if (spec) Object.assign(box.value, {lengthCm:spec.length, widthCm:spec.width, heightCm:spec.height})
}
function openPack() {
  if (!canOpenPack.value) return
  packBoxes.value = [emptyBox(detail.value?.items.map(item => item.itemId) || [])]
  activeBox.value = 0
  photoBusy.value = false
  operationError.value = ''
  packing.value = true
  const current = detail.value
  supplies.value = {}
  adminOpsApi.configOptions().then(({data}) => {
    if (detail.value !== current) return
    const local = (x:any) => !x.warehouseCode || x.warehouseCode === current?.warehouseCode
    supplies.value = {boxSpecs:data.boxSpecs?.filter(local), insuranceConfigs:data.insuranceConfigs,
      packServiceFees:data.packServiceFees?.filter((x:any) => local(x) && x.category !== 'MATERIAL')}
  }).catch(() => { if (detail.value === current) operationError.value = '未能加载包装配置，请重新打开打包窗口' })
}

function selectBox(index: number) {
  if (activeBox.value === index) return
  activeBox.value = index
  operationError.value = ''
}

function addPackBox() {
  packBoxes.value.push(emptyBox())
  selectBox(packBoxes.value.length - 1)
}

function removeEmptyBox() {
  if (box.value.itemIds.length || packBoxes.value.length <= 1) return
  packBoxes.value.splice(activeBox.value, 1)
  activeBox.value = Math.max(0, activeBox.value - 1)
  operationError.value = ''
}

function boxIndexFor(itemId: number) {
  return packBoxes.value.findIndex(entry => entry.itemIds.includes(itemId))
}

function assignToBox(itemId: number, index: number) {
  const source = packBoxes.value[boxIndexFor(itemId)]
  const target = packBoxes.value[index]
  if (!source || !target || source === target) return
  source.itemIds = source.itemIds.filter(id => id !== itemId)
  target.itemIds.push(itemId)
  for (const changed of [source, target]) {
    changed.photo = ''
    changed.actualWeight = ''
  }
}

function closePack() {
  if (saving.value || photoBusy.value) return
  packing.value = false
  focusScanner()
}

async function openPackCamera() {
  await nextTick()
  packForm.value?.focus()
  if (detail.value?.packPhotoRequired !== false) await packCamera.value?.openCamera()
}

function onPackEnter(event: KeyboardEvent) {
  if (event.isComposing || (event.target as HTMLElement)?.closest('button, select')) return
  event.preventDefault()
}

async function advancePack() {
  if (saving.value || photoBusy.value) return
  if (canSavePack.value) await submitPack()
  else operationError.value = '请确认每箱都有小包裹、实重、尺寸及必需的封箱照片'
}

async function submitPack() {
  if (!props.orderId || !detail.value || !allPicked.value || !canSavePack.value || saving.value || photoBusy.value) return
  saving.value = true
  operationError.value = ''
  try {
    await adminOpsApi.orderPackComplete(props.orderId, {
      billingMethod: packBoxes.value.length > 1 ? 'PACKAGE' : 'ORDER',
      boxes: packBoxes.value.map(({ boxSpecId, serviceFeeId, insuranceConfigId, itemIds, actualWeight, lengthCm, widthCm, heightCm, remark, photo }) =>
        ({ boxSpecId, serviceFeeId, insuranceConfigId, itemIds, actualWeight, lengthCm, widthCm, heightCm, remark, images: photo ? [photo] : [] })),
    })
    ElMessage.success(`已完成 ${packBoxes.value.length} 箱打包，订单进入待报价`)
    emit('packed', detail.value.orderNo)
    packing.value = false
    emit('done')
    emit('update:visible', false)
  } catch (cause) {
    operationError.value = errorMessage(cause, '打包失败')
  } finally {
    saving.value = false
  }
}
</script>
