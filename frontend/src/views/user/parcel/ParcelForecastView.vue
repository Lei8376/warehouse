<template>
  <div class="w-full p-4 md:p-6">
    <div class="max-w-2xl bg-surface-container-lowest rounded-2xl p-6 shadow-card">
      <h2 class="text-2xl font-bold mb-1">包裹预报</h2>
      <p class="text-sm text-outline mb-6">填写快递单号即可预报，货物类别可选填。</p>
      <div class="space-y-4">
        <div>
          <label class="text-sm font-bold block mb-1">快递单号 *</label>
          <input v-model="trackingNo" class="input-field h-10" placeholder="请输入国内快递单号" />
        </div>
        <div>
          <label class="text-sm font-bold block mb-1">货物类别</label>
          <input v-model="goodsName" class="input-field h-10" placeholder="选填，如服装、电子产品" />
        </div>
        <button class="btn-primary h-10 px-5" :disabled="submitting" @click="handleSubmit">
          {{ submitting ? '提交中...' : '提交预报' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { parcelApi } from '@/api/parcel'

const trackingNo = ref('')
const goodsName = ref('')
const submitting = ref(false)

async function handleSubmit() {
  if (!trackingNo.value.trim()) {
    ElMessage.warning('请填写快递单号')
    return
  }
  submitting.value = true
  try {
    await parcelApi.forecast({
      trackingNo: trackingNo.value.trim(),
      goodsName: goodsName.value.trim() || undefined,
    })
    ElMessage.success('预报成功，包裹已进入待入库')
    trackingNo.value = ''
    goodsName.value = ''
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '预报失败')
  } finally {
    submitting.value = false
  }
}
</script>
