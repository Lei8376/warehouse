<template>
  <SettingsShell title="基础数据" :loading="loading" @refresh="loadList">
    <template #actions><button class="primary" @click="openCreate">新增{{label}}</button></template>
    <template #search><form class="cfg-filter" @submit.prevent="keyword=search.trim()">
      <input type="search" v-model="search" class="cfg-input w-72" placeholder="名称、英文名称或编码"/>
      <button class="primary">查询</button><button type="button" @click="keyword=search=''">重置</button>
    </form></template>
    <div class="cfg-split">
      <nav class="cfg-rail cfg-card"><button v-for="t in dictTypes" :key="t.code" :aria-pressed="currentType===t.code" @click="currentType=t.code;keyword=search='';loadList()">{{t.label}}</button></nav>
      <ConfigTable :rows="filtered" :loading="loading" :width="640">
        <template #head><th>{{label}}</th><th>编码</th><th>英文名称</th><th style="width:88px">排序</th><th style="width:130px">操作</th></template>
        <template #default="{row:r}"><td :title="r.dictName" class="font-semibold">{{r.dictName}}</td><td :title="r.dictCode">{{r.dictCode}}</td><td :title="r.dictNameEn">{{r.dictNameEn||'—'}}</td><td>{{r.sortOrder}}</td>
          <td><span v-if="r.isSystem" class="cfg-tag">系统预设</span><template v-else><button @click="openEdit(r)">修改</button><button class="danger" @click="deleteItem(r)">删除</button></template></td></template>
      </ConfigTable>
    </div>
    <el-drawer v-model="dialog" class="cfg-drawer" size="min(480px,96vw)" :title="(editing ? '修改' : '新增')+label" :close-on-click-modal="false">
      <div class="cfg-form">
        <label class="wide">{{ form.dictType === 'COUNTRY' ? '两位国家代码 *' : '编码 *' }}<input v-model.trim="form.dictCode" :disabled="!!editing" :maxlength="form.dictType === 'COUNTRY' ? 2 : 50"/></label>
        <label class="wide">名称 *<input v-model.trim="form.dictName" maxlength="100"/></label>
        <label class="wide">英文名称<input v-model.trim="form.dictNameEn" maxlength="100"/></label>
        <label>排序<input type="number" v-model.number="form.sortOrder"/></label>
      </div>
      <template #footer><el-button @click="dialog=false">取消</el-button><el-button type="primary" :loading="saving" @click="handleSave">保存</el-button></template>
    </el-drawer>
  </SettingsShell>
</template>

<script setup lang="ts">
import SettingsShell from '../settings/SettingsShell.vue'
import ConfigTable from '../settings/ConfigTable.vue'
import { ref, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { dictApi, type DictItem } from '@/api/dict'

const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const editing = ref<number>()
const currentType = ref('COUNTRY')
const list = ref<DictItem[]>([])
const emptyForm = () => ({ dictType: currentType.value, dictCode: '', dictName: '', dictNameEn: '', sortOrder: 0 })
const form = ref(emptyForm())
let requestVersion = 0

const dictTypes = [
  { code: 'COUNTRY', label: '国家 / 地区' },
  { code: 'CARRIER', label: '国内快递公司' },
  { code: 'ABNORMAL_TYPE', label: '问题件类型' },
  { code: 'GOODS_CATEGORY', label: '商品分类' },
  { code: 'CARGO_UNIT', label: '商品单位' },
  { code: 'TRANSPORT_TYPE', label: '运输类型' },
  { code: 'CURRENCY', label: '币种' },
]

const search=ref(''),keyword=ref('')
const label=computed(()=>dictTypes.find(t=>t.code===currentType.value)?.label)
const filtered=computed(()=>list.value.filter(r=>[r.dictCode,r.dictName,r.dictNameEn].join(' ').toLowerCase().includes(keyword.value.toLowerCase())))
async function loadList() {
  const version = ++requestVersion
  loading.value = true
  list.value = []
  try {
    const { data } = await dictApi.list({ dictType: currentType.value })
    if (version === requestVersion) list.value = data
  } catch {
    // The API client displays the error.
  } finally {
    if (version === requestVersion) loading.value = false
  }
}

function openCreate() {
  editing.value = undefined
  form.value = emptyForm()
  dialog.value = true
}

function openEdit(item: DictItem) {
  editing.value = item.id
  form.value = { ...item, dictNameEn: item.dictNameEn || '' }
  dialog.value = true
}

async function handleSave() {
  const payload = { ...form.value }
  if (payload.dictType === 'COUNTRY') {
    payload.dictCode = payload.dictCode.toUpperCase()
    if (!/^[A-Z]{2}$/.test(payload.dictCode)) {
      ElMessage.warning('请输入两个英文字母作为国家代码，例如 CN')
      return
    }
  }
  if (!payload.dictCode || !payload.dictName) {
    ElMessage.warning('请填写代码和名称')
    return
  }
  saving.value = true
  try {
    if (editing.value) await dictApi.update(editing.value, payload)
    else await dictApi.create(payload)
    currentType.value = payload.dictType
    ElMessage.success('保存成功')
    dialog.value = false
    await loadList()
  } catch {
    // The API client displays the error.
  } finally {
    saving.value = false
  }
}

async function deleteItem(item: DictItem) {
  try {
    const message = item.dictType === 'COUNTRY'
      ? `移除「${item.dictName}」后，新地址将无法选择该地区，已保存的地址仍可使用。`
      : `确认删除「${item.dictName}」？`
    await ElMessageBox.confirm(message, '确认删除', { type: 'warning' })
    await dictApi.delete(item.id)
    ElMessage.success('已删除')
    await loadList()
  } catch {
    // Cancellation is expected. Request errors are displayed by the API client.
  }
}

onMounted(loadList)
</script>
