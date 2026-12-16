<template>
  <SettingsShell title="业务设置" v-model:tab="tab" :tabs="Object.keys(rules)" @refresh="load">
    <template #actions><span v-if="!auth.isAdmin" class="cfg-scope">仅管理员可修改</span></template>
    <section class="cfg-panel">
      <div v-if="tab==='入库设置'" class="cfg-row">
        <div><h3>包裹签收</h3><p class="cfg-note">关闭后，现有待签收包裹和新预报都会直接进入待入库。</p></div>
        <el-switch aria-label="包裹签收" :model-value="workflow.packageSignEnabled===true" :disabled="!auth.isAdmin||workflow.packageSignEnabled===null" :loading="saving" @change="change(Boolean($event),true)"/>
      </div>
      <div v-if="tab==='出库设置'" class="cfg-row">
        <div><h3>封箱照片必填</h3><p class="cfg-note">启用后，仓库须为每个成品箱上传照片才能完成打包。</p></div>
        <el-switch aria-label="封箱照片必填" :model-value="pack===true" :disabled="!auth.isAdmin||pack===undefined" :loading="saving" @change="change(Boolean($event),false)"/>
      </div>
      <div v-if="tab === '出库设置'" class="cfg-row">
        <div><h3>拍照快捷键</h3><p class="cfg-note">仅用于仓库拍照。摄像头就绪后，按下并松开已设置的按键即可拍摄。进入打包、确认复称仍使用 Enter。</p></div>
        <div class="flex flex-wrap items-center gap-2">
          <span class="cfg-tag" aria-label="当前拍照快捷键">{{ workflow.photoShortcut ? workflow.photoShortcutLabel : '读取设置中' }}</span>
          <el-button v-if="auth.isAdmin" :disabled="!workflow.photoShortcut" @click="openRecorder">录入快捷键</el-button>
        </div>
      </div>
      <div v-for="r in rules[tab]" :key="r[0]" class="cfg-row"><div><h3>{{r[0]}}</h3><p class="cfg-note">{{r[1]}}</p></div><span class="cfg-tag whitespace-nowrap">固定规则</span></div>
    </section>
    <el-dialog v-model="recording" title="录入拍照快捷键" width="min(420px, 92vw)"
      :close-on-click-modal="false" :close-on-press-escape="!shortcutSaving"
      :show-close="!shortcutSaving" @opened="shortcutInput?.focus()">
      <label class="block">
        在下方按下要录入的单键或组合键
        <input ref="shortcutInput" readonly class="cfg-input mt-2 w-full"
          aria-label="按键录入" :value="recordedKey ? formatPhotoShortcut(recordedKey) : ''"
          placeholder="例如空格或 Ctrl + 空格" @keydown="recordKeyDown" @keyup="recordKeyUp" @blur="pendingKey = undefined" />
      </label>
      <p class="cfg-note mt-2" aria-live="polite">{{ recordMessage }}</p>
      <template #footer>
        <el-button :disabled="shortcutSaving" @click="recording = false">取消</el-button>
        <el-button type="primary" :disabled="!recordedKey" :loading="shortcutSaving" @click="saveShortcut">保存快捷键</el-button>
      </template>
    </el-dialog>
  </SettingsShell>
</template>
<script setup lang="ts">
import {onMounted,ref} from 'vue'
import {ElMessage,ElMessageBox} from 'element-plus'
import SettingsShell from './SettingsShell.vue'
import {useWarehouseWorkflowStore} from '@/store/warehouseWorkflow'
import {useAuthStore} from '@/store/auth'
import request from '@/api/request'
import { formatPhotoShortcut, isPhotoShortcutModifier, photoShortcutBaseKey, readPhotoShortcut } from '@/utils/photoShortcut'
const tab=ref('入库设置'),workflow=useWarehouseWorkflowStore(),auth=useAuthStore(),saving=ref(false),pack=ref<boolean>()
const rules:Record<string,string[][]>={
  入库设置:[['库位分配','扫码入库时未指定库位，系统分配空闲库位。'],['问题件','未处理的问题件无法发起拣货。']],
  出库设置:[['拣货下架','确认拣货后释放原库位。'],['封箱测量','按箱记录实际重量和长、宽、高，完成打包后进入报价。']],
  付款设置:[['运费报价','报价后等待客户付款，确认到账后才能创建正式运单。'],['发货限制','未确认到账的订单禁止发货。']],
  退货设置:[['退货寄出','填写运费、确认收款后，登记退货快递单号并确认发货。'],['重新入库','已拣货包裹需扫码回库，重新分配库位。']]
}
const shortcutSaving = ref(false)
const recording = ref(false)
const shortcutInput = ref<HTMLInputElement>()
const recordedKey = ref<string>()
const recordMessage = ref('')
let pendingKey: { shortcut: string; base: string } | undefined

function openRecorder() {
  pendingKey = undefined
  recordedKey.value = undefined
  recordMessage.value = '支持常用单键和组合键。录入后点击保存。'
  recording.value = true
}

function recordKeyDown(event: KeyboardEvent) {
  if (event.key === 'Escape' || event.key === 'Tab') return
  event.preventDefault()
  event.stopPropagation()
  if (shortcutSaving.value || event.repeat) return
  const shortcut = readPhotoShortcut(event)
  pendingKey = shortcut ? { shortcut, base: photoShortcutBaseKey(event) } : undefined
  if (!shortcut && !isPhotoShortcutModifier(event)) recordMessage.value = '这个按键无法录入，请试试其他按键。'
}

function recordKeyUp(event: KeyboardEvent) {
  if (event.key === 'Escape' || event.key === 'Tab') return
  event.preventDefault()
  event.stopPropagation()
  if (pendingKey && photoShortcutBaseKey(event) === pendingKey.base) {
    recordedKey.value = pendingKey.shortcut
    pendingKey = undefined
    recordMessage.value = '已识别，可以保存或重新按键。'
  }
}

async function load() {
  await Promise.allSettled([
    workflow.loadPackageSign(),
    workflow.loadPhotoShortcut(),
    request.get('/admin/ops/config/photos').then(({ data }) => { pack.value = data.pack }),
  ])
}

async function saveShortcut() {
  if (!recordedKey.value || shortcutSaving.value) return
  shortcutSaving.value = true
  try {
    await workflow.setPhotoShortcut(recordedKey.value)
    recording.value = false
    ElMessage.success('拍照快捷键已保存')
  } catch {
    recordMessage.value = '保存失败，请重试。'
  } finally {
    shortcutSaving.value = false
  }
}
async function change(enabled:boolean,sign:boolean){
  if(saving.value)return
  saving.value=true
  try{
    if(!enabled && !await ElMessageBox.confirm(sign?'现有待签收包裹会转为待入库，重新开启仅影响新预报。':'关闭后可不拍照完成封箱。','确认关闭',{type:'warning'}).catch(()=>false))return
    if(sign)await workflow.setPackageSign(enabled)
    else pack.value=(await request.put('/admin/ops/config/photos',{pack:enabled})).data.pack
    ElMessage.success('设置已生效')
  }finally{saving.value=false}
}
onMounted(load)
</script>
