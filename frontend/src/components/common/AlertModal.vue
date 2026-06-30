<template>
  <Teleport to="body">
    <Transition name="notice-fade">
      <div v-if="open" class="notice-backdrop" @click.self="$emit('close')">
        <div class="notice-card" role="alertdialog" aria-modal="true">
          <div class="notice-icon">✓</div>
          <h3 class="notice-title">{{ title }}</h3>
          <p v-if="message" class="notice-message">{{ message }}</p>
          <button ref="confirmBtn" type="button" class="notice-btn" @click="$emit('close')">확인</button>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup>
import { nextTick, ref, watch } from 'vue'

const props = defineProps({
  open: { type: Boolean, default: false },
  title: { type: String, default: '알림' },
  message: { type: String, default: '' },
})
defineEmits(['close'])

const confirmBtn = ref(null)
watch(
  () => props.open,
  (open) => {
    if (open) nextTick(() => confirmBtn.value?.focus())
  }
)
</script>

<style scoped>
.notice-backdrop {
  position: fixed;
  inset: 0;
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1rem;
  background: rgba(15, 31, 40, 0.45);
}

.notice-card {
  width: 100%;
  max-width: 320px;
  padding: 1.6rem 1.4rem 1.3rem;
  border-radius: var(--radius-2xl);
  background: var(--color-white);
  box-shadow: 0 18px 50px rgba(15, 31, 40, 0.25);
  text-align: center;
}

.notice-icon {
  width: 52px;
  height: 52px;
  margin: 0 auto 0.9rem;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-round);
  background: #e3f6f4;
  color: var(--color-accent);
  font-size: 1.6rem;
  font-weight: var(--font-weight-extrabold);
}

.notice-title {
  margin: 0 0 0.5rem;
  color: var(--color-ink);
  font-size: 1.05rem;
  font-weight: var(--font-weight-extrabold);
}

.notice-message {
  margin: 0 0 1.2rem;
  color: #45525c;
  font-size: 0.9rem;
  line-height: 1.5;
  white-space: pre-line;
}

.notice-btn {
  width: 100%;
  min-height: 44px;
  border: none;
  border-radius: var(--radius-9);
  background: var(--color-accent);
  color: var(--color-white);
  font-size: 0.95rem;
  font-weight: var(--font-weight-bold);
  cursor: pointer;
}

.notice-btn:hover {
  background: #007a76;
}

.notice-fade-enter-active,
.notice-fade-leave-active {
  transition: opacity var(--duration-normal) ease;
}

.notice-fade-enter-from,
.notice-fade-leave-to {
  opacity: 0;
}
</style>
