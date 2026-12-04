<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { getParameters, updateParameters, type ApiParametros } from '@/api/admin'
import { pushToast } from '@/composables/useToast'
import PInput from '@/components/ui/PInput.vue'
import PButton from '@/components/ui/PButton.vue'
import PAlert from '@/components/ui/PAlert.vue'

const form = reactive({ empresaNome: '', uploadTamanhoMaxMb: '', uploadMaxImagens: '', emprestimoPrazoDias: '' })
const errors = reactive<Record<string, string>>({})
const loaded = ref(false)
const loadError = ref('')
const saving = ref(false)

function fill(p: ApiParametros) {
  form.empresaNome = p.empresaNome
  form.uploadTamanhoMaxMb = String(p.uploadTamanhoMaxMb)
  form.uploadMaxImagens = String(p.uploadMaxImagens)
  form.emprestimoPrazoDias = String(p.emprestimoPrazoDias)
}

onMounted(async () => {
  try {
    fill(await getParameters())
    loaded.value = true
  } catch (e) {
    loadError.value = e instanceof Error ? e.message : 'Falha ao carregar os parâmetros.'
  }
})

function intIn(value: string, min: number, max: number) {
  const n = Number(value)
  return Number.isInteger(n) && n >= min && n <= max ? n : null
}

async function save() {
  Object.keys(errors).forEach((k) => delete errors[k])
  const empresa = form.empresaNome.trim()
  const tamanho = intIn(form.uploadTamanhoMaxMb, 1, 50)
  const imagens = intIn(form.uploadMaxImagens, 1, 50)
  const prazo = intIn(form.emprestimoPrazoDias, 1, 365)
  if (!empresa) errors.empresaNome = 'Informe o nome da empresa.'
  if (tamanho == null) errors.uploadTamanhoMaxMb = 'Use um número inteiro entre 1 e 50.'
  if (imagens == null) errors.uploadMaxImagens = 'Use um número inteiro entre 1 e 50.'
  if (prazo == null) errors.emprestimoPrazoDias = 'Use um número inteiro entre 1 e 365.'
  if (Object.keys(errors).length) return

  saving.value = true
  try {
    fill(await updateParameters({ empresaNome: empresa, uploadTamanhoMaxMb: tamanho!, uploadMaxImagens: imagens!, emprestimoPrazoDias: prazo! }))
    pushToast('Parâmetros salvos.', { variant: 'success' })
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Falha ao salvar.', { variant: 'error' })
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <PAlert v-if="loadError" variant="error">{{ loadError }}</PAlert>
  <p v-else-if="!loaded" class="params__loading">Carregando parâmetros…</p>
  <form v-else class="params" @submit.prevent="save">
    <fieldset>
      <legend>Termo de transferência</legend>
      <PInput v-model="form.empresaNome" label="Nome da empresa" hint="Aparece no selo de assinatura eletrônica dos termos gerados." :error="errors.empresaNome" />
    </fieldset>
    <fieldset>
      <legend>Envio de termos assinados</legend>
      <div class="params__row">
        <PInput v-model="form.uploadTamanhoMaxMb" type="number" label="Tamanho máximo por arquivo (MB)" hint="Entre 1 e 50." :error="errors.uploadTamanhoMaxMb" />
        <PInput v-model="form.uploadMaxImagens" type="number" label="Máximo de imagens por envio" hint="Entre 1 e 50." :error="errors.uploadMaxImagens" />
      </div>
    </fieldset>
    <fieldset>
      <legend>Empréstimos</legend>
      <PInput v-model="form.emprestimoPrazoDias" type="number" label="Prazo padrão de devolução (dias)" hint="Vale para novos empréstimos; vencidos aparecem nas notificações." :error="errors.emprestimoPrazoDias" />
    </fieldset>
    <div class="params__actions">
      <PButton type="submit" size="sm" :loading="saving">Salvar parâmetros</PButton>
    </div>
  </form>
</template>

<style scoped>
.params__loading { margin: 0; font-size: 13px; color: var(--color-text-muted); }
.params { display: flex; flex-direction: column; gap: 18px; max-width: 640px; }
.params fieldset { border: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 10px; }
.params legend { font-size: 12px; text-transform: uppercase; letter-spacing: 0.04em; color: var(--color-text-muted); margin-bottom: 6px; padding: 0; }
.params__row { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 12px; }
.params__actions { display: flex; justify-content: flex-end; }
</style>
