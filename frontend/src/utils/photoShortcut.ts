const supportedKey = /^(?:CTRL|ENTER|Space|Key[A-Z]|Digit[0-9]|Numpad[0-9]|Numpad(?:Add|Subtract|Multiply|Divide|Decimal|Equal)|F(?:[1-9]|1[0-2])|Backquote|Minus|Equal|BracketLeft|BracketRight|Backslash|Semicolon|Quote|Comma|Period|Slash)$/

export function photoShortcutBaseKey(event: KeyboardEvent) {
  if (event.key === 'Control') return 'CTRL'
  if (event.key === 'Enter') return 'ENTER'
  return event.code
}

export function readPhotoShortcut(event: KeyboardEvent) {
  if (event.isComposing || event.getModifierState('AltGraph')) return undefined
  const key = photoShortcutBaseKey(event)
  if (!supportedKey.test(key)) return undefined
  if (key === 'CTRL') {
    return event.altKey || event.shiftKey || event.metaKey ? undefined : key
  }
  return [
    event.ctrlKey && 'CTRL',
    event.altKey && 'ALT',
    event.shiftKey && 'SHIFT',
    event.metaKey && 'META',
    key,
  ].filter(Boolean).join('+')
}

export function isPhotoShortcutModifier(event: KeyboardEvent) {
  return ['Control', 'Alt', 'Shift', 'Meta', 'AltGraph'].includes(event.key)
}

const labels: Record<string, string> = {
  CTRL: 'Ctrl', ALT: 'Alt', SHIFT: 'Shift', META: 'Command / Win', ENTER: 'Enter', Space: '空格（Space）',
  Backquote: '`', Minus: '-', Equal: '=', BracketLeft: '[', BracketRight: ']',
  Backslash: '\\', Semicolon: ';', Quote: "'", Comma: ',', Period: '.', Slash: '/',
  NumpadAdd: '小键盘 +', NumpadSubtract: '小键盘 -', NumpadMultiply: '小键盘 *',
  NumpadDivide: '小键盘 /', NumpadDecimal: '小键盘 .', NumpadEqual: '小键盘 =',
}

export function formatPhotoShortcut(key: string) {
  return key.split('+').map(part => labels[part] ?? part.replace(/^Numpad/, '小键盘 ').replace(/^(Key|Digit)/, '')).join(' + ')
}
