import { ref } from 'vue'

export interface Crumb {
  label: string
  to?: string
}

export const breadcrumbTrail = ref<Crumb[]>([])

export function setBreadcrumb(trail: Crumb[]) {
  breadcrumbTrail.value = trail
}
