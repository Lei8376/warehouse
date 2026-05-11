<template>
  <div class="w-full p-4 md:p-6 pb-28">
    <header class="mb-4">
      <h2 class="text-2xl font-bold">我的包裹</h2>
      <p class="text-sm text-outline">仅已入库包裹可勾选申请打包</p>
    </header>

    <div class="bg-surface-container-lowest rounded-xl p-3 mb-3 shadow-card flex flex-wrap gap-2">
      <input v-model="keyword" class="input-field h-10 w-72" placeholder="快递单号/仓库名称" />
      <select v-model="warehouse" class="input-field h-10 w-52">
        <option value="">全部仓库</option>
        <option v-for="w in warehouseOptions" :key="w" :value="w">{{ w }}</option>
      </select>
      <button class="btn-primary h-10 px-4" @click="loadList">搜索</button>
      <button class="btn-secondary h-10 px-4" @click="resetQuery">重置</button>
    </div>

    <div class="space-y-2">
      <div v-for="item in filteredList" :key="item.id" class="bg-surface-container-lowest rounded-xl p-3 shadow-card">
        <div class="flex items-center justify-between gap-2">
          <div class="flex items-center gap-2">
            <input
              type="checkbox"
              class="rounded"
              :disabled="item.status !== 20"
              :checked="selectedIds.includes(item.id)"
              @change="toggleOne(item.id, ($event.target as HTMLInputElement).checked)"
            />
            <p class="font-mono font-bold text-primary">{{ item.trackingNo || '-' }}</p>
          </div>
          <button class="btn-secondary h-7 px-2 text-xs" @click="item._expand = !item._expand">{{ item._expand ? '收起' : '展开' }}</button>
        </div>
        <div class="mt-1 text-xs text-outline flex flex-wrap gap-2">
          <span>仓库：{{ item.warehouseCode || '沐杰集运仓库' }}</span>
          <span>重量：{{ item.receiveWeight || item.forecastWeight || 0 }} kg</span>
          <span>状态：{{ statusText(item.status) }}</span>
        </div>
        <div v-if="item._expand" class="mt-2 text-xs text-on-surface-variant">
          <p>物品：{{ item.goodsName || '-' }}</p>
          <p>备注：{{ item.remark || '-' }}</p>
          <p>入库时间：{{ formatDate(item.inTime) }}</p>
        </div>
      </div>
      <div v-if="!filteredList.length" class="text-sm text-outline bg-surface-container-lowest rounded-xl p-6 text-center">暂无包裹</div>
    </div>

    <div class="fixed left-0 right-0 bottom-0 z-30 bg-surface-container-lowest border-t border-surface-container p-3">
      <div class="max-w-5xl mx-auto flex items-center justify-between gap-3">
        <label class="text-sm flex items-center gap-2">
          <input type="checkbox" class="rounded" :checked="allChecked" @change="toggleAll(($event.target as HTMLInputElement).checked)" />
          全选
        </label>
        <p class="text-sm">已选 {{ selectedIds.length }} 件</p>
        <button class="btn-primary h-10 px-4" :disabled="!selectedIds.length" @click="goApply">申请打包</button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { parcelApi } from '@/api/parcel'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const list = ref<any[]>([])
const selectedIds = ref<number[]>([])
const keyword = ref('')
const warehouse = ref('')

const warehouseOptions = computed(() => [...new Set(list.value.map((x) => x.warehouseCode).filter(Boolean))] as string[])
const filteredList = computed(() => {
  return list.value.filter((x) => {
    const kw = keyword.value.trim().toLowerCase()
    const passKw = !kw || String(x.trackingNo || '').toLowerCase().includes(kw) || String(x.warehouseCode || '').toLowerCase().includes(kw)
    const passWh = !warehouse.value || x.warehouseCode === warehouse.value
    return passKw && passWh
  })
})
const selectableIds = computed(() => filteredList.value.filter((x) => x.status === 20).map((x) => x.id))
const allChecked = computed(() => selectableIds.value.length > 0 && selectableIds.value.every((id) => selectedIds.value.includes(id)))

function statusText(status?: number) {
  const map: Record<number, string> = { 5: '待签收', 10: '待入库', 20: '已入库', 25: '待拣货', 30: '待打包', 40: '已打包', 50: '已发货' }
  return map[status || 0] || `状态${status ?? '-'}`
}
function formatDate(v?: string) {
  return v ? new Date(v).toLocaleString('zh-CN') : '-'
}
async function loadList() {
  const status = route.query.status ? Number(route.query.status) : undefined
  const res: any = await parcelApi.myList({ current: 1, size: 200, status })
  list.value = (res.data?.records || []).map((x: any) => ({ ...x, _expand: false }))
  selectedIds.value = selectedIds.value.filter((id) => list.value.some((x) => x.id === id && x.status === 20))
}
function toggleOne(id: number, checked: boolean) {
  if (checked) {
    if (!selectedIds.value.includes(id)) selectedIds.value.push(id)
  } else {
    selectedIds.value = selectedIds.value.filter((x) => x !== id)
  }
}
function toggleAll(checked: boolean) {
  if (checked) selectedIds.value = [...new Set([...selectedIds.value, ...selectableIds.value])]
  else selectedIds.value = selectedIds.value.filter((id) => !selectableIds.value.includes(id))
}
function resetQuery() {
  keyword.value = ''
  warehouse.value = ''
  loadList()
}
function goApply() {
  const selected = list.value.filter((x) => selectedIds.value.includes(x.id))
  if (!selected.length) {
    ElMessage.warning('请先选择已入库包裹')
    return
  }
  sessionStorage.setItem('user_pack_apply_parcels', JSON.stringify(selected))
  router.push('/user/pack/apply')
}

onMounted(loadList)
</script>
