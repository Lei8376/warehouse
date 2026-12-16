import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { warehouseApi } from '@/api/adminOps'

const storageKey = 'warehouse_inbound_station'

interface Warehouse {
  code: string
  name: string
  status: number
}

export const useWarehouseStationStore = defineStore('warehouseStation', () => {
  const warehouses = ref<Warehouse[]>([])
  const activeWarehouses = computed(() => warehouses.value.filter(warehouse => warehouse.status === 1))
  const currentCode = ref('')
  const loading = ref(false)
  const failed = ref(false)
  const locked = ref(false)
  let pending: Promise<void> | undefined
  let loaded = false

  function select(code: string) {
    if (locked.value || !activeWarehouses.value.some(warehouse => warehouse.code === code)) return
    currentCode.value = code
    localStorage.setItem(storageKey, code)
  }

  function load(refresh = false) {
    if (pending) return pending
    if (loaded && !refresh) return Promise.resolve()
    loading.value = true
    failed.value = false
    pending = warehouseApi.list().then(({ data }) => {
      warehouses.value = data || []
      const previous = currentCode.value || localStorage.getItem(storageKey)
      if (activeWarehouses.value.some(warehouse => warehouse.code === previous)) {
        currentCode.value = previous!
      } else {
        currentCode.value = activeWarehouses.value.length === 1 ? activeWarehouses.value[0]!.code : ''
      }
      loaded = true
    }).catch(() => {
      failed.value = true
    }).finally(() => {
      loading.value = false
      pending = undefined
    })
    return pending
  }

  return { warehouses, activeWarehouses, currentCode, loading, failed, locked, select, load }
})
