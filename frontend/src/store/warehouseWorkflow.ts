import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { adminOpsApi } from '@/api/adminOps'
import request from '@/api/request'

import { formatPhotoShortcut } from '@/utils/photoShortcut'
const photoShortcutPath = '/admin/ops/config/photo-shortcut'

export const useWarehouseWorkflowStore = defineStore('warehouseWorkflow', () => {
  const packageSignEnabled = ref<boolean | null>(null)

  async function loadPackageSign() {
    const { data } = await adminOpsApi.packageSignSetting()
    packageSignEnabled.value = data.enabled
    return data.enabled
  }

  async function setPackageSign(enabled: boolean) {
    const { data } = await adminOpsApi.updatePackageSignSetting(enabled)
    packageSignEnabled.value = data.enabled
  }

  const photoShortcut = ref<string | null>(null)
  const photoShortcutLabel = computed(() => formatPhotoShortcut(photoShortcut.value || 'CTRL'))
  let pending: Promise<void> | undefined
  let shortcutVersion = 0

  function loadPhotoShortcut() {
    if (pending) return pending
    const version = shortcutVersion
    pending = request.get<unknown, { data: { key: string } }>(photoShortcutPath)
      .then(({ data }) => {
        if (version === shortcutVersion) photoShortcut.value = data.key || 'CTRL'
      })
      .finally(() => { pending = undefined })
    return pending
  }

  async function setPhotoShortcut(key: string) {
    ++shortcutVersion
    const { data } = await request.put<unknown, { data: { key: string } }>(photoShortcutPath, { key })
    ++shortcutVersion
    photoShortcut.value = data.key
  }

  return { packageSignEnabled, loadPackageSign, setPackageSign, photoShortcut, photoShortcutLabel,
    loadPhotoShortcut, setPhotoShortcut }
})
