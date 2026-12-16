<template>
  <div class="w-full p-4 md:p-6">
    <el-card class="mb-4">
      <div class="flex items-center justify-between">
        <span class="text-base font-semibold">包裹预报</span>
        <el-button type="primary" @click="forecastDialog = true">新增预报</el-button>
      </div>
    </el-card>

    <el-card>
      <template #header>
        <div class="flex items-center justify-between">
          <span class="text-base font-semibold">我的包裹</span>
          <div class="flex items-center gap-3">
            <el-button type="success" :disabled="selectedInStockIds.length === 0" @click="submitPackRequest">
              申请打包（{{ selectedInStockIds.length }}）
            </el-button>
            <el-select v-model="filterStatus" placeholder="全部状态" clearable style="width:140px" @change="loadData">
              <el-option label="待签收" :value="5" />
              <el-option label="待入库" :value="10" />
              <el-option label="已入库" :value="20" />
            </el-select>
          </div>
        </div>
      </template>
      <el-table :data="tableData" v-loading="loading">
        <el-table-column label="选择" width="72">
          <template #default="{ row }">
            <el-checkbox
              v-if="row.status === 20"
              :model-value="selectedInStockIds.includes(row.id)"
              @change="onStockCheckChange(row.id, $event)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="trackingNo" label="快递单号" min-width="180" />
        <el-table-column prop="warehouseCode" label="仓库" min-width="120" />
        <el-table-column prop="goodsName" label="物品名称" min-width="140" />
        <el-table-column prop="status" label="状态" min-width="120">
          <template #default="{ row }">{{ statusText(row.status) }}</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="180">
          <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
        </el-table-column>
      </el-table>
      <div class="mt-3 flex justify-center" v-if="total > size">
        <el-pagination v-model:current-page="current" v-model:page-size="size" :total="total" layout="prev, pager, next" @change="loadData" />
      </div>
    </el-card>

    <el-dialog v-model="forecastDialog" title="包裹预报" width="520px">
      <div class="space-y-3">
        <el-input v-model="trackingNo" placeholder="请输入快递单号" />
      </div>
      <template #footer>
        <el-button @click="forecastDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForecast">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import request from '@/api/request'
import { useRouter } from 'vue-router'
import { parcelApi } from '@/api/parcel'
import { ElMessage } from 'element-plus'

const router = useRouter()
const loading = ref(false)
const submitting = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const filterStatus = ref<number | undefined>()
const selectedInStockIds = ref<number[]>([])
const forecastDialog = ref(false)
const trackingNo = ref('')

function statusText(status?: number) {
  const map: Record<number, string> = { 5: '待签收', 10: '待入库', 20: '已入库', 25: '待拣货', 30: '待打包', 40: '已打包', 50: '已发货' }
  return map[status || 0] || `状态${status ?? '-'}`
}
function formatDate(d?: string) {
  return d ? new Date(d).toLocaleString('zh-CN') : '-'
}
async function loadData() {
  loading.value = true
  try {
    const res: any = await request.get('/user/parcel/list', {
      params: { current: current.value, size: size.value, status: filterStatus.value },
    })
    tableData.value = res.data?.records || []
    total.value = res.data?.total || 0
    selectedInStockIds.value = selectedInStockIds.value.filter((id) =>
      tableData.value.some((p: any) => p.id === id && p.status === 20),
    )
  } finally {
    loading.value = false
  }
}
function onStockCheckChange(id: number, value: unknown) {
  if (value) {
    if (!selectedInStockIds.value.includes(id)) selectedInStockIds.value.push(id)
  } else {
    selectedInStockIds.value = selectedInStockIds.value.filter((x) => x !== id)
  }
}
async function submitPackRequest() {
  if (selectedInStockIds.value.length === 0) {
    ElMessage.warning('请先勾选已入库包裹')
    return
  }
  const selected = tableData.value.filter(parcel => selectedInStockIds.value.includes(parcel.id))
  sessionStorage.setItem('user_pack_apply_parcels', JSON.stringify(selected))
  await router.push('/user/pack/apply')
}
async function submitForecast() {
  if (!trackingNo.value.trim()) {
    ElMessage.warning('请填写快递单号')
    return
  }
  submitting.value = true
  try {
    await parcelApi.forecast({
      trackingNo: trackingNo.value.trim(),
    })
    ElMessage.success('预报成功，包裹已进入待签收')
    forecastDialog.value = false
    trackingNo.value = ''
    await loadData()
  } finally {
    submitting.value = false
  }
}

onMounted(loadData)
</script>
