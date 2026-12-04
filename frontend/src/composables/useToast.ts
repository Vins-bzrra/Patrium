import { reactive } from 'vue'

export type ToastVariant = 'neutral' | 'success' | 'warning' | 'error' | 'info'
export interface ToastItem {
  id: number
  title?: string
  message: string
  variant: ToastVariant
}

let seq = 0
export const toasts = reactive<ToastItem[]>([])

export function pushToast(message: string, options: { title?: string; variant?: ToastVariant; duration?: number } = {}) {
  const id = ++seq
  toasts.push({ id, message, title: options.title, variant: options.variant ?? 'neutral' })
  setTimeout(() => dismissToast(id), options.duration ?? 4000)
  return id
}

export function dismissToast(id: number) {
  const idx = toasts.findIndex((t) => t.id === id)
  if (idx !== -1) toasts.splice(idx, 1)
}
