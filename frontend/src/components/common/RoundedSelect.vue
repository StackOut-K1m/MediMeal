<!--
  둥근 펼침 목록 드롭다운.
  네이티브 <select>의 펼침 목록은 OS가 그려 모서리를 둥글게 못 만들기 때문에 div로 구현한다.
  options: [{ value, label }] · v-model 로 값 바인딩.
  variant: 'bordered'(자체 테두리) | 'bare'(스테퍼 안에 들어가도록 테두리 최소화)
-->
<template>
  <div ref="root" class="rselect" :class="[variant, { open }]">
    <button type="button" class="rselect-trigger" :aria-label="ariaLabel"
      aria-haspopup="listbox" :aria-expanded="open" @click="open = !open">
      <span class="rselect-label">{{ selectedLabel }}</span>
      <span class="rselect-caret">▾</span>
    </button>
    <ul v-if="open" class="rselect-menu" role="listbox">
      <li v-for="opt in options" :key="opt.value" role="option"
        :aria-selected="opt.value === modelValue"
        class="rselect-item" :class="{ selected: opt.value === modelValue }"
        @click="choose(opt.value)">
        {{ opt.label }}
      </li>
    </ul>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

const props = defineProps({
  modelValue: { type: [Number, String], default: null },
  options: { type: Array, default: () => [] },
  variant: { type: String, default: 'bordered' },
  ariaLabel: { type: String, default: '' },
})
const emit = defineEmits(['update:modelValue'])

const root = ref(null)
const open = ref(false)
const selectedLabel = computed(() => {
  const found = props.options.find((o) => o.value === props.modelValue)
  return found ? found.label : (props.options[0]?.label ?? '')
})
function choose(value) {
  emit('update:modelValue', value)
  open.value = false
}
function onOutside(e) {
  if (root.value && !root.value.contains(e.target)) open.value = false
}
onMounted(() => document.addEventListener('click', onOutside))
onBeforeUnmount(() => document.removeEventListener('click', onOutside))
</script>

<style scoped>
.rselect { position: relative; width: 100%; }

.rselect-trigger {
  width: 100%;
  display: flex;
  align-items: center;
  gap: var(--space-3);
  background: var(--color-white);
  color: var(--color-ink-soft);
  font: inherit;
  cursor: pointer;
}
.rselect-label { flex: 1; min-width: 0; }
.rselect-caret { color: var(--color-text-dim); font-size: 0.7rem; transition: transform var(--duration-moderate); }
.rselect.open .rselect-caret { transform: rotate(180deg); }

/* 자체 테두리 (정기 등록 필드 등) */
.rselect.bordered .rselect-trigger {
  min-height: 44px;
  padding: 0 0.7rem;
  border: 1px solid var(--color-border-cool-soft);
  border-radius: var(--radius-sm);
  font-size: 0.9rem;
}
.rselect.bordered.open .rselect-trigger {
  border-color: var(--color-accent);
  box-shadow: 0 0 0 3px rgb(0 143 138 / 12%);
}

/* 스테퍼(− 선택 +) 안에 들어가는 형태: 좌우 구분선만 */
.rselect.bare .rselect-trigger {
  min-height: 54px;
  border: 0;
  border-left: 1px solid var(--color-border-pale);
  border-right: 1px solid var(--color-border-pale);
  justify-content: center;
  font-weight: var(--font-weight-bold);
}
.rselect.bare .rselect-label { flex: 0 1 auto; text-align: center; }

.rselect-menu {
  position: absolute;
  top: calc(100% + 6px);
  left: 0;
  right: 0;
  z-index: 50;
  margin: 0;
  padding: var(--space-3);
  list-style: none;
  background: var(--color-white);
  border: 1px solid #e1e9e4;
  border-radius: var(--radius-lg);
  box-shadow: 0 14px 32px rgb(20 40 35 / 16%);
  max-height: 240px;
  overflow-y: auto;
}

.rselect-item {
  padding: 0.5rem 0.6rem;
  border-radius: var(--radius-sm);
  font-size: 0.86rem;
  color: var(--color-option-text);
  text-align: center;
  white-space: nowrap;
  cursor: pointer;
  transition: background var(--duration-instant), color var(--duration-instant);
}
.rselect-item:hover { background: #eef6f3; }
.rselect-item.selected { background: #e3f1ee; color: var(--color-accent); font-weight: var(--font-weight-bold); }
</style>
