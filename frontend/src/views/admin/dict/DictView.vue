<template>
  <div class="p-10 max-w-6xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header flex items-start justify-between">
      <div>
        <h2 class="page-title">数据字典</h2>
        <p class="page-subtitle">管理系统全局配置与基础数据</p>
      </div>
      <button @click="openCreate" class="btn-primary flex items-center gap-2">
        <span class="material-symbols-outlined text-base">add</span>新增条目
      </button>
    </header>

    <!-- Type Tabs -->
    <div class="flex flex-wrap gap-2 mb-6">
      <button v-for="type in dictTypes" :key="type.code"
        @click="currentType = type.code; loadList()"
        :class="['px-4 py-2 rounded-xl text-sm font-bold transition-all',
          currentType === type.code ? 'bg-primary text-white shadow-primary-sm' : 'bg-surface-container text-on-surface-variant hover:bg-surface-container-high']">
        {{ type.label }}
      </button>
    </div>

    <!-- Table -->
    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-hidden">
      <table class="data-table">
        <thead>
          <tr><th>字典码</th><th>标签</th><th>排序</th><th>状态</th><th>操作</th></tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="5" class="text-center py-12 text-outline">
              <span class="material-symbols-outlined animate-spin text-3xl block mx-auto mb-2">progress_activity</span>
            </td>
          </tr>
          <tr v-else-if="list.length === 0">
            <td colspan="5" class="text-center py-12 text-outline">暂无数据</td>
          </tr>
          <tr v-for="item in list" :key="item.id">
            <td class="font-mono text-sm font-bold text-primary">{{ item.dictCode }}</td>
            <td class="font-bold text-on-surface">{{ item.dictLabel }}</td>
            <td class="text-sm text-on-surface-variant">{{ item.sortOrder }}</td>
            <td>
              <span :class="['badge', item.enabled ? 'badge-success' : 'badge-grey']">
                {{ item.enabled ? '启用' : '停用' }}
              </span>
            </td>
            <td>
              <div class="flex items-center gap-1">
                <button @click="openEdit(item)" class="p-1.5 rounded-lg text-outline hover:text-primary hover:bg-primary/8 transition-colors">
                  <span class="material-symbols-outlined text-sm">edit</span>
                </button>
                <button @click="deleteItem(item)" class="p-1.5 rounded-lg text-outline hover:text-error hover:bg-error-container/20 transition-colors">
                  <span class="material-symbols-outlined text-sm">delete</span>
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- Form Dialog -->
    <div v-if="dialog" class="fixed inset-0 bg-black/30 flex items-center justify-center z-50 p-4" @click.self="dialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-8 w-full max-w-md shadow-primary-md">
        <h3 class="font-bold text-on-surface text-xl mb-6">{{ editing ? '编辑' : '新增' }}字典条目</h3>
        <div class="space-y-4">
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">字典类型</label>
            <select v-model="form.dictType" class="input-field">
              <option v-for="t in dictTypes" :key="t.code" :value="t.code">{{ t.label }}</option>
            </select>
          </div>
          <div class="grid grid-cols-2 gap-4">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">字典码 *</label>
              <input v-model="form.dictCode" type="text" class="input-field" placeholder="如：AU" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">显示标签 *</label>
              <input v-model="form.dictLabel" type="text" class="input-field" placeholder="如：澳大利亚" />
            </div>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">排序号</label>
            <input v-model.number="form.sortOrder" type="number" class="input-field" placeholder="0" />
          </div>
          <label class="flex items-center gap-2 cursor-pointer">
            <input type="checkbox" v-model="form.enabled" class="rounded text-primary" />
            <span class="text-sm font-medium text-on-surface">启用</span>
          </label>
          <div class="flex gap-3 pt-2">
            <button @click="handleSave" :disabled="saving" class="btn-primary flex-1">
              {{ saving ? '保存中...' : '保存' }}
            </button>
            <button @click="dialog = false" class="btn-secondary px-6">取消</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/api/request'

const loading = ref(false), saving = ref(false)
const dialog = ref(false), editing = ref(false)
const currentType = ref('COUNTRY')
const list = ref<any[]>([])
const form = ref({ dictType: 'COUNTRY', dictCode: '', dictLabel: '', sortOrder: 0, enabled: true })

const dictTypes = [
  { code: 'COUNTRY', label: '目的国' },
  { code: 'CARRIER', label: '承运商' },
  { code: 'ABNORMAL_REASON', label: '异常原因' },
  { code: 'CURRENCY', label: '币种' },
]

async function loadList() {
  loading.value = true
  try {
    const res = await request.get('/admin/dict/list', { params: { type: currentType.value } })
    list.value = res.data || []
  } finally { loading.value = false }
}

function openCreate() {
  editing.value = false
  Object.assign(form.value, { dictType: currentType.value, dictCode: '', dictLabel: '', sortOrder: 0, enabled: true })
  dialog.value = true
}

function openEdit(item: any) {
  editing.value = true
  Object.assign(form.value, item)
  dialog.value = true
}

async function handleSave() {
  if (!form.value.dictCode || !form.value.dictLabel) { ElMessage.warning('请填写必要信息'); return }
  saving.value = true
  try {
    if (editing.value) await request.put(`/admin/dict/${(form.value as any).id}`, form.value)
    else await request.post('/admin/dict', form.value)
    ElMessage.success('保存成功')
    dialog.value = false
    await loadList()
  } catch (e: any) { ElMessage.error(e?.response?.data?.message || '失败') }
  finally { saving.value = false }
}

async function deleteItem(item: any) {
  try {
    await request.delete(`/admin/dict/${item.id}`)
    ElMessage.success('已删除')
    await loadList()
  } catch { ElMessage.error('删除失败') }
}

onMounted(loadList)
</script>
