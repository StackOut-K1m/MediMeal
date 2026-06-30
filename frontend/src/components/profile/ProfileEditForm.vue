<template>
  <form class="profile-edit-form" @submit.prevent="handleSubmit">

    <!-- 좌우로 넘기는(드래그 가능) 단계 패널: 좌우 화살표 버튼 + 드래그 -->
    <div class="step-stage">
      <button type="button" class="step-arrow step-arrow-left" @click="prev" :disabled="step === 0" aria-label="이전 단계" tabindex="-1">‹</button>
    <div
      ref="viewportRef"
      class="step-viewport"
      :class="{ dragging }"
      @pointerdown="onPointerDown"
      @pointermove="onPointerMove"
      @pointerup="onPointerUp"
      @pointercancel="onPointerUp"
    >
      <div class="step-track" :style="{ transform: `translateX(calc(-${step * 100}% + ${dragOffset}px))` }">

        <section class="step-panel" :aria-hidden="step !== 0">
          <h2 class="panel-title"><span class="legend-icon" style="background: var(--color-feature-green-tint-strong)">💪</span>건강 정보</h2>
          <div class="form-row">
            <div class="form-group">
              <label>생년월일</label>
              <AppDatePicker
                v-model="form.birthDate"
                :max="todayStr"
                aria-label="생년월일 선택"
                :tabindex="step === 0 ? 0 : -1"
                @change="onBirthDateChange"
              />
            </div>
            <div class="form-group">
              <label>성별</label>
              <div class="dropdown" :class="{ open: openDropdown === 'gender' }">
                <button type="button" class="dropdown-trigger" :tabindex="step === 0 ? 0 : -1"
                  aria-haspopup="listbox" :aria-expanded="openDropdown === 'gender'" @click="toggleDropdown('gender')">
                  <span>{{ optionLabel(genderOptions, form.gender) }}</span>
                  <span class="dropdown-caret">▾</span>
                </button>
                <ul v-if="openDropdown === 'gender'" class="dropdown-menu" role="listbox">
                  <li v-for="opt in genderOptions" :key="opt.value" role="option"
                    :aria-selected="form.gender === opt.value"
                    class="dropdown-item" :class="{ selected: form.gender === opt.value }"
                    @click="chooseOption('gender', opt.value)">
                    {{ opt.label }}
                  </li>
                </ul>
              </div>
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label>키 (cm)</label>
              <input v-model.number="form.height" type="number" placeholder="예: 170" min="50" max="250" step="0.1" :tabindex="step === 0 ? 0 : -1" />
            </div>
            <div class="form-group">
              <label>몸무게 (kg)</label>
              <input v-model.number="form.weight" type="number" placeholder="예: 65" min="20" max="300" step="0.1" :tabindex="step === 0 ? 0 : -1" />
            </div>
          </div>
        </section>

        <section class="step-panel" :aria-hidden="step !== 1">
          <h2 class="panel-title"><span class="legend-icon" style="background: var(--color-feature-amber-tint-strong)">🎯</span>목표 설정</h2>
          <div class="form-group">
            <label>활동량</label>
            <div class="dropdown" :class="{ open: openDropdown === 'activityLevel' }">
              <button type="button" class="dropdown-trigger" :tabindex="step === 1 ? 0 : -1"
                aria-haspopup="listbox" :aria-expanded="openDropdown === 'activityLevel'" @click="toggleDropdown('activityLevel')">
                <span>{{ optionLabel(activityOptions, form.activityLevel) }}</span>
                <span class="dropdown-caret">▾</span>
              </button>
              <ul v-if="openDropdown === 'activityLevel'" class="dropdown-menu" role="listbox">
                <li v-for="opt in activityOptions" :key="opt.value" role="option"
                  :aria-selected="form.activityLevel === opt.value"
                  class="dropdown-item" :class="{ selected: form.activityLevel === opt.value }"
                  @click="chooseOption('activityLevel', opt.value)">
                  {{ opt.label }}
                </li>
              </ul>
            </div>
          </div>
          <div class="form-group">
            <label>건강 목표</label>
            <div class="dropdown" :class="{ open: openDropdown === 'healthGoal' }">
              <button type="button" class="dropdown-trigger" :tabindex="step === 1 ? 0 : -1"
                aria-haspopup="listbox" :aria-expanded="openDropdown === 'healthGoal'" @click="toggleDropdown('healthGoal')">
                <span>{{ optionLabel(goalOptions, form.healthGoal) }}</span>
                <span class="dropdown-caret">▾</span>
              </button>
              <ul v-if="openDropdown === 'healthGoal'" class="dropdown-menu" role="listbox">
                <li v-for="opt in goalOptions" :key="opt.value" role="option"
                  :aria-selected="form.healthGoal === opt.value"
                  class="dropdown-item" :class="{ selected: form.healthGoal === opt.value }"
                  @click="chooseOption('healthGoal', opt.value)">
                  {{ opt.label }}
                </li>
              </ul>
            </div>
          </div>
          <div class="form-group">
            <label>목표 몸무게 (kg)</label>
            <input v-model.number="form.targetWeight" type="number" placeholder="예: 60 (선택)" min="20" max="300" step="0.1" :tabindex="step === 1 ? 0 : -1" />
            <p class="field-hint">체중 변화 그래프의 목표선으로 표시됩니다.</p>
          </div>
          <div class="form-group">
            <label>알레르기</label>
            <input v-model="form.allergy" type="text" placeholder="예: 견과류, 유제품 (선택)" maxlength="255" :tabindex="step === 1 ? 0 : -1" />
          </div>
        </section>

        <section class="step-panel" :aria-hidden="step !== 2">
          <h2 class="panel-title"><span class="legend-icon" style="background: rgba(232,77,114,0.16)">🔥</span>영양 추천</h2>
          <p class="rec-note">한국인 영양소 섭취기준(2020) 기반 · 목표: <b>{{ goalText }}</b></p>
          <div class="rec-cal">
            <span class="rec-cal-num">{{ goalPreview.calories }}</span>
            <span class="rec-cal-unit">kcal / 일</span>
          </div>
          <ul class="rec-list">
            <li><span>탄수화물</span><b>{{ goalPreview.carbohydrate }} g</b></li>
            <li><span>단백질</span><b>{{ goalPreview.protein }} g</b></li>
            <li><span>지방</span><b>{{ goalPreview.fat }} g</b></li>
            <li class="sodium"><span>나트륨</span><b>{{ goalPreview.sodium }} mg</b></li>
          </ul>
          <p v-if="!goalPreview.hasBody" class="rec-hint">건강 정보의 키·몸무게를 입력하면 더 정확하게 계산돼요.</p>
          <p class="rec-foot">저장하면 이 추천이 내 정보·식단 화면에 반영됩니다.</p>
        </section>

      </div>
    </div>
      <button type="button" class="step-arrow step-arrow-right" @click="next" :disabled="step === lastStep" aria-label="다음 단계" tabindex="-1">›</button>
    </div>

    <p v-if="localError || errorMsg" class="form-error">{{ localError || errorMsg }}</p>

    <div class="form-buttons">
      <button type="button" class="btn-cancel" @click="emit('cancel')">취소</button>
      <button type="submit" class="btn-save">저장하기</button>
    </div>

    <AlertModal :open="notice.open" :title="notice.title" :message="notice.message" @close="notice.open = false" />
  </form>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { computeNutritionGoal } from '../../utils/nutritionGoal.js'
import AlertModal from '../common/AlertModal.vue'
import AppDatePicker from '../common/AppDatePicker.vue'

// 생년월일 달력의 최대 선택일(오늘) — 미래 날짜 선택 차단 + 연도 4자리 제한
const todayStr = (() => {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
})()

// 알림 팝업
const notice = reactive({ open: false, title: '', message: '' })
function showNotice(title, message = '') {
  notice.title = title
  notice.message = message
  notice.open = true
}

function onBirthDateChange() {
  if (form.birthDate && form.birthDate > todayStr) {
    showNotice('생년월일 확인', '생년월일이 현재 날짜를 넘어갔습니다. 다시 입력해 주세요.')
    form.birthDate = ''
  }
}

const props = defineProps({
  initial:  { type: Object, default: () => ({}) },
  errorMsg: { type: String, default: '' }
})

const emit = defineEmits(['save', 'cancel', 'step-change'])

const STEPS = [
  { key: 'health',    icon: '💪', label: '건강 정보', tint: 'var(--color-feature-green-tint-strong)', desc: '나이·성별·키·몸무게 (영양 목표 계산에 사용)' },
  { key: 'goal',      icon: '🎯', label: '목표 설정', tint: 'var(--color-feature-amber-tint-strong)', desc: '활동량·건강 목표·알레르기' },
  { key: 'nutrition', icon: '🔥', label: '영양 추천', tint: 'var(--color-feature-pink-tint)',  desc: '입력값 기반 하루 권장 영양 (한국인 영양소 섭취기준)' },
]
const lastStep = STEPS.length - 1
const step = ref(0)
const localError = ref('')

function emitStep() {
  emit('step-change', { index: step.value, label: STEPS[step.value].label, total: STEPS.length })
}
onMounted(emitStep)
watch(step, emitStep)

function next() {
  if (step.value === 0 && !String(form.name).trim()) {
    localError.value = '이름을 입력해 주세요.'
    return
  }
  localError.value = ''
  if (step.value < lastStep) step.value += 1
}

function prev() {
  localError.value = ''
  if (step.value > 0) step.value -= 1
}

function goStep(target) {
  if (target === step.value) return
  // 앞 단계로 건너뛸 때는 이름(필수)만 확인
  if (target > 0 && !String(form.name).trim()) {
    localError.value = '이름을 입력해 주세요.'
    step.value = 0
    return
  }
  localError.value = ''
  step.value = target
}

defineExpose({ goStep })

// 좌우 드래그(스와이프)로 단계 이동
const viewportRef = ref(null)
const dragging = ref(false)
const dragOffset = ref(0)
let startX = 0
let startY = 0
let active = false

function onPointerDown(event) {
  if (event.pointerType === 'mouse' && event.button !== 0) return
  startX = event.clientX
  startY = event.clientY
  active = true
  dragging.value = false
}

function onPointerMove(event) {
  if (!active) return
  const dx = event.clientX - startX
  const dy = event.clientY - startY
  if (!dragging.value) {
    // 가로 이동이 충분할 때만 드래그로 인식 → 탭/입력 포커스는 그대로
    if (Math.abs(dx) > 8 && Math.abs(dx) > Math.abs(dy)) {
      dragging.value = true
      try { viewportRef.value?.setPointerCapture(event.pointerId) } catch { /* noop */ }
    } else {
      return
    }
  }
  // 양 끝에서는 저항을 줘서 과도한 오버드래그 방지
  let delta = dx
  if ((step.value === 0 && delta > 0) || (step.value === lastStep && delta < 0)) {
    delta *= 0.3
  }
  dragOffset.value = delta
}

function onPointerUp() {
  if (!active) return
  active = false
  if (!dragging.value) return
  const width = viewportRef.value?.offsetWidth || 1
  const threshold = Math.min(80, width * 0.2)
  const delta = dragOffset.value
  // 트랜지션을 먼저 복원한 뒤 위치/단계를 바꿔, 손을 뗀 지점에서 목표 단계까지 부드럽게 슬라이드되게 한다.
  dragging.value = false
  dragOffset.value = 0
  if (delta <= -threshold) next()
  else if (delta >= threshold) prev()
}

const form = reactive({
  name:          props.initial.name          ?? '',
  nickname:      props.initial.nickname      ?? '',
  phone:         props.initial.phone         ?? '',
  // 인증 이메일: 저장된 값 → users.email 기본값 → 빈 값 순으로 설정
  contactEmail:  props.initial.contactEmail  || props.initial.email || '',
  birthDate:     props.initial.birthDate     ?? '',
  gender:        props.initial.gender        ?? '',
  height:        props.initial.height        ?? '',
  weight:        props.initial.weight        ?? '',
  targetWeight:  props.initial.targetWeight  ?? '',
  activityLevel: props.initial.activityLevel ?? '',
  healthGoal:    props.initial.healthGoal    ?? '',
  allergy:       props.initial.allergy       ?? ''
})

// 성별·활동량·건강 목표 커스텀 드롭다운.
// 네이티브 select의 펼침 목록은 OS가 그려 둥글게 못 만들므로 div로 직접 구현해 디자인을 통일한다.
const genderOptions = [
  { value: '', label: '선택 안 함' },
  { value: 'MALE', label: '남성' },
  { value: 'FEMALE', label: '여성' }
]
const activityOptions = [
  { value: '', label: '선택 안 함' },
  { value: 'LOW', label: '낮음 (주로 앉아서 생활)' },
  { value: 'NORMAL', label: '보통 (가벼운 운동 주 1~3회)' },
  { value: 'HIGH', label: '높음 (운동 주 3~5회)' },
  { value: 'VERY_HIGH', label: '매우 높음 (매일 강도 높은 운동)' }
]
const goalOptions = [
  { value: '', label: '선택 안 함' },
  { value: 'DIET', label: '체중 감량' },
  { value: 'MAINTAIN', label: '체중 유지' },
  { value: 'MUSCLE', label: '근육 증가' }
]

// 한 번에 하나만 열린다. 'gender' | 'activityLevel' | 'healthGoal' | ''
const openDropdown = ref('')
function toggleDropdown(key) {
  openDropdown.value = openDropdown.value === key ? '' : key
}
function chooseOption(field, value) {
  form[field] = value
  openDropdown.value = ''
}
function optionLabel(options, value) {
  return options.find(o => o.value === (value || ''))?.label ?? options[0].label
}
// 드롭다운 바깥을 클릭하면 닫는다(.dropdown 내부 클릭은 각 트리거/항목 핸들러가 처리).
function onDropdownOutside(e) {
  if (!e.target.closest('.dropdown')) openDropdown.value = ''
}
onMounted(() => document.addEventListener('click', onDropdownOutside))
onBeforeUnmount(() => document.removeEventListener('click', onDropdownOutside))

// 영양 추천 (4단계) — 입력값으로 실시간 계산, 목표 변경 시 즉시 반영
const goalPreview = computed(() => computeNutritionGoal(form))
const goalText = computed(() =>
  ({ DIET: '체중 감량', MAINTAIN: '체중 유지', MUSCLE: '근육 증가' })[form.healthGoal] || '기본(유지 기준)'
)

// 부모에서 initial 값이 바뀌면 동기화
watch(() => props.initial, (val) => {
  Object.keys(form).forEach(key => {
    if (key === 'contactEmail') {
      form[key] = val.contactEmail || val.email || ''
    } else {
      form[key] = val[key] ?? ''
    }
  })
}, { deep: true })

function handleSubmit() {
  if (!String(form.name).trim()) {
    localError.value = '이름을 입력해 주세요.'
    step.value = 0
    return
  }
  localError.value = ''
  emit('save', { ...form })
}
</script>

<style scoped>
.profile-edit-form {
  position: relative;
  z-index: 1;
  margin: 1.2rem auto 0;
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

/* 좌우 슬라이드 무대: [좌 화살표] [뷰포트] [우 화살표] 가로 배치 */
.step-stage {
  display: flex;
  align-items: center;
  gap: var(--space-4);
}

.step-arrow {
  flex: 0 0 auto;
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  padding: 0;
  border: 1px solid #d8e4dd;
  border-radius: var(--radius-round);
  background: var(--color-white);
  color: var(--color-primary);
  font-size: 1.4rem;
  line-height: 1;
  cursor: pointer;
  box-shadow: 0 2px 8px rgb(37 48 51 / 10%);
  transition: background var(--duration-normal), box-shadow var(--duration-normal), opacity var(--duration-normal), transform var(--duration-normal);
}

.step-arrow:hover:not(:disabled) {
  background: var(--color-surface-green-strong);
  box-shadow: 0 4px 12px rgb(47 125 81 / 20%);
  transform: translateY(-1px);
}

.step-arrow:disabled {
  opacity: 0.3;
  cursor: default;
  pointer-events: none;
}

/* 좌우 슬라이드 뷰포트 (드래그 가능) */
.step-viewport {
  flex: 1 1 auto;
  min-width: 0;
  overflow: hidden;
  border: 1px solid var(--color-border-card);
  border-radius: var(--radius-2xl);
  background: var(--color-white);
  box-shadow: 0 2px 10px rgb(37 48 51 / 4%);
  cursor: grab;
  touch-action: pan-y;
}

.step-viewport.dragging {
  cursor: grabbing;
  user-select: none;
}

.step-track {
  display: flex;
  align-items: stretch;
  transition: transform 0.38s cubic-bezier(0.4, 0, 0.2, 1);
}

.step-viewport.dragging .step-track {
  transition: none;
}

.step-panel {
  flex: 0 0 100%;
  min-width: 100%;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: 0.9rem;
  padding: 1.3rem 1.4rem 1.4rem;
}

.panel-title {
  display: flex;
  align-items: center;
  gap: 9px;
  margin: 0 0 0.2rem;
  font-size: 0.95rem;
  font-weight: var(--font-weight-extrabold);
  color: var(--color-text-heading);
}

@media (prefers-reduced-motion: reduce) {
  .step-track { transition: none; }
}

/* 영양 추천 패널 */
.rec-note {
  margin: 0;
  font-size: 0.84rem;
  color: var(--color-text-secondary);
}
.rec-note b { color: var(--color-primary); font-weight: var(--font-weight-extrabold); }

.rec-cal {
  display: flex;
  align-items: baseline;
  gap: var(--space-4);
  padding: 0.4rem 0;
}
.rec-cal-num {
  font-size: 2.4rem;
  font-weight: var(--font-weight-extrabold);
  line-height: 1;
  color: var(--color-primary);
}
.rec-cal-unit {
  font-size: 0.9rem;
  font-weight: var(--font-weight-bold);
  color: var(--color-text-soft);
}

.rec-list {
  list-style: none;
  margin: 0;
  padding: 0.4rem 0.2rem;
  border-top: 1px solid var(--color-surface-cool-soft);
}
.rec-list li {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.5rem 0;
  border-bottom: 1px solid var(--color-surface-cool-soft);
  font-size: 0.92rem;
  color: #43514d;
}
.rec-list li:last-child { border-bottom: none; }
.rec-list li b { color: var(--color-text-heading); font-weight: var(--font-weight-extrabold); font-variant-numeric: tabular-nums; }
.rec-list li.sodium b { color: #e84d72; }

.rec-hint {
  margin: 0;
  padding: 0.55rem 0.7rem;
  border-radius: var(--radius-md);
  background: #fcf6ec;
  color: #b07d12;
  font-size: 0.82rem;
}
.rec-foot {
  margin: 0;
  font-size: 0.8rem;
  color: var(--color-text-soft);
}

.legend-icon {
  display: grid; place-items: center;
  width: 34px; height: 34px;
  border-radius: var(--radius-md);
  font-size: var(--font-size-base);
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.8rem;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
}

label {
  font-size: 0.88rem;
  font-weight: var(--font-weight-semibold);
  color: var(--color-text);
}

input, select {
  padding: 0.6rem 0.9rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: 0.95rem;
  background: var(--color-white);
  outline: none;
  transition: border-color var(--duration-normal), box-shadow var(--duration-normal);
}

input:focus, select:focus {
  border-color: var(--color-primary);
  box-shadow: var(--shadow-focus-primary);
}

/* 성별 커스텀 드롭다운 (둥근 목록) */
.dropdown {
  position: relative;
}

.dropdown-trigger {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  padding: 0.6rem 0.9rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-white);
  font-size: 0.95rem;
  color: var(--color-text-heading);
  cursor: pointer;
  transition: border-color var(--duration-normal), box-shadow var(--duration-normal);
}
.dropdown-trigger:hover { border-color: #bcd0c4; }
.dropdown.open .dropdown-trigger,
.dropdown-trigger:focus-visible {
  border-color: var(--color-primary);
  box-shadow: var(--shadow-focus-primary);
  outline: none;
}

.dropdown-caret {
  color: var(--color-text-dim);
  font-size: 0.8rem;
  transition: transform var(--duration-moderate);
}
.dropdown.open .dropdown-caret { transform: rotate(180deg); }

.dropdown-menu {
  position: absolute;
  top: calc(100% + 6px);
  left: 0;
  right: 0;
  z-index: 20;
  margin: 0;
  padding: var(--space-3);
  list-style: none;
  background: var(--color-white);
  border: 1px solid #e1e9e4;
  border-radius: var(--radius-xl);
  box-shadow: 0 16px 36px rgb(37 48 51 / 14%);
}

.dropdown-item {
  padding: 0.55rem 0.7rem;
  border-radius: var(--radius-9);
  font-size: 0.93rem;
  color: var(--color-option-text);
  cursor: pointer;
  transition: background var(--duration-instant), color var(--duration-instant);
}
.dropdown-item:hover { background: #f1f6f3; }
.dropdown-item.selected {
  background: var(--color-surface-green);
  color: var(--color-primary);
  font-weight: var(--font-weight-bold);
}

.form-error {
  color: var(--color-danger);
  font-size: 0.88rem;
  /* 슬라이드 너비에 맞춰 좌우 인셋 */
  margin: 0 44px;
}

.form-buttons {
  display: flex;
  gap: 0.7rem;
  align-items: center;
  justify-content: space-between;
  /* 슬라이드 너비에 맞춰 좌우 인셋 (화살표 36px + gap 8px = 44px) */
  margin: 0 44px;
}

.btn-cancel {
  padding: 0.65rem 1.6rem;
  border: 1px solid #c8ddd0;
  border-radius: var(--radius-md);
  background: var(--color-white);
  color: var(--color-text-secondary);
  cursor: pointer;
  font-size: 0.95rem;
  font-weight: var(--font-weight-bold);
  transition: all var(--duration-normal);
}

.btn-save {
  padding: 0.65rem 2rem;
  border: none;
  border-radius: var(--radius-md);
  background: linear-gradient(135deg, var(--color-primary) 0%, var(--color-primary-strong) 100%);
  color: var(--color-white);
  cursor: pointer;
  font-size: 0.95rem;
  font-weight: var(--font-weight-bold);
  box-shadow: 0 2px 8px rgb(47 125 81 / 22%);
  transition: all var(--duration-normal);
}

.btn-save:hover {
  background: linear-gradient(135deg, var(--color-primary-strong) 0%, #1a4a30 100%);
  box-shadow: 0 4px 14px rgb(47 125 81 / 34%);
  transform: translateY(-1px);
}
.btn-cancel:hover { border-color: var(--color-primary); color: var(--color-primary); background: var(--color-surface-green-strong); }

.field-hint { font-size: 0.8rem; color: var(--color-text-secondary); margin: 0.2rem 0 0; }

</style>
