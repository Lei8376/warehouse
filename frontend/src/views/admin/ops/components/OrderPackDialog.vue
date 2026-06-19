<template>
  <el-dialog
    :model-value="visible"
    width="980px"
    destroy-on-close
    @close="handleClose"
  >
    <template #header>
      <span class="font-bold">打包：{{ detail?.orderNo || '-' }}</span>
    </template>

    <div class="space-y-4">
      <div class="text-sm bg-surface-container rounded-xl p-3 leading-7">
        <p class="font-semibold text-on-surface">订单 {{ detail?.orderNo || '-' }}</p>
        <p>
          客户：{{ detail?.customerName || '-' }} / {{ detail?.customerCode || '-' }}
          <span class="mx-2 text-outline">|</span>
          收货人：{{ detail?.receiverName || '-' }} / {{ detail?.receiverPhone || '-' }}
        </p>
        <p class="text-outline">地址：{{ detail?.receiverAddress || '-' }}</p>
      </div>

      <div class="rounded-xl border border-primary/20 bg-primary/5 p-3">
        <div class="flex gap-2">
          <el-input
            ref="scanInputRef"
            v-model="scanOrderNo"
            size="large"
            clearable
            placeholder="扫描/输入打包订单号，回车自动打开拍照"
            @keydown.enter.stop.prevent="handlePrimaryEnter"
          />
          <el-button type="primary" size="large" @click="handlePackScan">扫码打包</el-button>
        </div>
        <p class="mt-2 text-xs text-outline">
          流程：扫描订单号 → 拍照弹窗中按回车/点击拍照 → 拍照弹窗关闭 → 再按回车/点击打包完成。
        </p>
      </div>

      <el-table :data="detail?.items || []" border height="220">
        <el-table-column prop="trackingNo" label="小包裹单号" min-width="170" />
        <el-table-column prop="goodsName" label="货品" min-width="120" />
        <el-table-column prop="shelfNo" label="货位" min-width="100" />
        <el-table-column prop="itemWeight" label="重量" min-width="90" />
        <el-table-column label="拣货状态" min-width="110">
          <template #default="{ row }">
            <el-tag :type="row.pickStatus === 1 ? 'success' : 'warning'">
              {{ row.pickStatus === 1 ? '已拣货' : '未拣货' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>

      <div class="rounded-xl border border-primary/20 bg-primary/5 p-3">
        <div class="flex gap-3 flex-wrap items-center">
          <el-select v-model="form.billingMethod" class="w-40">
            <el-option label="件包计费" value="PACKAGE" />
            <el-option label="订单计费" value="ORDER" />
          </el-select>
          <el-button @click="simulateScale">连接电子秤</el-button>
          <el-tag type="info">实时重量：{{ liveWeight.toFixed(3) }} kg</el-tag>
          <el-tag :type="packPhotoReady ? 'success' : 'info'">
            {{ packPhotoReady ? '已拍照，可打包完成' : '待拍照' }}
          </el-tag>
          <el-button @click="addBox">新增箱子</el-button>
          <el-button @click="openFlowImages">查看图片</el-button>
        </div>
      </div>

      <div v-for="(box, i) in form.boxes" :key="i" class="grid grid-cols-6 gap-2 border rounded-xl p-3">
        <el-input v-model="box.boxNo" placeholder="大包裹/箱子单号" />
        <el-input v-model="box.trackingNo" placeholder="物流单号/预留" />
        <el-select v-model="box.boxSpecId" placeholder="箱子型号" @change="onBoxSpecChange(Number(i))">
          <el-option v-for="x in options.boxSpecs" :key="x.id" :label="`${x.boxName} (¥${money(x.price)})`" :value="x.id" />
        </el-select>
        <el-input-number v-model="box.actualWeight" :min="0" :precision="3" placeholder="重量kg" @change="recalcBox(Number(i))" />
        <el-input-number v-model="box.lengthCm" :min="0" :precision="2" placeholder="长cm" @change="recalcBox(Number(i))" />
        <el-input-number v-model="box.widthCm" :min="0" :precision="2" placeholder="宽cm" @change="recalcBox(Number(i))" />
        <el-input-number v-model="box.heightCm" :min="0" :precision="2" placeholder="高cm" @change="recalcBox(Number(i))" />
        <el-input v-model="box.volumeM3Display" placeholder="体积(m³)" disabled />
        <el-input v-model="box.volumeWeightDisplay" placeholder="体积重(kg)" disabled />
        <el-input v-model="box.billingWeightDisplay" placeholder="计费重(kg)" disabled />
        <el-input-number v-model="box.boxFee" :min="0" :precision="2" placeholder="箱子费" />
        <el-input v-model="box.remark" placeholder="备注" />
        <div class="col-span-6 flex gap-2 items-center">
          <el-upload action="#" :auto-upload="false" :show-file-list="false" :on-change="(f:any)=>onBoxImageChange(Number(i),f)">
            <el-button size="small">上传打包图片</el-button>
          </el-upload>
          <el-button size="small" @click="openCamera(Number(i))">摄像头拍照</el-button>
          <el-button v-if="form.boxes.length > 1" size="small" type="danger" plain @click="removeBox(Number(i))">删除箱子</el-button>
          <span class="text-xs text-outline">图片 {{ (box.images || []).length }} 张</span>
        </div>
        <div class="col-span-6 grid grid-cols-8 gap-2" v-if="box.images?.length">
          <div v-for="(img,j) in box.images" :key="j" class="relative border rounded-lg overflow-hidden">
            <img :src="img" class="w-full h-14 object-cover" />
            <button class="absolute top-0 right-0 text-xs bg-black/60 text-white px-1" @click="removeBoxImage(Number(i),Number(j))">x</button>
          </div>
        </div>
      </div>
    </div>

    <template #footer>
      <el-button @click="handleClose">关闭</el-button>
      <el-button type="primary" @click="submitPack">打包完成</el-button>
    </template>
  </el-dialog>

  <el-dialog
    v-model="cameraVisible"
    width="520px"
    title="摄像头拍照"
    append-to-body
    :close-on-click-modal="false"
    @close="closeCamera"
  >
    <div class="space-y-3">
      <video ref="videoRef" autoplay playsinline class="w-full rounded-lg bg-black h-64 object-cover"></video>
      <canvas ref="canvasRef" class="hidden"></canvas>
      <div class="flex gap-2 justify-end">
        <el-button @click="closeCamera">关闭</el-button>
        <el-button type="primary" @click="capturePhotoAndClose">拍照</el-button>
      </div>
      <p class="text-xs text-outline text-center">按回车或点击“拍照”只会完成拍照并关闭本弹窗，不会直接打包完成。</p>
    </div>
  </el-dialog>

  <FlowImagesDialog v-model:visible="flowImagesVisible" :groups="flowImageGroups" :biz-no="detail?.orderNo || ''" biz-type="ORDER" />
</template>

<script setup lang="ts">
import { nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'
import FlowImagesDialog from './FlowImagesDialog.vue'

const props = defineProps<{ visible: boolean; orderId?: number; autoStart?: boolean }>()
const emit = defineEmits<{ (e: 'update:visible', v: boolean): void; (e: 'done'): void }>()

const detail = ref<any>(null)
const form = ref<any>({ billingMethod: 'PACKAGE', boxes: [] })
const options = ref<any>({ boxSpecs: [] })
const liveWeight = ref(0)
const scanOrderNo = ref('')
const packPhotoReady = ref(false)
const cameraVisible = ref(false)
const activeBoxIndex = ref<number>(-1)
const flowImagesVisible = ref(false)
const flowImageGroups = ref<any[]>([])
const videoRef = ref<HTMLVideoElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)
const scanInputRef = ref<any>(null)
let stream: MediaStream | null = null

watch(() => props.visible, async (v) => {
  if (v && props.orderId) {
    window.addEventListener('keydown', handleGlobalEnter)
    await loadPackData()
    scanOrderNo.value = ''
    packPhotoReady.value = hasAnyBoxImage()
    await nextTick()
    scanInputRef.value?.focus?.()
    if (props.autoStart && detail.value?.orderNo) {
      scanOrderNo.value = detail.value.orderNo
      await nextTick()
      handlePackScan()
    }
  }
  if (!v) cleanup()
})

onBeforeUnmount(cleanup)

async function loadPackData() {
  if (!props.orderId) return
  const [cfg, res] = await Promise.all([
    adminOpsApi.configOptions(),
    adminOpsApi.orderPackDetail(props.orderId),
  ])
  options.value = { boxSpecs: cfg.data?.boxSpecs || [] }
  detail.value = res.data
  form.value = {
    billingMethod: res.data?.billingMethod || 'PACKAGE',
    boxes: res.data?.boxes?.length
      ? res.data.boxes.map((b: any) => withDisplayFields({ ...b, images: parseImages(b.imagesJson) }))
      : [createDefaultBox(1)],
  }
}

function createDefaultBox(index: number) {
  const orderNo = detail.value?.orderNo || 'BOX'
  return withDisplayFields({
    boxNo: index === 1 ? orderNo : `${orderNo}-${index}`,
    trackingNo: index === 1 ? orderNo : '',
    actualWeight: liveWeight.value || 0,
    images: [],
  })
}

function handleClose() {
  emit('update:visible', false)
}

function cleanup() {
  window.removeEventListener('keydown', handleGlobalEnter)
  closeCamera()
}

function handleGlobalEnter(event: KeyboardEvent) {
  if (!props.visible || event.key !== 'Enter') return
  const target = event.target as HTMLElement | null
  if (target?.tagName === 'TEXTAREA') return
  if (cameraVisible.value) {
    event.preventDefault()
    capturePhotoAndClose()
    return
  }
  if (packPhotoReady.value) {
    event.preventDefault()
    submitPack()
    return
  }
  if (scanOrderNo.value.trim()) {
    event.preventDefault()
    handlePackScan()
  }
}

function handlePrimaryEnter() {
  if (packPhotoReady.value) {
    submitPack()
    return
  }
  handlePackScan()
}

function handlePackScan() {
  const orderNo = scanOrderNo.value.trim()
  if (!orderNo) {
    ElMessage.warning('请先扫描或输入打包订单号')
    return
  }
  if (orderNo !== String(detail.value?.orderNo || '').trim()) {
    ElMessage.warning('扫描订单号与当前打包订单不一致')
    return
  }
  if (!form.value.boxes?.length) addBox()
  form.value.boxes[0].boxNo = form.value.boxes[0].boxNo || orderNo
  form.value.boxes[0].trackingNo = form.value.boxes[0].trackingNo || orderNo
  openCamera(0)
}

function addBox() {
  form.value.boxes.push(createDefaultBox(form.value.boxes.length + 1))
}

function removeBox(i: number) {
  form.value.boxes.splice(i, 1)
  packPhotoReady.value = hasAnyBoxImage()
}

function money(v: any) {
  return Number(v || 0).toFixed(2)
}

function onBoxSpecChange(i: number) {
  const b = form.value.boxes[i]
  const spec = (options.value.boxSpecs || []).find((x: any) => x.id === b.boxSpecId)
  if (!spec) return
  b.lengthCm = Number(spec.length || 0)
  b.widthCm = Number(spec.width || 0)
  b.heightCm = Number(spec.height || 0)
  b.boxFee = Number(spec.price || 0)
  recalcBox(i)
}

function recalcBox(i: number) {
  const b = form.value.boxes[i]
  const l = Number(b.lengthCm || 0)
  const w = Number(b.widthCm || 0)
  const h = Number(b.heightCm || 0)
  const actual = Number(b.actualWeight || 0)
  const volumeM3 = (l * w * h) / 1000000
  const volumeWeight = (l * w * h) / 6000
  const billing = Math.max(actual, volumeWeight)
  b.volumeM3Display = volumeM3 > 0 ? volumeM3.toFixed(5) : '0.00000'
  b.volumeWeightDisplay = volumeWeight > 0 ? volumeWeight.toFixed(3) : '0.000'
  b.billingWeightDisplay = billing > 0 ? billing.toFixed(3) : '0.000'
}

async function submitPack() {
  if (!props.orderId) return
  if (!packPhotoReady.value) {
    ElMessage.warning('请先扫描订单号并完成打包拍照')
    return
  }
  if (form.value.billingMethod === 'ORDER' && form.value.boxes.length > 1) {
    ElMessage.warning('订单计费模式只能保留 1 个件包')
    return
  }
  const payload = {
    billingMethod: form.value.billingMethod,
    boxes: (form.value.boxes || []).map((b: any) => ({
      boxNo: b.boxNo,
      trackingNo: b.trackingNo,
      boxSpecId: b.boxSpecId,
      actualWeight: b.actualWeight,
      lengthCm: b.lengthCm,
      widthCm: b.widthCm,
      heightCm: b.heightCm,
      boxFee: b.boxFee,
      images: b.images || [],
      remark: b.remark,
    })),
  }
  await adminOpsApi.orderPackComplete(props.orderId, payload)
  ElMessage.success('打包完成，订单已进入待报价')
  emit('done')
  handleClose()
}

function withDisplayFields(box: any) {
  const next = { ...box }
  const l = Number(next.lengthCm || 0)
  const w = Number(next.widthCm || 0)
  const h = Number(next.heightCm || 0)
  const actual = Number(next.actualWeight || 0)
  const volumeM3 = (l * w * h) / 1000000
  const volumeWeight = (l * w * h) / 6000
  const billing = Math.max(actual, volumeWeight)
  next.volumeM3Display = volumeM3 > 0 ? volumeM3.toFixed(5) : '0.00000'
  next.volumeWeightDisplay = volumeWeight > 0 ? volumeWeight.toFixed(3) : '0.000'
  next.billingWeightDisplay = billing > 0 ? billing.toFixed(3) : '0.000'
  return next
}

function simulateScale() {
  liveWeight.value = Number((Math.random() * 10 + 0.2).toFixed(3))
  const box = form.value.boxes[0]
  if (box) {
    box.actualWeight = liveWeight.value
    recalcBox(0)
  }
  ElMessage.success(`电子秤已连接，当前重量 ${liveWeight.value.toFixed(3)} kg`)
}

function onBoxImageChange(i: number, file: any) {
  const raw = file.raw as File
  if (!raw) return
  const reader = new FileReader()
  reader.onload = (e) => {
    if (!form.value.boxes[i].images) form.value.boxes[i].images = []
    form.value.boxes[i].images.push(String(e.target?.result || ''))
    packPhotoReady.value = true
  }
  reader.readAsDataURL(raw)
}

function removeBoxImage(i: number, j: number) {
  form.value.boxes[i].images.splice(j, 1)
  packPhotoReady.value = hasAnyBoxImage()
}

async function openCamera(i: number) {
  activeBoxIndex.value = i
  cameraVisible.value = true
  await nextTick()
  try {
    stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' }, audio: false })
    if (videoRef.value) videoRef.value.srcObject = stream
  } catch (e: any) {
    ElMessage.error(e?.message || '无法打开摄像头')
  }
}

function closeCamera() {
  stream?.getTracks().forEach(t => t.stop())
  stream = null
  cameraVisible.value = false
}

function capturePhotoAndClose() {
  const video = videoRef.value
  const canvas = canvasRef.value
  if (!video || !canvas || activeBoxIndex.value < 0) {
    ElMessage.warning('摄像头未就绪')
    return
  }
  canvas.width = video.videoWidth || 640
  canvas.height = video.videoHeight || 480
  const ctx = canvas.getContext('2d')
  if (!ctx) return
  ctx.drawImage(video, 0, 0, canvas.width, canvas.height)
  const data = canvas.toDataURL('image/jpeg', 0.85)
  if (!form.value.boxes[activeBoxIndex.value].images) form.value.boxes[activeBoxIndex.value].images = []
  form.value.boxes[activeBoxIndex.value].images.push(data)
  packPhotoReady.value = true
  ElMessage.success('拍照成功')
  closeCamera()
}

function hasAnyBoxImage() {
  return (form.value.boxes || []).some((box: any) => (box.images || []).length > 0)
}

function parseImages(v?: string) {
  if (!v) return []
  try { return JSON.parse(v) } catch { return [] }
}

async function openFlowImages() {
  if (!props.orderId) return
  const res = await adminOpsApi.orderFlowImages(props.orderId)
  flowImageGroups.value = res.data?.groups || []
  flowImagesVisible.value = true
}
</script>
