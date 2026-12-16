import { onBeforeUnmount, onMounted, toRef } from 'vue'
import { photoShortcutBaseKey, readPhotoShortcut } from '@/utils/photoShortcut'
import { useWarehouseWorkflowStore } from '@/store/warehouseWorkflow'

export function usePhotoShortcut(canCapture: () => boolean, capture: () => void) {
  const workflow = useWarehouseWorkflowStore()
  let armed: { shortcut: string; base: string } | undefined

  function reset() {
    armed = undefined
  }

  function isTyping(event: KeyboardEvent, key: string) {
    if (!(event.target instanceof HTMLElement)) return false
    if (event.target instanceof HTMLSelectElement || event.target.closest('[role="combobox"]')) return true
    if (key.includes('+') || key === 'CTRL' || key === 'ENTER' || /^F[0-9]+$/.test(key)) return false
    if (event.target instanceof HTMLInputElement && event.target.type === 'number' && key === 'Space') return false
    return Boolean(event.target.closest('input:not([type=checkbox],[type=radio],[type=button],[type=submit]), textarea, [contenteditable=true]'))
  }

  function consume(event: KeyboardEvent, key: string) {
    if (key === 'CTRL') return
    event.preventDefault()
    event.stopPropagation()
  }

  function onKeyDown(event: KeyboardEvent) {
    const base = photoShortcutBaseKey(event)
    if (event.repeat && armed?.base === base) {
      consume(event, armed.shortcut)
      return
    }
    const shortcut = readPhotoShortcut(event)
    if (event.repeat || !shortcut || shortcut !== (workflow.photoShortcut || 'CTRL')
      || !canCapture() || isTyping(event, shortcut)) {
      reset()
      return
    }
    armed = { shortcut, base }
    consume(event, shortcut)
  }

  function onKeyUp(event: KeyboardEvent) {
    if (!armed || photoShortcutBaseKey(event) !== armed.base) return
    const { shortcut } = armed
    reset()
    consume(event, shortcut)
    if (shortcut === (workflow.photoShortcut || 'CTRL') && !event.isComposing && canCapture()) capture()
  }

  onMounted(() => {
    void workflow.loadPhotoShortcut().catch(() => {})
    window.addEventListener('keydown', onKeyDown, true)
    window.addEventListener('keyup', onKeyUp, true)
    window.addEventListener('blur', reset)
  })

  onBeforeUnmount(() => {
    window.removeEventListener('keydown', onKeyDown, true)
    window.removeEventListener('keyup', onKeyUp, true)
    window.removeEventListener('blur', reset)
  })

  return toRef(workflow, 'photoShortcutLabel')
}
