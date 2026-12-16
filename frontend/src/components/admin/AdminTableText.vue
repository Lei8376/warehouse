<template>
  <el-tooltip :content="display" :disabled="!overflow" placement="top" :show-after="220" popper-class="admin-table-tooltip">
    <component :is="clickable ? 'button' : 'span'" ref="element" class="admin-table-text"
      :class="{ 'admin-table-link': clickable }" :type="clickable ? 'button' : undefined"
      :tabindex="!clickable && overflow ? 0 : undefined" @mouseenter="measure" @focus="measure"
      @click="activate">{{ display }}</component>
  </el-tooltip>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'

const props = defineProps<{ text?: string | null; clickable?: boolean }>()
const emit = defineEmits<{ activate: [] }>()
const display = computed(() => props.text || '—')
const element = ref<HTMLElement>()
const overflow = ref(false)
let observer: ResizeObserver | undefined

function activate(event: MouseEvent) {
  if (!props.clickable) return
  event.stopPropagation()
  emit('activate')
}

function measure() {
  const node = element.value
  overflow.value = !!node && node.scrollWidth > node.clientWidth
}

onMounted(() => {
  measure()
  if (element.value) {
    observer = new ResizeObserver(measure)
    observer.observe(element.value)
  }
})
watch(display, measure, { flush: 'post' })
onUnmounted(() => observer?.disconnect())
</script>
