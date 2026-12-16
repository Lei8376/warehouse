<template>
  <div class="admin-query-dates" role="group" :aria-label="label + '日期范围'">
    <select class="admin-query-control date-preset" :aria-label="label + '日期快捷选择'" :value="preset" @change="chooseDates(($event.target as HTMLSelectElement).value)">
      <option value="">{{ label }}日期</option><option value="1">今天</option><option value="-1">昨天</option>
      <option value="7">近7天</option><option value="30">近30天</option>
    </select>
    <input v-model="from" type="date" class="admin-query-control" :aria-label="label + '开始日期'" @input="preset = ''" @keydown.enter.prevent="emit('search')" />
    <span>至</span>
    <input v-model="to" type="date" class="admin-query-control" :aria-label="label + '结束日期'" @input="preset = ''" @keydown.enter.prevent="emit('search')" />
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
defineProps<{ label: string }>()
const from = defineModel<string>('from', { required: true })
const to = defineModel<string>('to', { required: true })
const emit = defineEmits<{ search: [] }>()
const preset = ref('')
watch([from, to], () => { if (!from.value && !to.value) preset.value = '' })
function chooseDates(value: string) {
  preset.value = value
  const today = new Date()
  function day(offset: number) {
    const date = new Date(today.getFullYear(), today.getMonth(), today.getDate() + offset)
    return [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'), String(date.getDate()).padStart(2, '0')].join('-')
  }
  from.value = value ? day(value === '-1' ? -1 : 1 - Number(value)) : ''
  to.value = value ? day(value === '-1' ? -1 : 0) : ''
  emit('search')
}
</script>

<style scoped>
.date-preset { max-width: 7.5rem; padding-right: .375rem; appearance: auto; }
</style>
