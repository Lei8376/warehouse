<template>
  <section v-if="groups.length || hasWeights" class="photos">
    <p v-if="weights && data.receivedWeight != null">入库实重　{{ data.receivedWeight }} kg</p>
    <p v-if="weights && data.forecastWeight != null">预报重量　{{ data.forecastWeight }} kg</p>
    <details v-if="groups.length" class="photo-fold">
      <summary>作业照片 <span>（{{ total }} 张）</span></summary>
      <div class="photo-content">
        <button type="button" class="text-primary photo-gallery-link" @click="show = true">查看全部</button>
        <div v-for="group in groups" :key="group.stage" class="group-row">
          <span>{{ group.title }}</span>
          <el-image v-for="(url, i) in group.images.slice(0, 4)" :key="i" :src="url" fit="cover" loading="lazy"
            :alt="group.title" :preview-src-list="group.images" :initial-index="Number(i)" preview-teleported />
          <button v-if="group.images.length > 4" type="button" class="text-primary" @click="show = true">
            +{{ group.images.length - 4 }}
          </button>
        </div>
      </div>
    </details>
    <FlowImagesDialog v-model:visible="show" :groups="groups" :biz-no="number" :biz-type="kind==='order'?'ORDER':'PARCEL'" />
  </section>
</template>
<script setup lang="ts">
import {computed, ref, onMounted} from 'vue'
import request from '@/api/request'
import FlowImagesDialog from '@/views/admin/ops/components/FlowImagesDialog.vue'
const props=defineProps<{kind:'order'|'parcel';id:number;number?:string;weights?:boolean}>()
const show=ref(false)
const data=ref<any>({})
const hasWeights=computed(()=>props.weights && (data.value.receivedWeight != null || data.value.forecastWeight != null))
const groups=computed<any[]>(()=> (data.value.groups || [])
  .filter((g:any)=>g.visible !== false && g.images?.length && !['INBOUND', 'PRE_DECLARE'].includes(g.stage))
  .map((g:any)=>({...g,images:[...new Set(g.images)]})))
const total=computed(()=>groups.value.reduce((n,g)=>n+g.images.length,0))
async function load(){
  try { data.value=(await request.get('/admin/ops/images/'+props.kind+'/'+props.id)).data }
  catch { /* The request layer reports errors. */ }
}
onMounted(load)
</script>
<style scoped>
.photos { border-top:1px solid #dce5ef; padding:12px 0; font-size:15px }
.photo-fold summary { cursor:pointer; font-weight:600 }
.photo-fold summary span { color:#526279; font-weight:400 }
.photo-content { margin-top:8px }
.photo-gallery-link { display:block; margin-inline-start:auto }
.group-row { display:flex; align-items:center; flex-wrap:wrap; gap:10px }
.group-row { margin-top:8px }
.el-image { width:72px; height:64px; border-radius:6px; background:#f2f5fa }
</style>
