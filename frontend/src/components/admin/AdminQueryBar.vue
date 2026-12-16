<template>
  <form class="admin-query" role="search" :aria-label="label" @submit.prevent="emit('search')">
    <label class="admin-query-icon-field admin-query-main" :class="{ 'admin-query-wide': wide }">
      <span class="material-symbols-outlined" aria-hidden="true">{{ icon }}</span>
      <input v-model.trim="keyword" :type="clearable ? 'search' : 'text'" @input="emit('typing', ($event.target as HTMLInputElement).value)" class="admin-query-control" :aria-label="inputLabel"
        :placeholder="placeholder" :maxlength="maxLength" />
    </label>
    <slot />
    <button type="submit" class="admin-query-button admin-query-primary" :disabled="busy">查询</button>
    <button type="button" class="admin-query-button" :disabled="busy" @click="reset">重置</button>
  </form>
</template>

<script setup lang="ts">
withDefaults(defineProps<{ label: string; inputLabel: string; placeholder: string; maxLength?: number; wide?: boolean; clearable?: boolean; busy?: boolean; icon?: string }>(), { icon: 'barcode_reader' })
const keyword = defineModel<string>({ required: true })
const emit = defineEmits<{ search: []; reset: []; typing: [value: string] }>()

function reset() {
  keyword.value = ''
  emit('reset')
}
</script>
