<template>
  <el-dialog
    :model-value="visible"
    width="860px"
    destroy-on-close
    @close="handleClose"
  >
    <template #header>
      <span class="font-bold">拣货：{{ detail?.orderNo || '-' }}</span>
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
            v-model="scanTrackingNo"
            size="large"
            clearable
            placeholder="扫描/输入小包裹单号，回车自动打开拍照"
            @keydown.enter.stop.prevent="handlePrimaryEnter"
          />
          <el-button type="primary" size="large" @click="handleScanEnter">扫码拣货</el-button>
        </div>
        <p class="mt-2 text-xs text-outline">
          流程：扫码小包裹 → 拍照弹窗中按回车/点击拍照 → 拍照弹窗关闭 → 再按回车/点击确认下架。
        </p>
      </div>

      <div class="grid grid-cols-3 gap-3 text-sm">
        <div class="rounded-xl bg-surface-container-lowest border p-3">
          <p class="text-outline">待拣货</p>
          <p class="text-2xl font-bold text-primary">{{ pendingItems.length }}</p>
        </div>
        <div class="rounded-xl bg-surface-container-lowest border p-3">
          <p class="text-outline">已拣货</p>
          <p class="text-2xl font-bold text-green-600">{{ pickedItems.length }}</p>
        </div>
        <div class="rounded-xl bg-surface-container-lowest border p-3">
          <p class="text-outline">当前包裹</p>
          <p class="font-bold text-on-surface truncate">{{ activeItem?.trackingNo || '-' }}</p>
        </div>
      </div>

      <div v-if="activeItem" class="border rounded-xl p-3 bg-surface-container-lowest text-sm space-y-1">
        <p>包裹单号：<span class="font-mono font-bold text-primary">{{ activeItem.trackingNo || '-' }}</span></p>
        <p>物品名：{{ activeItem.goodsName || '-' }}</p>
        <p>重量：{{ activeItem.itemWeight ?? '-' }}</p>
        <p>货位：{{ activeItem.shelfNo || '-' }}</p>
        <p>
          拣货状态：
          <el-tag size="small" :type="activeItem.pickStatus === 1 ? 'success' : 'warning'">
            {{ activeItem.pickStatus === 1 ? '已拣货' : '未拣货' }}
          </el-tag>
        </p>
        <p>
          拍照状态：
          <el-tag size="small" :type="photoReady ? 'success' : 'info'">
            {{ photoReady ? '已拍照，可确认下架' : '待拍照' }}
          </el-tag>
        </p>
      </div>

      <div class="flex gap-2 flex-wrap">
        <el-upload action="#" :auto-upload="false" :show-file-list="false" :on-change="onImageChange">
          <el-button>上传拣货图片</el-button>
        </el-upload>
        <el-button :disabled="!activeItem" @click="openCamera">摄像头拍照</el-button>
        <el-button @click="openFlowImages">查看图片</el-button>
        <el-input v-model="pickRemark" class="!w-72" placeholder="拣货备注" />
        <span class="text-xs text-outline self-center">本次图片 {{ allImages.length }} 张</span>
      </div>

      <div v-if="allImages.length" class="grid grid-cols-8 gap-2">
        <div v-for="(img, i) in allImages" :key="i" class="relative border rounded-lg overflow-hidden">
          <img :src="img" class="w-full h-16 object-cover" />
          <button class="absolute top-0 right-0 text-xs bg-black/60 text-white px-1" @click="removeImage(i)">x</button>
        </div>
      </div>

      <el-table :data="detail?.items || []" border height="260">
        <el-table-column prop="trackingNo" label="包裹单号" min-width="170" />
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
    </div>

    <template #footer>
      <el-button @click="handleClose">关闭</el-button>
      <el-button type="primary" :disabled="!activeItem || activeItem.pickStatus === 1" @click="pickCurrent">
        确认下架
      </el-button>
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
      <p class="text-xs text-outline text-center">按回车或点击“拍照”只会完成拍照并关闭本弹窗，不会直接下架。</p>
    </div>
  </el-dialog>

  <FlowImagesDialog v-model:visible="flowImagesVisible" :groups="flowImageGroups" :biz-no="detail?.orderNo || ''" biz-type="ORDER" />
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'
import FlowImagesDialog from './FlowImagesDialog.vue'

const props = defineProps<{ visible: boolean; orderId?: number; initialTrackingNo?: string }>()
const emit = defineEmits<{
  (e: 'update:visible', v: boolean): void
  (e: 'done'): void
  (e: 'go-pack', orderId: number): void
}>()

const detail = ref<any>(null)
const scanTrackingNo = ref('')
const activeTrackingNo = ref('')
const pickRemark = ref('')
const images = ref<string[]>([])
const cameraImages = ref<string[]>([])
const photoReady = ref(false)
const cameraVisible = ref(false)
const flowImagesVisible = ref(false)
const flowImageGroups = ref<any[]>([])
const videoRef = ref<HTMLVideoElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)
const scanInputRef = ref<any>(null)
let stream: MediaStream | null = null

const allImages = computed(() => [...images.value, ...cameraImages.value])
const items = computed<any[]>(() => detail.value?.items || [])
const pendingItems = computed(() => items.value.filter((x) => x.pickStatus !== 1))
const pickedItems = computed(() => items.value.filter((x) => x.pickStatus === 1))
const activeItem = computed(() => {
  if (!activeTrackingNo.value) return null
  return items.value.find((x) => String(x.trackingNo || '').trim() === activeTrackingNo.value) || null
})

watch(() => props.visible, async (v) => {
  if (v && props.orderId) {
    await loadDetail()
    resetCurrentStep()
    scanTrackingNo.value = props.initialTrackingNo || ''
    window.addEventListener('keydown', handleGlobalEnter)
    await nextTick()
    scanInputRef.value?.focus?.()
    if (scanTrackingNo.value) handleScanEnter()
  }
  if (!v) cleanup()
})

onBeforeUnmount(cleanup)

async function loadDetail() {
  if (!props.orderId) return
  const res = await adminOpsApi.orderPickDetail(props.orderId)
  detail.value = res.data
}

function resetCurrentStep() {
  activeTrackingNo.value = ''
  images.value = []
  cameraImages.value = []
  photoReady.value = false
  pickRemark.value = ''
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

  if (!activeItem.value && scanTrackingNo.value.trim()) {
    event.preventDefault()
    handleScanEnter()
    return
  }
  if (activeItem.value && photoReady.value) {
    event.preventDefault()
    pickCurrent()
  }
}

function handlePrimaryEnter() {
  if (activeItem.value && photoReady.value) {
    pickCurrent()
    return
  }
  handleScanEnter()
}

function handleScanEnter() {
  const trackingNo = scanTrackingNo.value.trim()
  if (!trackingNo) {
    ElMessage.warning('请先扫描或输入包裹单号')
    return
  }
  const matched = items.value.find((x) => String(x.trackingNo || '').trim() === trackingNo)
  if (!matched) {
    ElMessage.warning('当前订单内未找到该包裹单号')
    return
  }
  if (matched.pickStatus === 1) {
    ElMessage.warning('该包裹已拣货')
    return
  }
  resetCurrentStep()
  activeTrackingNo.value = trackingNo
  openCamera()
}

function onImageChange(file: any) {
  const raw = file.raw as File
  if (!raw) return
  const reader = new FileReader()
  reader.onload = (e) => {
    images.value.push(String(e.target?.result || ''))
    photoReady.value = true
  }
  reader.readAsDataURL(raw)
}

async function openCamera() {
  if (!activeItem.value) {
    ElMessage.warning('请先扫描订单内的小包裹单号')
    return
  }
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
  if (!video || !canvas) {
    ElMessage.warning('摄像头未就绪')
    return
  }
  canvas.width = video.videoWidth || 640
  canvas.height = video.videoHeight || 480
  const ctx = canvas.getContext('2d')
  if (!ctx) return
  ctx.drawImage(video, 0, 0, canvas.width, canvas.height)
  cameraImages.value.push(canvas.toDataURL('image/jpeg', 0.85))
  photoReady.value = true
  ElMessage.success('拍照成功')
  closeCamera()
}

async function pickCurrent() {
  if (!props.orderId || !activeItem.value?.trackingNo) return
  if (!photoReady.value) {
    ElMessage.warning('请先拍照或上传拣货图片')
    return
  }
  await adminOpsApi.orderPickScan(props.orderId, {
    trackingNo: activeItem.value.trackingNo,
    images: images.value.length ? images.value : undefined,
    cameraImages: cameraImages.value.length ? cameraImages.value : undefined,
    remark: pickRemark.value || undefined,
  })
  ElMessage.success('拣货成功')
  await loadDetail()
  emit('done')
  const remaining = pendingItems.value.length
  resetCurrentStep()
  scanTrackingNo.value = ''
  if (remaining === 0) {
    ElMessage.success('本订单全部拣货完成，已进入待打包')
    handleClose()
    emit('go-pack', props.orderId)
    return
  }
  await nextTick()
  scanInputRef.value?.focus?.()
}

function removeImage(i: number) {
  if (i < images.value.length) {
    images.value.splice(i, 1)
  } else {
    cameraImages.value.splice(i - images.value.length, 1)
  }
  photoReady.value = allImages.value.length > 0
}

async function openFlowImages() {
  if (!props.orderId) return
  const res = await adminOpsApi.orderFlowImages(props.orderId)
  flowImageGroups.value = res.data?.groups || []
  flowImagesVisible.value = true
}
</script>
