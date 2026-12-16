<template>
  <footer class="pagination" :aria-label="label">
    <div class="page-summary">
      <span aria-live="polite">共 {{ total }} {{ unit }}</span>
      <select class="control" aria-label="每页条数" :value="size" :disabled="disabled"
        @change="changeSize(Number(($event.target as HTMLSelectElement).value))">
        <option v-for="size in [20, 50, 100]" :key="size" :value="size">每页 {{ size }} {{ unit }}</option>
      </select>
    </div>
    <span v-if="maxPage === 1" class="single-page">{{ total ? '第 1 页，共 1 页' : '暂无记录' }}</span>
    <el-pagination v-else background layout="prev, pager, next" :pager-count="5" :total="total"
      :current-page="page" :page-size="size" :disabled="disabled"
      @update:current-page="navigate" />
    <form v-if="maxPage > 1" class="page-jump" @submit.prevent="jump">
      <label>跳至 <input v-model="jumpValue" class="control" type="text" inputmode="numeric"
        aria-label="跳转页码" :placeholder="String(page)" :disabled="disabled || !total" /> 页</label>
      <button type="submit" class="control" :disabled="disabled || !total">确定</button>
    </form>
  </footer>
</template>

<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'

const props = withDefaults(defineProps<{
  label: string; page: number; total: number; disabled?: boolean; unit?: string
}>(), { unit: '条' })
const size = defineModel<number>('size', { required: true })
const emit = defineEmits<{ change: [page: number] }>()
const jumpValue = ref('')
const maxPage = computed(() => Math.max(1, Math.ceil(props.total / size.value)))

let changingSize = false
function navigate(target: number) {
  if (changingSize || props.disabled || target === props.page) return
  emit('change', target)
}

async function changeSize(next: number) {
  changingSize = true
  size.value = next
  await nextTick()
  changingSize = false
  emit('change', 1)
}

function jump() {
  const target = Number(jumpValue.value)
  if (!/^\d+$/.test(jumpValue.value) || target < 1 || target > maxPage.value) {
    ElMessage.warning(`请输入 1 至 ${maxPage.value} 之间的页码`)
    return
  }
  jumpValue.value = ''
  navigate(target)
}
watch(() => [props.page, props.total, size.value], () => { jumpValue.value = '' })
</script>

<style scoped>
.control { border: 1px solid #bdc9d9; border-radius: .45rem; padding: .25rem .625rem; background-color: white; font-size: .8125rem; }
select.control { appearance: auto; background-image: none; }
.control:disabled { opacity: .48; }

.pagination {
  flex-shrink: 0; color: #526079;
  height: var(--pager-height); display: flex; gap: 1rem; align-items: center;
  padding: 0 .875rem; background: #fcfdff; border-top: 1px solid #e5ebf2;
  font-size: .8125rem; white-space: nowrap; --el-color-primary: #005bbf;
}
.page-summary, .page-jump { display: flex; align-items: center; gap: .625rem; }
.page-summary { margin-right: auto; }
.pagination .control { min-height: 1.875rem; padding-block: .125rem; border-color: #d5dfea; color: #334155; }
.pagination .control:hover { border-color: #8baed4; }
.single-page { color: #64748b; }
.page-jump input { width: 3.25rem; padding-inline: .25rem; text-align: center; }
.pagination :deep(.el-pagination) { --el-pagination-button-bg-color: #f2f5fa; }
.pagination :deep(.el-pagination.is-background :is(button, li)) { border-radius: .4rem; margin: 0 2px; }
@media (max-width: 1040px) {

  .pagination:has(.page-jump) { display: grid; grid-template-columns: 1fr auto; align-content: center; gap: .25rem; padding: 0 .75rem; }
  .pagination :deep(.el-pagination) { grid-column: 1 / -1; grid-row: 2; justify-self: center; }
  .page-summary, .page-jump { gap: .3rem; }
}
@media (max-width: 767px) {

  .pagination {
    position: fixed; z-index: 10; inset: auto 1rem .75rem 1rem;
    border: 1px solid #dce4ec; border-radius: .7rem; background: white;
    box-shadow: 0 0 0 .75rem var(--color-background, #f7fafe);
  }
}
@media (max-width: 400px) {
  .pagination, .pagination:has(.page-jump) { padding-inline: .375rem; font-size: .75rem; gap: .375rem; }
  .pagination .control { padding-inline: .25rem; font-size: .75rem; }
  .page-jump input { width: 2.25rem; }
  .pagination :deep(.el-pagination) { --el-pagination-button-width: 28px; }
  .pagination :deep(.el-pagination.is-background :is(button, li)) { min-width: 28px; margin-inline: 1px; }
}
</style>
