<template>
  <div class="page-container space-y-5">
    <!-- 标题栏 -->
    <header class="flex items-start justify-between gap-4">
      <div>
        <h2 class="page-title">仓库库位管理</h2>
        <p class="page-subtitle">可视化展示库位空闲/占用情况，支持手动新增和批量生成</p>
      </div>
      <div class="flex flex-wrap gap-2">
        <button @click="openAddDialog" class="btn-primary flex items-center gap-2">
          <span class="material-symbols-outlined text-base">add</span>新增库位
        </button>
        <button @click="openBatchDialog" class="btn-secondary flex items-center gap-2">
          <span class="material-symbols-outlined text-base">auto_awesome</span>批量生成
        </button>
      </div>
    </header>

    <!-- 仓库筛选 + 图例 -->
    <div class="flex flex-wrap items-center gap-3">
      <div class="flex items-center gap-2">
        <label class="text-sm text-on-surface-variant">仓库：</label>
        <select v-model="filterWarehouse" @change="loadSlots" class="input-field h-9 text-sm w-44">
          <option value="">全部仓库</option>
          <option v-for="wh in warehouseList" :key="wh.code" :value="wh.code">{{ wh.name }}</option>
        </select>
      </div>
      <div class="flex items-center gap-2 ml-auto">
        <span class="inline-flex items-center gap-1.5 text-xs text-on-surface-variant">
          <span class="w-4 h-4 rounded bg-success/20 border border-success/40 inline-block"></span>空闲
        </span>
        <span class="inline-flex items-center gap-1.5 text-xs text-on-surface-variant">
          <span class="w-4 h-4 rounded bg-primary/20 border border-primary/40 inline-block"></span>占用
        </span>
        <span class="inline-flex items-center gap-1.5 text-xs text-on-surface-variant">
          <span class="w-4 h-4 rounded bg-surface-container-high border border-outline/30 inline-block"></span>停用
        </span>
      </div>
    </div>

    <!-- 统计卡片 -->
    <div class="grid grid-cols-3 gap-3">
      <div class="card-surface rounded-2xl p-4 text-center">
        <p class="text-2xl font-bold text-on-surface">{{ slots.length }}</p>
        <p class="text-xs text-outline mt-1">总库位</p>
      </div>
      <div class="card-surface rounded-2xl p-4 text-center">
        <p class="text-2xl font-bold text-success">{{ freeCount }}</p>
        <p class="text-xs text-outline mt-1">空闲库位</p>
      </div>
      <div class="card-surface rounded-2xl p-4 text-center">
        <p class="text-2xl font-bold text-primary">{{ occupiedCount }}</p>
        <p class="text-xs text-outline mt-1">占用库位</p>
      </div>
    </div>

    <!-- 按行分组的可视化货架 -->
    <div v-if="loading" class="flex justify-center py-12">
      <div class="flex items-center gap-2 text-outline">
        <span class="material-symbols-outlined animate-spin">progress_activity</span>加载中...
      </div>
    </div>
    <div v-else-if="slots.length === 0" class="flex flex-col items-center justify-center py-16 gap-3 text-outline">
      <span class="material-symbols-outlined text-5xl">warehouse</span>
      <p>暂无库位配置，请点击"新增库位"或"批量生成"</p>
    </div>
    <div v-else class="space-y-6">
      <div v-for="(rowGroup, rowKey) in groupedByRow" :key="rowKey" class="card-surface rounded-2xl p-5">
        <div class="flex items-center gap-3 mb-4">
          <div class="w-8 h-8 rounded-xl bg-primary/10 flex items-center justify-center">
            <span class="material-symbols-outlined text-primary text-base">shelves</span>
          </div>
          <h3 class="font-bold text-on-surface">{{ rowKey }} 排</h3>
          <span class="text-xs text-outline ml-1">
            {{ rowGroup.flat().filter((s: any) => !s.occupied).length }} 空闲 /
            {{ rowGroup.flat().length }} 总计
          </span>
        </div>
        <!-- 层×位的网格 -->
        <div class="space-y-2">
          <div v-for="(layerSlots, li) in rowGroup" :key="li" class="flex items-center gap-2">
            <div class="w-10 text-center">
              <span class="text-xs font-bold text-outline">第{{ li + 1 }}层</span>
            </div>
            <div class="flex flex-wrap gap-2 flex-1">
              <div v-for="slot in layerSlots" :key="slot.id"
                :class="['slot-card', slot.status === 0 ? 'slot-disabled' : slot.occupied ? 'slot-occupied' : 'slot-free']"
                @click="openSlotDetail(slot)">
                <p class="text-xs font-bold leading-tight">{{ slot.fullSlotCode }}</p>
                <p v-if="slot.occupied" class="text-[10px] mt-0.5 truncate leading-tight text-on-surface">
                  {{ slot.customerName || '—' }}
                </p>
                <p v-if="slot.occupied" class="text-[9px] text-outline truncate leading-tight">
                  {{ slot.systemNo || slot.trackingNo || '' }}
                </p>
                <p v-else class="text-[10px] mt-0.5 text-success/80">空闲</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- ===== 新增/编辑库位弹框 ===== -->
    <div v-if="addDialog" class="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4" @click.self="addDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-7 w-full max-w-md shadow-primary-md">
        <h3 class="font-bold text-on-surface text-lg mb-5">{{ editingSlot?.id ? '编辑库位' : '新增库位' }}</h3>
        <div class="space-y-3">
          <div class="grid grid-cols-2 gap-3">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">仓库代码 *</label>
              <input v-model="addForm.warehouseCode" class="input-field text-sm" placeholder="如 WH-A1" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">仓库名称</label>
              <input v-model="addForm.warehouseName" class="input-field text-sm" placeholder="如 沐杰仓库" />
            </div>
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">区域</label>
              <input v-model="addForm.zoneCode" class="input-field text-sm" placeholder="如 A区" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">排号 *</label>
              <input v-model="addForm.rowNo" class="input-field text-sm" placeholder="如 A1" />
            </div>
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">层号 *</label>
              <input v-model.number="addForm.layerNo" type="number" min="1" class="input-field text-sm" placeholder="1" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">位号 *</label>
              <input v-model.number="addForm.slotNo" type="number" min="1" class="input-field text-sm" placeholder="1" />
            </div>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">
              库位编码（自动生成：排号-层-位，如 A1-3-5）
            </label>
            <div class="px-3 py-2 rounded-xl bg-surface-container text-sm font-mono text-primary font-bold">
              {{ previewCode || '—' }}
            </div>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">备注</label>
            <input v-model="addForm.remark" class="input-field text-sm" placeholder="可选" />
          </div>
        </div>
        <div class="flex gap-3 mt-5">
          <button @click="handleSaveSlot" :disabled="saving" class="btn-primary flex-1">
            {{ saving ? '保存中...' : '保存' }}
          </button>
          <button @click="addDialog = false" class="btn-secondary px-6">取消</button>
        </div>
      </div>
    </div>

    <!-- ===== 批量生成弹框 ===== -->
    <div v-if="batchDialog" class="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4" @click.self="batchDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-7 w-full max-w-md shadow-primary-md">
        <h3 class="font-bold text-on-surface text-lg mb-2">批量生成库位</h3>
        <p class="text-xs text-outline mb-5">自动生成指定排的所有层×位，跳过已存在的库位</p>
        <div class="space-y-3">
          <div class="grid grid-cols-2 gap-3">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">仓库代码 *</label>
              <input v-model="batchForm.warehouseCode" class="input-field text-sm" placeholder="如 WH-A1" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">仓库名称</label>
              <input v-model="batchForm.warehouseName" class="input-field text-sm" placeholder="如 沐杰仓库" />
            </div>
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">区域</label>
              <input v-model="batchForm.zoneCode" class="input-field text-sm" placeholder="如 A区" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">排号 *</label>
              <input v-model="batchForm.rowNo" class="input-field text-sm" placeholder="如 A1" />
            </div>
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">层数 *</label>
              <input v-model.number="batchForm.layers" type="number" min="1" max="20" class="input-field text-sm" placeholder="如 5" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">每层库位数 *</label>
              <input v-model.number="batchForm.slotsPerLayer" type="number" min="1" max="50" class="input-field text-sm" placeholder="如 10" />
            </div>
          </div>
          <div class="px-3 py-2 rounded-xl bg-primary/8 text-sm">
            将生成 <span class="font-bold text-primary">{{ batchForm.rowNo || '?' }}</span> 排，
            共 <span class="font-bold text-primary">{{ (batchForm.layers || 0) * (batchForm.slotsPerLayer || 0) }}</span> 个库位
            （{{ batchForm.layers || 0 }} 层 × {{ batchForm.slotsPerLayer || 0 }} 位）
          </div>
        </div>
        <div class="flex gap-3 mt-5">
          <button @click="handleBatchGenerate" :disabled="batchSaving" class="btn-primary flex-1">
            {{ batchSaving ? '生成中...' : '开始生成' }}
          </button>
          <button @click="batchDialog = false" class="btn-secondary px-6">取消</button>
        </div>
      </div>
    </div>

    <!-- ===== 库位详情弹框 ===== -->
    <div v-if="detailDialog && detailSlot" class="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4" @click.self="detailDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-7 w-full max-w-sm shadow-primary-md">
        <div class="flex items-start justify-between mb-5">
          <div>
            <h3 class="font-bold text-on-surface text-lg">{{ detailSlot.fullSlotCode }}</h3>
            <p class="text-xs text-outline mt-0.5">{{ detailSlot.warehouseName || detailSlot.warehouseCode }}</p>
          </div>
          <span :class="['px-3 py-1 rounded-full text-xs font-bold', detailSlot.occupied ? 'bg-primary/15 text-primary' : 'bg-success/15 text-success']">
            {{ detailSlot.occupied ? '已占用' : '空闲' }}
          </span>
        </div>

        <div v-if="detailSlot.occupied" class="space-y-3 mb-5">
          <div class="rounded-2xl bg-surface-container p-4 space-y-2">
            <div class="flex items-center gap-2">
              <span class="material-symbols-outlined text-primary text-base">person</span>
              <div>
                <p class="text-xs text-outline">客户</p>
                <p class="text-sm font-bold text-on-surface">{{ detailSlot.customerName || '—' }}</p>
              </div>
            </div>
            <div class="flex items-center gap-2">
              <span class="material-symbols-outlined text-outline text-base">barcode_reader</span>
              <div>
                <p class="text-xs text-outline">快递单号</p>
                <p class="text-sm font-bold text-on-surface font-mono">{{ detailSlot.trackingNo || '—' }}</p>
              </div>
            </div>
            <div v-if="detailSlot.systemNo" class="flex items-center gap-2">
              <span class="material-symbols-outlined text-outline text-base">tag</span>
              <div>
                <p class="text-xs text-outline">系统编号</p>
                <p class="text-sm font-bold text-on-surface font-mono">{{ detailSlot.systemNo }}</p>
              </div>
            </div>
            <div v-if="detailSlot.inTime" class="flex items-center gap-2">
              <span class="material-symbols-outlined text-outline text-base">schedule</span>
              <div>
                <p class="text-xs text-outline">入库时间</p>
                <p class="text-sm text-on-surface">{{ formatTime(detailSlot.inTime) }}</p>
              </div>
            </div>
          </div>
        </div>
        <div v-else class="flex flex-col items-center gap-2 py-4 mb-5">
          <span class="material-symbols-outlined text-success text-4xl">check_circle</span>
          <p class="text-sm text-on-surface-variant">该库位当前空闲，可接收入库</p>
        </div>

        <div class="flex gap-2">
          <button @click="editSlot(detailSlot)" class="btn-secondary flex-1 flex items-center justify-center gap-1.5">
            <span class="material-symbols-outlined text-base">edit</span>编辑
          </button>
          <button @click="deleteSlot(detailSlot)" :disabled="detailSlot.occupied"
            :class="['flex-1 flex items-center justify-center gap-1.5 px-4 py-2 rounded-xl text-sm font-bold transition-colors',
              detailSlot.occupied ? 'bg-surface-container text-outline cursor-not-allowed' : 'bg-error/10 text-error hover:bg-error/20']">
            <span class="material-symbols-outlined text-base">delete</span>删除
          </button>
          <button @click="detailDialog = false" class="btn-secondary px-4">关闭</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { confirmDeletion } from '@/utils/confirmDeletion'
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'

interface Slot {
  id: number; warehouseCode: string; warehouseName: string
  zoneCode: string; rowNo: string; layerNo: number; slotNo: number
  fullSlotCode: string; status: number; remark: string; occupied: boolean
  parcelId?: number; trackingNo?: string; systemNo?: string
  customerName?: string; customerCode?: string; inTime?: string
}

const loading = ref(false)
const slots = ref<Slot[]>([])
const filterWarehouse = ref('')

const freeCount = computed(() => slots.value.filter(s => !s.occupied && s.status !== 0).length)
const occupiedCount = computed(() => slots.value.filter(s => s.occupied).length)

const warehouseList = computed(() => {
  const map = new Map<string, string>()
  slots.value.forEach(s => { if (s.warehouseCode) map.set(s.warehouseCode, s.warehouseName || s.warehouseCode) })
  return Array.from(map.entries()).map(([code, name]) => ({ code, name }))
})

// 按 排(rowNo) → 层(layerNo) → 位(slotNo) 分组
const groupedByRow = computed(() => {
  const result: Record<string, Slot[][]> = {}
  const filtered = filterWarehouse.value
    ? slots.value.filter(s => s.warehouseCode === filterWarehouse.value)
    : slots.value
  for (const slot of filtered) {
    const row = slot.rowNo || '未分配'
    if (!result[row]) result[row] = []
    const layerIdx = (slot.layerNo || 1) - 1
    while (result[row].length <= layerIdx) result[row].push([])
    result[row][layerIdx].push(slot)
  }
  // 每层按位号排序
  for (const row of Object.values(result)) {
    for (const layer of row) {
      layer.sort((a, b) => (a.slotNo || 0) - (b.slotNo || 0))
    }
  }
  return result
})

async function loadSlots() {
  loading.value = true
  try {
    const res = await adminOpsApi.warehouseSlots(filterWarehouse.value || undefined)
    slots.value = res.data || []
  } catch { slots.value = [] }
  finally { loading.value = false }
}

onMounted(loadSlots)

// ===== 新增/编辑 =====
const addDialog = ref(false)
const saving = ref(false)
const editingSlot = ref<Slot | null>(null)
const addForm = ref({ warehouseCode: 'WH-A1', warehouseName: '', zoneCode: '', rowNo: '', layerNo: 1, slotNo: 1, remark: '' })

const previewCode = computed(() => {
  const { rowNo, layerNo, slotNo } = addForm.value
  if (!rowNo || !layerNo || !slotNo) return ''
  return `${rowNo}-${layerNo}-${slotNo}`
})

function openAddDialog() {
  editingSlot.value = null
  addForm.value = { warehouseCode: 'WH-A1', warehouseName: '', zoneCode: '', rowNo: '', layerNo: 1, slotNo: 1, remark: '' }
  addDialog.value = true
}

function editSlot(slot: Slot) {
  editingSlot.value = slot
  addForm.value = {
    warehouseCode: slot.warehouseCode, warehouseName: slot.warehouseName || '',
    zoneCode: slot.zoneCode || '', rowNo: slot.rowNo || '',
    layerNo: slot.layerNo || 1, slotNo: slot.slotNo || 1, remark: slot.remark || ''
  }
  detailDialog.value = false
  addDialog.value = true
}

async function handleSaveSlot() {
  if (!addForm.value.warehouseCode || !addForm.value.rowNo || !addForm.value.layerNo || !addForm.value.slotNo) {
    ElMessage.warning('请填写仓库代码、排号、层号、位号')
    return
  }
  saving.value = true
  try {
    await adminOpsApi.saveWarehouseConfig({
      id: editingSlot.value?.id,
      warehouseCode: addForm.value.warehouseCode,
      warehouseName: addForm.value.warehouseName,
      zoneCode: addForm.value.zoneCode,
      rowNo: addForm.value.rowNo,
      layerNo: addForm.value.layerNo,
      slotNo: addForm.value.slotNo,
      remark: addForm.value.remark,
      status: 1,
    })
    ElMessage.success(editingSlot.value?.id ? '库位已更新' : '库位已添加')
    addDialog.value = false
    await loadSlots()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally { saving.value = false }
}

// ===== 批量生成 =====
const batchDialog = ref(false)
const batchSaving = ref(false)
const batchForm = ref({ warehouseCode: 'WH-A1', warehouseName: '', zoneCode: '', rowNo: '', layers: 5, slotsPerLayer: 10 })

function openBatchDialog() { batchDialog.value = true }

async function handleBatchGenerate() {
  if (!batchForm.value.warehouseCode || !batchForm.value.rowNo || !batchForm.value.layers || !batchForm.value.slotsPerLayer) {
    ElMessage.warning('请填写所有必填项')
    return
  }
  batchSaving.value = true
  try {
    const res = await adminOpsApi.batchGenerateSlots({ ...batchForm.value })
    ElMessage.success(`成功生成 ${res.data} 个新库位`)
    batchDialog.value = false
    await loadSlots()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '生成失败')
  } finally { batchSaving.value = false }
}

// ===== 库位详情 =====
const detailDialog = ref(false)
const detailSlot = ref<Slot | null>(null)

function openSlotDetail(slot: Slot) {
  detailSlot.value = slot
  detailDialog.value = true
}

async function deleteSlot(slot: Slot) {
  if (slot.occupied) { ElMessage.warning('库位有货物，无法删除'); return }
  try {
    await confirmDeletion(`库位「${slot.fullSlotCode}」`)
    await adminOpsApi.deleteWarehouseConfig(slot.id)
    ElMessage.success('已删除')
    detailDialog.value = false
    await loadSlots()
  } catch {}
}

function formatTime(t?: string) {
  if (!t) return ''
  return new Date(t).toLocaleString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}
</script>

<style scoped>
.slot-card {
  position: relative;
  cursor: pointer;
  border-radius: 0.75rem;
  padding: 0.375rem 0.625rem;
  min-width: 72px;
  max-width: 100px;
  transition: all 0.15s;
  user-select: none;
  border-width: 1px;
  border-style: solid;
}
.slot-free {
  background-color: rgba(34, 197, 94, 0.1);
  border-color: rgba(34, 197, 94, 0.3);
}
.slot-free:hover {
  background-color: rgba(34, 197, 94, 0.2);
  border-color: rgba(34, 197, 94, 0.6);
}
.slot-occupied {
  background-color: rgba(99, 102, 241, 0.1);
  border-color: rgba(99, 102, 241, 0.3);
}
.slot-occupied:hover {
  background-color: rgba(99, 102, 241, 0.2);
  border-color: rgba(99, 102, 241, 0.6);
}
.slot-disabled {
  background-color: rgba(0, 0, 0, 0.05);
  border-color: rgba(0, 0, 0, 0.1);
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
