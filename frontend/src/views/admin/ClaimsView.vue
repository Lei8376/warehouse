<template>
  <div class="p-8 max-w-7xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header">
      <h2 class="page-title">服务商索赔</h2>
      <button @click="showCreate=true" class="btn-primary flex items-center gap-2 ml-auto">
        <span class="material-symbols-outlined text-base">add</span>新增记录
      </button>
    </header>

    <!-- 搜索 -->
    <div class="bg-surface-container-lowest rounded-2xl p-4 mb-5 flex flex-wrap gap-3 shadow-card">
      <input v-model="query.keyword" type="text" placeholder="输入客户单号、服务商单号..." class="input-field h-9 text-sm flex-1 min-w-56" />
      <select v-model="query.provider" class="input-field h-9 text-sm">
        <option value="">请选择服务商</option>
        <option value="huomc">货满舱</option>
        <option value="chinapost">中国邮政</option>
      </select>
      <button @click="loadList" class="btn-primary h-9 px-5">搜索</button>
      <button @click="query.keyword=''; query.provider=''; loadList()" class="btn-secondary h-9 px-4">重置</button>
    </div>

    <!-- 状态 Tab（对齐维斯特诺截图） -->
    <div class="flex flex-wrap gap-2 mb-5">
      <button v-for="tab in statusTabs" :key="tab.value ?? 'all'"
        @click="query.status = tab.value; query.current=1; loadList()"
        :class="['px-4 py-2 rounded-xl text-sm font-bold transition-all',
          query.status === tab.value ? 'bg-primary text-white shadow-primary-sm' : 'bg-surface-container text-on-surface-variant hover:bg-surface-container-high']">
        {{ tab.label }}
      </button>
      <div class="ml-auto flex gap-2">
        <button class="btn-ghost h-9 px-3 flex items-center gap-1 text-sm">
          <span class="material-symbols-outlined text-sm">download</span>导出
        </button>
        <button class="btn-ghost h-9 px-3 flex items-center gap-1 text-sm">退件退款</button>
        <button class="btn-ghost h-9 px-3 flex items-center gap-1 text-sm">不退件退款</button>
        <button class="btn-ghost h-9 px-3 flex items-center gap-1 text-sm">只退件</button>
        <button class="btn-ghost h-9 px-3 flex items-center gap-1 text-sm">正常走货</button>
        <button class="btn-ghost h-9 px-3 text-error text-sm">关闭问题</button>
        <button class="btn-ghost h-9 px-3 flex items-center gap-1 text-sm">销毁弃件</button>
      </div>
    </div>

    <!-- 列表 -->
    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-x-auto">
      <table class="data-table min-w-[900px]">
        <thead>
          <tr>
            <th class="w-8"><input type="checkbox" class="rounded" /></th>
            <th>No.</th>
            <th>服务商</th>
            <th>单号</th>
            <th>问题类型</th>
            <th>处理结果</th>
            <th>最新回复</th>
            <th>操作人</th>
            <th>操作时间</th>
            <th>创建人</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="10" class="text-center py-16 text-outline">
              <span class="material-symbols-outlined animate-spin text-3xl block mx-auto mb-2">progress_activity</span>
            </td>
          </tr>
          <tr v-else-if="list.length === 0">
            <td colspan="10" class="text-center py-16">
              <span class="material-symbols-outlined text-5xl block mx-auto mb-3 text-primary/20">gavel</span>
              <p class="text-outline text-sm">暂无索赔记录</p>
            </td>
          </tr>
          <tr v-for="(item, idx) in list" :key="item.id" data-detail @click="inspectEntry($event,item)" :class="{'is-selected': entry === item}" >
            <td><input type="checkbox" class="rounded" /></td>
            <td class="text-sm font-bold text-on-surface">{{ (query.current-1)*query.size + idx + 1 }}</td>
            <td class="text-sm text-on-surface-variant">{{ item.provider }}</td>
            <td>
              <p class="font-mono text-sm font-bold text-primary cursor-pointer hover:underline">{{ item.orderNo }}</p>
            </td>
            <td>
              <span class="text-xs text-on-surface">{{ item.issueType }}</span>
            </td>
            <td class="text-xs text-on-surface-variant">{{ item.result || '—' }}</td>
            <td class="text-xs text-on-surface-variant max-w-32 truncate">{{ item.latestReply || '系统' }}</td>
            <td class="text-xs text-outline">{{ item.operator || 'MJ' }}</td>
            <td class="text-xs text-outline">{{ formatDate(item.updatedAt) }}</td>
            <td class="text-xs text-outline">{{ item.creator || 'MJ' }}</td>
          </tr>
        </tbody>
      </table>
      <div class="flex items-center justify-between px-5 py-4 border-t border-surface-container-low">
        <p class="text-xs text-outline">共 {{ total }} 条</p>
        <div class="flex items-center gap-1">
          <button @click="changePage(query.current-1)" :disabled="query.current<=1"
            class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30">
            <span class="material-symbols-outlined text-sm">chevron_left</span>
          </button>
          <span class="text-sm font-bold px-2">{{ query.current }}</span>
          <button @click="changePage(query.current+1)" :disabled="query.current*query.size>=total"
            class="w-8 h-8 rounded-lg flex items-center justify-center text-outline hover:bg-surface-container disabled:opacity-30">
            <span class="material-symbols-outlined text-sm">chevron_right</span>
          </button>
        </div>
      </div>
    </div>

    <!-- 新增弹窗 -->
    <div v-if="showCreate" class="fixed inset-0 bg-black/30 flex items-center justify-center z-50 p-4" @click.self="showCreate=false">
      <div class="bg-surface-container-lowest rounded-3xl p-8 w-full max-w-md shadow-primary-md">
        <h3 class="font-bold text-on-surface text-xl mb-5">新增索赔记录</h3>
        <div class="space-y-4">
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">关联运单号 *</label>
            <input v-model="createForm.orderNo" type="text" class="input-field" placeholder="请输入运单号" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">服务商</label>
            <select v-model="createForm.provider" class="input-field">
              <option value="货满舱">货满舱</option>
              <option value="中国邮政">中国邮政</option>
              <option value="其他">其他</option>
            </select>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">问题类型</label>
            <select v-model="createForm.issueType" class="input-field">
              <option value="运单异常需向服务商索赔">运单异常需向服务商索赔</option>
              <option value="破损">破损</option>
              <option value="丢失">丢失</option>
              <option value="延误">延误</option>
            </select>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">备注</label>
            <textarea v-model="createForm.remark" rows="3" class="input-field resize-none" placeholder="详细描述情况..."></textarea>
          </div>
          <div class="flex gap-3">
            <button @click="submitCreate" class="btn-primary flex-1">提交</button>
            <button @click="showCreate=false" class="btn-secondary px-6">取消</button>
          </div>
        </div>
      </div>
    </div>
  </div>
  <AdminRecordDrawer :model-value="!!entry" @update:model-value="entry=null" title="理赔详情"
    :fields="entryFields" :rows="list" :current="entry" @select="entry=$event" />
</template>

<script setup lang="ts">
import AdminRecordDrawer from '@/components/admin/AdminRecordDrawer.vue'
import { computed as deriveFields, ref as entryRef } from 'vue'
const entry = entryRef<any>(null)
function inspectEntry(event: MouseEvent, row: any) {
  if (!(event.target as Element).closest('button,input,select,textarea,a,label')) entry.value = row
}
const entryFields = deriveFields<[string, string | number | undefined][]>(() => {
  const row = entry.value
  if (!row) return []
  return [
    ['订单号', row.orderNo],
    ['服务商', row.provider],
    ['问题类型', row.issueType],
    ['处理结果', row.result],
    ['最新回复', row.latestReply],
    ['操作人', row.operator],
    ['更新时间', row.updatedAt?.replace('T',' ')],
  ]
})

import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const showCreate = ref(false)

const query = ref({ keyword: '', provider: '', status: undefined as string | undefined, current: 1, size: 10 })
const createForm = ref({ orderNo: '', provider: '货满舱', issueType: '运单异常需向服务商索赔', remark: '' })

const statusTabs = [
  { label: '未处理(57)', value: 'PENDING' },
  { label: '待服务商响应(1)', value: 'WAITING' },
  { label: '待服务商退款(0)', value: 'REFUND_PENDING' },
  { label: '已解决(3)', value: 'RESOLVED' },
]

async function loadList() {
  loading.value = true
  // 模拟数据（后端暂无索赔接口，展示 UI 框架）
  await new Promise(r => setTimeout(r, 300))
  list.value = [
    { id: 1, provider: '郑州', orderNo: 'MJ20251107109-1', issueType: '运单异常需向服务商索赔', result: '', latestReply: '', operator: '系统', creator: 'MJ', updatedAt: '2026-04-07' },
    { id: 2, provider: '郑州', orderNo: 'MJ20251112107', issueType: '运单异常需向服务商索赔', result: '', latestReply: '', operator: '系统', creator: 'MJ', updatedAt: '2026-04-07' },
  ]
  total.value = 57
  loading.value = false
}

function changePage(p: number) { query.value.current = p; loadList() }

function submitCreate() {
  if (!createForm.value.orderNo) { ElMessage.warning('请填写运单号'); return }
  ElMessage.success('索赔记录已创建')
  showCreate.value = false
  loadList()
}
function formatDate(d: string) {
  if (!d) return ''
  return new Date(d).toLocaleDateString('zh-CN')
}

onMounted(loadList)
</script>
