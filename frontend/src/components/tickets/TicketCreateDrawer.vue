<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { TICKET_CATEGORY_LABELS, type TicketCategory, type TicketPriority } from '@/data/enums'
import type { ApiItem } from '@/api/types'
import { units, loadUnits } from '@/store/orgCache'
import { createTicket } from '@/store/ticketActions'
import { authState } from '@/store/auth'
import { isExternal } from '@/store/permissions'
import { pushToast } from '@/composables/useToast'
import PDrawer from '@/components/ui/PDrawer.vue'
import PButton from '@/components/ui/PButton.vue'
import PInput from '@/components/ui/PInput.vue'
import PSelect from '@/components/ui/PSelect.vue'
import PAlert from '@/components/ui/PAlert.vue'
import AppIcon from '@/components/icons/AppIcon.vue'
import TicketItemPicker from '@/components/tickets/TicketItemPicker.vue'

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{ close: []; created: [id: string] }>()

const TITLE_MAX = 120
const DESCRIPTION_MAX = 1000

interface CategoryOption {
  value: TicketCategory
  icon: string
  hint: string
  /** Recomenda (sem obrigar) informar o item. */
  asksItem: boolean
  placeholder: string
  /** Fluxos internos que não fazem sentido para o cliente externo. */
  internalOnly?: boolean
}

const CATEGORIES: CategoryOption[] = [
  { value: 'MANUTENCAO', icon: 'settings', hint: 'Equipamento com defeito ou precisando de reparo', asksItem: true, placeholder: 'Ex.: o notebook não liga desde ontem; já tentei outra tomada e o carregador acende.' },
  { value: 'INCIDENTE', icon: 'flag', hint: 'Algo parou de funcionar ou causou um problema', asksItem: true, placeholder: 'Ex.: o monitor apagou durante o uso e começou a cheirar a queimado.' },
  { value: 'SOLICITACAO', icon: 'comment', hint: 'Pedido de equipamento, acesso ou serviço', asksItem: false, placeholder: 'Ex.: precisamos de mais duas cadeiras para a sala de reuniões a partir de segunda.' },
  { value: 'SUBSTITUICAO', icon: 'transfer', hint: 'Trocar um bem do seu setor por outro', asksItem: true, placeholder: 'Ex.: o monitor da mesa 12 apagou de vez; preciso de um substituto.' },
  { value: 'DEVOLUCAO', icon: 'history', hint: 'Devolver um item à empresa', asksItem: true, placeholder: 'Ex.: o projetor não é mais usado e pode ser recolhido; está na recepção.' },
  { value: 'PERDA', icon: 'search', hint: 'Item perdido, furtado ou extraviado', asksItem: true, placeholder: 'Ex.: o notebook não foi encontrado após a mudança de sala; última vez visto em 10/11.' },
  { value: 'TRANSFERENCIA', icon: 'transfer', hint: 'Mover itens entre unidades', asksItem: true, placeholder: 'Ex.: transferir os monitores da Sala 101 para o almoxarifado.', internalOnly: true },
  { value: 'INVENTARIO', icon: 'inventory', hint: 'Contagem ou conferência de itens', asksItem: false, placeholder: 'Ex.: conferência anual dos itens da Secretaria de Educação.', internalOnly: true },
  { value: 'OUTROS', icon: 'ticket', hint: 'Qualquer outro assunto', asksItem: false, placeholder: 'Descreva o que você precisa com o máximo de detalhes.' },
]

const PRIORITIES: { value: TicketPriority; label: string; hint: string }[] = [
  { value: 'BAIXA', label: 'Baixa', hint: 'Pode esperar alguns dias' },
  { value: 'MEDIA', label: 'Média', hint: 'Atrapalha, mas há alternativa' },
  { value: 'ALTA', label: 'Alta', hint: 'Impede parte do trabalho' },
  { value: 'CRITICA', label: 'Crítica', hint: 'Trabalho parado ou risco' },
]

const categories = computed(() => CATEGORIES.filter((c) => !isExternal.value || !c.internalOnly))

const form = reactive({
  category: '' as TicketCategory | '',
  title: '',
  description: '',
  priority: 'MEDIA' as TicketPriority,
  unitId: '',
})
const errors = reactive<Record<string, string>>({})
const submitting = ref(false)

const selectedCategory = computed(() => CATEGORIES.find((c) => c.value === form.category))

// Unidade: cliente externo usa sempre a dele; equipe interna escolhe (ou herda do item).
const externalUnitName = computed(() => authState.user?.unitName ?? null)
const externalWithoutUnit = computed(() => isExternal.value && !authState.user?.unitId)
const unitOptions = computed(() => units.filter((u) => u.active).map((u) => ({ label: u.name, value: u.id })))

// Item: busca no backend (cliente externo só vê os da unidade dele) — ver TicketItemPicker.
const selectedItem = ref<ApiItem | null>(null)

function onItemPicked(item: ApiItem | null) {
  selectedItem.value = item
  if (item && !isExternal.value && !form.unitId && item.unidadeResponsavelId) form.unitId = String(item.unidadeResponsavelId)
}

watch(
  () => props.open,
  (isOpen) => {
    if (!isOpen) return
    reset()
    if (!isExternal.value) loadUnits().catch(() => {})
  },
)

function reset() {
  Object.assign(form, { category: '', title: '', description: '', priority: 'MEDIA', unitId: '' })
  Object.keys(errors).forEach((k) => delete errors[k])
  selectedItem.value = null
}

function validate(): boolean {
  const next: Record<string, string> = {}
  if (!form.category) next.category = 'Escolha o tipo do chamado.'
  if (!form.title.trim()) next.title = 'Dê um título curto ao chamado.'
  else if (form.title.trim().length > TITLE_MAX) next.title = `Use no máximo ${TITLE_MAX} caracteres.`
  if (form.description.trim().length > DESCRIPTION_MAX) next.description = `Use no máximo ${DESCRIPTION_MAX} caracteres.`
  if (!isExternal.value && !form.unitId && !selectedItem.value) next.unit = 'Escolha a unidade ou relacione um item.'
  Object.keys(errors).forEach((k) => delete errors[k])
  Object.assign(errors, next)
  return Object.keys(next).length === 0
}

async function submit() {
  if (externalWithoutUnit.value) return
  if (!validate()) {
    pushToast('Revise os campos destacados.', { variant: 'error' })
    return
  }
  submitting.value = true
  try {
    const id = await createTicket({
      title: form.title.trim(),
      description: form.description.trim() || form.title.trim(),
      category: form.category as TicketCategory,
      priority: form.priority,
      itemApiId: selectedItem.value?.id ?? null,
      unitApiId: !isExternal.value && form.unitId ? Number(form.unitId) : null,
    })
    pushToast(`Chamado #${id} aberto. Acompanhe o andamento por aqui.`, { variant: 'success', title: 'Chamado criado' })
    emit('created', id)
    emit('close')
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Não foi possível abrir o chamado.', { variant: 'error' })
  } finally {
    submitting.value = false
  }
}

</script>

<template>
  <PDrawer :open="props.open" title="Novo chamado" width="560px" @close="emit('close')">
    <div class="tc">
      <PAlert v-if="externalWithoutUnit" variant="error" title="Seu usuário não tem unidade">
        Para abrir chamados, sua conta precisa estar vinculada a uma unidade. Fale com o administrador.
      </PAlert>
      <div v-else-if="isExternal" class="tc__unit-banner">
        <AppIcon name="building" :size="16" />
        <div>
          <span>Chamado para a unidade</span>
          <strong>{{ externalUnitName }}</strong>
        </div>
      </div>

      <!-- 1. Tipo -->
      <section class="tc__section">
        <header class="tc__head">
          <span class="tc__step">1</span>
          <div>
            <h4>Qual é o tipo do chamado?</h4>
            <p v-if="errors.category" class="tc__error">{{ errors.category }}</p>
          </div>
        </header>
        <div class="tc__categories" role="radiogroup" aria-label="Tipo do chamado">
          <button
            v-for="c in categories"
            :key="c.value"
            type="button"
            role="radio"
            :aria-checked="form.category === c.value"
            class="tc__card"
            :class="{ 'tc__card--active': form.category === c.value }"
            @click="form.category = c.value; delete errors.category"
          >
            <AppIcon :name="c.icon" :size="16" />
            <div>
              <strong>{{ TICKET_CATEGORY_LABELS[c.value] }}</strong>
              <span>{{ c.hint }}</span>
            </div>
          </button>
        </div>
      </section>

      <!-- 2. Item -->
      <section class="tc__section">
        <header class="tc__head">
          <span class="tc__step">2</span>
          <div>
            <h4>Qual item está envolvido? <small>(opcional)</small></h4>
            <p v-if="selectedCategory?.asksItem && !selectedItem" class="tc__hint">Informar o item agiliza o atendimento.</p>
          </div>
        </header>

        <TicketItemPicker
          :model-value="selectedItem"
          @update:model-value="onItemPicked"
          :unit-id="form.unitId"
          :external="isExternal"
          :open="props.open"
        />
      </section>

      <!-- 3. Descrição -->
      <section class="tc__section">
        <header class="tc__head">
          <span class="tc__step">3</span>
          <h4>Conte o que está acontecendo</h4>
        </header>
        <PInput v-model="form.title" label="Título" placeholder="Resumo em poucas palavras" :error="errors.title" />
        <label class="tc__textarea">
          <span class="tc__label">Detalhes</span>
          <textarea
            v-model="form.description"
            rows="5"
            :maxlength="DESCRIPTION_MAX"
            :placeholder="selectedCategory?.placeholder ?? 'O que aconteceu, desde quando, onde e o que você já tentou.'"
          />
          <span class="tc__counter">{{ form.description.length }}/{{ DESCRIPTION_MAX }}</span>
          <p v-if="errors.description" class="tc__error">{{ errors.description }}</p>
        </label>
      </section>

      <!-- 4. Urgência -->
      <section class="tc__section">
        <header class="tc__head">
          <span class="tc__step">4</span>
          <h4>Qual a urgência?</h4>
        </header>
        <div class="tc__priorities" role="radiogroup" aria-label="Urgência">
          <button
            v-for="p in PRIORITIES"
            :key="p.value"
            type="button"
            role="radio"
            :aria-checked="form.priority === p.value"
            class="tc__priority"
            :class="[`tc__priority--${p.value.toLowerCase()}`, { 'tc__priority--active': form.priority === p.value }]"
            @click="form.priority = p.value"
          >
            <span class="tc__dot" />
            <strong>{{ p.label }}</strong>
            <span>{{ p.hint }}</span>
          </button>
        </div>
      </section>

      <!-- 5. Unidade (equipe interna) -->
      <section v-if="!isExternal" class="tc__section">
        <header class="tc__head">
          <span class="tc__step">5</span>
          <div>
            <h4>Para qual unidade?</h4>
            <p class="tc__hint">Preenchida com a unidade do item, se você relacionar um.</p>
          </div>
        </header>
        <PSelect placeholder="Selecione a unidade" :options="unitOptions" v-model="form.unitId" :error="errors.unit" />
      </section>
    </div>

    <template #footer>
      <PButton variant="secondary" size="sm" @click="emit('close')">Cancelar</PButton>
      <PButton size="sm" :loading="submitting" :disabled="externalWithoutUnit" @click="submit">Abrir chamado</PButton>
    </template>
  </PDrawer>
</template>

<style scoped>
.tc { display: flex; flex-direction: column; gap: 22px; }

.tc__unit-banner {
  display: flex; align-items: center; gap: 10px; padding: 10px 12px;
  border: 1px solid var(--color-border); border-radius: var(--radius-md);
  background: var(--color-background); color: var(--color-text-muted);
}
.tc__unit-banner div { display: flex; flex-direction: column; }
.tc__unit-banner span { font-size: 11.5px; }
.tc__unit-banner strong { font-size: 13.5px; color: var(--color-text-primary); }

.tc__section { display: flex; flex-direction: column; gap: 10px; }
.tc__head { display: flex; align-items: flex-start; gap: 10px; }
.tc__head h4 { margin: 0; font-size: 13.5px; color: var(--color-text-primary); }
.tc__head small { font-weight: 400; color: var(--color-text-muted); }
.tc__step {
  flex-shrink: 0; width: 20px; height: 20px; border-radius: 999px;
  display: inline-flex; align-items: center; justify-content: center;
  font-size: 11px; font-weight: 600;
  background: var(--color-background); border: 1px solid var(--color-border); color: var(--color-text-secondary);
}
.tc__hint { margin: 2px 0 0; font-size: 12px; color: var(--color-text-muted); }
.tc__error { margin: 2px 0 0; font-size: 12px; color: var(--color-error-500); }

.tc__categories { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px; }
.tc__card, .tc__priority {
  font-family: var(--font-sans); text-align: left; cursor: pointer;
  background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md);
}
.tc__card { display: flex; align-items: flex-start; gap: 10px; padding: 10px 12px; color: var(--color-text-muted); }
.tc__card:hover, .tc__priority:hover { border-color: var(--color-primary-400); }
.tc__card div { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.tc__card strong { font-size: 13px; color: var(--color-text-primary); font-weight: 500; }
.tc__card span { font-size: 11.5px; color: var(--color-text-secondary); line-height: 1.35; }
.tc__card--active { border-color: var(--color-primary-600); box-shadow: 0 0 0 1px var(--color-primary-600); color: var(--color-primary-600); }

.tc__textarea { display: flex; flex-direction: column; gap: 6px; }
.tc__label { font-size: 12.5px; font-weight: 500; color: var(--color-text-secondary); }
.tc__textarea textarea {
  resize: vertical; min-height: 110px; padding: 9px 11px;
  font-family: var(--font-sans); font-size: 13px; line-height: 1.5; color: var(--color-text-primary);
  background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-sm);
}
.tc__textarea textarea:focus { outline: none; border-color: var(--color-primary-600); }
.tc__counter { align-self: flex-end; font-size: 11px; color: var(--color-text-muted); }

.tc__priorities { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 8px; }
.tc__priority { display: flex; flex-direction: column; align-items: flex-start; gap: 3px; padding: 10px; }
.tc__priority strong { font-size: 13px; color: var(--color-text-primary); font-weight: 500; }
.tc__priority > span:last-child { font-size: 11px; color: var(--color-text-secondary); line-height: 1.3; }
.tc__dot { width: 8px; height: 8px; border-radius: 999px; background: var(--tc-color); }
.tc__priority--baixa { --tc-color: var(--color-text-muted); }
.tc__priority--media { --tc-color: var(--color-primary-600); }
.tc__priority--alta { --tc-color: var(--color-warning-500, #d4a017); }
.tc__priority--critica { --tc-color: var(--color-error-500); }
.tc__priority--active { border-color: var(--tc-color); box-shadow: 0 0 0 1px var(--tc-color); }

@media (max-width: 560px) {
  .tc__categories { grid-template-columns: 1fr; }
  .tc__priorities { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>
