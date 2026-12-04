<script setup lang="ts">
import { computed, ref, useTemplateRef } from 'vue'
import type { ApiParteTermo } from '@/api/types'
import { TRANSFER_PART_LABELS } from '@/data/enums'
import { exigidasPorTipo } from '@/store/transferActions'
import type { TransferDocument, TransferRecord } from '@/store/transferActions'
import { generateDocument, uploadDocument, signDocument, openTransferDocument } from '@/store/transferActions'
import { pushToast } from '@/composables/useToast'
import PButton from '@/components/ui/PButton.vue'
import PBadge from '@/components/ui/PBadge.vue'
import PAlert from '@/components/ui/PAlert.vue'
import PModal from '@/components/ui/PModal.vue'
import PInput from '@/components/ui/PInput.vue'

const props = defineProps<{ transfer: TransferRecord }>()

const busy = ref<'' | 'gerar' | 'upload' | 'assinar' | 'ver'>('')
const fileInput = useTemplateRef<HTMLInputElement>('fileInput')
/** Parte cujo termo receberá o upload escolhido. */
const uploadPart = ref<ApiParteTermo>('RECEBEDOR_ENTREGA')
const signOpen = ref(false)
const signPart = ref<ApiParteTermo>('RECEBEDOR_ENTREGA')
// Credenciais de quem está recebendo — não as de quem está logado operando esta tela.
// São conferidas no backend no momento de assinar, para a assinatura não poder ser
// aplicada em nome de outra pessoa.
const signerRegistration = ref('')
const signerPassword = ref('')

const editable = computed(() => props.transfer.status === 'APROVADA' || props.transfer.status === 'EM_TRANSITO')
/** Termos que a transferência exige; transferência interna não exige termo por padrão. */
const requiredParts = computed<ApiParteTermo[]>(() => exigidasPorTipo(props.transfer.tipo))
const docs = computed(() => props.transfer.documents)

function docOf(part: ApiParteTermo): TransferDocument | undefined {
  return docs.value.find((d) => d.part === part)
}

function canSign(d: TransferDocument | undefined): boolean {
  return !!d && props.transfer.status === 'EM_TRANSITO' && d.origin === 'GERADO' && !d.signed
}

/** Enquanto houver termo que falta assinar ou anexar, o recebimento não pode ser confirmado. */
const pendingParts = computed(() => requiredParts.value.filter((p) => !docOf(p)?.ready))
const pendingLabels = computed(() => pendingParts.value.map((p) => TRANSFER_PART_LABELS[p].toLowerCase()).join(', '))

async function run(kind: typeof busy.value, fn: () => Promise<void>, success: string) {
  busy.value = kind
  try {
    await fn()
    if (success) pushToast(success, { variant: 'success' })
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Falha na operação.', { variant: 'error' })
  } finally {
    busy.value = ''
  }
}

function onGenerate() {
  const existente = docs.value.some((d) => d.signed)
  if (existente && !confirm('Algum termo já está assinado. Gerar de novo descarta as assinaturas. Continuar?')) return
  run('gerar', () => generateDocument(props.transfer), 'Termos de transferência gerados.')
}

function pickFiles(part: ApiParteTermo) {
  uploadPart.value = part
  fileInput.value?.click()
}

function onFiles(e: Event) {
  const input = e.target as HTMLInputElement
  const files = Array.from(input.files ?? [])
  input.value = ''
  if (!files.length) return
  const pdfs = files.filter((f) => f.type === 'application/pdf')
  const jpegs = files.filter((f) => f.type === 'image/jpeg')
  if ((pdfs.length === 1 && files.length > 1) || pdfs.length > 1 || pdfs.length + jpegs.length !== files.length) {
    pushToast('Envie um único PDF ou apenas imagens JPG/JPEG.', { variant: 'error' })
    return
  }
  run('upload', () => uploadDocument(props.transfer, files, uploadPart.value), `${TRANSFER_PART_LABELS[uploadPart.value]} assinado anexado.`)
}

function openSign(part: ApiParteTermo) {
  signPart.value = part
  signOpen.value = true
  signerRegistration.value = ''
  signerPassword.value = ''
}

function onSign() {
  if (!signerRegistration.value.trim() || !signerPassword.value) {
    pushToast('Informe a matrícula e a senha de quem está recebendo.', { variant: 'warning' })
    return
  }
  run('assinar', async () => {
    await signDocument(props.transfer, { matricula: signerRegistration.value.trim(), senha: signerPassword.value }, signPart.value)
    signOpen.value = false
  }, `${TRANSFER_PART_LABELS[signPart.value]} assinado.`)
}

function onView(part: ApiParteTermo) {
  run('ver', () => openTransferDocument(props.transfer.apiId, part), '')
}

const PART_HINT: Record<ApiParteTermo, string> = {
  RECEBEDOR_ENTREGA: 'Itens que entram no setor. Assinado por quem recebe no setor.',
  RECEBEDOR_RECOLHIMENTO: 'Itens que saem do setor. Assinado por quem recebe no depósito ou na manutenção.',
}
</script>

<template>
  <div class="tdoc">
    <PAlert v-if="transfer.status === 'SOLICITADA'" variant="info">
      Os termos poderão ser gerados ou anexados após a aprovação. Eles são obrigatórios para confirmar o recebimento.
    </PAlert>

    <PAlert v-else-if="!requiredParts.length && !docs.length" variant="info">
      Transferência interna não exige termo de transferência por padrão.
    </PAlert>

    <template v-else-if="!docs.length">
      <PAlert v-if="editable" variant="warning" title="Termo de transferência pendente">
        O recebimento só pode ser confirmado com os termos anexados. Gere os termos digitais (assinados eletronicamente pela empresa e,
        depois, por quem recebe) ou envie os termos já assinados em papel.
      </PAlert>
      <p v-else class="tdoc__empty">Esta transferência não possui termo de transferência.</p>

      <div v-if="editable" class="tdoc__options">
        <button class="tdoc__option" :disabled="!!busy" @click="onGenerate">
          <strong>Gerar termos digitais</strong>
          <span>{{ requiredParts.length > 1 ? 'Um termo para quem recebe os itens novos e outro para os recolhidos.' : 'PDF gerado pela aplicação, assinado na tela por quem recebe.' }}</span>
        </button>
        <button v-for="part in requiredParts" :key="part" class="tdoc__option" :disabled="!!busy" @click="pickFiles(part)">
          <strong>Enviar {{ TRANSFER_PART_LABELS[part].toLowerCase() }} assinado</strong>
          <span>Um PDF ou fotos/digitalizações em JPG/JPEG (várias páginas).</span>
        </button>
      </div>
    </template>

    <template v-else>
      <div v-for="d in docs" :key="d.part" class="tdoc__card">
        <div class="tdoc__head">
          <div>
            <strong class="tdoc__name">{{ TRANSFER_PART_LABELS[d.part] }}</strong>
            <span class="tdoc__meta">{{ PART_HINT[d.part] }}</span>
            <span class="tdoc__meta">{{ d.fileName }} · {{ d.origin === 'GERADO' ? 'Gerado' : 'Enviado' }} por {{ d.createdBy }} em {{ d.createdAt }}</span>
          </div>
          <div class="tdoc__badges">
            <PBadge :variant="d.origin === 'GERADO' ? 'primary' : 'info'">{{ d.origin === 'GERADO' ? 'Termo digital' : 'Termo digitalizado' }}</PBadge>
            <PBadge v-if="d.origin === 'GERADO'" :variant="d.signed ? 'success' : 'warning'">{{ d.signed ? 'Assinado' : 'Aguardando assinatura' }}</PBadge>
            <PBadge v-if="d.signedByInternal" variant="info">Usuário interno</PBadge>
          </div>
        </div>
        <p v-if="d.signed" class="tdoc__meta">Assinado por {{ d.signedBy }} em {{ d.signedAt }}</p>
        <p v-if="d.hashSha256" class="tdoc__meta tdoc__hash">Selo de integridade (SHA-256): {{ d.hashSha256 }}</p>

        <div class="tdoc__actions">
          <PButton size="sm" variant="secondary" :loading="busy === 'ver'" @click="onView(d.part)">Visualizar PDF</PButton>
          <PButton v-if="canSign(d)" size="sm" :disabled="!!busy" @click="openSign(d.part)">Assinar {{ TRANSFER_PART_LABELS[d.part].toLowerCase() }}</PButton>
          <PButton v-if="editable" size="sm" variant="ghost" :loading="busy === 'upload'" :disabled="!!busy" @click="pickFiles(d.part)">Substituir por termo assinado</PButton>
          <PButton v-if="editable && d.part === 'RECEBEDOR_ENTREGA'" size="sm" variant="ghost" :loading="busy === 'gerar'" :disabled="!!busy" @click="onGenerate">Gerar novamente</PButton>
        </div>
      </div>

      <PAlert v-if="pendingParts.length && transfer.status === 'EM_TRANSITO'" variant="warning">
        Faltam termos para liberar a confirmação do recebimento: {{ pendingLabels }}.
      </PAlert>
    </template>

    <input ref="fileInput" type="file" accept="application/pdf,image/jpeg,.pdf,.jpg,.jpeg" multiple hidden @change="onFiles" />

    <PModal :open="signOpen" :title="`Assinar ${TRANSFER_PART_LABELS[signPart].toLowerCase()}`" size="md" @close="signOpen = false">
      <p class="tdoc__declaration">
        Quem está recebendo os itens listados na transferência {{ transfer.id }}
        {{ signPart === 'RECEBEDOR_ENTREGA' ? `, com destino a ${transfer.destination},` : ', que saem do setor,' }}
        deve se identificar abaixo. A assinatura fica vinculada à matrícula informada, não a quem está operando esta tela.
      </p>
      <div class="tdoc__signer">
        <PInput v-model="signerRegistration" label="Matrícula de quem recebe" placeholder="Ex.: op001" autocomplete="off" />
        <PInput v-model="signerPassword" type="password" label="Senha" autocomplete="off" />
      </div>
      <template #footer>
        <PButton variant="secondary" size="sm" @click="signOpen = false">Cancelar</PButton>
        <PButton size="sm" :loading="busy === 'assinar'" @click="onSign">Assinar</PButton>
      </template>
    </PModal>
  </div>
</template>

<style scoped>
.tdoc { display: flex; flex-direction: column; gap: 14px; }
.tdoc__empty { margin: 0; font-size: 13px; color: var(--color-text-secondary); }

.tdoc__options { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 10px; }
.tdoc__option {
  display: flex; flex-direction: column; gap: 4px; text-align: left;
  padding: 14px; cursor: pointer; font-family: var(--font-sans);
  background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md);
}
.tdoc__option:hover:not(:disabled) { border-color: var(--color-primary-400); }
.tdoc__option:disabled { opacity: 0.6; cursor: default; }
.tdoc__option strong { font-size: 13.5px; color: var(--color-text-primary); }
.tdoc__option span { font-size: 12px; color: var(--color-text-secondary); }

.tdoc__card { display: flex; flex-direction: column; gap: 10px; padding: 14px; border: 1px solid var(--color-border); border-radius: var(--radius-md); }
.tdoc__head { display: flex; justify-content: space-between; gap: 10px; flex-wrap: wrap; }
.tdoc__head > div:first-child { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.tdoc__name { font-size: 13.5px; color: var(--color-text-primary); font-family: var(--font-mono); word-break: break-all; }
.tdoc__meta { margin: 0; font-size: 12px; color: var(--color-text-secondary); }
.tdoc__badges { display: flex; gap: 6px; align-items: flex-start; flex-wrap: wrap; }
.tdoc__actions { display: flex; gap: 8px; flex-wrap: wrap; }

.tdoc__declaration { margin: 0 0 12px; font-size: 13px; color: var(--color-text-secondary); line-height: 1.5; }
.tdoc__signer { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-bottom: 14px; }
.tdoc__hash { font-family: var(--font-mono); word-break: break-all; }
</style>
