<template>
  <div class="stock-workspace" :class="{ 'stock-list warehouse-list': view === 'list' }">
    <header class="toolbar topbar">
      <div class="toolbar stock-heading">
        <h2 class="text-lg font-bold">已入库</h2>
        <select v-model="warehouse" class="control" aria-label="筛选仓库" :disabled="loadingWarehouses || station.locked" @change="station.select(warehouse); changeWarehouse()">
          <option value="">全部仓库</option>
          <option v-for="item in warehouses" :key="item.code" :value="item.code">{{ item.name || item.code }}</option>
        </select>
        <button v-if="station.failed" class="text-primary" @click="loadStock(true)">重试</button>
      </div>
      <button type="button" class="admin-query-button stock-refresh" :disabled="busy || loading" @click="reload">刷新</button>
      <div class="admin-query-segments stock-views" role="group" aria-label="显示方式">
        <button class="admin-query-button" type="button" :aria-pressed="view === 'list'" @click="switchView('list')">条目列表</button>
        <button class="admin-query-button" type="button" :aria-pressed="view === 'rack'" @click="switchView('rack')">货架视图</button>
      </div>
    </header>

    <AdminQueryBar v-model="draft.trackingNo" label="在库包裹查询" input-label="快递单号或扫码"
      clearable @typing="scheduleScan" placeholder="快递单号 / 扫码" :max-length="64" :busy="busy" @search="search" @reset="reset">
      <div class="stock-customer">
        <el-autocomplete v-model="draft.customerKeyword" clearable
        :fetch-suggestions="suggestCustomers" :trigger-on-focus="false" :debounce="160"
        aria-label="查询客户" placeholder="客户姓名或代码" maxlength="100"
        @input="draft.selectedCustomer = undefined" @select="pickCustomer" @keydown.enter.prevent="submitSuggestion">
        <template #default="{ item }">
          <strong>{{ item.name }}</strong> <span v-if="item.username !== item.name">{{ item.username }}</span>
          <span class="text-xs text-slate-500"> {{ item.code }}</span>
        </template>
        </el-autocomplete>
      </div>
      <AdminDateRange v-model:from="draft.dateFrom" v-model:to="draft.dateTo" label="入库" @search="search" />
      <div class="toolbar">
        <select v-model="draft.area" class="admin-query-control stock-zone" aria-label="库位分区" :disabled="!warehouse"
          @change="draft.position = ''; draft.shelfNo = ''" @keydown.enter.prevent="search">
          <option value="">{{ warehouse ? '全部分区' : '先选仓库' }}</option>
          <option v-for="z in areas" :key="z" :value="z ? 'z:' + z : 'legacy'">{{ z || '未分区' }}</option>
        </select>
        <div class="stock-position">
          <el-autocomplete v-model="draft.position" clearable :disabled="!draft.area"
          placeholder="库位数字" aria-label="库位数字" :fetch-suggestions="suggestPositions" :debounce="0"
          @input="draft.shelfNo = ''" @select="pickPosition" @keydown.enter.prevent="submitSuggestion" />
        </div>
      </div>
    </AdminQueryBar>

    <div class="admin-query admin-list-actions">
      <div class="admin-query-segments" role="group" aria-label="认领状态">
        <button v-for="(label, key) in categories" :key="key" class="admin-query-button" type="button"
          :aria-pressed="category === key" @click="changeClaim(key)">
          {{ label }} <span v-if="key === 'issues' && stockCounts && stockCounts.issues > 0" class="work-count">{{ stockCounts.issues }}</span>
        </button>
      </div>
      <span aria-live="polite" class="font-semibold">已选 {{ selected.length }} 件</span>
      <div class="toolbar batch-actions">
        <button class="primary" :disabled="!warehouse || busy" @click="openBatch('PICK')">批量拣货</button>
        <button class="outlined" :disabled="!warehouse || busy" @click="openBatch('REMOVE')">批量下架</button>
        <button class="outlined" :disabled="!warehouse || busy" @click="openBatch('MOVE')">批量转移</button>
        <button class="outlined" :disabled="!selected.length || busy" @click="openAction('EDIT', selected)">批量修改</button>
      </div>
    </div>

    <p v-if="searchMessage" class="notice" role="status">{{ searchMessage }}</p>
    <p v-if="loadError" class="notice" role="alert">库存加载失败。<button class="text-primary" @click="refresh">重新加载</button></p>

    <div class="stock-results" :class="{ 'rack-results': view === 'rack' }">
      <section v-if="view === 'list'" class="surface list-panel" aria-label="在库条目">
        <div ref="tableScroll" class="stock-scroll">
          <table class="stock-table">
            <colgroup>
              <col class="w-12" />
              <col :class="{ 'w-[24%]': showIssueColumn }" />
              <col :class="showIssueColumn ? 'w-[16%]' : 'w-[23%]'" />
              <col class="w-20" /><col class="w-36" />
              <col v-if="showIssueColumn" />
              <col class="w-52" />
            </colgroup>
            <thead><tr>
              <th><input type="checkbox" aria-label="全选当前页" :checked="allSelected" :indeterminate.prop="someSelected && !allSelected"
                :disabled="loading || !rows.length || busy" @change="selectPage(($event.target as HTMLInputElement).checked)" /></th>
              <th>快递单号</th><th>客户</th><th>库位</th><th>入库时间</th><th v-if="showIssueColumn">问题说明</th><th>操作</th>
            </tr></thead>
            <tbody>
              <tr v-if="loading"><td :colspan="showIssueColumn ? 7 : 6" class="empty">正在加载库存…</td></tr>
              <tr v-else-if="!rows.length"><td :colspan="showIssueColumn ? 7 : 6" class="empty">暂无匹配的在库包裹</td></tr>
              <template v-else>
                <tr v-for="parcel in rows" :key="parcel.id" :data-parcel="parcel.id" data-detail @click="previewParcel = parcel"
                  :class="{ located: locatedId === parcel.id, selected: selection.has(parcel.id) || previewParcel?.id === parcel.id }">
                  <td @click.stop><input type="checkbox" :aria-label="`选择 ${parcel.trackingNo}`" :checked="selection.has(parcel.id)" :disabled="busy"
                    @change="setSelected(parcel, ($event.target as HTMLInputElement).checked)" /></td>
                  <td><button class="tracking-number text-primary" @click.stop="previewParcel = parcel">{{ parcel.trackingNo }}</button>
                    <span v-if="parcel.isAbnormal === 1" class="problem-tag">问题件</span>
                    <span v-if="locatedId === parcel.id" class="location-tag">已定位</span></td>
                  <td><span v-if="parcel.userId === 0" class="unclaimed-tag">无人认领</span>
                    <span v-else>{{ parcel.customerName || '—' }}</span></td>
                  <td class="whitespace-nowrap">{{ parcel.shelfNo || '待分配' }}</td>
                  <td class="whitespace-nowrap">{{ formatTime(parcel.inTime) }}</td>
                  <td v-if="showIssueColumn"><AdminTableText :text="issueSummary(parcel)" /></td>
                  <td @click.stop><div class="row-actions">
                    <button :disabled="busy || !canRequestPick(parcel)" @click="openPick([parcel])">拣货</button>
                    <button @click="openAction('REMOVE', [parcel])">下架</button>
                    <button @click="openAction('MOVE', [parcel])">转移</button>
                    <button @click="openParcelDetails(parcel)">修改</button>
                  </div></td>
                </tr>
              </template>
            </tbody>
          </table>
        </div>
        <AdminListPager v-model:size="pageSize" :page="page" :total="total" :disabled="loading || busy"
          label="库存分页" unit="件" @change="changePage" />
      </section>

      <section v-else class="surface rack-panel" aria-label="仓库货架">
        <div class="toolbar rack-toolbar">
          <select v-model="zone" class="control" aria-label="货架区域" @change="chooseRow(); closeDetail()">
            <option v-for="value in zones" :key="value" :value="value">{{ value || '未分区' }}</option>
          </select>
          <select v-model="rackRow" class="control" aria-label="货架排" @change="closeDetail">
            <option v-for="value in rackRows" :key="value" :value="value">{{ value ? value + ' 排' : '未分排' }}</option>
          </select>
          <div class="toolbar legend">
            <span><i class="vacant"></i>空闲</span><span><i class="occupied"></i>占用</span>
            <span><i class="problem"></i>问题件</span><span><i class="unclaimed"></i>无人认领</span>
            <span><i class="inactive"></i>停用</span>
          </div>
        </div>
        <p v-if="loading" class="empty">正在加载库位…</p>
        <p v-else-if="!warehouse" class="empty">选择仓库后查看货架。</p>
        <p v-else-if="!layers.length" class="empty">当前仓库暂无已配置的库位。</p>
        <div v-else class="overflow-x-auto">
          <div v-for="layer in layers" :key="layer.number" class="rack-layer">
            <span class="layer-label">{{ layer.number }} 层</span>
            <div class="rack-grid" :style="{ gridTemplateColumns: `repeat(${columnCount}, minmax(4.75rem, 1fr))` }">
              <div v-for="cell in layer.cells" :key="cell.id" :data-slot="cell.id"
                class="rack-cell" :style="{ gridColumn: cell.slotNo }"
                :class="[slotState(cell), { 'is-active': cell.parcelId != null && cell.parcelId === detail?.id,
                  selected: !!cell.parcelId && selection.has(cell.parcelId),
                  filtered: cell.matched === false && cell.parcelId !== detail?.id,
                  'has-parcel': !!cell.parcelId }]"
                @pointerenter="showSlot(cell)" @click="showSlot(cell)">
                <input v-if="cell.parcelStatus === 20 && cell.parcelId" type="checkbox"
                  :aria-label="`选择库位 ${cell.fullSlotCode} 的包裹`" :checked="selection.has(cell.parcelId)" :disabled="busy || cell.matched === false"
                  @click.stop @change="setSelected(asParcel(cell), ($event.target as HTMLInputElement).checked)" />
                <button type="button" :disabled="!cell.parcelId" @focus="showSlot(cell)">{{ cell.fullSlotCode }}</button>
                <div class="slot-tags">
                  <span v-if="cell.parcelId != null && cell.parcelId === detail?.id" class="location-tag">
                    {{ cell.parcelId === locatedId ? '已定位' : '查看中' }}
                  </span>
                  <span v-if="cell.parcelStatus === 25" class="pick-tag">待拣货</span>
                  <span v-if="cell.parcelStatus === 26" class="pick-tag">待退货</span>
                  <span v-if="cell.isAbnormal === 1" class="problem-tag">问题件</span>
                  <span v-if="cell.occupied && cell.userId === 0" class="unclaimed-tag">无人认领</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      <aside v-if="view === 'rack'" class="surface detail-panel" aria-label="包裹详情">
        <template v-if="detail">
          <div class="toolbar detail-header">
            <h3 class="font-bold">库位</h3>
            <button type="button" aria-label="清除包裹详情" @click="closeDetail">清除</button>
          </div>
          <p class="slot-heading">{{ detail.shelfNo || '待分配库位' }}</p>
          <div v-if="detail.status === 25 || detail.status === 26 || detail.isAbnormal === 1 || detail.userId === 0" class="toolbar detail-tags">
            <span v-if="detail.status === 25" class="pick-tag">待拣货</span>
            <span v-if="detail.status === 26" class="pick-tag">待退货</span>
            <span v-if="detail.isAbnormal === 1" class="problem-tag">问题件</span>
            <span v-if="detail.userId === 0" class="unclaimed-tag">无人认领</span>
          </div>
          <dl class="details" aria-live="polite">
            <dt>快递单号</dt><dd class="break-all font-mono">{{ detail.trackingNo }}</dd>
            <dt>客户</dt><dd>{{ detail.userId === 0 ? '无人认领' : detail.customerName || '—' }}</dd>
            <dt>仓库</dt><dd>{{ warehouseNames.get(detail.warehouseCode || '') || detail.warehouseCode || '—' }}</dd>
            <dt>入库时间</dt><dd>{{ formatTime(detail.inTime) }}</dd>
            <dt v-if="detail.goodsName">货品</dt><dd v-if="detail.goodsName">{{ detail.goodsName }}</dd>
            <dt v-if="detail.isAbnormal === 1">问题说明</dt>
            <dd v-if="detail.isAbnormal === 1" class="whitespace-pre-wrap break-words">{{ issueSummary(detail) }}</dd>
            <dt v-if="detail.internalRemark">备注</dt><dd v-if="detail.internalRemark">{{ detail.internalRemark }}</dd>
          </dl>
          <div v-if="detail.status === 20" class="toolbar detail-actions">
            <button class="primary" :disabled="busy || !canRequestPick(detail)" @click="openPick([detail])">拣货</button>
            <button class="outlined" @click="openAction('REMOVE', [detail])">下架</button>
            <button class="outlined" @click="openAction('MOVE', [detail])">转移</button>
            <button class="outlined" @click="openParcelDetails(detail)">修改</button>
          </div>
          <div v-if="detail.status === 20" class="toolbar detail-secondary-actions" aria-label="其他包裹操作">
            <button class="outlined" :disabled="busy" @click="openAction('ASSIGN', [detail])">修改客户归属</button>
          </div>
          <RouterLink v-if="detail.isAbnormal === 1" class="mt-3 inline-block text-xs text-primary" to="/admin/issues">异常工单</RouterLink>
        </template>
        <template v-else>
          <h3 class="font-bold">包裹详情</h3>
          <p class="detail-placeholder">悬停或点击左侧有包裹的库位，也可以扫码定位。</p>
        </template>
      </aside>
    </div>

    <StockBatchDialog v-if="batchMode" :mode="batchMode" :initial="selected" :warehouse="warehouse"
      @close="batchMode = null" @removed="batchRemoved" @proceed="continueBatch" />
    <StockPickDialog v-if="pickRows.length" :parcels="pickRows" @close="pickRows = []" @submitted="pickSubmitted" />

    <el-dialog v-model="actionOpen" :title="actionTitle" width="min(640px, 95vw)" :close-on-click-modal="false"
      :close-on-press-escape="!busy" :show-close="!busy" @closed="parcelDetails = null">
      <form v-if="action === 'DETAIL' && parcelDetails" class="parcel-editor" @submit.prevent="saveDetails">
        <div class="parcel-editor-heading">
          <div><p>快递单号</p><strong class="tracking-number">{{ parcelDetails.trackingNo }}</strong></div>
          <span v-if="parcelDetails.isAbnormal === 1" class="problem-tag">问题件</span>
        </div>
        <div class="parcel-facts">
          <div>
            <label for="parcel-detail-customer">客户</label>
            <el-select id="parcel-detail-customer" v-model="destinationCustomer" class="w-full" filterable remote clearable
              :placeholder="parcelDetails.userId === 0 ? '无人认领' : parcelDetails.customerName || '搜索客户'"
              aria-label="客户" :remote-method="findCustomers">
              <el-option v-for="customer in customerOptions" :key="customer.id" :value="customer.id"
                :label="[customer.realName || customer.username, customer.customerCode].filter(Boolean).join(' · ')" />
            </el-select>
          </div>
          <label>仓库
            <select v-model="destinationWarehouse" class="input-field" required @change="loadDestinations">
              <option v-for="item in warehouses.filter(w => w.status === 1)" :key="item.code" :value="item.code">{{ item.name }}</option>
            </select>
          </label>
          <label>库位
            <select v-model.number="destinationIds[parcelDetails.id]" class="input-field" :disabled="destinationLoading"
              :required="destinationWarehouse !== parcelDetails.warehouseCode">
              <option value="">{{ destinationWarehouse === parcelDetails.warehouseCode ? parcelDetails.shelfNo || '待分配' : '选择目标库位' }}</option>
              <option v-for="slot in destinations" :key="slot.id" :value="slot.id">{{ slot.fullSlotCode }}</option>
            </select>
          </label>
          <label>入库时间 <input v-model="detailDraft.inTime" type="datetime-local" class="input-field" /></label>
          <label class="parcel-fact-wide">货品名称 <input v-model="detailDraft.goodsName" class="input-field" maxlength="255" /></label>
          <label class="parcel-fact-wide">内部备注 <textarea v-model="detailDraft.internalRemark" class="input-field" maxlength="255" rows="2" /></label>
          <label v-if="detailNeedsReason" class="parcel-fact-wide">变更原因 <input v-model.trim="detailDraft.reason" class="input-field" maxlength="255" required /></label>
          <div v-if="parcelDetails.isAbnormal === 1" class="parcel-fact-wide">
            <p>问题说明</p><p class="whitespace-pre-wrap break-words">{{ issueSummary(parcelDetails) }}</p>
          </div>
          <label v-else class="parcel-fact-wide parcel-issue-toggle">
            <input v-model="detailDraft.markIssue" type="checkbox" /> 标记问题件
          </label>
          <template v-if="detailDraft.markIssue">
            <label>问题类型
              <select v-model="detailDraft.abnormalType" class="input-field" required :disabled="issueTypesLoading">
                <option value="">选择问题类型</option>
                <option v-for="item in issueTypes" :key="item.dictCode" :value="item.dictCode">{{ item.dictName }}</option>
              </select>
              <button v-if="issueTypesError" type="button" class="text-primary" @click="loadIssueTypes">重新加载问题类型</button>
            </label>
            <label>问题描述 <textarea v-model.trim="detailDraft.abnormalDescription" class="input-field" required maxlength="500" rows="2" /></label>
          </template>
        </div>
        <div class="parcel-editor-footer">
          <div class="toolbar">
            <button type="button" class="control parcel-delete" :disabled="busy" @click="openDetailOperation('DELETE')">删除包裹</button>
            <button type="button" class="outlined" :disabled="busy" @click="openDetailOperation('REMOVE')">下架包裹</button>
          </div>
          <button type="submit" class="primary" :disabled="busy || destinationLoading || (detailDraft.markIssue && !issueTypes.length)">保存修改</button>
        </div>
      </form>
      <form v-else class="space-y-4" @submit.prevent="saveAction">
        <p v-if="parcelDetails" class="tracking-number">{{ parcelDetails.trackingNo }}</p>
        <p v-else>已选择 {{ actionRows.length }} 件包裹</p>
        <template v-if="action === 'DELETE'">
          <p>删除用于纠正错误录入，会移除包裹资料并释放库位，保留删除日志。下架用于处理实际在库的包裹，会保留包裹资料并写入下架历史。</p>
          <label class="block">删除原因（选填） <textarea v-model.trim="reason" class="input-field" maxlength="255" rows="2" placeholder="例如：录入信息错误" /></label>
        </template>
        <template v-else-if="action === 'REMOVE'">
          <p>确认实物已下架并交接。提交后释放库位并写入退货记录。</p>
          <label class="block">去向或原因 <input v-model.trim="reason" class="input-field mt-1" required maxlength="255" /></label>
        </template>
        <template v-else-if="action === 'EDIT'">
          <label class="block">修改字段
            <select v-model="editField" class="input-field" @change="fillEditValue">
              <option value="goodsName">货品名称</option><option value="internalRemark">内部备注</option>
              <option v-if="actionRows.length === 1" value="inTime">更正入库时间</option>
            </select>
          </label>
          <input v-model="editValue" :type="editField === 'inTime' ? 'datetime-local' : 'text'" aria-label="新内容" class="input-field" maxlength="255" :required="editField === 'inTime'" />
          <label v-if="editField === 'inTime'" class="block">更正原因 <input v-model.trim="reason" class="input-field" required maxlength="255" /></label>
        </template>
        <template v-else-if="action === 'MOVE'">
          <label class="block">目标仓库
            <select v-model="destinationWarehouse" class="input-field" @change="loadDestinations">
              <option value="">选择目标仓库</option>
              <option v-for="item in warehouses.filter(w => w.status === 1)" :key="item.code" :value="item.code">{{ item.name }}</option>
            </select>
          </label>
          <div class="max-h-56 space-y-2 overflow-auto">
            <label v-for="item in actionRows" :key="item.id" class="block">目标库位 · {{ item.trackingNo }}
              <select v-model.number="destinationIds[item.id]" class="input-field" :disabled="destinationLoading" required>
                <option value="">选择空闲库位</option>
                <option v-for="slot in destinations" :key="slot.id" :value="slot.id"
                  :disabled="actionRows.some(other => other.id !== item.id && destinationIds[other.id] === slot.id)">{{ slot.fullSlotCode }}</option>
              </select>
            </label>
          </div>
        </template>
        <template v-else-if="action === 'ASSIGN'">
          <el-select v-model="destinationCustomer" class="w-full" filterable remote aria-label="目标客户"
            placeholder="查询目标客户姓名或代码" :remote-method="findCustomers">
            <el-option v-for="customer in customerOptions" :key="customer.id" :value="customer.id"
              :label="[customer.realName || customer.username, customer.customerCode].filter(Boolean).join(' · ')" />
          </el-select>
          <label class="block">归属变更原因 <input v-model.trim="reason" class="input-field" required maxlength="255" /></label>
        </template>
        <div class="toolbar justify-end">
          <button v-if="parcelDetails" type="button" class="control mr-auto"
            :disabled="busy" @click="action = 'DETAIL'">返回包裹详情</button>
          <button type="button" class="control" :disabled="busy" @click="actionOpen = false">取消</button>
          <button type="submit" :class="action === 'DELETE' ? 'control parcel-delete' : 'primary'" :disabled="busy || (action === 'MOVE' && destinationLoading)">确认{{ actionTitle }}</button>
        </div>
      </form>
    </el-dialog>
  </div>
  <BusinessRecord v-model="previewParcel" type="parcel" :rows="rows" v-slot="{row}">
    <el-button @click="previewParcel=null; openParcelDetails(row)">修改资料</el-button>
    <el-button @click="previewParcel=null; openAction('MOVE',[row])">转移</el-button>
    <el-button @click="previewParcel=null; openAction('REMOVE',[row])">下架</el-button>
    <el-button type="primary" :disabled="busy || !canRequestPick(row)" @click="previewParcel=null; openPick([row])">申请拣货</el-button>
  </BusinessRecord>
</template>

<script setup lang="ts">
import BusinessRecord from '@/components/admin/BusinessRecord.vue' 
import { computed, nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import AdminDateRange from '@/components/admin/AdminDateRange.vue'
import AdminListPager from '@/components/admin/AdminListPager.vue'
import AdminTableText from '@/components/admin/AdminTableText.vue'
import AdminQueryBar from '@/components/admin/AdminQueryBar.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useWarehouseStationStore } from '@/store/warehouseStation'
import { adminOpsApi, warehouseApi, type StockAction } from '@/api/adminOps'
import { dictApi } from '@/api/dict'
import { userManageApi } from '@/api/userManage'
import StockBatchDialog from './StockBatchDialog.vue'
import StockPickDialog from './StockPickDialog.vue'

interface StockParcel {
  id: number
  trackingNo: string
  userId?: number
  customerName?: string
  warehouseCode?: string
  shelfNo?: string
  inTime?: string
  goodsName?: string
  internalRemark?: string
  status?: number
  statusLabel?: string
  isAbnormal?: number
  abnormalType?: string
  abnormalRemark?: string
}

interface RackSlot {
  id: number
  warehouseCode: string
  zoneCode?: string
  rowNo?: string
  layerNo: number
  slotNo: number
  fullSlotCode: string
  status: number
  occupied?: boolean
  parcelId?: number
  parcelStatus?: number
  trackingNo?: string
  userId?: number
  customerName?: string
  inTime?: string
  goodsName?: string
  internalRemark?: string
  matched?: boolean
  isAbnormal?: number
  abnormalType?: string
  abnormalRemark?: string
}

const emptyFilters = () => ({ area: '', position: '', selectedCustomer: undefined as number | undefined, trackingNo: '', customerKeyword: '', shelfNo: '', dateFrom: '', dateTo: '' })
const draft = ref(emptyFilters())
const filters = ref(emptyFilters())
const view = ref<'list' | 'rack'>('list')
const station = useWarehouseStationStore()
const warehouse = ref('')
const warehouses = ref<{ code: string; name: string; status: number }[]>([])
const warehouseNames = computed(() => new Map(warehouses.value.map(item => [item.code, item.name])))
const loadingWarehouses = ref(false)
const categories = { all: '全部在库', unclaimed: '无人认领', issues: '问题件' }
type Category = keyof typeof categories
const category = ref<Category>('all')
const showIssueColumn = computed(() => category.value === 'issues')
const stockCounts = ref<Record<Category, number>>()
const catalog = ref<RackSlot[]>([])
const areas = computed(() => [...new Set(catalog.value.map(slot => slot.zoneCode || ''))])
let catalogVersion = 0
async function loadCatalog() {
  const version = ++catalogVersion
  catalog.value = []
  if (!warehouse.value) return
  try {
    const { data } = await warehouseApi.slots(warehouse.value)
    if (version === catalogVersion) catalog.value = data
  } catch { /* API displays the error */ }
}
watch(warehouse, loadCatalog)
type Suggestion = Record<string, any>
let suggestionVersion = 0
async function suggestCustomers(text: string, done: (items: Suggestion[]) => void) {
  const version = ++suggestionVersion
  if (!text.trim()) return done([])
  try {
    const { data } = await adminOpsApi.stockCustomers(text.trim(), warehouse.value || undefined)
    if (version === suggestionVersion && text === draft.value.customerKeyword)
      done(data.map((item: Suggestion) => ({ ...item, value: item.name })))
  } catch { if (version === suggestionVersion) done([]) }
}
function suggestPositions(text: string, done: (items: Suggestion[]) => void) {
  const z = draft.value.area.slice(2)
  const needle = text.replace(/-/g, '')
  done(catalog.value.filter(slot => (slot.zoneCode || '') === (draft.value.area === 'legacy' ? '' : z)
    && slot.fullSlotCode?.replace(/-/g, '').includes(needle)).slice(0, 30).map(slot => ({ value: slot.fullSlotCode })))
}
let enterTimer: number | undefined
function submitSuggestion() {
  window.clearTimeout(enterTimer)
  enterTimer = window.setTimeout(search, 0)
}
function pickCustomer(item: Suggestion) {
  draft.value.selectedCustomer = item.id
  submitSuggestion()
}
function pickPosition(item: Suggestion) {
  draft.value.shelfNo = item.value
  submitSuggestion()
}
let lastAutoScan = ''
let lastAutoTime = 0
let scanTimer: number | undefined
function cancelAutoSearch() {
  window.clearTimeout(scanTimer)
  window.clearTimeout(enterTimer)
}
function scheduleScan(text: string) {
  cancelAutoSearch()
  lookupVersion++
  lastAutoScan = ''
  if (text.trim() || filters.value.trackingNo) scanTimer = window.setTimeout(() => {
    void search()
    lastAutoScan = text.trim()
    lastAutoTime = Date.now()
  }, 320)
}
onUnmounted(cancelAutoSearch)
function reload() {
  void loadCatalog()
  void refresh()
}
const page = ref(1)
const pageSize = ref(20)
const tableScroll = ref<HTMLDivElement>()
const maxPage = computed(() => Math.max(1, Math.ceil(total.value / pageSize.value)))
const total = ref(0)
const previewParcel = ref<StockParcel | null>(null)
const rows = ref<StockParcel[]>([])
const slots = ref<RackSlot[]>([])
const zone = ref('')
const rackRow = ref('')
const detail = ref<StockParcel | null>(null)
const locatedId = ref<number | null>(null)
const searchMessage = ref('')
const loading = ref(false)
const loadError = ref(false)
const busy = ref(false)
let requestVersion = 0
let lookupVersion = 0

const selection = reactive(new Map<number, StockParcel>())
const selected = computed(() => [...selection.values()])
const allSelected = computed(() => !!rows.value.length && rows.value.every(row => selection.has(row.id)))
const someSelected = computed(() => rows.value.some(row => selection.has(row.id)))
const zones = computed(() => [...new Set(slots.value.map(slot => slot.zoneCode || ''))])
const rackRows = computed(() => [...new Set(slots.value.filter(slot => (slot.zoneCode || '') === zone.value).map(slot => slot.rowNo || ''))])
const rackCells = computed(() => slots.value.filter(slot => (slot.zoneCode || '') === zone.value && (slot.rowNo || '') === rackRow.value))
const columnCount = computed(() => Math.max(1, ...rackCells.value.map(cell => cell.slotNo)))
const layers = computed(() => {
  const byLayer = new Map<number, RackSlot[]>()
  for (const slot of rackCells.value) {
    const group = byLayer.get(slot.layerNo) || []
    group.push(slot)
    byLayer.set(slot.layerNo, group)
  }
  return [...byLayer].map(([number, cells]) => ({ number, cells })).sort((a, b) => a.number - b.number)
})

function chooseRow() {
  if (!rackRows.value.includes(rackRow.value)) rackRow.value = rackRows.value[0] || ''
}

function alignRack() {
  const hit = slots.value.find(slot => locatedId.value !== null && slot.parcelId === locatedId.value)
  if (hit) {
    zone.value = hit.zoneCode || ''
    rackRow.value = hit.rowNo || ''
    return
  }
  if (filters.value.area) {
    zone.value = filters.value.area === 'legacy' ? '' : filters.value.area.slice(2)
    const match = slots.value.find(slot => (slot.zoneCode || '') === zone.value && slot.matched && slot.occupied)
    if (match) rackRow.value = match.rowNo || ''
  }
  if (!zones.value.includes(zone.value)) zone.value = zones.value[0] || ''
  chooseRow()
}

function asParcel(slot: RackSlot): StockParcel {
  return {
    id: slot.parcelId!, trackingNo: slot.trackingNo || '', userId: slot.userId,
    customerName: slot.customerName, warehouseCode: slot.warehouseCode, shelfNo: slot.fullSlotCode,
    inTime: slot.inTime, goodsName: slot.goodsName, internalRemark: slot.internalRemark, status: slot.parcelStatus, isAbnormal: slot.isAbnormal,
    abnormalType: slot.abnormalType, abnormalRemark: slot.abnormalRemark,
  }
}

function slotState(slot: RackSlot) {
  if (slot.status === 0) return 'inactive'
  if (slot.occupied && slot.isAbnormal === 1) return 'problem'
  if (slot.occupied && slot.userId === 0) return 'unclaimed'
  return slot.occupied || slot.status === 2 ? 'occupied' : 'vacant'
}

function showSlot(slot: RackSlot) {
  if (slot.parcelId != null && detail.value?.id !== slot.parcelId) detail.value = asParcel(slot)
}

function setSelected(parcel: StockParcel, checked: boolean) {
  if (checked && !selection.has(parcel.id) && selection.size >= 100) {
    ElMessage.warning('一次最多选择 100 件包裹')
    return
  }
  if (checked) selection.set(parcel.id, parcel)
  else selection.delete(parcel.id)
}

function selectPage(checked: boolean) {
  if (checked && new Set([...selection.keys(), ...rows.value.map(row => row.id)]).size > 100) {
    ElMessage.warning('一次最多选择 100 件包裹')
    return
  }
  rows.value.forEach(row => setSelected(row, checked))
}

async function refresh(): Promise<void> {
  const version = ++requestVersion
  loading.value = true
  loadError.value = false
  const params = {
    warehouseCode: warehouse.value || undefined,
    customerKeyword: filters.value.selectedCustomer ? undefined : filters.value.customerKeyword || undefined,
    dateFrom: filters.value.dateFrom || undefined,
    dateTo: filters.value.dateTo || undefined,
    shelfNo: filters.value.shelfNo || undefined,
    unclaimed: category.value === 'unclaimed',
    issues: category.value === 'issues',
    selectedCustomer: filters.value.selectedCustomer,
    zoneCode: filters.value.area.startsWith('z:') ? filters.value.area.slice(2) : undefined,
    noZone: filters.value.area === 'legacy',
    position: filters.value.shelfNo ? undefined : filters.value.position || undefined,
  }
  void adminOpsApi.stockCounts({ ...params, trackingNo: filters.value.trackingNo || undefined }).then(({ data }) => {
    if (version === requestVersion) stockCounts.value = data
  }).catch(() => { if (version === requestVersion) stockCounts.value = undefined })
  try {
    if (view.value === 'list') {
      const { data } = await adminOpsApi.packageList({
        ...params, current: page.value, size: pageSize.value, status: 20, trackingNo: filters.value.trackingNo || undefined,
      })
      if (version !== requestVersion) return
      rows.value = data.records || []
      total.value = data.total || 0
      if (page.value > maxPage.value) return await changePage(maxPage.value)
    } else {
      const { data } = warehouse.value
        ? await adminOpsApi.stockRack({ ...params, warehouseCode: warehouse.value })
        : { data: [] }
      if (version !== requestVersion) return
      slots.value = data || []
      alignRack()
      if (locatedId.value !== null && !slots.value.some(slot => slot.parcelId === locatedId.value)) {
        searchMessage.value = '已找到包裹，但当前货架没有可定位的格位。'
      }
    }
    await nextTick()
    if (version !== requestVersion || locatedId.value === null) return
    const key = view.value === 'rack' ? slots.value.find(slot => slot.parcelId === locatedId.value)?.id : locatedId.value
    const attribute = view.value === 'rack' ? 'slot' : 'parcel'
    if (key != null) document.querySelector(`[data-${attribute}="${key}"]`)?.scrollIntoView({ block: 'nearest', inline: 'nearest' })
  } catch {
    if (version !== requestVersion) return
    loadError.value = true
    rows.value = []
    slots.value = []
    total.value = 0
  } finally {
    if (version === requestVersion) loading.value = false
  }
}

function closeDetail() {
  detail.value = null
  locatedId.value = null
}

async function search() {
  cancelAutoSearch()
  if (lastAutoScan && draft.value.trackingNo === lastAutoScan && Date.now() - lastAutoTime < 1200) return
  if (!draft.value.shelfNo && draft.value.position && !/^[0-9]+(?:-[0-9]+)*$/.test(draft.value.position)) {
    ElMessage.warning('请填写库位数字或选择匹配的库位')
    return
  }
  if (draft.value.dateFrom && draft.value.dateTo && draft.value.dateFrom > draft.value.dateTo) {
    ElMessage.warning('结束日期不能早于开始日期')
    return
  }
  const lookup = ++lookupVersion
  const trackingNo = draft.value.trackingNo
  searchMessage.value = ''
  closeDetail()
  if (trackingNo) {
    try {
      const { data } = await adminOpsApi.locateStock(trackingNo)
      if (lookup !== lookupVersion) return
      if (data.status !== 20) {
        searchMessage.value = `${trackingNo} · 当前状态：${data.statusLabel || '不在已入库队列'}`
        return
      }
      if (data.warehouseCode && data.warehouseCode !== warehouse.value) {
        warehouse.value = data.warehouseCode
        selection.clear()
      }
      if (data.warehouseCode && !warehouseNames.value.has(data.warehouseCode)) {
        warehouses.value.push({ code: data.warehouseCode, name: data.warehouseCode, status: 0 })
      }
      draft.value = { ...emptyFilters(), trackingNo }
      category.value = 'all'
      detail.value = data
      locatedId.value = data.id
      if (view.value === 'rack' && !data.shelfNo) searchMessage.value = '已找到包裹，当前没有登记库位。'
    } catch {
      if (lookup === lookupVersion) searchMessage.value = '未能定位包裹，请核对单号后重试。'
      return
    }
  } else {
    selection.clear()
  }
  filters.value = { ...draft.value }
  await changePage(1)
}

function reset() {
  cancelAutoSearch()
  lookupVersion++
  draft.value = emptyFilters()
  filters.value = emptyFilters()
  category.value = 'all'
  searchMessage.value = ''
  closeDetail()
  selection.clear()
  void changePage(1)
}

function changeWarehouse() {
  cancelAutoSearch()
  for (const state of [draft.value, filters.value]) {
    state.area = state.position = state.shelfNo = ''
  }
  lookupVersion++
  searchMessage.value = ''
  closeDetail()
  selection.clear()
  draft.value.trackingNo = ''
  filters.value.trackingNo = ''
  void changePage(1)
}

function switchView(mode: 'list' | 'rack') {
  if (view.value === mode) return
  view.value = mode
  if (mode === 'rack' && !warehouse.value) {
    warehouse.value = warehouses.value.find(item => item.status === 1)?.code || warehouses.value[0]?.code || ''
    selection.clear()
    page.value = 1
  }
  void refresh()
}

function changeClaim(value: Category) {
  if (category.value === value) return
  cancelAutoSearch()
  category.value = value
  lookupVersion++
  searchMessage.value = ''
  closeDetail()
  selection.clear()
  draft.value.trackingNo = ''
  filters.value.trackingNo = ''
  void changePage(1)
}

function changePage(value: number) {
  tableScroll.value?.scrollTo({ top: 0 })
  page.value = value
  return refresh()
}

function formatTime(value?: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}

const batchMode = ref<'REMOVE' | 'PICK' | 'MOVE' | null>(null)

function openBatch(mode: NonNullable<typeof batchMode.value>) {
  if (warehouse.value && !busy.value) batchMode.value = mode
}

function continueBatch(packages: StockParcel[]) {
  const mode = batchMode.value
  batchMode.value = null
  if (mode === 'PICK') openPick(packages)
  if (mode === 'MOVE') openAction('MOVE', packages)
}

function batchRemoved(count: number) {
  batchMode.value = null
  selection.clear()
  closeDetail()
  ElMessage.success(`已下架 ${count} 件，记录可在「退货与回库 → 处理历史 → 下架记录」查看`)
  void refresh()
}

const pickRows = ref<StockParcel[]>([])

function canRequestPick(parcel: StockParcel) {
  return (parcel.userId ?? 0) > 0 && parcel.isAbnormal !== 1
}

function openPick(packages: StockParcel[]) {
  if (busy.value || !packages.length) return
  if (packages.some(parcel => !canRequestPick(parcel))) {
    ElMessage.warning('请先排除无人认领或已标记为问题件的包裹')
    return
  }
  const first = packages[0]!
  if (packages.some(parcel => parcel.userId !== first.userId || parcel.warehouseCode !== first.warehouseCode)) {
    ElMessage.warning('批量拣货请选择同一客户、同一仓库的包裹')
    return
  }
  pickRows.value = [...packages]
}

function pickSubmitted() {
  pickRows.value = []
  selection.clear()
  closeDetail()
  void refresh()
}

const actionOpen = ref(false)
const action = ref<'DETAIL' | 'REMOVE' | 'MOVE' | 'EDIT' | 'ASSIGN' | 'DELETE'>('EDIT')
const actionTitle = computed(() => ({ DETAIL: '包裹详情', REMOVE: '下架', MOVE: '移库位', EDIT: '修改资料', ASSIGN: '修改客户归属', DELETE: '删除包裹' })[action.value])
const actionRows = ref<StockParcel[]>([])
const parcelDetails = ref<StockParcel | null>(null)
const detailDraft = reactive({ goodsName: '', internalRemark: '', inTime: '', reason: '',
  markIssue: false, abnormalType: '', abnormalDescription: '' })
const issueTypes = ref<{ dictCode: string; dictName: string }[]>([])
const issueTypesLoading = ref(false)
const issueTypesError = ref(false)

function issueSummary(parcel: StockParcel) {
  if (parcel.isAbnormal !== 1) return ''
  const label = issueTypes.value.find(type => type.dictCode === parcel.abnormalType)?.dictName
  return [label, parcel.abnormalRemark].filter(Boolean).join(' · ') || '未填写问题描述'
}

async function loadIssueTypes() {
  if (issueTypesLoading.value || issueTypes.value.length) return
  issueTypesLoading.value = true
  issueTypesError.value = false
  try {
    const { data } = await dictApi.getByType('ABNORMAL_TYPE')
    issueTypes.value = data || []
  } catch {
    issueTypes.value = []
    issueTypesError.value = true
  } finally {
    issueTypesLoading.value = false
  }
}
const editField = ref<'goodsName' | 'internalRemark' | 'inTime'>('goodsName')
const editValue = ref('')
const reason = ref('')
const destinationCustomer = ref<number>()
const customerOptions = ref<{ id: number; username: string; realName?: string; customerCode?: string }[]>([])
let customerVersion = 0
const destinationWarehouse = ref('')
const destinations = ref<RackSlot[]>([])
const destinationIds = reactive<Record<number, number | string>>({})
const destinationLoading = ref(false)
let destinationVersion = 0

const detailTimeChanged = computed(() => !!parcelDetails.value
  && detailDraft.inTime !== (parcelDetails.value.inTime || '').slice(0, 16))
const detailNeedsReason = computed(() => detailTimeChanged.value
  || (!!destinationCustomer.value && destinationCustomer.value !== parcelDetails.value?.userId))

function openDetailOperation(mode: 'DELETE' | 'REMOVE') {
  reason.value = ''
  action.value = mode
}

async function saveDetails() {
  const parcel = parcelDetails.value
  if (busy.value || !parcel) return
  const slotId = Number(destinationIds[parcel.id]) || undefined
  const customerId = destinationCustomer.value === parcel.userId ? undefined : destinationCustomer.value
  const goodsName = detailDraft.goodsName === (parcel.goodsName || '') ? undefined : detailDraft.goodsName
  const internalRemark = detailDraft.internalRemark === (parcel.internalRemark || '') ? undefined : detailDraft.internalRemark
  const inTime = detailTimeChanged.value ? detailDraft.inTime : undefined
  if (detailTimeChanged.value && !inTime) { ElMessage.warning('请填写入库时间'); return }
  if (detailNeedsReason.value && !detailDraft.reason) { ElMessage.warning('请填写变更原因'); return }
  if (!slotId && !customerId && goodsName === undefined && internalRemark === undefined && !inTime && !detailDraft.markIssue) {
    ElMessage.info('没有需要保存的修改')
    return
  }
  busy.value = true
  try {
    await adminOpsApi.applyStockAction({
      action: 'UPDATE_DETAILS', packages: [{ id: parcel.id, slotId }], customerId, goodsName, internalRemark,
      inTime: inTime && inTime.length === 16 ? inTime + ':00' : inTime, reason: detailDraft.reason,
      abnormalType: detailDraft.markIssue ? detailDraft.abnormalType : undefined,
      abnormalDescription: detailDraft.markIssue ? detailDraft.abnormalDescription : undefined,
    })
    ElMessage.success('修改已保存')
    actionOpen.value = false
    selection.delete(parcel.id)
    closeDetail()
    await refresh()
  } catch {
    // The API client reports why the changes could not be saved.
  } finally {
    busy.value = false
  }
}

function openParcelDetails(parcel: StockParcel) {
  if (busy.value) return
  parcelDetails.value = parcel
  openAction('DETAIL', [parcel])
  Object.assign(detailDraft, { goodsName: parcel.goodsName || '', internalRemark: parcel.internalRemark || '',
    inTime: (parcel.inTime || '').slice(0, 16), reason: '', markIssue: false, abnormalType: '', abnormalDescription: '' })
  destinationWarehouse.value = parcel.warehouseCode || warehouse.value
  void loadDestinations()
}

function fillEditValue() {
  const parcel = parcelDetails.value
  if (!parcel) { editValue.value = ''; return }
  editValue.value = editField.value === 'inTime' ? (parcel.inTime || '').slice(0, 16) : parcel[editField.value] || ''
}

function openAction(mode: typeof action.value, packages: StockParcel[]) {
  if (busy.value || !packages.length) return
  action.value = mode
  actionRows.value = [...packages]
  editField.value = 'goodsName'
  fillEditValue()
  reason.value = ''
  destinationCustomer.value = undefined
  customerVersion++
  customerOptions.value = []
  destinationWarehouse.value = warehouse.value || packages[0]?.warehouseCode || ''
  actionOpen.value = true
  if (mode === 'MOVE') void loadDestinations()
}

async function findCustomers(keyword: string) {
  const version = ++customerVersion
  const text = keyword.trim()
  if (!text) {
    customerOptions.value = []
    return
  }
  try {
    const { data } = await userManageApi.searchCustomers(text, 10)
    if (version === customerVersion) customerOptions.value = data || []
  } catch {
    // The API client already reports the error.
  }
}

async function loadDestinations() {
  const version = ++destinationVersion
  destinations.value = []
  actionRows.value.forEach(row => { destinationIds[row.id] = '' })
  const destination = destinationWarehouse.value
  destinationLoading.value = !!destination
  if (!destination) return
  try {
    const { data } = await warehouseApi.freeSlots(destination)
    if (version === destinationVersion) destinations.value = data || []
  } catch {
    // The API client already reports the error.
  } finally {
    if (version === destinationVersion) destinationLoading.value = false
  }
}

async function saveAction() {
  if (busy.value || action.value === 'DETAIL') return
  if (action.value === 'DELETE') {
    const parcel = parcelDetails.value
    if (!parcel) return
    try {
      await ElMessageBox.confirm(
        '删除会移除错误录入的包裹资料，并保留删除日志。下架会保留包裹资料，并记录实物离开库位。确认删除 ' + parcel.trackingNo + '？',
        '再次确认删除', { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消', autofocus: false },
      )
    } catch { return }
    busy.value = true
    try {
      await adminOpsApi.batchDeletePackages({ ids: [parcel.id], stockOnly: true, reason: reason.value || undefined })
      ElMessage.success('包裹已删除')
      actionOpen.value = false
      selection.delete(parcel.id)
      closeDetail()
      await refresh()
    } catch {
      // The API client displays the reason deletion was blocked.
    } finally {
      busy.value = false
    }
    return
  }
  const data: StockAction = { action: action.value, packages: actionRows.value.map(row => ({ id: row.id })), reason: reason.value }
  if (action.value === 'ASSIGN') {
    if (!destinationCustomer.value || !reason.value) { ElMessage.warning('请选择目标客户并填写归属变更原因'); return }
    data.customerId = destinationCustomer.value
  }
  if (action.value === 'MOVE') {
    if (data.packages.some(pkg => !destinationIds[pkg.id])) { ElMessage.warning('请逐件选择目标库位'); return }
    data.packages = data.packages.map(pkg => ({ ...pkg, slotId: Number(destinationIds[pkg.id]) }))
  }
  if (action.value === 'EDIT') {
    const field = editField.value
    data[field] = field === 'inTime' && editValue.value.length === 16 ? editValue.value + ':00' : editValue.value
  }
  busy.value = true
  try {
    await adminOpsApi.applyStockAction(data)
    ElMessage.success(`${actionTitle.value}成功`)
    actionOpen.value = false
    selection.clear()
    closeDetail()
    await refresh()
  } catch {
    // The API client reports validation or state changes.
  } finally {
    busy.value = false
  }
}

watch(() => station.currentCode, code => {
  if (loadingWarehouses.value || code === warehouse.value) return
  if (code && !warehouseNames.value.has(code)) warehouses.value = [...station.warehouses]
  warehouse.value = code
  changeWarehouse()
})

async function loadStock(retry = false) {
  loadingWarehouses.value = true
  await station.load(retry)
  warehouses.value = [...station.warehouses]
  warehouse.value = station.currentCode
  loadingWarehouses.value = false
  await refresh()
}

onMounted(() => {
  void loadStock()
  void loadIssueTypes()
})
</script>

<style scoped>
.parcel-editor { display: grid; gap: 1rem; color: #17212e; }
.parcel-editor .parcel-facts { max-height: 55dvh; overflow-y: auto; }
.parcel-editor-heading { display: flex; align-items: center; justify-content: space-between; gap: .75rem; background: #edf3f8; border-radius: .5rem; padding: .75rem 1rem; }
.parcel-editor-heading p, .parcel-facts label { color: #596681; font-size: .8125rem; }
.parcel-editor-heading strong { display: block; margin-top: .25rem; }
.parcel-facts { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: .75rem 1rem; padding: 0 .25rem; }
.parcel-fact-wide { grid-column: 1 / -1; }
.parcel-facts :is(input:not([type=checkbox]), select, textarea) { width: 100%; margin-top: .25rem; }
.parcel-facts label:not(.parcel-issue-toggle) { display: block; }
.parcel-editor-footer { display: flex; justify-content: space-between; gap: .5rem; border-top: 1px solid #dce4ec; padding-top: .75rem; }
.control.parcel-delete { color: #a02028; border-color: #d79b9e; }
.control.parcel-delete:hover:not(:disabled) { background: #fff1f2; }
.stock-workspace { display: grid; grid-template-columns: minmax(0, 1fr); gap: .75rem; padding: 0 1rem 1rem; color: #17212e; font-size: .875rem; }
.toolbar { display: flex; flex-wrap: wrap; align-items: center; gap: .5rem; }
.topbar { padding-top: 1rem; padding-bottom: .125rem; }
.stock-heading { column-gap: 1.25rem; min-width: 0; }
.stock-heading select.control { max-width: min(14rem, 100%); }
.stock-refresh { margin-left: auto; min-height: 1.875rem; padding-block: .125rem; }
.stock-views { flex-wrap: nowrap; }
.stock-workspace .stock-customer { width: 9.5rem; }
.stock-workspace .stock-position { width: 6.5rem; }
.stock-workspace :deep(.el-input__wrapper) { border-radius: .45rem; box-shadow: inset 0 0 0 1px #bdc9d9; }
.stock-workspace :deep(.el-input__inner) { border: 0; box-shadow: none; font-size: .8125rem; padding: 0; background: transparent; }
.stock-workspace :deep(.el-input__wrapper.is-focus) { box-shadow: inset 0 0 0 1px #005bbf; }
.stock-zone { max-width: 7.5rem; padding-right: .375rem; appearance: auto; }
.stock-workspace :deep(.admin-query-main) { flex-basis: 9rem; }
.stock-workspace :deep(input[type=search]) { appearance: auto; }
.admin-query-segments .work-count { margin-left: .2rem; vertical-align: middle; }
.stock-heading select.control, .stock-views > button {
  min-height: 1.875rem;
  padding-block: .125rem;
}
.surface { background: #fff; border: 1px solid #dce4ec; border-radius: .7rem; }
.control, .primary, .outlined {
  min-height: 2rem; border: 1px solid #bdc9d9; border-radius: .45rem; padding: .25rem .625rem;
  background-color: #fff; font-size: .8125rem; white-space: nowrap;
}
select.control { appearance: auto; background-image: none; }
.primary { background: #005bbf; border-color: #005bbf; color: #fff; }
.outlined { border-color: #005bbf; color: #005bbf; }
.control:disabled, .primary:disabled, .outlined:disabled { opacity: .48; }
.batch-actions { margin-left: auto; }
.notice { border-radius: .5rem; background: #fff7df; padding: .5rem .75rem; }
.stock-results { display: grid; grid-template-columns: minmax(0,1fr); gap: .75rem; align-items: start; }
.stock-results.rack-results {
  grid-template-columns: minmax(0, 1fr) minmax(14rem, 29%);
  align-items: stretch;
}
.list-panel, .rack-panel { min-width: 0; }
.stock-table { width: 100%; min-width: 900px; table-layout: fixed; border-collapse: collapse; }
.stock-table th, .stock-table td { padding: .625rem .875rem; border-bottom: 1px solid #e8edf3; text-align: left; font-size: .875rem; line-height: 1.4; }
.stock-table th { background: #edf2f7; font-size: .8125rem; }
.stock-table :is(th,td):first-child { text-align: center; }
.stock-table .empty, .empty { text-align: center; color: #596681; padding: 1.5rem; }
.stock-table .selected td { background: #eaf2ff; }
.stock-table .located td { background: #e4efff; }
.stock-table .located td:first-child { box-shadow: inset 3px 0 #005bbf; }
.tracking-number { overflow-wrap: anywhere; font-family: ui-monospace, monospace; font-weight: 650; }
.row-actions { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); align-items: center; gap: .25rem; white-space: nowrap; color: #005bbf; }
.row-actions button { padding: .375rem .4rem; border-radius: .375rem; }
.row-actions button:disabled { color: #64748b; cursor: not-allowed; }
.detail-actions button:disabled { color: #64748b; background: #f1f5f9; cursor: not-allowed; opacity: 1; }
.row-actions button:not(:disabled):hover { background: #eaf2ff; text-decoration: underline; }
.unclaimed-tag, .problem-tag, .pick-tag, .location-tag { display: inline-block; padding: .125rem .35rem; border-radius: .3rem; white-space: nowrap; font-size: .75rem; }
.unclaimed-tag { background: #fde68a; color: #713f12; }
.pick-tag { background: #dbeafe; color: #1e40af; }
.problem-tag { background: #fecaca; color: #991b1b; }
.location-tag { background: #005bbf; color: #fff; margin-left: .25rem; }
.rack-cell .location-tag { margin-left: 0; }
/* The table scrolls inside the card, leaving the footer in the same border. */
.stock-list { padding-bottom: .75rem; }
.stock-scroll { overflow: auto; border-radius: .7rem; }
.stock-table th { position: sticky; top: 0; z-index: 2; box-shadow: inset 0 -1px #dce4ec; }
.stock-table tbody tr:hover { background: #f6f9fc; }
@media (min-width: 768px) {
  .stock-list { display: flex; flex-direction: column; height: 100dvh; }
  .stock-list > * { flex-shrink: 0; }
  .stock-list .stock-results { flex: 1; min-height: 0; grid-template-rows: minmax(0, 1fr); align-items: stretch; }
  .list-panel { min-height: 0; display: flex; flex-direction: column; overflow: hidden; }
  .stock-scroll { flex: 1; border-radius: .7rem .7rem 0 0; }
}
@media (min-width: 600px) {
  .stock-table :is(th, td):last-child:not([colspan]) { position: sticky; right: 0; box-shadow: -1px 0 #e8edf3; }
  .stock-table th:last-child { z-index: 3; }
  .stock-table tbody tr { background-color: white; }
  .stock-table tbody tr:hover { background-color: #f6f9fc; }
  .stock-table tbody tr:not(.selected, .located) td:last-child { background-color: inherit; }
}
.detail-panel { min-width: 0; min-height: 22rem; padding: 1rem 1.125rem; }
.detail-header { justify-content: space-between; margin-bottom: .625rem; }
.detail-header button { color: #005bbf; font-size: .75rem; }
.slot-heading { color: #005bbf; font-family: ui-monospace, monospace; font-size: clamp(1.65rem, 3vw, 2.75rem); font-weight: 750; overflow-wrap: anywhere; }
.detail-placeholder { margin-top: .75rem; color: #526079; line-height: 1.6; }
.detail-tags { margin-top: .375rem; }
.details { display: grid; grid-template-columns: auto minmax(0,1fr); gap: .875rem 1rem; margin: .875rem 0; padding: .875rem 0; border-block: 1px solid #dce4ec; }
.details dt { color: #526079; }
.details dd { overflow-wrap: anywhere; }
.detail-actions > button { flex: 1 1 auto; }
.detail-secondary-actions { margin-top: 1.25rem; gap: .625rem; }
.detail-secondary-actions > button { flex: 1 1 auto; }
.rack-panel { padding: .625rem; }
.rack-toolbar { margin-bottom: .625rem; }
.legend { margin-left: auto; font-size: .75rem; }
.legend span { display: inline-flex; align-items: center; gap: .2rem; }
.legend i { width: .7rem; height: .7rem; border-radius: .15rem; }
.rack-layer { display: grid; grid-template-columns: 2.25rem 1fr; gap: .35rem; margin-bottom: .35rem; }
.layer-label { align-content: center; font-size: .75rem; color: #526079; }
.rack-grid { display: grid; gap: .35rem; }
.rack-cell { position: relative; display: flex; min-height: 4.75rem; flex-direction: column; align-items: center; justify-content: center; gap: .25rem; border: 1px solid transparent; border-radius: .4rem; padding: .375rem; }
.rack-cell.has-parcel { cursor: pointer; padding-top: 1rem; }
.rack-cell button { font: 600 .8125rem ui-monospace, monospace; overflow-wrap: anywhere; }
.rack-cell input { position: absolute; top: .375rem; left: .375rem; width: .875rem; height: .875rem; }
.slot-tags { display: flex; flex-wrap: wrap; justify-content: center; gap: .2rem; }
.vacant { background: #edf1f7; }
.occupied { background: #506581; color: #fff; }
.problem { background: #fee2e2; color: #991b1b; }
.unclaimed { background: #fef3c7; color: #713f12; }
.inactive { background: repeating-linear-gradient(135deg, #e5ebf3, #e5ebf3 4px, #f5f7fb 4px, #f5f7fb 8px); }
.rack-cell.selected.occupied, .rack-cell.is-active.occupied { background: #deebff; color: #103e80; }
.rack-cell.is-active { outline: 3px solid #005bbf; outline-offset: -3px; }
.rack-cell.filtered:not(.is-active) { opacity: .43; }
@media (max-width: 800px) { .stock-results.rack-results { grid-template-columns: minmax(0,1fr); } }
</style>
