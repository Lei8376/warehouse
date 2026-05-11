<template>
  <div class="max-w-4xl mx-auto">
    <header class="flex items-center justify-between mb-8">
      <div>
        <h2 class="text-3xl font-bold tracking-tight text-on-surface mb-1">地址簿</h2>
        <p class="text-on-surface-variant">管理您常用的收件地址</p>
      </div>
      <button @click="openForm()" class="flex items-center gap-2 px-5 py-2.5 bg-primary text-white text-sm font-bold rounded-xl shadow-lg shadow-primary/20 hover:bg-primary-container active:scale-95 transition-all">
        <span class="material-symbols-outlined text-sm">add</span> 新增地址
      </button>
    </header>

    <div v-if="loading" class="grid grid-cols-2 gap-4">
      <div v-for="i in 4" :key="i" class="bg-surface-container-lowest rounded-xl p-5 animate-pulse h-32"></div>
    </div>

    <div v-else-if="list.length === 0" class="text-center py-20">
      <div class="w-20 h-20 bg-surface-container-high rounded-full flex items-center justify-center mx-auto mb-4">
        <span class="material-symbols-outlined text-3xl text-on-surface-variant">contacts</span>
      </div>
      <p class="text-on-surface-variant font-medium">还没有保存地址</p>
      <button @click="openForm()" class="mt-4 px-6 py-2.5 bg-primary text-white text-sm font-bold rounded-xl hover:bg-primary-container transition-all">
        添加第一个地址
      </button>
    </div>

    <div v-else class="grid grid-cols-2 gap-4">
      <div
        v-for="addr in list"
        :key="addr.id"
        class="bg-surface-container-lowest rounded-xl p-5 border border-transparent hover:border-outline-variant/30 transition-all"
      >
        <div class="flex items-start justify-between mb-3">
          <div class="flex items-center gap-2">
            <h4 class="font-bold text-on-surface">{{ addr.receiverName }}</h4>
            <span v-if="addr.isDefault" class="px-2 py-0.5 bg-primary/10 text-primary text-xs font-bold rounded-full">默认</span>
          </div>
          <div class="flex gap-2">
            <button @click="openForm(addr)" class="text-outline hover:text-primary transition-colors">
              <span class="material-symbols-outlined text-sm">edit</span>
            </button>
            <button @click="deleteAddr(addr.id)" class="text-outline hover:text-error transition-colors">
              <span class="material-symbols-outlined text-sm">delete</span>
            </button>
          </div>
        </div>
        <p class="text-sm text-on-surface-variant mb-1">{{ addr.receiverPhone }}</p>
        <p class="text-sm text-on-surface">
          {{ [addr.receiverNation, addr.receiverProvince, addr.receiverCity].filter(Boolean).join(', ') }}
        </p>
        <p class="text-sm text-on-surface-variant mt-1">{{ addr.receiverAddress }}</p>
        <div class="mt-3 flex gap-2">
          <button @click="setDefault(addr.id)" v-if="!addr.isDefault"
            class="text-xs font-semibold text-primary hover:underline">设为默认</button>
        </div>
      </div>
    </div>

    <!-- Address Form Modal -->
    <Transition name="fade">
      <div v-if="formVisible" class="fixed inset-0 z-50 flex items-center justify-center p-4">
        <div class="absolute inset-0 bg-black/20 backdrop-blur-sm" @click="formVisible = false"></div>
        <div class="relative bg-surface-container-lowest rounded-2xl p-8 w-full max-w-lg shadow-2xl max-h-[90vh] overflow-y-auto">
          <button @click="formVisible = false" class="absolute top-4 right-4 text-outline hover:text-on-surface">
            <span class="material-symbols-outlined">close</span>
          </button>
          <h3 class="text-xl font-bold text-on-surface mb-6">{{ form.id ? '编辑地址' : '新增地址' }}</h3>

          <div class="space-y-4">
            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs font-bold text-on-surface-variant mb-1.5">收件人姓名 *</label>
                <input v-model="form.receiverName" type="text" placeholder="收件人全名"
                  class="w-full px-3 py-2.5 bg-surface-container-low border-0 rounded-xl focus:ring-2 focus:ring-primary/20 outline-none text-on-surface text-sm" />
              </div>
              <div>
                <label class="block text-xs font-bold text-on-surface-variant mb-1.5">联系电话 *</label>
                <input v-model="form.receiverPhone" type="text" placeholder="当地电话"
                  class="w-full px-3 py-2.5 bg-surface-container-low border-0 rounded-xl focus:ring-2 focus:ring-primary/20 outline-none text-on-surface text-sm" />
              </div>
            </div>
            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block text-xs font-bold text-on-surface-variant mb-1.5">目的国代码 * (2位)</label>
                <input v-model="form.receiverNation" type="text" maxlength="2" placeholder="如 GB"
                  class="w-full px-3 py-2.5 bg-surface-container-low border-0 rounded-xl focus:ring-2 focus:ring-primary/20 outline-none text-on-surface text-sm uppercase" />
              </div>
              <div>
                <label class="block text-xs font-bold text-on-surface-variant mb-1.5">邮编</label>
                <input v-model="form.receiverPostCode" type="text" placeholder="邮政编码"
                  class="w-full px-3 py-2.5 bg-surface-container-low border-0 rounded-xl focus:ring-2 focus:ring-primary/20 outline-none text-on-surface text-sm" />
              </div>
            </div>
            <div>
              <label class="block text-xs font-bold text-on-surface-variant mb-1.5">省/州 *</label>
              <input v-model="form.receiverProvince" type="text" placeholder="省或州"
                class="w-full px-3 py-2.5 bg-surface-container-low border-0 rounded-xl focus:ring-2 focus:ring-primary/20 outline-none text-on-surface text-sm" />
            </div>
            <div>
              <label class="block text-xs font-bold text-on-surface-variant mb-1.5">城市 *</label>
              <input v-model="form.receiverCity" type="text" placeholder="城市"
                class="w-full px-3 py-2.5 bg-surface-container-low border-0 rounded-xl focus:ring-2 focus:ring-primary/20 outline-none text-on-surface text-sm" />
            </div>
            <div>
              <label class="block text-xs font-bold text-on-surface-variant mb-1.5">详细地址 *</label>
              <input v-model="form.receiverAddress" type="text" placeholder="街道门牌号"
                class="w-full px-3 py-2.5 bg-surface-container-low border-0 rounded-xl focus:ring-2 focus:ring-primary/20 outline-none text-on-surface text-sm" />
            </div>
            <label class="flex items-center gap-2 cursor-pointer">
              <div @click="form.isDefault = !form.isDefault"
                :class="['w-5 h-5 rounded border-2 flex items-center justify-center transition-all cursor-pointer',
                  form.isDefault ? 'bg-primary border-primary' : 'border-outline-variant']">
                <span v-if="form.isDefault" class="material-symbols-outlined text-white text-xs" style="font-variation-settings:'FILL' 1">check</span>
              </div>
              <span class="text-sm font-medium text-on-surface">设为默认地址</span>
            </label>
          </div>

          <div class="flex gap-3 mt-6">
            <button @click="formVisible = false" class="flex-1 py-3 bg-surface-container-low text-on-surface font-bold rounded-xl hover:bg-surface-container transition-all text-sm">取消</button>
            <button @click="saveAddr" :disabled="saving" class="flex-1 py-3 bg-primary text-white font-bold rounded-xl shadow-lg shadow-primary/20 hover:bg-primary-container transition-all disabled:opacity-60 text-sm">
              {{ saving ? '保存中...' : '保存地址' }}
            </button>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { addressApi } from '@/api/address'

const loading = ref(false)
const saving = ref(false)
const formVisible = ref(false)
const list = ref<any[]>([])

const defaultForm = () => ({ id: null, receiverName: '', receiverPhone: '', receiverNation: '', receiverProvince: '', receiverCity: '', receiverAddress: '', receiverPostCode: '', receiverPassport: '', isDefault: false })
const form = ref(defaultForm())

async function loadList() {
  loading.value = true
  try {
    const res: any = await addressApi.list()
    list.value = Array.isArray(res.data) ? res.data : []
  } finally {
    loading.value = false
  }
}

function openForm(addr?: any) {
  form.value = addr ? { ...addr } : defaultForm()
  formVisible.value = true
}

async function saveAddr() {
  if (
    !form.value.receiverName ||
    !form.value.receiverPhone ||
    !form.value.receiverNation ||
    !form.value.receiverProvince ||
    !form.value.receiverCity ||
    !form.value.receiverAddress
  ) {
    ElMessage.warning('请完整填写必填项（姓名、电话、国家、省/州、城市、详细地址）')
    return
  }
  saving.value = true
  try {
    const payload = {
      receiverName: form.value.receiverName,
      receiverPhone: form.value.receiverPhone,
      receiverNation: form.value.receiverNation,
      receiverProvince: form.value.receiverProvince,
      receiverCity: form.value.receiverCity,
      receiverAddress: form.value.receiverAddress,
      receiverPostCode: form.value.receiverPostCode,
      receiverPassport: form.value.receiverPassport || undefined,
      isDefault: form.value.isDefault ? 1 : 0,
    }
    if (form.value.id) {
      await addressApi.update(form.value.id, payload)
    } else {
      await addressApi.create(payload)
    }
    ElMessage.success('保存成功')
    formVisible.value = false
    loadList()
  } finally {
    saving.value = false
  }
}

async function deleteAddr(id: number) {
  await ElMessageBox.confirm('确认删除此地址？', '确认', { type: 'warning' })
  await addressApi.delete(id)
  ElMessage.success('已删除')
  loadList()
}

async function setDefault(id: number) {
  await addressApi.setDefault(id)
  ElMessage.success('已设为默认')
  loadList()
}

onMounted(loadList)
</script>
