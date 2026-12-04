<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, useTemplateRef, watch } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/components/icons/AppIcon.vue'
import PStatus from '@/components/ui/PStatus.vue'
import { listNotifications, type ApiNotificacao } from '@/api/notifications'
import { authState } from '@/store/auth'
import { isExternal } from '@/store/permissions'

const REFRESH_MS = 60_000

const open = ref(false)
const rootEl = useTemplateRef<HTMLElement>('rootEl')
const router = useRouter()
const notifications = ref<ApiNotificacao[]>([])
const loaded = ref(false)
const lastSeen = ref<string>('')
let timer: ReturnType<typeof setInterval> | undefined

function seenKey() {
  return authState.user ? `patrium.notificacoes.vistas.${authState.user.id}` : null
}

function readLastSeen() {
  const key = seenKey()
  try {
    lastSeen.value = (key && localStorage.getItem(key)) || ''
  } catch {
    lastSeen.value = ''
  }
}

function markAllSeen() {
  const newest = notifications.value[0]?.dataHora
  if (!newest || newest <= lastSeen.value) return
  lastSeen.value = newest
  const key = seenKey()
  try {
    if (key) localStorage.setItem(key, newest)
  } catch {
    // Sem armazenamento: o contador volta a aparecer no próximo carregamento.
  }
}

const unreadCount = computed(() => notifications.value.filter((n) => n.dataHora > lastSeen.value).length)

async function refresh() {
  if (!authState.user) return
  try {
    notifications.value = await listNotifications()
  } catch {
    // Falha pontual (ex.: rede): mantém a última lista.
  } finally {
    loaded.value = true
  }
}

function toggle() {
  open.value = !open.value
  if (open.value) {
    refresh().then(markAllSeen)
  }
}

function go(n: ApiNotificacao) {
  open.value = false
  router.push(n.link)
}

function relativeTime(iso: string): string {
  const diffMin = Math.round((Date.now() - new Date(iso).getTime()) / 60_000)
  if (diffMin < 1) return 'agora'
  if (diffMin < 60) return `há ${diffMin} min`
  const h = Math.round(diffMin / 60)
  if (h < 24) return `há ${h} h`
  const d = Math.round(h / 24)
  return d === 1 ? 'há 1 dia' : `há ${d} dias`
}

function onBlur(e: FocusEvent) {
  if (!rootEl.value?.contains(e.relatedTarget as Node)) open.value = false
}

watch(() => authState.user?.id, () => {
  readLastSeen()
  refresh()
})

onMounted(() => {
  readLastSeen()
  refresh()
  timer = setInterval(refresh, REFRESH_MS)
})
onBeforeUnmount(() => clearInterval(timer))
</script>

<template>
  <div class="notif" ref="rootEl" @focusout="onBlur">
    <button class="notif__trigger" :aria-label="unreadCount ? `Notificações (${unreadCount} novas)` : 'Notificações'" @click="toggle">
      <AppIcon name="bell" :size="17" />
      <span v-if="unreadCount" class="notif__badge">{{ unreadCount > 9 ? '9+' : unreadCount }}</span>
    </button>
    <div v-if="open" class="notif__panel">
      <header class="notif__header">Notificações</header>
      <ul v-if="notifications.length" class="notif__list">
        <li v-for="n in notifications" :key="n.id">
          <button class="notif__item" @click="go(n)">
            <div class="notif__text">
              <PStatus :variant="n.variante" :label="n.titulo" />
              <span v-if="n.descricao" class="notif__desc">{{ n.descricao }}</span>
            </div>
            <span class="notif__time">{{ relativeTime(n.dataHora) }}</span>
          </button>
        </li>
      </ul>
      <p v-else class="notif__empty">{{ loaded ? 'Nenhuma pendência no momento.' : 'Carregando…' }}</p>
      <footer class="notif__footer">
        <RouterLink to="/chamados" @click="open = false">{{ isExternal ? 'Ver meus chamados' : 'Ver todos os chamados' }}</RouterLink>
      </footer>
    </div>
  </div>
</template>

<style scoped>
.notif { position: relative; }
.notif__trigger {
  position: relative;
  width: 32px; height: 32px;
  display: inline-flex; align-items: center; justify-content: center;
  border-radius: var(--radius-sm);
  border: none;
  background: transparent;
  color: var(--color-text-secondary);
  cursor: pointer;
}
.notif__trigger:hover { background: var(--color-background); color: var(--color-text-primary); }
.notif__badge {
  position: absolute;
  top: 3px; right: 3px;
  min-width: 14px; height: 14px;
  border-radius: 999px;
  background: var(--color-error-500);
  color: #fff;
  font-size: 9.5px;
  font-weight: 600;
  display: flex; align-items: center; justify-content: center;
  padding: 0 3px;
}
.notif__panel {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  width: 340px;
  max-width: calc(100vw - 24px);
  background: var(--color-surface-elevated);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-lg);
  z-index: 40;
  overflow: hidden;
}
/* Em telas estreitas o sino não fica na borda direita real (o menu do usuário
   vem depois dele), então ancorar com "right: 0" relativo ao próprio botão
   empurra o painel para fora da tela à esquerda. Abaixo desse breakpoint,
   ancoramos direto na viewport em vez do botão. */
@media (max-width: 480px) {
  .notif__panel {
    position: fixed;
    top: 60px;
    left: 12px;
    right: 12px;
    width: auto;
    max-width: none;
  }
}
.notif__header { padding: 10px 14px; font-size: 12.5px; font-weight: 600; border-bottom: 1px solid var(--color-border); color: var(--color-text-primary); }
.notif__list { list-style: none; margin: 0; padding: 6px; max-height: 320px; overflow-y: auto; }
.notif__item {
  width: 100%;
  display: flex; align-items: flex-start; justify-content: space-between; gap: 10px;
  padding: 8px; border: none; background: none; text-align: left; cursor: pointer;
  border-radius: var(--radius-xs); font-family: var(--font-sans);
}
.notif__item:hover { background: var(--color-background); }
.notif__text { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.notif__desc { font-size: 11.5px; color: var(--color-text-secondary); padding-left: 14px; overflow: hidden; text-overflow: ellipsis; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.notif__time { font-size: 11px; color: var(--color-text-muted); white-space: nowrap; }
.notif__empty { margin: 0; padding: 18px 14px; font-size: 12.5px; color: var(--color-text-muted); text-align: center; }
.notif__footer { padding: 8px 14px; border-top: 1px solid var(--color-border); }
.notif__footer a { font-size: 12.5px; color: var(--color-primary-600); text-decoration: none; }
.notif__footer a:hover { text-decoration: underline; }
</style>
