import { nextTick, watch, onBeforeUnmount, type Ref } from 'vue'

const FOCUSABLE_SELECTOR =
  'a[href], button:not([disabled]), textarea:not([disabled]), input:not([disabled]), select:not([disabled]), [tabindex]:not([tabindex="-1"])'

/**
 * Dá a um modal/drawer teleportado o comportamento mínimo de diálogo acessível:
 * foca o primeiro elemento focável ao abrir, prende o Tab dentro do painel,
 * fecha com Esc e devolve o foco a quem abriu o diálogo ao fechar.
 */
export function useFocusTrap(panelRef: Ref<HTMLElement | null>, isOpen: Ref<boolean>, onClose: () => void) {
  let previouslyFocused: HTMLElement | null = null

  function focusables(): HTMLElement[] {
    const root = panelRef.value
    if (!root) return []
    return Array.from(root.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR)).filter(
      (el) => el.offsetParent !== null,
    )
  }

  function onKeydown(e: KeyboardEvent) {
    if (e.key === 'Escape') {
      e.stopPropagation()
      onClose()
      return
    }
    if (e.key !== 'Tab') return
    const items = focusables()
    if (!items.length) return
    const first = items[0]
    const last = items[items.length - 1]
    if (e.shiftKey && document.activeElement === first) {
      e.preventDefault()
      last.focus()
    } else if (!e.shiftKey && document.activeElement === last) {
      e.preventDefault()
      first.focus()
    }
  }

  watch(isOpen, async (open) => {
    if (open) {
      previouslyFocused = document.activeElement as HTMLElement | null
      await nextTick()
      focusables()[0]?.focus()
      document.addEventListener('keydown', onKeydown, true)
    } else {
      document.removeEventListener('keydown', onKeydown, true)
      previouslyFocused?.focus()
    }
  })

  onBeforeUnmount(() => document.removeEventListener('keydown', onKeydown, true))
}
