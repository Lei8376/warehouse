<!--
  ⚠️ 已废弃页面：当前路由不再使用该文件（/user/address 已统一指向 AddressBookView.vue）。
  为避免字段口径不一致导致误修复，请不要在此文件继续做业务改动；后续可统一清理删除。
-->
<template>
  <div class="p-10 max-w-4xl mx-auto animate-[fadeIn_0.3s_ease]">
    <header class="page-header flex items-start justify-between">
      <div>
        <h2 class="page-title">收货地址</h2>
        <p class="page-subtitle">管理您的常用收货地址</p>
      </div>
      <button @click="openCreate" class="btn-primary flex items-center gap-2">
        <span class="material-symbols-outlined text-base">add_location</span>新增地址
      </button>
    </header>

    <div v-if="loading" class="text-center py-16 text-outline">
      <span class="material-symbols-outlined animate-spin text-3xl block mb-3">progress_activity</span>
    </div>

    <div v-else-if="list.length === 0" class="text-center py-20">
      <div class="w-20 h-20 bg-primary/5 rounded-full flex items-center justify-center mx-auto mb-4">
        <span class="material-symbols-outlined text-4xl text-primary/40">location_on</span>
      </div>
      <p class="font-bold text-on-surface">还没有收货地址</p>
      <p class="text-sm text-outline mt-1 mb-6">添加地址后可在预报包裹时快速选用</p>
      <button @click="openCreate" class="btn-primary mx-auto">添加第一个地址</button>
    </div>

    <div v-else class="grid grid-cols-1 md:grid-cols-2 gap-4">
      <div v-for="addr in list" :key="addr.id"
        :class="['card hover:shadow-primary-sm transition-all relative',
          addr.isDefault ? 'border border-primary/20' : '']">
        <div v-if="addr.isDefault"
          class="absolute top-4 right-4 badge badge-active">默认</div>
        <div class="flex items-start gap-4">
          <div class="w-10 h-10 bg-primary/10 rounded-xl flex items-center justify-center mt-1">
            <span class="material-symbols-outlined text-primary text-xl">location_on</span>
          </div>
          <div class="flex-1 min-w-0 space-y-1.5">
            <p class="font-bold text-on-surface">{{ addr.receiverName || addr.name }}</p>
            <p class="text-sm text-on-surface-variant font-mono">{{ addr.receiverPhone || addr.mobile || addr.phone }}</p>
            <p class="text-sm text-on-surface-variant leading-relaxed">
              {{ addr.receiverNation || addr.nation }} · {{ addr.receiverAddress || addr.address }}, {{ addr.receiverCity || addr.city }} {{ addr.receiverPostCode || addr.postCode }}
            </p>
          </div>
        </div>
        <div class="flex items-center gap-2 mt-5 pt-5 border-t border-surface-container-high">
          <button v-if="!addr.isDefault" @click="setDefault(addr)"
            class="text-xs font-bold text-outline hover:text-primary hover:bg-primary/8 px-3 py-1.5 rounded-lg transition-colors">
            设为默认
          </button>
          <button @click="deleteAddr(addr)"
            class="text-xs font-bold text-outline hover:text-error hover:bg-error-container/20 px-3 py-1.5 rounded-lg transition-colors ml-auto">
            删除
          </button>
        </div>
      </div>
    </div>

    <!-- Create Dialog -->
    <div v-if="dialog" class="fixed inset-0 bg-black/30 flex items-center justify-center z-50 p-4" @click.self="dialog = false">
      <div class="bg-surface-container-lowest rounded-3xl p-8 w-full max-w-lg shadow-primary-md max-h-[90vh] overflow-y-auto">
        <h3 class="font-bold text-on-surface text-xl mb-6">添加收货地址</h3>
        <div class="space-y-4">
          <div class="grid grid-cols-2 gap-4">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">收件人姓名 *</label>
              <input v-model="form.receiverName" type="text" class="input-field" placeholder="英文全名" />
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">联系电话</label>
              <input v-model="form.receiverPhone" type="tel" class="input-field" />
            </div>
          </div>
          <div class="grid grid-cols-2 gap-4">
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">国家</label>
              <select v-model="form.receiverNation" class="input-field">
                <option value="AU">澳大利亚</option><option value="GB">英国</option>
                <option value="US">美国</option><option value="NZ">新西兰</option>
              </select>
            </div>
            <div class="space-y-1.5">
              <label class="text-xs font-bold text-on-surface-variant">邮政编码</label>
              <input v-model="form.receiverPostCode" type="text" class="input-field" />
            </div>
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">城市 / 州</label>
            <input v-model="form.receiverCity" type="text" class="input-field" placeholder="如：Sydney NSW" />
          </div>
          <div class="space-y-1.5">
            <label class="text-xs font-bold text-on-surface-variant">街道地址</label>
            <textarea v-model="form.receiverAddress" rows="2" class="input-field resize-none" placeholder="街道号、公寓号..."></textarea>
          </div>
          <label class="flex items-center gap-2 cursor-pointer">
            <input type="checkbox" v-model="form.isDefault" class="rounded text-primary" />
            <span class="text-sm font-medium text-on-surface">设为默认地址</span>
          </label>
          <div class="flex gap-3 pt-2">
            <button @click="handleCreate" :disabled="saving" class="btn-primary flex-1">
              {{ saving ? '保存中...' : '保存地址' }}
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
import { addressApi } from '@/api/address'

const loading = ref(false), saving = ref(false)
const list = ref<any[]>([])
const dialog = ref(false)
const form = ref({ receiverName: '', receiverPhone: '', receiverNation: 'AU', receiverProvince: '', receiverCity: '', receiverAddress: '', receiverPostCode: '', isDefault: false })

async function loadList() {
  loading.value = true
  try { const r = await addressApi.list(); list.value = r.data || [] } finally { loading.value = false }
}

function openCreate() {
  Object.assign(form.value, { receiverName: '', receiverPhone: '', receiverNation: 'AU', receiverProvince: '', receiverCity: '', receiverAddress: '', receiverPostCode: '', isDefault: false })
  dialog.value = true
}

async function handleCreate() {
  if (!form.value.receiverName || !form.value.receiverPhone || !form.value.receiverNation || !form.value.receiverCity || !form.value.receiverAddress) {
    ElMessage.warning('请完整填写地址信息')
    return
  }
  saving.value = true
  try {
    await addressApi.create({
      receiverName: form.value.receiverName,
      receiverPhone: form.value.receiverPhone,
      receiverNation: form.value.receiverNation,
      receiverProvince: form.value.receiverProvince || form.value.receiverCity,
      receiverCity: form.value.receiverCity,
      receiverAddress: form.value.receiverAddress,
      receiverPostCode: form.value.receiverPostCode,
      isDefault: form.value.isDefault ? 1 : 0,
    })
    ElMessage.success('地址已保存')
    dialog.value = false
    await loadList()
  }
  catch (e: any) { ElMessage.error(e?.response?.data?.message || '保存失败') }
  finally { saving.value = false }
}

async function setDefault(addr: any) {
  try { await addressApi.setDefault(addr.id); await loadList() } catch { ElMessage.error('操作失败') }
}

async function deleteAddr(addr: any) {
  try { await addressApi.delete(addr.id); await loadList() } catch { ElMessage.error('删除失败') }
}

onMounted(loadList)
</script>
