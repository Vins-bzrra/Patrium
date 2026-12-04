<script setup lang="ts">
import { ref } from 'vue'
import AppSidebar from '@/components/shell/AppSidebar.vue'
import AppHeader from '@/components/shell/AppHeader.vue'
import AppMobileDrawer from '@/components/shell/AppMobileDrawer.vue'
import AppBottomNav from '@/components/shell/AppBottomNav.vue'

const collapsed = ref(false)
const mobileMenuOpen = ref(false)
</script>

<template>
  <div class="shell">
    <AppSidebar :collapsed="collapsed" @toggle-collapse="collapsed = !collapsed" />

    <div class="shell__main">
      <AppHeader @open-menu="mobileMenuOpen = true" />
      <main class="shell__content">
        <RouterView />
      </main>
    </div>

    <AppMobileDrawer :open="mobileMenuOpen" @close="mobileMenuOpen = false" />
    <AppBottomNav @open-more="mobileMenuOpen = true" />
  </div>
</template>

<style scoped>
.shell {
  display: flex;
  min-height: 100vh;
  background: var(--color-background);
}
.shell__main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.shell__content {
  flex: 1;
  padding: 24px 28px 48px;
}

@media (max-width: 767px) {
  .shell__content { padding: 16px 16px 84px; }
}
@media (min-width: 768px) and (max-width: 1024px) {
  .shell__content { padding: 20px; }
}
</style>
