<template>
  <form class="flex flex-wrap gap-2" @submit.prevent="submit(value)">
    <input ref="field" v-model.trim="value" @input="scheduleLookup" @compositionstart="cancelLookup" @compositionend="scheduleLookup" :disabled="busy" class="input-field h-10 w-72 max-w-full"
      autocomplete="off" maxlength="64" aria-label="原入库快递单号" :placeholder="placeholder" />
    <button class="btn-primary px-4" :disabled="busy || !value">{{ label }}</button>
    <button v-if="cameraAvailable && !hideCamera" type="button" class="btn-secondary px-4" :disabled="busy" @click="camera ? stop() : start()">
      {{ camera ? '关闭相机' : '相机扫码' }}
    </button>
  </form>
  <video v-if="camera" ref="video" autoplay playsinline muted class="mt-2 max-h-56 rounded bg-black" />
  <p v-if="error" role="alert" class="mt-1 text-sm text-error">{{ error }}</p>
</template>

<script setup lang="ts">
import { nextTick, onBeforeUnmount, ref } from 'vue'

const props = defineProps<{ label: string; placeholder: string; busy?: boolean; hideCamera?: boolean; autoLookup?: (code: string) => Promise<boolean> | boolean }>()
const emit = defineEmits<{ scan: [trackingNo: string] }>()
const cameraAvailable = typeof navigator.mediaDevices?.getUserMedia === 'function'

const field = ref<HTMLInputElement>()
const value = ref('')
const video = ref<HTMLVideoElement>()
const camera = ref(false)
const error = ref('')
let stream: MediaStream | undefined
let timer: number | undefined
let cameraRequest = 0
let lookupTimer: number | undefined
let lookupVersion = 0

function cancelLookup() {
  window.clearTimeout(lookupTimer)
  lookupVersion++
}

function scheduleLookup(event: Event) {
  cancelLookup()
  if ((event as InputEvent).isComposing || !props.autoLookup) return
  const version = lookupVersion
  const code = (event.target as HTMLInputElement).value.trim()
  if (!code || code.length > 64 || /\s/.test(code)) return
  lookupTimer = window.setTimeout(async () => {
    if (props.busy || version !== lookupVersion || value.value !== code) return
    try {
      if (await props.autoLookup?.(code) && version === lookupVersion && value.value === code) submit(code)
    } catch {
      // Keep the entered code available for an explicit search.
    }
  }, 450)
}

function submit(raw: string) {
  cancelLookup()
  if (props.busy) return
  const code = raw.trim()
  if (!code || code.length > 64 || /\s/.test(code)) {
    error.value = '二维码内容不是可识别的快递单号，请核对面单'
    return
  }
  error.value = ''
  stop()
  value.value = ''
  emit('scan', code)
}

async function start() {
  if (!cameraAvailable) return
  const request = ++cameraRequest
  error.value = ''
  camera.value = true
  await nextTick()
  try {
    const { default: decodeQr } = await import('jsqr')
    if (request !== cameraRequest) return
    const canvas = document.createElement('canvas')
    const context = canvas.getContext('2d', { willReadFrequently: true })
    if (!context) throw new Error('Canvas unavailable')
    const active = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' }, audio: false })
    if (request !== cameraRequest || !video.value) {
      active.getTracks().forEach(track => track.stop())
      return
    }
    stream = active
    video.value.srcObject = active
    await video.value.play()
    function check() {
      const frame = video.value
      if (request !== cameraRequest || !frame || !context) return
      if (frame.videoWidth > 0 && frame.videoHeight > 0) {
        const scale = Math.min(1, 1024 / Math.max(frame.videoWidth, frame.videoHeight))
        const width = Math.round(frame.videoWidth * scale)
        const height = Math.round(frame.videoHeight * scale)
        if (canvas.width !== width) canvas.width = width
        if (canvas.height !== height) canvas.height = height
        context.drawImage(frame, 0, 0, width, height)
        const pixels = context.getImageData(0, 0, width, height)
        const code = decodeQr(pixels.data, width, height)
        if (code) {
          stop()
          submit(code.data)
          return
        }
      }
      timer = window.setTimeout(check, 250)
    }
    check()
  } catch {
    if (request !== cameraRequest) return
    stop()
    error.value = '无法打开相机，请使用扫码枪或输入快递单号'
  }
}

function stop() {
  ++cameraRequest
  window.clearTimeout(timer)
  stream?.getTracks().forEach(track => track.stop())
  stream = undefined
  camera.value = false
}

function restore(code: string) {
  cancelLookup()
  value.value = code
}

defineExpose({
  focus: () => field.value?.focus(),
  hasActiveScan: () => Boolean(value.value.trim()) || camera.value,
  restore,
})
onBeforeUnmount(() => { cancelLookup(); stop() })
</script>
