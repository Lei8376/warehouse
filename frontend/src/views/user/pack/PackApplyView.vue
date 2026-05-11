<template>
  <div class="w-full p-4 md:p-6 space-y-4">
    <header>
      <h2 class="text-2xl font-bold">申请打包确认</h2>
      <p class="text-sm text-outline">确认收件信息与路线后提交申请</p>
    </header>

    <section class="bg-surface-container-lowest rounded-xl p-4 shadow-card">
      <p class="font-bold mb-2">包裹信息</p>
      <p class="text-sm text-outline mb-2">已选包裹数量：{{ parcels.length }}</p>
      <div class="space-y-1 text-sm">
        <p v-for="p in parcels" :key="p.id">{{ p.trackingNo }} / {{ p.warehouseCode || '沐杰集运仓库' }}</p>
      </div>
    </section>

    <section class="bg-surface-container-lowest rounded-xl p-4 shadow-card">
      <div class="flex items-center justify-between mb-2">
        <p class="font-bold">收件地址</p>
        <button class="btn-secondary h-8 px-3 text-xs" @click="openAddressSelect = true">更改地址</button>
      </div>
      <div class="grid grid-cols-1 md:grid-cols-2 gap-2 text-sm">
        <input v-model="form.receiverName" class="input-field h-10" placeholder="收货人" readonly />
        <input v-model="form.receiverPhone" class="input-field h-10" placeholder="手机号" readonly />
        <input v-model="form.receiverCountry" class="input-field h-10" placeholder="国家" readonly />
        <input v-model="form.receiverProvince" class="input-field h-10" placeholder="省/州" readonly />
        <input v-model="form.receiverCity" class="input-field h-10" placeholder="城市" readonly />
        <input v-model="form.receiverPostCode" class="input-field h-10" placeholder="收件邮编" readonly />
        <input v-model="form.receiverAddress" class="input-field h-10 md:col-span-2" placeholder="详细地址" readonly />
      </div>
    </section>

    <div class="pt-2">
      <button class="btn-primary h-11 px-6" :disabled="submitting || !parcels.length" @click="submitApply">
        {{ submitting ? '提交中...' : '申请打包' }}
      </button>
    </div>

    <el-dialog v-model="openAddressSelect" title="选择地址" width="680px">
      <div class="space-y-2 max-h-[360px] overflow-auto">
        <button
          v-for="a in addresses"
          :key="a.id"
          class="w-full text-left p-3 rounded-lg bg-surface-container hover:bg-surface-container-high"
          @click="selectAddress(a)"
        >
          <p class="text-sm font-bold">{{ a.receiverName }} / {{ a.receiverPhone }}</p>
          <p class="text-xs text-outline">{{ a.receiverNation }} {{ a.receiverProvince }} {{ a.receiverCity }} {{ a.receiverAddress }} {{ a.receiverPostCode }}</p>
        </button>
        <div v-if="!addresses.length" class="text-sm text-outline text-center py-6 space-y-3">
          <p>暂无地址，请先在地址簿新增</p>
          <el-button type="primary" @click="gotoAddressBook">去新增收货地址</el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { orderApi } from '@/api/order'
import { addressApi } from '@/api/address'
import { ElMessage } from 'element-plus'

const router = useRouter()
const parcels = ref<any[]>([])
const addresses = ref<any[]>([])
const openAddressSelect = ref(false)
const submitting = ref(false)
const form = ref({
  parcelIds: [] as number[],
  addressId: undefined as number | undefined,
  receiverName: '',
  receiverPhone: '',
  receiverPostCode: '',
  receiverCountry: '',
  receiverProvince: '',
  receiverCity: '',
  receiverAddress: '',
})

function selectAddress(a: any) {
  form.value.addressId = a.id
  form.value.receiverName = a.receiverName || ''
  form.value.receiverPhone = a.receiverPhone || ''
  form.value.receiverCountry = a.receiverNation || ''
  form.value.receiverProvince = a.receiverProvince || ''
  form.value.receiverCity = a.receiverCity || ''
  form.value.receiverAddress = a.receiverAddress || ''
  form.value.receiverPostCode = a.receiverPostCode || ''
  openAddressSelect.value = false
}
async function submitApply() {
  if (!form.value.parcelIds.length) return ElMessage.warning('请选择包裹')
  if (!addresses.value.length) {
    ElMessage.warning('请先新增收货地址')
    openAddressSelect.value = true
    return
  }
  if (!form.value.addressId) {
    ElMessage.warning('请选择收货地址')
    openAddressSelect.value = true
    return
  }
  submitting.value = true
  try {
    const payload: any = {
      parcelIds: form.value.parcelIds,
      addressId: form.value.addressId,
      receiverName: form.value.receiverName || undefined,
      receiverPhone: form.value.receiverPhone || undefined,
      receiverCountry: form.value.receiverCountry || undefined,
      receiverProvince: form.value.receiverProvince || undefined,
      receiverCity: form.value.receiverCity || undefined,
      receiverAddress: form.value.receiverAddress || undefined,
      receiverPostCode: form.value.receiverPostCode || undefined,
    }
    await orderApi.create(payload)
    ElMessage.success('申请打包成功，订单已进入待拣货')
    sessionStorage.removeItem('user_pack_apply_parcels')
    router.push('/user/orders?status=10')
  } finally {
    submitting.value = false
  }
}

function gotoAddressBook() {
  openAddressSelect.value = false
  router.push('/user/address')
}

onMounted(async () => {
  const raw = sessionStorage.getItem('user_pack_apply_parcels')
  parcels.value = raw ? JSON.parse(raw) : []
  form.value.parcelIds = parcels.value.map((x) => x.id)
  if (!parcels.value.length) {
    ElMessage.warning('请先在包裹列表选择包裹')
    router.replace('/user/parcels?status=20')
    return
  }
  const res: any = await addressApi.list()
  addresses.value = res.data || []
  if (addresses.value.length) {
    const def = addresses.value.find((x: any) => x.isDefault === 1) || addresses.value[0]
    selectAddress(def)
  }
})
</script>
