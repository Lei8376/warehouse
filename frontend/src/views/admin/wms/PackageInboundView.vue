<template>
  <div class="warehouse-page warehouse-list">
    <WarehousePageHeader title="包裹入库" :busy="loading || batchBusy || scanningInbound" @refresh="loadList">
      <RouterLink class="admin-query-button admin-query-outline inline-flex items-center" to="/admin/in-stock">查看已入库</RouterLink>
    </WarehousePageHeader>
    <section class="scan-strip inbound-scan-strip" aria-labelledby="scan-label">
      <div class="inbound-scan-layout">
        <div class="inbound-scan-actions">
          <h2 id="scan-label" class="whitespace-nowrap text-lg font-bold">扫码登记</h2>
          <div class="scan-controls">
            <TrackingScanInput ref="inboundScanner" label="登记入库" hide-camera placeholder="输入或扫描快递单号"
              :busy="!stationWarehouse || scanningInbound || !!restockPreview || inboundDialog || createDialog || batchBusy || !!allocationNotice" :auto-lookup="canScanInbound" @scan="findInbound" />
          </div>
          <div class="inbound-allocation" role="group" aria-label="入库分配范围">
            <select v-model="scanZone" class="admin-query-control" aria-label="入库分区"
              :disabled="!stationWarehouse || allocationBusy" @change="changeScanZone">
              <option value="">默认分配</option>
              <option v-for="zone in scanZones" :key="zone" :value="zone">{{ zone }} 区</option>
            </select>
            <select v-model="scanRow" class="admin-query-control" aria-label="入库货架"
              :disabled="!scanZone || allocationBusy" @change="changeScanRow">
              <option value="">全部货架</option>
              <option v-for="row in scanRows" :key="row" :value="row">{{ row }}</option>
            </select>
            <div class="inbound-shelf">
              <el-autocomplete v-model="scanShelf" clearable aria-label="指定入库库位"
                :disabled="!scanRow || allocationBusy" placeholder="指定库位"
                :fetch-suggestions="suggestScanShelves" @input="saveScanScope" @select="saveScanScope" />
            </div>
          </div>
        </div>
        <div role="status" aria-live="polite" class="scan-feedback" :class="scanResult?.slot
          ? 'border-green-200 bg-green-100 text-green-900'
          : scanResult ? 'border-amber-200 bg-amber-50 text-amber-950' : 'border-surface-container-high bg-surface-container-low'">
          <span v-if="scanResult?.slot" class="material-symbols-outlined text-3xl" aria-hidden="true">check_circle</span>
          <div class="min-w-0">
            <p class="inbound-result-title font-bold">{{ scanningInbound ? '正在登记入库…' : (scanResult?.title || '等待扫码') }}</p>
            <p v-if="scanResult?.message" class="mt-1 text-sm">{{ scanResult.message }}</p>
            <p v-if="scanResult && !scanResult.slot" class="break-all text-sm">{{ scanResult.trackingNo }}</p>
          </div>
          <div v-if="scanResult?.slot" class="result-slot">
            <p class="text-xs font-semibold">库位</p>
            <p class="inbound-result-code break-words font-mono font-bold leading-none">{{ scanResult.slot }}</p>
            <span class="sr-only">快递单号 {{ scanResult.trackingNo }}</span>
          </div>
        </div>
      </div>
    </section>

    <el-dialog v-model="allocationDialogOpen" title="请重新选择库位" width="min(26rem, 92vw)"
      :close-on-click-modal="false" @closed="focusAfterAllocationNotice">
      <p>{{ allocationNotice }}</p>
      <template #footer><el-button type="primary" @click="allocationDialogOpen = false">知道了</el-button></template>
    </el-dialog>

    <AdminQueryBar v-model="query.trackingNo" label="待入库查询" input-label="查询快递单号"
      clearable placeholder="查询快递单号 / 扫码" :max-length="64" :busy="batchBusy" @search="applyFilters" @reset="resetQuery">
      <div class="inbound-customer">
        <el-autocomplete v-model="query.customerKeyword" clearable :trigger-on-focus="false" :debounce="160"
          :fetch-suggestions="suggestCustomers" aria-label="查询客户" placeholder="客户姓名或代码"
          @input="query.customerId = undefined" @select="selectCustomer" @keydown.enter.prevent="submitCustomer">
          <template #default="{ item }">{{ item.value }} <span class="text-xs text-slate-500">{{ item.customerCode }}</span></template>
        </el-autocomplete>
      </div>
      <AdminDateRange v-model:from="query.dateFrom" v-model:to="query.dateTo" label="预报" @search="applyFilters" />
    </AdminQueryBar>

    <div class="admin-query admin-list-actions justify-between">
      <p class="font-semibold" aria-live="polite">已选 {{ selectedIds.length }} 件</p>
      <div class="flex flex-wrap gap-2">
        <button type="button" class="admin-query-button admin-query-primary"
          :disabled="!selectedIds.length || batchBusy || !stationWarehouse || scanningInbound" @click="batchInbound">批量入库</button>
        <button type="button" class="admin-query-button admin-query-outline"
          :disabled="!selectedIds.length || batchBusy" @click="openBatchEdit()">批量修改</button>
        <button type="button" class="admin-query-button admin-query-danger"
          :disabled="!selectedIds.length || batchBusy" @click="batchDelete()">批量删除</button>
        <button type="button" class="admin-query-button" :disabled="!list.length || loading" @click="exportList">导出当前页</button>
        <button type="button" class="admin-query-button admin-query-outline" @click="openCreateDialog">新增包裹</button>
      </div>
    </div>
    <section class="admin-table-card" aria-label="待入库">
      <div class="admin-table-scroll" ref="tableScroll">
        <table class="queue-table admin-record-table">
          <colgroup><col class="w-12" /><col class="w-[36%]" /><col class="w-[21%]" /><col /><col class="w-28" /></colgroup>
          <thead>
            <tr>
              <th class="w-12"><input type="checkbox" aria-label="全选当前页" class="rounded"
                :checked="allSelected" :indeterminate.prop="selectedIds.length > 0 && !allSelected"
                :disabled="batchBusy || loading || !list.length" @change="toggleAll" /></th>
              <th>快递单号</th><th>客户</th><th>预报时间</th><th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="loading"><td colspan="5" class="py-10 text-center text-outline">正在加载包裹…</td></tr>
            <tr v-else-if="listError"><td colspan="5" class="py-10 text-center text-error">加载失败，请重新查询。</td></tr>
            <tr v-else-if="!list.length"><td colspan="5" class="py-10 text-center text-outline">暂无待入库包裹</td></tr>
            <template v-else>
              <tr v-for="item in list" :key="item.id" data-detail @click="queueDetail = item" :class="{ 'is-selected': selectedIds.includes(item.id) || queueDetail?.id === item.id }">
                <td @click.stop><input v-model="selectedIds" type="checkbox" :value="item.id" :aria-label="`选择 ${item.trackingNo}`" class="rounded" :disabled="batchBusy" /></td>
                <td><AdminTableText class="font-mono font-bold" :text="item.trackingNo" clickable @activate="queueDetail = item" /></td>
                <td><span v-if="item.userId === 0" class="rounded bg-amber-200 px-1.5 py-0.5 text-xs text-amber-900">无人认领</span>
                  <AdminTableText v-else :text="item.customerName" /></td>
                <td>{{ formatDate(item.reportedAt) }}</td>
                <td><button type="button" class="admin-table-action" :disabled="scanningInbound || batchBusy" @click.stop="openInbound(item)">手动入库</button></td>
              </tr>
            </template>
          </tbody>
        </table>
      </div>
      <AdminListPager v-model:size="pageSize" :page="page" :total="total" unit="件" label="待入库分页"
        :disabled="loading || batchBusy" @change="changePage" />
    </section>

    <el-dialog v-model="restockOpen" title="确认再次入库" width="min(480px, 94vw)"
      :close-on-click-modal="false" :close-on-press-escape="!scanningInbound"
      :show-close="!scanningInbound" @opened="restockConfirmButton?.focus()" @closed="focusInboundScanner">
      <form v-if="restockPreview" class="space-y-4" @submit.prevent="confirmRestock">
        <dl class="grid grid-cols-[auto_1fr] gap-x-5 gap-y-2 text-sm">
          <dt>快递单号</dt><dd class="break-all font-mono">{{ restockPreview.trackingNo }}</dd>
          <dt>首次入库时间</dt><dd>{{ restockPreview.firstInboundAt ? formatDate(restockPreview.firstInboundAt) : '暂无记录' }}</dd>
          <dt>出库时间</dt><dd>{{ restockPreview.outboundAt ? formatDate(restockPreview.outboundAt) : '暂无记录' }}</dd>
        </dl>
        <p>确认再次入库后，系统会分配空闲库位。</p>
        <p v-if="restockError" role="alert" class="text-error">{{ restockError }}</p>
        <div class="flex justify-end gap-2">
          <button type="button" class="btn-secondary" :disabled="scanningInbound" @click="restockOpen = false">取消</button>
          <button ref="restockConfirmButton" type="submit" class="btn-primary" :disabled="scanningInbound">确认再次入库</button>
        </div>
      </form>
    </el-dialog>

    <BusinessRecord v-model="queueDetail" type="parcel" :rows="list" v-slot="{row}">
      <el-button type="danger" plain :disabled="batchBusy" @click="batchDelete(row)">删除</el-button>
      <el-button :disabled="batchBusy" @click="openBatchEdit(row)">修改</el-button>
      <el-button type="primary" :disabled="batchBusy" @click="queueDetail=null; openInbound(row)">手动入库</el-button>
    </BusinessRecord>
    <el-drawer v-model="batchEditVisible" :title="singleEdit ? '修改包裹 · '+singleEdit.trackingNo : '批量修改'" append-to-body :before-close="closeEdit" size="min(460px, 94vw)" :close-on-click-modal="false">
      <form class="space-y-4" @submit.prevent="saveBatchEdit">
        <label class="block space-y-1 text-sm">修改字段
          <select v-model="batchEdit.field" @change="fillEditValue" class="input-field">
            <option value="goodsName">货品名称</option>
            <option value="internalRemark">内部备注</option>
          </select>
        </label>
        <label class="block space-y-1 text-sm">新内容
          <textarea v-model.trim="batchEdit.value" class="input-field" rows="3" maxlength="255" required />
        </label>
        <div class="flex justify-end gap-2">
          <button type="button" class="btn-secondary" :disabled="batchBusy" @click="closeEdit()">取消</button>
          <button type="submit" class="btn-primary" :disabled="batchBusy || !batchEdit.value">保存</button>
        </div>
      </form>
    </el-drawer>

    <el-dialog v-model="batchResultVisible" title="批量入库结果" width="min(640px, 94vw)">
      <ul class="max-h-80 divide-y overflow-auto">
        <li v-for="result in batchResults" :key="result.trackingNo" class="flex flex-wrap items-center justify-between gap-2 py-2">
          <span class="font-mono">{{ result.trackingNo }}</span>
          <span>{{ result.title }} {{ result.slot || result.message }}</span>
        </li>
      </ul>
    </el-dialog>

    <el-drawer v-model="createDialog" title="新增待入库包裹" size="min(500px, 96vw)" :before-close="closeCreate" append-to-body>
        <div class="space-y-4">
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">选择用户 *</label>
            <div class="relative">
              <input v-model="createUserKw" @input="searchCreateUsers" type="text" placeholder="搜索用户名/手机/代码..."
                class="input-field h-10 text-sm" />
              <div v-if="createUserDropdown && createUserOpts.length > 0"
                class="absolute z-10 top-full left-0 right-0 mt-1 bg-surface-container-lowest border border-surface-container-low rounded-xl shadow-card max-h-44 overflow-y-auto">
                <button v-for="u in createUserOpts" :key="u.id" @click="selectCreateUser(u)"
                  class="w-full flex items-center gap-3 px-4 py-2.5 hover:bg-surface-container text-left">
                  <div class="w-7 h-7 bg-primary/10 rounded-full flex items-center justify-center">
                    <span class="text-xs font-bold text-primary">{{ u.username?.[0]?.toUpperCase() }}</span>
                  </div>
                  <div>
                    <p class="text-sm font-bold text-on-surface">{{ u.username }}</p>
                    <p class="text-[10px] text-outline">{{ u.realName }} · {{ roleLabel(u.role) }}</p>
                  </div>
                </button>
              </div>
            </div>
            <div v-if="createForm.selectedUser" class="flex items-center gap-2 px-3 py-2 bg-primary/8 rounded-xl text-sm mt-1">
              <span class="font-bold text-primary">{{ createForm.selectedUser.username }}</span>
              <span class="text-outline text-xs">{{ createForm.selectedUser.realName }}</span>
              <button @click="createForm.selectedUser = null; createUserKw = ''" class="ml-auto text-outline hover:text-error text-base">×</button>
            </div>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">快递单号</label>
            <input v-model="createForm.trackingNo" type="text" class="input-field" placeholder="不填将自动生成临时单号" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">货品名称</label>
            <input v-model="createForm.goodsName" type="text" class="input-field" placeholder="可选" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">快递公司</label>
            <input v-model="createForm.carrier" type="text" class="input-field" placeholder="如：顺丰、韵达" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">备注</label>
            <textarea v-model="createForm.remark" rows="2" class="input-field resize-none" placeholder="可选"></textarea>
          </div>
        </div>
        <template #footer>
          <el-button :disabled="creating" @click="closeCreate()">取消</el-button>
          <el-button type="primary" :loading="creating" @click="handleCreate">创建包裹</el-button>
        </template>
    </el-drawer>

    <!-- 入库弹框 -->
    <div v-if="inboundDialog" class="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4" @click.self="inboundDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl w-full max-w-xl shadow-primary-md overflow-y-auto max-h-[92vh]">
        <div class="p-6 border-b border-surface-container-low flex items-center justify-between">
          <h3 class="font-bold text-on-surface text-lg">手动入库</h3>
          <button @click="inboundDialog = false" class="p-1 rounded-lg text-outline hover:text-on-surface">
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>
        <div class="p-6 space-y-4">
          <!-- 仓库选择 -->
          <div class="space-y-1.5">
            <label class="text-sm text-on-surface-variant">仓库：</label>
            <select v-model="inboundForm.warehouseCode" @change="changeInboundWarehouse" class="input-field">
              <option value="">-- 请选择仓库 --</option>
              <option v-for="wh in availableWarehouses" :key="wh.code" :value="wh.code">{{ wh.name }}</option>
            </select>
          </div>
          <!-- 库位选择（可视化面板） -->
          <div class="space-y-2">
            <div class="flex items-center justify-between">
              <label class="text-sm text-on-surface-variant">
                <span class="text-error">* </span>入库货位：
              </label>
              <div class="flex items-center gap-3 text-xs text-outline">
                <span class="inline-flex items-center gap-1">
                  <span class="w-3 h-3 rounded-sm border border-green-400 bg-green-100 inline-block"></span>空闲
                </span>
                <span class="inline-flex items-center gap-1">
                  <span class="w-3 h-3 rounded-sm border border-blue-400 bg-blue-100 inline-block"></span>已占用
                </span>
                <span class="inline-flex items-center gap-1">
                  <span class="w-3 h-3 rounded-sm border-2 border-primary bg-primary/10 inline-block"></span>已选
                </span>
              </div>
            </div>
            <div v-if="inboundForm.shelfNo"
              class="flex items-center gap-2 px-3 py-2 rounded-xl bg-primary/8 border border-primary/20">
              <span class="material-symbols-outlined text-primary text-base">shelves</span>
              <span class="font-bold text-primary text-sm">{{ inboundForm.shelfNo }}</span>
              <button @click="inboundForm.shelfNo = ''" class="ml-auto text-outline hover:text-error text-base leading-none">×</button>
            </div>
            <p v-else class="text-xs text-outline px-1">请选择一个空闲库位。</p>
            <p v-if="inboundTarget?.preferredSlotCode" class="text-xs text-on-surface-variant">
              客户选填 {{ inboundTarget.preferredSlotCode }}
              <span v-if="!slotLoadingInbound && !freeSlotsForInbound.some(slot => slot.fullSlotCode === inboundTarget.preferredSlotCode)
                && inboundForm.shelfNo !== inboundTarget.preferredSlotCode"> · 当前仓库不可用，请改选</span>
            </p>
            <p v-if="slotError" role="alert" class="text-sm text-error">{{ slotError }}</p>
            <div v-if="slotPanelOpen" class="border border-surface-container-low rounded-2xl bg-surface-container-lowest overflow-hidden">
              <div v-if="slotLoadingInbound" class="flex items-center justify-center gap-2 py-6 text-outline text-sm">
                <span class="material-symbols-outlined animate-spin text-base">progress_activity</span>加载库位...
              </div>
              <div v-else-if="!slotError && freeSlotsForInbound.length === 0" class="py-6 text-center text-sm text-outline">
                当前仓库没有空闲库位。<RouterLink class="text-primary" to="/admin/warehouse-config">查看库位配置</RouterLink>
              </div>
              <div v-else class="p-3 space-y-3 max-h-56 overflow-y-auto">
                <div v-for="(rowSlots, rowKey) in groupedSlotsForInbound" :key="rowKey">
                  <p class="text-[10px] font-bold text-outline mb-1.5 px-1">{{ rowKey }} 排</p>
                  <div class="flex flex-wrap gap-1.5">
                    <button v-for="slot in rowSlots" :key="slot.id" type="button"
                      @click="selectSlot(slot)"
                      :disabled="slot.status === 2"
                      :title="slot.status === 2 ? `已占用` : '点击选择'"
                      :class="[
                        'slot-btn text-xs font-mono px-2 py-1 rounded-lg border transition-all',
                        inboundForm.shelfNo === slot.fullSlotCode
                          ? 'bg-primary text-white border-primary shadow-sm'
                          : slot.status === 2
                            ? 'bg-blue-50 border-blue-200 text-blue-500 cursor-not-allowed opacity-60'
                            : 'bg-green-50 border-green-300 text-green-800 hover:bg-green-100 hover:border-green-500'
                      ]">
                      {{ slot.fullSlotCode }}
                    </button>
                  </div>
                </div>
              </div>
            </div>
            <button type="button" @click="toggleSlotPanel"
              class="w-full flex items-center justify-center gap-2 py-2 text-xs text-primary border border-primary/20 rounded-xl hover:bg-primary/5 transition-colors">
              <span class="material-symbols-outlined text-base">{{ slotPanelOpen ? 'expand_less' : 'expand_more' }}</span>
              {{ slotPanelOpen ? '收起库位面板' : '展开库位选择面板' }}
              <span v-if="!slotPanelOpen && freeSlotsForInbound.length > 0" class="text-success font-bold">
                ({{ freeSlotsForInbound.length }} 个空闲)
              </span>
            </button>
          </div>
          <!-- 货物类别 -->
          <div class="space-y-1.5">
            <label class="text-sm text-on-surface-variant"><span class="text-error">* </span>货物类别：</label>
            <select v-model="inboundForm.goodsType" class="input-field">
              <option value="">请选择类型</option>
              <option value="普通货物">普通货物</option>
              <option value="电子产品">电子产品</option>
              <option value="服装">服装</option>
              <option value="化妆品">化妆品</option>
              <option value="食品">食品</option>
              <option value="其他">其他</option>
            </select>
          </div>
          <!-- 尺寸重量 -->
          <div class="grid grid-cols-2 gap-4">
            <div class="space-y-1.5">
              <label class="text-sm text-on-surface-variant">入库实重（kg，必填）：</label>
              <input v-model.number="inboundForm.weight" type="number" min="0.001" max="99999.999" step="0.001" class="input-field" placeholder="0.00" />
            </div>
            <div class="space-y-1.5">
              <label class="text-sm text-on-surface-variant">长(cm)：</label>
              <input v-model.number="inboundForm.length" type="number" min="0" step="0.1" class="input-field" placeholder="0.00" />
            </div>
            <div class="space-y-1.5">
              <label class="text-sm text-on-surface-variant">宽(cm)：</label>
              <input v-model.number="inboundForm.width" type="number" min="0" step="0.1" class="input-field" placeholder="0.00" />
            </div>
            <div class="space-y-1.5">
              <label class="text-sm text-on-surface-variant">高(cm)：</label>
              <input v-model.number="inboundForm.height" type="number" min="0" step="0.1" class="input-field" placeholder="0.00" />
            </div>
          </div>
          <!-- 报备备注 -->
          <div class="space-y-1.5">
            <label class="text-sm text-on-surface-variant">报备备注：</label>
            <textarea v-model="inboundForm.preReportRemark" rows="2" class="input-field resize-none"
              :placeholder="inboundTarget?.remark || ''" />
          </div>
          <!-- 入库备注 -->
          <div class="space-y-1.5">
            <label class="text-sm text-on-surface-variant">入库备注：</label>
            <textarea v-model="inboundForm.inboundRemark" rows="2" class="input-field resize-none" placeholder="选填" />
          </div>
          <!-- 是否打印 -->
          <div class="space-y-1.5">
            <label class="text-sm text-on-surface-variant">是否打印：</label>
            <div class="flex gap-4">
              <label class="flex items-center gap-2 cursor-pointer">
                <input v-model="inboundForm.isPrint" :value="true" type="radio" class="rounded-full" />
                <span class="text-sm">是</span>
              </label>
              <label class="flex items-center gap-2 cursor-pointer">
                <input v-model="inboundForm.isPrint" :value="false" type="radio" class="rounded-full" />
                <span class="text-sm">否</span>
              </label>
            </div>
          </div>
          <!-- 发货方式 -->
          <div class="space-y-1.5">
            <label class="text-sm text-on-surface-variant">发货方式：</label>
            <p class="text-base font-bold text-error">{{ inboundTarget?.deliveryMode || '集齐再发' }}</p>
          </div>
          <WorkPhotoCapture v-if="inboundDialog" v-model="inboundPhoto" label="入库包裹及面单照片（必填）"
            :disabled="inbounding" @busy-change="inboundPhotoBusy = $event" />

        </div>
        <div class="p-6 border-t border-surface-container-low flex gap-3">
          <button @click="handleInbound" :disabled="inbounding || inboundPhotoBusy"
            class="btn-primary flex-1 flex items-center justify-center gap-2">
            <span class="material-symbols-outlined text-base">warehouse</span>
            {{ inbounding ? '入库中...' : '确认入库' }}
          </button>
          <button @click="inboundDialog = false" class="btn-secondary px-6">取消</button>
        </div>
      </div>
    </div>

  </div>
</template>

<script setup lang="ts">
import BusinessRecord from '@/components/admin/BusinessRecord.vue' 
import AdminListPager from '@/components/admin/AdminListPager.vue'
import WarehousePageHeader from '@/components/admin/WarehousePageHeader.vue'
import AdminQueryBar from '@/components/admin/AdminQueryBar.vue'
import AdminDateRange from '@/components/admin/AdminDateRange.vue'
import AdminTableText from '@/components/admin/AdminTableText.vue' 
import { confirmDeletionWithReason } from '@/utils/confirmDeletion'
import { ref, computed, nextTick, onMounted, onUnmounted, watch } from 'vue'
import TrackingScanInput from '../ops/components/TrackingScanInput.vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminOpsApi, warehouseApi } from '@/api/adminOps'
import { useWarehouseStationStore } from '@/store/warehouseStation'
import { storeToRefs } from 'pinia'
import { userManageApi } from '@/api/userManage'
import WorkPhotoCapture from '@/views/admin/ops/components/WorkPhotoCapture.vue'

const route = useRoute()

const loading = ref(false), inbounding = ref(false)
const list = ref<any[]>([]), total = ref(0), page = ref(1), pageSize = ref(20)
const selectedIds = ref<number[]>([])
const tableScroll = ref<HTMLDivElement>()
let suggestionVersion = 0
async function suggestCustomers(text: string, done: (items: Record<string, any>[]) => void) {
  const version = ++suggestionVersion
  const prefix = text.trim().toLowerCase()
  if (!prefix) return done([])
  try {
    const { data } = await userManageApi.searchCustomers(prefix, 15)
    if (version !== suggestionVersion) return
    done(data.filter((user: any) => [user.realName, user.username, user.customerCode]
      .some(field => field?.toLowerCase().startsWith(prefix)))
      .map((user: any) => ({ ...user, value: user.realName || user.username })))
  } catch { if (version === suggestionVersion) done([]) }
}
let customerTimer: number | undefined
function submitCustomer() {
  window.clearTimeout(customerTimer)
  customerTimer = window.setTimeout(applyFilters, 0)
}
function selectCustomer(item: Record<string, any>) {
  query.value.customerId = item.id
  submitCustomer()
}
onUnmounted(() => window.clearTimeout(customerTimer))
const emptyQuery = () => ({ customerId: undefined as number | undefined, trackingNo: '', customerKeyword: '', dateFrom: '', dateTo: '' })
const query = ref(emptyQuery())
const appliedQuery = ref(emptyQuery())
const listError = ref(false)
const queueDetail = ref<any>(null)
const batchBusy = ref(false)
const batchEditVisible = ref(false)
const batchEdit = ref<{ field: 'goodsName' | 'internalRemark'; value: string }>({ field: 'goodsName', value: '' })
const batchResultVisible = ref(false)
interface InboundResult { trackingNo: string; title: string; slot?: string; message: string }
const batchResults = ref<InboundResult[]>([])

// 新增包裹
const createDialog = ref(false), creating = ref(false)
const createUserKw = ref(''), createUserOpts = ref<any[]>([]), createUserDropdown = ref(false)
const createForm = ref({ selectedUser: null as any, trackingNo: '', goodsName: '', carrier: '', remark: '' })

// 入库
const inboundDialog = ref(false)
const inboundTarget = ref<any>(null)
const inboundScanner = ref<InstanceType<typeof TrackingScanInput>>()
const scanningInbound = ref(false)
const scanResult = ref<InboundResult | null>(null)
interface RestockPreview {
  taskId: number
  trackingNo: string
  warehouseCode: string
  firstInboundAt?: string
  outboundAt?: string
}
const restockPreview = ref<RestockPreview>()
const restockConfirmButton = ref<HTMLButtonElement>()
const restockError = ref('')
const restockOpen = computed({
  get: () => !!restockPreview.value,
  set: open => { if (!open && !scanningInbound.value) restockPreview.value = undefined },
})
const station = useWarehouseStationStore()
const { currentCode: stationWarehouse, activeWarehouses: stationWarehouses } = storeToRefs(station)
const scanZone = ref('')
const scanRow = ref('')
const scanShelf = ref('')
const scanZones = ref<string[]>([])
const scanSlots = ref<SlotItem[]>([])
const scanRows = computed(() => [...new Set(scanSlots.value
  .filter(slot => slot.zoneCode === scanZone.value && slot.rowNo)
  .map(slot => slot.rowNo))])
const slotsOnScanRow = computed(() => scanSlots.value.filter(slot =>
  slot.zoneCode === scanZone.value && slot.rowNo === scanRow.value))
const allocationBusy = computed(() => scanningInbound.value || batchBusy.value || restockOpen.value)
const allocationNotice = ref('')
const allocationDialogOpen = computed({
  get: () => !!allocationNotice.value,
  set: open => { if (!open) allocationNotice.value = '' },
})

function scopeKey(warehouse: string) {
  return 'inbound-scope:' + warehouse
}

function saveScanScope() {
  if (!stationWarehouse.value) return
  sessionStorage.setItem(scopeKey(stationWarehouse.value), JSON.stringify({
    zone: scanZone.value, row: scanRow.value, shelf: selectedScanSlot.value?.fullSlotCode || '',
  }))
}

function changeScanZone() {
  scanRow.value = ''
  changeScanRow()
}

function changeScanRow() {
  scanShelf.value = ''
  saveScanScope()
}

function suggestScanShelves(text: string, done: (items: { value: string }[]) => void) {
  const needle = text.replace(/-/g, '').toUpperCase()
  done(slotsOnScanRow.value.filter(slot => slot.fullSlotCode.replace(/-/g, '').toUpperCase().includes(needle))
    .slice(0, 30).map(slot => ({ value: slot.fullSlotCode })))
}

const selectedScanSlot = computed(() => slotsOnScanRow.value.find(slot =>
  slot.fullSlotCode.toUpperCase() === scanShelf.value.trim().toUpperCase()))

function scanScope() {
  if (scanShelf.value.trim() && !selectedScanSlot.value) {
    allocationNotice.value = '请从当前货架选择库位，或清空库位后在货架内自动分配。'
    return
  }
  return { zoneCode: scanZone.value || undefined, rowNo: scanRow.value || undefined, shelfNo: selectedScanSlot.value?.fullSlotCode }
}

watch(stationWarehouse, async (warehouse, _, onCleanup) => {
  let current = true
  onCleanup(() => { current = false })
  scanZone.value = ''
  scanRow.value = ''
  scanShelf.value = ''
  scanZones.value = []
  scanSlots.value = []
  if (!warehouse) return
  const saved = sessionStorage.getItem(scopeKey(warehouse))
  if (saved) {
    const scope = JSON.parse(saved) as { zone: string; row?: string; shelf: string }
    scanZone.value = scope.zone
    scanRow.value = scope.row || ''
    scanShelf.value = scope.shelf
  }
  try {
    const [zones, slots] = await Promise.all([warehouseApi.zones(warehouse), warehouseApi.slots(warehouse)])
    if (!current) return
    scanZones.value = zones.data || []
    scanSlots.value = slots.data || []
    // Older saved selections only carried the full slot code.
    if (!scanRow.value && scanShelf.value) {
      scanRow.value = scanSlots.value.find(slot =>
        slot.zoneCode === scanZone.value && slot.fullSlotCode === scanShelf.value)?.rowNo || ''
    }
  } catch {
    // The server still validates a saved allocation scope.
  }
}, { immediate: true })

const inboundForm = ref({
  warehouseCode: 'WH-A1',
  zoneCode: '',
  shelfNo: '',
  userId: null as number | null,
  goodsType: '',
  weight: null as number | null,
  length: null as number | null,
  width: null as number | null,
  height: null as number | null,
  inboundRemark: '',
  preReportRemark: '',
  isPrint: true,
})

// 图片预览

// ===== 库位选择 =====
interface SlotItem {
  id: number; warehouseCode: string; warehouseName: string; rowNo: string
  layerNo: number; slotNo: number; fullSlotCode: string; status: number
  occupied?: boolean; customerName?: string; zoneCode?: string
}

const slotPanelOpen = ref(false)
const slotLoadingInbound = ref(false)
const freeSlotsForInbound = ref<SlotItem[]>([])
const allSlotsForInbound = ref<SlotItem[]>([])
const slotError = ref('')
let slotRequest = 0

const availableWarehouses = computed(() => {
  const map = new Map<string, string>()
  allSlotsForInbound.value.forEach(s => {
    if (s.warehouseCode) map.set(s.warehouseCode, s.warehouseName || s.warehouseCode)
  })
  if (map.size === 0) map.set('WH-A1', '沐杰集运仓库')
  return Array.from(map.entries()).map(([code, name]) => ({ code, name }))
})

const groupedSlotsForInbound = computed(() => {
  const src = freeSlotsForInbound.value
  const filtered = inboundForm.value.warehouseCode
    ? src.filter(s => s.warehouseCode === inboundForm.value.warehouseCode)
    : src
  const result: Record<string, SlotItem[]> = {}
  for (const slot of filtered) {
    const row = slot.rowNo || '未分区'
    if (!result[row]) result[row] = []
    result[row].push(slot)
  }
  for (const arr of Object.values(result)) {
    arr.sort((a, b) => (a.layerNo - b.layerNo) * 100 + (a.slotNo - b.slotNo))
  }
  return result
})

async function loadFreeSlots() {
  const request = ++slotRequest
  slotLoadingInbound.value = true
  slotError.value = ''
  freeSlotsForInbound.value = []
  try {
    const [freeRes, allRes] = await Promise.all([
      adminOpsApi.freeSlots(inboundForm.value.warehouseCode || undefined),
      adminOpsApi.warehouseSlots(),
    ])
    if (request !== slotRequest) return
    freeSlotsForInbound.value = freeRes.data || []
    allSlotsForInbound.value = allRes.data || []
    const target = inboundTarget.value
    if (!inboundForm.value.shelfNo && target?.preferredSlotCode
        && freeSlotsForInbound.value.some(slot => slot.fullSlotCode === target.preferredSlotCode)) {
      inboundForm.value.shelfNo = target.preferredSlotCode
    }
  } catch {
    if (request === slotRequest) slotError.value = '暂时无法读取空闲库位，请刷新后重试。'
  } finally {
    if (request === slotRequest) slotLoadingInbound.value = false
  }
}

function changeInboundWarehouse() {
  inboundForm.value.shelfNo = ''
  slotPanelOpen.value = true
  void loadFreeSlots()
}

function toggleSlotPanel() {
  slotPanelOpen.value = !slotPanelOpen.value
  if (slotPanelOpen.value && !slotLoadingInbound.value && (slotError.value || !allSlotsForInbound.value.length)) void loadFreeSlots()
}

function selectSlot(slot: SlotItem) {
  inboundForm.value.shelfNo = slot.fullSlotCode
  inboundForm.value.warehouseCode = slot.warehouseCode
}

const inboundPhoto = ref('')
const inboundPhotoBusy = ref(false)


const allSelected = computed(() =>
  list.value.length > 0 && list.value.every(i => selectedIds.value.includes(i.id))
)

function toggleAll(e: Event) {
  const checked = (e.target as HTMLInputElement).checked
  selectedIds.value = checked ? list.value.map(i => i.id) : []
}

let listRequest = 0
async function loadList() {
  const requestId = ++listRequest
  loading.value = true
  listError.value = false
  selectedIds.value = []
  const filters = appliedQuery.value
  try {
    const res = await adminOpsApi.packageList({
      current: page.value,
      size: pageSize.value,
      status: 10,
      trackingNo: filters.trackingNo || undefined,
      customerId: filters.customerId,
      customerKeyword: filters.customerId ? undefined : filters.customerKeyword || undefined,
      dateFrom: filters.dateFrom || undefined,
      dateTo: filters.dateTo || undefined,
    })
    if (requestId !== listRequest) return
    list.value = res.data?.records || []
    total.value = res.data?.total || 0
    const lastPage = Math.max(1, Math.ceil(total.value / pageSize.value))
    if (page.value > lastPage) await changePage(lastPage)
  } catch {
    if (requestId !== listRequest) return
    listError.value = true
    list.value = []
    total.value = 0
  } finally {
    if (requestId === listRequest) loading.value = false
  }
}

function changePage(p: number) {
  tableScroll.value?.scrollTo({ top: 0 })
  page.value = p
  return loadList()
}

function applyFilters() {
  if (batchBusy.value) return
  if (query.value.dateFrom && query.value.dateTo && query.value.dateFrom > query.value.dateTo) {
    ElMessage.warning('结束日期不能早于开始日期')
    return
  }
  appliedQuery.value = { ...query.value }
  void changePage(1)
}

function resetQuery() {
  query.value = emptyQuery()
  applyFilters()
}

// ---------- 新增包裹 ----------
function openCreateDialog() {
  createForm.value = { selectedUser: null, trackingNo: '', goodsName: '', carrier: '', remark: '' }
  createUserKw.value = ''; createUserDropdown.value = false; createDialog.value = true
}

let createUserTimer: any
async function searchCreateUsers() {
  createUserDropdown.value = true
  clearTimeout(createUserTimer)
  if (!createUserKw.value) { createUserOpts.value = []; return }
  createUserTimer = setTimeout(async () => {
    try {
      const res = await userManageApi.searchCustomers(createUserKw.value, 8)
      createUserOpts.value = res.data || []
    } catch { createUserOpts.value = [] }
  }, 300)
}

function selectCreateUser(u: any) {
  createForm.value.selectedUser = u
  createUserKw.value = u.username
  createUserDropdown.value = false
}

async function handleCreate() {
  if (!createForm.value.selectedUser?.id) { ElMessage.warning('请选择用户'); return }
  creating.value = true
  try {
    await adminOpsApi.createPendingInbound({
      userId: createForm.value.selectedUser.id,
      trackingNo: createForm.value.trackingNo || undefined,
      goodsName: createForm.value.goodsName || undefined,
      carrier: createForm.value.carrier || undefined,
      remark: createForm.value.remark || undefined,
    })
    ElMessage.success('包裹已登记，可在待入库列表操作入库')
    createDialog.value = false
    await changePage(1)
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '创建失败')
  } finally { creating.value = false }
}

// ---------- 入库 ----------
async function canScanInbound(code: string) {
  // An exact match must also be the only known prefix match. This avoids saving a shorter
  // waybill while the operator is still typing a longer one.
  const response = await adminOpsApi.packageList({ current: 1, size: 2, searchType: 'tracking_prefix', keyword: code })
  return response.data?.total === 1
    && response.data.records[0]?.trackingNo.toUpperCase() === code.toUpperCase()
}

const allocationLabels: Record<string, string> = {
  NO_PREFERENCE: '未选库位，已自动分配',
  ROW_ASSIGNED: '已在所选货架分配库位',
  ZONE_ASSIGNED: '已在所选分区分配库位',
  MANUALLY_CHOSEN: '使用指定库位',
  PREFERENCE_USED: '使用客户选择的库位',
}

const allocationErrors: Record<string, string> = {
  ROW_FULL: '该货架位置已满，请重新选择。',
  ZONE_FULL: '该区域位置已满，请重新选择。',
  SLOT_REQUIRED: '该库位不可用，请重新选择。',
  CUSTOMER_SLOT_UNAVAILABLE: '客户指定的库位不可用，请核对库位或仓库后重试。',
  NO_FREE_SLOT: '当前仓库暂无空余库位，请检查库位后重试。',
}

function toInboundResult(trackingNo: string, data: {
  outcome: string
  allocationReason?: string
  parcel?: { userId: number; shelfNo?: string; statusLabel?: string }
}): InboundResult {
  const item = data.parcel
  if (data.outcome === 'RECORDED' || data.outcome === 'ALREADY_IN_STOCK') {
    return {
      trackingNo,
      title: data.outcome === 'RECORDED' ? '入库成功' : '已入库',
      slot: item?.shelfNo,
      message: [item?.userId === 0 ? '无人认领' : '', allocationLabels[data.allocationReason || '']]
        .filter(Boolean).join(' · '),
    }
  }
  if (allocationErrors[data.outcome]) {
    return { trackingNo, title: '未入库', message: allocationErrors[data.outcome] }
  }
  return { trackingNo, title: '当前不能入库', message: item?.statusLabel || '请核对包裹。' }
}

async function findInbound(trackingNo: string) {
  if (scanningInbound.value || restockPreview.value || inboundDialog.value || batchBusy.value || !stationWarehouse.value) return
  const scope = scanScope()
  if (!scope) {
    inboundScanner.value?.restore(trackingNo)
    return
  }
  scanResult.value = null
  scanningInbound.value = true
  try {
    const { data } = await adminOpsApi.scanInbound({ trackingNo, warehouseCode: stationWarehouse.value, ...scope })
    if (data.outcome === 'CONFIRM_RESTOCK') {
      restockError.value = ''
      restockPreview.value = { ...data.restock, trackingNo }
      return
    }
    scanResult.value = toInboundResult(trackingNo, data)
    if (allocationErrors[data.outcome]) {
      inboundScanner.value?.restore(trackingNo)
      allocationNotice.value = allocationErrors[data.outcome]!
    }
    if (data.outcome === 'RECORDED') void loadList()
  } catch {
    scanResult.value = { trackingNo, title: '入库未确认', message: '请重新扫码核对。' }
  } finally {
    scanningInbound.value = false
    await nextTick()
    focusInboundScanner()
  }
}

function focusInboundScanner() {
  if (!inboundDialog.value && !restockPreview.value && !allocationNotice.value) inboundScanner.value?.focus()
}

function focusAfterAllocationNotice() {
  if (!document.activeElement?.closest('.inbound-allocation')) focusInboundScanner()
}

async function confirmRestock() {
  const preview = restockPreview.value
  if (scanningInbound.value || !preview) return
  if (preview.warehouseCode !== stationWarehouse.value) {
    restockError.value = '请取消并切换到该包裹所在仓库，再扫码回库。'
    return
  }
  const scope = scanScope()
  if (!scope) {
    restockError.value = allocationNotice.value
    allocationNotice.value = ''
    return
  }
  scanningInbound.value = true
  restockError.value = ''
  try {
    const { data: slot } = await adminOpsApi.scanRestock(preview.taskId, {
      trackingNo: preview.trackingNo, warehouseCode: stationWarehouse.value, ...scope,
    })
    scanResult.value = { trackingNo: preview.trackingNo, title: '回库成功', slot,
      message: scope.shelfNo ? '使用指定库位' : scope.rowNo ? '已在所选货架分配库位' : scope.zoneCode ? '已在所选分区分配库位' : '已自动分配库位' }
    restockPreview.value = undefined
    void loadList()
  } catch (error) {
    restockError.value = error instanceof Error ? error.message : '回库未完成，请重试。'
    if (/请重新选择/.test(restockError.value)) {
      restockPreview.value = undefined
      inboundScanner.value?.restore(preview.trackingNo)
      allocationNotice.value = restockError.value
    }
  } finally {
    scanningInbound.value = false
  }
}

watch(stationWarehouse, async () => {
  scanResult.value = null
  await nextTick()
  inboundScanner.value?.focus()
})

watch([scanningInbound, batchBusy, restockOpen], ([scanning, batching, confirming]) => {
  station.locked = scanning || batching || confirming
}, { flush: 'sync' })

onUnmounted(() => { station.locked = false })

watch(inboundDialog, async (open) => {
  if (!open) {
    await nextTick()
    inboundScanner.value?.focus()
  }
})

function openInbound(item: any) {
  inboundTarget.value = item
  inboundForm.value = {
    warehouseCode: item.warehouseCode || 'WH-A1',
    zoneCode: '',
    shelfNo: item.shelfNo || '',
    userId: item.userId,
    goodsType: item.goodsType || '',
    weight: item.receivedWeight || null,
    length: null, width: null, height: null,
    inboundRemark: '',
    preReportRemark: item.remark || '',
    isPrint: true,
  } as any
  inboundPhoto.value = ''
  inboundPhotoBusy.value = false
  slotPanelOpen.value = false
  inboundDialog.value = true
  void loadFreeSlots()
}

async function handleInbound() {
  if (!inboundTarget.value || inbounding.value || inboundPhotoBusy.value) return
  if (!inboundForm.value.warehouseCode || !inboundForm.value.shelfNo) {
    ElMessage.warning('请选择仓库和库位')
    return
  }
  const weight = Number(inboundForm.value.weight)
  if (!(weight > 0) || weight > 99999.999 || !/^\d+(?:\.\d{1,3})?$/.test(String(weight))) {
    ElMessage.warning('请填写大于零的入库实重（kg，最多三位小数）')
    return
  }
  if (!inboundPhoto.value) {
    ElMessage.warning('请拍摄入库包裹和面单')
    return
  }
  if (!inboundForm.value.goodsType) { ElMessage.warning('请选择货物类别'); return }
  inbounding.value = true
  try {
    await adminOpsApi.inboundPackage(inboundTarget.value.id, {
      warehouseCode: inboundForm.value.warehouseCode,
      zoneCode: inboundForm.value.zoneCode,
      shelfNo: inboundForm.value.shelfNo,
      userId: inboundForm.value.userId || undefined,
      goodsType: inboundForm.value.goodsType,
      weight,
      length: inboundForm.value.length || undefined,
      width: inboundForm.value.width || undefined,
      height: inboundForm.value.height || undefined,
      inboundRemark: inboundForm.value.inboundRemark || undefined,
      preReportRemark: inboundForm.value.preReportRemark || undefined,
      isPrint: inboundForm.value.isPrint,
      photos: [inboundPhoto.value],
    })
    ElMessage.success('入库成功！')
    inboundDialog.value = false; await loadList()
  } catch (e: any) {
    // 请求层已显示入库失败的具体原因。
  } finally { inbounding.value = false }
}

// ---------- 出库 / 提交打包申请 ----------
const selectedPackages = computed(() => list.value.filter(item => selectedIds.value.includes(item.id)))

async function batchInbound() {
  if (batchBusy.value || scanningInbound.value || !stationWarehouse.value || !selectedPackages.value.length) return
  const scope = scanScope()
  if (!scope) return
  const items = [...selectedPackages.value]
  const warehouseCode = stationWarehouse.value
  const warehouseLabel = stationWarehouses.value.find(warehouse => warehouse.code === warehouseCode)?.name || warehouseCode
  batchBusy.value = true
  try {
    await ElMessageBox.confirm(`请确认已收到这 ${items.length} 件实物。系统将在「${warehouseLabel}${scope.shelfNo ? ` / ${scope.shelfNo}` : scope.rowNo ? ` / ${scope.rowNo}` : scope.zoneCode ? ` / ${scope.zoneCode} 区` : ''}」逐件分配库位，优先使用客户指定的库位。`, '批量入库', {
      type: 'warning', confirmButtonText: '确认入库', cancelButtonText: '取消', closeOnClickModal: false,
    })
    batchResults.value = []
    for (const item of items) {
      try {
        const { data } = await adminOpsApi.queueInbound(item.id, warehouseCode, scope)
        batchResults.value.push(toInboundResult(item.trackingNo, data))
      } catch {
        batchResults.value.push({ trackingNo: item.trackingNo, title: '入库未确认', message: '请核对当前状态。' })
      }
    }
    batchResultVisible.value = true
    await loadList()
  } catch {
    // Cancelled before processing.
  } finally {
    batchBusy.value = false
  }
}

async function batchDelete(row?: any) {
  if (batchBusy.value || (!row && !selectedPackages.value.length)) return
  const items = row ? [row] : [...selectedPackages.value]
  batchBusy.value = true
  try {
    const reason = await confirmDeletionWithReason(
      `选中的 ${items.length} 件包裹`,
      `快递单号：${items.map(item => item.trackingNo).join('、')}`,
    )
    await adminOpsApi.batchDeletePackages({ ids: items.map(item => item.id), reason, pendingOnly: true })
    if (row) queueDetail.value = null
    ElMessage.success('删除成功')
    await loadList()
  } catch {
    // Cancelled or reported by the request layer.
  } finally {
    batchBusy.value = false
  }
}

const singleEdit = ref<any>(null)
async function confirmDiscard() {
  return ElMessageBox.confirm('尚未保存本次填写的内容，确定放弃吗？','放弃修改', {
    confirmButtonText:'放弃',cancelButtonText:'继续填写'
  }).then(()=>true,()=>false)
}
async function closeCreate() {
  if (creating.value) return
  if ((createUserKw.value || Object.values(createForm.value).some(Boolean)) && !await confirmDiscard()) return
  createDialog.value = false
}
async function closeEdit() {
  if (batchBusy.value) return
  if (batchEdit.value.value !== (singleEdit.value?.[batchEdit.value.field] || '') && !await confirmDiscard()) return
  batchEditVisible.value = false
}
function fillEditValue() {
  if (singleEdit.value) batchEdit.value.value = singleEdit.value[batchEdit.value.field] || ''
}
function openBatchEdit(row?:any) {
  singleEdit.value = row || null
  batchEdit.value = { field: 'goodsName', value: '' }
  fillEditValue()
  batchEditVisible.value = true
}

async function saveBatchEdit() {
  const items = singleEdit.value ? [singleEdit.value] : selectedPackages.value
  if (batchBusy.value || !items.length || !batchEdit.value.value) return
  batchBusy.value = true
  try {
    await adminOpsApi.updatePendingPackages({ ids: items.map(item => item.id), ...batchEdit.value })
    if (singleEdit.value) queueDetail.value = null
    ElMessage.success('修改已保存')
    batchEditVisible.value = false
    await loadList()
  } catch {
    // The request layer reports the update error.
  } finally {
    batchBusy.value = false
  }
}

function exportList() {
  const rows = list.value.map((it) => ({
    单号: it.trackingNo || '',
    客户: it.customerName || '',
    状态: it.statusLabel || '',
    仓库: it.warehouseCode || '',
    货位: it.shelfNo || '',
    入库时间: it.inTime || '',
  }))
  const header = ['单号', '客户', '状态', '仓库', '货位', '入库时间']
  const csv = [header.join(','), ...rows.map((r) => header.map((h) => `"${String((r as any)[h] ?? '').replace(/"/g, '""')}"`).join(','))].join('\n')
  const blob = new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `packages-${Date.now()}.csv`
  a.click()
  URL.revokeObjectURL(url)
}

// ---------- 工具函数 ----------
function roleLabel(r: string) {
  return { ADMIN: '管理员', AGENT: '货代', USER: '普通用户' }[r] || r || '—'
}
function formatDate(d: string) {
  if (!d) return '—'
  return d.replace('T', ' ').slice(0, 16)
}

onMounted(() => {
  void nextTick(() => inboundScanner.value?.focus())
  if (typeof route.query.trackingNo === 'string') {
    query.value.trackingNo = route.query.trackingNo
    appliedQuery.value = { ...query.value }
  }
  loadList()
})
</script>

<style scoped>
.inbound-scan-strip {
  display: block;
  container-type: inline-size;
}
.inbound-scan-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(17rem, 27%);
  align-items: stretch;
  gap: .875rem;
}
.inbound-scan-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: .625rem;
  min-width: 0;
}
.inbound-scan-actions .scan-controls { flex: 1 1 16rem; min-width: 0; }
.inbound-scan-actions .scan-controls :deep(form > input) { width: 10rem; flex-basis: 8rem; }
.inbound-allocation {
  display: grid;
  grid-template-columns: 6rem 5.75rem 6.75rem;
  max-width: 100%;
  flex: none;
  align-items: center;
  gap: .5rem;
}
.inbound-allocation select,
.inbound-shelf { width: 100%; min-width: 0; }
.inbound-allocation select { height: 2.5rem; }
.inbound-shelf :deep(.el-autocomplete) { width: 100%; }
.inbound-shelf :deep(.el-input__wrapper) {
  height: 2.5rem;
  border-radius: .5rem;
  box-shadow: inset 0 0 0 1px #bcc8d5;
}
.inbound-shelf :deep(.el-input__wrapper.is-focus) {
  box-shadow: inset 0 0 0 1px #005bbf;
}
.inbound-shelf :deep(.el-input__inner) { padding: 0; border: 0; box-shadow: none; }
.inbound-scan-layout .scan-feedback {
  min-height: 5rem;
  min-width: 0;
  padding: .75rem 1rem;
}
.inbound-scan-layout .result-slot {
  flex: 0 0 auto;
  max-width: 52%;
}
.inbound-result-title { font-size: 1.25rem; line-height: 1.3; }
.inbound-result-code { font-size: 2rem; overflow-wrap: anywhere; }
@container (max-width: 51rem) {
  .inbound-scan-layout { grid-template-columns: minmax(0, 1fr); }
}
.inbound-customer { width: 9.5rem; }
.inbound-customer :deep(.el-input__wrapper) { border-radius: .45rem; box-shadow: inset 0 0 0 1px #bdc9d9; }
.inbound-customer :deep(.el-input__wrapper.is-focus) { box-shadow: inset 0 0 0 1px #005bbf; }
.inbound-customer :deep(.el-input__inner) { border: 0; box-shadow: none; padding: 0; font-size: .8125rem; }
.queue-table :is(th,td):first-child { text-align: center; }
.queue-detail-button { padding: .375rem .4rem; border-radius: .375rem; }
.queue-detail-button:hover { background: #eaf2ff; text-decoration: underline; }
</style>
