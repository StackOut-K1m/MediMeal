<template>
  <div class="chat-widget">
    <button class="chat-toggle" type="button" :aria-expanded="open" @click="open = !open">
      <AppIcon name="bot" :size="20" />
      <span>{{ open ? '닫기' : '챗봇' }}</span>
    </button>

    <section v-if="open" class="chat-panel" aria-label="MediMeal 챗봇">
      <header class="chat-panel-header">
        <div class="chat-header-main">
          <div class="chat-header-copy">
            <div class="chat-header-badge">기록 기반 답변</div>
            <strong>MediMeal 챗봇</strong>
            <p>오늘 기록을 기준으로 답변해 드립니다.</p>
          </div>

          <div class="chat-header-actions">
            <button
              class="chat-faq-toggle"
              type="button"
              :aria-expanded="showFaq"
              @click="showFaq = !showFaq"
            >
              <span>FAQ</span>
              <span class="chat-faq-toggle-caption">{{ showFaq ? '닫기' : '보기' }}</span>
            </button>
          </div>
        </div>

        <div v-if="showFaq" class="chat-faq-panel">
          <button
            v-for="suggestion in starterSuggestions"
            :key="suggestion"
            class="chat-faq-button"
            type="button"
            :disabled="loading || !currentUser"
            @click="sendMessage(suggestion.replaceAll('\n', ' '), suggestion.replaceAll('\n', ' '))"
          >
            <span class="chat-faq-button-kicker">추천 질문</span>
            <span class="chat-faq-button-label">{{ suggestion }}</span>
          </button>
        </div>
      </header>

      <div v-if="!currentUser" class="chat-login-guide">
        <strong>로그인 후 이용 가능합니다.</strong>
        <p>식단과 복약 기록을 바탕으로 개인화된 답변과 기록 보조를 제공합니다.</p>
      </div>

      <template v-else>
        <div ref="messagesRef" class="chat-messages">
          <div v-if="messages.length === 0" class="chat-empty">
            <div class="chat-empty-card">
              <p class="chat-empty-title">무엇을 도와드릴까요?</p>
              <p class="chat-empty-text">식단, 복약, 프로필 기록에 대해 자연스럽게 말씀해 주세요.</p>
            </div>
          </div>

          <div
            v-for="message in messages"
            :key="message.id"
            class="chat-message"
            :class="message.role"
          >
            <div class="chat-message-content">{{ message.content }}</div>
            <div
              v-if="message.role === 'assistant' && visibleOptions(message.options).length"
              class="chat-options"
            >
              <p class="chat-options-title">선택 가능한 항목</p>
              <button
                v-for="option in visibleOptions(message.options)"
                :key="`${message.id}-${option.value}`"
                class="chat-option-button"
                type="button"
                :disabled="loading || message.optionsDisabled"
                @click="selectOption(message.id, option)"
              >
                <span class="chat-option-label">{{ option.label }}</span>
                <span class="chat-option-arrow">바로 선택</span>
              </button>
              <p v-if="hasHiddenOptions(message.options)" class="chat-options-caption">
                검색 후보가 많아 상위 5개만 표시했습니다.
              </p>
            </div>
          </div>

          <div v-if="loading" class="chat-message assistant loading">
            <div class="chat-loading">
              <span class="chat-loading-dots">
                <span></span>
                <span></span>
                <span></span>
              </span>
              <span>답변을 준비하고 있습니다.</span>
            </div>
          </div>
        </div>

        <p v-if="errorMsg" class="chat-error">{{ errorMsg }}</p>

        <form class="chat-form" @submit.prevent="submitMessage">
          <input
            v-model="draft"
            type="text"
            placeholder="오늘 식단 어때?"
            :disabled="loading"
          />
          <button type="submit" :disabled="loading || !draft.trim()">전송</button>
        </form>
      </template>
    </section>
  </div>
</template>

<script setup>
import { inject, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'

import { sendChatMessage } from '../../api/chatApi.js'
import AppIcon from './AppIcon.vue'

const auth = inject('auth')
const currentUser = auth?.currentUser
const open = ref(false)
const draft = ref('')
const loading = ref(false)
const errorMsg = ref('')
const messages = ref([])
const messagesRef = ref(null)
const showFaq = ref(false)
const starterSuggestions = [
  '오늘 영양소 및 열량 분석',
  '오늘 복약 기준 주의사항',
  '새로운 음식 또는 약물 기록하기',
  '기록한 음식 또는 약물 삭제하기',
]
let nextId = 1

function openChat() {
  open.value = true
}

function scrollToBottom() {
  nextTick(() => {
    const element = messagesRef.value
    if (!element) {
      return
    }
    element.scrollTop = element.scrollHeight
  })
}

onMounted(() => window.addEventListener('medimeal:open-chat', openChat))
onBeforeUnmount(() => window.removeEventListener('medimeal:open-chat', openChat))

watch(open, (isOpen) => {
  if (isOpen) {
    scrollToBottom()
  }
})

watch(messages, scrollToBottom, { deep: true })
watch(loading, (isLoading) => {
  if (isLoading) {
    scrollToBottom()
  }
})

function todayString() {
  const today = new Date()
  const offset = today.getTimezoneOffset() * 60000
  return new Date(today.getTime() - offset).toISOString().slice(0, 10)
}

function visibleOptions(options) {
  return Array.isArray(options) ? options.slice(0, 5) : []
}

function hasHiddenOptions(options) {
  return Array.isArray(options) && options.length > 5
}

async function submitMessage() {
  const message = draft.value.trim()
  await sendMessage(message, message)
}

async function sendMessage(message, displayText) {
  const userId = currentUser.value?.userId
  if (!message || !userId) {
    return
  }

  errorMsg.value = ''
  draft.value = ''
  messages.value.push({ id: nextId++, role: 'user', content: displayText })
  loading.value = true

  try {
    const { data } = await sendChatMessage({
      userId,
      date: todayString(),
      message,
    })
    messages.value.push({
      id: nextId++,
      role: 'assistant',
      content: data.answer || '답변을 생성하지 못했습니다.',
      options: Array.isArray(data.options) ? data.options : [],
      optionsDisabled: false,
    })
  } catch (error) {
    errorMsg.value = error.response?.data?.message || '챗봇 응답을 불러오지 못했습니다.'
  } finally {
    loading.value = false
  }
}

async function selectOption(messageId, option) {
  const target = messages.value.find((message) => message.id === messageId)
  if (!target || target.optionsDisabled || loading.value) {
    return
  }

  target.optionsDisabled = true
  await sendMessage(option.value, option.label)
}
</script>

<style scoped>
.chat-widget {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 30;
}

.chat-toggle {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  min-width: 64px;
  min-height: 48px;
  padding: 0 var(--space-9);
  color: var(--color-white);
  border: 0;
  border-radius: var(--radius-pill);
  background: var(--color-primary);
  box-shadow: 0 8px 22px rgb(47 125 81 / 28%);
  font-weight: var(--font-weight-extrabold);
  cursor: pointer;
}

.chat-panel {
  position: absolute;
  right: 0;
  bottom: 62px;
  display: flex;
  flex-direction: column;
  width: min(595px, calc(100vw - 32px));
  height: min(730px, calc(100vh - 90px));
  overflow: hidden;
  border: 1px solid var(--color-border-green-soft);
  border-radius: var(--radius-3xl);
  background: var(--color-white);
  box-shadow: 0 18px 48px rgb(37 48 51 / 18%);
}

.chat-panel-header {
  display: grid;
  gap: var(--space-6);
  padding: var(--space-9) var(--space-10) var(--space-8);
  border-bottom: 1px solid #e2ece0;
  background: linear-gradient(180deg, #f4faf4 0%, #f8fbf7 100%);
}

.chat-header-main {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-6);
}

.chat-header-copy {
  display: grid;
  gap: 5px;
}

.chat-header-badge {
  width: fit-content;
  padding: 5px var(--space-5);
  color: var(--color-primary);
  border-radius: var(--radius-pill);
  background: #e8f4eb;
  font-size: var(--font-size-2xs);
  font-weight: var(--font-weight-extrabold);
}

.chat-panel-header strong {
  display: block;
  color: #1f2f27;
  font-size: var(--font-size-lg);
}

.chat-panel-header p {
  margin: 0;
  color: #66756d;
  font-size: var(--font-size-sm);
}

.chat-header-actions {
  flex-shrink: 0;
}

.chat-faq-toggle {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  padding: var(--space-5) var(--space-6);
  color: #264031;
  border: 1px solid #d7e6d8;
  border-radius: var(--radius-xl);
  background: linear-gradient(180deg, #f8fbf8 0%, #f1f7f2 100%);
  font-size: var(--font-size-sm);
  font-weight: var(--font-weight-extrabold);
  cursor: pointer;
}

.chat-faq-toggle:hover {
  border-color: #bbd0be;
  background: linear-gradient(180deg, #f3f9f4 0%, #edf5ef 100%);
}

.chat-faq-toggle-caption {
  color: #6b7b72;
  font-size: var(--font-size-2xs);
  font-weight: var(--font-weight-bold);
}

.chat-faq-panel {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-4);
}

.chat-faq-button {
  display: grid;
  gap: var(--space-2);
  min-height: 68px;
  padding: var(--space-5) var(--space-5) 9px;
  color: #22352a;
  border: 1px solid #d6e6d7;
  border-radius: var(--radius-xl);
  background:
    radial-gradient(circle at top right, rgb(111 182 136 / 16%), transparent 46%),
    linear-gradient(180deg, var(--color-white) 0%, #f4faf5 100%);
  box-shadow: 0 12px 26px rgb(47 125 81 / 8%);
  text-align: left;
  cursor: pointer;
  transition: transform var(--duration-normal) ease, box-shadow var(--duration-normal) ease, border-color var(--duration-normal) ease;
}

.chat-faq-button:hover:not(:disabled) {
  transform: translateY(-1px);
  border-color: #a9c7b0;
  box-shadow: 0 16px 30px rgb(47 125 81 / 14%);
}

.chat-faq-button-kicker {
  color: #5d7f68;
  font-size: 10px;
  font-weight: var(--font-weight-extrabold);
  letter-spacing: 0.02em;
}

.chat-faq-button-label {
  font-size: var(--font-size-xs);
  font-weight: var(--font-weight-extrabold);
  line-height: 1.35;
  white-space: pre-line;
}

.chat-faq-button:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.chat-login-guide,
.chat-empty,
.chat-error {
  margin: 0;
  color: #5b6b70;
  font-size: var(--font-size-md);
  line-height: 1.55;
}

.chat-login-guide {
  margin: var(--space-8);
  padding: var(--space-9);
  border: 1px solid #e1ebe0;
  border-radius: var(--radius-3xl);
  background: #f8fbf7;
}

.chat-login-guide strong {
  display: block;
  margin-bottom: var(--space-3);
  color: #203126;
  font-size: var(--font-size-md);
}

.chat-login-guide p {
  margin: 0;
}

.chat-messages {
  display: grid;
  flex: 1 1 auto;
  gap: var(--space-6);
  min-height: 0;
  max-height: none;
  overflow-y: auto;
  padding: var(--space-9) var(--space-9) var(--space-7);
  align-content: start;
  grid-auto-rows: max-content;
  background: linear-gradient(180deg, #fcfdfc 0%, var(--color-surface-subtle) 100%);
}

.chat-empty-card {
  display: grid;
  gap: var(--space-4);
  padding: var(--space-9);
  border: 1px solid #e3ece1;
  border-radius: var(--radius-3xl);
  background: var(--color-white);
  box-shadow: 0 10px 28px rgb(47 125 81 / 8%);
}

.chat-empty-title {
  margin: 0;
  color: #203126;
  font-size: var(--font-size-base-sm);
  font-weight: var(--font-weight-extrabold);
}

.chat-empty-text {
  margin: 0;
  color: #63726a;
}

.chat-message {
  width: fit-content;
  max-width: 88%;
  padding: var(--space-6) var(--space-7);
  border-radius: var(--radius-3xl);
  font-size: var(--font-size-md);
  line-height: 1.55;
  white-space: pre-wrap;
  box-shadow: 0 8px 22px rgb(37 48 51 / 6%);
}

.chat-message-content {
  word-break: break-word;
}

.chat-message.user {
  justify-self: end;
  color: var(--color-white);
  border-top-right-radius: 8px;
  background: linear-gradient(180deg, #358857 0%, var(--color-primary) 100%);
}

.chat-message.assistant {
  justify-self: start;
  color: var(--color-text);
  border: 1px solid #e1ebe0;
  border-top-left-radius: 8px;
  background: var(--color-white);
}

.chat-message.assistant.loading {
  min-width: 220px;
}

.chat-options {
  display: grid;
  gap: var(--space-4);
  margin-top: var(--space-6);
}

.chat-options-title {
  margin: 0 0 var(--space-1);
  color: #66756d;
  font-size: var(--font-size-xs);
  font-weight: var(--font-weight-bold);
}

.chat-option-button {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-6);
  min-height: 46px;
  padding: var(--space-6) var(--space-7);
  color: #1f3b2c;
  border: 1px solid #cfe1d2;
  border-radius: var(--radius-2xl);
  background: linear-gradient(180deg, #fdfefd 0%, #f1f8f2 100%);
  font-size: var(--font-size-sm);
  font-weight: var(--font-weight-bold);
  text-align: left;
  box-shadow: 0 10px 22px rgb(47 125 81 / 8%);
  cursor: pointer;
  transition: transform var(--duration-fast) ease, box-shadow var(--duration-fast) ease, border-color var(--duration-fast) ease;
}

.chat-option-button:hover:enabled {
  transform: translateY(-1px);
  border-color: #a8c7af;
  box-shadow: 0 14px 28px rgb(47 125 81 / 12%);
}

.chat-option-label {
  flex: 1;
}

.chat-option-arrow {
  flex-shrink: 0;
  padding: var(--space-3) 9px;
  color: var(--color-primary);
  border-radius: var(--radius-pill);
  background: #e8f4eb;
  font-size: 10px;
  font-weight: var(--font-weight-extrabold);
}

.chat-options-caption {
  margin: 0;
  color: #7a877f;
  font-size: var(--font-size-2xs);
}

.chat-option-button:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.chat-loading {
  display: inline-flex;
  align-items: center;
  gap: var(--space-5);
}

.chat-loading-dots {
  display: inline-flex;
  gap: var(--space-2);
}

.chat-loading-dots span {
  width: 7px;
  height: 7px;
  border-radius: var(--radius-pill);
  background: #8aa393;
  animation: chat-bounce 1.1s infinite ease-in-out;
}

.chat-loading-dots span:nth-child(2) {
  animation-delay: 0.15s;
}

.chat-loading-dots span:nth-child(3) {
  animation-delay: 0.3s;
}

.chat-error {
  margin: 0 var(--space-9) var(--space-6);
  color: #8b2020;
}

.chat-form {
  display: grid;
  flex-shrink: 0;
  grid-template-columns: 1fr auto;
  gap: var(--space-4);
  padding: var(--space-7);
  border-top: 1px solid #e2ece0;
  background: #fbfdfb;
}

.chat-form input {
  min-height: 44px;
  padding: 0 var(--space-7);
  color: #203126;
  border: 1px solid #cfe0cf;
  border-radius: var(--radius-lg);
  background: var(--color-white);
  outline: none;
}

.chat-form input:focus {
  border-color: #92b39a;
  box-shadow: 0 0 0 3px rgb(47 125 81 / 10%);
}

.chat-form button {
  min-height: 44px;
  padding: 0 var(--space-8);
  color: var(--color-white);
  border: 0;
  border-radius: var(--radius-lg);
  background: linear-gradient(180deg, #3b9360 0%, var(--color-primary) 100%);
  font-weight: var(--font-weight-extrabold);
  box-shadow: 0 8px 18px rgb(47 125 81 / 20%);
  cursor: pointer;
}

.chat-form button:disabled {
  cursor: not-allowed;
  opacity: 0.55;
  box-shadow: none;
}

@media (max-width: 760px) {
  .chat-widget {
    right: 16px;
    bottom: 16px;
  }

  .chat-header-main {
    flex-direction: column;
    align-items: stretch;
  }

  .chat-header-actions {
    width: 100%;
  }

  .chat-faq-toggle {
    justify-content: space-between;
  }

  .chat-faq-panel {
    grid-template-columns: 1fr;
  }
}

@keyframes chat-bounce {
  0%,
  80%,
  100% {
    transform: translateY(0);
    opacity: 0.45;
  }
  40% {
    transform: translateY(-3px);
    opacity: 1;
  }
}
</style>
