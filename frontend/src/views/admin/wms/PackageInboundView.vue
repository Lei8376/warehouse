<template>
  <div class="w-full p-4 md:p-6 animate-[fadeIn_0.3s_ease]">
    <header class="page-header mb-4 flex flex-wrap md:flex-nowrap items-start justify-between gap-4">
      <div>
        <h2 class="page-title">包裹入库</h2>
        <p class="page-subtitle">管理待入库和已入库包裹，支持搜索筛选与批量操作</p>
      </div>
      <div class="w-full md:w-auto flex flex-wrap md:flex-nowrap gap-2 justify-end">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          @click="switchTab(tab.value)"
          :class="[
            'h-9 px-4 rounded-full text-sm font-bold transition-all',
            activeTab === tab.value
              ? 'bg-primary text-white'
              : 'bg-surface-container text-on-surface-variant hover:bg-surface-container-high'
          ]"
        >
          {{ tab.label }}
        </button>
      </div>
    </header>

    <!-- 搜索栏 -->
    <div class="bg-surface-container-lowest rounded-xl p-3 mb-3 shadow-card">
      <div class="flex flex-wrap items-center gap-2">
        <select v-model="query.searchType" class="input-field h-10 text-sm w-[120px]">
          <option value="">全部</option>
          <option value="customer">按客户</option>
          <option value="tracking">按包裹单号</option>
          <option value="goods">按货品</option>
        </select>
        <div class="relative">
          <span class="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-outline text-base">search</span>
          <input v-model="query.keyword" @input="debouncedLoad" type="text" placeholder="输入包裹单号/客户/货品"
            class="input-field pl-9 h-10 text-sm w-[260px]" />
        </div>
        <el-date-picker
          v-model="query.dateFrom"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="开始日期"
          class="!w-[180px]"
        />
        <el-date-picker
          v-model="query.dateTo"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="结束日期"
          class="!w-[180px]"
        />
        <button @click="loadList" class="btn-primary h-10 px-4 rounded-xl text-sm font-bold flex items-center gap-2">
          <span class="material-symbols-outlined text-base">search</span>搜索
        </button>
        <button @click="resetQuery" class="btn-secondary h-10 px-4 rounded-xl text-sm font-bold flex items-center gap-2">
          <span class="material-symbols-outlined text-base">restart_alt</span>重置
        </button>
        <button @click="exportList" class="btn-secondary h-10 px-4 rounded-xl text-sm font-bold flex items-center gap-2">
          <span class="material-symbols-outlined text-base">download</span>导出
        </button>
      </div>
    </div>
    <div class="bg-surface-container-lowest rounded-xl p-3 mb-3 shadow-card flex flex-wrap items-center gap-2">
      <div v-if="activeTab === 10" class="flex w-full md:w-[520px] flex-none items-center gap-2">
        <span class="material-symbols-outlined text-primary">barcode_scanner</span>
        <input
          ref="scanInputRef"
          v-model="scanTrackingNo"
          data-scan-input="true"
          @input="scheduleScanInbound"
          @keydown.enter.stop.prevent="handleScanEnter"
          type="text"
          placeholder="扫描/输入包裹单号，自动打开入库"
          class="input-field h-10 text-sm flex-1"
          autofocus
        />
        <button @click="handleScanButton" :disabled="scanLoading" class="btn-primary h-10 px-3 rounded-xl text-sm font-bold whitespace-nowrap">
          {{ scanLoading ? '查询中...' : '扫码入库' }}
        </button>
      </div>
      <button @click="openCreateDialog" class="btn-primary h-10 px-4 rounded-xl text-sm font-bold flex items-center gap-2">
        <span class="material-symbols-outlined text-base">add</span>新增包裹
      </button>
      <button v-if="activeTab === 10" class="btn-secondary h-10 px-4 rounded-xl text-sm font-bold flex items-center gap-2" @click="batchInbound">
        <span class="material-symbols-outlined text-base">warehouse</span>批量上架
      </button>
      <button v-if="activeTab !== -1" class="h-10 px-4 rounded-xl text-sm font-bold bg-error text-white flex items-center gap-1.5 hover:bg-error/90 transition-colors" @click="batchDelete">
        <span class="material-symbols-outlined text-base">delete</span>批量删除
      </button>
      <button class="btn-secondary h-10 px-4 rounded-xl text-sm font-bold flex items-center gap-2" @click="batchRemark">
        <span class="material-symbols-outlined text-base">edit_note</span>批量备注
      </button>
    </div>

    <!-- 统计栏 -->
    <div class="flex items-center justify-between mb-2">
      <p class="text-xs text-outline">
        已选 <span class="font-bold text-primary">{{ selectedIds.length }}</span> 件 ·
        共 <span class="font-bold text-on-surface">{{ total }}</span> 条 ·
        包裹总重量：<span class="font-bold text-primary">{{ totalWeight.toFixed(2) }} kg</span>
      </p>
    </div>

    <!-- 表格 -->
    <div class="bg-surface-container-lowest rounded-xl shadow-card overflow-x-auto">
      <table class="data-table w-full min-w-[1080px]">
        <thead>
          <tr>
            <th class="w-8"><input type="checkbox" @change="toggleAll" :checked="allSelected" class="rounded" /></th>
            <th>用户信息</th>
            <th>包裹单号</th>
            <th>仓库信息</th>
            <th>包裹信息</th>
            <th>时间</th>
            <th v-if="activeTab === -1">出库信息</th>
            <th>备注</th>
            <th>图片</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td :colspan="activeTab === -1 ? 10 : 9" class="text-center py-16">
              <span class="material-symbols-outlined animate-spin text-3xl block mx-auto mb-2 text-primary">progress_activity</span>
            </td>
          </tr>
          <tr v-else-if="list.length === 0">
            <td :colspan="activeTab === -1 ? 10 : 9" class="text-center py-16">
              <span class="material-symbols-outlined text-5xl block mx-auto mb-3 text-primary/20">inventory_2</span>
              <p class="text-outline text-sm">暂无包裹记录</p>
            </td>
          </tr>
          <tr v-for="item in list" :key="item.id">
            <td><input type="checkbox" v-model="selectedIds" :value="item.id" class="rounded" /></td>
            <!-- 用户信息 -->
            <td>
              <div class="space-y-0.5 min-w-32">
                <p class="text-[10px] text-outline">UID: <span class="font-bold text-on-surface">{{ item.userId }}</span></p>
                <p class="text-sm font-bold text-on-surface">{{ item.customerName || '—' }}</p>
                <span :class="['badge text-[10px]', roleClass(item.userRole)]">{{ roleLabel(item.userRole) }}</span>
              </div>
            </td>
            <!-- 包裹单号 -->
            <td>
              <div class="space-y-0.5 min-w-36">
                <p class="font-mono text-sm font-bold text-primary hover:underline cursor-pointer">{{ item.trackingNo }}</p>
                <p class="font-mono text-[10px] text-outline">系统: {{ item.systemNo || '—' }}</p>
                <span :class="['badge text-[10px]', statusClass(item.status)]">{{ item.statusLabel }}</span>
              </div>
            </td>
            <!-- 仓库信息 -->
            <td>
              <div class="space-y-0.5 min-w-28">
                <p class="text-xs text-on-surface-variant">仓库: <span class="font-bold">{{ item.warehouseCode || '—' }}</span></p>
                <p class="text-xs text-on-surface-variant">货位: <span class="font-bold text-primary">{{ item.shelfNo || '—' }}</span></p>
              </div>
            </td>
            <!-- 包裹信息 -->
            <td>
              <div class="space-y-0.5 min-w-40">
                <p class="text-xs text-on-surface-variant">货品: {{ item.chineseName || item.goodsName || '—' }}</p>
                <p class="text-xs text-on-surface-variant">
                  实重: <span class="font-bold">{{ item.receivedWeight ? item.receivedWeight + ' kg' : '—' }}</span>
                </p>
                <p class="text-xs text-on-surface-variant">
                  预报重: {{ item.forecastWeight ? item.forecastWeight + ' kg' : '—' }}
                </p>
              </div>
            </td>
            <!-- 时间 -->
            <td>
              <div class="space-y-0.5 min-w-32">
                <p class="text-[10px] text-outline">报备: {{ formatDate(item.reportedAt) }}</p>
                <p v-if="item.signTime" class="text-[10px] text-outline">签收: {{ formatDate(item.signTime) }}</p>
                <p v-if="activeTab === 20 && item.inTime" class="text-[10px] text-primary font-bold">入库: {{ formatDate(item.inTime) }}</p>
                <p v-if="activeTab === -1 && item.outboundTime" class="text-[10px] text-primary font-bold">出库: {{ formatDate(item.outboundTime) }}</p>
              </div>
            </td>
            <!-- 出库信息（仅已出库tab） -->
            <td v-if="activeTab === -1">
              <div class="space-y-1 min-w-40">
                <p class="text-xs font-bold" :class="item.outboundType === 'MANUAL' ? 'text-orange-500' : 'text-indigo-600'">
                  {{ item.outboundType === 'MANUAL' ? '人工出库' : item.outboundType === 'PICK' ? '拣货出库' : '—' }}
                </p>
                <p v-if="item.outboundTime" class="text-[10px] text-outline">{{ formatDate(item.outboundTime) }}</p>
              </div>
            </td>
            <!-- 备注 -->
            <td>
              <div class="space-y-0.5 min-w-28 max-w-40">
                <p v-if="item.remark" class="text-[10px] text-outline truncate" :title="item.remark">报备: {{ item.remark }}</p>
                <p v-if="item.internalRemark" class="text-[10px] text-on-surface-variant truncate" :title="item.internalRemark">入库: {{ item.internalRemark }}</p>
                <p v-if="!item.remark && !item.internalRemark" class="text-[10px] text-outline">—</p>
              </div>
            </td>
            <td>
              <button @click="openParcelFlowImages(item)" class="h-7 min-w-[72px] px-2 rounded-md bg-surface-container text-on-surface-variant text-xs hover:bg-surface-container-high transition-colors">
                查看图片
              </button>
            </td>
            <!-- 操作 -->
            <td>
              <div class="flex flex-wrap gap-1 min-w-[220px]">
                <!-- 待入库：入库按钮 -->
                <button v-if="activeTab === 10" @click="openInbound(item)"
                  class="h-7 min-w-[76px] px-2 rounded-md bg-primary text-white text-xs font-bold hover:bg-primary/90 transition-colors">
                  入库
                </button>
                <!-- 已入库：提交打包申请 + 人工出库 -->
                <template v-if="activeTab === 20">
                  <button @click="openOutbound(item, 'PICK')"
                    class="h-7 min-w-[86px] px-2 rounded-md bg-indigo-500 text-white text-xs font-bold hover:bg-indigo-600 transition-colors">
                    提交打包申请
                  </button>
                  <button @click="openOutbound(item, 'MANUAL')"
                    class="h-7 min-w-[76px] px-2 rounded-md bg-orange-500 text-white text-xs font-bold hover:bg-orange-600 transition-colors">
                    出库
                  </button>
                </template>
                <button v-if="activeTab === -1" @click="openDetail(item)"
                  class="h-7 min-w-[76px] px-2 rounded-md bg-error text-white text-xs font-bold hover:bg-error/90 transition-colors">
                  状态回退
                </button>
                <button @click="openDetail(item)"
                  class="h-7 min-w-[72px] px-2 rounded-md bg-surface-container text-on-surface-variant text-xs hover:bg-surface-container-high transition-colors">
                  修改
                </button>
                <button @click="openRowRemark(item)"
                  class="h-7 min-w-[72px] px-2 rounded-md bg-surface-container text-on-surface-variant text-xs hover:bg-surface-container-high transition-colors">
                  备注
                </button>
                <button v-if="activeTab === -1" @click="deleteSingle(item)"
                  class="h-7 min-w-[72px] px-2 rounded-md bg-error text-white text-xs font-bold hover:bg-error/90 transition-colors">
                  删除
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
      <!-- 分页 -->
      <div class="flex items-center justify-between px-5 py-3 border-t border-surface-container-low">
        <p class="text-xs text-outline">共 {{ total }} 条</p>
        <div class="flex items-center gap-1">
          <button @click="changePage(page - 1)" :disabled="page <= 1"
            class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30">
            <span class="material-symbols-outlined text-sm">chevron_left</span>
          </button>
          <span class="text-sm font-bold text-on-surface px-2">{{ page }}</span>
          <button @click="changePage(page + 1)" :disabled="page * pageSize >= total"
            class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30">
            <span class="material-symbols-outlined text-sm">chevron_right</span>
          </button>
        </div>
      </div>
    </div>

    <!-- 新增包裹弹框 -->
    <div v-if="createDialog" class="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4" @click.self="createDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-8 w-full max-w-lg shadow-primary-md">
        <h3 class="font-bold text-on-surface text-xl mb-6">新增待入库包裹</h3>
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
          <div class="flex gap-3 pt-2">
            <button @click="handleCreate" :disabled="creating" class="btn-primary flex-1">
              {{ creating ? '创建中...' : '创建包裹' }}
            </button>
            <button @click="createDialog = false" class="btn-secondary px-6">取消</button>
          </div>
        </div>
      </div>
    </div>

    <!-- 摄像头拍照弹窗（公用） -->
    <div v-if="cameraDialog" class="fixed inset-0 bg-black/70 flex items-center justify-center z-[60] p-4" @click.self="() => closeCamera()">
      <div class="bg-surface-container-lowest rounded-3xl overflow-hidden w-full max-w-sm shadow-primary-md">
        <div class="p-4 flex items-center justify-between border-b border-surface-container-low">
          <h4 class="font-bold text-on-surface">摄像头拍照</h4>
          <button @click="() => closeCamera()" class="p-1 rounded-lg text-outline hover:text-on-surface">
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>
        <div class="p-4 space-y-3">
          <div class="relative rounded-2xl overflow-hidden bg-black aspect-[4/3]">
            <video ref="videoRef" autoplay playsinline class="w-full h-full object-cover"></video>
            <canvas ref="canvasRef" class="hidden"></canvas>
            <div v-if="cameraLoading" class="absolute inset-0 flex items-center justify-center bg-black/60">
              <div class="text-white text-sm flex items-center gap-2">
                <span class="material-symbols-outlined animate-spin">progress_activity</span>摄像头启动中...
              </div>
            </div>
            <div v-if="cameraError" class="absolute inset-0 flex flex-col items-center justify-center bg-black/80 gap-2 p-4">
              <span class="material-symbols-outlined text-error text-4xl">no_photography</span>
              <p class="text-white text-sm text-center">{{ cameraError }}</p>
            </div>
          </div>
          <div class="flex gap-3">
            <button @click="handleCameraShoot" :disabled="cameraLoading || !!cameraError"
              class="flex-1 btn-primary flex items-center justify-center gap-2 py-3">
              <span class="material-symbols-outlined">photo_camera</span>
              拍照
            </button>
            <button @click="handleCameraDone" class="btn-secondary px-5">
              完成
            </button>
          </div>
          <p class="text-xs text-outline text-center">{{ cameraHintText }}</p>
        </div>
      </div>
    </div>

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
          <div class="rounded-2xl bg-surface-container p-4 space-y-2">
            <p class="text-xs font-bold text-outline uppercase tracking-wide">扫码入库信息</p>
            <div class="grid grid-cols-2 gap-2 text-sm">
              <div>
                <span class="text-outline text-xs">单号：</span>
                <span class="font-mono font-bold text-primary">{{ inboundTarget?.trackingNo || '—' }}</span>
              </div>
              <div>
                <span class="text-outline text-xs">客户：</span>
                <span class="font-bold">{{ inboundTarget?.customerName || inboundTarget?.userId || '—' }}</span>
              </div>
              <div>
                <span class="text-outline text-xs">仓库：</span>
                <span class="font-bold">{{ inboundForm.warehouseCode || '自动分配' }}</span>
              </div>
              <div>
                <span class="text-outline text-xs">自动货位：</span>
                <span class="font-bold text-primary">{{ inboundForm.shelfNo || '提交时自动分配' }}</span>
              </div>
              <div class="col-span-2">
                <span class="text-outline text-xs">货物类别：</span>
                <span>{{ inboundForm.goodsType || '用户未填写' }}</span>
              </div>
            </div>
          </div>
          <!-- 尺寸重量 -->
          <div class="rounded-2xl border border-primary/15 bg-primary/5 p-4 space-y-3">
            <div class="flex flex-wrap items-center justify-between gap-3">
              <div>
                <p class="text-sm font-bold text-on-surface">实时称重</p>
                <p class="text-xs text-outline">{{ scaleStatus }}</p>
              </div>
              <div class="flex items-center gap-2">
                <button type="button" @click="toggleScaleConnection"
                  class="h-9 px-3 rounded-xl text-xs font-bold bg-surface-container-lowest text-primary border border-primary/20 hover:bg-primary/10">
                  {{ scaleConnected ? '断开电子秤' : '连接电子秤' }}
                </button>
                <button type="button" @click="applyRealtimeWeight"
                  class="h-9 px-3 rounded-xl text-xs font-bold bg-primary text-white hover:bg-primary/90">
                  写入重量
                </button>
              </div>
            </div>
            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="text-xs text-outline">自动称重(kg)</label>
                <input v-model.number="inboundForm.autoWeight" type="number" min="0" step="0.01" class="input-field h-10 mt-1" placeholder="设备接入后自动写入" readonly />
              </div>
              <div>
                <label class="text-xs text-outline">实时重量(kg)</label>
                <input v-model.number="inboundForm.realtimeWeight" type="number" min="0" step="0.01" class="input-field h-10 mt-1" placeholder="预留" readonly />
              </div>
            </div>
          </div>
          <div class="grid grid-cols-2 gap-4">
            <div class="space-y-1.5">
              <label class="text-sm text-on-surface-variant">重量(kg)：</label>
              <input v-model.number="inboundForm.weight" type="number" min="0" step="0.01" class="input-field" placeholder="0.00" />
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
          <!-- 包裹照片 -->
          <div class="space-y-2">
            <label class="text-sm text-on-surface-variant">包裹照片（选填）：</label>
            <div class="flex gap-2">
              <button type="button" @click="triggerFileInput('inbound')"
                class="flex-1 flex items-center justify-center gap-2 px-3 py-2.5 rounded-xl border-2 border-dashed border-primary/40 text-primary text-sm font-bold hover:border-primary hover:bg-primary/5 transition-all">
                <span class="material-symbols-outlined text-base">upload_file</span>本地上传
              </button>
              <button type="button" @click="openCamera('inbound')"
                class="flex-1 flex items-center justify-center gap-2 px-3 py-2.5 rounded-xl border-2 border-dashed border-secondary/50 text-secondary text-sm font-bold hover:border-secondary hover:bg-secondary/5 transition-all">
                <span class="material-symbols-outlined text-base">photo_camera</span>摄像头拍照
              </button>
            </div>
            <input ref="fileInputRef" type="file" accept="image/*" multiple class="hidden" @change="onFileChange('inbound', $event)" />
            <div v-if="photoPreviewList.length > 0" class="grid grid-cols-3 gap-2">
              <div v-for="(p, i) in photoPreviewList" :key="i"
                class="relative group aspect-square rounded-xl overflow-hidden border border-surface-container-low bg-surface-container">
                <img :src="p.dataUrl" class="w-full h-full object-cover" />
                <button type="button" @click="removePhoto('inbound', i)"
                  class="absolute top-1 right-1 w-5 h-5 rounded-full bg-black/60 text-white flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity text-xs leading-none">×</button>
                <span class="absolute bottom-1 left-1 text-[9px] text-white bg-black/50 rounded px-1">{{ p.name }}</span>
              </div>
            </div>
            <p v-if="photoPreviewList.length === 0" class="text-xs text-outline text-center py-2">暂无照片，可选择上传</p>
          </div>
        </div>
        <div class="p-6 border-t border-surface-container-low flex gap-3">
          <button @click="() => handleInbound()" :disabled="inbounding"
            class="btn-primary flex-1 flex items-center justify-center gap-2">
            <span class="material-symbols-outlined text-base">warehouse</span>
            {{ inbounding ? '入库中...' : '确认入库' }}
          </button>
          <button @click="inboundDialog = false" class="btn-secondary px-6">取消</button>
        </div>
      </div>
    </div>

    <!-- 出库/拣货弹框 -->
    <div v-if="outboundDialog" class="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4" @click.self="outboundDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl w-full max-w-lg shadow-primary-md overflow-y-auto max-h-[90vh]">
        <div class="p-6 border-b border-surface-container-low flex items-center justify-between">
          <h3 class="font-bold text-on-surface text-lg">
            {{ outboundType === 'PICK' ? '提交打包申请' : '人工出库' }}
          </h3>
          <button @click="outboundDialog = false" class="p-1 rounded-lg text-outline hover:text-on-surface">
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>
        <div class="p-6 space-y-4">
          <!-- 包裹信息展示 -->
          <div class="bg-surface-container rounded-2xl p-4 space-y-2">
            <p class="text-xs font-bold text-outline uppercase tracking-wide mb-1">包裹信息</p>
            <div class="grid grid-cols-2 gap-2 text-sm">
              <div>
                <span class="text-outline text-xs">单号：</span>
                <span class="font-mono font-bold text-primary">{{ outboundTarget?.trackingNo }}</span>
              </div>
              <div>
                <span class="text-outline text-xs">客户：</span>
                <span class="font-bold">{{ outboundTarget?.customerName || '—' }}</span>
              </div>
              <div>
                <span class="text-outline text-xs">仓库：</span>
                <span>{{ outboundTarget?.warehouseCode || '—' }}</span>
              </div>
              <div>
                <span class="text-outline text-xs">货位：</span>
                <span class="font-bold text-indigo-600">{{ outboundTarget?.shelfNo || '—' }}</span>
              </div>
              <div>
                <span class="text-outline text-xs">货品：</span>
                <span>{{ outboundTarget?.chineseName || outboundTarget?.goodsName || '—' }}</span>
              </div>
              <div>
                <span class="text-outline text-xs">重量：</span>
                <span>{{ outboundTarget?.receivedWeight ? outboundTarget.receivedWeight + ' kg' : '—' }}</span>
              </div>
            </div>
          </div>
          <!-- 出库类型说明 -->
          <div :class="['rounded-xl px-4 py-2.5 text-sm font-bold flex items-center gap-2',
            outboundType === 'PICK' ? 'bg-indigo-50 text-indigo-700 border border-indigo-200' : 'bg-orange-50 text-orange-700 border border-orange-200']">
            <span class="material-symbols-outlined text-base">{{ outboundType === 'PICK' ? 'conveyor_belt' : 'output' }}</span>
            <span v-if="outboundType === 'PICK'">提交打包申请：包裹将进入<strong>待拣货</strong>流程</span>
            <span v-else>人工出库：包裹将标记为<strong>人工出库</strong>，不进入打包流程</span>
          </div>
          <!-- 备注 -->
          <div class="space-y-1.5">
            <label class="text-sm text-on-surface-variant">出库备注（选填）：</label>
            <textarea v-model="outboundForm.remark" rows="2" class="input-field resize-none" placeholder="可选填写出库说明"></textarea>
          </div>
          <!-- 出库照片 -->
          <div class="space-y-2">
            <label class="text-sm text-on-surface-variant">出库照片（选填）：</label>
            <div class="flex gap-2">
              <button type="button" @click="triggerFileInput('outbound')"
                class="flex-1 flex items-center justify-center gap-2 px-3 py-2.5 rounded-xl border-2 border-dashed border-primary/40 text-primary text-sm font-bold hover:border-primary hover:bg-primary/5 transition-all">
                <span class="material-symbols-outlined text-base">upload_file</span>本地上传
              </button>
              <button type="button" @click="openCamera('outbound')"
                class="flex-1 flex items-center justify-center gap-2 px-3 py-2.5 rounded-xl border-2 border-dashed border-secondary/50 text-secondary text-sm font-bold hover:border-secondary hover:bg-secondary/5 transition-all">
                <span class="material-symbols-outlined text-base">photo_camera</span>摄像头拍照
              </button>
            </div>
            <input ref="outboundFileInputRef" type="file" accept="image/*" multiple class="hidden" @change="onFileChange('outbound', $event)" />
            <div v-if="outboundPhotoList.length > 0" class="grid grid-cols-3 gap-2">
              <div v-for="(p, i) in outboundPhotoList" :key="i"
                class="relative group aspect-square rounded-xl overflow-hidden border border-surface-container-low bg-surface-container">
                <img :src="p.dataUrl" class="w-full h-full object-cover" />
                <button type="button" @click="removePhoto('outbound', i)"
                  class="absolute top-1 right-1 w-5 h-5 rounded-full bg-black/60 text-white flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity text-xs leading-none">×</button>
              </div>
            </div>
            <p v-if="outboundPhotoList.length === 0" class="text-xs text-outline text-center py-2">暂无照片，可选择上传</p>
          </div>
        </div>
        <div class="p-6 border-t border-surface-container-low flex gap-3">
          <button @click="handleOutbound" :disabled="outing"
            :class="['flex-1 flex items-center justify-center gap-2 py-2.5 rounded-xl font-bold text-white transition-colors',
              outboundType === 'PICK' ? 'bg-indigo-500 hover:bg-indigo-600' : 'bg-orange-500 hover:bg-orange-600',
              outing ? 'opacity-60 cursor-not-allowed' : '']">
            <span class="material-symbols-outlined text-base">{{ outboundType === 'PICK' ? 'conveyor_belt' : 'output' }}</span>
            {{ outing ? '处理中...' : (outboundType === 'PICK' ? '确认提交申请' : '确认出库') }}
          </button>
          <button @click="outboundDialog = false" class="btn-secondary px-6">取消</button>
        </div>
      </div>
    </div>

    <!-- 已出库修改弹框 -->
    <div v-if="modifyDialog" class="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4" @click.self="modifyDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl w-full max-w-xl shadow-primary-md overflow-y-auto max-h-[90vh]">
        <div class="p-6 border-b border-surface-container-low flex items-center justify-between">
          <h3 class="font-bold text-on-surface text-lg">已出库修改/状态回退</h3>
          <button @click="modifyDialog = false" class="p-1 rounded-lg text-outline hover:text-on-surface">
            <span class="material-symbols-outlined">close</span>
          </button>
        </div>
        <div class="p-6 space-y-4">
          <div class="grid grid-cols-2 gap-3">
            <div class="space-y-1.5">
              <label class="text-sm text-on-surface-variant">状态</label>
              <select v-model.number="modifyForm.status" class="input-field">
                <option v-for="s in modifyStatusOptions" :key="s.value" :value="s.value">{{ s.label }}</option>
              </select>
            </div>
            <div class="space-y-1.5">
              <label class="text-sm text-on-surface-variant">货位</label>
              <input v-model="modifyForm.shelfNo" class="input-field" placeholder="如 A1-1-1" />
            </div>
            <div class="space-y-1.5">
              <label class="text-sm text-on-surface-variant">出库类型</label>
              <select v-model="modifyForm.outboundType" class="input-field">
                <option value="">无</option>
                <option value="MANUAL">人工出库</option>
                <option value="PICK">拣货出库</option>
              </select>
            </div>
            <div class="space-y-1.5">
              <label class="text-sm text-on-surface-variant">出库备注</label>
              <input v-model="modifyForm.outboundRemark" class="input-field" placeholder="备注" />
            </div>
          </div>
          <div class="space-y-1.5">
            <label class="text-sm text-on-surface-variant">修改原因（必填）</label>
            <textarea v-model="modifyForm.reason" rows="2" class="input-field resize-none" placeholder="例如：误操作回退为已入库"></textarea>
          </div>
          <div class="space-y-2">
            <label class="text-sm text-on-surface-variant">出库图片</label>
            <div class="flex gap-2">
              <button type="button" @click="triggerFileInput('modify')"
                class="flex-1 flex items-center justify-center gap-2 px-3 py-2.5 rounded-xl border-2 border-dashed border-primary/40 text-primary text-sm font-bold hover:border-primary hover:bg-primary/5 transition-all">
                <span class="material-symbols-outlined text-base">upload_file</span>本地上传
              </button>
              <button type="button" @click="openCamera('modify')"
                class="flex-1 flex items-center justify-center gap-2 px-3 py-2.5 rounded-xl border-2 border-dashed border-secondary/50 text-secondary text-sm font-bold hover:border-secondary hover:bg-secondary/5 transition-all">
                <span class="material-symbols-outlined text-base">photo_camera</span>摄像头拍照
              </button>
            </div>
            <input ref="modifyFileInputRef" type="file" accept="image/*" multiple class="hidden" @change="onFileChange('modify', $event)" />
            <div v-if="modifyPhotoList.length > 0" class="grid grid-cols-3 gap-2">
              <div v-for="(p, i) in modifyPhotoList" :key="i"
                class="relative group aspect-square rounded-xl overflow-hidden border border-surface-container-low bg-surface-container">
                <img :src="p.dataUrl" class="w-full h-full object-cover" />
                <button type="button" @click="removePhoto('modify', i)"
                  class="absolute top-1 right-1 w-5 h-5 rounded-full bg-black/60 text-white flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity text-xs leading-none">×</button>
              </div>
            </div>
          </div>
        </div>
        <div class="p-6 border-t border-surface-container-low flex gap-3">
          <button @click="saveModify" class="btn-primary flex-1">保存修改</button>
          <button @click="modifyDialog = false" class="btn-secondary px-6">取消</button>
        </div>
      </div>
    </div>
    <FlowImagesDialog
      v-model:visible="flowImagesVisible"
      :groups="flowImageGroups"
      :biz-no="flowBizNo"
      biz-type="PARCEL"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'
import { userManageApi } from '@/api/userManage'
import FlowImagesDialog from '@/views/admin/ops/components/FlowImagesDialog.vue'

const router = useRouter()

const loading = ref(false), inbounding = ref(false), outing = ref(false)
const list = ref<any[]>([]), total = ref(0), page = ref(1), pageSize = ref(20)
const selectedIds = ref<number[]>([])
const activeTab = ref<number>(10)

const tabs = [
  { label: '待入库', value: 10 },
  { label: '已入库', value: 20 },
  { label: '已出库', value: -1 },
]

const query = ref({
  keyword: '',
  searchType: '',
  dateFrom: '',
  dateTo: '',
})
const scanTrackingNo = ref('')
const scanLoading = ref(false)
const scanInputRef = ref<HTMLInputElement | null>(null)
let scanTimer: ReturnType<typeof setTimeout> | null = null

// 新增包裹
const createDialog = ref(false), creating = ref(false)
const createUserKw = ref(''), createUserOpts = ref<any[]>([]), createUserDropdown = ref(false)
const createForm = ref({ selectedUser: null as any, trackingNo: '', goodsName: '', carrier: '', remark: '' })

// 入库
const inboundDialog = ref(false)
const inboundTarget = ref<any>(null)
const inboundForm = ref({
  warehouseCode: 'WH-A1',
  zoneCode: '',
  shelfNo: '',
  forceOccupy: false,
  userId: null as number | null,
  goodsType: '',
  weight: null as number | null,
  autoWeight: null as number | null,
  realtimeWeight: null as number | null,
  length: null as number | null,
  width: null as number | null,
  height: null as number | null,
  inboundRemark: '',
  preReportRemark: '',
  isPrint: true,
})
const scaleConnected = ref(false)
const scaleStatus = ref('电子秤接口已预留，当前未连接设备')

// 出库/拣货
const outboundDialog = ref(false)
const outboundTarget = ref<any>(null)
const outboundType = ref<'PICK' | 'MANUAL'>('PICK')
const outboundForm = ref({ remark: '' })
const outboundPhotoList = ref<PhotoItem[]>([])
const modifyDialog = ref(false)
const modifyTarget = ref<any>(null)
const modifyForm = ref({
  status: 20,
  shelfNo: '',
  outboundType: '',
  outboundRemark: '',
  reason: '',
})
const modifyPhotoList = ref<PhotoItem[]>([])
const modifyStatusOptions = [
  { label: '待入库', value: 10 },
  { label: '已入库', value: 20 },
  { label: '待拣货', value: 25 },
  { label: '待打包', value: 30 },
  { label: '已打包', value: 40 },
  { label: '已出库', value: 45 },
  { label: '已发货', value: 50 },
]

// 图片预览
const flowImagesVisible = ref(false)
const flowImageGroups = ref<any[]>([])
const flowBizNo = ref('')

// ===== 库位选择 =====
interface SlotItem {
  id: number; warehouseCode: string; warehouseName: string; rowNo: string
  layerNo: number; slotNo: number; fullSlotCode: string; status: number
  occupied?: boolean; customerName?: string
}

const freeSlotsForInbound = ref<SlotItem[]>([])

async function loadFreeSlots() {
  try {
    const freeRes = await adminOpsApi.freeSlots(inboundForm.value.warehouseCode || undefined)
    freeSlotsForInbound.value = freeRes.data || []
  } catch {
    freeSlotsForInbound.value = []
  }
}

function selectSlot(slot: SlotItem) {
  inboundForm.value.shelfNo = slot.fullSlotCode
  inboundForm.value.warehouseCode = slot.warehouseCode
}

function autoSelectFirstFreeSlot() {
  const preferred = freeSlotsForInbound.value.find(s => s.warehouseCode === inboundForm.value.warehouseCode)
    || freeSlotsForInbound.value[0]
  if (preferred) selectSlot(preferred)
}

// ---------- 照片上传（通用） ----------
interface PhotoItem { name: string; dataUrl: string; file?: File }
const photoPreviewList = ref<PhotoItem[]>([])
const fileInputRef = ref<HTMLInputElement | null>(null)
const outboundFileInputRef = ref<HTMLInputElement | null>(null)
const modifyFileInputRef = ref<HTMLInputElement | null>(null)

function triggerFileInput(target: 'inbound' | 'outbound' | 'modify') {
  if (target === 'inbound') fileInputRef.value?.click()
  else if (target === 'outbound') outboundFileInputRef.value?.click()
  else modifyFileInputRef.value?.click()
}

function onFileChange(target: 'inbound' | 'outbound' | 'modify', e: Event) {
  const files = (e.target as HTMLInputElement).files
  if (!files) return
  const list = target === 'inbound' ? photoPreviewList : target === 'outbound' ? outboundPhotoList : modifyPhotoList
  Array.from(files).forEach(file => {
    const reader = new FileReader()
    reader.onload = ev => {
      list.value.push({ name: file.name, dataUrl: ev.target?.result as string, file })
    }
    reader.readAsDataURL(file)
  })
  const ref = target === 'inbound' ? fileInputRef : target === 'outbound' ? outboundFileInputRef : modifyFileInputRef
  if (ref.value) ref.value.value = ''
}

function removePhoto(target: 'inbound' | 'outbound' | 'modify', i: number) {
  if (target === 'inbound') photoPreviewList.value.splice(i, 1)
  else if (target === 'outbound') outboundPhotoList.value.splice(i, 1)
  else modifyPhotoList.value.splice(i, 1)
}

// ---------- 摄像头 ----------
const cameraDialog = ref(false)
const cameraLoading = ref(false)
const cameraError = ref('')
const inboundPhotoReady = ref(false)
const videoRef = ref<HTMLVideoElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)
let mediaStream: MediaStream | null = null
let cameraTarget: 'inbound' | 'outbound' | 'modify' = 'inbound'

const cameraHintText = computed(() => {
  if (cameraTarget === 'inbound') {
    return inboundPhotoReady.value
      ? '照片已添加，再按一次回车完成入库并回到扫码框'
      : '点击"拍照"或按回车添加照片，拍照成功后回到入库弹窗'
  }
  return '点击"拍照"添加照片，可多次拍摄，完成后点"完成"'
})

async function openCamera(target: 'inbound' | 'outbound' | 'modify') {
  cameraTarget = target
  cameraDialog.value = true
  cameraLoading.value = true
  cameraError.value = ''
  if (target === 'inbound') inboundPhotoReady.value = false
  await new Promise(r => setTimeout(r, 50))
  try {
    mediaStream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' }, audio: false })
    if (videoRef.value) videoRef.value.srcObject = mediaStream
  } catch (err: any) {
    cameraError.value = err?.name === 'NotAllowedError'
      ? '摄像头权限被拒绝，请在浏览器设置中允许访问摄像头'
      : '无法访问摄像头：' + (err?.message || '未知错误')
  } finally { cameraLoading.value = false }
}

function capturePhoto() {
  if (!videoRef.value || !canvasRef.value || cameraLoading.value || cameraError.value) return false
  const video = videoRef.value, canvas = canvasRef.value
  canvas.width = video.videoWidth || 640
  canvas.height = video.videoHeight || 480
  const ctx = canvas.getContext('2d')
  if (!ctx) return false
  ctx.drawImage(video, 0, 0, canvas.width, canvas.height)
  const dataUrl = canvas.toDataURL('image/jpeg', 0.85)
  const list = cameraTarget === 'inbound'
    ? photoPreviewList
    : cameraTarget === 'outbound'
      ? outboundPhotoList
      : modifyPhotoList
  const idx = list.value.filter(p => p.name.startsWith('拍照_')).length + 1
  list.value.push({ name: `拍照_${idx}.jpg`, dataUrl })
  ElMessage.success('拍照成功')
  return true
}

function handleCameraShoot() {
  if (!capturePhoto()) return
  if (cameraTarget === 'inbound') {
    inboundPhotoReady.value = true
    closeCamera()
  }
}

function closeCamera() {
  mediaStream?.getTracks().forEach(t => t.stop())
  mediaStream = null
  cameraDialog.value = false
}

async function handleInboundEnter(e: KeyboardEvent) {
  if (!inboundDialog.value || e.key !== 'Enter') return
  const target = e.target as HTMLElement | null
  if (target?.tagName === 'TEXTAREA') return
  if ((e as KeyboardEvent).repeat) return
  e.preventDefault()
  e.stopPropagation()
  if (cameraDialog.value) {
    handleCameraShoot()
    return
  }
  if (inboundPhotoReady.value) {
    await finishInboundAfterPhoto()
    return
  }
  await openCamera('inbound')
}

async function handleCameraDone() {
  closeCamera()
}

async function finishInboundAfterPhoto() {
  closeCamera()
  await handleInbound({ silent: true, refocusScan: true })
}

function toggleScaleConnection() {
  scaleConnected.value = !scaleConnected.value
  scaleStatus.value = scaleConnected.value
    ? '已进入待接入状态：后续可对接串口、WebUSB 或本地称重服务'
    : '电子秤接口已预留，当前未连接设备'
}

function applyRealtimeWeight() {
  const weight = inboundForm.value.realtimeWeight || inboundForm.value.autoWeight
  if (!weight) {
    ElMessage.warning('暂无实时称重数据')
    return
  }
  inboundForm.value.weight = weight
  ElMessage.success('已写入重量')
}

async function openParcelFlowImages(item: any) {
  const res = await adminOpsApi.parcelFlowImages(item.id)
  flowImageGroups.value = res.data?.groups || []
  flowBizNo.value = item.trackingNo || String(item.id)
  flowImagesVisible.value = true
}

async function openRowRemark(item: any) {
  try {
    const { value } = await ElMessageBox.prompt('请输入备注内容', '备注', {
      inputPlaceholder: '例如：已电话确认包裹信息',
      inputValue: item.internalRemark || item.remark || '',
      confirmButtonText: '保存',
      cancelButtonText: '取消',
    })
    await adminOpsApi.writeOperationLog({
      operationType: 'PARCEL_REMARK',
      targetType: 'PARCEL',
      targetId: item.id,
      targetNo: item.trackingNo || String(item.id),
      description: value || '',
      extra: { parcelId: item.id, remark: value || '' },
    })
    ElMessage.success('备注已保存')
    await loadList()
  } catch {
    // cancelled
  }
}

async function deleteSingle(item: any) {
  try {
    const { value } = await ElMessageBox.prompt('请输入删除原因', '删除包裹', {
      inputPlaceholder: '例如：重复包裹，已人工核销',
      confirmButtonText: '下一步',
      cancelButtonText: '取消',
    })
    await ElMessageBox.confirm('确认删除该包裹吗？若存在流程关联会被后端拦截。', '请确认', { type: 'warning' })
    await adminOpsApi.batchDeletePackages({ ids: [item.id], reason: (value || '').trim() || '单条删除', force: false })
    ElMessage.success('删除成功')
    await loadList()
  } catch (e: any) {
    const msg = e?.response?.data?.message
    if (msg && msg !== 'cancel') {
      ElMessageBox.alert(String(msg), '删除失败', { type: 'error' })
    }
  }
}

function parseImages(json: string | null): string[] {
  if (!json) return []
  try { return JSON.parse(json) } catch { return [] }
}

// ---------- 列表数据 ----------
const totalWeight = computed(() =>
  list.value.reduce((sum, item) => sum + (item.receivedWeight || 0), 0)
)
const allSelected = computed(() =>
  list.value.length > 0 && list.value.every(i => selectedIds.value.includes(i.id))
)

function toggleAll(e: Event) {
  const checked = (e.target as HTMLInputElement).checked
  selectedIds.value = checked ? list.value.map(i => i.id) : []
}

async function loadList() {
  loading.value = true
  selectedIds.value = []
  try {
    const statusParam = activeTab.value === -1 ? 'outbound' : activeTab.value
    const res = await adminOpsApi.packageList({
      current: page.value,
      size: pageSize.value,
      status: statusParam,
      searchType: query.value.searchType || undefined,
      keyword: query.value.keyword || undefined,
      dateFrom: query.value.dateFrom || undefined,
      dateTo: query.value.dateTo || undefined,
    } as any)
    list.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch { list.value = []; total.value = 0 }
  finally { loading.value = false }
}

let timer: any
function debouncedLoad() { clearTimeout(timer); timer = setTimeout(loadList, 400) }
function changePage(p: number) { page.value = p; loadList() }
function switchTab(v: number) { activeTab.value = v; page.value = 1; loadList() }
function resetQuery() {
  query.value = { keyword: '', searchType: '', dateFrom: '', dateTo: '' }
  page.value = 1; loadList()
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
      const res = await userManageApi.listUsers({ keyword: createUserKw.value, size: 8 })
      createUserOpts.value = res.data?.records || []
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
    const res = await adminOpsApi.createPendingSign({
      userId: createForm.value.selectedUser.id,
      trackingNo: createForm.value.trackingNo || undefined,
      goodsName: createForm.value.goodsName || undefined,
      carrier: createForm.value.carrier || undefined,
      remark: createForm.value.remark || undefined,
    })
    const newId = res.data?.id
    if (newId) await adminOpsApi.confirmSign(newId)
    ElMessage.success('包裹已创建并签收，可在待入库列表操作入库')
    createDialog.value = false
    activeTab.value = 10; page.value = 1; await loadList()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '创建失败')
  } finally { creating.value = false }
}

// ---------- 入库 ----------
function scheduleScanInbound() {
  if (scanTimer) clearTimeout(scanTimer)
  const trackingNo = scanTrackingNo.value.trim()
  if (trackingNo.length < 4 || scanLoading.value) return
  scanTimer = setTimeout(() => {
    handleScanInbound({ silentEmpty: true })
  }, 250)
}

function handleScanEnter() {
  if (!scanTrackingNo.value.trim()) return
  handleScanInbound({ silentEmpty: true })
}

function handleScanButton() {
  handleScanInbound({ silentEmpty: false })
}

async function handleScanInbound(options: { silentEmpty?: boolean } = {}) {
  if (scanTimer) {
    clearTimeout(scanTimer)
    scanTimer = null
  }
  const trackingNo = scanTrackingNo.value.trim()
  if (!trackingNo) {
    if (options.silentEmpty || inboundDialog.value || cameraDialog.value) return
    ElMessage.warning('请先扫描或输入包裹单号')
    return
  }
  scanInputRef.value?.blur()
  scanLoading.value = true
  try {
    activeTab.value = 10
    const res = await adminOpsApi.packageList({
      current: 1,
      size: 10,
      status: 10,
      searchType: 'tracking',
      keyword: trackingNo,
    } as any)
    const records = res.data?.records || []
    const found = records.find((x: any) => String(x.trackingNo || '').toLowerCase() === trackingNo.toLowerCase())
      || records[0]
    if (!found) {
      ElMessage.error(`未找到待入库包裹：${trackingNo}`)
      return
    }
    await openInbound(found, { autoCamera: true })
    scanTrackingNo.value = ''
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '扫码查询失败')
  } finally {
    scanLoading.value = false
  }
}

async function openInbound(item: any, options: { autoCamera?: boolean } = {}) {
  inboundTarget.value = item
  inboundForm.value = {
    warehouseCode: item.warehouseCode || 'WH-A1',
    zoneCode: '',
    shelfNo: item.shelfNo || '',
    userId: item.userId,
    goodsType: item.goodsType || item.goodsName || item.chineseName || '',
    weight: item.receivedWeight || null,
    autoWeight: null,
    realtimeWeight: null,
    length: null, width: null, height: null,
    inboundRemark: '',
    preReportRemark: item.remark || '',
    isPrint: true,
    forceOccupy: false,
  } as any
  photoPreviewList.value = []
  inboundPhotoReady.value = false
  scaleConnected.value = false
  scaleStatus.value = '电子秤接口已预留，当前未连接设备'
  await loadFreeSlots()
  if (!inboundForm.value.shelfNo) autoSelectFirstFreeSlot()
  inboundDialog.value = true
  if (options.autoCamera) {
    await nextTick()
    await openCamera('inbound')
  }
}

function openDetail(item: any) {
  if (activeTab.value === -1) {
    modifyTarget.value = item
    modifyForm.value = {
      status: item.status || 45,
      shelfNo: item.shelfNo || '',
      outboundType: item.outboundType || '',
      outboundRemark: item.outboundRemark || '',
      reason: '',
    }
    modifyPhotoList.value = parseImages(item.outboundImages).map((x, i) => ({ name: `outbound_${i + 1}.jpg`, dataUrl: x }))
    modifyDialog.value = true
    return
  }
  openInbound(item)
}

async function handleInbound(options: { silent?: boolean; refocusScan?: boolean } = {}) {
  if (!inboundTarget.value) return
  inbounding.value = true
  try {
    await adminOpsApi.inboundPackage(inboundTarget.value.id, {
      warehouseCode: inboundForm.value.warehouseCode,
      zoneCode: inboundForm.value.zoneCode,
      shelfNo: inboundForm.value.shelfNo,
      userId: inboundForm.value.userId || undefined,
      goodsType: inboundForm.value.goodsType,
      weight: inboundForm.value.weight || undefined,
      length: inboundForm.value.length || undefined,
      width: inboundForm.value.width || undefined,
      height: inboundForm.value.height || undefined,
      inboundRemark: inboundForm.value.inboundRemark || undefined,
      preReportRemark: inboundForm.value.preReportRemark || undefined,
      isPrint: inboundForm.value.isPrint,
      forceOccupy: (inboundForm.value as any).forceOccupy || undefined,
      photos: photoPreviewList.value.length > 0
        ? photoPreviewList.value.map(p => p.dataUrl)
        : undefined,
    })
    if (!options.silent) ElMessage.success('入库成功！')
    inboundPhotoReady.value = false
    inboundDialog.value = false
    await loadList()
    if (options.refocusScan) {
      await nextTick()
      scanInputRef.value?.focus()
    }
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '入库失败')
  } finally { inbounding.value = false }
}

// ---------- 出库 / 提交打包申请 ----------
function openOutbound(item: any, type: 'PICK' | 'MANUAL') {
  outboundTarget.value = item
  outboundType.value = type
  outboundForm.value = { remark: '' }
  outboundPhotoList.value = []
  outboundDialog.value = true
}

async function handleOutbound() {
  if (!outboundTarget.value) return
  outing.value = true
  try {
    const payload = {
      outboundType: outboundType.value,
      remark: outboundForm.value.remark || undefined,
      images: outboundPhotoList.value.length > 0
        ? outboundPhotoList.value.map(p => p.dataUrl)
        : undefined,
    }
    if (outboundType.value === 'PICK') {
      await adminOpsApi.submitPickRequest({
        parcelIds: [outboundTarget.value.id],
        remark: outboundForm.value.remark || undefined,
        images: outboundPhotoList.value.length > 0
          ? outboundPhotoList.value.map(p => p.dataUrl)
          : undefined,
      })
      ElMessage.success('已提交打包申请，包裹进入待拣货')
      outboundDialog.value = false
      await loadList()
      await router.push({ path: '/admin/order-list', query: { status: 'PENDING_PICK' } })
      return
    } else {
      await adminOpsApi.manualOutbound(outboundTarget.value.id, payload)
      ElMessage.success('出库成功！包裹已标记为人工出库')
    }
    outboundDialog.value = false; await loadList()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  } finally { outing.value = false }
}

async function saveModify() {
  if (!modifyTarget.value?.id) return
  if (!modifyForm.value.reason) {
    ElMessage.warning('请填写修改原因')
    return
  }
  try {
    await adminOpsApi.modifyOutbound(modifyTarget.value.id, {
      status: modifyForm.value.status,
      shelfNo: modifyForm.value.shelfNo || undefined,
      outboundType: modifyForm.value.outboundType || undefined,
      outboundRemark: modifyForm.value.outboundRemark || undefined,
      outboundImages: modifyPhotoList.value.length ? modifyPhotoList.value.map(p => p.dataUrl) : undefined,
      reason: modifyForm.value.reason,
    })
    ElMessage.success('修改成功')
    modifyDialog.value = false
    await loadList()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '修改失败')
  }
}

// ---------- 批量操作 ----------
async function batchInbound() {
  if (!selectedIds.value.length) { ElMessage.warning('请先选择包裹'); return }
  if (activeTab.value !== 10) { ElMessage.warning('请在待入库列表操作'); return }
  try {
    await ElMessageBox.confirm(`批量入库选中的 ${selectedIds.value.length} 个包裹（使用默认参数）？`, '批量上架', { type: 'success' })
    ElMessage.info('批量入库需逐个确认参数，请逐条点击"入库"按钮操作')
  } catch {}
}

async function batchDelete() {
  if (!selectedIds.value.length) { ElMessage.warning('请先选择包裹'); return }
  try {
    if (activeTab.value === -1) {
      ElMessage.warning('已出库列表不支持批量删除，请使用单条状态回退')
      return
    }
    const { value } = await ElMessageBox.prompt(
      `请输入批量删除原因（共 ${selectedIds.value.length} 件）`,
      activeTab.value === 20 ? '批量删除（已入库将先进行后端校验）' : '批量删除',
      { inputPlaceholder: '例如：重复录入/测试数据清理' }
    )
    await ElMessageBox.confirm('确认执行批量删除？关联订单/流程中的包裹将被拦截。', '请确认', { type: 'warning' })
    await adminOpsApi.batchDeletePackages({ ids: selectedIds.value, reason: value || undefined, force: false })
    ElMessage.success('删除成功')
    selectedIds.value = []
    await loadList()
  } catch (e: any) {
    const msg = e?.response?.data?.message || e?.message || ''
    if (msg && msg !== 'cancel') {
      ElMessageBox.alert(String(msg), '删除失败', { type: 'error' })
    }
  }
}

async function batchRemark() {
  if (!selectedIds.value.length) { ElMessage.warning('请先选择包裹'); return }
  try {
    const { value } = await ElMessageBox.prompt('请输入批量备注内容', '批量备注', { inputPlaceholder: '例如：入库前复核' })
    await adminOpsApi.writeOperationLog({
      operationType: 'PACKAGE_BATCH_REMARK',
      targetType: 'BULK',
      description: value || '',
      extra: { parcelIds: selectedIds.value },
    })
    ElMessage.success('批量备注已记录')
  } catch {
    // cancelled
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
function roleClass(r: string) {
  return { ADMIN: 'badge-error', AGENT: 'badge-active', USER: 'badge-grey' }[r] || 'badge-grey'
}
function statusClass(s: number) {
  if (s === 5) return 'badge-pending'
  if (s === 10) return 'badge-active'
  if (s === 20) return 'badge-success'
  if (s >= 50) return 'badge-grey'
  return 'badge-pending'
}
function formatDate(d: string) {
  if (!d) return '—'
  return new Date(d).toLocaleString('zh-CN', { month: 'numeric', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}

onMounted(() => {
  loadList()
  window.addEventListener('keyup', handleInboundEnter)
})
onBeforeUnmount(() => {
  window.removeEventListener('keyup', handleInboundEnter)
  if (scanTimer) clearTimeout(scanTimer)
  closeCamera()
})
</script>
