<script setup lang="ts">
import { isStrongPassword, PASSWORD_RULE_MESSAGE } from '@/utils/password'
import { computed, onMounted, reactive, ref } from 'vue'
import { setBreadcrumb } from '@/composables/useBreadcrumb'
import { authState, authUserFromApi, setCurrentUser } from '@/store/auth'
import { changeMyPassword, getMe, updateMe } from '@/api/users'
import { pushToast } from '@/composables/useToast'
import PPageHeader from '@/components/ui/PPageHeader.vue'
import PInput from '@/components/ui/PInput.vue'
import PButton from '@/components/ui/PButton.vue'
import AppIcon from '@/components/icons/AppIcon.vue'

const user = computed(() => authState.user)

// --- Dados pessoais ---
const profile = reactive({ name: '', lastName: '', email: '', phone: '' })
const profileErrors = reactive<Record<string, string>>({})
const savingProfile = ref(false)

function fillProfile() {
  const u = authState.user
  profile.name = u?.firstName ?? u?.name ?? ''
  profile.lastName = u?.lastName ?? ''
  profile.email = u?.email ?? ''
  profile.phone = u?.phone ?? ''
}

onMounted(async () => {
  setBreadcrumb([{ label: 'Meu perfil' }])
  fillProfile()
  try {
    setCurrentUser(authUserFromApi(await getMe()))
    fillProfile()
  } catch {
    // mantém os dados da sessão
  }
})

const profileDirty = computed(() => {
  const u = authState.user
  return (
    profile.name !== (u?.firstName ?? u?.name ?? '') ||
    profile.lastName !== (u?.lastName ?? '') ||
    profile.email !== (u?.email ?? '') ||
    profile.phone !== (u?.phone ?? '')
  )
})

/** Máscara (00) 00000-0000 / (00) 0000-0000. */
function formatPhone(value: string) {
  const d = value.replace(/\D/g, '').slice(0, 11)
  if (d.length <= 2) return d ? `(${d}` : ''
  if (d.length <= 6) return `(${d.slice(0, 2)}) ${d.slice(2)}`
  if (d.length <= 10) return `(${d.slice(0, 2)}) ${d.slice(2, 6)}-${d.slice(6)}`
  return `(${d.slice(0, 2)}) ${d.slice(2, 7)}-${d.slice(7)}`
}

function onPhoneInput(v: string) {
  profile.phone = formatPhone(v)
}

function validateProfile() {
  const next: Record<string, string> = {}
  if (!profile.name.trim()) next.name = 'Informe o nome.'
  if (profile.email.trim() && !/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(profile.email.trim())) next.email = 'E-mail inválido.'
  const digits = profile.phone.replace(/\D/g, '')
  if (digits && (digits.length < 10 || digits.length > 11)) next.phone = 'Informe DDD e número.'
  Object.keys(profileErrors).forEach((k) => delete profileErrors[k])
  Object.assign(profileErrors, next)
  return !Object.keys(next).length
}

async function saveProfile() {
  if (!validateProfile()) return
  savingProfile.value = true
  try {
    const updated = await updateMe({
      name: profile.name.trim(),
      lastName: profile.lastName.trim(),
      email: profile.email.trim() || null,
      telefone: profile.phone.trim() || null,
    })
    setCurrentUser(authUserFromApi(updated))
    fillProfile()
    pushToast('Seus dados foram atualizados.', { variant: 'success' })
  } catch (e) {
    pushToast(e instanceof Error ? e.message : 'Não foi possível salvar.', { variant: 'error' })
  } finally {
    savingProfile.value = false
  }
}

// --- Senha ---
const pwd = reactive({ current: '', next: '', confirm: '' })
const pwdErrors = reactive<Record<string, string>>({})
const savingPwd = ref(false)

const strength = computed(() => {
  const p = pwd.next
  if (!p) return { score: 0, label: '' }
  let score = 0
  if (p.length >= 8) score++
  if (p.length >= 12) score++
  if (/[a-z]/.test(p) && /[A-Z]/.test(p)) score++
  if (/\d/.test(p)) score++
  if (/[^A-Za-z0-9]/.test(p)) score++
  const level = p.length < 8 ? 0 : Math.min(3, Math.ceil(score / 1.6))
  return { score: level, label: ['Muito curta', 'Fraca', 'Razoável', 'Forte'][level] }
})

async function savePassword() {
  const next: Record<string, string> = {}
  if (!pwd.current) next.current = 'Informe a senha atual.'
  if (!isStrongPassword(pwd.next)) next.next = PASSWORD_RULE_MESSAGE
  else if (pwd.next === pwd.current) next.next = 'A nova senha deve ser diferente da atual.'
  if (pwd.confirm !== pwd.next) next.confirm = 'As senhas não conferem.'
  Object.keys(pwdErrors).forEach((k) => delete pwdErrors[k])
  Object.assign(pwdErrors, next)
  if (Object.keys(next).length) return
  savingPwd.value = true
  try {
    await changeMyPassword(pwd.current, pwd.next)
    Object.assign(pwd, { current: '', next: '', confirm: '' })
    pushToast('Senha alterada. Use a nova senha no próximo acesso.', { variant: 'success', title: 'Senha alterada' })
  } catch (e) {
    const msg = e instanceof Error ? e.message : 'Não foi possível alterar a senha.'
    if (/atual/i.test(msg)) pwdErrors.current = msg
    else pushToast(msg, { variant: 'error' })
  } finally {
    savingPwd.value = false
  }
}

const initials = computed(() =>
  (user.value?.name ?? '?').split(' ').filter(Boolean).map((p) => p[0]).slice(0, 2).join('').toUpperCase(),
)
const memberSince = computed(() => {
  const d = user.value?.createdAt
  return d ? new Date(d).toLocaleDateString('pt-BR', { day: '2-digit', month: 'long', year: 'numeric' }) : null
})
</script>

<template>
  <div class="profile">
    <PPageHeader title="Meu perfil" description="Seus dados de contato e a senha de acesso." />

    <section class="profile__hero">
      <span class="profile__avatar">{{ initials }}</span>
      <div class="profile__identity">
        <h2>{{ user?.name }}</h2>
        <div class="profile__meta">
          <span><AppIcon name="user" :size="13" /> Matrícula {{ user?.registrationNumber }}</span>
          <span v-if="user?.unitName"><AppIcon name="building" :size="13" /> {{ user.unitName }}</span>
          <span v-if="memberSince"><AppIcon name="history" :size="13" /> Desde {{ memberSince }}</span>
        </div>
      </div>
    </section>

    <div class="profile__grid">
      <section class="profile__card">
        <header>
          <h3>Dados pessoais</h3>
          <p>E-mail e telefone ajudam a equipe a falar com você sobre chamados e transferências.</p>
        </header>
        <form class="profile__form" @submit.prevent="saveProfile">
          <div class="profile__row">
            <PInput v-model="profile.name" label="Nome" :error="profileErrors.name" />
            <PInput v-model="profile.lastName" label="Sobrenome" />
          </div>
          <PInput v-model="profile.email" type="email" label="E-mail" placeholder="nome@empresa.com.br" :error="profileErrors.email" />
          <PInput :model-value="profile.phone" label="Telefone" placeholder="(00) 00000-0000" :error="profileErrors.phone" @update:model-value="onPhoneInput" />
          <footer>
            <PButton type="button" variant="secondary" size="sm" :disabled="!profileDirty || savingProfile" @click="fillProfile">Descartar</PButton>
            <PButton size="sm" type="submit" :loading="savingProfile" :disabled="!profileDirty">Salvar alterações</PButton>
          </footer>
        </form>
      </section>

      <section class="profile__card">
        <header>
          <h3>Alterar senha</h3>
          <p>Você continuará conectado neste dispositivo.</p>
        </header>
        <form class="profile__form" @submit.prevent="savePassword">
          <PInput v-model="pwd.current" type="password" label="Senha atual" :error="pwdErrors.current" />
          <PInput v-model="pwd.next" type="password" label="Nova senha" :error="pwdErrors.next" />
          <div v-if="pwd.next" class="profile__strength" :data-level="strength.score">
            <div class="profile__strength-bar"><span v-for="i in 3" :key="i" :class="{ on: i <= strength.score }" /></div>
            <span>{{ strength.label }}</span>
          </div>
          <PInput v-model="pwd.confirm" type="password" label="Confirmar nova senha" :error="pwdErrors.confirm" />
          <footer>
            <PButton size="sm" type="submit" :loading="savingPwd">Alterar senha</PButton>
          </footer>
        </form>
      </section>
    </div>
  </div>
</template>

<style scoped>
.profile { display: flex; flex-direction: column; gap: 16px; }

.profile__hero {
  display: flex; align-items: center; gap: 16px; padding: 18px;
  background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md);
}
.profile__avatar {
  width: 56px; height: 56px; border-radius: 50%; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  background: var(--color-primary-600); color: var(--color-text-on-primary); font-size: 19px; font-weight: 600;
}
.profile__identity { min-width: 0; }
.profile__identity h2 { margin: 0 0 6px; font-size: 18px; color: var(--color-text-primary); }
.profile__meta { display: flex; flex-wrap: wrap; align-items: center; gap: 6px 14px; font-size: 12.5px; color: var(--color-text-secondary); }
.profile__meta span { display: inline-flex; align-items: center; gap: 5px; }

.profile__grid { display: grid; grid-template-columns: minmax(0, 3fr) minmax(0, 2fr); gap: 16px; align-items: start; }

.profile__card {
  display: flex; flex-direction: column; gap: 14px; padding: 18px;
  background: var(--color-surface); border: 1px solid var(--color-border); border-radius: var(--radius-md);
}
.profile__card header h3 { margin: 0 0 4px; font-size: 14px; color: var(--color-text-primary); }
.profile__card header p { margin: 0; font-size: 12.5px; color: var(--color-text-secondary); }
.profile__card footer { display: flex; justify-content: flex-end; gap: 8px; }

.profile__form { display: flex; flex-direction: column; gap: 14px; }
.profile__row { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }

.profile__strength { display: flex; align-items: center; gap: 10px; margin-top: -6px; font-size: 11.5px; color: var(--color-text-secondary); }
.profile__strength-bar { display: flex; gap: 4px; flex: 1; }
.profile__strength-bar span { flex: 1; height: 4px; border-radius: 2px; background: var(--color-border); }
.profile__strength[data-level='1'] .on { background: var(--color-error-500); }
.profile__strength[data-level='2'] .on { background: var(--color-warning-500, #d4a017); }
.profile__strength[data-level='3'] .on { background: var(--color-success-500, #2e9e5b); }

@media (max-width: 860px) {
  .profile__grid { grid-template-columns: 1fr; }
}
@media (max-width: 520px) {
  .profile__row { grid-template-columns: 1fr; }
  .profile__hero { align-items: flex-start; }
}
</style>
