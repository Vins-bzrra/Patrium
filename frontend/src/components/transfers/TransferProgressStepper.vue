<script setup lang="ts">
import { computed } from 'vue'
import { TRANSFER_STATUS_LABELS } from '@/data/enums'
import type { TransferRecord } from '@/store/transferActions'
import { TRANSFER_STAGES, stageIndex, isHalted } from '@/store/transferActions'

const props = defineProps<{ transfer: TransferRecord }>()

const halted = computed(() => isHalted(props.transfer))
const currentIndex = computed(() => (halted.value ? -1 : stageIndex(props.transfer.status)))

function stepState(i: number): 'done' | 'current' | 'upcoming' {
  if (i < currentIndex.value) return 'done'
  if (i === currentIndex.value) return props.transfer.status === 'RECEBIDA' ? 'done' : 'current'
  return 'upcoming'
}
</script>

<template>
  <div class="stepper">
    <div v-if="!halted" class="stepper__track">
      <template v-for="(stage, i) in TRANSFER_STAGES" :key="stage">
        <div class="stepper__step" :class="`stepper__step--${stepState(i)}`">
          <span class="stepper__dot">
            <svg v-if="stepState(i) === 'done'" viewBox="0 0 12 12" fill="none"><path d="M2.5 6.2 5 8.7 9.5 3.5" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" /></svg>
            <span v-else>{{ i + 1 }}</span>
          </span>
          <span class="stepper__label">{{ TRANSFER_STATUS_LABELS[stage] }}</span>
          <span v-if="i < TRANSFER_STAGES.length - 1" class="stepper__line stepper__line--v" :class="{ 'stepper__line--done': stepState(i) === 'done' }"></span>
        </div>
        <div v-if="i < TRANSFER_STAGES.length - 1" class="stepper__line stepper__line--h" :class="{ 'stepper__line--done': stepState(i) === 'done' }"></div>
      </template>
    </div>
    <p v-if="halted" class="stepper__halted-note">
      Transferência <strong>{{ TRANSFER_STATUS_LABELS[transfer.status] }}</strong>
    </p>
  </div>
</template>

<style scoped>
/* Desktop/tablet: trilho horizontal (cabe confortavelmente a partir de ~480px) */
.stepper__track { display: flex; align-items: flex-start; }
.stepper__step { display: flex; flex-direction: column; align-items: center; gap: 6px; width: 92px; flex-shrink: 0; position: relative; }
.stepper__dot {
  width: 24px; height: 24px; border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
  font-size: 11px; font-weight: 600;
  border: 2px solid var(--color-border-strong);
  color: var(--color-text-muted);
  background: var(--color-surface);
  flex-shrink: 0;
}
.stepper__dot svg { width: 12px; height: 12px; }
.stepper__label { font-size: 11px; color: var(--color-text-muted); text-align: center; }

.stepper__step--done .stepper__dot { background: var(--color-success-500); border-color: var(--color-success-500); color: #fff; }
.stepper__step--done .stepper__label { color: var(--color-text-primary); }

.stepper__step--current .stepper__dot { border-color: var(--color-primary-500); color: var(--color-primary-600); }
.stepper__step--current .stepper__label { color: var(--color-text-primary); font-weight: 600; }

.stepper__line--h { flex: 1; height: 2px; background: var(--color-border); margin: 11px -2px 0; min-width: 16px; }
.stepper__line--done { background: var(--color-success-500); }
.stepper__line--v { display: none; }

.stepper__halted-note { margin: 10px 0 0; font-size: 12.5px; color: var(--color-error-600); }

/* Mobile: estreito demais para 4 passos lado a lado — vira uma trilha vertical
   (mesmo padrão visual da Timeline), sem precisar de rolagem horizontal escondida. */
@media (max-width: 479px) {
  .stepper__track { flex-direction: column; align-items: stretch; gap: 0; }
  .stepper__step { flex-direction: row; align-items: center; justify-content: flex-start; width: auto; gap: 10px; padding-bottom: 18px; }
  .stepper__label { text-align: left; font-size: 13px; }
  .stepper__line--h { display: none; }
  .stepper__line--v {
    display: block;
    position: absolute;
    left: 11.5px;
    top: 24px;
    bottom: 0;
    width: 2px;
    background: var(--color-border);
  }
  .stepper__line--v.stepper__line--done { background: var(--color-success-500); }
}
</style>
