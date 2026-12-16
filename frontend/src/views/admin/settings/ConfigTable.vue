<template>
  <section class="cfg-list">
    <div ref="scroll" class="cfg-scroll">
      <table class="cfg-table" :style="{minWidth:width+'px'}">
        <thead><tr><slot name="head"/></tr></thead>
        <tbody v-if="!loading"><tr v-for="row in rows.slice((page-1)*size,page*size)" :key="row.id ?? row.productCode ?? row.code"
          data-detail :class="{'is-selected':selected === row}" @click="inspect($event,row)"><slot :row="row"/></tr></tbody>
      </table>
      <div v-if="loading || !rows.length" class="py-16 text-center cfg-note">{{loading?'正在加载…':empty || '暂无匹配记录'}}</div>
    </div>
    <AdminListPager label="配置分页" v-model:size="size" :page="page" :total="rows.length" @change="page=$event"/>
    <AdminRecordDrawer :model-value="!!selected" @update:model-value="selected=null" title="配置详情"
      :fields="fields" :rows="rows" :current="selected" @select="selected=$event">
      <template v-if="clickable" #footer>
        <el-button type="primary" @click="$emit('open',selected); selected=null">修改</el-button>
      </template>
    </AdminRecordDrawer>
  </section>
</template>
<script setup lang="ts">
import AdminRecordDrawer from '@/components/admin/AdminRecordDrawer.vue'
import { ref,watch,computed } from 'vue'
import AdminListPager from '@/components/admin/AdminListPager.vue'
const props=withDefaults(defineProps<{rows:any[];loading?:boolean;empty?:string;width?:number;clickable?:boolean}>(),{width:770})
defineEmits(['open'])
const selected = ref<any>()
function inspect(event: MouseEvent,row:any) {
  if (!(event.target as Element).closest('button,input,a,label,select')) selected.value = row
}
const fields = computed<[string,string | number][]>(()=>{
  if (!selected.value) return []
  const row = selected.value
  const labels: Record<string,string> = {
    routeName:'线路名称',code:'编码',warehouseCodes:'适用仓库',warehouseCode:'仓库',transitDays:'参考时效',
    huomcProductCode:'运输产品编码',providerType:'服务商',countryCodes:'目的地',name:'名称',boxName:'箱型',
    specName:'规格名称',materialName:'材料名称',serviceName:'服务名称',insuranceName:'保险名称',
    length:'长 (cm)',width:'宽 (cm)',height:'高 (cm)',tareKg:'自重 (kg)',cost:'成本',price:'收费',unit:'单位',
    insuranceType:'计费方式',fixedAmount:'固定金额',percent:'保费比例',maxAmount:'保费上限',
    dictName:'名称',dictCode:'编码',dictNameEn:'英文名称',sortOrder:'排序',productName:'产品名称',
    productCode:'产品编码',linked:'关联线路',syncedAt:'同步时间',createdAt:'时间',action:'操作',summary:'说明',
    remark:'备注',enabled:'启用',available:'本次同步可用',success:'成功',customerVisible:'客户可见'
  }
  const result:[string,string | number][] = []
  for (const [key,label] of Object.entries(labels)) {
    const value = row[key]
    if (value == null || value === '') continue
    if (typeof value === 'boolean') result.push([label,value ? '是' : '否'])
    else if (Array.isArray(value)) result.push([label,value.join('、')])
    else if (typeof value !== 'object') result.push([label,value])
  }
  return result
})
const page=ref(1),size=ref(20),scroll=ref<HTMLDivElement>()
watch(()=>props.rows,()=>{page.value=1;scroll.value?.scrollTo(0,0)})
watch(page,()=>scroll.value?.scrollTo(0,0))
</script>
