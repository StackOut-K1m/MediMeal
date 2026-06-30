<template>
  <div ref="rootRef" class="app-date-picker">
    <button
      ref="triggerRef"
      type="button"
      class="date-picker-trigger"
      :class="{ open, empty: !modelValue }"
      :disabled="disabled"
      :tabindex="tabindex"
      :aria-label="ariaLabel"
      :aria-expanded="open"
      aria-haspopup="dialog"
      @click="toggle"
      @keydown.down.prevent="openPicker"
      @keydown.esc.prevent="closePicker"
    >
      <span>{{ displayText || formattedValue }}</span>
      <AppIcon name="calendar" :size="17" :stroke-width="1.8" />
    </button>

    <Teleport to="body">
      <Transition name="date-popover">
        <section
          v-if="open"
          ref="popoverRef"
          class="date-picker-popover"
          :style="popoverStyle"
          role="dialog"
          aria-label="날짜 선택 달력"
        >
          <header class="date-picker-head">
            <button type="button" class="month-arrow" aria-label="이전 달" :disabled="!canShift(-1)" @click="shiftMonth(-1)">‹</button>
            <div class="month-selectors">
              <select :value="viewYear" aria-label="연도 선택" @change="setYear">
                <option v-for="year in yearOptions" :key="year" :value="year">{{ year }}년</option>
              </select>
              <select :value="viewMonth" aria-label="월 선택" @change="setMonth">
                <option v-for="month in 12" :key="month" :value="month">{{ month }}월</option>
              </select>
            </div>
            <button type="button" class="month-arrow" aria-label="다음 달" :disabled="!canShift(1)" @click="shiftMonth(1)">›</button>
          </header>

          <div class="weekday-row" aria-hidden="true">
            <span v-for="day in WEEKDAYS" :key="day">{{ day }}</span>
          </div>
          <div class="date-grid">
            <button
              v-for="day in calendarDays"
              :key="day.value"
              type="button"
              class="date-cell"
              :class="{
                muted: !day.currentMonth,
                today: day.today,
                selected: day.selected,
              }"
              :disabled="day.disabled"
              :aria-label="day.ariaLabel"
              :aria-current="day.today ? 'date' : undefined"
              @click="selectDate(day.value)"
            >
              {{ day.number }}
            </button>
          </div>

          <footer class="date-picker-footer">
            <button type="button" :disabled="!isAllowed(todayValue)" @click="selectDate(todayValue)">오늘</button>
            <button type="button" @click="closePicker">닫기</button>
          </footer>
        </section>
      </Transition>
    </Teleport>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'

import AppIcon from './AppIcon.vue'

const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토']
const POPOVER_WIDTH = 304
const VIEWPORT_GUTTER = 12

const props = defineProps({
  modelValue: { type: String, default: '' },
  min: { type: String, default: '' },
  max: { type: String, default: '' },
  placeholder: { type: String, default: '날짜를 선택하세요' },
  displayText: { type: String, default: '' },
  ariaLabel: { type: String, default: '날짜 선택' },
  disabled: { type: Boolean, default: false },
  tabindex: { type: [Number, String], default: 0 },
})

const emit = defineEmits(['update:modelValue', 'change'])

const rootRef = ref(null)
const triggerRef = ref(null)
const popoverRef = ref(null)
const open = ref(false)
const popoverStyle = ref({})
const todayValue = toDateValue(new Date())
const viewDate = ref(firstOfMonth(resolveInitialDate()))

const viewYear = computed(() => viewDate.value.getFullYear())
const viewMonth = computed(() => viewDate.value.getMonth() + 1)
const formattedValue = computed(() => {
  if (!props.modelValue) return props.placeholder
  const parsed = parseDate(props.modelValue)
  if (!parsed) return props.modelValue
  return `${parsed.getFullYear()}.${String(parsed.getMonth() + 1).padStart(2, '0')}.${String(parsed.getDate()).padStart(2, '0')}`
})

const yearOptions = computed(() => {
  const currentYear = new Date().getFullYear()
  const minYear = validYear(props.min) || 1900
  const rawMax = validYear(props.max)
  const maxYear = rawMax && rawMax < 2200 ? rawMax : currentYear + 100
  const selectedYear = validYear(props.modelValue)
  const start = Math.min(minYear, selectedYear || minYear)
  const end = Math.max(maxYear, selectedYear || maxYear)
  return Array.from({ length: end - start + 1 }, (_, index) => start + index)
})

const calendarDays = computed(() => {
  const first = new Date(viewYear.value, viewMonth.value - 1, 1)
  const start = new Date(first)
  start.setDate(1 - first.getDay())
  return Array.from({ length: 42 }, (_, index) => {
    const date = new Date(start)
    date.setDate(start.getDate() + index)
    const value = toDateValue(date)
    return {
      value,
      number: date.getDate(),
      currentMonth: date.getMonth() === viewMonth.value - 1,
      disabled: !isAllowed(value),
      today: value === todayValue,
      selected: value === props.modelValue,
      ariaLabel: `${date.getFullYear()}년 ${date.getMonth() + 1}월 ${date.getDate()}일`,
    }
  })
})

watch(() => props.modelValue, (value) => {
  const parsed = parseDate(value)
  if (parsed) viewDate.value = firstOfMonth(parsed)
})

function resolveInitialDate() {
  const selected = parseDate(props.modelValue)
  if (selected) return selected
  const today = parseDate(todayValue)
  if (props.max && todayValue > props.max) return parseDate(props.max) || today
  if (props.min && todayValue < props.min) return parseDate(props.min) || today
  return today
}

function parseDate(value) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value || '')) return null
  const [year, month, day] = value.split('-').map(Number)
  const parsed = new Date(year, month - 1, day)
  if (parsed.getFullYear() !== year || parsed.getMonth() !== month - 1 || parsed.getDate() !== day) return null
  return parsed
}

function toDateValue(date) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function firstOfMonth(date) {
  return new Date(date.getFullYear(), date.getMonth(), 1)
}

function validYear(value) {
  return parseDate(value)?.getFullYear() || 0
}

function isAllowed(value) {
  if (props.min && value < props.min) return false
  if (props.max && value > props.max) return false
  return true
}

function toggle() {
  if (open.value) closePicker()
  else openPicker()
}

async function openPicker() {
  if (props.disabled) return
  const selected = parseDate(props.modelValue)
  if (selected) viewDate.value = firstOfMonth(selected)
  open.value = true
  await nextTick()
  updatePosition()
}

function closePicker() {
  open.value = false
}

function updatePosition() {
  if (!open.value || !triggerRef.value || !popoverRef.value) return
  const trigger = triggerRef.value.getBoundingClientRect()
  const popoverHeight = popoverRef.value.offsetHeight
  const left = Math.min(
    window.innerWidth - POPOVER_WIDTH - VIEWPORT_GUTTER,
    Math.max(VIEWPORT_GUTTER, trigger.left),
  )
  const fitsBelow = trigger.bottom + 8 + popoverHeight <= window.innerHeight - VIEWPORT_GUTTER
  const top = fitsBelow
    ? trigger.bottom + 8
    : Math.max(VIEWPORT_GUTTER, trigger.top - popoverHeight - 8)
  popoverStyle.value = { left: `${left}px`, top: `${top}px`, width: `${POPOVER_WIDTH}px` }
}

function canShift(direction) {
  const target = new Date(viewYear.value, viewMonth.value - 1 + direction, 1)
  const monthStart = toDateValue(target)
  const monthEnd = toDateValue(new Date(target.getFullYear(), target.getMonth() + 1, 0))
  if (props.min && monthEnd < props.min) return false
  if (props.max && monthStart > props.max) return false
  return true
}

function shiftMonth(direction) {
  if (!canShift(direction)) return
  viewDate.value = new Date(viewYear.value, viewMonth.value - 1 + direction, 1)
}

function setYear(event) {
  viewDate.value = new Date(Number(event.target.value), viewMonth.value - 1, 1)
}

function setMonth(event) {
  viewDate.value = new Date(viewYear.value, Number(event.target.value) - 1, 1)
}

function selectDate(value) {
  if (!isAllowed(value)) return
  emit('update:modelValue', value)
  emit('change', value)
  closePicker()
}

function handleDocumentPointer(event) {
  if (!open.value) return
  if (rootRef.value?.contains(event.target) || popoverRef.value?.contains(event.target)) return
  closePicker()
}

function handleEscape(event) {
  if (event.key === 'Escape') closePicker()
}

onMounted(() => {
  document.addEventListener('pointerdown', handleDocumentPointer)
  document.addEventListener('keydown', handleEscape)
  window.addEventListener('resize', updatePosition)
  window.addEventListener('scroll', updatePosition, true)
})

onBeforeUnmount(() => {
  document.removeEventListener('pointerdown', handleDocumentPointer)
  document.removeEventListener('keydown', handleEscape)
  window.removeEventListener('resize', updatePosition)
  window.removeEventListener('scroll', updatePosition, true)
})
</script>

<style scoped>
.app-date-picker {
  width: 100%;
  min-width: 0;
}

.date-picker-trigger {
  display: flex;
  width: 100%;
  min-height: 44px;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  padding: 0 0.8rem;
  border: 1px solid var(--color-border-cool-soft, #d8e5df);
  border-radius: 12px;
  background: rgb(255 255 255 / 94%);
  color: var(--color-ink-soft, #24362d);
  font: inherit;
  font-variant-numeric: tabular-nums;
  cursor: pointer;
  box-shadow: inset 0 1px 0 rgb(255 255 255 / 85%);
  transition: border-color 0.18s ease, box-shadow 0.18s ease, background 0.18s ease;
}

.date-picker-trigger:hover {
  border-color: var(--color-border-glow, #9fcdb2);
  background: var(--color-white, #fff);
}

.date-picker-trigger:focus-visible,
.date-picker-trigger.open {
  border-color: var(--color-brand-500, #349d66);
  outline: 0;
  box-shadow: inset 0 0 0 1px var(--color-brand-500, #349d66), 0 0 0 4px rgb(52 157 102 / 12%);
}

.date-picker-trigger.empty span {
  color: var(--color-text-muted, #7c8e85);
}

.date-picker-trigger svg {
  flex: 0 0 auto;
  color: var(--color-brand-600, #247d50);
}

.date-picker-trigger:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.date-picker-popover {
  position: fixed;
  z-index: 3200;
  padding: 14px;
  border: 1px solid rgb(52 157 102 / 18%);
  border-radius: 18px;
  background:
    radial-gradient(circle at 100% 0%, rgb(85 183 125 / 10%), transparent 32%),
    rgb(255 255 255 / 98%);
  box-shadow: 0 24px 58px rgb(23 56 39 / 20%);
  color: var(--color-text, #25352d);
  backdrop-filter: blur(20px);
}

.date-picker-head {
  display: grid;
  grid-template-columns: 34px minmax(0, 1fr) 34px;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.month-arrow,
.date-picker-footer button {
  border: 1px solid rgb(52 157 102 / 16%);
  background: rgb(255 255 255 / 86%);
  color: var(--color-brand-700, #1f6b46);
  cursor: pointer;
}

.month-arrow {
  width: 34px;
  height: 34px;
  padding: 0;
  border-radius: 10px;
  font-size: 1.25rem;
  line-height: 1;
}

.month-arrow:hover,
.date-picker-footer button:hover {
  border-color: var(--color-brand-400, #55b77d);
  background: var(--color-brand-50, #f1faf5);
}

.month-arrow:disabled {
  cursor: not-allowed;
  opacity: 0.35;
}

.month-selectors {
  display: grid;
  grid-template-columns: 1fr 0.8fr;
  gap: 6px;
}

.month-selectors select {
  width: 100%;
  height: 34px;
  padding: 0 24px 0 8px;
  border: 1px solid #dce8e1;
  border-radius: 9px;
  background: #f8fbf9;
  color: var(--color-brand-800, #175536);
  font: inherit;
  font-size: 0.83rem;
  font-weight: 750;
  cursor: pointer;
}

.month-selectors select:focus {
  border-color: var(--color-brand-500, #349d66);
  outline: 0;
  box-shadow: inset 0 0 0 1px var(--color-brand-500, #349d66);
}

.weekday-row,
.date-grid {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 4px;
}

.weekday-row {
  margin-bottom: 5px;
}

.weekday-row span {
  padding: 4px 0;
  color: var(--color-text-muted, #71827a);
  font-size: 0.72rem;
  font-weight: 750;
  text-align: center;
}

.weekday-row span:first-child { color: #d15c58; }
.weekday-row span:last-child { color: #4d75c5; }

.date-cell {
  display: grid;
  aspect-ratio: 1;
  min-width: 0;
  place-items: center;
  padding: 0;
  border: 0;
  border-radius: 10px;
  background: transparent;
  color: var(--color-text, #25352d);
  font: inherit;
  font-size: 0.8rem;
  font-weight: 650;
  cursor: pointer;
  transition: color 0.15s ease, background 0.15s ease, transform 0.15s ease;
}

.date-cell:hover:not(:disabled) {
  background: var(--color-brand-100, #e4f5eb);
  color: var(--color-brand-800, #175536);
  transform: translateY(-1px);
}

.date-cell.muted { color: #b6c2bc; }
.date-cell.today { box-shadow: inset 0 0 0 1px var(--color-brand-400, #55b77d); }
.date-cell.selected {
  background: var(--gradient-brand, linear-gradient(135deg, #349d66, #247d50));
  color: #fff;
  box-shadow: 0 6px 14px rgb(36 125 80 / 24%);
}

.date-cell:disabled {
  cursor: not-allowed;
  color: #d5ddd9;
  text-decoration: line-through;
}

.date-picker-footer {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  margin-top: 11px;
  padding-top: 10px;
  border-top: 1px solid #e5eee9;
}

.date-picker-footer button {
  min-height: 32px;
  padding: 0 12px;
  border-radius: 9px;
  font: inherit;
  font-size: 0.77rem;
  font-weight: 750;
}

.date-picker-footer button:disabled {
  cursor: not-allowed;
  opacity: 0.4;
}

.date-popover-enter-active,
.date-popover-leave-active {
  transition: opacity 0.16s ease, transform 0.16s ease;
  transform-origin: top center;
}

.date-popover-enter-from,
.date-popover-leave-to {
  opacity: 0;
  transform: translateY(-5px) scale(0.98);
}

@media (max-width: 380px) {
  .date-picker-popover {
    width: calc(100vw - 24px) !important;
  }
}
</style>
