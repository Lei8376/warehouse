<template>
  <SettingsShell :title="packaging?'包装配置':'增值服务'" :tabs="tabs" v-model:tab="tab" :loading="busy" @refresh="load">
    <template #actions><button class="primary" @click="edit()">新增{{tab}}</button></template>
    <template #search>
      <form class="cfg-filter" @submit.prevent="keyword=search.trim()">
        <input v-model="search" class="cfg-input w-64" :placeholder="tab+'名称'" type="search"/>
        <select v-if="!insurance" class="cfg-input" v-model="warehouse" aria-label="筛选适用仓库">
          <option value="">全部仓库</option>
          <option v-for="w in station.warehouses" :key="w.code" :value="w.code">{{ w.name }}</option>
        </select>
        <select class="cfg-input" v-model="status" aria-label="状态"><option value="">全部状态</option><option value="1">已启用</option><option value="0">已停用</option></select>
        <button class="primary">查询</button><button type="button" @click="reset(true)">重置</button>
      </form>
    </template>
    <ConfigTable :rows="filtered" :loading="busy" clickable @open="edit" :empty="'暂无'+tab+'，可点击右上角新增'">
      <template #head><th>{{tab}}名称</th>
        <template v-if="box"><th>长 × 宽 × 高 (cm)</th><th>自重 (kg)</th></template>
        <th v-if="!insurance">适用仓库</th><th v-else>计费方式</th>
        <th v-if="packaging">成本</th><th>{{insurance?'保费':'收费'}}</th>
        <th v-if="insurance">保费上限</th><th style="width:92px">状态</th><th style="width:157px">操作</th>
      </template>
      <template #default="{row:r}">
        <td :title="name(r)" class="font-semibold">{{name(r)}}</td>
        <template v-if="box"><td>{{r.length}} × {{r.width}} × {{r.height}}</td><td>{{r.tareKg??'—'}}</td></template>
        <td v-if="!insurance" :title="scope(r)">{{scope(r)}}</td><td v-else>{{r.insuranceType==='FIXED'?'固定金额':'按比例'}}</td>
        <td v-if="packaging">{{money(r.cost)}}</td><td>{{insurance?(r.insuranceType==='FIXED'?money(r.fixedAmount):Number((r.percent*100).toFixed(2))+'%'):money(r.price)+(r.unit?' / '+r.unit:'')}}</td>
        <td v-if="insurance">{{money(r.maxAmount)}}</td>
        <td><span class="cfg-tag" :class="{on:r.enabled}">{{r.enabled?'已启用':'已停用'}}</span></td>
        <td @click.stop><button @click="edit(r)">修改</button><button @click="change(r)">{{r.enabled?'停用':'启用'}}</button><button class="danger" @click="change(r,true)">删除</button></td>
      </template>
    </ConfigTable>
    <el-drawer v-model="open" :title="(draft.id?'修改':'新增')+tab" size="min(560px,95vw)" :close-on-click-modal="false">
      <form id="catalog" class="cfg-form" @submit.prevent="save">
        <label>{{tab}}名称<input v-model.trim="draft[nameKey]" maxlength="100" required/></label>
        <label v-if="!insurance">适用仓库<select v-model="draft.warehouseCode"><option value="">全部仓库</option><option v-for="w in station.warehouses" :key="w.code" :value="w.code">{{w.name}}</option></select></label>
        <template v-if="box">
          <label v-for="(label,key) in dimensions" :key="key">{{label}} (cm)<input v-model.number="draft[key]" type="number" step=".01" min=".01" required/></label>
          <label>箱子自重 (kg)<input v-model.number="draft.tareKg" type="number" step=".001" min="0"/></label>
        </template>
        <label v-if="packaging">采购成本 (¥)<input v-model.number="draft.cost" type="number" min="0" step=".01"/></label>
        <label v-if="!insurance">客户收费 (¥)<input v-model.number="draft.price" type="number" step=".01" min="0" required/></label>
        <label v-if="material">计量单位<input v-model.trim="draft.unit" maxlength="20" placeholder="例如 卷、米、张" required/></label>
        <template v-if="insurance">
          <label>保费计算<select v-model="draft.insuranceType"><option value="FIXED">固定金额</option><option value="PERCENT">按比例</option></select></label>
          <label v-if="draft.insuranceType==='FIXED'">保费 (¥)<input type="number" v-model.number="draft.fixedAmount" min="0" step=".01" required/></label>
          <label v-else>费率 (%)<input type="number" v-model.number="draft.rate" min="0" max="100" step=".01" required/></label>
          <label>保费上限 (¥)<input v-model.number="draft.maxAmount" type="number" step=".01" min=".01" placeholder="留空不限"/></label>
          <label class="wide">说明<input v-model.trim="draft.description" maxlength="255"/></label>
        </template>
        <p class="wide cfg-note">{{box?'自重仅供参考，封箱实重包含包装重量。':insurance?'按比例计费时，以运费、箱费及操作费之和为基数。':material?'维护单价供仓库核对，材料费用不会自动叠加到报价。':'报价时按成品箱选择服务，每箱计收一次。'}}</p>
        <div class="wide"><el-switch v-model="draft.enabled" :active-value="1" :inactive-value="0" active-text="启用"/></div>
      </form>
      <template #footer><el-button @click="open=false">取消</el-button><el-button native-type="submit" form="catalog" type="primary" :loading="saving">保存</el-button></template>
    </el-drawer>
  </SettingsShell>
</template>
<script setup lang="ts">
import {ref,computed,watch} from 'vue'
import { ElMessage,ElMessageBox } from 'element-plus'
import {adminOpsApi as api} from '@/api/adminOps'
import {useWarehouseStationStore} from '@/store/warehouseStation'
import SettingsShell from './SettingsShell.vue'
import ConfigTable from './ConfigTable.vue'
const props=defineProps<{packaging?:boolean}>()
const station=useWarehouseStationStore()
const tabs=props.packaging?['包装箱','包装材料']:['打包服务','保险服务']
const tab=ref(tabs[0]!),box=computed(()=>tab.value==='包装箱'),insurance=computed(()=>tab.value==='保险服务'),material=computed(()=>tab.value==='包装材料')
const dimensions={length:'长',width:'宽',height:'高'}
const nameKey=computed(()=>box.value?'boxName':'name')
const name=(r:any)=>String(r[nameKey.value]||'')
const scope=(r:any)=>station.warehouses.find(w=>w.code===r.warehouseCode)?.name||r.warehouseCode||'全部仓库'
const money=(v:any)=>v==null?'—':'¥'+Number(v).toFixed(2)
const search=ref(''),keyword=ref(''),warehouse=ref(''),status=ref(''),open=ref(false),busy=ref(false),saving=ref(false)
const rows=ref<any[]>([]),draft=ref<any>({})
const filtered=computed(()=>rows.value.filter(r=>name(r).toLowerCase().includes(keyword.value.toLowerCase())&&(!warehouse.value||!r.warehouseCode||warehouse.value===r.warehouseCode)&&(!status.value||String(r.enabled)===status.value)))
function reset(clearWarehouse = false) {
  keyword.value = search.value = status.value = ''
  if (clearWarehouse) warehouse.value = ''
}
let version=0
async function load(){
  const v=++version
  busy.value=true
  try{
    const {data}=await (box.value?api.boxSpecList():insurance.value?api.insuranceConfigList():api.packServiceFeeList())
    if(v===version)rows.value=(data||[]).filter((r:any)=>(r.category==='MATERIAL')===material.value)
  }finally{if(v===version)busy.value=false}
}
watch(tab,()=>{rows.value=[];reset();void load()},{immediate:true})
function edit(row?:any){
  draft.value={enabled:1,insuranceType:'PERCENT',price:0,...row,warehouseCode:row?row.warehouseCode||'':warehouse.value,rate:Number(((row?.percent||0)*100).toFixed(2))}
  open.value=true
}
async function save(){
  if(saving.value||!name(draft.value).trim())return
  saving.value=true
  try{
    const d={...draft.value}
    delete d.createdAt;delete d.updatedAt;delete d.rate
    if(insurance.value){d.percent=draft.value.rate/100;delete d.warehouseCode}
    else if(!box.value)d.category=material.value?'MATERIAL':'SERVICE'
    await (box.value?api.saveBoxSpec:insurance.value?api.saveInsuranceConfig:api.savePackServiceFee)(d)
    open.value=false;ElMessage.success('已保存');await load()
  }finally{saving.value=false}
}
async function change(r:any,remove=false){
  const kind=tab.value
  if(remove && !await ElMessageBox.confirm('删除「'+name(r)+'」后无法恢复，已被订单使用的项目请停用。','确认删除',{type:'warning'}).catch(()=>false))return
  if(kind!==tab.value)return
  if(remove)await (box.value?api.deleteBoxSpec:insurance.value?api.deleteInsuranceConfig:api.deletePackServiceFee)(r.id)
  else await (box.value?api.toggleBoxSpec:insurance.value?api.toggleInsuranceConfig:api.togglePackServiceFee)(r.id,r.enabled?0:1)
  await load()
}
</script>
