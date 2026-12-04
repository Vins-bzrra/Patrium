<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { login } from '@/api/users'
import { setCurrentUser, authUserFromApi } from '@/store/auth'
import { ApiError } from '@/api/client'
import PInput from '@/components/ui/PInput.vue'
import PButton from '@/components/ui/PButton.vue'
import PAlert from '@/components/ui/PAlert.vue'

const router = useRouter()

const registrationNumber = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')

async function onSubmit() {
  if (!registrationNumber.value.trim() || !password.value) {
    error.value = 'Informe matrícula e senha.'
    return
  }
  loading.value = true
  error.value = ''
  try {
    const me = await login(registrationNumber.value.trim(), password.value)
    setCurrentUser(authUserFromApi(me))
    const redirect = router.currentRoute.value.query.redirect
    router.push(typeof redirect === 'string' ? redirect : me.userRole === 'USER' ? '/chamados' : '/')
  } catch (e) {
    error.value = e instanceof ApiError ? e.message : 'Não foi possível entrar. Tente novamente.'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login">
    <form class="login__card" @submit.prevent="onSubmit">
      <h1 class="login__title">Patrium</h1>
      <p class="login__subtitle">Entre com sua matrícula e senha</p>

      <PAlert v-if="error" variant="error">{{ error }}</PAlert>

      <PInput v-model="registrationNumber" label="Matrícula" placeholder="Ex.: MAT-0001" :disabled="loading" />
      <PInput v-model="password" label="Senha" type="password" placeholder="••••••••" :disabled="loading" />

      <PButton type="submit" block :loading="loading">Entrar</PButton>
    </form>
  </div>
</template>

<style scoped>
.login {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--color-background);
  padding: 16px;
}
.login__card {
  width: 100%;
  max-width: 360px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 32px;
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  box-shadow: var(--shadow-lg);
}
.login__title {
  font-size: 22px;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0;
}
.login__subtitle {
  font-size: 13.5px;
  color: var(--color-text-secondary);
  margin: 0 0 6px;
}
</style>
