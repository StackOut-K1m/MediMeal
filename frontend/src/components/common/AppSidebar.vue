<template>
  <aside :class="['sidebar', { closed: !open }]">
    <RouterLink to="/" class="sidebar-brand">
      <span class="brand-name">MediMeal</span>
    </RouterLink>

    <nav class="sidebar-nav" aria-label="주요 메뉴">
      <RouterLink v-for="item in navItems" :key="item.to" :to="item.to" class="nav-item">
        <span class="nav-icon"><AppIcon :name="item.icon" :size="19" /></span>
        <span class="nav-label">{{ item.label }}</span>
      </RouterLink>
    </nav>
  </aside>
</template>

<script setup>
import AppIcon from './AppIcon.vue'

defineProps({
  open: {
    type: Boolean,
    default: true,
  },
})

const navItems = [
  { to: '/', icon: 'home', label: '홈' },
  { to: '/diet', icon: 'activity', label: '건강 기록' },
  { to: '/foods', icon: 'utensils', label: '식품' },
  { to: '/medications', icon: 'pill', label: '복약' },
  { to: '/community', icon: 'users', label: '커뮤니티' },
]
</script>

<style scoped>
.sidebar {
  position: sticky;
  top: 0;
  align-self: flex-start;
  display: flex;
  flex-direction: column;
  width: 180px;
  min-height: 100vh;
  padding: 1.25rem 0.75rem;
  overflow: hidden;
  background: var(--color-white);
  border-right: 1px solid #e1e8ea;
  opacity: 1;
  visibility: visible;
  transition: width 0.4s cubic-bezier(0.22, 1, 0.36, 1),
    padding 0.4s cubic-bezier(0.22, 1, 0.36, 1),
    border-color 0.4s ease,
    opacity 0.32s ease;
}

.sidebar.closed {
  width: 0;
  padding-right: 0;
  padding-left: 0;
  border-right-color: transparent;
  opacity: 0;
  visibility: hidden;
  pointer-events: none;
}

.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 0.55rem;
  padding: 0.2rem 0.55rem 2.4rem;
  text-decoration: none;
  color: #008078;
}


.brand-name {
  font-size: 1.45rem;
  font-weight: var(--font-weight-extrabold);
}

.sidebar-nav {
  display: flex;
  flex-direction: column;
  gap: 0.9rem;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 0.85rem;
  min-height: 54px;
  padding: 0 0.95rem;
  border-radius: var(--radius-sm);
  color: #25343d;
  font-size: 0.92rem;
  font-weight: var(--font-weight-bold);
  text-decoration: none;
  transition: background 0.15s ease, color 0.15s ease;
}

.nav-item:hover {
  background: #eef9f7;
  color: var(--color-accent);
}

.nav-item.router-link-exact-active {
  background: #e6f7f5;
  color: var(--color-accent);
  font-weight: var(--font-weight-bold);
}

.nav-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.3rem;
}

@media (max-width: 760px) {
  .sidebar {
    position: static;
    display: grid;
    grid-template-columns: auto minmax(0, 1fr);
    width: 100%;
    min-height: auto;
    align-items: center;
    gap: 0.4rem;
    padding: 0.7rem 0.9rem;
    border-right: none;
    border-bottom: 1px solid var(--color-border-card);
  }

  .sidebar.closed {
    display: none;
  }

  .sidebar-brand {
    padding: 0 0.5rem 0 0;
  }

  .sidebar-nav {
    flex-direction: row;
    flex-wrap: nowrap;
    flex: 1;
    justify-content: space-around;
    gap: 0;
    min-width: 0;
  }

  .nav-label {
    display: none;
  }

  .nav-item {
    min-height: 42px;
    padding: 0.45rem;
  }

}
</style>
