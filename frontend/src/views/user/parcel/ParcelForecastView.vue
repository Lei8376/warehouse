<template>
  <div class="w-full p-4 md:p-6">
    <div class="max-w-2xl bg-surface-container-lowest rounded-2xl p-6 shadow-card">
      <h2 class="text-2xl font-bold mb-1">包裹预报</h2>
      <p class="text-sm text-outline mb-6">填写国内快递单号。可以选填库位，仓库会在到货时核对空闲情况；已入库的无主件会自动关联。</p>
      <div class="space-y-4">
        <div>
          <label class="text-sm font-bold block mb-1">快递单号 *</label>
          <input v-model.trim="trackingNo" maxlength="64" class="input-field h-10" placeholder="请输入国内快递单号" />
        </div>
        <div class="flex flex-wrap items-center gap-3 text-sm text-outline">
          <span>{{ loadingSlots ? '正在查询空闲库位…' : slotsAvailable ? '当前共有 ' + slots.length + ' 个空闲库位' : '暂时无法查询空闲库位' }}</span>
          <button type="button" class="text-primary" :disabled="loadingSlots" @click="loadSlots">刷新库位</button>
        </div>
        <label class="block text-sm">
          <span class="font-bold block mb-1">指定库位（选填）</span>
          <select v-model="preferredSlotCode" class="input-field h-10">
            <option value="">由仓库安排</option>
            <option v-for="slot in slots" :key="slot.code" :value="slot.code">
              {{ slot.warehouseName || slot.warehouseCode }} · {{ slot.code }}
            </option>
          </select>
        </label>
        <button class="btn-primary h-10 px-5" :disabled="submitting" @click="handleSubmit">
          {{ submitting ? '提交中...' : '提交预报' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { parcelApi } from '@/api/parcel'

const trackingNo = ref('')
const preferredSlotCode = ref('')
const slotsAvailable = ref(false)
const loadingSlots = ref(false)
const slots = ref<{ code: string; warehouseCode: string; warehouseName?: string }[]>([])

async function loadSlots() {
  if (loadingSlots.value) return
  loadingSlots.value = true
  try {
    const res = await parcelApi.availableSlots()
    slots.value = res.data ?? []
    slotsAvailable.value = true
    if (preferredSlotCode.value && !slots.value.some(slot => slot.code === preferredSlotCode.value)) {
      preferredSlotCode.value = ''
      ElMessage.warning('原选库位已不可用，可以重新选择或由仓库安排')
    }
  } catch {
    slotsAvailable.value = false
  } finally {
    loadingSlots.value = false
  }
}
onMounted(() => {
  void loadSlots()
  window.addEventListener('focus', loadSlots)
})
onBeforeUnmount(() => window.removeEventListener('focus', loadSlots))
const submitting = ref(false)

async function handleSubmit() {
  if (submitting.value) return
  if (!trackingNo.value.trim()) {
    ElMessage.warning('请填写快递单号')
    return
  }
  if (trackingNo.value.length > 64 || /[\s\x00-\x1f\x7f]/.test(trackingNo.value)) {
    ElMessage.warning('快递单号不能含空格或换行，最多 64 个字符')
    return
  }
  submitting.value = true
  try {
    const { data } = await parcelApi.forecast({
      trackingNo: trackingNo.value.trim(),
      preferredSlotCode: preferredSlotCode.value || undefined,
    })
    ElMessage.success(data?.inStock ? '已关联到在库包裹，可在我的包裹中查看实际库位'
      : data?.status === 10 ? (data?.claimed ? '已关联仓库登记的包裹，等待入库' : '预报成功，等待仓库入库')
      : '预报成功，等待仓库签收')
    trackingNo.value = ''
    preferredSlotCode.value = ''
    await loadSlots()
  } catch {
    await loadSlots()
  } finally {
    submitting.value = false
  }
}
</script>
