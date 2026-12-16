<template>
  <fieldset class="space-y-2">
    <legend class="mb-2 text-sm font-semibold">{{ label }}</legend>
    <div class="flex flex-wrap gap-2">
      <el-button :disabled="disabled || working || cameraOpen" @click="openCamera">打开摄像头</el-button>
      <el-button :disabled="disabled || working" @click="fileInput?.click()">上传照片</el-button>
      <input ref="fileInput" type="file" accept="image/*" capture="environment" class="hidden" @change="readPhoto" />
    </div>
    <div v-if="cameraOpen" class="space-y-2">
      <video ref="video" autoplay playsinline muted class="max-h-56 w-full rounded-lg bg-black"></video>
      <el-button type="primary" :disabled="disabled || working || !cameraReady" @keydown.enter.prevent @click="takePhoto">拍照（{{ photoShortcutLabel }}）</el-button>
      <el-button @click="closeCamera">关闭摄像头</el-button>
    </div>
    <img v-if="modelValue" :src="modelValue" :alt="label + '预览'" class="max-h-44 rounded-lg object-contain" />
    <p v-if="error" role="alert" class="text-sm text-error">{{ error }}</p>
  </fieldset>
</template>

<script setup lang="ts">
import { nextTick, onBeforeUnmount, ref } from 'vue'

import { usePhotoShortcut } from './usePhotoShortcut'

const props = defineProps<{ modelValue: string; label: string; disabled?: boolean }>()
const emit = defineEmits<{ 'update:modelValue': [photo: string]; 'busy-change': [busy: boolean] }>()
const fileInput = ref<HTMLInputElement>()
const video = ref<HTMLVideoElement>()
const cameraOpen = ref(false)
const cameraReady = ref(false)
const working = ref(false)
const error = ref('')
let stream: MediaStream | undefined
let cameraRequest = 0
let disposed = false

function compressedPhoto(source: CanvasImageSource, width: number, height: number) {
  const canvas = document.createElement('canvas')
  const context = canvas.getContext('2d')
  if (!context || !width || !height) throw new Error('照片尚未准备好')
  // Leave room for the data URL and its JSON envelope in existing TEXT columns.
  for (const maxEdge of [1200, 960, 800, 640, 480]) {
    const scale = Math.min(1, maxEdge / Math.max(width, height))
    canvas.width = Math.max(1, Math.round(width * scale))
    canvas.height = Math.max(1, Math.round(height * scale))
    context.drawImage(source, 0, 0, canvas.width, canvas.height)
    for (const quality of [0.75, 0.6, 0.45]) {
      const data = canvas.toDataURL('image/jpeg', quality)
      if (data.length <= 45_000) return data
    }
  }
  throw new Error('照片无法压缩，请靠近面单或箱体重拍')
}

function savePhoto(source: CanvasImageSource, width: number, height: number) {
  emit('update:modelValue', compressedPhoto(source, width, height))
  closeCamera()
}

async function readPhoto(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  working.value = true
  emit('busy-change', true)
  error.value = ''
  try {
    const bitmap = await createImageBitmap(file)
    try {
      if (!disposed) savePhoto(bitmap, bitmap.width, bitmap.height)
    } finally {
      bitmap.close()
    }
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '无法读取照片'
  } finally {
    working.value = false
    if (!disposed) emit('busy-change', false)
  }
}

async function openCamera() {
  const request = ++cameraRequest
  cameraOpen.value = true
  cameraReady.value = false
  error.value = ''
  await nextTick()
  try {
    const active = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' }, audio: false })
    if (request !== cameraRequest || !video.value) {
      active.getTracks().forEach(track => track.stop())
      return
    }
    stream = active
    video.value.srcObject = active
    await video.value.play()
    if (request === cameraRequest) cameraReady.value = true
  } catch {
    if (request !== cameraRequest) return
    closeCamera()
    error.value = '无法打开摄像头，请检查权限或上传实拍照片'
  }
}

function closeCamera() {
  cameraRequest++
  stream?.getTracks().forEach(track => track.stop())
  stream = undefined
  cameraReady.value = false
  cameraOpen.value = false
}

function canCapture() {
  const preview = video.value
  const focusedDialog = document.activeElement?.closest('[role="dialog"]')
  return Boolean(preview && preview.getClientRects().length && cameraReady.value && !working.value && !props.disabled
    && (!focusedDialog || focusedDialog.contains(preview)))
}

function takePhoto() {
  const preview = video.value
  if (!preview || !canCapture()) return false
  error.value = ''
  try {
    savePhoto(preview, preview.videoWidth, preview.videoHeight)
    return true
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '拍照失败'
    return false
  }
}

const photoShortcutLabel = usePhotoShortcut(canCapture, takePhoto)

defineExpose({ openCamera, closeCamera })

onBeforeUnmount(() => {
  disposed = true
  closeCamera()
})
</script>
