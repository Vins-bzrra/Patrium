import { computed } from 'vue'
import { authState } from '@/store/auth'
import type { ApiModulo } from '@/api/types'

export const currentRole = computed(() => authState.user?.role ?? 'USER')

/** Cliente externo (papel USER): só acessa os próprios chamados — abrir, acompanhar e comentar. */
export const isExternal = computed(() => currentRole.value === 'USER')

export function hasModule(module: ApiModulo): boolean {
  return (authState.user?.modules ?? []).includes(module)
}

export type Permission = 'users.manage' | 'users.reset-password'

export function can(permission: Permission): boolean {
  switch (permission) {
    case 'users.manage':
    case 'users.reset-password':
      return currentRole.value === 'ADMIN'
  }
}
