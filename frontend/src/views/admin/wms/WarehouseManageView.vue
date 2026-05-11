<template>
  <div class="page-container h-full flex flex-col gap-0">
    <!-- 顶部标题 -->
    <div class="flex items-center justify-between mb-4 flex-shrink-0">
      <div>
        <h2 class="page-title">仓库管理</h2>
        <p class="page-subtitle">管理仓库信息及库位配置，支持增删改查与批量操作</p>
      </div>
    </div>

    <!-- 主体两栏布局 -->
    <div class="flex gap-4 flex-1 min-h-0">

      <!-- ===== 左栏：仓库列表 ===== -->
      <div class="w-72 flex-shrink-0 flex flex-col gap-3">
        <!-- 搜索 + 新增 -->
        <div class="flex gap-2">
          <input v-model="whKeyword" @input="debouncedLoadWh" type="text"
            placeholder="搜索仓库..." class="input-field flex-1 h-9 text-sm" />
          <button @click="openWhDialog(null)" class="btn-primary px-3 h-9 flex items-center gap-1 text-sm">
            <span class="material-symbols-outlined text-base">add</span>新增
          </button>
        </div>

        <!-- 仓库卡片列表 -->
        <div class="flex-1 overflow-y-auto space-y-2 pr-1">
          <div v-if="whLoading" class="flex justify-center py-8 text-outline text-sm">
            <span class="material-symbols-outlined animate-spin mr-1.5">progress_activity</span>加载中...
          </div>
          <div v-else-if="warehouses.length === 0" class="flex flex-col items-center gap-2 py-8 text-outline text-sm">
            <span class="material-symbols-outlined text-4xl">warehouse</span>
            <p>暂无仓库，点击新增</p>
          </div>
          <div v-for="wh in warehouses" :key="wh.id"
            @click="selectWarehouse(wh)"
            :class="['cursor-pointer rounded-2xl p-3.5 border transition-all',
              selectedWh?.id === wh.id
                ? 'border-primary bg-primary/8 shadow-primary-sm'
                : 'border-surface-container-low bg-surface-container-lowest hover:border-primary/30 hover:bg-surface-container']">
            <div class="flex items-start justify-between gap-2">
              <div class="flex-1 min-w-0">
                <div class="flex items-center gap-2">
                  <p class="font-bold text-on-surface text-sm truncate">{{ wh.name }}</p>
                  <span :class="['text-[10px] px-1.5 py-0.5 rounded-full font-bold flex-shrink-0',
                    wh.status === 1 ? 'bg-green-100 text-green-700' : 'bg-surface-container-high text-outline']">
                    {{ wh.status === 1 ? '启用' : '停用' }}
                  </span>
                </div>
                <p class="text-xs text-outline mt-0.5 font-mono">{{ wh.code }}</p>
                <p v-if="wh.city || wh.province" class="text-[11px] text-outline mt-0.5 truncate">
                  {{ [wh.province, wh.city, wh.district].filter(Boolean).join(' ') }}
                </p>
                <p v-if="wh.managerName" class="text-[11px] text-outline mt-0.5 truncate">
                  <span class="material-symbols-outlined text-[11px] align-middle">person</span>
                  {{ wh.managerName }}
                  <span v-if="wh.managerPhone" class="ml-1">{{ wh.managerPhone }}</span>
                </p>
              </div>
              <div class="flex flex-col gap-1">
                <button @click.stop="openWhDialog(wh)"
                  class="w-7 h-7 rounded-lg flex items-center justify-center text-outline hover:text-primary hover:bg-primary/10 transition-colors">
                  <span class="material-symbols-outlined text-sm">edit</span>
                </button>
                <button @click.stop="deleteWarehouse(wh)"
                  class="w-7 h-7 rounded-lg flex items-center justify-center text-outline hover:text-error hover:bg-error/10 transition-colors">
                  <span class="material-symbols-outlined text-sm">delete</span>
                </button>
              </div>
            </div>
            <div v-if="whSlotStats[wh.code]" class="mt-2 flex gap-3 text-[11px]">
              <span class="text-outline">
                总 <span class="font-bold text-on-surface">{{ whSlotStats[wh.code].total }}</span> 位
              </span>
              <span class="text-green-600">
                空闲 <span class="font-bold">{{ whSlotStats[wh.code].free }}</span>
              </span>
              <span class="text-primary">
                占用 <span class="font-bold">{{ whSlotStats[wh.code].occupied }}</span>
              </span>
            </div>
          </div>
        </div>
      </div>

      <!-- ===== 右栏：库位管理 ===== -->
      <div class="flex-1 min-w-0 flex flex-col gap-3">
        <!-- 未选择仓库提示 -->
        <div v-if="!selectedWh" class="flex flex-col items-center justify-center h-full gap-4 text-outline">
          <span class="material-symbols-outlined text-6xl opacity-30">shelves</span>
          <p class="text-sm">← 请先选择左侧仓库查看库位</p>
        </div>

        <template v-else>
          <!-- 库位操作栏 -->
          <div class="flex flex-wrap items-center gap-2 flex-shrink-0">
            <div class="flex items-center gap-2 flex-1 min-w-0">
              <div class="w-1 h-5 bg-primary rounded-full"></div>
              <h3 class="font-bold text-on-surface">{{ selectedWh.name }}</h3>
              <span class="text-xs text-outline font-mono">{{ selectedWh.code }}</span>
            </div>
            <div class="flex flex-wrap gap-2">
              <button @click="openSlotDialog(null)" class="btn-primary text-sm flex items-center gap-1.5 h-8 px-3">
                <span class="material-symbols-outlined text-sm">add</span>新增库位
              </button>
              <button @click="openBatchGenDialog" class="btn-secondary text-sm flex items-center gap-1.5 h-8 px-3">
                <span class="material-symbols-outlined text-sm">auto_awesome</span>批量生成
              </button>
              <button v-if="selectedSlotIds.length > 0" @click="batchDisableSlots"
                class="btn-secondary text-sm flex items-center gap-1.5 h-8 px-3">
                <span class="material-symbols-outlined text-sm">block</span>停用 ({{ selectedSlotIds.length }})
              </button>
              <button v-if="selectedSlotIds.length > 0" @click="batchDeleteSlots"
                class="text-sm flex items-center gap-1.5 h-8 px-3 rounded-xl bg-error/10 text-error hover:bg-error/20 font-bold transition-colors">
                <span class="material-symbols-outlined text-sm">delete</span>删除 ({{ selectedSlotIds.length }})
              </button>
            </div>
          </div>

          <!-- 图例 + 统计 -->
          <div class="flex items-center gap-4 text-xs text-outline flex-shrink-0">
            <span class="flex items-center gap-1.5">
              <span class="w-3 h-3 rounded border border-green-400 bg-green-50 inline-block"></span>空闲
            </span>
            <span class="flex items-center gap-1.5">
              <span class="w-3 h-3 rounded border border-blue-300 bg-blue-50 inline-block"></span>占用
            </span>
            <span class="flex items-center gap-1.5">
              <span class="w-3 h-3 rounded border border-gray-300 bg-gray-100 opacity-50 inline-block"></span>停用
            </span>
            <span class="ml-auto font-bold text-on-surface-variant">
              已选 {{ selectedSlotIds.length }} / 共 {{ allSlots.length }} 位
            </span>
          </div>

          <!-- 库位加载 -->
          <div v-if="slotLoading" class="flex justify-center items-center py-12 text-outline text-sm gap-2">
            <span class="material-symbols-outlined animate-spin">progress_activity</span>加载库位...
          </div>
          <div v-else-if="allSlots.length === 0" class="flex flex-col items-center justify-center py-12 gap-3 text-outline">
            <span class="material-symbols-outlined text-5xl">shelves</span>
            <p class="text-sm">该仓库暂无库位，点击"新增库位"或"批量生成"</p>
          </div>

          <!-- 库位货架网格（按排分组） -->
          <div v-else class="flex-1 overflow-y-auto space-y-5 pr-1">
            <div v-for="(rowSlots, rowKey) in groupedSlots" :key="rowKey"
              class="bg-surface-container-lowest rounded-2xl border border-surface-container-low p-4">
              <!-- 排标题 -->
              <div class="flex items-center gap-2 mb-3">
                <div class="w-7 h-7 bg-primary/10 rounded-lg flex items-center justify-center">
                  <span class="material-symbols-outlined text-primary text-sm">shelves</span>
                </div>
                <span class="font-bold text-on-surface text-sm">{{ rowKey }} 排</span>
                <span class="text-xs text-outline">
                  空闲 {{ rowSlots.flat().filter((s:any) => !s.occupied && s.status !== 0).length }} /
                  共 {{ rowSlots.flat().length }}
                </span>
                <!-- 全选本排 -->
                <label class="ml-auto flex items-center gap-1.5 cursor-pointer text-xs text-outline hover:text-on-surface">
                  <input type="checkbox"
                    :checked="rowSlots.flat().every((s:any) => selectedSlotIds.includes(s.id))"
                    @change="toggleRowSelect(rowSlots.flat(), $event)"
                    class="rounded" />
                  全选
                </label>
              </div>

              <!-- 层×位 -->
              <div class="space-y-2">
                <div v-for="(layerArr, li) in rowSlots" :key="li" class="flex items-center gap-2">
                  <span class="text-[10px] text-outline w-10 text-center flex-shrink-0">第{{ li + 1 }}层</span>
                  <div class="flex flex-wrap gap-1.5">
                    <div v-for="slot in layerArr" :key="slot.id"
                      :class="['slot-item', selectedSlotIds.includes(slot.id) ? 'slot-selected' : '',
                        slot.status === 0 ? 'slot-disabled' : slot.occupied ? 'slot-occupied' : 'slot-free']"
                      @click="toggleSlotSelect(slot)">
                      <div class="flex items-start justify-between gap-0.5">
                        <span class="text-[10px] font-mono font-bold leading-tight">{{ slot.fullSlotCode }}</span>
                        <div class="flex gap-0.5 ml-0.5 opacity-0 group-hover:opacity-100 transition-opacity">
                          <button @click.stop="openSlotDialog(slot)"
                            class="w-4 h-4 rounded flex items-center justify-center hover:bg-black/10">
                            <span class="material-symbols-outlined" style="font-size:10px">edit</span>
                          </button>
                          <button @click.stop="deleteSingleSlot(slot)"
                            class="w-4 h-4 rounded flex items-center justify-center hover:bg-red-100">
                            <span class="material-symbols-outlined text-error" style="font-size:10px">close</span>
                          </button>
                        </div>
                      </div>
                      <div v-if="slot.occupied" class="mt-0.5">
                        <p class="text-[9px] leading-tight font-bold truncate text-blue-800">{{ slot.customerName || '—' }}</p>
                        <p class="text-[9px] leading-tight text-blue-500 truncate font-mono">{{ slot.trackingNo || '' }}</p>
                      </div>
                      <p v-else-if="slot.status !== 0" class="text-[9px] text-green-700 mt-0.5">空闲</p>
                      <p v-else class="text-[9px] text-gray-400 mt-0.5">停用</p>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </template>
      </div>
    </div>

    <!-- ===== 仓库新增/编辑弹框 ===== -->
    <div v-if="whDialog" class="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4" @click.self="whDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-7 w-full max-w-lg shadow-primary-md overflow-y-auto max-h-[90vh]">
        <h3 class="font-bold text-on-surface text-lg mb-5">{{ whForm.id ? '编辑仓库' : '新增仓库' }}</h3>
        <div class="space-y-3">
          <div class="grid grid-cols-2 gap-3">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">仓库代码 *</label>
              <input v-model="whForm.code" class="input-field text-sm" placeholder="如 WH-A1"
                :disabled="!!whForm.id" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">仓库名称 *</label>
              <input v-model="whForm.name" class="input-field text-sm" placeholder="如 广州主仓" />
            </div>
          </div>
          <div class="grid grid-cols-3 gap-3">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">省份</label>
              <input v-model="whForm.province" class="input-field text-sm" placeholder="广东省" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">城市</label>
              <input v-model="whForm.city" class="input-field text-sm" placeholder="广州市" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">区县</label>
              <input v-model="whForm.district" class="input-field text-sm" placeholder="天河区" />
            </div>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">详细地址</label>
            <input v-model="whForm.address" class="input-field text-sm" placeholder="街道、楼栋、门牌等" />
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">负责人姓名</label>
              <input v-model="whForm.managerName" class="input-field text-sm" placeholder="张三" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">负责人电话</label>
              <input v-model="whForm.managerPhone" class="input-field text-sm" placeholder="138xxxx" />
            </div>
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">设计容量（库位数）</label>
              <input v-model.number="whForm.capacity" type="number" min="0" class="input-field text-sm" placeholder="0" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">状态</label>
              <select v-model.number="whForm.status" class="input-field text-sm">
                <option :value="1">启用</option>
                <option :value="0">停用</option>
              </select>
            </div>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">备注</label>
            <textarea v-model="whForm.remark" rows="2" class="input-field text-sm resize-none" placeholder="可选"></textarea>
          </div>
        </div>
        <div class="flex gap-3 mt-5">
          <button @click="handleSaveWh" :disabled="whSaving" class="btn-primary flex-1">
            {{ whSaving ? '保存中...' : '保存' }}
          </button>
          <button @click="whDialog = false" class="btn-secondary px-6">取消</button>
        </div>
      </div>
    </div>

    <!-- ===== 库位新增/编辑弹框 ===== -->
    <div v-if="slotDialog" class="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4" @click.self="slotDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-7 w-full max-w-md shadow-primary-md">
        <h3 class="font-bold text-on-surface text-lg mb-5">{{ slotForm.id ? '编辑库位' : '新增库位' }}</h3>
        <div class="space-y-3">
          <div class="px-3 py-2 rounded-xl bg-surface-container text-sm">
            仓库：<span class="font-bold text-primary">{{ selectedWh?.name }}</span>
            <span class="text-xs text-outline ml-2 font-mono">{{ selectedWh?.code }}</span>
          </div>
          <div class="grid grid-cols-3 gap-3">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">排号 *</label>
              <input v-model="slotForm.rowNo" class="input-field text-sm" placeholder="A1" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">层号 *</label>
              <input v-model.number="slotForm.layerNo" type="number" min="1" class="input-field text-sm" placeholder="1" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">位号 *</label>
              <input v-model.number="slotForm.slotNo" type="number" min="1" class="input-field text-sm" placeholder="1" />
            </div>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">库位编码预览</label>
            <div class="px-3 py-2 rounded-xl bg-surface-container font-mono text-primary font-bold text-sm">
              {{ slotPreviewCode || '—' }}
            </div>
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">区域</label>
              <input v-model="slotForm.zoneCode" class="input-field text-sm" placeholder="A区" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">状态</label>
              <select v-model.number="slotForm.status" class="input-field text-sm">
                <option :value="1">启用（空闲）</option>
                <option :value="0">停用</option>
              </select>
            </div>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">备注</label>
            <input v-model="slotForm.remark" class="input-field text-sm" placeholder="可选" />
          </div>
        </div>
        <div class="flex gap-3 mt-5">
          <button @click="handleSaveSlot" :disabled="slotSaving" class="btn-primary flex-1">
            {{ slotSaving ? '保存中...' : '保存' }}
          </button>
          <button @click="slotDialog = false" class="btn-secondary px-6">取消</button>
        </div>
      </div>
    </div>

    <!-- ===== 批量生成库位弹框 ===== -->
    <div v-if="batchGenDialog" class="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4" @click.self="batchGenDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-7 w-full max-w-md shadow-primary-md">
        <h3 class="font-bold text-on-surface text-lg mb-2">批量生成库位</h3>
        <p class="text-xs text-outline mb-5">
          自动生成「{{ selectedWh?.name }}」下指定排的所有层×位，已存在的库位自动跳过
        </p>
        <div class="space-y-3">
          <div class="grid grid-cols-2 gap-3">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">区域</label>
              <input v-model="batchGenForm.zoneCode" class="input-field text-sm" placeholder="如 A区" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">排号 *</label>
              <input v-model="batchGenForm.rowNo" class="input-field text-sm" placeholder="如 A1" />
            </div>
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">层数 *</label>
              <input v-model.number="batchGenForm.layers" type="number" min="1" max="20" class="input-field text-sm" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">每层位数 *</label>
              <input v-model.number="batchGenForm.slotsPerLayer" type="number" min="1" max="50" class="input-field text-sm" />
            </div>
          </div>
          <div class="px-3 py-2 rounded-xl bg-primary/8 text-sm">
            将生成 <span class="font-bold text-primary">{{ batchGenForm.rowNo || '?' }}</span> 排，
            共 <span class="font-bold text-primary">{{ (batchGenForm.layers || 0) * (batchGenForm.slotsPerLayer || 0) }}</span> 个库位
          </div>
        </div>
        <div class="flex gap-3 mt-5">
          <button @click="handleBatchGen" :disabled="batchGenSaving" class="btn-primary flex-1">
            {{ batchGenSaving ? '生成中...' : '开始生成' }}
          </button>
          <button @click="batchGenDialog = false" class="btn-secondary px-6">取消</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { warehouseApi } from '@/api/adminOps'

// ===== 仓库 =====
interface Warehouse {
  id: number; code: string; name: string; province: string; city: string
  district: string; address: string; managerName: string; managerPhone: string
  capacity: number; status: number; remark: string
}

const warehouses = ref<Warehouse[]>([])
const whLoading = ref(false)
const whKeyword = ref('')
const selectedWh = ref<Warehouse | null>(null)
const whSlotStats = ref<Record<string, { total: number; free: number; occupied: number }>>({})

async function loadWarehouses() {
  whLoading.value = true
  try {
    const res = await warehouseApi.list({ keyword: whKeyword.value || undefined })
    warehouses.value = res.data || []
    // 刷新统计（轻量异步）
    loadAllSlotStats()
  } catch { warehouses.value = [] }
  finally { whLoading.value = false }
}

async function loadAllSlotStats() {
  for (const wh of warehouses.value) {
    try {
      const res = await warehouseApi.slots(wh.code)
      const list: any[] = res.data || []
      whSlotStats.value[wh.code] = {
        total: list.length,
        free: list.filter((s: any) => !s.occupied && s.status !== 0).length,
        occupied: list.filter((s: any) => s.occupied).length,
      }
    } catch {}
  }
}

let whTimer: any
function debouncedLoadWh() { clearTimeout(whTimer); whTimer = setTimeout(loadWarehouses, 300) }

function selectWarehouse(wh: Warehouse) {
  selectedWh.value = wh
  selectedSlotIds.value = []
  loadSlots()
}

// 仓库表单
const whDialog = ref(false)
const whSaving = ref(false)
const whForm = ref<Record<string, any>>({ status: 1 })

function openWhDialog(wh: Warehouse | null) {
  if (wh) {
    whForm.value = { ...wh }
  } else {
    whForm.value = { status: 1, capacity: 0 }
  }
  whDialog.value = true
}

async function handleSaveWh() {
  if (!whForm.value.code || !whForm.value.name) { ElMessage.warning('仓库代码和名称不能为空'); return }
  whSaving.value = true
  try {
    await warehouseApi.save(whForm.value)
    ElMessage.success(whForm.value.id ? '仓库已更新' : '仓库已添加')
    whDialog.value = false
    await loadWarehouses()
    // 如果是新增，自动选中
    if (!whForm.value.id) {
      const newWh = warehouses.value.find(w => w.code === whForm.value.code)
      if (newWh) selectWarehouse(newWh)
    }
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally { whSaving.value = false }
}

async function deleteWarehouse(wh: Warehouse) {
  try {
    await ElMessageBox.confirm(`确认删除仓库「${wh.name}」？删除前请确保该仓库下无库位。`, '删除仓库', { type: 'warning' })
    await warehouseApi.delete(wh.id)
    ElMessage.success('已删除')
    if (selectedWh.value?.id === wh.id) { selectedWh.value = null; allSlots.value = [] }
    await loadWarehouses()
  } catch (e: any) {
    if (e !== 'cancel') ElMessage.error(e?.response?.data?.message || '删除失败')
  }
}

// ===== 库位 =====
interface Slot {
  id: number; fullSlotCode: string; rowNo: string; layerNo: number; slotNo: number
  status: number; occupied: boolean; customerName?: string; trackingNo?: string
  zoneCode?: string; warehouseCode?: string
}

const allSlots = ref<Slot[]>([])
const slotLoading = ref(false)
const selectedSlotIds = ref<number[]>([])

const groupedSlots = computed(() => {
  const result: Record<string, Slot[][]> = {}
  for (const slot of allSlots.value) {
    const row = slot.rowNo || '未分配'
    if (!result[row]) result[row] = []
    const layerIdx = (slot.layerNo || 1) - 1
    while (result[row].length <= layerIdx) result[row].push([])
    result[row][layerIdx].push(slot)
  }
  for (const row of Object.values(result)) {
    for (const layer of row) layer.sort((a, b) => (a.slotNo || 0) - (b.slotNo || 0))
  }
  return result
})

async function loadSlots() {
  if (!selectedWh.value) return
  slotLoading.value = true
  try {
    const res = await warehouseApi.slots(selectedWh.value.code)
    allSlots.value = res.data || []
  } catch { allSlots.value = [] }
  finally { slotLoading.value = false }
}

function toggleSlotSelect(slot: Slot) {
  const idx = selectedSlotIds.value.indexOf(slot.id)
  if (idx >= 0) selectedSlotIds.value.splice(idx, 1)
  else selectedSlotIds.value.push(slot.id)
}

function toggleRowSelect(rowSlots: Slot[], e: Event) {
  const checked = (e.target as HTMLInputElement).checked
  const ids = rowSlots.map(s => s.id)
  if (checked) {
    const toAdd = ids.filter(id => !selectedSlotIds.value.includes(id))
    selectedSlotIds.value.push(...toAdd)
  } else {
    selectedSlotIds.value = selectedSlotIds.value.filter(id => !ids.includes(id))
  }
}

// 库位表单
const slotDialog = ref(false)
const slotSaving = ref(false)
const slotForm = ref<Record<string, any>>({ status: 1 })

const slotPreviewCode = computed(() => {
  const { rowNo, layerNo, slotNo } = slotForm.value
  if (!rowNo || !layerNo || !slotNo) return ''
  return `${rowNo}-${layerNo}-${slotNo}`
})

function openSlotDialog(slot: Slot | null) {
  if (slot) {
    slotForm.value = { id: slot.id, rowNo: slot.rowNo, layerNo: slot.layerNo, slotNo: slot.slotNo, zoneCode: slot.zoneCode || '', status: slot.status ?? 1, remark: '' }
  } else {
    slotForm.value = { status: 1 }
  }
  slotDialog.value = true
}

async function handleSaveSlot() {
  if (!selectedWh.value) return
  if (!slotForm.value.rowNo || !slotForm.value.layerNo || !slotForm.value.slotNo) {
    ElMessage.warning('排号、层号、位号不能为空')
    return
  }
  slotSaving.value = true
  try {
    await warehouseApi.saveSlot(selectedWh.value.code, slotForm.value)
    ElMessage.success(slotForm.value.id ? '库位已更新' : '库位已添加')
    slotDialog.value = false
    await loadSlots()
    whSlotStats.value = {}; loadAllSlotStats()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally { slotSaving.value = false }
}

async function deleteSingleSlot(slot: Slot) {
  if (slot.occupied) { ElMessage.warning('该库位有货物，无法删除'); return }
  try {
    await ElMessageBox.confirm(`确认删除库位 ${slot.fullSlotCode}？`, '删除库位', { type: 'warning' })
    await warehouseApi.deleteSlot(slot.id)
    ElMessage.success('已删除')
    await loadSlots()
    whSlotStats.value = {}; loadAllSlotStats()
  } catch (e: any) {
    if (e !== 'cancel') ElMessage.error(e?.response?.data?.message || '删除失败')
  }
}

async function batchDisableSlots() {
  if (!selectedSlotIds.value.length) return
  try {
    await ElMessageBox.confirm(`将 ${selectedSlotIds.value.length} 个库位设为停用？`, '批量停用', { type: 'warning' })
    await warehouseApi.batchSlots({ ids: selectedSlotIds.value, status: 0 })
    ElMessage.success('已批量停用')
    selectedSlotIds.value = []
    await loadSlots()
  } catch {}
}

async function batchDeleteSlots() {
  if (!selectedSlotIds.value.length) return
  const hasOccupied = allSlots.value.some(s => selectedSlotIds.value.includes(s.id) && s.occupied)
  if (hasOccupied) { ElMessage.warning('已选中有占用库位，请先移除占用库位后再批量删除'); return }
  try {
    await ElMessageBox.confirm(`确认批量删除选中的 ${selectedSlotIds.value.length} 个库位？只有空闲库位会被删除。`, '批量删除', { type: 'error' })
    const res = await warehouseApi.batchSlots({ ids: selectedSlotIds.value, delete: true })
    ElMessage.success(`已删除 ${res.data} 个库位`)
    selectedSlotIds.value = []
    await loadSlots()
    whSlotStats.value = {}; loadAllSlotStats()
  } catch {}
}

// 批量生成
const batchGenDialog = ref(false)
const batchGenSaving = ref(false)
const batchGenForm = ref({ zoneCode: '', rowNo: '', layers: 5, slotsPerLayer: 10 })

function openBatchGenDialog() { batchGenForm.value = { zoneCode: '', rowNo: '', layers: 5, slotsPerLayer: 10 }; batchGenDialog.value = true }

async function handleBatchGen() {
  if (!selectedWh.value || !batchGenForm.value.rowNo || !batchGenForm.value.layers || !batchGenForm.value.slotsPerLayer) {
    ElMessage.warning('请填写排号、层数和每层位数')
    return
  }
  batchGenSaving.value = true
  try {
    const res = await warehouseApi.batchGenerateSlots(selectedWh.value.code, { ...batchGenForm.value })
    ElMessage.success(`成功生成 ${res.data} 个新库位`)
    batchGenDialog.value = false
    await loadSlots()
    whSlotStats.value = {}; loadAllSlotStats()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '生成失败')
  } finally { batchGenSaving.value = false }
}

onMounted(loadWarehouses)
</script>

<style scoped>
.slot-item {
  position: relative;
  cursor: pointer;
  border-radius: 0.5rem;
  padding: 0.25rem 0.375rem;
  min-width: 68px;
  max-width: 96px;
  border-width: 1px;
  border-style: solid;
  transition: all 0.12s;
  user-select: none;
}
.slot-item:hover .edit-btn { opacity: 1; }
.slot-free {
  background-color: #f0fdf4;
  border-color: #86efac;
}
.slot-free:hover { background-color: #dcfce7; border-color: #4ade80; }
.slot-occupied {
  background-color: #eff6ff;
  border-color: #93c5fd;
}
.slot-occupied:hover { background-color: #dbeafe; border-color: #60a5fa; }
.slot-disabled {
  background-color: #f3f4f6;
  border-color: #d1d5db;
  opacity: 0.55;
  cursor: not-allowed;
}
.slot-selected {
  outline: 2px solid #005bbf;
  outline-offset: 1px;
}
</style>
