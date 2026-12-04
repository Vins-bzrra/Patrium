<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { items, loadItems } from '@/store/inventoryActions'
import { units, locations } from '@/store/orgCache'
import { createTransfer, type SubstitutionPairInput, type TransferItemRef } from '@/store/transferActions'
import { pushToast } from '@/composables/useToast'
import type { ApiTipoTransferencia } from '@/api/types'
import PDrawer from '@/components/ui/PDrawer.vue'
import PButton from '@/components/ui/PButton.vue'
import PCombobox from '@/components/ui/PCombobox.vue'
import PSelect from '@/components/ui/PSelect.vue'
import PIconButton from '@/components/ui/PIconButton.vue'
import PEmptyState from '@/components/ui/PEmptyState.vue'
import AppIcon from '@/components/icons/AppIcon.vue'

/** Com ticketApiId, a transferência é aberta a partir desse chamado. Com ticketItemId
 * (patrimônio), o item do chamado já entra pré-selecionado para o usuário não precisar buscá-lo.
 * tipoSugerido vem do chamado (ex.: SUBSTITUICAO para um chamado de substituição de bem). */
const props = defineProps<{ open: boolean; ticketApiId?: number | null; ticketItemId?: string | null; tipoSugerido?: ApiTipoTransferencia }>()
const emit = defineEmits<{ close: []; created: [id: string] }>()

const TIPOS: { value: ApiTipoTransferencia; label: string }[] = [
  { value: 'ENTRE_UNIDADES', label: 'Entre unidades' },
  { value: 'INTERNA', label: 'Dentro da mesma unidade' },
  { value: 'SUBSTITUICAO', label: 'Substituição de bem' },
  { value: 'ENTREGA', label: 'Entrega do depósito ao setor' },
  { value: 'RECOLHIMENTO', label: 'Recolhimento ao depósito' },
  { value: 'MANUTENCAO_ENVIO', label: 'Envio para manutenção' },
  { value: 'MANUTENCAO_RETORNO', label: 'Retorno da manutenção' },
]

const tipo = ref<ApiTipoTransferencia>('ENTRE_UNIDADES')
const destination = ref('')
const destinationLocation = ref('')
const picked = reactive<TransferItemRef[]>([])
const comboValue = ref('')
const errors = reactive<Record<string, string>>({})

/** Par de substituição em edição: item que sai (e para onde vai), item que entra. */
interface PairDraft {
  entra: string
  sai: string
  saiUnit: string
  saiLocation: string
}
const pairs = reactive<PairDraft[]>([])

const isSubstituicao = computed(() => tipo.value === 'SUBSTITUICAO')

const unitOptions = computed(() => units.filter((u) => u.active).map((u) => u.name))

// Localizações pertencem a uma unidade; só faz sentido oferecer as que são da unidade escolhida.
function locationsOf(unitName: string) {
  const unit = units.find((u) => u.name === unitName)
  if (!unit) return []
  return locations.filter((l) => l.active && l.unitId === unit.id).map((l) => ({ label: l.name, value: l.name }))
}

const locationOptions = computed(() => locationsOf(destination.value))

watch(destination, () => {
  if (!locationOptions.value.some((o) => o.value === destinationLocation.value)) destinationLocation.value = ''
})

const availableOptions = computed(() =>
  items
    .filter((i) => i.status !== 'BAIXADO')
    .filter((i) => !picked.some((p) => p.itemId === i.id))
    .map((i) => ({ label: `${i.brand} ${i.model} — Patrimônio ${i.id} (${i.unit})`, value: i.id, search: i.description })),
)

/** Itens que podem ser escolhidos num par: não baixados e ainda não usados em outro lugar da substituição. */
function pairItemOptions(current: string) {
  const usados = new Set(pairs.flatMap((p) => [p.entra, p.sai]).filter((v) => v && v !== current))
  return items
    .filter((i) => i.status !== 'BAIXADO' && !usados.has(i.id))
    .map((i) => ({ label: `${i.brand} ${i.model} — Patrimônio ${i.id} (${i.unit})`, value: i.id, search: i.description }))
}

function toRef(item: (typeof items)[number]): TransferItemRef {
  return { itemId: item.id, itemDescription: item.description, itemLabel: `${item.brand} ${item.model}`.trim() || item.description, origin: item.unit }
}

function pickTicketItem() {
  if (!props.ticketItemId || picked.some((p) => p.itemId === props.ticketItemId)) return
  const item = items.find((i) => i.id === props.ticketItemId && i.status !== 'BAIXADO')
  if (!item) return
  if (isSubstituicao.value) {
    if (!pairs.some((p) => p.sai === item.id)) pairs.push({ entra: '', sai: item.id, saiUnit: '', saiLocation: '' })
  } else {
    picked.push(toRef(item))
  }
}

// A lista de itens alimenta a busca do formulário; carrega ao abrir se ainda não estiver em memória.
// Ao abrir a partir de um chamado, o tipo sugerido e o item do chamado já entram preenchidos.
watch(
  () => props.open,
  async (isOpen) => {
    if (!isOpen) return
    if (props.tipoSugerido) tipo.value = props.tipoSugerido
    if (!items.length) await loadItems().catch(() => {})
    pickTicketItem()
    if (isSubstituicao.value && !pairs.length) pairs.push({ entra: '', sai: '', saiUnit: '', saiLocation: '' })
  },
  { immediate: true },
)

watch(comboValue, (val) => {
  if (!val) return
  const item = items.find((i) => i.id === val)
  if (item) picked.push(toRef(item))
  comboValue.value = ''
})

watch(tipo, (novo) => {
  if (novo === 'SUBSTITUICAO' && !pairs.length) pairs.push({ entra: '', sai: '', saiUnit: '', saiLocation: '' })
})

function removeItem(itemId: string) {
  const idx = picked.findIndex((p) => p.itemId === itemId)
  if (idx !== -1) picked.splice(idx, 1)
}

function addPair() {
  pairs.push({ entra: '', sai: '', saiUnit: '', saiLocation: '' })
}

function removePair(index: number) {
  pairs.splice(index, 1)
}

function reset() {
  tipo.value = 'ENTRE_UNIDADES'
  destination.value = ''
  destinationLocation.value = ''
  picked.splice(0, picked.length)
  pairs.splice(0, pairs.length)
  comboValue.value = ''
  Object.keys(errors).forEach((k) => delete errors[k])
}

function validate(): boolean {
  const next: Record<string, string> = {}
  if (isSubstituicao.value) {
    if (!destination.value) next.destination = 'Selecione a unidade do setor que recebe os itens novos.'
    if (!pairs.length) next.pairs = 'Adicione ao menos um par de substituição.'
    if (pairs.some((p) => !p.entra || !p.sai)) next.pairs = 'Cada par precisa de um item que sai e um item que entra.'
    else if (pairs.some((p) => !p.saiUnit)) next.pairs = 'Informe para onde vai cada item que sai do setor.'
    else if (new Set(pairs.flatMap((p) => [p.entra, p.sai])).size !== pairs.length * 2) {
      next.pairs = 'O mesmo item não pode aparecer em mais de um lugar da substituição.'
    }
  } else {
    if (!destination.value) next.destination = 'Selecione a unidade de destino.'
    if (!picked.length) next.items = 'Adicione ao menos um item.'
    if (tipo.value === 'ENTRE_UNIDADES' && destination.value && picked.some((p) => p.origin === destination.value)) {
      next.items = 'Remova itens que já pertencem à unidade de destino selecionada.'
    }
  }
  Object.keys(errors).forEach((k) => delete errors[k])
  Object.assign(errors, next)
  return Object.keys(next).length === 0
}

function apiIdOf(itemId: string): number | undefined {
  return items.find((i) => i.id === itemId)?.apiId
}

async function submit() {
  if (!validate()) {
    pushToast('Corrija os campos destacados antes de continuar.', { variant: 'error' })
    return
  }
  const substitutions: SubstitutionPairInput[] | undefined = isSubstituicao.value
    ? pairs.map((p) => ({
        entraItemApiId: apiIdOf(p.entra)!,
        saiItemApiId: apiIdOf(p.sai)!,
        saiUnitName: p.saiUnit,
        saiLocationName: p.saiLocation || undefined,
      }))
    : undefined
  const itemApiIds = isSubstituicao.value
    ? []
    : picked.map((p) => apiIdOf(p.itemId)).filter((id): id is number => id != null)
  const id = await createTransfer({
    tipo: tipo.value,
    itemApiIds,
    substitutions,
    destinationUnitName: destination.value,
    destinationLocationName: destinationLocation.value,
    ticketApiId: props.ticketApiId,
  })
  pushToast(`Transferência ${id} solicitada para ${destination.value}.`, { variant: 'success', title: 'Transferência solicitada' })
  emit('created', id)
  reset()
  emit('close')
}

function close() {
  reset()
  emit('close')
}
</script>

<template>
  <PDrawer :open="props.open" :title="props.ticketApiId ? `Nova transferência — chamado #${props.ticketApiId}` : 'Nova transferência'" width="480px" @close="close">
    <div class="tform">
      <PSelect label="Tipo de transferência" :options="TIPOS" v-model="tipo" />

      <template v-if="isSubstituicao">
        <p class="tform__hint">Cada par troca um item do setor por outro. O termo do setor mostra qual item entrou no lugar de qual.</p>

        <div class="tform__pairs">
          <span class="tform__items-label">Pares de substituição ({{ pairs.length }})</span>
          <p v-if="errors.pairs" class="tform__error">{{ errors.pairs }}</p>
          <div v-for="(p, i) in pairs" :key="i" class="tform__pair">
            <div class="tform__pair-head">
              <strong>Par {{ i + 1 }}</strong>
              <PIconButton label="Remover par" variant="ghost" size="sm" @click="removePair(i)">
                <AppIcon name="close" :size="13" />
              </PIconButton>
            </div>
            <PCombobox label="Item que sai do setor" placeholder="Buscar item defeituoso ou substituído..." :options="pairItemOptions(p.sai)" v-model="p.sai" />
            <PSelect label="Destino do item que sai" placeholder="Selecione a unidade" :options="unitOptions.map((u) => ({ label: u, value: u }))" v-model="p.saiUnit" />
            <PSelect
              label="Localização do item que sai (opcional)"
              :placeholder="p.saiUnit ? 'Manter sem localização' : 'Selecione a unidade primeiro'"
              :disabled="!p.saiUnit"
              :options="locationsOf(p.saiUnit)"
              v-model="p.saiLocation"
            />
            <PCombobox label="Item que entra no setor" placeholder="Buscar item substituto..." :options="pairItemOptions(p.entra)" v-model="p.entra" />
          </div>
          <PButton variant="secondary" size="sm" @click="addPair">Adicionar par</PButton>
        </div>

        <PCombobox
          label="Unidade do setor que recebe os itens novos"
          placeholder="Buscar unidade..."
          :options="unitOptions.map((u) => ({ label: u, value: u }))"
          v-model="destination"
          :error="errors.destination"
        />
        <PCombobox
          label="Localização de destino (opcional)"
          :placeholder="destination ? 'Buscar localização ou manter a atual...' : 'Selecione a unidade primeiro'"
          :disabled="!destination"
          :options="locationOptions"
          v-model="destinationLocation"
        />
      </template>

      <template v-else>
        <PCombobox
          label="Unidade de destino"
          placeholder="Buscar unidade..."
          :options="unitOptions.map((u) => ({ label: u, value: u }))"
          v-model="destination"
          :error="errors.destination"
        />
        <PCombobox
          label="Localização de destino (opcional)"
          :placeholder="destination ? 'Buscar localização ou manter a atual...' : 'Selecione a unidade de destino primeiro'"
          :disabled="!destination"
          :options="locationOptions"
          v-model="destinationLocation"
        />

        <PCombobox label="Adicionar item" placeholder="Buscar por patrimônio, marca, modelo ou nome..." :options="availableOptions" v-model="comboValue" />

        <div class="tform__items">
          <span class="tform__items-label">Itens nesta transferência ({{ picked.length }})</span>
          <p v-if="errors.items" class="tform__error">{{ errors.items }}</p>
          <ul v-if="picked.length" class="tform__list">
            <li v-for="p in picked" :key="p.itemId" class="tform__row">
              <div>
                <strong>{{ p.itemLabel }}</strong>
                <span>Patrimônio {{ p.itemId }} · Origem: {{ p.origin }}</span>
              </div>
              <PIconButton label="Remover" variant="ghost" size="sm" @click="removeItem(p.itemId)">
                <AppIcon name="close" :size="13" />
              </PIconButton>
            </li>
          </ul>
          <PEmptyState v-else title="Nenhum item adicionado" description="Use o campo acima para buscar e adicionar itens, mesmo de unidades diferentes." />
        </div>
      </template>
    </div>

    <template #footer>
      <PButton variant="secondary" size="sm" @click="close">Cancelar</PButton>
      <PButton size="sm" @click="submit">Solicitar transferência</PButton>
    </template>
  </PDrawer>
</template>

<style scoped>
.tform { display: flex; flex-direction: column; gap: 16px; }
.tform__hint { margin: 0; font-size: 12px; color: var(--color-text-muted); }
.tform__pairs { display: flex; flex-direction: column; gap: 12px; }
.tform__pair { display: flex; flex-direction: column; gap: 10px; padding: 12px; border: 1px solid var(--color-border); border-radius: var(--radius-sm); }
.tform__pair-head { display: flex; align-items: center; justify-content: space-between; }
.tform__pair-head strong { font-size: 13px; color: var(--color-text-primary); }
.tform__items { display: flex; flex-direction: column; gap: 8px; }
.tform__items-label { font-size: 12.5px; font-weight: 500; color: var(--color-text-secondary); }
.tform__error { margin: 0; font-size: 12px; color: var(--color-error-500); }
.tform__list { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 6px; }
.tform__row {
  display: flex; align-items: center; justify-content: space-between; gap: 8px;
  padding: 8px 10px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
}
.tform__row div { display: flex; flex-direction: column; min-width: 0; }
.tform__row strong { font-size: 13px; color: var(--color-text-primary); }
.tform__row span { font-size: 11.5px; color: var(--color-text-muted); }
</style>
