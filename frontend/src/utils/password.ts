/** Mesma política do backend (UsersService.validarNovaSenha). */
export const PASSWORD_RULE_MESSAGE = 'Use pelo menos 8 caracteres, com letras e números.'

export function isStrongPassword(p: string): boolean {
  return p.length >= 8 && /[A-Za-z]/.test(p) && /\d/.test(p)
}
