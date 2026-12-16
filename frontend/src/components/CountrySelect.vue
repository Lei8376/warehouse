<template>
  <el-select :model-value="modelValue" filterable :filter-method="filterCountries" :loading="loading"
    :aria-label="label" placeholder="搜索国家或地区" class="w-full"
    @update:model-value="selectCountry" @visible-change="resetFilter">
    <el-option v-for="country in filtered" :key="country.dictCode" :label="country.dictName" :value="country.dictCode" />
    <el-option v-if="legacy" :label="modelValue + '（原地址）'" :value="modelValue" />
    <template #empty>
      <p v-if="loadFailed" class="px-3 py-2 text-sm">
        国家列表加载失败。<button type="button" class="text-primary" @click="load">重试</button>
      </p>
      <p v-else class="px-3 py-2 text-sm">{{ countries.length ? '未找到匹配项' : '暂无可选国家或地区' }}</p>
    </template>
  </el-select>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { dictApi, type DictItem } from '@/api/dict'

const props = withDefaults(defineProps<{ label?: string }>(), { label: '国家 / 地区' })
const modelValue = defineModel<string>({ required: true })
const countries = ref<DictItem[]>([])
const keyword = ref('')
const loading = ref(false)
const loadFailed = ref(false)
const filtered = computed(() => countries.value.filter(country =>
  [country.dictName, country.dictNameEn, country.dictCode].some(value => value?.toLowerCase().includes(keyword.value)),
))
const legacy = computed(() => !loading.value && !!modelValue.value &&
  !countries.value.some(country => country.dictCode === modelValue.value))

function filterCountries(query: string) {
  keyword.value = query.trim().toLowerCase()
}

function resetFilter(visible: boolean) {
  if (!visible) keyword.value = ''
}

function selectCountry(value: string) {
  modelValue.value = value
}

async function load() {
  loading.value = true
  loadFailed.value = false
  try {
    const { data } = await dictApi.getByType('COUNTRY')
    countries.value = data
  } catch {
    loadFailed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>
