<template>
  <el-dialog :model-value="visible" width="1100px" @close="emit('update:visible', false)" destroy-on-close>
    <template #header>
      <span class="font-bold">打包管理（P2）：{{ detail?.orderNo || '-' }}</span>
    </template>
    <div class="space-y-3">
      <div class="flex gap-3 flex-wrap">
        <el-select v-model="form.billingMethod" class="w-40">
          <el-option label="件包计费" value="PACKAGE" />
          <el-option label="订单计费" value="ORDER" />
        </el-select>
        <el-button @click="addBox">新增箱子</el-button>
        <el-button @click="openEditSelected">修改选中</el-button>
        <el-button type="danger" plain @click="deleteSelected">删除选中</el-button>
        <el-button @click="batchRemark">批量备注</el-button>
        <el-button @click="exportBoxes">导出</el-button>
      </div>
      <div v-for="(box, i) in form.boxes" :key="i" class="grid grid-cols-6 gap-2 border rounded-xl p-3">
        <el-checkbox v-model="box.checked" label="选中" />
        <el-input v-model="box.boxNo" placeholder="打包单号" />
        <el-input v-model="box.trackingNo" placeholder="快递单号" />
        <el-input v-model="box.boxSpecName" placeholder="箱子型号" />
        <el-input-number v-model="box.actualWeight" :min="0" :precision="3" placeholder="实重kg" />
        <el-input-number v-model="box.lengthCm" :min="0" :precision="2" placeholder="长cm" />
        <el-input-number v-model="box.widthCm" :min="0" :precision="2" placeholder="宽cm" />
        <el-input-number v-model="box.heightCm" :min="0" :precision="2" placeholder="高cm" />
        <el-input :model-value="calcVolumeM3(box)" placeholder="体积(m³)" disabled />
        <el-input :model-value="calcVolumeWeight(box)" placeholder="体积重(kg)" disabled />
        <el-input :model-value="calcBillingWeight(box)" placeholder="计费重(kg)" disabled />
        <el-input-number v-model="box.boxFee" :min="0" :precision="2" placeholder="箱子费" />
        <el-upload action="#" :auto-upload="false" :show-file-list="false" :on-change="(f:any)=>onImageChange(Number(i),f)">
          <el-button>上传图片</el-button>
        </el-upload>
        <el-input :model-value="`${(box.images || []).length} 张`" placeholder="图片" disabled />
        <el-input v-model="box.remark" placeholder="备注信息" />
      </div>
    </div>
    <template #footer>
      <el-button @click="emit('update:visible', false)">关闭</el-button>
      <el-button type="primary" @click="submitPack">保存并打包</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'

const props = defineProps<{ visible: boolean; orderId?: number }>()
const emit = defineEmits<{ (e: 'update:visible', v: boolean): void; (e: 'done'): void }>()
const detail = ref<any>(null)
const form = ref<any>({ billingMethod: 'PACKAGE', boxes: [] })

watch(() => props.visible, async (v) => {
  if (v && props.orderId) {
    const res = await adminOpsApi.orderPackDetail(props.orderId)
    detail.value = res.data
    form.value = {
      billingMethod: res.data?.billingMethod || 'PACKAGE',
      boxes: res.data?.boxes?.length
        ? res.data.boxes.map((b: any) => ({ ...b, checked: false }))
        : [{ boxNo: `${res.data?.orderNo || 'BOX'}-1`, actualWeight: 0, checked: false }],
    }
  }
})

function addBox() {
  form.value.boxes.push({ boxNo: `${detail.value?.orderNo || 'BOX'}-${form.value.boxes.length + 1}`, actualWeight: 0, checked: false, images: [] })
}

function deleteSelected() {
  form.value.boxes = form.value.boxes.filter((b: any) => !b.checked)
}

function openEditSelected() {
  const selected = form.value.boxes.filter((b: any) => b.checked)
  if (selected.length !== 1) {
    ElMessage.warning('请先且仅选中一个箱子进行修改')
    return
  }
  ElMessage.success(`已选中箱子 ${selected[0].boxNo || ''}，可直接编辑其字段`)
}

async function batchRemark() {
  const selected = form.value.boxes.filter((b: any) => b.checked)
  if (!selected.length) {
    ElMessage.warning('请先选中箱子')
    return
  }
  try {
    const { value } = await ElMessageBox.prompt('请输入批量备注', '批量备注')
    selected.forEach((b: any) => { b.remark = value || '' })
    ElMessage.success('备注已写入选中箱子')
  } catch {
    // cancelled
  }
}

function exportBoxes() {
  const rows = (form.value.boxes || [])
    .map((b: any) => [detail.value?.orderNo || '', b.boxNo || '', b.trackingNo || '', b.boxSpecName || '', b.actualWeight || 0, b.lengthCm || 0, b.widthCm || 0, b.heightCm || 0, calcVolumeM3(b), calcVolumeWeight(b), calcBillingWeight(b), b.boxFee || 0, (b.images || []).length, b.remark || '', form.value.billingMethod || ''])
  const header = ['订单号', '箱子编号', '快递单号', '箱子型号', '重量', '长', '宽', '高', '体积', '体积重', '计费重', '箱子费', '图片数', '备注', '计费方式']
  const csv = [header.join(','), ...rows.map((r: any[]) => r.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(','))].join('\n')
  const blob = new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `pack-manage-${Date.now()}.csv`
  a.click()
  URL.revokeObjectURL(url)
}

async function submitPack() {
  if (!props.orderId) return
  await adminOpsApi.orderPackComplete(props.orderId, form.value)
  ElMessage.success('打包完成')
  emit('done')
  emit('update:visible', false)
}

function calcVolumeM3(box: any) {
  const l = Number(box.lengthCm || 0)
  const w = Number(box.widthCm || 0)
  const h = Number(box.heightCm || 0)
  return ((l * w * h) / 1000000).toFixed(5)
}
function calcVolumeWeight(box: any) {
  const l = Number(box.lengthCm || 0)
  const w = Number(box.widthCm || 0)
  const h = Number(box.heightCm || 0)
  return ((l * w * h) / 6000).toFixed(3)
}
function calcBillingWeight(box: any) {
  const actual = Number(box.actualWeight || 0)
  const volume = Number(calcVolumeWeight(box))
  return Math.max(actual, volume).toFixed(3)
}
function onImageChange(i: number, file: any) {
  const raw = file.raw as File
  if (!raw) return
  const reader = new FileReader()
  reader.onload = (e) => {
    if (!form.value.boxes[i].images) form.value.boxes[i].images = []
    form.value.boxes[i].images.push(String(e.target?.result || ''))
  }
  reader.readAsDataURL(raw)
}
</script>
