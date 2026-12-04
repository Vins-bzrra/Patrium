import { createApp } from 'vue'
import './style.css'
import App from './App.vue'
import router from './router'
import { ApiError } from '@/api/client'
import { pushToast } from '@/composables/useToast'

// Erros da API que nenhuma tela tratou (ex.: 403 "Você não tem permissão", 409 de regra de
// negócio) aparecem como toast em vez de ficarem só no console. 401 já leva ao login.
window.addEventListener('unhandledrejection', (event) => {
  const reason = event.reason
  if (reason instanceof ApiError && reason.status !== 401) {
    pushToast(reason.message || 'Não foi possível concluir a operação.', { variant: 'error' })
    event.preventDefault()
  }
})

createApp(App).use(router).mount('#app')
