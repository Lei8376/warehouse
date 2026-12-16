<template>
  <fieldset class="space-y-2 rounded-xl bg-surface-container-low p-3">
    <legend class="text-sm font-bold">可访问模块</legend>
    <label v-for="module in companyModules" :key="module.key" class="flex items-start gap-2 text-sm">
      <input v-model="modules" type="checkbox" :value="module.key" :disabled="!canGrant(module.key)" class="mt-1" />
      <span><strong>{{ module.label }}</strong><span class="block text-xs text-outline">{{ module.description }}</span></span>
    </label>
  </fieldset>
</template>

<script setup lang="ts">
import { companyModules, type CompanyModule } from '@/companyAccess'
import { useAuthStore } from '@/store/auth'

const modules = defineModel<CompanyModule[]>({ required: true })
const auth = useAuthStore()
function canGrant(module: CompanyModule) {
  return auth.role === 'ADMIN' || (module !== 'PERSONNEL' && auth.userInfo?.modules?.includes(module) === true)
}
</script>
