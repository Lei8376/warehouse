<template>
  <div class="w-full space-y-4 p-4 md:p-6">
    <form class="space-y-4" @submit.prevent="submitApply">
      <header class="flex flex-wrap items-start justify-between gap-2">
        <div>
          <h2 class="text-2xl font-bold">申请集运</h2>
          <p class="text-sm text-outline">选择收件地址和运输方式，填写各包裹的商品申报。仓库打包称重后报价，确认到账后生成发货面单。</p>
        </div>
        <RouterLink to="/user/parcels?status=20" class="text-sm font-bold text-primary">返回调整包裹</RouterLink>
      </header>

      <section class="space-y-3 rounded-xl bg-surface-container-lowest p-4 shadow-card">
        <div class="flex flex-wrap items-center justify-between gap-2">
          <h3 class="font-bold">本次收件地址</h3>
          <div class="flex gap-2">
            <button type="button" class="btn-secondary px-3 py-2 text-sm" :disabled="loadingAddresses || submitting" @click="showAddresses = true">
              选择地址
            </button>
            <button type="button" class="btn-secondary px-3 py-2 text-sm" :disabled="submitting" @click="openNewAddress">
              新增地址
            </button>
          </div>
        </div>
        <template v-if="selectedAddress">
          <p>{{ selectedAddress.receiverName }} · {{ selectedAddress.receiverPhone }}</p>
          <p class="text-sm text-on-surface-variant">{{ formatAddress(selectedAddress) }}</p>
          <p class="text-sm text-on-surface-variant">这份地址会保存到本次订单，用于生成发货面单。</p>
        </template>
        <p v-else class="text-sm text-on-surface-variant">{{ loadingAddresses ? '正在读取地址…' : '请选择或新增收件地址。' }}</p>
      </section>

      <PackDeclarationForm ref="form" v-model:channel-id="channelId" :parcels="parcels"
        :country="selectedAddress?.receiverNation" :submitting="submitting" :load-options="orderApi.shippingOptions" />

      <button type="submit" class="btn-primary px-5 py-2.5" :disabled="!selectedAddress || !channelId || submitting || !parcels.length">
        {{ submitting ? '正在提交…' : '提交集运申请' }}
      </button>
    </form>

    <el-dialog v-model="showAddresses" title="选择本次收件地址" width="min(640px, 94vw)">
      <div class="max-h-80 space-y-2 overflow-auto">
        <button v-for="address in addresses" :key="address.id" type="button"
          class="w-full rounded-lg bg-surface-container p-3 text-left hover:bg-surface-container-high"
          @click="selectAddress(address)">
          <p class="font-semibold">{{ address.receiverName }} · {{ address.receiverPhone }}</p>
          <p class="text-sm text-on-surface-variant">{{ formatAddress(address) }}</p>
        </button>
        <p v-if="!addresses.length" class="py-5 text-center text-sm">地址簿为空</p>
      </div>
      <template #footer>
        <el-button type="primary" @click="openNewAddress">新增地址</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showNewAddress" title="新增收件地址" width="min(650px, 94vw)"
      :show-close="!savingAddress" :close-on-click-modal="false" :close-on-press-escape="!savingAddress">
      <form class="space-y-4" @submit.prevent="saveAddress">
        <div class="grid gap-3 sm:grid-cols-2">
          <label v-for="field in addressFields" :key="field.key" class="text-sm"
            :class="{ 'sm:col-span-2': field.key === 'receiverAddress' }">
            {{ field.label }}
            <CountrySelect v-if="field.key === 'receiverNation'" v-model="draft.receiverNation" class="mt-1" />
              <input v-else v-model.trim="draft[field.key]" class="input-field mt-1 w-full"
              :required="field.required" :maxlength="field.max" :placeholder="field.placeholder" :pattern="field.pattern" />
          </label>
        </div>
        <button type="submit" class="btn-primary px-4 py-2" :disabled="savingAddress">
          {{ savingAddress ? '正在保存…' : '保存并选用' }}
        </button>
      </form>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import CountrySelect from '@/components/CountrySelect.vue'
import { addressApi, normalizeAddress, recipientPhone, validateAddress } from '@/api/address'
import PackDeclarationForm from '@/components/PackDeclarationForm.vue'
import { orderApi } from '@/api/order'
import { useAuthStore } from '@/store/auth'
import { readPackDraft, writePackDraft, type DraftParcel } from './packDraft'

type Address = ReturnType<typeof normalizeAddress>

const router = useRouter()
const userId = useAuthStore().userInfo?.userId ?? 0
const parcels = ref<DraftParcel[]>([])
const addresses = ref<Address[]>([])
const selectedAddress = ref<Address>()
const loadingAddresses = ref(false)
const submitting = ref(false)
const savingAddress = ref(false)
const showAddresses = ref(false)
const showNewAddress = ref(false)
const channelId = ref<number>()
const form = ref<InstanceType<typeof PackDeclarationForm>>()

const emptyAddress = () => ({
  receiverName: '', receiverPhone: '', receiverNation: '', receiverProvince: '',
  receiverCity: '', receiverDistrict: '', receiverAddress: '', receiverPostCode: '',
})
const draft = ref(emptyAddress())
const addressFields: readonly { key: keyof ReturnType<typeof emptyAddress>; label: string; required: boolean; max: number; placeholder?: string; pattern?: string }[] = [
  { key: 'receiverName', label: '收件人姓名', required: true, max: 100 },
  { key: 'receiverPhone', label: '收件电话', required: true, max: 40 },
  { key: 'receiverNation', label: '国家 / 地区', required: true, max: 2 },
  { key: 'receiverProvince', label: '省 / 州（按目的地填写）', required: false, max: 100 },
  { key: 'receiverCity', label: '城市', required: true, max: 100 },
  { key: 'receiverDistrict', label: '区 / 县（选填）', required: false, max: 100 },
  { key: 'receiverPostCode', label: '邮编（按目的地填写）', required: false, max: 20 },
  { key: 'receiverAddress', label: '详细地址（街道、门牌等）', required: true, max: 200 },
]

function formatAddress(address: Address) {
  return [address.receiverNation, address.receiverProvince, address.receiverCity, address.receiverDistrict,
    address.receiverAddress, address.receiverPostCode].filter(Boolean).join(' · ')
}

function selectAddress(address: Address) {
  if (!address.id || !address.receiverName.trim() || !recipientPhone(address.receiverPhone)
    || !address.receiverAddress.trim() || !/^[A-Z]{2}$/i.test(address.receiverNation.trim())) {
    ElMessage.warning('此地址缺少收件人、电话、两位国家码或详细地址，请修正或新增地址')
    return
  }
  selectedAddress.value = address
  showAddresses.value = false
}

function openNewAddress() {
  draft.value = emptyAddress()
  showAddresses.value = false
  showNewAddress.value = true
}

async function saveAddress() {
  if (savingAddress.value) return
  const error = validateAddress(draft.value)
  if (error) {
    ElMessage.warning(error)
    return
  }
  savingAddress.value = true
  try {
    const payload = {
      ...draft.value,
      receiverPhone: recipientPhone(draft.value.receiverPhone),
      receiverNation: draft.value.receiverNation.toUpperCase(),
    }
    const response = await addressApi.create(payload)
    const address = normalizeAddress(response.data)
    addresses.value = [address, ...addresses.value]
    selectAddress(address)
    showNewAddress.value = false
  } finally {
    savingAddress.value = false
  }
}

async function submitApply() {
  if (!form.value || !selectedAddress.value || !channelId.value || !parcels.value.length || submitting.value) return
  submitting.value = true
  try {
    const { data } = await orderApi.create({
      parcelIds: parcels.value.map(parcel => parcel.id),
      addressId: selectedAddress.value.id,
      channelId: channelId.value,
      declaration: form.value.declaration(),
    })
    ElMessage.success('集运申请已提交')
    writePackDraft(userId, [])
    void router.push({ path: '/user/orders', query: { stage: 'warehouse', orderId: data.id } })
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  parcels.value = readPackDraft(userId)
  if (!parcels.value.length) {
    ElMessage.warning('请先在包裹列表选择包裹')
    router.replace('/user/parcels?status=20')
    return
  }
  loadingAddresses.value = true
  try {
    const response = await addressApi.list()
    addresses.value = response.data
    const defaultAddress = addresses.value.find(address => address.isDefault === 1)
    if (defaultAddress) selectAddress(defaultAddress)
  } finally {
    loadingAddresses.value = false
  }
})
</script>
