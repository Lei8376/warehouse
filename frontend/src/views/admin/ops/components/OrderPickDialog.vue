<template>
  <el-dialog :model-value="visible" width="760px" @close="emit('update:visible', false)" destroy-on-close>
    <template #header>
      <span class="font-bold">待拣货：{{ detail?.orderNo || '-' }}</span>
    </template>
    <div class="space-y-3">
      <div class="text-sm bg-surface-container rounded-xl p-3">
        收货人：{{ detail?.receiverName || '-' }} | 电话：{{ detail?.receiverPhone || '-' }} | 地址：{{ detail?.receiverAddress || '-' }} | 护照：{{ detail?.receiverPassport || '-' }} | 邮编：{{ detail?.receiverPostCode || '-' }}
      </div>
      <div class="flex gap-2">
        <el-upload action="#" :auto-upload="false" :show-file-list="false" :on-change="onImageChange">
          <el-button>上传拣货图片</el-button>
        </el-upload>
        <el-button @click="openCamera">摄像头拍照</el-button>
        <el-button @click="openFlowImages">查看图片</el-button>
        <el-input v-model="pickRemark" placeholder="拣货备注" />
        <span class="text-xs text-outline self-center">图片 {{ images.length + cameraImages.length }} 张</span>
      </div>
      <div v-if="allImages.length" class="grid grid-cols-8 gap-2">
        <div v-for="(img, i) in allImages" :key="i" class="relative border rounded-lg overflow-hidden">
          <img :src="img" class="w-full h-16 object-cover" />
          <button class="absolute top-0 right-0 text-xs bg-black/60 text-white px-1" @click="removeImage(i)">x</button>
        </div>
      </div>
      <div class="border rounded-xl p-3 bg-surface-container-lowest text-sm space-y-1">
        <p>包裹单号：{{ currentItem?.trackingNo || '-' }}</p>
        <p>物品名：{{ currentItem?.goodsName || '-' }}</p>
        <p>物品重量：{{ currentItem?.itemWeight ?? '-' }}</p>
        <p>货位：{{ currentItem?.shelfNo || '-' }}</p>
        <p>
          拣货状态：
          <el-tag size="small" :type="currentItem?.pickStatus === 1 ? 'success' : 'warning'">
            {{ currentItem?.pickStatus === 1 ? '已拣货' : '未拣货' }}
          </el-tag>
        </p>
      </div>
    </div>
    <template #footer>
      <el-button type="primary" @click="pickCurrent">下架</el-button>
      <el-button @click="emit('update:visible', false)">关闭</el-button>
    </template>
  </el-dialog>
  <el-dialog v-model="cameraVisible" width="520px" title="摄像头拍照" append-to-body>
    <div class="space-y-3">
      <video ref="videoRef" autoplay playsinline class="w-full rounded-lg bg-black h-64 object-cover"></video>
      <canvas ref="canvasRef" class="hidden"></canvas>
      <div class="flex gap-2 justify-end">
        <el-button @click="closeCamera">关闭</el-button>
        <el-button type="primary" @click="takePhoto">拍照</el-button>
      </div>
    </div>
  </el-dialog>
  <FlowImagesDialog v-model:visible="flowImagesVisible" :groups="flowImageGroups" :biz-no="detail?.orderNo || ''" biz-type="ORDER" />
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'
import FlowImagesDialog from './FlowImagesDialog.vue'

const props = defineProps<{ visible: boolean; orderId?: number; initialTrackingNo?: string }>()
const emit = defineEmits<{ (e: 'update:visible', v: boolean): void; (e: 'done'): void }>()
const detail = ref<any>(null)
const pickRemark = ref('')
const images = ref<string[]>([])
const cameraImages = ref<string[]>([])
const allImages = computed(() => [...images.value, ...cameraImages.value])
const currentItem = computed(() => {
  const items = detail.value?.items || []
  if (!items.length) return null
  if (props.initialTrackingNo) {
    const exact = items.find((x: any) => x.trackingNo === props.initialTrackingNo)
    if (exact) return exact
  }
  return items.find((x: any) => x.pickStatus !== 1) || items[0]
})
const cameraVisible = ref(false)
const flowImagesVisible = ref(false)
const flowImageGroups = ref<any[]>([])
const videoRef = ref<HTMLVideoElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)
let stream: MediaStream | null = null

watch(() => props.visible, async (v) => {
  if (v && props.orderId) {
    const res = await adminOpsApi.orderPickDetail(props.orderId)
    detail.value = res.data
    images.value = []
    cameraImages.value = []
    pickRemark.value = ''
  }
  if (!v) closeCamera()
})

async function pickCurrent() {
  if (!props.orderId || !currentItem.value?.trackingNo) return
  await adminOpsApi.orderPickScan(props.orderId, {
    trackingNo: currentItem.value.trackingNo,
    images: images.value.length ? images.value : undefined,
    cameraImages: cameraImages.value.length ? cameraImages.value : undefined,
    remark: pickRemark.value || undefined,
  })
  ElMessage.success('拣货成功')
  images.value = []
  cameraImages.value = []
  pickRemark.value = ''
  const res = await adminOpsApi.orderPickDetail(props.orderId)
  detail.value = res.data
  emit('done')
}

function onImageChange(file: any) {
  const raw = file.raw as File
  if (!raw) return
  const reader = new FileReader()
  reader.onload = (e) => {
    images.value.push(String(e.target?.result || ''))
  }
  reader.readAsDataURL(raw)
}

async function openCamera() {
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

function takePhoto() {
  const video = videoRef.value
  const canvas = canvasRef.value
  if (!video || !canvas) return
  canvas.width = video.videoWidth || 640
  canvas.height = video.videoHeight || 480
  const ctx = canvas.getContext('2d')
  if (!ctx) return
  ctx.drawImage(video, 0, 0, canvas.width, canvas.height)
  cameraImages.value.push(canvas.toDataURL('image/jpeg', 0.85))
  ElMessage.success('已添加拍照图片')
}

function removeImage(i: number) {
  if (i < images.value.length) {
    images.value.splice(i, 1)
    return
  }
  cameraImages.value.splice(i - images.value.length, 1)
}
async function openFlowImages() {
  if (!props.orderId) return
  const res = await adminOpsApi.orderFlowImages(props.orderId)
  flowImageGroups.value = res.data?.groups || []
  flowImagesVisible.value = true
}
</script>
