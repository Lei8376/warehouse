<template>
  <el-dialog :model-value="true" :title="parcels.length > 1 ? '批量拣货申请' : '单件拣货申请'" width="min(58rem, 95vw)" top="5vh"
    :close-on-click-modal="false" :close-on-press-escape="!submitting" :show-close="!submitting"
    @update:model-value="onVisibilityChange">
    <form class="space-y-4" @submit.prevent="submit">
      <div class="max-h-[68vh] space-y-3 overflow-y-auto pr-2">
        <p>{{ first.customerName || '客户 ' + first.userId }} · {{ parcels.length > 1 ? parcels.length + ' 件小包裹合为 1 个大包裹' : '1 件小包裹' }}</p>
        <fieldset :disabled="submitting" class="space-y-3">
          <legend class="mb-2 font-semibold">收件地址</legend>
          <div class="flex flex-wrap gap-4">
            <label><input v-model="mode" type="radio" value="saved" /> 选择客户地址</label>
            <label><input v-model="mode" type="radio" value="new" /> 填写新地址</label>
          </div>
          <template v-if="mode === 'saved'">
            <p v-if="loading" role="status">正在加载客户地址…</p>
            <p v-else-if="loadError" role="alert">
              客户地址加载失败。<button class="text-primary" type="button" @click="loadAddresses">重新加载</button>
            </p>
            <p v-else-if="!addresses.length">客户地址簿为空，请填写新地址。</p>
            <label v-else class="block">
              客户地址
              <select v-model="addressId" class="input-field mt-1" required>
                <option :value="undefined">选择收件地址</option>
                <option v-for="address in addresses" :key="address.id" :value="Number(address.id)">
                  {{ address.receiverName }} · {{ address.receiverPhone }} · {{ formatAddress(address) }}
                </option>
              </select>
            </label>
            <p v-if="chosenAddress" class="break-words text-sm text-on-surface-variant">{{ formatAddress(chosenAddress) }}</p>
          </template>
          <template v-else>
            <p class="text-sm text-on-surface-variant">申请成功后，新地址会保存到该客户的地址簿。</p>
            <div class="grid gap-3 sm:grid-cols-2">
              <label v-for="field in fields" :key="field.key" :class="{ 'sm:col-span-2': field.key === 'receiverAddress' }">
                {{ field.label }}
                <CountrySelect v-if="field.key === 'receiverNation'" v-model="draft.receiverNation" class="mt-1" />
                <input v-else v-model.trim="draft[field.key]" class="input-field mt-1" :required="field.required"
                  :maxlength="field.max" :pattern="field.pattern" :placeholder="field.placeholder" />
              </label>
            </div>
          </template>
        </fieldset>
        <PackDeclarationForm ref="form" v-model:channel-id="channelId" :parcels="parcels"
          :country="mode === 'saved' ? chosenAddress?.receiverNation : draft.receiverNation"
          :submitting="submitting" :load-options="adminOpsApi.stockShippingOptions" />
      </div>
      <div class="flex justify-end gap-2 border-t border-outline-variant pt-3">
        <button type="button" class="btn-secondary" :disabled="submitting" @click="emit('close')">取消</button>
        <button type="submit" class="btn-primary disabled:opacity-50" :disabled="submitting || !channelId || (mode === 'saved' && !addressId)">
          {{ submitting ? '正在提交…' : '提交拣货申请' }}
        </button>
      </div>
    </form>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PackDeclarationForm from '@/components/PackDeclarationForm.vue'
import CountrySelect from '@/components/CountrySelect.vue'
import { adminOpsApi } from '@/api/adminOps'
import { normalizeAddress, recipientPhone, validateAddress } from '@/api/address'

const props = defineProps<{
  parcels: { id: number; userId?: number; trackingNo: string; customerName?: string }[]
}>()
const emit = defineEmits<{ close: []; submitted: [] }>()
const channelId = ref<number>()
const form = ref<InstanceType<typeof PackDeclarationForm>>()
const first = props.parcels[0]!
const mode = ref<'saved' | 'new'>('saved')
const addresses = ref<ReturnType<typeof normalizeAddress>[]>([])
const addressId = ref<number>()
const chosenAddress = computed(() => addresses.value.find(address => Number(address.id) === addressId.value))
const loading = ref(false)
const loadError = ref(false)
const submitting = ref(false)

const draft = reactive({
  receiverName: '', receiverPhone: '', receiverNation: '', receiverProvince: '',
  receiverCity: '', receiverDistrict: '', receiverAddress: '', receiverPostCode: '',
})
const fields: { key: keyof typeof draft; label: string; max: number; required?: boolean; pattern?: string; placeholder?: string }[] = [
  { key: 'receiverName', label: '收件人姓名', max: 100, required: true },
  { key: 'receiverPhone', label: '收件电话', max: 40, required: true },
  { key: 'receiverNation', label: '国家 / 地区', max: 2, required: true },
  { key: 'receiverProvince', label: '省 / 州', max: 100 },
  { key: 'receiverCity', label: '城市', max: 100, required: true },
  { key: 'receiverDistrict', label: '区 / 县', max: 100 },
  { key: 'receiverPostCode', label: '邮编', max: 20 },
  { key: 'receiverAddress', label: '详细地址', max: 200, required: true },
]

function formatAddress(address: ReturnType<typeof normalizeAddress>) {
  return [address.receiverNation, address.receiverProvince, address.receiverCity, address.receiverDistrict,
    address.receiverAddress, address.receiverPostCode].filter(Boolean).join(' · ')
}

function onVisibilityChange(visible: boolean) {
  if (!visible && !submitting.value) emit('close')
}

async function loadAddresses() {
  loading.value = true
  loadError.value = false
  try {
    const { data } = await adminOpsApi.stockPickAddresses(first.id)
    addresses.value = data.map(normalizeAddress)
    const defaultAddress = addresses.value.find(address => address.isDefault === 1)
    addressId.value = defaultAddress ? Number(defaultAddress.id) : undefined
  } catch {
    loadError.value = true
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!form.value || !channelId.value || submitting.value || !first.userId) return
  const request = { parcelIds: props.parcels.map(parcel => parcel.id), customerId: first.userId,
    channelId: channelId.value, declaration: form.value.declaration() }

  const selected = mode.value === 'saved' ? addressId.value : undefined
  if (mode.value === 'saved' && !selected) return
  if (mode.value === 'new') {
    const error = validateAddress(draft)
    if (error) {
      ElMessage.warning(error)
      return
    }
  }
  submitting.value = true
  try {
    const address = selected ? { addressId: selected } : {
      newAddress: { ...draft, receiverNation: draft.receiverNation.toUpperCase(), receiverPhone: recipientPhone(draft.receiverPhone) },
    }
    const { data } = await adminOpsApi.submitStockPick({ ...request, ...address })
    ElMessage.success(`已提交拣货申请，订单号 ${data.orderNo}`)
    emit('submitted')
  } catch {
    // The API client shows errors to the operator.
  } finally {
    submitting.value = false
  }
}

onMounted(loadAddresses)
</script>
