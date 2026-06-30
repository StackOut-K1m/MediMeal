<template>
  <header class="topbar">
    <div class="top-left">
      <RouterLink v-if="!sidebarOpen" to="/" class="top-brand">
        <span>MediMeal</span>
      </RouterLink>
      <button type="button" class="menu-btn" aria-label="사이드바 열고 닫기" @click="$emit('toggle-sidebar')">
        <span></span>
        <span></span>
        <span></span>
      </button>
    </div>

    <div class="top-right">
      <AppNotificationCenter v-if="currentUser" />
      <div v-if="currentUser" ref="menuRef" class="user-menu">
        <button
          type="button"
          class="top-user"
          :class="{ active: menuOpen }"
          aria-haspopup="menu"
          :aria-expanded="menuOpen"
          @click="toggleMenu"
        >
          <span class="top-avatar">
            <img v-if="currentUser.profileImageUrl" :src="currentUser.profileImageUrl" alt="" />
            <template v-else>{{ avatarLetter }}</template>
          </span>
          <span class="top-name" :class="{ admin: isAdmin }">{{ currentUser.name }}님</span>
          <span class="top-chevron" :class="{ open: menuOpen }"><AppIcon name="chevron-down" :size="16" /></span>
        </button>

        <transition name="dropdown">
          <div v-if="menuOpen" class="user-dropdown" role="menu">
            <div class="dd-head">
              <span class="dd-avatar">
                <img v-if="currentUser.profileImageUrl" :src="currentUser.profileImageUrl" alt="" />
                <template v-else>{{ avatarLetter }}</template>
              </span>
              <div class="dd-info">
                <strong>{{ currentUser.name }}님</strong>
                <small v-if="currentUser.email">{{ currentUser.email }}</small>
              </div>
            </div>
            <div class="dd-divider"></div>
            <RouterLink to="/profile" class="dd-item" role="menuitem" @click="closeMenu">
              <span class="dd-icon"><AppIcon name="user" :size="17" /></span> 프로필 보기
            </RouterLink>
            <button type="button" class="dd-item danger" role="menuitem" @click="handleLogout">
              <span class="dd-icon"><AppIcon name="log-out" :size="17" /></span> 로그아웃
            </button>
          </div>
        </transition>
      </div>

      <RouterLink v-else to="/login" class="top-login">로그인</RouterLink>
    </div>
  </header>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

import AppIcon from './AppIcon.vue'
import AppNotificationCenter from './AppNotificationCenter.vue'
import { logoutLocal } from '../../api/authApi'
import { currentUser, logout } from '../../composables/useAuth'

defineProps({
  sidebarOpen: {
    type: Boolean,
    default: true,
  },
})

defineEmits(['toggle-sidebar'])

const router = useRouter()
const avatarLetter = computed(() => (currentUser.value?.name || '?').slice(0, 1))
const isAdmin = computed(() => currentUser.value?.role === 'ADMIN')

const menuOpen = ref(false)
const menuRef = ref(null)

function toggleMenu() {
  menuOpen.value = !menuOpen.value
}

function closeMenu() {
  menuOpen.value = false
}

async function handleLogout() {
  closeMenu()
  try {
    await logoutLocal()
  } catch {
    // 로컬 로그아웃은 네트워크 상태와 무관하게 진행한다.
  }
  logout()
  router.push('/')
}

function handleClickOutside(event) {
  if (menuRef.value && !menuRef.value.contains(event.target)) {
    closeMenu()
  }
}

onMounted(() => document.addEventListener('click', handleClickOutside))
onBeforeUnmount(() => document.removeEventListener('click', handleClickOutside))
</script>

<style scoped>
.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  height: 50px;
  padding: 0 1.1rem;
  background: var(--color-white);
  border-bottom: 1px solid #e1e8ea;
}

.top-left {
  display: flex;
  align-items: center;
  gap: 1rem;
}

.top-brand {
  display: inline-flex;
  align-items: center;
  gap: 0.38rem;
  color: #008078;
  font-size: 1rem;
  font-weight: var(--font-weight-extrabold);
  text-decoration: none;
}

.menu-btn {
  display: inline-flex;
  flex-direction: column;
  justify-content: center;
  gap: 3px;
  width: 28px;
  height: 28px;
  padding: 0;
  border: 0;
  background: transparent;
  cursor: pointer;
}

.menu-btn span {
  width: 13px;
  height: 1.5px;
  margin-left: 0.15rem;
  border-radius: var(--radius-pill);
  background: #38464d;
}

.top-right {
  display: flex;
  align-items: center;
  gap: 0.7rem;
}

/* 사용자 메뉴 */
.user-menu {
  position: relative;
}

.top-user {
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  padding: 0.25rem 0.5rem;
  border: 1px solid transparent;
  border-radius: var(--radius-pill);
  background: transparent;
  color: #1f2b34;
  font-size: 0.82rem;
  font-weight: var(--font-weight-bold);
  cursor: pointer;
  transition: background var(--duration-fast), border-color var(--duration-fast);
}

.top-user:hover,
.top-user.active {
  background: #f1f7f3;
  border-color: #dbe7df;
}

.top-chevron {
  font-size: 0.9rem;
  transition: transform var(--duration-moderate) ease;
}

.top-chevron.open {
  transform: rotate(180deg);
}

.top-avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  border-radius: var(--radius-round);
  background: linear-gradient(135deg, var(--color-primary), #4caf7d);
  color: var(--color-white);
  font-weight: var(--font-weight-extrabold);
  font-size: 0.72rem;
}

.top-name.admin {
  color: #1d4ed8;
}

.top-avatar img,
.dd-avatar img {
  width: 100%;
  height: 100%;
  border-radius: inherit;
  object-fit: cover;
}

.top-login {
  color: var(--color-primary);
  font-size: 0.85rem;
  font-weight: var(--font-weight-bold);
  text-decoration: none;
}
.top-login:hover { text-decoration: underline; }

/* 드롭다운 */
.user-dropdown {
  position: absolute;
  top: calc(100% + 10px);
  right: 0;
  z-index: 50;
  width: 230px;
  padding: var(--space-5);
  border: 1px solid var(--color-border-card);
  border-radius: var(--radius-xl);
  background: var(--color-white);
  box-shadow: 0 18px 44px rgb(37 48 51 / 16%);
}

/* 말풍선 꼭지 */
.user-dropdown::before {
  content: '';
  position: absolute;
  top: -6px;
  right: 22px;
  width: 12px;
  height: 12px;
  background: var(--color-white);
  border-left: 1px solid var(--color-border-card);
  border-top: 1px solid var(--color-border-card);
  transform: rotate(45deg);
}

.dd-head {
  display: flex;
  align-items: center;
  gap: var(--space-5);
  padding: var(--space-4) var(--space-4) var(--space-5);
}

.dd-avatar {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  border-radius: var(--radius-round);
  background: linear-gradient(135deg, var(--color-primary), #4caf7d);
  color: var(--color-white);
  font-weight: var(--font-weight-extrabold);
  font-size: 0.95rem;
  flex-shrink: 0;
}

.dd-info { display: flex; flex-direction: column; min-width: 0; }
.dd-info strong { font-size: 0.9rem; color: var(--color-text-heading); }
.dd-info small {
  font-size: 0.74rem;
  color: var(--color-text-dim);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dd-divider {
  height: 1px;
  margin: var(--space-2) 0;
  background: #eef2ea;
}

.dd-item {
  display: flex;
  align-items: center;
  gap: 9px;
  width: 100%;
  padding: 9px var(--space-5);
  border: 0;
  border-radius: var(--radius-9);
  background: transparent;
  color: #2d3b34;
  font-size: 0.86rem;
  font-weight: var(--font-weight-semibold);
  text-align: left;
  text-decoration: none;
  cursor: pointer;
  transition: background var(--duration-instant);
}

.dd-item:hover { background: #f1f7f3; }
.dd-item.danger { color: #c0492f; }
.dd-item.danger:hover { background: #fcefec; }

.dd-icon { font-size: 1rem; width: 18px; text-align: center; }

/* 드롭다운 트랜지션 */
.dropdown-enter-active,
.dropdown-leave-active {
  transition: opacity var(--duration-fast) ease, transform var(--duration-fast) ease;
}
.dropdown-enter-from,
.dropdown-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

@media (max-width: 760px) {
  .topbar {
    padding: 0 0.9rem;
  }

  .top-name {
    display: none;
  }
}
</style>
