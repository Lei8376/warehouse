<template>
  <details class="record-fold" @toggle="toggle">
    <summary>{{ kind === 'parcel' ? '出入库日志' : '订单日志' }}</summary>
    <ol class="history">
      <li v-for="(event,index) in events" :key="index">
        <strong v-if="day(event) !== day(events[index-1])">{{ day(event) }}</strong>
        <p>{{ event.createdAt?.slice(11,19) }}　{{ event.description }}</p>
      </li>
    </ol>
    <p v-if="loading">加载中…</p>
    <button v-else-if="failed || more" type="button" class="text-primary" @click="load">{{ failed ? '加载失败，重试' : '加载更多' }}</button>
    <p v-else-if="!events.length">暂无操作记录</p>
  </details>
</template>
<script setup lang="ts">
import { ref } from 'vue'
import request from '@/api/request'
const props = defineProps<{kind: 'parcel'|'order'; id: number}>()
const events = ref<any[]>([])
const loading = ref(false)
const failed = ref(false)
const more = ref(true)
const day = (event?: any) => event?.createdAt?.slice(0,10)
function toggle(e: Event) {
  if ((e.target as HTMLDetailsElement).open && !events.value.length && more.value) void load()
}
async function load() {
  if (loading.value) return
  loading.value = true
  failed.value = false
  try {
    const {data} = await request.get('/admin/ops/records/'+props.kind+'/'+props.id+'/history',{params:{offset:events.value.length}})
    more.value = data.length > 10
    events.value.push(...data.slice(0,10))
  } catch { failed.value = true }
  finally { loading.value = false }
}
</script>
<style scoped>
.history li { border-left: 2px solid #d4e5fb; padding: 0 0 12px 16px; overflow-wrap:anywhere; }

.history strong { display:block; margin-bottom:6px }
</style>
