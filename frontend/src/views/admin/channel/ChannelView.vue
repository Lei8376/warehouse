<template>
  <div class="p-10 max-w-7xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header flex items-start justify-between">
      <div>
        <h2 class="page-title">物流渠道</h2>
        <p class="page-subtitle">配置和管理所有可用物流渠道</p>
      </div>
      <button @click="openForm()" class="btn-primary flex items-center gap-2">
        <span class="material-symbols-outlined text-base">add</span>新增渠道
      </button>
    </header>

    <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <!-- Channel List -->
      <div class="lg:col-span-1">
        <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-hidden">
          <div class="px-5 py-4 border-b border-surface-container-high">
            <p class="text-xs font-bold text-outline uppercase tracking-wider">渠道列表</p>
          </div>
          <div v-if="loading" class="p-5 text-center text-outline">
            <span class="material-symbols-outlined animate-spin">progress_activity</span>
          </div>
          <div v-else class="divide-y divide-surface-container-low">
            <div v-for="ch in channels" :key="ch.id"
              @click="selectedChannel = ch"
              :class="['px-5 py-4 cursor-pointer hover:bg-surface-container-low transition-colors flex items-center justify-between',
                selectedChannel?.id === ch.id ? 'bg-primary/5 border-l-4 border-primary' : 'border-l-4 border-transparent']">
              <div>
                <p :class="['font-bold text-sm', selectedChannel?.id === ch.id ? 'text-primary' : 'text-on-surface']">
                  {{ ch.name }}
                </p>
                <p class="text-[10px] text-outline mt-0.5">{{ ch.countryCode || '全球' }}</p>
              </div>
              <span :class="['badge', ch.enabled ? 'badge-success' : 'badge-grey']">
                {{ ch.enabled ? '启用' : '停用' }}
              </span>
            </div>
            <div v-if="channels.length === 0" class="p-8 text-center text-outline text-sm">暂无渠道</div>
          </div>
        </div>
      </div>

      <!-- Channel Detail -->
      <div class="lg:col-span-2">
        <div v-if="!selectedChannel" class="card h-full flex flex-col items-center justify-center py-20 text-center">
          <span class="material-symbols-outlined text-5xl text-primary/20 mb-4">hub</span>
          <p class="font-bold text-on-surface">选择左侧渠道查看详情</p>
          <p class="text-sm text-outline mt-1">或点击右上角新增渠道</p>
        </div>
        <div v-else class="card space-y-6">
          <div class="flex items-start justify-between">
            <div>
              <h3 class="text-xl font-black text-on-surface">{{ selectedChannel.name }}</h3>
              <p class="text-sm text-on-surface-variant mt-1">ID: {{ selectedChannel.id }}</p>
            </div>
            <div class="flex gap-2">
              <button @click="openForm(selectedChannel)" class="btn-secondary px-4 py-2 flex items-center gap-1.5 text-sm">
                <span class="material-symbols-outlined text-sm">edit</span>编辑
              </button>
              <button @click="toggleEnabled(selectedChannel)"
                :class="['px-4 py-2 rounded-xl text-sm font-bold flex items-center gap-1.5 transition-all',
                  selectedChannel.enabled ? 'bg-error-container text-on-error-container hover:opacity-80' : 'btn-primary']">
                {{ selectedChannel.enabled ? '停用' : '启用' }}
              </button>
            </div>
          </div>

          <div class="grid grid-cols-2 gap-4">
            <div class="stat-card">
              <p class="text-[10px] text-outline uppercase tracking-wide mb-2">基础价格</p>
              <p class="text-2xl font-black text-primary">¥{{ selectedChannel.basePrice }}<span class="text-sm font-normal text-outline">/kg</span></p>
            </div>
            <div class="stat-card">
              <p class="text-[10px] text-outline uppercase tracking-wide mb-2">首重</p>
              <p class="text-2xl font-black text-on-surface">{{ selectedChannel.minWeight }}<span class="text-sm font-normal text-outline"> kg</span></p>
            </div>
            <div class="stat-card">
              <p class="text-[10px] text-outline uppercase tracking-wide mb-2">目的国</p>
              <p class="text-lg font-bold text-on-surface">{{ selectedChannel.countryCode || '全球' }}</p>
            </div>
            <div class="stat-card">
              <p class="text-[10px] text-outline uppercase tracking-wide mb-2">体积重系数</p>
              <p class="text-lg font-bold text-on-surface">{{ selectedChannel.volumeFactor || 6000 }}</p>
            </div>
          </div>

          <div v-if="selectedChannel.remark" class="p-4 bg-surface-container-low rounded-xl">
            <p class="text-sm text-on-surface-variant">{{ selectedChannel.remark }}</p>
          </div>
        </div>
      </div>
    </div>

    <!-- Form Dialog -->
    <div v-if="formDialog" class="fixed inset-0 bg-black/30 flex items-center justify-center z-50 p-4" @click.self="formDialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-8 w-full max-w-lg shadow-primary-md max-h-[90vh] overflow-y-auto">
        <h3 class="font-bold text-on-surface text-xl mb-6">{{ editingChannel ? '编辑渠道' : '新增渠道' }}</h3>
        <div class="space-y-4">
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">渠道名称 *</label>
            <input v-model="form.name" type="text" class="input-field" placeholder="如：货满舱 - 澳洲空运" />
          </div>
          <div class="grid grid-cols-2 gap-4">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">目的国代码</label>
              <input v-model="form.countryCode" type="text" class="input-field" placeholder="AU / GB / US" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">基础价 (¥/kg)</label>
              <input v-model.number="form.basePrice" type="number" step="0.01" class="input-field" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">最低计重 (kg)</label>
              <input v-model.number="form.minWeight" type="number" step="0.1" class="input-field" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">体积重系数</label>
              <input v-model.number="form.volumeFactor" type="number" class="input-field" placeholder="6000" />
            </div>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">备注</label>
            <textarea v-model="form.remark" rows="2" class="input-field resize-none"></textarea>
          </div>
          <div class="flex gap-3 pt-2">
            <button @click="handleSave" :disabled="saving" class="btn-primary flex-1">
              {{ saving ? '保存中...' : '保存渠道' }}
            </button>
            <button @click="formDialog = false" class="btn-secondary px-6">取消</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { channelApi } from '@/api/channel'

const loading = ref(false), saving = ref(false)
const channels = ref<any[]>([])
const selectedChannel = ref<any>(null)
const formDialog = ref(false)
const editingChannel = ref<any>(null)
const form = ref({ name: '', countryCode: '', basePrice: 0, minWeight: 0.5, volumeFactor: 6000, remark: '' })

async function loadList() {
  loading.value = true
  try { const r = await channelApi.list(); channels.value = r.data || [] } finally { loading.value = false }
}

function openForm(ch?: any) {
  editingChannel.value = ch || null
  if (ch) Object.assign(form.value, { name: ch.name, countryCode: ch.countryCode, basePrice: ch.basePrice, minWeight: ch.minWeight, volumeFactor: ch.volumeFactor || 6000, remark: ch.remark || '' })
  else Object.assign(form.value, { name: '', countryCode: '', basePrice: 0, minWeight: 0.5, volumeFactor: 6000, remark: '' })
  formDialog.value = true
}

async function handleSave() {
  if (!form.value.name) { ElMessage.warning('请填写渠道名称'); return }
  saving.value = true
  try {
    if (editingChannel.value) await channelApi.update(editingChannel.value.id, form.value)
    else await channelApi.create(form.value)
    ElMessage.success('保存成功')
    formDialog.value = false
    await loadList()
  } catch (e: any) { ElMessage.error(e?.response?.data?.message || '保存失败') }
  finally { saving.value = false }
}

async function toggleEnabled(ch: any) {
  try {
    await channelApi.toggle(ch.id, !ch.enabled)
    ch.enabled = !ch.enabled
    ElMessage.success(ch.enabled ? '已启用' : '已停用')
  } catch { ElMessage.error('操作失败') }
}

onMounted(loadList)
</script>
