import type { App, Directive } from 'vue'
import uviewPlus, { setConfig } from 'uview-plus'
import theme from '../styles/ui-theme.module.scss'

// 库输入组件的 aria-label 落在容器上，H5 需要同步给实际输入元素。
const inputLabel: Directive = {
  mounted: syncInputLabel,
  updated: syncInputLabel,
}
function syncInputLabel(element: HTMLElement) {
  // #ifdef H5
  const input = element.querySelector('input, textarea')
  const label = element.getAttribute('aria-label')
  if (input && label) input.setAttribute('aria-label', label)
  // #endif
}

export function setupUi(app: App) {
  app.use(uviewPlus)
  setConfig({
    color: { primary: theme.primary, success: theme.success, warning: theme.warning, error: theme.error, info: theme.secondary },
    props: {
      input: { border: 'none', color: theme.text, fontSize: 14, disabledColor: 'transparent', placeholderStyle: `color: ${theme.secondary}` },
      textarea: { border: 'none', color: theme.text, placeholderStyle: `color: ${theme.secondary}`, disabledColor: 'transparent' },
      search: { bgColor: theme.inputFill, color: theme.text, placeholderColor: theme.secondary, searchIconColor: theme.primary, actionStyle: { color: theme.primary } },
      checkbox: { activeColor: theme.primary, inactiveColor: theme.border, labelColor: theme.text },
      radio: { activeColor: theme.primary, inactiveColor: theme.border, labelColor: theme.text },
      switch: { activeColor: theme.primary, inactiveColor: theme.border },
      numberBox: { color: theme.text, bgColor: theme.surfaceMuted, longPress: false },
      skeleton: { rowsColor: theme.border, titleColor: theme.border },
      tabs: { lineColor: theme.primary, activeStyle: { color: theme.primary } },
    },
  })
  app.directive('input-label', inputLabel)
}
