<template>
  <SettingsShell title="运输线路" :tabs="['线路管理','运费试算']" v-model:tab="tab" :loading="busy" @refresh="load">
    <template #actions><button class="primary" @click="edit()">新增线路</button></template>
    <template v-if="tab==='线路管理'" #search><form class="cfg-filter" @submit.prevent="query=search.trim()">
      <input v-model="search" type="search" class="cfg-input w-64" placeholder="线路名称、线路编码或产品编码"/>
      <select v-model="warehouse" class="cfg-input" aria-label="筛选适用仓库">
        <option value="">全部仓库</option>
        <option v-for="w in station.warehouses" :key="w.code" :value="w.code">{{ w.name }}</option>
      </select>
      <select v-model="country" class="cfg-input" aria-label="目的地"><option value="">全部目的地</option><option v-for="c in countries" :key="c.id" :value="c.dictCode">{{c.dictName}}</option></select>
      <select v-model="state" class="cfg-input" aria-label="线路状态"><option value="">全部状态</option><option value="1">已启用</option><option value="0">已停用</option><option value="error">配置异常</option></select>
      <button class="primary">查询</button><button type="button" @click="search=query=state=country=warehouse=''">重置</button>
    </form></template>
    <ConfigTable v-if="tab==='线路管理'" :rows="filtered" :loading="busy" :width="1010" clickable @open="edit" empty="暂无匹配线路，可新增线路或调整筛选条件">
      <template #head><th style="width:22%">线路名称</th><th>适用仓库</th><th>目的地</th><th>参考时效</th><th>运输产品</th><th style="width:108px">用户端</th><th style="width:110px">状态</th><th style="width:202px">操作</th></template>
      <template #default="{row:r}">
        <td :title="r.routeName+' · '+(r.code||'未关联')"><strong>{{r.routeName}}</strong></td>
        <td :title="warehouseScope(r.warehouseCodes)">{{ warehouseScope(r.warehouseCodes) }}</td>
        <td :title="dest(r)">{{dest(r)}}</td><td>{{r.transitDays||'—'}}</td>
        <td :title="r.huomcProductCode">{{r.providerType==='MANUAL'?'手工发货':r.huomcProductCode||'—'}}</td>
        <td>{{r.customerVisible && r.enabled && r.providerType==='HUOMC'?'可见':'隐藏'}}</td>
        <td><span class="cfg-tag" :class="{on:r.enabled,warn:problem(r)}" :title="problem(r)">{{problem(r)?'配置异常':r.enabled?'已启用':'已停用'}}</span></td>
        <td @click.stop><button @click="edit(r)">修改</button><button @click="edit(r,true)">复制</button><button @click="toggle(r)">{{r.enabled?'停用':'启用'}}</button><button class="danger" @click="remove(r)">删除</button></td>
      </template>
    </ConfigTable>
    <section v-else class="cfg-panel">
      <form class="cfg-form max-w-2xl" @submit.prevent="estimate" @input="result=null">
        <label class="wide">试算线路<select v-model="trial.id" required><option value="">请选择已启用的线路</option><option v-for="r in rows.filter(x=>x.enabled)" :key="r.id" :value="r.id">{{ r.routeName }} · {{ warehouseScope(r.warehouseCodes) }}</option></select></label>
        <label v-for="(label,key) in measurements" :key="key">{{label}}<input type="number" step=".001" min=".001" v-model="trial[key]" required /></label>
        <div class="cfg-bar wide"><button class="primary">开始试算</button><span class="cfg-note">按本地运价计算，未包含包装、保险及其他附加费用。</span></div>
        <div v-if="result" class="wide rounded-lg bg-slate-50 px-4">
          <div class="cfg-row"><span>体积重 {{result.volumeWeight}} kg　计费重 {{result.billingWeight}} kg</span><strong class="text-primary text-lg">¥ {{Number(result.routeFee).toFixed(2)}}</strong></div>
          <p v-if="result.overWeightLimit" class="text-red-700 pb-3">实重不符合当前线路要求</p>
          <p v-if="result.overLengthLimit" class="text-red-700 pb-3">超过最长边限制</p>
        </div>
      </form>
    </section>
    <el-drawer v-model="open" class="cfg-drawer" :title="(d.id?'修改运输线路':'新增运输线路')+(d.code?'　'+d.code:'')" size="min(660px,96vw)" :close-on-click-modal="false" destroy-on-close>
      <el-tabs v-model="section">
        <el-tab-pane label="基本信息" name="base">
          <div class="cfg-form">
            <label class="wide">线路名称 *<input v-model.trim="d.routeName" maxlength="100" placeholder="请输入客户看到的线路名称"/></label>
            <label class="wide">适用仓库<el-select multiple collapse-tags collapse-tags-tooltip v-model="d.warehouseCodes" placeholder="全部仓库"><el-option v-for="w in station.warehouses" :key="w.code" :value="w.code" :label="w.name"/></el-select></label>
            <label class="wide">目的国家或地区<el-select v-model="d.supportedNations" multiple filterable collapse-tags collapse-tags-tooltip placeholder="全部目的地"><el-option v-for="c in countries" :key="c.id" :value="c.dictCode" :label="c.dictName+' · '+c.dictCode"/></el-select></label>
            <label>运输类型<el-select v-model="d.transferType" filterable allow-create placeholder="选择或输入"><el-option v-for="t in types" :key="t" :value="t"/></el-select></label>
            <label>参考时效<input v-model.trim="d.transitDays" maxlength="40" placeholder="例如 5–8 个工作日"/></label>
            <label class="wide">线路说明<input v-model.trim="d.description" maxlength="500" placeholder="向客户说明时效、限制及注意事项"/></label>
            <label>排序（小值在前）<input type="number" v-model.number="d.sortOrder"/></label>
            <div class="flex flex-wrap gap-3 items-center"><el-switch v-model="d.enabled" :active-value="1" :inactive-value="0" active-text="启用"/><el-switch v-model="d.customerVisible" :disabled="d.providerType!=='HUOMC'" :active-value="1" :inactive-value="0" active-text="用户可见"/></div>
          </div>
        </el-tab-pane>
        <el-tab-pane label="运输限制" name="limit">
          <div class="cfg-form">
            <h3 class="wide">禁止运输的商品属性</h3>
            <el-checkbox-group v-model="d.restrictedFlags" class="wide"><el-checkbox v-for="(label,key) in flags" :key="key" :value="key">{{label}}</el-checkbox></el-checkbox-group>
            <label v-for="(label,key) in limits" :key="key">{{label}}<input v-model.number="d[key]" type="number" step=".01" min="0" placeholder="留空不限"/></label>
            <p class="wide cfg-note">任一商品命中禁运属性，整单不可使用此线路。实重和最长边在封箱时核对。</p>
          </div>
        </el-tab-pane>
        <el-tab-pane label="运费设置" name="fee">
          <div class="cfg-form">
            <label>计费重量<select v-model="d.billingMethod"><option value="FIRST_WEIGHT">实重与体积重取大</option><option value="VOLUME">按体积重</option></select></label>
            <label v-for="(label,key) in prices" :key="key">{{label}}<input type="number" v-model.number="d[key]" min="0" step=".01"/></label>
            <div class="wide cfg-bar"><h3>区间固定价</h3><button class="ml-auto" @click="d.priceRanges.push({})">添加区间</button></div>
            <p class="wide cfg-note">按箱计费，命中区间时优先使用区间价，未命中按首重续重计算。按公斤收费可将首重和首重价设为 0，续重填 1000 克。</p>
            <div v-for="(r,i) in d.priceRanges" :key="i" class="wide grid grid-cols-[1fr_1fr_1fr_auto] gap-2">
              <input v-model.number="r.startWeight" type="number" placeholder="起始 kg"/><input type="number" v-model.number="r.endWeight" placeholder="结束 kg"/><input type="number" v-model.number="r.price" placeholder="价格 ¥"/><button class="cfg-link" @click="d.priceRanges.splice(i,1)">移除</button>
            </div>
          </div>
        </el-tab-pane>
        <el-tab-pane label="申报要求" name="fields">
          <h3>基础必填项</h3><p class="cfg-note mt-2 mb-6">中英文品名、数量、申报单价、出口申报单价和申报币种。</p>
          <h3>额外必填项</h3>
          <el-checkbox-group v-model="d.requiredFields"><el-checkbox v-for="(label,key) in extras" :key="key" :value="key">{{label}}</el-checkbox></el-checkbox-group>
        </el-tab-pane>
        <el-tab-pane label="接口关联" name="api">
          <div class="cfg-form">
            <label class="wide">发货方式<select v-model="d.providerType"><option value="HUOMC">货满舱 · API 建单</option><option value="MANUAL">手工发货（仅后台报价使用）</option></select></label>
            <template v-if="d.providerType==='HUOMC'">
              <label class="wide">运输产品 *<el-select v-model="d.huomcProductCode" filterable allow-create default-first-option placeholder="选择产品或输入已确认的编码后回车"><el-option v-for="p in products" :key="p.productCode" :value="p.productCode" :disabled="!p.available" :label="p.productName+' · '+p.productCode"/></el-select></label>
              <p class="wide cfg-note">管理员可到「接口配置」同步产品。手动输入的编码请先向货满舱核实。</p>
            </template>
          </div>
        </el-tab-pane>
      </el-tabs>
      <template #footer><el-button @click="open=false">取消</el-button><el-button type="primary" :loading="saving" @click="save">保存线路</el-button></template>
    </el-drawer>
  </SettingsShell>
</template>
<script setup lang="ts">
import {computed,ref,onMounted} from 'vue'
import {ElMessage,ElMessageBox} from 'element-plus'
import {adminOpsApi as api} from '@/api/adminOps'
import request from '@/api/request'
import {dictApi,type DictItem} from '@/api/dict'
import {useWarehouseStationStore} from '@/store/warehouseStation'
import SettingsShell from '../settings/SettingsShell.vue'
import ConfigTable from '../settings/ConfigTable.vue'
const station=useWarehouseStationStore(),tab=ref('线路管理'),section=ref('base'),busy=ref(false),open=ref(false),saving=ref(false)
const warehouse=ref(''),search=ref(''),query=ref(''),state=ref(''),country=ref('')
const rows=ref<any[]>([]),countries=ref<DictItem[]>([]),products=ref<any[]>([]),types=ref<string[]>([]),d=ref<any>({})
const measurements={actualWeight:'实重 (kg)',lengthCm:'长 (cm)',widthCm:'宽 (cm)',heightCm:'高 (cm)'}
const trial=ref<any>({id:''}),result=ref<any>()
const prices={volumeWeightFactor:'材积除数 (cm³/kg)',roundingUnit:'向上取整单位 (kg)',firstWeightGram:'首重 (g)',firstWeightPrice:'首重价 (¥)',additionalGram:'续重 (g)',additionalPrice:'续重价 (¥)',minimumFee:'最低收费 (¥)'}
const limits={minWeightKg:'最低实重 (kg)',weightLimit:'最高实重 (kg)',longestSideCm:'最长边 (cm)'}
const flags={isBattery:'带电',isMagnet:'带磁',isLiquid:'液体',isPowder:'粉末'}
const extras={material:'材质',brand:'品牌',usage:'用途',hsCode:'海关编码'}
const lists=['restrictedFlags','requiredFields','warehouseCodes','supportedNations']
const split=(v:string)=>String(v||'').split(/[,;\s]+/).filter(Boolean)
function warehouseScope(codes?: string) {
  return split(codes || '').map(code => station.warehouses.find(w => w.code === code)?.name || code).join('、') || '全部仓库'
}
const dest=(r:any)=>split(r.supportedNations).map(code=>countries.value.find(c=>c.dictCode===code)?.dictName||code).join('、')||'全部目的地'
function problem(r:any){
 if(!r.code||!r.providerType)return '缺少关联渠道'
 if(r.providerType==='HUOMC' && (!r.huomcProductCode || products.value.length&&!products.value.some(p=>p.productCode===r.huomcProductCode&&p.available)))return '请核对运输产品'
 if(!Number(r.firstWeightPrice)&&!Number(r.additionalPrice)&&!Number(r.minimumFee)&&!r.priceRanges.length)return '未配置运价'
 return ''
}
const applicable=computed(()=>rows.value.filter(r=>!warehouse.value||!r.warehouseCodes||split(r.warehouseCodes).includes(warehouse.value)))
const filtered=computed(()=>applicable.value.filter(r=>(!country.value||!r.supportedNations||split(r.supportedNations).includes(country.value))&&
 (state.value==='error'?!!problem(r):!state.value||String(r.enabled)===state.value)&&[r.routeName,r.code,r.huomcProductCode].join(' ').toLowerCase().includes(query.value.toLowerCase())))
async function load(){
 busy.value=true;result.value=null
 try{
 const [routes,nations,list,transport]=await Promise.all([api.shippingRouteList(),dictApi.getByType('COUNTRY'),request.get('/admin/ops/config/products'),dictApi.getByType('TRANSPORT_TYPE')])
 rows.value=routes.data.map((r:any)=>({...r.route,...r.channel,priceRanges:r.priceRanges||[]}))
 countries.value=nations.data;products.value=list.data;types.value=[...new Set(['空运','海运','陆运',...transport.data.map(t=>t.dictName)])]
 }finally{busy.value=false}
}
function edit(row?:any,copy=false){
 const data={providerType:'HUOMC',customerVisible:1,sortOrder:0,enabled:0,billingMethod:'FIRST_WEIGHT',firstWeightGram:500,additionalGram:500,firstWeightPrice:0,additionalPrice:0,minimumFee:0,roundingUnit:0.1,volumeWeightFactor:6000,priceRanges:[],warehouseCodes:warehouse.value,...JSON.parse(JSON.stringify(row||{}))}
 if(copy){delete data.id;delete data.code;data.routeName+='（复制）';data.enabled=0}
 for(const k of lists)data[k]=split(data[k])
 d.value=data;section.value='base';open.value=true
}
async function save(){
 if(saving.value)return
 const payload={...d.value}
 for(const k of lists)payload[k]=payload[k].join(',')
 if(!payload.routeName){section.value='base';return ElMessage.warning('请填写线路名称')}
 if(payload.providerType==='HUOMC'&&!payload.huomcProductCode){section.value='api';return ElMessage.warning('请选择运输产品')}
 if(!Number.isInteger(payload.volumeWeightFactor)||!Number.isInteger(payload.firstWeightGram)||!Number.isInteger(payload.additionalGram)){section.value='fee';return ElMessage.warning('材积除数、首重和续重须为整数')}
 saving.value=true
 try{await api.saveShippingRoute(payload);open.value=false;ElMessage.success('线路已保存');await load()}finally{saving.value=false}
}
async function toggle(r:any){
 if(r.enabled&&!await ElMessageBox.confirm('停用后新申请将不能选择该线路。','停用 '+r.routeName).catch(()=>false))return
 await api.toggleShippingRoute(r.id,r.enabled?0:1);await load()
}
async function remove(r:any){
 if(!await ElMessageBox.confirm('删除后无法恢复，已被订单使用的线路请改为停用。','删除 '+r.routeName,{type:'warning'}).catch(()=>false))return
 await api.deleteShippingRoute(r.id);await load()
}
async function estimate(){const {id,...params}=trial.value;result.value=(await api.routeEstimate(id,params)).data}
onMounted(load)
</script>
