<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getPermissions, updateRolePermissions, type ApiMatrizPermissoes, type ApiPermissaoPapel, type ApiModuloInfo } from '@/api/admin'
import { USER_ROLE_LABELS } from '@/data/enums'
import { pushToast } from '@/composables/useToast'
import PSwitch from '@/components/ui/PSwitch.vue'
import PAlert from '@/components/ui/PAlert.vue'

const matrix = ref<ApiMatrizPermissoes | null>(null)
const saving = ref('')
const error = ref('')

const ROLE_NOTES: Record<string, string> = {
  ADMIN: 'Acesso total fixo, incluindo Administração.',
  OPERATOR: 'Equipe interna.',
  USER: 'Cliente externo: só pode ter acesso a Chamados (abrir, acompanhar e comentar os próprios).',
}

onMounted(async () => {
  try {
    matrix.value = await getPermissions()
  } catch (e) {
    error.value = e instanceof Error ? e.message : 'Falha ao carregar as permissões.'
  }
})

function editable(role: ApiPermissaoPapel, module: ApiModuloInfo) {
  return role.modulosEditaveis.includes(module.codigo)
}

async function toggle(role: ApiPermissaoPapel, module: ApiModuloInfo, value: boolean) {
  const key = `${role.papel}-${module.codigo}`
  saving.value = key
  try {
    matrix.value = await updateRolePermissions(role.papel, { [module.codigo]: value })
    pushToast(`${module.nome} ${value ? 'habilitado' : 'desabilitado'} para ${USER_ROLE_LABELS[role.papel]}.`, {
      variant: 'success',
      title: 'Permissões atualizadas',
    })
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Falha ao salvar.', { variant: 'error' })
  } finally {
    saving.value = ''
  }
}
</script>

<template>
  <div class="perm">
    <PAlert v-if="error" variant="error">{{ error }}</PAlert>
    <p v-else-if="!matrix" class="perm__loading">Carregando permissões…</p>
    <template v-else>
      <PAlert variant="info">
        As alterações valem imediatamente. Usuários já logados passam a ver o menu atualizado ao recarregar a página.
      </PAlert>
      <div class="perm__table-wrap">
        <table class="perm__table">
          <thead>
            <tr>
              <th>Módulo</th>
              <th v-for="role in matrix.papeis" :key="role.papel">{{ USER_ROLE_LABELS[role.papel] }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="m in matrix.modulos" :key="m.codigo">
              <td>
                <strong>{{ m.nome }}</strong>
                <span>{{ m.descricao }}</span>
              </td>
              <td v-for="role in matrix.papeis" :key="role.papel" class="perm__cell">
                <PSwitch
                  :model-value="role.modulos[m.codigo]"
                  :disabled="!editable(role, m) || saving === `${role.papel}-${m.codigo}`"
                  :title="editable(role, m) ? '' : ROLE_NOTES[role.papel]"
                  @update:model-value="(v: boolean) => toggle(role, m, v)"
                />
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <ul class="perm__notes">
        <li v-for="role in matrix.papeis" :key="role.papel"><strong>{{ USER_ROLE_LABELS[role.papel] }}:</strong> {{ ROLE_NOTES[role.papel] }}</li>
      </ul>
    </template>
  </div>
</template>

<style scoped>
.perm { display: flex; flex-direction: column; gap: 14px; }
.perm__loading { margin: 0; font-size: 13px; color: var(--color-text-muted); }
.perm__table-wrap { overflow-x: auto; }
.perm__table { width: 100%; border-collapse: collapse; font-size: 13px; }
.perm__table th { text-align: left; font-size: 11.5px; text-transform: uppercase; letter-spacing: 0.03em; color: var(--color-text-muted); padding: 8px 10px; border-bottom: 1px solid var(--color-border); white-space: nowrap; }
.perm__table td { padding: 10px; border-bottom: 1px solid var(--color-border); vertical-align: middle; }
.perm__table tr:last-child td { border-bottom: none; }
.perm__table td:first-child { display: flex; flex-direction: column; gap: 2px; min-width: 220px; }
.perm__table td:first-child strong { color: var(--color-text-primary); font-weight: 500; }
.perm__table td:first-child span { font-size: 12px; color: var(--color-text-secondary); }
.perm__cell { width: 120px; }
.perm__notes { margin: 0; padding-left: 18px; font-size: 12px; color: var(--color-text-secondary); display: flex; flex-direction: column; gap: 4px; }
</style>
