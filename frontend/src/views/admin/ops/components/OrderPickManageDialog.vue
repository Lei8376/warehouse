<template>
  <el-dialog :model-value="visible" width="1220px" @close="emit('update:visible', false)" destroy-on-close>
    <template #header>
      <span class="font-bold">拣货管理（P2）：{{ detail?.orderNo || '-' }}</span>
    </template>
    <div class="space-y-3">
      <div class="flex gap-2 flex-wrap">
        <el-button type="primary" @click="openCreate">新增</el-button>
        <el-button @click="openEditSelected">修改选中</el-button>
        <el-button type="danger" plain @click="deleteSelected">删除选中</el-button>
        <el-button type="danger" plain @click="removeSelected">批量删除</el-button>
        <el-button @click="batchRemark">批量备注</el-button>
        <el-button @click="batchChangeStatus(1)">批量改状态: 已拣货</el-button>
        <el-button @click="batchChangeStatus(0)">批量改状态: 未拣货</el-button>
        <el-button @click="exportItems">导出</el-button>
        <el-button type="danger" plain @click="deleteOrder">删除订单</el-button>
      </div>

      <el-table :data="detail?.items || []" border height="420" @selection-change="onSelectionChange">
        <el-table-column type="selection" width="48" />
        <el-table-column label="订单号" min-width="140">
          <template #default>{{ detail?.orderNo || '-' }}</template>
        </el-table-column>
        <el-table-column label="用户/客户代码" min-width="140">
          <template #default>{{ detail?.userId || '-' }} / {{ detail?.customerCode || '-' }}</template>
        </el-table-column>
        <el-table-column label="收货人" min-width="100"><template #default>{{ detail?.receiverName || '-' }}</template></el-table-column>
        <el-table-column label="电话" min-width="120"><template #default>{{ detail?.receiverPhone || '-' }}</template></el-table-column>
        <el-table-column label="地址" min-width="180"><template #default>{{ detail?.receiverAddress || '-' }}</template></el-table-column>
        <el-table-column label="护照" min-width="100"><template #default>{{ detail?.receiverPassport || '-' }}</template></el-table-column>
        <el-table-column label="邮编" min-width="90"><template #default>{{ detail?.receiverPostCode || '-' }}</template></el-table-column>
        <el-table-column label="仓库" min-width="90"><template #default>{{ detail?.warehouseCode || '-' }}</template></el-table-column>
        <el-table-column prop="trackingNo" label="包裹单号" min-width="150" />
        <el-table-column prop="goodsName" label="物品名" min-width="120" />
        <el-table-column prop="itemWeight" label="物品重量(kg)" min-width="120" />
        <el-table-column prop="shelfNo" label="货位" min-width="110" />
        <el-table-column label="备注" min-width="120">
          <template #default="{ row }">{{ row.remark || '-' }}</template>
        </el-table-column>
        <el-table-column label="拣货状态" min-width="110">
          <template #default="{ row }">
            <el-tag :type="row.pickStatus === 1 ? 'success' : 'warning'">{{ row.pickStatus === 1 ? '已拣货' : '未拣货' }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <template #footer>
      <el-button @click="emit('update:visible', false)">关闭</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="editVisible" :title="editMode === 'create' ? '新增待拣货包裹' : '修改待拣货包裹'" width="760px">
    <div class="grid grid-cols-2 gap-3">
      <el-input v-model="editForm.orderNo" placeholder="订单号" disabled />
      <el-input v-model="editForm.userCustomer" placeholder="用户ID/客户代码" disabled />
      <el-input v-model="editForm.receiverName" placeholder="收货人" />
      <el-input v-model="editForm.receiverPhone" placeholder="电话" />
      <el-input v-model="editForm.receiverAddress" placeholder="地址" />
      <el-input v-model="editForm.receiverPassport" placeholder="护照" />
      <el-input v-model="editForm.receiverPostCode" placeholder="邮编" />
      <el-input v-model="editForm.warehouseCode" placeholder="仓库" />
      <el-input v-model="editForm.trackingNo" placeholder="包裹单号" />
      <el-input v-model="editForm.goodsName" placeholder="物品名" />
      <el-input-number v-model="editForm.itemWeight" :min="0" :precision="2" placeholder="物品重量" />
      <el-input v-model="editForm.shelfNo" placeholder="货位" />
      <el-input v-model="editForm.remark" class="col-span-2" placeholder="备注" />
    </div>
    <template #footer>
      <el-button @click="editVisible = false">取消</el-button>
      <el-button type="primary" @click="saveEdit">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { confirmDeletion } from '@/utils/confirmDeletion'
import { ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'

const props = defineProps<{ visible: boolean; orderId?: number }>()
const emit = defineEmits<{ (e: 'update:visible', v: boolean): void; (e: 'done'): void }>()

const detail = ref<any>(null)
const selectedRows = ref<any[]>([])
const editVisible = ref(false)
const editMode = ref<'create' | 'edit'>('create')
const editForm = ref<any>({
  itemId: undefined,
  orderNo: '',
  userCustomer: '',
  receiverName: '',
  receiverPhone: '',
  receiverAddress: '',
  receiverPassport: '',
  receiverPostCode: '',
  warehouseCode: '',
  trackingNo: '',
  goodsName: '',
  itemWeight: undefined,
  shelfNo: '',
  remark: '',
})

watch(() => props.visible, async (v) => {
  if (v && props.orderId) {
    await loadDetail()
    selectedRows.value = []
  }
})

async function loadDetail() {
  if (!props.orderId) return
  const res = await adminOpsApi.orderPickDetail(props.orderId)
  detail.value = res.data
}

async function removeSelected() {
  if (!props.orderId || !selectedRows.value.length) {
    ElMessage.warning('请先选择行')
    return
  }
  const orderId = props.orderId
  const itemIds = selectedRows.value.map(x => x.itemId)
  try {
    await confirmDeletion(`订单中的 ${itemIds.length} 个包裹`, '操作只会移除包裹与订单的关联。', '移除')
  } catch { return }
  await adminOpsApi.orderPickRemove(orderId, { itemIds })
  ElMessage.success('删除成功')
  await loadDetail()
  emit('done')
}

function deleteSelected() {
  return removeSelected()
}

function onSelectionChange(rows: any[]) {
  selectedRows.value = rows
}

async function batchRemark() {
  if (!props.orderId || !selectedRows.value.length) {
    ElMessage.warning('请先选择行')
    return
  }
  try {
    const { value } = await ElMessageBox.prompt('请输入批量备注', '批量备注')
    await adminOpsApi.writeOperationLog({
      operationType: 'ORDER_PICK_BATCH_REMARK',
      targetType: 'ORDER',
      targetId: props.orderId,
      targetNo: detail.value?.orderNo,
      description: value || '',
      extra: { itemIds: selectedRows.value.map(x => x.itemId) },
    })
    ElMessage.success('批量备注已记录')
  } catch {
    // cancelled
  }
}

async function batchChangeStatus(pickStatus: number) {
  if (!props.orderId || !selectedRows.value.length) {
    ElMessage.warning('请先选择行')
    return
  }
  await adminOpsApi.orderPickBatchStatus(props.orderId, {
    itemIds: selectedRows.value.map(x => x.itemId),
    pickStatus,
  })
  ElMessage.success('批量状态修改成功')
  await loadDetail()
  emit('done')
}

function exportItems() {
  const rows = (selectedRows.value.length ? selectedRows.value : (detail.value?.items || []))
    .map((x: any) => [
      detail.value?.orderNo || '',
      x.trackingNo || '',
      x.goodsName || '',
      x.itemWeight || 0,
      x.shelfNo || '',
      x.pickStatus === 1 ? '已拣货' : '未拣货',
    ])
  const header = ['订单号', '包裹单号', '物品名', '重量', '货位', '拣货状态']
  const csv = [header.join(','), ...rows.map((r: any[]) => r.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(','))].join('\n')
  const blob = new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `pick-manage-${Date.now()}.csv`
  a.click()
  URL.revokeObjectURL(url)
}

function openCreate() {
  editMode.value = 'create'
  editForm.value = {
    itemId: undefined,
    orderNo: detail.value?.orderNo || '',
    userCustomer: `${detail.value?.userId || '-'} / ${detail.value?.customerCode || '-'}`,
    receiverName: detail.value?.receiverName || '',
    receiverPhone: detail.value?.receiverPhone || '',
    receiverAddress: detail.value?.receiverAddress || '',
    receiverPassport: detail.value?.receiverPassport || '',
    receiverPostCode: detail.value?.receiverPostCode || '',
    warehouseCode: detail.value?.warehouseCode || '',
    trackingNo: '',
    goodsName: '',
    itemWeight: undefined,
    shelfNo: '',
    remark: '',
  }
  editVisible.value = true
}

function openEdit(row: any) {
  editMode.value = 'edit'
  editForm.value = {
    itemId: row.itemId,
    orderNo: detail.value?.orderNo || '',
    userCustomer: `${detail.value?.userId || '-'} / ${detail.value?.customerCode || '-'}`,
    receiverName: detail.value?.receiverName || '',
    receiverPhone: detail.value?.receiverPhone || '',
    receiverAddress: detail.value?.receiverAddress || '',
    receiverPassport: detail.value?.receiverPassport || '',
    receiverPostCode: detail.value?.receiverPostCode || '',
    warehouseCode: detail.value?.warehouseCode || '',
    trackingNo: row.trackingNo || '',
    goodsName: row.goodsName || '',
    itemWeight: row.itemWeight || undefined,
    shelfNo: row.shelfNo || '',
    remark: row.remark || '',
  }
  editVisible.value = true
}

function openEditSelected() {
  if (selectedRows.value.length !== 1) {
    ElMessage.warning('请先且仅选中一行')
    return
  }
  openEdit(selectedRows.value[0])
}

async function saveEdit() {
  if (!props.orderId) return
  if (!editForm.value.trackingNo) {
    ElMessage.warning('请填写包裹单号')
    return
  }
  if (editMode.value === 'create') {
    await adminOpsApi.orderPickAdd(props.orderId, { trackingNo: editForm.value.trackingNo })
    ElMessage.success('新增成功')
  } else {
    await adminOpsApi.orderPickUpdate(props.orderId, {
      itemId: editForm.value.itemId,
      receiverName: editForm.value.receiverName,
      receiverPhone: editForm.value.receiverPhone,
      receiverAddress: editForm.value.receiverAddress,
      receiverPassport: editForm.value.receiverPassport,
      receiverPostCode: editForm.value.receiverPostCode,
      warehouseCode: editForm.value.warehouseCode,
      trackingNo: editForm.value.trackingNo,
      goodsName: editForm.value.goodsName,
      itemWeight: editForm.value.itemWeight,
      shelfNo: editForm.value.shelfNo,
      remark: editForm.value.remark,
    })
    ElMessage.success('修改成功')
  }
  editVisible.value = false
  await loadDetail()
  emit('done')
}

async function deleteOrder() {
  if (!props.orderId) return
  const orderId = props.orderId
  try {
    await confirmDeletion(`整个订单「${detail.value?.orderNo || orderId}」`, '系统将回退该订单下包裹的状态。')
  } catch { return }
  await adminOpsApi.orderPickDeleteOrder(orderId)
  ElMessage.success('订单已删除并回退包裹状态')
  emit('done')
  emit('update:visible', false)
}
</script>
