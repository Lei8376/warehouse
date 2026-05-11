<template>
  <el-dialog :model-value="visible" width="860px" title="流程图片" @close="emit('update:visible', false)">
    <div class="max-h-[70vh] overflow-y-auto space-y-4">
      <div class="flex justify-end">
        <el-button size="small" @click="downloadAll">全部下载</el-button>
      </div>
      <div v-for="group in visibleGroups" :key="group.stage" class="border rounded-xl p-3">
        <p class="text-sm font-bold mb-2">{{ group.title }}</p>
        <div v-if="group.images?.length" class="grid grid-cols-6 gap-2">
          <div v-for="(img, idx) in group.images" :key="idx" class="border rounded-lg overflow-hidden">
            <img :src="img" class="w-full h-20 object-cover cursor-pointer" @click="preview = img" />
            <button class="w-full text-xs py-1 bg-surface-container" @click="downloadOne(group.stage, Number(idx), img)">下载</button>
          </div>
        </div>
        <p v-else class="text-xs text-outline">暂无图片</p>
      </div>
    </div>
  </el-dialog>
  <el-dialog v-model="previewVisible" width="70vw" title="图片预览">
    <img :src="preview" class="max-h-[75vh] mx-auto object-contain" />
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'

const props = defineProps<{ visible: boolean; groups: any[]; bizNo?: string; bizType?: 'ORDER' | 'PARCEL' }>()
const emit = defineEmits<{ (e: 'update:visible', v: boolean): void }>()
const preview = ref('')
const previewVisible = computed({
  get: () => !!preview.value,
  set: (v: boolean) => { if (!v) preview.value = '' },
})
const visibleGroups = computed(() => (props.groups || []).filter((g: any) => g.visible !== false))

function downloadOne(stage: string, idx: number, url: string) {
  const prefix = props.bizType === 'ORDER' ? (props.bizNo || '订单') : (props.bizNo || '包裹')
  const filename = `${prefix}_${stage}_${idx + 1}.jpg`
  if (url.startsWith('data:')) {
    const arr = url.split(',')
    const mime = arr[0].match(/:(.*?);/)?.[1] || 'image/jpeg'
    const bstr = atob(arr[1] || '')
    let n = bstr.length
    const u8arr = new Uint8Array(n)
    while (n--) u8arr[n] = bstr.charCodeAt(n)
    const blob = new Blob([u8arr], { type: mime })
    const blobUrl = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = blobUrl
    a.download = filename
    a.click()
    URL.revokeObjectURL(blobUrl)
    return
  }
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.target = '_blank'
  a.click()
}

function downloadAll() {
  visibleGroups.value.forEach((g: any) => (g.images || []).forEach((img: string, idx: number) => downloadOne(g.stage, idx, img)))
}
</script>
