<template>
  <div class="p-6 w-full">
    <h2 class="text-xl font-bold mb-4">包裹退件</h2>
    <div class="flex gap-2 mb-4">
      <input v-model="keyword" class="input-field w-72" placeholder="搜索单号/客户" @keyup.enter="loadList" />
      <button class="btn-primary" @click="loadList">搜索</button>
    </div>
    <div class="bg-surface-container-lowest rounded-2xl overflow-x-auto">
      <table class="data-table min-w-[1080px]">
        <thead><tr><th>包裹</th><th>客户</th><th>状态</th><th>预约号</th><th>退件地址</th><th>备注</th><th>操作</th></tr></thead>
        <tbody>
          <tr v-for="item in list" :key="item.id">
            <td class="font-mono">{{ item.trackingNo }}</td>
            <td>{{ item.customerName || '-' }}</td>
            <td>{{ item.statusLabel }}</td>
            <td><input v-model="formMap[item.id].reservationNo" class="input-field h-9 w-36" /></td>
            <td><input v-model="formMap[item.id].returnAddress" class="input-field h-9 w-56" /></td>
            <td><input v-model="formMap[item.id].remark" class="input-field h-9 w-44" /></td>
            <td><button class="btn-primary h-9" @click="submitReturn(item)">确认退件</button></td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'

const keyword = ref('')
const list = ref<any[]>([])
const formMap = ref<Record<number, { reservationNo?: string; returnAddress?: string; remark?: string }>>({})

async function loadList() {
  const res = await adminOpsApi.packageList({ current: 1, size: 50, keyword: keyword.value || undefined })
  list.value = res.data?.records || []
  for (const item of list.value) {
    formMap.value[item.id] = formMap.value[item.id] || {}
  }
}

async function submitReturn(item: any) {
  const f = formMap.value[item.id] || {}
  await adminOpsApi.returnPackage({
    parcelId: item.id,
    reservationNo: f.reservationNo,
    returnAddress: f.returnAddress,
    remark: f.remark,
  })
  ElMessage.success('退件成功')
  loadList()
}

onMounted(loadList)
</script>
