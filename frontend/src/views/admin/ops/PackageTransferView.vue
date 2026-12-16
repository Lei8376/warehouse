<template>
  <div class="p-6 w-full">
    <h2 class="text-xl font-bold mb-4">包裹转移</h2>
    <div class="flex gap-2 mb-4">
      <input v-model="keyword" class="input-field w-72" placeholder="搜索单号/客户" @keyup.enter="loadList" />
      <button class="btn-primary" @click="loadList">搜索</button>
    </div>
    <div class="bg-surface-container-lowest rounded-2xl overflow-x-auto">
      <table class="data-table min-w-[980px]">
        <thead><tr><th>包裹</th><th>当前客户</th><th>状态</th><th>新客户ID</th><th>原因</th><th>操作</th></tr></thead>
        <tbody>
          <tr v-for="item in list" data-detail @click="inspectRow($event, item)" :class="{ 'is-selected': inspected?.id === item.id }" :key="item.id">
            <td class="font-mono">{{ item.trackingNo }}</td>
            <td>{{ item.customerName || '-' }}</td>
            <td>{{ item.statusLabel }}</td>
            <td><input v-model.number="formMap[item.id].newUserId" type="number" class="input-field h-9 w-36" /></td>
            <td><input v-model="formMap[item.id].reason" class="input-field h-9 w-56" /></td>
            <td><button class="btn-primary h-9" @click="submitTransfer(item)">确认转移</button></td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
  <BusinessRecord v-model="inspected" type="parcel" :rows="list" />
</template>

<script setup lang="ts">
const inspected = ref<any>(null)
function inspectRow(event: MouseEvent, row: any) {
  if (!(event.target as Element).closest('input,button,a,label,select,textarea')) inspected.value = row
}
import BusinessRecord from '@/components/admin/BusinessRecord.vue' 
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'

const keyword = ref('')
const list = ref<any[]>([])
const formMap = ref<Record<number, { newUserId?: number; reason?: string }>>({})

async function loadList() {
  const res = await adminOpsApi.packageList({ current: 1, size: 50, keyword: keyword.value || undefined })
  list.value = res.data?.records || []
  for (const item of list.value) {
    formMap.value[item.id] = formMap.value[item.id] || {}
  }
}

async function submitTransfer(item: any) {
  const f = formMap.value[item.id] || {}
  if (!f.newUserId) {
    ElMessage.warning('请输入新客户ID')
    return
  }
  await adminOpsApi.transferPackage({ parcelId: item.id, newUserId: f.newUserId, reason: f.reason })
  ElMessage.success('转移成功')
  loadList()
}

onMounted(loadList)
</script>
