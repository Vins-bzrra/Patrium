import { api } from '@/api/client'
import type { ApiUser } from '@/api/types'

export function login(registrationNumber: string, password: string): Promise<ApiUser> {
  return api.post<ApiUser>('/users/login', { registrationNumber, password })
}

export function logout(): Promise<string> {
  return api.delete<string>('/users/logout')
}

export interface RegisterUserInput {
  name: string
  lastName: string
  registrationNumber: string
  password: string
  userRole: string
  /** Obrigatória para USER. */
  unidadeId?: number | null
  email?: string | null
  telefone?: string | null
}

export function registerUser(data: RegisterUserInput): Promise<void> {
  return api.post<void>('/users/register', data)
}

export function searchUsers(): Promise<ApiUser[]> {
  return api.get<ApiUser[]>('/users/search')
}

export function getUserByRegistration(registration: string): Promise<{ name: string }> {
  return api.get<{ name: string }>(`/users/user?registration=${encodeURIComponent(registration)}`)
}

export function inactivateUser(id: number, texto: string): Promise<string> {
  return api.patch<string>(`/users/${id}/inativar`, { texto })
}

export function resetPassword(idUser: string, newPassword: string): Promise<string> {
  return api.patch<string>('/users/reset-password', { idUser, newPassword })
}

export function setUserUnit(id: number, unidadeId: number | null): Promise<ApiUser> {
  return api.patch<ApiUser>(`/users/${id}/unidade`, { unidadeId })
}

export function getMe(): Promise<ApiUser> {
  return api.get<ApiUser>('/users/me')
}

/** Usuários que podem ser atribuídos a chamados (operadores e administradores ativos). */
export function listResponsibles(): Promise<ApiUser[]> {
  return api.get<ApiUser[]>('/users/responsaveis')
}

export function reactivateUser(id: number, texto = ''): Promise<ApiUser> {
  return api.patch<ApiUser>(`/users/${id}/reativar`, { texto })
}

export interface UpdateProfileInput {
  name: string
  lastName: string
  email: string | null
  telefone: string | null
}

export function updateMe(data: UpdateProfileInput): Promise<ApiUser> {
  return api.patch<ApiUser>('/users/me', data)
}

export function changeMyPassword(senhaAtual: string, novaSenha: string): Promise<void> {
  return api.patch<void>('/users/me/senha', { senhaAtual, novaSenha })
}

export function getPreferences(): Promise<Record<string, unknown> | undefined> {
  return api.get<Record<string, unknown> | undefined>('/users/me/preferencias')
}

export function savePreferences(prefs: object): Promise<void> {
  return api.put<void>('/users/me/preferencias', prefs)
}
