<script setup lang="ts">
import { computed, nextTick, ref, useTemplateRef, watch } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/components/icons/AppIcon.vue'
import { globalSearch, type ApiBusca, type ApiResultadoBusca } from '@/api/search'
import { isExternal } from '@/store/permissions'

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{ close: [] }>()
const router = useRouter()

const input = useTemplateRef<HTMLInputElement>('input')
const query = ref('')
const loading = ref(false)
const results = ref<ApiBusca>({ itens: [], transferencias: [], chamados: [] })
const active = ref(0)
let debounce: ReturnType<typeof setTimeout> | undefined
let requestSeq = 0

const groups = computed(() =>
  [
    { key: 'itens', label: 'Itens', icon: 'inventory', items: results.value.itens },
    { key: 'transferencias', label: 'Transferências', icon: 'transfer', items: results.value.transferencias },
    { key: 'chamados', label: 'Chamados', icon: 'ticket', items: results.value.chamados },
  ].filter((g) => g.items.length),
)
const flat = computed(() => groups.value.flatMap((g) => g.items))
const canSearch = computed(() => query.value.trim().length >= 2 || /^#?\d+$/.test(query.value.trim()))

watch(
  () => props.open,
  async (isOpen) => {
    if (!isOpen) return
    query.value = ''
    results.value = { itens: [], transferencias: [], chamados: [] }
    active.value = 0
    await nextTick()
    input.value?.focus()
  },
)

watch(query, () => {
  clearTimeout(debounce)
  active.value = 0
  if (!canSearch.value) {
    results.value = { itens: [], transferencias: [], chamados: [] }
    loading.value = false
    return
  }
  loading.value = true
  debounce = setTimeout(async () => {
    const seq = ++requestSeq
    try {
      const data = await globalSearch(query.value.trim())
      if (seq === requestSeq) results.value = data
    } catch {
      if (seq === requestSeq) results.value = { itens: [], transferencias: [], chamados: [] }
    } finally {
      if (seq === requestSeq) loading.value = false
    }
  }, 250)
})

function go(r: ApiResultadoBusca) {
  emit('close')
  router.push(r.link)
}

function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Escape') emit('close')
  else if (e.key === 'ArrowDown') {
    e.preventDefault()
    active.value = Math.min(active.value + 1, Math.max(flat.value.length - 1, 0))
  } else if (e.key === 'ArrowUp') {
    e.preventDefault()
    active.value = Math.max(active.value - 1, 0)
  } else if (e.key === 'Enter' && flat.value[active.value]) {
    go(flat.value[active.value])
  }
}
</script>

<template>
  <Teleport to="body">
    <div v-if="open" class="gsearch-overlay" @click.self="emit('close')">
      <div class="gsearch" role="dialog" aria-modal="true" aria-label="Busca global">
        <div class="gsearch__field">
          <AppIcon name="search" :size="16" />
          <input
            ref="input"
            v-model="query"
            type="search"
            :placeholder="isExternal ? 'Buscar nos meus chamados (título, descrição ou número)…' : 'Buscar item, transferência ou chamado…'"
            aria-label="Termo de busca"
            @keydown="onKeydown"
          />
          <kbd>Esc</kbd>
        </div>

        <div class="gsearch__body">
          <p v-if="!canSearch" class="gsearch__hint">Digite ao menos 2 caracteres (ou um número, como 12 ou #12).</p>
          <p v-else-if="loading && !flat.length" class="gsearch__hint">Buscando…</p>
          <p v-else-if="!flat.length" class="gsearch__hint">Nada encontrado para "{{ query.trim() }}".</p>
          <template v-else>
            <section v-for="g in groups" :key="g.key" class="gsearch__group">
              <h4>{{ g.label }}</h4>
              <ul>
                <li v-for="r in g.items" :key="g.key + r.id">
                  <button
                    class="gsearch__result"
                    :class="{ 'gsearch__result--active': flat[active] === r }"
                    @mouseenter="active = flat.indexOf(r)"
                    @click="go(r)"
                  >
                    <AppIcon :name="g.icon" :size="15" />
                    <div>
                      <strong>{{ r.titulo }}</strong>
                      <span>{{ r.subtitulo }}</span>
                    </div>
                  </button>
                </li>
              </ul>
            </section>
          </template>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<style scoped>
.gsearch-overlay { position: fixed; inset: 0; background: rgba(0, 0, 0, 0.45); z-index: 60; display: flex; justify-content: center; align-items: flex-start; padding: 10vh 16px 16px; }
.gsearch { width: 100%; max-width: 560px; background: var(--color-surface-elevated); border: 1px solid var(--color-border); border-radius: var(--radius-md); box-shadow: var(--shadow-lg); overflow: hidden; }
.gsearch__field { display: flex; align-items: center; gap: 10px; padding: 12px 14px; border-bottom: 1px solid var(--color-border); color: var(--color-text-muted); }
.gsearch__field input { flex: 1; min-width: 0; border: none; outline: none; background: transparent; font-size: 14px; color: var(--color-text-primary); font-family: var(--font-sans); }
.gsearch__field kbd { font-size: 10.5px; padding: 1px 5px; border: 1px solid var(--color-border); border-radius: 4px; color: var(--color-text-muted); }
.gsearch__body { max-height: 60vh; overflow-y: auto; padding: 6px; }
.gsearch__hint { margin: 0; padding: 18px 10px; text-align: center; font-size: 12.5px; color: var(--color-text-muted); }
.gsearch__group h4 { margin: 8px 8px 4px; font-size: 11px; text-transform: uppercase; letter-spacing: 0.04em; color: var(--color-text-muted); }
.gsearch__group ul { list-style: none; margin: 0; padding: 0; }
.gsearch__result { width: 100%; display: flex; align-items: center; gap: 10px; padding: 8px 10px; border: none; background: none; border-radius: var(--radius-sm); text-align: left; cursor: pointer; font-family: var(--font-sans); color: var(--color-text-muted); }
.gsearch__result--active { background: var(--color-background); }
.gsearch__result div { display: flex; flex-direction: column; min-width: 0; }
.gsearch__result strong { font-size: 13px; color: var(--color-text-primary); font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.gsearch__result span { font-size: 11.5px; color: var(--color-text-secondary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
</style>
