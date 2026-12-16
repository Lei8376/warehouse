<template>
  <el-drawer v-model="open" size="min(560px, 100vw)" append-to-body destroy-on-close>
    <template #header>
      <strong class="grow text-lg">{{ title }}</strong>
      <template v-if="rows && rows.length > 1">
        <el-button :disabled="index <= 0" @click="$emit('select',rows[index-1])">上一条</el-button>
        <el-button :disabled="index < 0 || index >= rows.length-1" @click="$emit('select',rows[index+1])">下一条</el-button>
      </template>
    </template>
    <dl class="admin-record-fields">
      <div v-for="[label,value] in fields.filter(([,v]) => v != null && v !== '')" :key="label">
        <dt>{{ label }}</dt>
        <dd>{{ value }}
          <button v-if="/单号|代码|编码|箱号/.test(label)" class="text-primary" :aria-label="'复制'+label" @click="copy(String(value))">⧉</button>
        </dd>
      </div>
    </dl>
    <slot />
    <template v-if="$slots.footer" #footer><slot name="footer" /></template>
  </el-drawer>
</template>
<script setup lang="ts">
import { computed } from 'vue'
import { ElMessage } from 'element-plus'
const props = defineProps<{title:string; fields:[string,string | number | null | undefined][]; rows?:any[]; current?:any}>()
defineEmits<{ select:[row:any] }>()
const open = defineModel<boolean>({ required:true })
const index = computed(()=>props.rows?.indexOf(props.current) ?? -1)
async function copy(value:string) {
  try { await navigator.clipboard.writeText(value); ElMessage.success('已复制') }
  catch { ElMessage.warning('复制失败，请手动复制') }
}
</script>
