import type { Directive } from 'vue'
import { useAuthStore } from '@/stores/auth'

export const permissionDirective: Directive<HTMLElement, string | string[]> = {
  mounted(el, binding) {
    updateVisibility(el, binding.value)
  },
  updated(el, binding) {
    updateVisibility(el, binding.value)
  },
}

function updateVisibility(el: HTMLElement, required: string | string[]) {
  const auth = useAuthStore()
  el.style.display = auth.hasPermission(required) ? '' : 'none'
}
