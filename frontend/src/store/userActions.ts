import { reactive } from 'vue'
import * as usersApi from '@/api/users'
import type { ApiUser } from '@/api/types'
import type { UserRole } from '@/data/enums'
import { formatDateTime } from '@/utils/format'

export interface AppUser {
  id: string
  apiId: number
  name: string
  registration: string
  role: UserRole
  active: boolean
  createdAt: string
  unitId: number | null
  unitName: string | null
}

function mapUser(u: ApiUser): AppUser {
  return {
    id: String(u.id),
    apiId: u.id,
    name: u.lastName ? `${u.name} ${u.lastName}` : u.name,
    registration: u.registrationNumber,
    role: u.userRole,
    active: u.status !== 'INATIVO',
    createdAt: formatDateTime(u.createdAt),
    unitId: u.unidadeId ?? null,
    unitName: u.unidadeNome ?? null,
  }
}

/** Todos os usuários (ativos e inativos) — tela de administração. */
export const appUsers: AppUser[] = reactive([])
/** Operadores/administradores ativos que podem ser atribuídos a chamados. */
export const responsibleUsers: AppUser[] = reactive([])

export async function loadUsers() {
  const data = await usersApi.searchUsers()
  appUsers.splice(0, appUsers.length, ...data.map(mapUser))
}

export async function loadResponsibleUsers() {
  const data = await usersApi.listResponsibles()
  responsibleUsers.splice(0, responsibleUsers.length, ...data.map(mapUser))
}

export function isDuplicateRegistration(registration: string, excludeId?: string): boolean {
  return appUsers.some((u) => u.registration.toLowerCase() === registration.trim().toLowerCase() && u.id !== excludeId)
}

export interface NewUserInput {
  name: string
  lastName?: string
  registration: string
  password: string
  role: UserRole
  unitId?: number | null
}

export async function setUserUnit(user: AppUser, unitId: number | null) {
  Object.assign(user, mapUser(await usersApi.setUserUnit(user.apiId, unitId)))
}

export async function createUser(data: NewUserInput): Promise<void> {
  await usersApi.registerUser({
    name: data.name.trim(),
    lastName: data.lastName?.trim() ?? '',
    registrationNumber: data.registration.trim(),
    password: data.password,
    userRole: data.role,
    unidadeId: data.unitId ?? null,
  })
  await loadUsers()
}

export async function inactivateUser(user: AppUser, reason: string) {
  await usersApi.inactivateUser(user.apiId, reason)
  user.active = false
}

export async function reactivateUser(user: AppUser, reason = '') {
  Object.assign(user, mapUser(await usersApi.reactivateUser(user.apiId, reason)))
}

export async function resetPassword(user: AppUser, newPassword: string) {
  await usersApi.resetPassword(String(user.apiId), newPassword)
}
