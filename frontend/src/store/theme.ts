import { ref, watchEffect } from 'vue'

const STORAGE_KEY = 'patrium-theme'
type Theme = 'light' | 'dark'

const stored = (localStorage.getItem(STORAGE_KEY) as Theme | null)
const preferred: Theme = stored ?? (window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light')

export const theme = ref<Theme>(preferred)

watchEffect(() => {
  document.documentElement.classList.toggle('dark', theme.value === 'dark')
  localStorage.setItem(STORAGE_KEY, theme.value)
})

export function toggleTheme() {
  theme.value = theme.value === 'dark' ? 'light' : 'dark'
}
