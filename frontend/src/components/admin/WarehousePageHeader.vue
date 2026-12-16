<template>
  <header class="warehouse-heading">
    <h2 class="text-lg font-bold">{{ title }}</h2>
    <select class="admin-query-control" aria-label="当前仓库" :value="station.currentCode"
      :disabled="station.loading || station.locked || !station.activeWarehouses.length"
      @change="station.select(($event.target as HTMLSelectElement).value)">
      <option value="" disabled>{{ station.loading ? '加载中…' : station.activeWarehouses.length ? '选择仓库' : '暂无可用仓库' }}</option>
      <option v-for="item in station.activeWarehouses" :key="item.code" :value="item.code">{{ item.name || item.code }}</option>
    </select>
    <button v-if="station.failed" class="text-primary" @click="station.load(true)">重试</button>
    <div class="ml-auto flex gap-2">
      <button class="admin-query-button" :disabled="busy" @click="emit('refresh')">刷新</button>
      <slot />
    </div>
  </header>
</template>

<script setup lang="ts">
import { useWarehouseStationStore } from '@/store/warehouseStation'
defineProps<{ title: string; busy?: boolean }>()
const emit = defineEmits<{ refresh: [] }>()
const station = useWarehouseStationStore()
</script>

<style scoped>
.warehouse-heading { display: flex; flex-wrap: wrap; align-items: center; gap: .5rem 1.25rem; padding: 1rem 0 .125rem; }
.warehouse-heading select { appearance: auto; max-width: 14rem; }
.warehouse-heading :is(select,button), .warehouse-heading :slotted(a) { min-height: 1.875rem; padding-block: .125rem; }
</style>
