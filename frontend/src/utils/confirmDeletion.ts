import { ElMessageBox } from 'element-plus'

const dialogOptions = {
  type: 'warning',
  cancelButtonText: '取消',
  closeOnClickModal: false,
  autofocus: false,
} as const

async function finalConfirmation(action: string, target: string) {
  await ElMessageBox.confirm(
    `请再次确认${action}${target}。确认后将立即执行。`,
    '二次确认',
    { ...dialogOptions, type: 'error', confirmButtonText: `确认${action}` },
  )
}

export async function confirmDeletion(target: string, details?: string, action = '删除') {
  await ElMessageBox.confirm(
    `将${action}${target}。${details ? '\n\n' + details : ''}`,
    `${action}确认`,
    { ...dialogOptions, confirmButtonText: '继续' },
  )
  await finalConfirmation(action, target)
}

export async function confirmDeletionWithReason(target: string, details: string) {
  const { value } = await ElMessageBox.prompt(
    `将删除${target}。\n\n${details}`,
    '删除确认',
    { ...dialogOptions, inputPlaceholder: '删除原因（选填）', confirmButtonText: '继续' },
  )
  await finalConfirmation('删除', target)
  return value?.trim() || undefined
}
