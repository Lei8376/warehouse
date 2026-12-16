<template>
  <SettingsShell title="接口配置" v-model:tab="tab" :tabs="['物流接口','支付接口','接口日志']" :loading="!!busy" @refresh="load">
    <template v-if="tab==='物流接口'" #actions>
      <button :disabled="!!busy||!info.configured" @click="connect('test')">{{busy==='test'?'测试中…':'测试连接'}}</button>
      <button class="primary" :disabled="!!busy||!info.configured" @click="connect('sync')">{{busy==='sync'?'同步中…':'同步运输产品'}}</button>
    </template>
    <template v-if="tab==='物流接口'">
      <section class="cfg-card cfg-bar">
        <h3>货满舱</h3><span class="cfg-tag" :class="{on:info.configured}">{{info.configured?'凭据已配置':'未配置凭据'}}</span>
        <span class="cfg-note">{{info.endpoint}}　凭据由服务器管理</span>
        <div class="cfg-actions"><input type="search" v-model.trim="search" class="cfg-input" placeholder="搜索产品名称或编码"/></div>
      </section>
      <ConfigTable :rows="filtered" :loading="busy==='loading'" empty="暂无同步产品。配置凭据后点击「同步运输产品」，再到运输线路关联。">
        <template #head><th>产品名称</th><th>产品编码</th><th>关联线路</th><th>同步时间</th><th>产品状态</th></template>
        <template #default="{row:r}"><td :title="r.remark||r.productName">{{r.productName}}</td><td>{{r.productCode}}</td><td :title="r.linked">{{r.linked||'未关联'}}</td><td>{{r.syncedAt}}</td><td>{{r.available?'已同步':'本次未返回'}}</td></template>
      </ConfigTable>
    </template>
    <section v-else-if="tab==='支付接口'" class="cfg-panel"><div class="cfg-row"><div><h3>微信支付</h3><p class="cfg-note">商户密钥与证书由服务器管理。此处显示支付开关状态。</p></div><span class="cfg-tag" :class="{on:info.wechat}">{{info.wechat?'已启用':'未启用'}}</span></div></section>
    <ConfigTable v-else :rows="info.logs||[]" empty="暂无物流连接或产品同步记录">
      <template #head><th>时间</th><th>操作</th><th>结果</th><th>说明</th></template>
      <template #default="{row:r}"><td>{{r.createdAt}}</td><td>{{r.action}}</td><td>{{r.success?'成功':'失败'}}</td><td>{{r.summary}}</td></template>
    </ConfigTable>
  </SettingsShell>
</template>
<script setup lang="ts">
import {ref,computed,onMounted} from 'vue'
import {ElMessage} from 'element-plus'
import SettingsShell from './SettingsShell.vue'
import ConfigTable from './ConfigTable.vue'
import request from '@/api/request'
const tab=ref('物流接口'),busy=ref(''),info=ref<any>({}),products=ref<any[]>([]),search=ref('')
const filtered=computed(()=>products.value.filter(r=>(r.productName+r.productCode).toLowerCase().includes(search.value.toLowerCase())))
const base='/admin/ops/config/'
async function load(){
 busy.value='loading'
 try{const [config,list]=await Promise.all([request.get(base+'connections'),request.get(base+'products')]);info.value=config.data;products.value=list.data}
 finally{busy.value=''}
}
async function connect(action:string){
 busy.value=action
 try{const {data}=await request.post(base+'connections/'+action);ElMessage.success((action==='sync'?'已同步':'连接成功，返回')+data+' 项产品')}
 finally{await load()}
}
onMounted(load)
</script>
