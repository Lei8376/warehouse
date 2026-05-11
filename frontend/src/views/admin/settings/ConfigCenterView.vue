<template>
  <div class="w-full p-4 md:p-6 animate-[fadeIn_0.3s_ease] space-y-4">
    <header class="page-header">
      <h2 class="page-title">配置中心</h2>
      <p class="page-subtitle">箱子管理 / 线路管理 / 打包服务费 / 保险配置</p>
    </header>

    <div class="flex gap-2 flex-wrap">
      <button v-for="t in tabs" :key="t.value" class="px-4 py-2 rounded-xl text-sm font-bold"
        :class="activeTab===t.value?'bg-primary text-white':'bg-surface-container text-on-surface-variant'"
        @click="switchTab(t.value)">
        {{ t.label }}
      </button>
    </div>

    <div class="bg-surface-container-lowest rounded-2xl p-4 shadow-card flex gap-2 flex-wrap">
      <el-input v-model="keyword" placeholder="名称/线路搜索" class="w-72" />
      <el-button type="primary" @click="loadList">搜索</el-button>
      <el-button @click="openCreate">新增</el-button>
    </div>

    <div class="bg-surface-container-lowest rounded-3xl shadow-card overflow-hidden p-4">
      <el-table :data="rows" border>
        <template v-if="activeTab==='BOX'">
          <el-table-column prop="id" label="ID" min-width="70" />
          <el-table-column prop="boxName" label="箱子名称" min-width="140" />
          <el-table-column prop="length" label="长(cm)" min-width="90" />
          <el-table-column prop="width" label="宽(cm)" min-width="90" />
          <el-table-column prop="height" label="高(cm)" min-width="90" />
          <el-table-column prop="price" label="箱子价格" min-width="100" />
          <el-table-column prop="createdAt" label="创建时间" min-width="170" />
        </template>
        <template v-else-if="activeTab==='SERVICE'">
          <el-table-column prop="id" label="ID" min-width="70" />
          <el-table-column prop="name" label="费用名称" min-width="180" />
          <el-table-column prop="price" label="费用金额" min-width="100" />
          <el-table-column prop="createdAt" label="创建时间" min-width="170" />
        </template>
        <template v-else-if="activeTab==='INSURANCE'">
          <el-table-column prop="name" label="保险名称" min-width="140" />
          <el-table-column label="保险类型" min-width="120">
            <template #default="{ row }">{{ row.insuranceType==='FIXED'?'固定金额':'比例设置' }}</template>
          </el-table-column>
          <el-table-column prop="percent" label="保险比例" min-width="110" />
          <el-table-column prop="fixedAmount" label="固定金额" min-width="110" />
          <el-table-column prop="maxAmount" label="保险金额上限" min-width="120" />
          <el-table-column prop="description" label="保险说明" min-width="180" />
          <el-table-column prop="createdAt" label="创建时间" min-width="170" />
        </template>
        <template v-else>
          <el-table-column prop="id" label="ID" min-width="70" />
          <el-table-column prop="routeName" label="路线名称" min-width="140" />
          <el-table-column prop="regionId" label="地区" min-width="90" />
          <el-table-column prop="expressId" label="快递" min-width="90" />
          <el-table-column prop="billingMethod" label="计费方式" min-width="110" />
          <el-table-column prop="pricingScope" label="线路类型" min-width="110" />
          <el-table-column prop="weightLimit" label="限重" min-width="90" />
          <el-table-column prop="sortOrder" label="排序" min-width="80" />
        </template>
        <el-table-column label="状态" min-width="100">
          <template #default="{ row }">
            <el-tag :type="row.enabled===1?'success':'info'">{{ row.enabled===1?'启用':'禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="280" fixed="right">
          <template #default="{ row }">
            <div class="flex gap-1">
              <el-button size="small" @click="openEdit(row)">修改</el-button>
              <el-button v-if="activeTab==='ROUTE'" size="small" @click="copyRoute(row)">复制</el-button>
              <el-button size="small" @click="toggleRow(row)">{{ row.enabled===1?'禁用':'启用' }}</el-button>
              <el-button size="small" type="danger" plain @click="deleteRow(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="`${editing?.id?'修改':'新增'}${tabs.find(t=>t.value===activeTab)?.label}`" width="760px">
      <div v-if="activeTab==='BOX'" class="grid grid-cols-2 gap-3">
        <el-input v-model="editing.boxName" placeholder="箱子名称" />
        <el-input-number v-model="editing.price" :min="0" :precision="2" placeholder="价格" />
        <el-input-number v-model="editing.length" :min="0" :precision="2" placeholder="长" />
        <el-input-number v-model="editing.width" :min="0" :precision="2" placeholder="宽" />
        <el-input-number v-model="editing.height" :min="0" :precision="2" placeholder="高" />
        <el-switch v-model="editing.enabled" :active-value="1" :inactive-value="0" />
      </div>
      <div v-else-if="activeTab==='ROUTE'" class="space-y-4">
        <div class="border rounded-xl p-3">
          <p class="text-sm font-bold mb-2">基本信息</p>
          <div class="grid grid-cols-2 gap-3">
            <el-input v-model="editing.routeName" placeholder="路线名称" />
            <el-input-number v-model="editing.regionId" :min="0" placeholder="地区ID" />
            <el-input-number v-model="editing.expressId" :min="0" placeholder="快递ID" />
            <el-input-number v-model="editing.defaultCostChannelId" :min="0" placeholder="默认成本渠道ID" />
            <el-input-number v-model="editing.weightLimit" :min="0" :precision="2" placeholder="限重kg" />
            <el-input-number v-model="editing.sortOrder" :min="0" placeholder="排序" />
            <el-switch v-model="editing.isGroupRoute" :active-value="1" :inactive-value="0" active-text="拼团线路" />
            <el-switch v-model="editing.isRecommended" :active-value="1" :inactive-value="0" active-text="推荐线路" />
            <el-switch v-model="editing.enabled" :active-value="1" :inactive-value="0" active-text="启用状态" />
          </div>
        </div>
        <div class="border rounded-xl p-3">
          <p class="text-sm font-bold mb-2">计费规则</p>
          <div class="grid grid-cols-2 gap-3">
            <el-select v-model="editing.pricingScope"><el-option label="件包计费" value="PACKAGE"/><el-option label="订单计费" value="ORDER"/></el-select>
            <el-select v-model="editing.freightCalcMode"><el-option label="MODE1" value="MODE1"/><el-option label="MODE2" value="MODE2"/><el-option label="MODE3" value="MODE3"/></el-select>
            <el-input-number v-model="editing.volumeWeightFactor" :min="1" :precision="2" placeholder="体积重系数" />
            <el-select v-model="editing.billingMethod"><el-option label="FIRST_WEIGHT" value="FIRST_WEIGHT"/><el-option label="RANGE" value="RANGE"/><el-option label="VOLUME" value="VOLUME"/><el-option label="DENSITY" value="DENSITY"/></el-select>
            <el-select v-model="editing.roundingUnit"><el-option :value="0.1" label="0.1"/><el-option :value="0.5" label="0.5"/><el-option :value="1" label="1"/></el-select>
            <el-input-number v-model="editing.firstWeightPrice" :min="0" :precision="2" placeholder="首重价" />
            <el-input-number v-model="editing.firstWeightGram" :min="0" placeholder="首重克数" />
            <el-input-number v-model="editing.additionalGram" :min="1" placeholder="续重克数" />
            <el-input-number v-model="editing.additionalPrice" :min="0" :precision="2" placeholder="续重价格" />
          </div>
        </div>
        <div class="border rounded-xl p-3 space-y-2">
          <div class="flex items-center justify-between">
            <p class="text-sm font-bold">区间价格表</p>
            <el-button size="small" @click="addRangeRow">增加</el-button>
          </div>
          <el-table :data="editing.priceRanges" border>
            <el-table-column label="开始重量" min-width="120">
              <template #default="{ row }"><el-input-number v-model="row.startWeight" :min="0" :precision="2" /></template>
            </el-table-column>
            <el-table-column label="结束重量" min-width="120">
              <template #default="{ row }"><el-input-number v-model="row.endWeight" :min="0" :precision="2" /></template>
            </el-table-column>
            <el-table-column label="类型" min-width="120">
              <template #default="{ row }"><el-input v-model="row.type" /></template>
            </el-table-column>
            <el-table-column label="价格" min-width="120">
              <template #default="{ row }"><el-input-number v-model="row.price" :min="0" :precision="2" /></template>
            </el-table-column>
            <el-table-column label="操作" min-width="80">
              <template #default="{ $index }"><el-button size="small" type="danger" plain @click="removeRangeRow($index)">删除</el-button></template>
            </el-table-column>
          </el-table>
        </div>
        <div class="border rounded-xl p-3">
          <p class="text-sm font-bold mb-2">附加费用（预留）</p>
          <div class="grid grid-cols-3 gap-3">
            <el-input placeholder="偏远附加费配置（预留）" disabled />
            <el-input placeholder="超重附加费配置（预留）" disabled />
            <el-input placeholder="超长附加费配置（预留）" disabled />
          </div>
        </div>
      </div>
      <div v-else-if="activeTab==='SERVICE'" class="grid grid-cols-2 gap-3">
        <el-input v-model="editing.name" placeholder="服务费名称" />
        <el-input-number v-model="editing.price" :min="0" :precision="2" placeholder="价格" />
        <el-switch v-model="editing.enabled" :active-value="1" :inactive-value="0" />
      </div>
      <div v-else class="grid grid-cols-2 gap-3">
        <el-input v-model="editing.name" placeholder="保险名称" />
        <el-select v-model="editing.insuranceType"><el-option label="PERCENT" value="PERCENT"/><el-option label="FIXED" value="FIXED"/></el-select>
        <el-input-number v-model="editing.percent" :min="0" :precision="4" placeholder="比例(0~1)" />
        <el-input-number v-model="editing.fixedAmount" :min="0" :precision="2" placeholder="固定金额" />
        <el-input-number v-model="editing.maxAmount" :min="0" :precision="2" placeholder="封顶金额" />
        <el-input v-model="editing.description" placeholder="说明" />
        <el-switch v-model="editing.enabled" :active-value="1" :inactive-value="0" />
      </div>
      <template #footer>
        <el-button @click="dialogVisible=false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminOpsApi } from '@/api/adminOps'

const tabs = [
  { label: '箱子管理', value: 'BOX' },
  { label: '线路管理', value: 'ROUTE' },
  { label: '打包服务费', value: 'SERVICE' },
  { label: '保险配置', value: 'INSURANCE' },
]
const activeTab = ref('BOX')
const keyword = ref('')
const rows = ref<any[]>([])
const dialogVisible = ref(false)
const editing = ref<any>({})

function switchTab(tab: string) {
  activeTab.value = tab
  loadList()
}
async function loadList() {
  if (activeTab.value === 'BOX') rows.value = (await adminOpsApi.boxSpecList({ keyword: keyword.value })).data || []
  else if (activeTab.value === 'ROUTE') rows.value = ((await adminOpsApi.shippingRouteList({ keyword: keyword.value })).data || []).map((x: any) => ({ ...(x.route || {}), priceRanges: x.priceRanges || [] }))
  else if (activeTab.value === 'SERVICE') rows.value = (await adminOpsApi.packServiceFeeList({ keyword: keyword.value })).data || []
  else rows.value = (await adminOpsApi.insuranceConfigList({ keyword: keyword.value })).data || []
}
function openCreate() {
  editing.value = activeTab.value === 'ROUTE'
    ? { pricingScope: 'PACKAGE', freightCalcMode: 'MODE1', billingMethod: 'FIRST_WEIGHT', volumeWeightFactor: 6000, roundingUnit: 0.1, firstWeightPrice: 0, firstWeightGram: 0, additionalGram: 100, additionalPrice: 0, enabled: 1, isGroupRoute: 0, isRecommended: 0, priceRanges: [] }
    : { enabled: 1 }
  dialogVisible.value = true
}
function openEdit(row: any) {
  editing.value = { ...row }
  if (activeTab.value === 'ROUTE') editing.value.priceRanges = [...(row.priceRanges || [])]
  dialogVisible.value = true
}
async function save() {
  if (activeTab.value === 'BOX') await adminOpsApi.saveBoxSpec(editing.value)
  else if (activeTab.value === 'ROUTE') await adminOpsApi.saveShippingRoute({ ...editing.value, priceRanges: editing.value.priceRanges || [] })
  else if (activeTab.value === 'SERVICE') await adminOpsApi.savePackServiceFee(editing.value)
  else await adminOpsApi.saveInsuranceConfig(editing.value)
  dialogVisible.value = false
  ElMessage.success('保存成功')
  loadList()
}
async function toggleRow(row: any) {
  const enabled = row.enabled === 1 ? 0 : 1
  if (activeTab.value === 'BOX') await adminOpsApi.toggleBoxSpec(row.id, enabled)
  else if (activeTab.value === 'ROUTE') await adminOpsApi.toggleShippingRoute(row.id, enabled)
  else if (activeTab.value === 'SERVICE') await adminOpsApi.togglePackServiceFee(row.id, enabled)
  else await adminOpsApi.toggleInsuranceConfig(row.id, enabled)
  ElMessage.success('状态已更新')
  loadList()
}
async function deleteRow(row: any) {
  if (activeTab.value === 'BOX') await adminOpsApi.deleteBoxSpec(row.id)
  else if (activeTab.value === 'ROUTE') await adminOpsApi.deleteShippingRoute(row.id)
  else if (activeTab.value === 'SERVICE') await adminOpsApi.deletePackServiceFee(row.id)
  else await adminOpsApi.deleteInsuranceConfig(row.id)
  ElMessage.success('删除成功')
  loadList()
}
function addRangeRow() {
  if (!editing.value.priceRanges) editing.value.priceRanges = []
  editing.value.priceRanges.push({ startWeight: 0, endWeight: 0, type: 'RANGE', price: 0 })
}
function removeRangeRow(index: number | string) {
  editing.value.priceRanges.splice(Number(index), 1)
}
async function copyRoute(row: any) {
  const payload = { ...row, id: null, routeName: `${row.routeName || ''}-复制`, priceRanges: row.priceRanges || [] }
  await adminOpsApi.saveShippingRoute(payload)
  ElMessage.success('线路已复制')
  loadList()
}

onMounted(loadList)
</script>
