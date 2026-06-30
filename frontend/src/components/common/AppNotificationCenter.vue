<template>
  <div ref="centerRef" class="notification-center">
    <button
      type="button"
      class="notification-trigger"
      :class="{ active: open }"
      aria-label="알림"
      aria-haspopup="dialog"
      :aria-expanded="open"
      @click="toggle"
    >
      <AppIcon name="bell" :size="20" />
      <span v-if="unreadCount" class="notification-badge">{{ badgeText }}</span>
    </button>

    <transition name="dropdown">
      <section v-if="open" class="notification-panel" aria-label="알림 센터">
        <header class="notification-head">
          <div>
            <strong>{{ settingsOpen ? '알림 설정' : '알림' }}</strong>
            <span v-if="!settingsOpen && unreadCount">새 알림 {{ unreadCount }}개</span>
          </div>
          <div class="head-actions">
            <button
              v-if="!settingsOpen && unreadCount"
              type="button"
              class="read-all"
              :disabled="readingAll"
              @click="readAll"
            >모두 읽음</button>
            <button type="button" class="settings-button" :aria-label="settingsOpen ? '알림 목록' : '알림 설정'"
              @click="toggleSettings">
              <AppIcon :name="settingsOpen ? 'list' : 'settings'" :size="17" />
            </button>
          </div>
        </header>

        <form v-if="settingsOpen" class="settings-form" @submit.prevent="saveSettings">
          <div v-if="settingsLoading" class="notification-state compact-state">설정을 불러오는 중입니다.</div>
          <template v-else>
            <p class="settings-guide">정기 식품과 복약 알림이 표시될 시간을 설정합니다.</p>
            <div class="time-grid">
              <label><span>아침</span><input v-model="settingsForm.morningTime" type="time" required /></label>
              <label><span>점심</span><input v-model="settingsForm.lunchTime" type="time" required /></label>
              <label><span>간식</span><input v-model="settingsForm.snackTime" type="time" required /></label>
              <label><span>저녁</span><input v-model="settingsForm.dinnerTime" type="time" required /></label>
              <label><span>취침 전</span><input v-model="settingsForm.bedtimeTime" type="time" required /></label>
            </div>
            <label class="retention-field">
              <span>알림 보관 기간</span>
              <select v-model.number="settingsForm.retentionDays">
                <option :value="7">7일</option>
                <option :value="30">30일</option>
                <option :value="90">90일</option>
              </select>
            </label>
            <p v-if="settingsMessage" :class="['settings-message', { error: settingsError }]">{{ settingsMessage }}</p>
            <button type="submit" class="save-settings" :disabled="settingsSaving">
              {{ settingsSaving ? '저장 중...' : '설정 저장' }}
            </button>
          </template>
        </form>
        <div v-else-if="loading && !items.length" class="notification-state">알림을 불러오는 중입니다.</div>
        <div v-else-if="errorMessage && !items.length" class="notification-state error">{{ errorMessage }}</div>
        <div v-else-if="!items.length" class="notification-state">
          <AppIcon name="bell" :size="28" />
          <strong>새 알림이 없습니다.</strong>
          <span>정기 식품과 복약 시간이 되면 알려드릴게요.</span>
        </div>
        <div v-else class="notification-list">
          <button
            v-for="item in items"
            :key="item.id"
            type="button"
            class="notification-item"
            :class="{ unread: !item.read }"
            @click="openNotification(item)"
          >
            <span class="notification-type" :class="item.type.toLowerCase()">
              <AppIcon :name="notificationIcon(item.type)" :size="17" />
            </span>
            <span class="notification-copy">
              <span class="notification-title">{{ item.title }}</span>
              <span class="notification-message">{{ item.message }}</span>
              <span class="notification-date">{{ formatDate(item) }}</span>
            </span>
            <span v-if="!item.read" class="unread-dot" aria-label="읽지 않음"></span>
          </button>
          <button v-if="hasReadItems" type="button" class="delete-read" :disabled="deletingRead" @click="removeRead">
            <AppIcon name="trash" :size="14" /> 읽은 알림 삭제
          </button>
        </div>
      </section>
    </transition>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

import AppIcon from './AppIcon.vue'
import {
  deleteReadNotifications,
  getNotificationSettings,
  getNotifications,
  markAllNotificationsRead,
  markNotificationRead,
  updateNotificationSettings,
} from '../../api/notificationApi'
import { currentUser } from '../../composables/useAuth'

const POLL_INTERVAL = 60_000
const SLOT_LABELS = {
  BREAKFAST: '아침',
  MORNING: '아침',
  LUNCH: '점심',
  SNACK: '간식',
  DINNER: '저녁',
  BEDTIME: '취침 전',
  POSTED: '공지',
  REPLIED: '답변',
}

const router = useRouter()
const centerRef = ref(null)
const open = ref(false)
const loading = ref(false)
const readingAll = ref(false)
const deletingRead = ref(false)
const settingsOpen = ref(false)
const settingsLoading = ref(false)
const settingsSaving = ref(false)
const settingsMessage = ref('')
const settingsError = ref(false)
const settingsForm = reactive({
  morningTime: '08:00', lunchTime: '12:00', snackTime: '15:00',
  dinnerTime: '18:00', bedtimeTime: '22:00', retentionDays: 30,
})
const items = ref([])
const unreadCount = ref(0)
const errorMessage = ref('')
let pollTimer

const badgeText = computed(() => (unreadCount.value > 99 ? '99+' : String(unreadCount.value)))
const hasReadItems = computed(() => items.value.some((item) => item.read))

async function loadNotifications() {
  const userId = currentUser.value?.userId
  if (!userId || loading.value) return

  loading.value = true
  errorMessage.value = ''
  try {
    const { data } = await getNotifications(userId)
    items.value = data?.items || []
    unreadCount.value = Number(data?.unreadCount || 0)
  } catch {
    errorMessage.value = '알림을 불러오지 못했습니다.'
  } finally {
    loading.value = false
  }
}

function toggle() {
  open.value = !open.value
  if (open.value) loadNotifications()
}

async function toggleSettings() {
  settingsOpen.value = !settingsOpen.value
  settingsMessage.value = ''
  if (!settingsOpen.value) return
  const userId = currentUser.value?.userId
  if (!userId) return
  settingsLoading.value = true
  try {
    const { data } = await getNotificationSettings(userId)
    Object.assign(settingsForm, data)
  } catch {
    settingsError.value = true
    settingsMessage.value = '알림 설정을 불러오지 못했습니다.'
  } finally {
    settingsLoading.value = false
  }
}

async function saveSettings() {
  const userId = currentUser.value?.userId
  if (!userId || settingsSaving.value) return
  settingsSaving.value = true
  settingsError.value = false
  settingsMessage.value = ''
  try {
    const { data } = await updateNotificationSettings(userId, { ...settingsForm })
    Object.assign(settingsForm, data)
    settingsMessage.value = '알림 설정을 저장했습니다.'
    await loadNotifications()
  } catch (error) {
    settingsError.value = true
    settingsMessage.value = error.response?.data?.message || '알림 설정 저장에 실패했습니다.'
  } finally {
    settingsSaving.value = false
  }
}

async function removeRead() {
  const userId = currentUser.value?.userId
  if (!userId || deletingRead.value || !window.confirm('읽은 알림을 모두 삭제할까요?')) return
  deletingRead.value = true
  try {
    await deleteReadNotifications(userId)
    items.value = items.value.filter((item) => !item.read)
  } catch {
    errorMessage.value = '읽은 알림 삭제에 실패했습니다.'
  } finally {
    deletingRead.value = false
  }
}

async function openNotification(item) {
  const userId = currentUser.value?.userId
  if (!item.read && userId) {
    try {
      await markNotificationRead(userId, item.id)
      item.read = true
      unreadCount.value = Math.max(0, unreadCount.value - 1)
    } catch {
      errorMessage.value = '읽음 처리에 실패했습니다.'
    }
  }
  open.value = false
  if (item.targetUrl) router.push(item.targetUrl)
}

async function readAll() {
  const userId = currentUser.value?.userId
  if (!userId || readingAll.value) return

  readingAll.value = true
  try {
    await markAllNotificationsRead(userId)
    items.value = items.value.map((item) => ({ ...item, read: true }))
    unreadCount.value = 0
  } catch {
    errorMessage.value = '전체 읽음 처리에 실패했습니다.'
  } finally {
    readingAll.value = false
  }
}

function formatDate(item) {
  const today = new Date().toLocaleDateString('en-CA')
  const dateLabel = item.scheduleDate === today ? '오늘' : item.scheduleDate
  return `${dateLabel} · ${SLOT_LABELS[item.scheduleSlot] || item.scheduleSlot}`
}

function notificationIcon(type) {
  if (type === 'MEDICATION') return 'pill'
  if (type === 'NOTICE') return 'megaphone'
  if (type === 'INQUIRY') return 'message-circle'
  return 'utensils'
}

function handleClickOutside(event) {
  if (centerRef.value && !centerRef.value.contains(event.target)) open.value = false
}

function handleKeydown(event) {
  if (event.key === 'Escape') open.value = false
}

onMounted(() => {
  loadNotifications()
  pollTimer = window.setInterval(loadNotifications, POLL_INTERVAL)
  document.addEventListener('click', handleClickOutside)
  document.addEventListener('keydown', handleKeydown)
})

onBeforeUnmount(() => {
  window.clearInterval(pollTimer)
  document.removeEventListener('click', handleClickOutside)
  document.removeEventListener('keydown', handleKeydown)
})
</script>

<style scoped>
.notification-center {
  position: relative;
}

.notification-trigger {
  position: relative;
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  padding: 0;
  border: 1px solid transparent;
  border-radius: var(--radius-round);
  background: transparent;
  color: #46534e;
  cursor: pointer;
}

.notification-trigger:hover,
.notification-trigger.active {
  border-color: #dbe7df;
  background: #f1f7f3;
  color: var(--color-primary);
}

.notification-badge {
  position: absolute;
  top: -3px;
  right: -4px;
  display: grid;
  place-items: center;
  min-width: 17px;
  height: 17px;
  padding: 0 var(--space-2);
  border: 2px solid var(--color-white);
  border-radius: var(--radius-pill);
  background: #e05252;
  color: var(--color-white);
  font-size: 0.62rem;
  font-weight: var(--font-weight-extrabold);
  line-height: 1;
}

.notification-panel {
  position: absolute;
  top: calc(100% + 10px);
  right: 0;
  z-index: 60;
  width: min(370px, calc(100vw - 24px));
  overflow: hidden;
  border: 1px solid #e1e9e4;
  border-radius: var(--radius-2xl);
  background: var(--color-white);
  box-shadow: 0 18px 44px rgb(37 48 51 / 18%);
}

.notification-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: var(--space-8) 17px 13px;
  border-bottom: 1px solid #edf1ee;
}

.notification-head div {
  display: flex;
  align-items: baseline;
  gap: var(--space-4);
}

.notification-head strong {
  color: var(--color-text-heading);
  font-size: 1rem;
}

.notification-head span {
  color: #73827d;
  font-size: 0.73rem;
}

.head-actions {
  display: flex;
  align-items: center;
  gap: 5px;
}

.settings-button {
  display: grid;
  place-items: center;
  width: 29px;
  height: 29px;
  padding: 0;
  border: 0;
  border-radius: var(--radius-sm);
  background: #f1f6f3;
  color: #53615c;
  cursor: pointer;
}

.settings-button:hover { background: #e5efe9; color: var(--color-primary); }

.read-all {
  padding: var(--space-2);
  border: 0;
  background: transparent;
  color: var(--color-primary);
  font-size: 0.76rem;
  font-weight: var(--font-weight-bold);
  cursor: pointer;
}

.read-all:disabled { opacity: 0.5; }

.settings-form {
  padding: 15px 17px 17px;
}

.settings-guide {
  margin: 0 0 13px;
  color: #71807a;
  font-size: 0.75rem;
  line-height: 1.45;
}

.time-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 9px;
}

.time-grid label,
.retention-field {
  display: flex;
  flex-direction: column;
  gap: 5px;
  color: #46534e;
  font-size: 0.73rem;
  font-weight: var(--font-weight-bold);
}

.time-grid input,
.retention-field select {
  min-width: 0;
  height: 36px;
  padding: 0 9px;
  border: 1px solid #dce5df;
  border-radius: var(--radius-sm);
  background: var(--color-white);
  color: #293631;
  font: inherit;
}

.retention-field { margin-top: var(--space-6); }

.settings-message {
  margin: var(--space-5) 0 0;
  color: var(--color-primary);
  font-size: 0.73rem;
}

.settings-message.error { color: #bd4c3b; }

.save-settings {
  width: 100%;
  margin-top: var(--space-6);
  padding: var(--space-5);
  border: 0;
  border-radius: var(--radius-9);
  background: var(--color-primary);
  color: var(--color-white);
  font-size: 0.8rem;
  font-weight: var(--font-weight-extrabold);
  cursor: pointer;
}

.save-settings:disabled { opacity: 0.6; cursor: wait; }

.notification-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 7px;
  min-height: 190px;
  padding: var(--space-12);
  color: var(--color-text-soft);
  font-size: 0.8rem;
  text-align: center;
}

.notification-state strong { color: #43514c; font-size: 0.9rem; }
.notification-state.error { color: #bd4c3b; }
.notification-state.compact-state { min-height: 160px; }

.notification-list {
  max-height: 430px;
  overflow-y: auto;
}

.notification-item {
  position: relative;
  display: flex;
  align-items: flex-start;
  gap: 11px;
  width: 100%;
  padding: var(--space-7) 17px;
  border: 0;
  border-bottom: 1px solid #f0f3f1;
  background: var(--color-white);
  color: inherit;
  text-align: left;
  cursor: pointer;
}

.notification-item:last-child { border-bottom: 0; }
.notification-item:hover { background: #f7faf8; }
.notification-item.unread { background: #f1f8f4; }
.notification-item.unread:hover { background: #e9f4ed; }

.delete-read {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  width: 100%;
  padding: var(--space-5);
  border: 0;
  border-top: 1px solid #edf1ee;
  background: #fafcfb;
  color: #7c8984;
  font-size: 0.73rem;
  font-weight: var(--font-weight-bold);
  cursor: pointer;
}

.delete-read:hover { background: var(--color-surface-danger); color: #b84b3d; }

.notification-type {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  border-radius: var(--radius-md);
  background: #e8f3ec;
  color: var(--color-primary);
}

.notification-type.medication {
  background: #eef1fb;
  color: #5367a6;
}

.notification-type.notice {
  background: #fff2df;
  color: #b36a16;
}

.notification-type.inquiry {
  background: #e9f3fb;
  color: #3977a6;
}

.notification-copy {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
}

.notification-title {
  color: #24322d;
  font-size: 0.82rem;
  font-weight: var(--font-weight-extrabold);
}

.notification-message {
  margin-top: 3px;
  overflow: hidden;
  color: #53615c;
  font-size: 0.8rem;
  line-height: 1.45;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notification-date {
  margin-top: 5px;
  color: #929e9a;
  font-size: 0.69rem;
}

.unread-dot {
  width: 7px;
  height: 7px;
  margin-top: 5px;
  flex-shrink: 0;
  border-radius: var(--radius-round);
  background: #3d9664;
}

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
  .notification-panel {
    position: fixed;
    top: 58px;
    right: 12px;
  }
}
</style>
