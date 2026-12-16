<template>
  <el-dialog v-model="visible" :title="orderId ? '取消集运申请' : '申请寄回'" width="min(560px, 95vw)" :close-on-click-modal="false">
    <p v-if="loading" role="status">正在核对包裹…</p>
    <p v-if="error" class="text-red-700" role="alert">{{ error }}</p>
    <form v-if="!loading && (!orderId || parcels.length)" class="space-y-3" @submit.prevent="submit">
      <fieldset v-for="parcel in parcels" :key="parcel.parcelId" class="space-y-1 rounded border p-3">
        <legend class="px-1 font-mono">{{ parcel.trackingNo }}</legend>
        <p class="text-sm">{{ cancellationLabels[parcel.stage] }}</p>
        <label class="block"><input v-model="choices[parcel.parcelId]" type="radio" :name="'choice-' + parcel.parcelId" value="STORE" required />
          {{ parcel.stage === 'ON_SHELF' ? '继续保存在仓库' : '重新入库' }}
        </label>
        <label class="block"><input v-model="choices[parcel.parcelId]" type="radio" :name="'choice-' + parcel.parcelId" value="RETURN" required /> 付运费寄回</label>
      </fieldset>
      <fieldset v-if="returning" class="space-y-2">
        <legend class="font-bold">退货地址</legend>
        <p class="text-sm">仓库报价并确认收到退货运费后才会寄出。选择寄回的包裹使用同一收件地址，按件处理。</p>
        <label class="block">收件人<input v-model.trim="address.recipient" maxlength="100" required class="input-field w-full" /></label>
        <label class="block">电话<input v-model.trim="address.phone" type="tel" maxlength="32" required class="input-field w-full" /></label>
        <label class="block">详细地址<textarea v-model.trim="address.address" maxlength="500" required class="input-field w-full" rows="2" /></label>
      </fieldset>
      <button class="btn-primary" type="submit" :disabled="busy">{{ orderId ? '确认取消并提交处理' : '提交寄回申请' }}</button>
    </form>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { cancellationLabels, parcelCancellationApi, type CancellationParcel, type DestinationChoice } from '@/api/parcelCancellation'

const props = defineProps<{ orderId?: number; parcelId?: number }>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ done: [] }>()
const parcels = ref<CancellationParcel[]>([])
const choices = ref<Record<number, DestinationChoice>>({})
const address = reactive({ recipient: '', phone: '', address: '' })
const loading = ref(false)
const busy = ref(false)
const error = ref('')
const returning = computed(() => !!props.parcelId || Object.values(choices.value).includes('RETURN'))

watch(visible, async (open, _, onCleanup) => {
  if (!open) return
  let active = true
  onCleanup(() => { active = false })
  parcels.value = []
  choices.value = {}
  Object.assign(address, { recipient: '', phone: '', address: '' })
  error.value = ''
  loading.value = !!props.orderId
  if (!props.orderId) return
  try {
    const { data } = await parcelCancellationApi.options(props.orderId)
    if (active) parcels.value = data
  } catch (e) {
    if (active) error.value = e instanceof Error ? e.message : '无法读取包裹'
  } finally {
    if (active) loading.value = false
  }
})

async function submit() {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try {
    if (props.orderId) {
      await parcelCancellationApi.cancel(props.orderId, parcels.value.map(parcel => ({
        parcelId: parcel.parcelId, action: choices.value[parcel.parcelId],
      })), address)
    } else if (props.parcelId) {
      await parcelCancellationApi.requestReturn(props.parcelId, address)
    }
    visible.value = false
    emit('done')
  } catch (e) {
    error.value = e instanceof Error ? e.message : '未能提交，请重试'
  } finally {
    busy.value = false
  }
}
</script>
