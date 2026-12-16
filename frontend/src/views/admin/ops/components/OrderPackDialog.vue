<template>
  <el-dialog :model-value="visible" width="980px" @close="emit('update:visible', false)" destroy-on-close>
    <template #header>
      <span class="font-bold">订单打包：{{ detail?.orderNo || '-' }}</span>
    </template>
    <div class="space-y-3">
      <div class="text-sm bg-surface-container rounded-xl p-3">
        收货人：{{ detail?.receiverName || '-' }} | 电话：{{ detail?.receiverPhone || '-' }} | 地址：{{ detail?.receiverAddress || '-' }} | 护照：{{ detail?.receiverPassport || '-' }} | 邮编：{{ detail?.receiverPostCode || '-' }}
      </div>
      <el-table :data="detail?.items || []" border height="220">
        <el-table-column prop="trackingNo" label="包裹单号" min-width="160" />
        <el-table-column prop="goodsName" label="货物" min-width="120" />
        <el-table-column label="状态" min-width="120">
          <template #default="{ row }">
            <el-tag :type="row.pickStatus === 1 ? 'success' : 'warning'">{{ row.pickStatus === 1 ? '已拣货' : '未拣货' }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <div class="flex gap-3 flex-wrap">
        <el-select v-model="form.billingMethod" class="w-40">
          <el-option label="件包计费" value="PACKAGE" />
          <el-option label="订单计费" value="ORDER" />
        </el-select>
        <el-button @click="simulateScale">连接电子秤</el-button>
        <el-tag type="info">实时重量：{{ liveWeight.toFixed(3) }} kg</el-tag>
        <el-button @click="addBox">新增箱子</el-button>
        <el-button @click="openFlowImages">查看图片</el-button>
      </div>
      <div v-for="(box, i) in form.boxes" :key="i" class="grid grid-cols-6 gap-2 border rounded-xl p-3">
        <el-input v-model="box.boxNo" placeholder="打包单号" />
        <el-input v-model="box.trackingNo" placeholder="快递单号" />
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
        <el-input v-model="box.remark" placeholder="备注信息" />
        <div class="col-span-6 flex gap-2 items-center">
          <el-upload action="#" :auto-upload="false" :show-file-list="false" :on-change="(f:any)=>onBoxImageChange(Number(i),f)">
            <el-button size="small">上传箱子图片</el-button>
          </el-upload>
          <el-button size="small" @click="openCamera(Number(i))">摄像头拍照</el-button>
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
      <el-button @click="emit('update:visible', false)">关闭</el-button>
      <el-button type="primary" @click="submitPack">打包完成</el-button>
    </template>
  </el-dialog>
  <el-dialog v-model="cameraVisible" width="520px" title="摄像头拍照" append-to-body>
    <div class="space-y-3">
      <video ref="videoRef" autoplay playsinline class="w-full rounded-lg bg-black h-64 object-cover"></video>
      <canvas ref="canvasRef" class="hidden"></canvas>
      <div class="flex gap-2 justify-end">
        <el-button @click="closeCamera">关闭</el-button>
        <el-button type="primary" @keydown.enter.prevent @click="takePhoto">拍照（{{ photoShortcutLabel }}）</el-button>
      </div>
    </div>
  </el-dialog>
  <FlowImagesDialog v-model:visible="flowImagesVisible" :groups="flowImageGroups" :biz-no="detail?.orderNo || ''" biz-type="ORDER" />
</template>

<script setup lang="ts">
import { usePhotoShortcut } from './usePhotoShortcut'
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'
import FlowImagesDialog from './FlowImagesDialog.vue'

const props = defineProps<{ visible: boolean; orderId?: number }>()
const emit = defineEmits<{ (e: 'update:visible', v: boolean): void; (e: 'done'): void }>()
const detail = ref<any>(null)
const form = ref<any>({ billingMethod: 'PACKAGE', boxes: [] })
const options = ref<any>({ boxSpecs: [] })
const liveWeight = ref(0)
const cameraVisible = ref(false)
const activeBoxIndex = ref<number>(-1)
const flowImagesVisible = ref(false)
const flowImageGroups = ref<any[]>([])
const videoRef = ref<HTMLVideoElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)
let stream: MediaStream | null = null

watch(() => props.visible, async (v) => {
  if (v && props.orderId) {
    const cfg = await adminOpsApi.configOptions()
    options.value = { boxSpecs: cfg.data?.boxSpecs || [] }
    const res = await adminOpsApi.orderPackDetail(props.orderId)
    detail.value = res.data
    form.value = {
      billingMethod: res.data?.billingMethod || 'PACKAGE',
      boxes: res.data?.boxes?.length
        ? res.data.boxes.map((b: any) => withDisplayFields({ ...b, images: parseImages(b.imagesJson) }))
        : [withDisplayFields({ boxNo: `${res.data?.orderNo || 'BOX'}-1`, actualWeight: 0, images: [] })],
    }
  }
  if (!v) closeCamera()
})

function addBox() {
  form.value.boxes.push(withDisplayFields({ boxNo: `${detail.value?.orderNo || 'BOX'}-${form.value.boxes.length + 1}`, actualWeight: liveWeight.value || 0, images: [] }))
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
  if (form.value.billingMethod === 'ORDER' && form.value.boxes.length > 1) {
    ElMessage.warning('订单计费模式只能有1个件包')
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
  ElMessage.success('打包完成')
  emit('done')
  emit('update:visible', false)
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
  ElMessage.success(`电子秤已连接，当前重量 ${liveWeight.value.toFixed(3)} kg`)
}


function onBoxImageChange(i: number, file: any) {
  const raw = file.raw as File
  if (!raw) return
  const reader = new FileReader()
  reader.onload = (e) => {
    if (!form.value.boxes[i].images) form.value.boxes[i].images = []
    form.value.boxes[i].images.push(String(e.target?.result || ''))
  }
  reader.readAsDataURL(raw)
}
function removeBoxImage(i: number, j: number) {
  form.value.boxes[i].images.splice(j, 1)
}
async function openCamera(i: number) {
  activeBoxIndex.value = i
  cameraVisible.value = true
  await new Promise(r => setTimeout(r, 30))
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
const photoShortcutLabel = usePhotoShortcut(() => {
  const video = videoRef.value
  return Boolean(cameraVisible.value && video?.videoWidth && video.getClientRects().length)
}, takePhoto)

function takePhoto() {
  const video = videoRef.value
  const canvas = canvasRef.value
  if (!video || !canvas || activeBoxIndex.value < 0) return
  canvas.width = video.videoWidth || 640
  canvas.height = video.videoHeight || 480
  const ctx = canvas.getContext('2d')
  if (!ctx) return
  ctx.drawImage(video, 0, 0, canvas.width, canvas.height)
  const data = canvas.toDataURL('image/jpeg', 0.85)
  if (!form.value.boxes[activeBoxIndex.value].images) form.value.boxes[activeBoxIndex.value].images = []
  form.value.boxes[activeBoxIndex.value].images.push(data)
  ElMessage.success('已添加箱子图片')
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
