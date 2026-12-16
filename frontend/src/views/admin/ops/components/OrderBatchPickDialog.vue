<template>
  <el-dialog :model-value="visible" width="1180px" title="批量拣货" @close="emit('update:visible', false)" destroy-on-close>
    <div class="space-y-3">
      <div class="text-sm text-outline">
        <p>客户：{{ seedOrder?.nickname || seedOrder?.username || seedOrder?.customerName || '-' }} / {{ seedOrder?.customerCode || '-' }}，待拣货包裹 {{ rows.length }} 件</p>
        <p class="text-xs">UID：{{ seedOrder?.userId || '-' }}</p>
      </div>
      <div class="flex gap-2 flex-wrap">
        <el-upload action="#" :auto-upload="false" :show-file-list="false" :on-change="onImageChange">
          <el-button>上传批量拣货图片</el-button>
        </el-upload>
        <el-button @click="openCamera">摄像头拍照</el-button>
        <el-input v-model="remark" placeholder="批量拣货备注" class="w-72" />
        <span class="text-xs text-outline self-center">图片 {{ images.length + cameraImages.length }} 张</span>
      </div>
      <el-table :data="rows" border height="430" @selection-change="onSelectionChange">
        <el-table-column type="selection" width="48" />
        <el-table-column prop="orderNo" label="订单号" min-width="140" />
        <el-table-column prop="trackingNo" label="包裹单号" min-width="150" />
        <el-table-column prop="goodsName" label="物品名" min-width="120" />
        <el-table-column prop="itemWeight" label="重量" min-width="90" />
        <el-table-column prop="shelfNo" label="货位" min-width="110" />
        <el-table-column label="拣货状态" min-width="90">
          <template #default="{ row }">
            <el-tag :type="row.pickStatus === 1 ? 'success' : 'warning'">{{ row.pickStatus === 1 ? '已拣货' : '未拣货' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="下单时间" min-width="150" />
      </el-table>
    </div>
    <template #footer>
      <el-button @click="emit('update:visible', false)">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submitBatch">批量拣货/批量下架</el-button>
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
</template>

<script setup lang="ts">
import { usePhotoShortcut } from './usePhotoShortcut'
import { ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'

const props = defineProps<{ visible: boolean; seedOrder?: any }>()
const emit = defineEmits<{ (e: 'update:visible', v: boolean): void; (e: 'done'): void }>()
const rows = ref<any[]>([])
const selectedRows = ref<any[]>([])
const images = ref<string[]>([])
const cameraImages = ref<string[]>([])
const remark = ref('')
const submitting = ref(false)
const cameraVisible = ref(false)
const videoRef = ref<HTMLVideoElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)
let stream: MediaStream | null = null

watch(() => props.visible, async (v) => {
  if (!v) {
    closeCamera()
    return
  }
  await loadRows()
})

async function loadRows() {
  rows.value = []
  selectedRows.value = []
  images.value = []
  cameraImages.value = []
  remark.value = ''
  const userId = props.seedOrder?.userId
  const customerCode = props.seedOrder?.customerCode
  if (!userId && !customerCode) return
  const res = await adminOpsApi.orderList({ status: 'PENDING_PICK', size: 100, userId, customerCode })
  const orders = res.data?.records || []
  for (const o of orders) {
    const detail = await adminOpsApi.orderPickDetail(o.id)
    const items = detail.data?.items || []
    rows.value.push(...items.map((x: any) => ({
      orderId: o.id,
      orderNo: o.orderNo,
      trackingNo: x.trackingNo,
      goodsName: x.goodsName,
      itemWeight: x.itemWeight,
      shelfNo: x.shelfNo,
      pickStatus: x.pickStatus,
      createdAt: o.createdAt ? new Date(o.createdAt).toLocaleString('zh-CN') : '-',
    })))
  }
}

function onSelectionChange(v: any[]) {
  selectedRows.value = v
}

function onImageChange(file: any) {
  const raw = file.raw as File
  if (!raw) return
  const reader = new FileReader()
  reader.onload = (e) => images.value.push(String(e.target?.result || ''))
  reader.readAsDataURL(raw)
}

async function openCamera() {
  cameraVisible.value = true
  await new Promise(r => setTimeout(r, 30))
  stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' }, audio: false })
  if (videoRef.value) videoRef.value.srcObject = stream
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
  if (!video || !canvas) return
  canvas.width = video.videoWidth || 640
  canvas.height = video.videoHeight || 480
  const ctx = canvas.getContext('2d')
  if (!ctx) return
  ctx.drawImage(video, 0, 0, canvas.width, canvas.height)
  cameraImages.value.push(canvas.toDataURL('image/jpeg', 0.85))
  ElMessage.success('已添加拍照图片')
}

async function submitBatch() {
  if (!selectedRows.value.length) {
    ElMessage.warning('请先选择包裹')
    return
  }
  submitting.value = true
  let ok = 0
  const failed: string[] = []
  for (const row of selectedRows.value) {
    try {
      await adminOpsApi.orderPickScan(row.orderId, {
        trackingNo: row.trackingNo,
        images: images.value.length ? images.value : undefined,
        cameraImages: cameraImages.value.length ? cameraImages.value : undefined,
        remark: remark.value || undefined,
      })
      ok += 1
    } catch (e: any) {
      failed.push(`${row.orderNo}/${row.trackingNo}: ${e?.response?.data?.message || '失败'}`)
    }
  }
  submitting.value = false
  await ElMessageBox.alert(`成功 ${ok} 条，失败 ${failed.length} 条${failed.length ? '\n\n' + failed.join('\n') : ''}`, '批量拣货结果')
  emit('done')
  emit('update:visible', false)
}
</script>
