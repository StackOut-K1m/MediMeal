<template>
  <div class="diet-page">
    <header class="page-header">
      <h1>하루 건강 기록</h1>
      <div class="date-nav">
        <button type="button" class="nav-arrow" @click="shiftDate(-1)" aria-label="이전 날">‹</button>
        <AppDatePicker
          v-model="date"
          class="header-date-picker"
          :display-text="dateLabel"
          max="9999-12-31"
          aria-label="건강 기록 날짜 선택"
          @change="onDateChange"
        />
        <button type="button" class="nav-arrow" @click="shiftDate(1)" aria-label="다음 날">›</button>
      </div>
    </header>

    <p v-if="!userId" class="message error">로그인 후 이용할 수 있습니다.</p>

    <div v-else class="diet-layout">
      <div class="main">
        <p v-if="listError" class="message error">{{ listError }}</p>

        <section class="card section-frame meal-board">
          <div class="section-frame-head">
            <div>
              <h2>식단 기록</h2>
            </div>
          </div>

          <div class="meal-grid">
            <article v-for="meal in MEAL_TYPES" :key="meal.value" class="meal-table-card">
              <div class="meal-stamp">
                <span class="meal-icon">{{ meal.icon }}</span>
                <strong>{{ meal.label }}</strong>
              </div>

              <div class="meal-table-wrap">
                <table class="meal-table">
                  <thead>
                    <tr>
                      <th>음식</th>
                      <th>수량</th>
                      <th class="num">kcal</th>
                      <th>탄수화물</th>
                      <th>단백질</th>
                      <th>지방</th>
                      <th>나트륨</th>
                      <th>메모</th>
                      <th class="action-col"></th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-if="loadingDiet">
                      <td colspan="9" class="table-loading-cell">
                        <div class="table-skeleton">
                          <span class="skeleton-block skeleton-name"></span>
                          <span class="skeleton-block skeleton-short"></span>
                          <span class="skeleton-block skeleton-wide"></span>
                        </div>
                      </td>
                    </tr>
                    <tr v-for="entry in loadingDiet ? [] : foodsByMeal[meal.value]" :key="entry.data.entryId" class="content-fade-in">
                      <td class="food-name-cell">
                        <button type="button" class="med-name-link" @click="openFoodModal(entry)">
                          {{ entry.data.name }}
                        </button>
                      </td>
                      <td>{{ quantityLabel(entry) }}</td>
                      <td class="num">{{ num(entryNutri(entry, 'calories')) }}</td>
                      <td><span class="nutrient-pill nutri-carb">{{ num(entryNutri(entry, 'carbohydrate')) }}g</span></td>
                      <td><span class="nutrient-pill nutri-protein">{{ num(entryNutri(entry, 'protein')) }}g</span></td>
                      <td><span class="nutrient-pill nutri-fat">{{ num(entryNutri(entry, 'fat')) }}g</span></td>
                      <td><span class="nutrient-pill nutri-sodium">{{ num(entryNutri(entry, 'sodium')) }}mg</span></td>
                      <td class="memo-cell">{{ entry.data.memo || '-' }}</td>
                      <td class="action-col">
                        <button type="button" class="table-del" aria-label="삭제" @click="removeFood(entry.data.entryId)">×</button>
                      </td>
                    </tr>
                    <tr v-if="!loadingDiet && !foodsByMeal[meal.value].length" class="content-fade-in">
                      <td colspan="9" class="meal-empty">기록 없음</td>
                    </tr>
                    <tr v-if="!loadingDiet" class="meal-total-row content-fade-in">
                      <td class="food-name-cell">{{ meal.label }} 합계</td>
                      <td></td>
                      <td class="num">{{ num(mealSummary(meal.value).calories) }}</td>
                      <td><span class="nutrient-pill nutri-carb">{{ num(mealSummary(meal.value).carbohydrate) }}g</span></td>
                      <td><span class="nutrient-pill nutri-protein">{{ num(mealSummary(meal.value).protein) }}g</span></td>
                      <td><span class="nutrient-pill nutri-fat">{{ num(mealSummary(meal.value).fat) }}g</span></td>
                      <td><span class="nutrient-pill nutri-sodium">{{ num(mealSummary(meal.value).sodium) }}mg</span></td>
                      <td></td>
                      <td></td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </article>
          </div>
        </section>

        <section class="card section-frame medication-board">
          <div class="section-frame-head">
            <div>
              <h2>복약 기록</h2>
            </div>
          </div>

          <div class="med-columns">
            <section class="med-panel">
              <header class="med-panel-head">
                <h3>직접 기록한 복약</h3>
              </header>
              <table class="med-table">
                <colgroup>
                  <col class="col-name" />
                  <col class="col-dose" />
                  <col class="col-time" />
                  <col class="col-memo" />
                  <col class="col-status" />
                  <col class="col-action" />
                </colgroup>
                <thead>
                  <tr>
                    <th>약 이름</th>
                    <th>복용량</th>
                    <th>복용 시간</th>
                    <th>메모</th>
                    <th>상태</th>
                    <th class="med-action-col"></th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-if="loadingDiet">
                    <td colspan="6" class="table-loading-cell">
                      <div class="table-skeleton">
                        <span class="skeleton-block skeleton-name"></span>
                        <span class="skeleton-block skeleton-short"></span>
                        <span class="skeleton-block skeleton-wide"></span>
                      </div>
                    </td>
                  </tr>
                  <tr v-for="(entry, index) in loadingDiet ? [] : directMedications" :key="medKey(entry, index)" class="content-fade-in">
                    <td class="med-name-cell">
                      <button type="button" class="med-name-link" @click="openDirectMedModal(entry)">
                        {{ medName(entry.data) }}
                      </button>
                      <span>{{ medCompany(entry.data) }}</span>
                    </td>
                    <td>{{ entry.data?.dosage || '-' }}</td>
                    <td>{{ manualTimeLabel(entry.time) }}</td>
                    <td class="memo-cell">{{ entry.data?.memo || '-' }}</td>
                    <td>
                      <span :class="['med-status', entry.data?.taken === false ? 'pending' : 'complete']">
                        {{ directStatusLabel(entry) }}
                      </span>
                    </td>
                    <td class="med-action-col">
                      <button
                        v-if="entry.data?.entryId"
                        type="button"
                        class="table-del"
                        aria-label="복약 기록 삭제"
                        @click="removeMedication(entry.data.entryId)"
                      >×</button>
                    </td>
                  </tr>
                  <tr v-if="!loadingDiet && !directMedications.length" class="content-fade-in">
                    <td colspan="6" class="med-empty">직접 기록한 복약이 없습니다.</td>
                  </tr>
                </tbody>
              </table>
            </section>

            <section class="med-panel">
              <header class="med-panel-head">
                <h3>복용 중인 약 (스케줄)</h3>
              </header>
              <table class="med-table">
                <colgroup>
                  <col class="col-name" />
                  <col class="col-dose" />
                  <col class="col-time" />
                  <col class="col-memo" />
                  <col class="col-status" />
                  <col class="col-action" />
                </colgroup>
                <thead>
                  <tr>
                    <th>약 이름</th>
                    <th>복용량</th>
                    <th>복용 시간</th>
                    <th>메모</th>
                    <th>상태</th>
                    <th class="med-action-col"></th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-if="loadingScheduledMedications">
                    <td colspan="6" class="table-loading-cell">
                      <div class="table-skeleton">
                        <span class="skeleton-block skeleton-name"></span>
                        <span class="skeleton-block skeleton-short"></span>
                        <span class="skeleton-block skeleton-wide"></span>
                      </div>
                    </td>
                  </tr>
                  <tr v-for="med in loadingScheduledMedications ? [] : selectedDayMedications" :key="med.userMedicationId" class="content-fade-in">
                    <td class="med-name-cell">
                      <button type="button" class="med-name-link" @click="openScheduledMedModal(med)">
                        {{ med.itemName }}
                      </button>
                      <span>{{ med.entpName || '-' }}</span>
                    </td>
                    <td>{{ med.dosage || '-' }}</td>
                    <td>{{ scheduledDoseLabel(med) }}</td>
                    <td class="memo-cell">{{ userMedScheduleMap[med.userMedicationId]?.memo || '-' }}</td>
                    <td>
                      <span :class="['med-status', scheduledTakenMap[med.userMedicationId] ? 'complete' : 'pending']">
                        {{ scheduledStatusLabel(med) }}
                      </span>
                    </td>
                    <td class="med-action-col">
                      <button
                        type="button"
                        class="table-del"
                        aria-label="스케줄 약 삭제"
                        @click="removeScheduledMedication(med.userMedicationId)"
                      >×</button>
                    </td>
                  </tr>
                  <tr v-if="!loadingScheduledMedications && !selectedDayMedications.length" class="content-fade-in">
                    <td colspan="6" class="med-empty">복용 예정 약물이 없습니다.</td>
                  </tr>
                </tbody>
              </table>
            </section>
          </div>

          <section class="calendar-panel">
            <div class="calendar-panel-head">
              <h3>복약 캘린더</h3>
              <div class="month-nav">
                <button type="button" class="ghost-btn small" @click="shiftMonth(-1)">‹</button>
                <span>{{ calendarYear }}년 {{ calendarMonth }}월</span>
                <button type="button" class="ghost-btn small" @click="shiftMonth(1)">›</button>
              </div>
            </div>
            <p v-if="calendarError" class="message error">{{ calendarError }}</p>

            <div class="calendar-grid weekday-grid">
              <span v-for="day in WEEKDAY_LABELS" :key="day">{{ day }}</span>
            </div>
            <div v-if="loadingMedicationCalendarView" class="calendar-grid calendar-skeleton-grid">
              <div v-for="cell in CALENDAR_SKELETON_CELLS" :key="'calendar-loading-' + cell" class="calendar-cell skeleton-calendar-cell">
                <span class="skeleton-block skeleton-day"></span>
                <span v-if="cell % 3 === 0" class="skeleton-block skeleton-med"></span>
              </div>
            </div>
            <div v-else class="calendar-grid content-fade-in">
              <div
                v-for="cell in calendarCells"
                :key="cell.key"
                :class="['calendar-cell', { blank: !cell.date, today: cell.date === date }]"
                @click="cell.date && selectCalendarDate(cell.date)"
              >
                <template v-if="cell.date">
                  <button type="button" class="calendar-day">
                    {{ Number(cell.date.slice(8, 10)) }}
                  </button>
                  <div class="calendar-meds">
                    <span
                      v-for="med in cell.medications"
                      :key="med.key"
                      :class="['calendar-med', { recorded: med.recorded }]"
                    >
                      {{ med.itemName }}
                    </span>
                  </div>
                </template>
              </div>
            </div>
          </section>
        </section>
      </div>

      <aside class="side">
        <section class="card section-frame side-summary-frame">
          <section v-if="loadingProfile" class="profile-mini profile-skeleton">
            <div class="avatar skeleton-avatar"></div>
            <div class="profile-skeleton-lines">
              <span class="skeleton-block skeleton-profile-name"></span>
              <span class="skeleton-block skeleton-profile-meta"></span>
            </div>
          </section>
          <section v-else class="profile-mini content-fade-in">
            <div class="avatar">{{ avatarLetter }}</div>
            <div>
              <strong>{{ displayName }}님</strong>
              <span v-if="profile" class="body-meta">
                {{ genderLabel(profile.gender) }} ·
                {{ profileAge ? profileAge + '세' : '-' }} ·
                {{ profile.height ? profile.height + 'cm' : '-' }}
              </span>
            </div>
          </section>

          <section class="nutrition-card">
            <h2 class="card-title">하루 영양 합계</h2>
            <div v-if="loadingDiet" class="nutrition-skeleton">
              <span class="skeleton-block skeleton-nutrition-label"></span>
              <span class="skeleton-block skeleton-kcal"></span>
              <span class="skeleton-block skeleton-bar"></span>
              <span v-for="row in 4" :key="'nutrition-loading-' + row" class="skeleton-block skeleton-macro"></span>
            </div>
            <div v-else class="content-fade-in">
              <div class="calorie-goal">
                <span>총 섭취 칼로리</span>
                <small>목표 {{ num(CALORIE_TARGET) }} kcal</small>
              </div>
              <div class="total-kcal">
                <b>{{ num(totals.calories) }}</b>
                <span>kcal</span>
              </div>
              <div class="calorie-bar">
                <i><b :style="{ width: caloriePercent + '%' }"></b></i>
                <span>{{ caloriePercent }}%</span>
              </div>
              <div class="macro-list">
                <div v-for="m in macroRows" :key="m.key" class="macro">
                  <div class="macro-label">
                    <span>{{ m.label }}</span>
                    <b>{{ num(totals[m.key]) }}{{ m.unit }} / {{ num(m.target) }}{{ m.unit }} ({{ m.percent }}%)</b>
                  </div>
                  <i><b :style="{ width: m.width }"></b></i>
                </div>
              </div>
            </div>
            <div class="side-actions">
              <button type="button" class="add-btn" @click="goFoodAdd()">⌕ 식품 검색</button>
              <button type="button" class="outline-btn" @click="goMedicationAdd">⌕ 약품 검색</button>
            </div>
          </section>
        </section>
      </aside>
    </div>

    <div v-if="medModal.open" class="med-modal-backdrop" @click.self="closeMedModal">
      <div class="med-modal">
        <header class="med-modal-head">
          <div class="med-modal-title">
            <strong>{{ medModal.itemName }}</strong>
            <span>{{ medModal.entpName }}</span>
          </div>
          <button type="button" class="med-modal-close" aria-label="닫기" @click="closeMedModal">×</button>
        </header>

        <div v-if="medModal.info.length" class="med-modal-info">
          <div v-for="field in medModal.info" :key="field.label" class="med-modal-info-item">
            <h4>{{ field.label }}</h4>
            <p>{{ field.value }}</p>
          </div>
        </div>
        <p v-else class="med-modal-info-empty">등록된 약 상세 정보가 없습니다.</p>

        <div class="med-modal-form">
          <div class="med-modal-field">
            <span class="med-modal-label">복용 시간{{ medModal.mode === 'scheduled' ? ' (여러 개 선택)' : '' }}</span>
            <div v-if="medModal.mode === 'direct'" class="med-modal-chips">
              <button
                v-for="opt in DIRECT_TIME_OPTIONS"
                :key="opt.value"
                type="button"
                :class="['med-chip', { active: medModal.time === opt.value }]"
                @click="medModal.time = opt.value"
              >{{ opt.label }}</button>
            </div>
            <div v-else class="med-modal-chips">
              <button
                v-for="opt in SCHEDULE_TIME_OPTIONS"
                :key="opt.value"
                type="button"
                :class="['med-chip', { active: medModal.doseTimes.includes(opt.value) }]"
                @click="toggleModalDoseTime(opt.value)"
              >{{ opt.label }}</button>
            </div>
          </div>

          <label class="med-modal-field">
            <span class="med-modal-label">복용량</span>
            <input v-model.trim="medModal.dosage" type="text" placeholder="예: 1정" />
          </label>

          <label class="med-modal-field">
            <span class="med-modal-label">메모</span>
            <input v-model.trim="medModal.memo" type="text" placeholder="예: 식후 30분 복용" />
          </label>

          <div class="med-modal-field">
            <span class="med-modal-label">상태</span>
            <div class="med-modal-status">
              <button type="button" :class="['status-pill', { active: medModal.taken }]" @click="medModal.taken = true">복용 완료</button>
              <button type="button" :class="['status-pill', { active: !medModal.taken }]" @click="medModal.taken = false">복용 전</button>
            </div>
          </div>
        </div>

        <p v-if="medModal.error" class="message error">{{ medModal.error }}</p>

        <div class="med-modal-actions">
          <button type="button" class="med-modal-cancel" @click="closeMedModal">닫기</button>
          <button type="button" class="med-modal-save" :disabled="medModal.saving" @click="saveMedModal">
            {{ medModal.saving ? '저장 중...' : '저장' }}
          </button>
        </div>
      </div>
    </div>

    <div v-if="foodModal.open" class="med-modal-backdrop" @click.self="closeFoodModal">
      <div class="med-modal">
        <header class="med-modal-head">
          <div class="med-modal-title">
            <strong>{{ foodModal.name }}</strong>
            <span>{{ foodModal.category }} · 1회 {{ foodModal.servingWeight }}g</span>
          </div>
          <button type="button" class="med-modal-close" aria-label="닫기" @click="closeFoodModal">×</button>
        </header>

        <div class="med-modal-info">
          <div class="food-summary">
            <div v-for="row in foodModalSummary" :key="row.label" class="food-summary-item">
              <span>{{ row.label }}</span>
              <b>{{ row.value }} {{ row.unit }}</b>
            </div>
          </div>
        </div>

        <div class="med-modal-form">
          <div class="med-modal-field">
            <span class="med-modal-label">끼니</span>
            <div class="med-modal-chips">
              <button
                v-for="meal in MEAL_TYPES"
                :key="meal.value"
                type="button"
                :class="['med-chip', { active: foodModal.time === meal.value }]"
                @click="foodModal.time = meal.value"
              >{{ meal.label }}</button>
            </div>
          </div>

          <div class="med-modal-field">
            <span class="med-modal-label">섭취량</span>
            <div class="food-qty-row">
              <div class="food-unit-toggle">
                <button type="button" :class="{ active: foodModal.amountUnit === 'COUNT' }" @click="changeFoodModalUnit('COUNT')">개</button>
                <button type="button" :class="{ active: foodModal.amountUnit === 'GRAM' }" @click="changeFoodModalUnit('GRAM')">g</button>
              </div>
              <input v-model.number="foodModal.amount" type="number" inputmode="decimal" min="0.1" step="any" />
              <span class="food-qty-grams">{{ foodModalGrams }}g</span>
            </div>
          </div>

          <label class="med-modal-field">
            <span class="med-modal-label">메모</span>
            <input v-model.trim="foodModal.memo" type="text" placeholder="예: 드레싱 제외, 반만 먹음" />
          </label>
        </div>

        <p v-if="foodModal.error" class="message error">{{ foodModal.error }}</p>

        <div class="med-modal-actions">
          <button type="button" class="med-modal-cancel" @click="closeFoodModal">닫기</button>
          <button type="button" class="med-modal-save" :disabled="foodModal.saving" @click="saveFoodModal">
            {{ foodModal.saving ? '저장 중...' : '저장' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, inject, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

import {
  deleteDietFood,
  deleteDietMedication,
  getDiet,
  getDietMedicationRecords,
  syncDietFoods,
  syncDietMedications,
  updateDietFood,
  updateDietMedication,
  updateScheduledMedicationStatus,
} from '../api/dietApi.js'
import { clearMedicationSchedule, getMedicationCalendar, getUserMedications, updateMedicationSchedule } from '../api/medicationApi.js'
import { getMyProfile } from '../api/userApi.js'
import AppDatePicker from '../components/common/AppDatePicker.vue'

const MEAL_TYPES = [
  { value: 'BREAKFAST', label: '아침', icon: '☼' },
  { value: 'LUNCH', label: '점심', icon: '☀'},
  { value: 'DINNER', label: '저녁', icon: '☾' },
  { value: 'SNACK', label: '간식', icon: '♧'},
]
const MANUAL_MEDICATION_TIMES = {
  morning: '아침',
  lunch: '점심',
  evening: '저녁',
  bedtime: '취침 전',
  as_needed: '필요 시',
  daily: '내 약 목록',
}
const DOSE_TIME_LABELS = {
  MORNING: '아침',
  LUNCH: '점심',
  DINNER: '저녁',
  BEDTIME: '취침 전',
}
const MACROS = [
  { key: 'carbohydrate', label: '탄수화물', unit: 'g' },
  { key: 'protein', label: '단백질', unit: 'g' },
  { key: 'fat', label: '지방', unit: 'g' },
  { key: 'sodium', label: '나트륨', unit: 'mg' },
]
const CALORIE_TARGET = 1700
const MACRO_TARGETS = { carbohydrate: 213, protein: 85, fat: 47, sodium: 1500 }
const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토']
const WEEKDAY_LABELS = ['일', '월', '화', '수', '목', '금', '토']
const CALENDAR_SKELETON_CELLS = 35
const MIN_LOADING_MS = 100

const auth = inject('auth')
const router = useRouter()
const userId = computed(() => auth?.currentUser.value?.userId || null)

const date = ref(today())
const diet = ref(null)
const profile = ref(null)
const medicationCalendar = ref(null)
const medicationRecords = ref([])
const userMedications = ref([])

const DIRECT_TIME_OPTIONS = [
  { value: 'morning', label: '아침' },
  { value: 'lunch', label: '점심' },
  { value: 'evening', label: '저녁' },
  { value: 'bedtime', label: '취침 전' },
  { value: 'as_needed', label: '필요 시' },
]
const SCHEDULE_TIME_OPTIONS = [
  { value: 'MORNING', label: '아침' },
  { value: 'LUNCH', label: '점심' },
  { value: 'DINNER', label: '저녁' },
  { value: 'BEDTIME', label: '취침 전' },
]

const medModal = reactive({
  open: false,
  mode: 'direct',
  saving: false,
  error: '',
  entryId: null,
  userMedicationId: null,
  schedule: null,
  itemName: '',
  entpName: '',
  dosage: '',
  info: [],
  time: 'morning',
  doseTimes: [],
  memo: '',
  taken: true,
})

const foodModal = reactive({
  open: false,
  saving: false,
  error: '',
  entryId: null,
  name: '',
  category: '',
  servingWeight: 100,
  nutrients: {},
  time: 'BREAKFAST',
  amount: 1,
  amountUnit: 'COUNT',
  memo: '',
})

const listError = ref('')
const calendarError = ref('')
const loadingDiet = ref(true)
const loadingProfile = ref(true)
const loadingMedicationCalendar = ref(true)
const loadingMedicationRecords = ref(true)
const loadingUserMedications = ref(true)

let dietRequestId = 0
let medicationCalendarRequestId = 0
let medicationRecordsRequestId = 0

const loadingScheduledMedications = computed(() => (
  loadingDiet.value || loadingMedicationCalendar.value || loadingUserMedications.value
))
const loadingMedicationCalendarView = computed(() => (
  loadingMedicationCalendar.value || loadingMedicationRecords.value
))

const consumedFoods = computed(() => diet.value?.consumedFoods || [])
const currentMedications = computed(() => diet.value?.currentMedications || [])
const directMedications = computed(() => currentMedications.value.filter((entry) => entry.time !== 'daily'))

// 스케줄 약의 날짜별 복용여부는 동기화된 'daily' 항목의 taken 플래그에서 읽는다.
const scheduledTakenMap = computed(() => {
  const map = {}
  for (const entry of currentMedications.value) {
    if (entry.time === 'daily' && entry.data?.userMedicationId != null) {
      map[entry.data.userMedicationId] = entry.data.taken === true
    }
  }
  return map
})
const userMedScheduleMap = computed(() => {
  const map = {}
  for (const item of userMedications.value) {
    if (item.userMedicationId != null) map[item.userMedicationId] = item
  }
  return map
})

// 음식 수정 모달: 사용자가 선택한 단위를 g으로 환산해 영양값을 계산한다.
const foodModalGrams = computed(() => {
  const value = Number(foodModal.amount) || 0
  return num(foodModal.amountUnit === 'GRAM' ? value : value * foodModal.servingWeight)
})
const foodModalQuantity = computed(() => foodModalGrams.value / 100)
const foodModalSummary = computed(() => {
  const q = foodModalQuantity.value
  const n = foodModal.nutrients || {}
  return [
    { label: '칼로리', value: num((n.calories || 0) * q), unit: 'kcal' },
    { label: '탄수화물', value: num((n.carbohydrate || 0) * q), unit: 'g' },
    { label: '단백질', value: num((n.protein || 0) * q), unit: 'g' },
    { label: '지방', value: num((n.fat || 0) * q), unit: 'g' },
    { label: '나트륨', value: num((n.sodium || 0) * q), unit: 'mg' },
  ]
})
const displayName = computed(() => auth?.currentUser.value?.name || '사용자')
const avatarLetter = computed(() => displayName.value.slice(0, 1))
const profileAge = computed(() => {
  if (!profile.value?.birthDate) return null
  const birth = new Date(profile.value.birthDate + 'T00:00:00')
  if (Number.isNaN(birth.getTime())) return null
  const todayDate = new Date()
  let age = todayDate.getFullYear() - birth.getFullYear()
  const birthdayPassed = todayDate.getMonth() > birth.getMonth()
    || (todayDate.getMonth() === birth.getMonth() && todayDate.getDate() >= birth.getDate())
  if (!birthdayPassed) age -= 1
  return age
})
const calendarYear = computed(() => Number(date.value.slice(0, 4)))
const calendarMonth = computed(() => Number(date.value.slice(5, 7)))

const dateLabel = computed(() => {
  const d = new Date(date.value + 'T00:00:00')
  return `${date.value.slice(5)} (${WEEKDAYS[d.getDay()]})`
})
const foodsByMeal = computed(() => {
  const groups = { BREAKFAST: [], LUNCH: [], DINNER: [], SNACK: [] }
  for (const entry of consumedFoods.value) {
    if (groups[entry.time]) groups[entry.time].push(entry)
  }
  return groups
})

const totals = computed(() => {
  const result = { calories: 0, carbohydrate: 0, protein: 0, fat: 0, sodium: 0 }
  for (const entry of consumedFoods.value) {
    const amount = entry.data?.quantity || 1
    const n = entry.data?.nutrients || {}
    result.calories += (n.calories || 0) * amount
    result.carbohydrate += (n.carbohydrate || 0) * amount
    result.protein += (n.protein || 0) * amount
    result.fat += (n.fat || 0) * amount
    result.sodium += (n.sodium || 0) * amount
  }
  return result
})

const macroRows = computed(() => MACROS.map((macro) => {
  const target = MACRO_TARGETS[macro.key]
  const value = Number(totals.value[macro.key]) || 0
  const percent = target ? Math.min(100, Math.round((value / target) * 100)) : 0
  return {
    ...macro,
    target,
    percent,
    width: Math.min(100, Math.max(4, percent)) + '%',
  }
}))
const caloriePercent = computed(() => Math.min(100, Math.round(((Number(totals.value.calories) || 0) / CALORIE_TARGET) * 100)))

const selectedDayMedications = computed(() => {
  return medicationCalendar.value?.days?.find((day) => day.date === date.value)?.medications || []
})

const recordsByDate = computed(() => {
  const map = {}
  for (const day of medicationRecords.value || []) {
    map[day.date] = day.medications || []
  }
  return map
})

const calendarCells = computed(() => {
  const days = medicationCalendar.value?.days || []
  if (!days.length) return []

  const cells = []
  const first = new Date(days[0].date + 'T00:00:00')
  for (let i = 0; i < first.getDay(); i += 1) {
    cells.push({ key: `blank-${i}`, date: null, medications: [] })
  }
  for (const day of days) {
    // 정기 복용(스케줄)과 직접 기록한 복약을 함께 표시한다.
    const scheduled = (day.medications || []).map((med) => ({
      key: `sch-${med.userMedicationId}`,
      itemName: med.itemName,
      recorded: false,
    }))
    const recorded = (recordsByDate.value[day.date] || []).map((med, index) => ({
      key: `rec-${med.entryId || index}`,
      itemName: med.itemName,
      recorded: true,
    }))
    cells.push({ key: day.date, date: day.date, medications: [...scheduled, ...recorded] })
  }
  return cells
})

onMounted(() => {
  if (userId.value) {
    syncSchedules()
    loadProfile()
    loadMedicationCalendar()
    loadMedicationRecords()
    loadUserMedications()
  }
})

function holdMinLoading(startedAt) {
  const remaining = MIN_LOADING_MS - (Date.now() - startedAt)
  return remaining > 0 ? new Promise((resolve) => setTimeout(resolve, remaining)) : Promise.resolve()
}

function isCurrentMonth(year, month) {
  return year === calendarYear.value && month === calendarMonth.value
}

async function loadDiet(targetDate = date.value) {
  if (!userId.value) return
  const requestId = ++dietRequestId
  const startedAt = Date.now()
  loadingDiet.value = true
  listError.value = ''
  try {
    const { data } = await getDiet(userId.value, targetDate)
    if (requestId === dietRequestId && targetDate === date.value) diet.value = data
  } catch (error) {
    if (requestId === dietRequestId && targetDate === date.value) {
      diet.value = null
      listError.value = extractError(error)
    }
  } finally {
    await holdMinLoading(startedAt)
    if (requestId === dietRequestId && targetDate === date.value) loadingDiet.value = false
  }
}

async function loadProfile() {
  if (!userId.value) return
  const startedAt = Date.now()
  loadingProfile.value = true
  try {
    const { data } = await getMyProfile(userId.value)
    profile.value = data
  } catch {
    profile.value = null
  } finally {
    await holdMinLoading(startedAt)
    loadingProfile.value = false
  }
}

async function loadMedicationCalendar() {
  if (!userId.value) return
  const year = calendarYear.value
  const month = calendarMonth.value
  const requestId = ++medicationCalendarRequestId
  const startedAt = Date.now()
  loadingMedicationCalendar.value = true
  calendarError.value = ''
  try {
    const { data } = await getMedicationCalendar(userId.value, year, month)
    if (requestId === medicationCalendarRequestId && isCurrentMonth(year, month)) medicationCalendar.value = data
  } catch (error) {
    if (requestId === medicationCalendarRequestId && isCurrentMonth(year, month)) {
      medicationCalendar.value = null
      calendarError.value = extractError(error)
    }
  } finally {
    await holdMinLoading(startedAt)
    if (requestId === medicationCalendarRequestId && isCurrentMonth(year, month)) loadingMedicationCalendar.value = false
  }
}

async function loadMedicationRecords() {
  if (!userId.value) return
  const year = calendarYear.value
  const month = calendarMonth.value
  const requestId = ++medicationRecordsRequestId
  const startedAt = Date.now()
  loadingMedicationRecords.value = true
  try {
    const { data } = await getDietMedicationRecords(userId.value, year, month)
    if (requestId === medicationRecordsRequestId && isCurrentMonth(year, month)) medicationRecords.value = data || []
  } catch {
    if (requestId === medicationRecordsRequestId && isCurrentMonth(year, month)) medicationRecords.value = []
  } finally {
    await holdMinLoading(startedAt)
    if (requestId === medicationRecordsRequestId && isCurrentMonth(year, month)) loadingMedicationRecords.value = false
  }
}

async function loadUserMedications() {
  if (!userId.value) return
  const startedAt = Date.now()
  loadingUserMedications.value = true
  try {
    const { data } = await getUserMedications(userId.value)
    userMedications.value = data?.items || []
  } catch {
    userMedications.value = []
  } finally {
    await holdMinLoading(startedAt)
    loadingUserMedications.value = false
  }
}

async function syncSchedules(targetDate = date.value) {
  if (!userId.value) return
  const requestId = ++dietRequestId
  const startedAt = Date.now()
  loadingDiet.value = true
  listError.value = ''
  try {
    // 정기 복용·정기 식품을 해당 날짜 기록에 동기화한 뒤 한 번만 불러온다.
    await syncDietMedications(userId.value, targetDate)
    await syncDietFoods(userId.value, targetDate)
    const { data } = await getDiet(userId.value, targetDate)
    if (requestId === dietRequestId && targetDate === date.value) diet.value = data
  } catch (error) {
    if (requestId === dietRequestId && targetDate === date.value) {
      diet.value = null
      listError.value = extractError(error)
    }
  } finally {
    await holdMinLoading(startedAt)
    if (requestId === dietRequestId && targetDate === date.value) {
      loadingDiet.value = false
    }
  }
}

async function removeFood(entryId) {
  if (!userId.value) return
  const targetDate = date.value
  listError.value = ''
  try {
    const { data } = await deleteDietFood(userId.value, entryId, targetDate)
    if (targetDate === date.value) diet.value = data
  } catch (error) {
    listError.value = extractError(error)
  }
}

async function removeMedication(entryId) {
  if (!userId.value || !entryId) return
  const targetDate = date.value
  listError.value = ''
  try {
    const { data } = await deleteDietMedication(userId.value, entryId, targetDate)
    if (targetDate === date.value) diet.value = data
    if (targetDate.slice(0, 7) === date.value.slice(0, 7)) {
      medicationRecords.value = medicationRecords.value.map((day) => (
        day.date === targetDate
          ? {
              ...day,
              medications: (day.medications || []).filter((medication) => String(medication.entryId) !== String(entryId)),
            }
          : day
      ))
    }
  } catch (error) {
    listError.value = extractError(error)
  }
}

async function removeScheduledMedication(userMedicationId) {
  if (!userId.value || !userMedicationId) return
  const targetDate = date.value
  listError.value = ''
  calendarError.value = ''
  try {
    await clearMedicationSchedule(userId.value, userMedicationId)
    userMedications.value = userMedications.value.filter((medication) => (
      String(medication.userMedicationId) !== String(userMedicationId)
    ))
    if (medicationCalendar.value) {
      medicationCalendar.value = {
        ...medicationCalendar.value,
        days: (medicationCalendar.value.days || []).map((day) => ({
          ...day,
          medications: (day.medications || []).filter((medication) => (
            String(medication.userMedicationId) !== String(userMedicationId)
          )),
        })),
      }
    }
    if (diet.value) {
      diet.value = {
        ...diet.value,
        currentMedications: (diet.value.currentMedications || []).filter((entry) => (
          String(entry.data?.userMedicationId) !== String(userMedicationId)
        )),
      }
    }
    const { data } = await syncDietMedications(userId.value, targetDate)
    if (targetDate === date.value) diet.value = data
  } catch (error) {
    listError.value = extractError(error)
  }
}

function goFoodAdd(meal = '') {
  const query = meal ? { date: date.value, meal } : { date: date.value }
  router.push({ name: 'foods', query })
}

function goMedicationAdd() {
  router.push({ name: 'medications', query: { date: date.value } })
}

function shiftDate(delta) {
  const d = new Date(date.value + 'T00:00:00')
  const beforeMonth = date.value.slice(0, 7)
  d.setDate(d.getDate() + delta)
  date.value = toYmd(d)
  syncSchedules()
  if (date.value.slice(0, 7) !== beforeMonth) {
    loadMedicationCalendar()
    loadMedicationRecords()
  }
}

function onDateChange() {
  syncSchedules()
  loadMedicationCalendar()
  loadMedicationRecords()
}

function shiftMonth(delta) {
  const d = new Date(date.value + 'T00:00:00')
  d.setMonth(d.getMonth() + delta)
  d.setDate(1)
  date.value = toYmd(d)
  syncSchedules()
  loadMedicationCalendar()
  loadMedicationRecords()
}

function selectCalendarDate(targetDate) {
  date.value = targetDate
  syncSchedules()
}

function medKey(entry, index) {
  return `${entry.time}-${entry.data?.itemSeq || index}-${index}`
}

function medName(data) {
  return data?.itemName || data?.medication?.itemName || '이름 없는 약물'
}

function medCompany(data) {
  return data?.entpName || data?.medication?.entpName || '-'
}

function manualTimeLabel(value) {
  return MANUAL_MEDICATION_TIMES[value] || value || '시간 미지정'
}

function doseTimeLabel(value) {
  return DOSE_TIME_LABELS[value] || value
}

function genderLabel(value) {
  if (value === 'MALE' || value === 'M') return '남성'
  if (value === 'FEMALE' || value === 'F') return '여성'
  return value || '-'
}

function scheduledDoseLabel(med) {
  const times = med?.doseTimes || []
  if (!times.length) return '-'
  return times.map(doseTimeLabel).join(', ')
}

function entryNutri(entry, key) {
  return (entry.data?.nutrients?.[key] || 0) * (entry.data?.quantity || 1)
}

function mealSummary(mealType) {
  return foodsByMeal.value[mealType].reduce((sum, entry) => ({
    calories: sum.calories + entryNutri(entry, 'calories'),
    carbohydrate: sum.carbohydrate + entryNutri(entry, 'carbohydrate'),
    protein: sum.protein + entryNutri(entry, 'protein'),
    fat: sum.fat + entryNutri(entry, 'fat'),
    sodium: sum.sodium + entryNutri(entry, 'sodium'),
  }), { calories: 0, carbohydrate: 0, protein: 0, fat: 0, sodium: 0 })
}

function quantityLabel(entry) {
  const amount = Number(entry.data?.amount)
  const amountUnit = entry.data?.amountUnit
  if (amount > 0 && (amountUnit === 'COUNT' || amountUnit === 'GRAM')) {
    return `${num(amount)}${amountUnit === 'GRAM' ? 'g' : '개'}`
  }
  // 이전 기록은 기존 quantity에서 역산해 호환한다.
  const quantity = Number(entry.data?.quantity) || 1
  const grams = Math.round(quantity * 100)
  const servingWeight = Number(entry.data?.servingWeight) || 100
  const servings = (quantity * 100) / servingWeight
  return `${num(servings)}개 (${grams}g)`
}

function num(value) {
  return Math.round((Number(value) || 0) * 10) / 10
}

function toYmd(d) {
  const offset = d.getTimezoneOffset() * 60000
  return new Date(d - offset).toISOString().slice(0, 10)
}

function today() {
  return toYmd(new Date())
}

function buildMedInfo(source) {
  const fields = [
    { label: '효능', value: source?.efcyQesitm },
    { label: '복용 방법', value: source?.useMethodQesitm },
    { label: '주의사항', value: source?.atpnWarnQesitm || source?.atpnQesitm },
    { label: '상호작용', value: source?.intrcQesitm },
  ]
  return fields.filter((field) => field.value && String(field.value).trim())
}

function directStatusLabel(entry) {
  return entry.data?.taken === false ? '복용 전' : '복용 완료'
}

function scheduledStatusLabel(med) {
  return scheduledTakenMap.value[med.userMedicationId] === true ? '복용 완료' : '복용 전'
}

function openDirectMedModal(entry) {
  const data = entry.data || {}
  medModal.mode = 'direct'
  medModal.error = ''
  medModal.entryId = data.entryId || null
  medModal.userMedicationId = null
  medModal.schedule = null
  medModal.itemName = medName(data)
  medModal.entpName = medCompany(data)
  medModal.dosage = data.dosage || ''
  medModal.info = buildMedInfo(data)
  medModal.time = entry.time && MANUAL_MEDICATION_TIMES[entry.time] && entry.time !== 'daily' ? entry.time : 'morning'
  medModal.doseTimes = []
  medModal.memo = data.memo || ''
  medModal.taken = data.taken !== false
  medModal.open = true
}

function openScheduledMedModal(med) {
  const schedule = userMedScheduleMap.value[med.userMedicationId] || null
  medModal.mode = 'scheduled'
  medModal.error = ''
  medModal.entryId = null
  medModal.userMedicationId = med.userMedicationId
  medModal.schedule = schedule
  medModal.itemName = med.itemName || schedule?.itemName || '이름 없는 약물'
  medModal.entpName = med.entpName || schedule?.entpName || '-'
  medModal.dosage = med.dosage || schedule?.dosage || ''
  medModal.info = buildMedInfo(schedule || med)
  medModal.time = 'morning'
  medModal.doseTimes = [...(med.doseTimes || schedule?.doseTimes || [])]
  medModal.memo = schedule?.memo || ''
  medModal.taken = scheduledTakenMap.value[med.userMedicationId] === true
  medModal.open = true
}

function closeMedModal() {
  medModal.open = false
  medModal.error = ''
}

function toggleModalDoseTime(value) {
  const index = medModal.doseTimes.indexOf(value)
  if (index >= 0) medModal.doseTimes.splice(index, 1)
  else medModal.doseTimes.push(value)
}

async function saveMedModal() {
  if (!userId.value) return
  medModal.saving = true
  medModal.error = ''
  try {
    if (medModal.mode === 'direct') {
      if (!medModal.entryId) throw new Error('수정할 수 없는 기록입니다.')
      await updateDietMedication(userId.value, medModal.entryId, {
        date: date.value,
        time: medModal.time,
        dosage: medModal.dosage,
        memo: medModal.memo,
        taken: medModal.taken,
      })
    } else {
      if (!medModal.doseTimes.length) throw new Error('복용 시간을 1개 이상 선택하세요.')
      const schedule = medModal.schedule
      if (!schedule) throw new Error('스케줄 정보를 찾을 수 없습니다.')
      await updateMedicationSchedule(userId.value, medModal.userMedicationId, {
        startDate: schedule.startDate,
        endDate: schedule.endDate,
        intervalDays: schedule.intervalDays,
        doseTimes: medModal.doseTimes,
        dosage: medModal.dosage,
        memo: medModal.memo,
      })
      await updateScheduledMedicationStatus(userId.value, {
        date: date.value,
        userMedicationId: medModal.userMedicationId,
        taken: medModal.taken,
      })
    }
    await loadDiet()
    await loadMedicationCalendar()
    await loadMedicationRecords()
    await loadUserMedications()
    medModal.open = false
  } catch (error) {
    medModal.error = extractError(error)
  } finally {
    medModal.saving = false
  }
}

function openFoodModal(entry) {
  const data = entry.data || {}
  const quantity = Number(data.quantity) || 1
  const servingWeight = Number(data.servingWeight) || 100
  foodModal.error = ''
  foodModal.entryId = data.entryId || null
  foodModal.name = data.name || '이름 없는 음식'
  foodModal.category = data.category || '식품'
  foodModal.servingWeight = servingWeight
  foodModal.nutrients = data.nutrients || {}
  foodModal.time = entry.time || 'BREAKFAST'
  foodModal.amount = Number(data.amount) > 0 ? Number(data.amount) : Math.round(((quantity * 100) / servingWeight) * 10) / 10
  foodModal.amountUnit = data.amountUnit === 'GRAM' ? 'GRAM' : 'COUNT'
  foodModal.memo = data.memo || ''
  foodModal.open = true
}

function closeFoodModal() {
  foodModal.open = false
  foodModal.error = ''
}

function changeFoodModalUnit(nextUnit) {
  if (nextUnit === foodModal.amountUnit) return
  const grams = foodModalGrams.value
  foodModal.amountUnit = nextUnit
  foodModal.amount = nextUnit === 'GRAM' ? num(grams) : num(grams / foodModal.servingWeight)
}

async function saveFoodModal() {
  if (!userId.value) return
  if (!foodModal.entryId) {
    foodModal.error = '수정할 수 없는 기록입니다.'
    return
  }
  foodModal.saving = true
  foodModal.error = ''
  try {
    if (!(Number(foodModal.amount) > 0)) throw new Error('섭취량은 0보다 크게 입력하세요.')
    await updateDietFood(userId.value, foodModal.entryId, {
      date: date.value,
      time: foodModal.time,
      amount: Number(foodModal.amount),
      amountUnit: foodModal.amountUnit,
      memo: foodModal.memo,
    })
    await loadDiet()
    foodModal.open = false
  } catch (error) {
    foodModal.error = extractError(error)
  } finally {
    foodModal.saving = false
  }
}

function extractError(error) {
  return error.response?.data?.message || error.response?.data?.error || error.message || 'API 호출에 실패했습니다.'
}
</script>

<style scoped>
.diet-page {
  max-width: 1180px;
  margin: 1.4rem auto;
  padding: 0 1rem;
  color: var(--color-text);
  font-size: 0.86rem;
}

.page-header,
.card-head,
.meal-head,
.date-nav,
.month-nav {
  display: flex;
  align-items: center;
}

.page-header {
  justify-content: flex-start;
  gap: 0.8rem;
  margin-bottom: 0.9rem;
}

.page-header h1 {
  margin: 0;
  font-size: 1.3rem;
}

.date-nav,
.month-nav {
  gap: 0.3rem;
}

.nav-arrow,
.ghost-btn {
  border: 1px solid var(--color-border);
  border-radius: var(--radius-7);
  background: var(--color-white);
  color: var(--color-primary);
  font-weight: var(--font-weight-bold);
  cursor: pointer;
}

.nav-arrow {
  width: 1.9rem;
  height: 1.9rem;
  padding: 0;
  font-size: 1.1rem;
  line-height: 1;
}



.header-date-picker {
  width: 8.6rem;
}

.header-date-picker :deep(.date-picker-trigger) {
  min-height: 2rem;
  height: 2rem;
  padding: 0 0.65rem;
  border-radius: var(--radius-7);
  color: var(--color-primary);
  font-size: 0.78rem;
  font-weight: var(--font-weight-bold);
}


.main,
.side {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  min-width: 0;
}

.side {
  position: sticky;
  top: 1rem;
}

.card {
  padding: 1rem 1.1rem;
  background: var(--color-white);
  border: 1px solid var(--color-border-card);
  border-radius: var(--radius-sm);
}


.card-title {
  margin: 0 0 0.8rem;
  font-size: 1rem;
}

.card-title.nomargin {
  margin: 0;
}










.data-table th.num,
.data-table td.num {
  text-align: right;
  font-variant-numeric: tabular-nums;
}





.col-time { width: 22%; }
.col-dose { width: 12%; }
.col-status { width: 4.5rem; text-align: center; }
.col-action { width: 2.2rem; text-align: center; }



.badge,
.time-tag,
.calendar-med {
  display: inline-block;
  border-radius: var(--radius-pill);
  font-size: 0.72rem;
  font-weight: var(--font-weight-bold);
}

.badge.pending {
  padding: 0.15rem 0.5rem;
  background: #f0f2f1;
  color: var(--color-text-soft);
}


.ghost-btn {
  padding: 0.4rem 0.7rem;
  background: var(--color-surface-green);
  font-size: 0.8rem;
}

.ghost-btn.small {
  width: 1.75rem;
  height: 1.75rem;
  padding: 0;
}

.ghost-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.calendar-grid {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 0.35rem;
}

.weekday-grid {
  margin-bottom: 0.35rem;
  color: var(--color-text-soft);
  font-size: 0.75rem;
  font-weight: var(--font-weight-bold);
  text-align: center;
}

.calendar-cell {
  min-height: 5.5rem;
  padding: 0.35rem;
  border: 1px solid var(--color-surface-mint);
  border-radius: var(--radius-7);
  background: var(--color-white);
}

.calendar-cell:not(.blank) {
  cursor: pointer;
}

.calendar-cell:not(.blank):hover {
  border-color: var(--color-primary);
  background: #f5fbf7;
}

.calendar-cell.blank {
  background: #f8faf9;
}

.calendar-cell.today {
  border-color: var(--color-primary);
  background: #f5fbf7;
}

.calendar-day {
  width: 1.55rem;
  height: 1.55rem;
  padding: 0;
  border: none;
  border-radius: var(--radius-round);
  background: transparent;
  color: var(--color-text);
  font-weight: var(--font-weight-extrabold);
  cursor: pointer;
}

.calendar-cell.today .calendar-day {
  background: var(--color-primary);
  color: var(--color-white);
}

.calendar-meds {
  display: flex;
  flex-direction: column;
  gap: 0.18rem;
  margin-top: 0.25rem;
}

.calendar-med {
  max-width: 100%;
  padding: 0.1rem 0.35rem;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  background: var(--color-surface-green);
  color: var(--color-primary);
}

.calendar-med.recorded {
  background: #fdf0e3;
  color: #c06f1c;
}

.profile-mini {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 0.8rem;
  padding: 0.85rem;
}

.avatar {
  width: 45px;
  height: 42px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-round);
  background: var(--color-primary);
  color: var(--color-white);
  font-weight: var(--font-weight-extrabold);
  font-size: 1.1rem;
}

.profile-mini strong {
  display: block;
  font-size: 0.92rem;
}

.body-meta {
  display: block;
  margin-top: 0.18rem;
  color: var(--color-text-soft);
  font-size: 0.74rem;
}



.total-kcal {
  display: flex;
  align-items: baseline;
  justify-content: flex-end;
  gap: 0.35rem;
  margin-bottom: 0.8rem;
  color: var(--color-primary);
}

.total-kcal b {
  font-size: 1.9rem;
}

.macro-list {
  display: flex;
  flex-direction: column;
  gap: 0.45rem;
}

.macro {
  display: flex;
  justify-content: space-between;
  gap: 0.5rem;
  color: var(--color-text-green-muted);
}

.macro b {
  color: var(--color-text);
  font-variant-numeric: tabular-nums;
}

.message {
  margin: 0.5rem 0;
  font-size: 0.82rem;
  color: var(--color-text-soft);
}

.message.error {
  color: var(--color-danger);
}

/* Diet dashboard redesign */
.diet-page {
  max-width: 1380px;
  margin: 0 auto;
  padding: 1.55rem 1.55rem 1.8rem;
  color: var(--color-text-strong);
  font-size: 0.95rem;
}

.page-header {
  margin-bottom: 1.1rem;
}

.page-header h1 {
  color: #121b24;
  font-size: 1.38rem;
  line-height: 1.2;
}

.diet-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 252px;
  gap: 0.9rem;
  align-items: start;
}

.diet-layout .side {
  position: sticky;
  top: 58px;
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
  min-width: 0;
}

.card {
  border-color: var(--color-border-option);
  border-radius: var(--radius-sm);
  box-shadow: 0 12px 28px rgb(23 33 43 / 5%);
}


.primary-ghost,
.ghost-btn,
.add-btn,
.outline-btn {
  border-radius: var(--radius-sm);
  font-weight: var(--font-weight-black);
  cursor: pointer;
}



.ghost-btn {
  border-color: #cfe1e0;
  background: var(--color-white);
  color: var(--color-accent);
}

.ghost-btn.solid {
  border-color: var(--color-accent);
  background: var(--color-accent);
  color: var(--color-white);
}

.meal-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 0.62rem;
}

.meal-table-card {
  display: grid;
  grid-template-columns: 78px minmax(0, 1fr);
  min-width: 0;
  overflow: hidden;
  border: 1px solid var(--color-border-subtle);
  border-radius: var(--radius-sm);
  background: var(--color-white);
  box-shadow: 0 8px 20px rgb(23 33 43 / 4%);
}

.meal-stamp {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 0.12rem;
  min-height: 82px;
  padding: 0.72rem 0.42rem;
  border-right: 1px solid var(--color-border-pale);
  background: #fafcfb;
  text-align: center;
}

.meal-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  margin-bottom: 0.18rem;
  border-radius: var(--radius-round);
  background: #fbf2d8;
  color: #ef9f18;
  font-size: 1.42rem;
  font-weight: var(--font-weight-black);
}

.meal-stamp strong {
  color: var(--color-text-strong);
  font-size: 0.98rem;
  line-height: 1.1;
}

.meal-stamp span:last-child {
  color: var(--color-text-slate);
  font-size: 0.78rem;
  font-weight: var(--font-weight-bold);
}

.meal-table-wrap {
  position: relative;
  min-width: 0;
  overflow-x: auto;
  scrollbar-width: none;
  -ms-overflow-style: none;
}

.meal-table-wrap::-webkit-scrollbar {
  display: none;
}


.meal-table {
  width: 100%;
  min-width: 560px;
  border-collapse: collapse;
  table-layout: fixed;
}

.meal-table th,
.meal-table td {
  min-height: 32px;
  padding: 0.44rem 0.28rem;
  border-bottom: 1px solid #edf1f2;
  color: #334249;
  font-size: 0.79rem;
  line-height: 1.28;
  text-align: center;
  vertical-align: middle;
}

.meal-table th {
  height: 36px;
  background: #fbfdfd;
  color: #53666d;
  font-size: 0.75rem;
  font-weight: var(--font-weight-black);
  white-space: nowrap;
}

.meal-table th:first-child,
.meal-table td:first-child {
  text-align: left;
}

.meal-table th:first-child {
  width: 21%;
}

.meal-table th:nth-child(2) {
  width: 13%;
}

.meal-table th:nth-child(3) {
  width: 7%;
}

.meal-table th:nth-child(8) {
  width: 8%;
}

.action-col {
  width: 40px;
}

.food-name-cell {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--color-text-strong);
  font-weight: var(--font-weight-black);
}

.memo-cell {
  overflow: hidden;
  color: #5d6e75;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.nutrient-pill {
  font-size: 0.78rem;
  font-weight: var(--font-weight-extrabold);
  font-variant-numeric: tabular-nums;
}

.nutrient-pill.nutri-carb {
  color: #4b7bd6;
}

.nutrient-pill.nutri-protein {
  color: #68902c;
}

.nutrient-pill.nutri-fat {
  color: #d29118;
}

.nutrient-pill.nutri-sodium {
  color: #e15976;
}

.table-del {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 1.45rem;
  height: 1.45rem;
  padding: 0;
  border: 0;
  border-radius: var(--radius-round);
  background: rgb(255 255 255 / 92%);
  color: var(--color-text-soft);
  font-size: 0.95rem;
  font-weight: var(--font-weight-extrabold);
  line-height: 1;
  cursor: pointer;
  box-shadow: var(--shadow-control);
}

.table-del:hover {
  background: var(--color-surface-danger);
  color: var(--color-danger);
}

.meal-empty {
  height: 36px;
  color: #87969d;
  font-size: 0.8rem;
  font-weight: var(--font-weight-extrabold);
  text-align: center !important;
}

.meal-total-row td {
  background: var(--color-surface-soft);
  color: var(--color-text-strong);
  font-weight: var(--font-weight-black);
}



.primary-ghost:hover,
.meal-add-btn:hover,
.outline-btn:hover {
  filter: brightness(0.97);
}

.med-columns {
  display: grid;
  grid-template-columns: 1fr;
  gap: 0.8rem;
}

.med-panel {
  min-width: 0;
  overflow: hidden;
  border: 1px solid var(--color-border-subtle);
  border-radius: var(--radius-sm);
  background: var(--color-white);
}

.med-panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.7rem;
  min-height: 42px;
  padding: 0.5rem 0.68rem;
  border-bottom: 1px solid #edf1f2;
}

.med-panel-head h3 {
  margin: 0;
  min-width: 0;
  overflow: hidden;
  color: var(--color-text-strong);
  font-size: 0.98rem;
  text-overflow: ellipsis;
  white-space: nowrap;
}


.med-table {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
}

.med-table th,
.med-table td {
  min-height: 36px;
  padding: 0.5rem 0.48rem;
  border-bottom: 1px solid #edf1f2;
  color: #334249;
  font-size: 0.84rem;
  line-height: 1.35;
  text-align: center;
  vertical-align: middle;
}

.med-table th {
  background: #fbfdfd;
  color: #53666d;
  font-size: 0.78rem;
  font-weight: var(--font-weight-black);
  white-space: nowrap;
}

.med-table tr:last-child td {
  border-bottom: 0;
}

.med-table th:first-child,
.med-table td:first-child {
  text-align: left;
}

/* 복약 표 컬럼 너비 (약물명·복용량·복용 시간·메모·상태·삭제) */
.med-table col.col-name {
  width: 26%;
}

.med-table col.col-dose {
  width: 12%;
}

.med-table col.col-time {
  width: 17%;
}

.med-table col.col-status {
  width: 15%;
}

.med-table col.col-action {
  width: 40px;
}
/* col-memo: 나머지 공간 자동 차지 */

.med-name-cell {
  min-width: 0;
}

.med-name-cell strong {
  display: block;
  overflow: hidden;
  color: var(--color-text-strong);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.med-name-cell span {
  display: block;
  margin-top: 0.14rem;
  overflow: hidden;
  color: #697980;
  font-size: 0.74rem;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.med-status {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 56px;
  min-height: 24px;
  padding: 0 0.42rem;
  font-size: 0.75rem;
  font-weight: var(--font-weight-black);
  white-space: nowrap;
}

.med-status.complete {
  color: #2c8a7f;
}

.med-status.pending {
  color: #3772c4;
}

.med-action-col {
  width: 40px;
}

.med-empty {
  height: 46px;
  color: #87969d;
  font-size: 0.82rem;
  font-weight: var(--font-weight-extrabold);
  text-align: center !important;
}



.med-row.scheduled {
  grid-template-columns: minmax(0, 1fr) minmax(82px, auto) auto;
}

.med-row span:not(.time-tag, .badge, .dosage) {
  display: block;
  margin-top: 0.2rem;
  overflow: hidden;
  color: #718188;
  font-size: 0.76rem;
  text-overflow: ellipsis;
  white-space: nowrap;
}


.dosage {
  color: var(--color-text-slate);
  font-size: 0.8rem;
  font-weight: var(--font-weight-extrabold);
}


.nutrition-card {
  position: static;
  padding: 1rem;
}

.nutrition-card .card-title {
  margin-bottom: 1rem;
}

.calorie-goal {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 0.6rem;
  color: var(--color-text-slate);
  font-size: 0.78rem;
  font-weight: var(--font-weight-extrabold);
}

.calorie-goal small {
  color: var(--color-text-soft);
  font-size: 0.72rem;
  font-weight: var(--font-weight-extrabold);
}

.macro-list {
  gap: 0.65rem;
}

.macro {
  display: grid;
  gap: 0.35rem;
}

.macro-label {
  display: flex;
  justify-content: space-between;
  gap: 0.6rem;
  color: var(--color-text-slate);
  font-size: 0.78rem;
}

.macro-label b {
  color: var(--color-text-strong);
  font-variant-numeric: tabular-nums;
}

.macro i {
  display: block;
  height: 7px;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: #e4ecee;
}

.macro i b {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: #00a1ad;
}

.macro:nth-child(2) i b {
  background: #1fa56d;
}

.macro:nth-child(3) i b {
  background: #f1b029;
}

.macro:nth-child(4) i b {
  background: #e84d72;
}

.side-actions {
  display: grid;
  gap: 0.6rem;
  margin-top: 1.05rem;
}

.add-btn,
.outline-btn {
  min-height: 44px;
  border-radius: var(--radius-sm);
  font-size: 0.92rem;
}

.add-btn {
  border: 1.5px solid var(--color-accent);
  background: var(--color-white);
  color: var(--color-accent);
}

.outline-btn {
  border: 1.5px solid var(--color-accent);
  background: var(--color-white);
  color: var(--color-accent);
}

.calendar-cell.today {
  border-color: var(--color-accent);
  background: #f7fcfb;
}

.calendar-cell.today .calendar-day,
.avatar {
  background: var(--color-accent);
}

.total-kcal {
  color: var(--color-accent);
}

.calorie-bar {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 0.55rem;
  align-items: center;
  margin: -0.25rem 0 1rem;
}

.calorie-bar i {
  display: block;
  height: 8px;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: #e4ecee;
}

.calorie-bar b {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: var(--color-accent);
}

.calorie-bar span {
  color: #6f7f85;
  font-size: 0.74rem;
  font-weight: var(--font-weight-black);
}

/* 사이드바(202px)가 열린 상태에서도 본문 표가 눌리지 않도록,
   우측 패널·2단 복약표를 넓은 구간에서 미리 세로로 쌓는다. */
@media (max-width: 1180px) {
  .layout,
  .diet-layout {
    grid-template-columns: 1fr;
  }

  .diet-layout .side,
  .side {
    position: static;
  }

  .med-columns {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 900px) {
  .layout,
  .diet-layout {
    grid-template-columns: 1fr;
  }

  .side {
    position: static;
  }

  .calendar-cell {
    min-height: 4.6rem;
  }

  .meal-grid,
  .med-columns {
    grid-template-columns: 1fr;
  }

  .nutrition-card {
    position: static;
  }
}

@media (max-width: 680px) {
  .diet-page {
    padding: 1rem;
  }

  .page-header,
  .card-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .date-nav,
  .head-actions {
    width: 100%;
  }


  .meal-table-wrap {
    overflow-x: auto;
    scrollbar-width: none;
  }

  .med-row,
  .med-row.scheduled {
    grid-template-columns: minmax(0, 1fr) auto;
  }

}

/* Density pass: reduce nested-card spacing */
.diet-page {
  padding-top: 1.25rem;
}

.diet-layout {
  gap: 0.9rem;
}

.main,
.side {
  gap: 0.85rem;
}

.meal-board,
.medication-board {
  padding: 0;
  border: 0;
  background: transparent;
  box-shadow: none;
}

.meal-grid {
  gap: 0.58rem;
}

.meal-table-card,
.med-panel {
  box-shadow: 0 8px 18px rgb(23 33 43 / 3%);
}

.medication-board > .card-head {
  margin-bottom: 0.55rem;
  padding: 0 0.1rem;
}

.med-columns {
  gap: 0.65rem;
}

.calendar-grid {
  gap: 0.25rem;
}

.calendar-cell {
  min-height: 4.7rem;
}

.profile-mini,
.nutrition-card {
  box-shadow: var(--shadow-soft);
}

/* Section grouping pass */
.section-frame {
  padding: 1rem;
  border: 1px solid var(--color-border-muted);
  border-radius: var(--radius-sm);
  background: var(--color-white);
  box-shadow: var(--shadow-card);
}

.section-frame-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 0.85rem;
  padding-bottom: 0.72rem;
  border-bottom: 1px solid var(--color-surface-cool);
}

.section-frame-head h2 {
  margin: 0;
  color: var(--color-text-strong);
  font-size: 1.02rem;
}

.section-frame-head span {
  display: block;
  margin-top: 0.22rem;
  color: #6f7f85;
  font-size: 0.78rem;
  font-weight: var(--font-weight-extrabold);
}

.meal-board,
.medication-board {
  padding: 1rem;
  border: 1px solid var(--color-border-muted);
  background: var(--color-white);
  box-shadow: var(--shadow-card);
}

.meal-board .meal-grid {
  gap: 0.62rem;
}

.medication-board > .section-frame-head {
  margin-bottom: 0.85rem;
  padding: 0 0 0.72rem;
}

.calendar-panel {
  margin-top: 0.75rem;
  padding-top: 0.8rem;
  border-top: 1px solid var(--color-surface-cool);
}

.calendar-panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.8rem;
  margin-bottom: 0.65rem;
}

.calendar-panel-head h3 {
  margin: 0;
  color: var(--color-text-strong);
  font-size: 0.94rem;
}

.side-summary-frame {
  padding: 0;
  overflow: hidden;
}

.side-summary-frame .profile-mini {
  border: 0;
  border-bottom: 1px solid var(--color-surface-cool);
  border-radius: 0;
  box-shadow: none;
}

.side-summary-frame .nutrition-card {
  border: 0;
  border-radius: 0;
  box-shadow: none;
}

/* 약물명 클릭(상세/수정 모달 열기) */
.med-name-link {
  display: block;
  max-width: 100%;
  padding: 0;
  border: 0;
  background: none;
  overflow: hidden;
  color: var(--color-text-strong);
  font-weight: var(--font-weight-extrabold);
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
}

.med-name-link:hover {
  color: var(--color-accent);
  text-decoration: underline;
}

/* 약 상세/수정 모달 */
.med-modal-backdrop {
  position: fixed;
  inset: 0;
  z-index: 50;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1.2rem;
  background: rgb(17 24 32 / 45%);
}

.med-modal {
  width: 100%;
  max-width: 440px;
  max-height: 88vh;
  overflow-y: auto;
  padding: 1.4rem;
  border-radius: var(--radius-2xl);
  background: var(--color-white);
  box-shadow: 0 24px 60px rgb(17 24 32 / 22%);
}

.med-modal-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 0.8rem;
  margin-bottom: 1rem;
}

.med-modal-title strong {
  display: block;
  color: #101820;
  font-size: 1.15rem;
  line-height: 1.3;
}

.med-modal-title span {
  display: block;
  margin-top: 0.25rem;
  color: var(--color-text-secondary);
  font-size: 0.82rem;
}

.med-modal-close {
  flex-shrink: 0;
  width: 2rem;
  height: 2rem;
  border: 0;
  border-radius: var(--radius-round);
  background: #f1f4f3;
  color: var(--color-text-secondary);
  font-size: 1.1rem;
  line-height: 1;
  cursor: pointer;
}

.med-modal-close:hover {
  background: #e6ebe9;
}

.med-modal-info {
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  margin-bottom: 1.1rem;
  padding: 0.9rem 1rem;
  border-radius: var(--radius-lg);
  background: #f7faf9;
}

.med-modal-info-item h4 {
  margin: 0 0 0.2rem;
  color: var(--color-primary);
  font-size: 0.78rem;
  font-weight: var(--font-weight-extrabold);
}

.med-modal-info-item p {
  margin: 0;
  max-height: 4.5em;
  overflow-y: auto;
  color: #43535b;
  font-size: 0.82rem;
  line-height: 1.5;
}

.med-modal-info-empty {
  margin: 0 0 1.1rem;
  padding: 0.9rem 1rem;
  border-radius: var(--radius-lg);
  background: #f7faf9;
  color: var(--color-text-soft);
  font-size: 0.82rem;
  text-align: center;
}

.med-modal-form {
  display: flex;
  flex-direction: column;
  gap: 0.95rem;
}

.med-modal-field {
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
}

.med-modal-label {
  color: #3f4f58;
  font-size: 0.82rem;
  font-weight: var(--font-weight-extrabold);
}

.med-modal-field input {
  width: 100%;
  padding: 0.55rem 0.7rem;
  border: 1px solid var(--color-border-cool);
  border-radius: var(--radius-9);
  font-size: 0.9rem;
}

.med-modal-field input:focus {
  border-color: var(--color-accent);
  outline: none;
}

.med-modal-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
}

.med-chip {
  padding: 0.35rem 0.8rem;
  border: 1px solid var(--color-border-cool);
  border-radius: var(--radius-pill);
  background: var(--color-white);
  color: var(--color-text-green-muted);
  font-size: 0.82rem;
  font-weight: var(--font-weight-bold);
  cursor: pointer;
}

.med-chip.active {
  border-color: var(--color-accent);
  background: var(--color-accent);
  color: var(--color-white);
}

.med-modal-status {
  display: inline-flex;
  align-self: flex-start;
  gap: 0.2rem;
  padding: 0.2rem;
  border-radius: var(--radius-pill);
  background: #f1f6f4;
}

.status-pill {
  padding: 0.4rem 1rem;
  border: 0;
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--color-text-secondary);
  font-size: 0.82rem;
  font-weight: var(--font-weight-extrabold);
  cursor: pointer;
}

.status-pill.active {
  background: var(--color-accent);
  color: var(--color-white);
}

.med-modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 0.5rem;
  margin-top: 1.3rem;
}

.med-modal-cancel,
.med-modal-save {
  padding: 0.55rem 1.2rem;
  border-radius: var(--radius-9);
  font-size: 0.9rem;
  font-weight: var(--font-weight-extrabold);
  cursor: pointer;
}

.med-modal-cancel {
  border: 1px solid var(--color-border-cool);
  background: var(--color-white);
  color: var(--color-text-green-muted);
}

.med-modal-save {
  border: 0;
  background: var(--color-accent);
  color: var(--color-white);
}

.med-modal-save:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 음식 수정 모달 전용 */
.food-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem 1.1rem;
}

.food-summary-item {
  display: flex;
  flex-direction: column;
  gap: 0.1rem;
}

.food-summary-item span {
  color: var(--color-text-secondary);
  font-size: 0.74rem;
  font-weight: var(--font-weight-bold);
}

.food-summary-item b {
  color: var(--color-text-strong);
  font-size: 0.9rem;
}

.food-qty-row {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.food-unit-toggle {
  display: inline-grid;
  grid-template-columns: repeat(2, 2.3rem);
  overflow: hidden;
  border: 1px solid var(--color-border-cool);
  border-radius: var(--radius-sm);
}

.food-unit-toggle button {
  min-height: 2.2rem;
  border: 0;
  background: var(--color-white);
  color: #68777b;
  font-size: 0.84rem;
  font-weight: var(--font-weight-extrabold);
  cursor: pointer;
}

.food-unit-toggle button + button {
  border-left: 1px solid var(--color-border-cool);
}

.food-unit-toggle button.active {
  background: var(--color-accent);
  color: var(--color-white);
}

.food-qty-row input {
  width: 6rem;
  padding: 0.5rem 0.6rem;
  border: 1px solid var(--color-border-cool);
  border-radius: var(--radius-sm);
  font-size: 0.9rem;
  text-align: center;
}

.food-qty-row input:focus {
  border-color: var(--color-accent);
  outline: none;
}

.food-qty-grams {
  color: var(--color-text-secondary);
  font-size: 0.84rem;
  font-weight: var(--font-weight-bold);
}

/* API 로딩 스켈레톤 + 결과 페이드인 */
.content-fade-in {
  animation: dietContentFadeIn 0.4s ease both;
}

@keyframes dietContentFadeIn {
  from { opacity: 0; transform: translateY(8px); }
  to { opacity: 1; transform: translateY(0); }
}

.skeleton-block {
  display: block;
  border-radius: var(--radius-xs);
  background: linear-gradient(90deg, var(--color-surface-neutral) 25%, var(--color-surface-subtle) 37%, var(--color-surface-neutral) 63%);
  background-size: 400% 100%;
  animation: dietSkeletonShimmer 1.4s ease infinite;
}

@keyframes dietSkeletonShimmer {
  0% { background-position: 100% 0; }
  100% { background-position: -100% 0; }
}

.table-loading-cell {
  height: 64px;
  padding: 0.9rem 1rem !important;
}

.table-skeleton {
  display: grid;
  grid-template-columns: minmax(90px, 1.5fr) minmax(50px, 0.7fr) minmax(120px, 2fr);
  align-items: center;
  gap: 1rem;
}

.skeleton-name,
.skeleton-short,
.skeleton-wide {
  height: 12px;
}

.skeleton-name { width: 75%; }
.skeleton-short { width: 60%; }
.skeleton-wide { width: 85%; }

.calendar-skeleton-grid {
  pointer-events: none;
}

.skeleton-calendar-cell {
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
  min-height: 88px;
}

.skeleton-day {
  width: 22px;
  height: 10px;
}

.skeleton-med {
  width: 72%;
  height: 16px;
  border-radius: var(--radius-pill);
}

.profile-skeleton {
  pointer-events: none;
}

.skeleton-avatar {
  background: linear-gradient(90deg, #e7efeb 25%, #f5f8f6 37%, #e7efeb 63%) !important;
  background-size: 400% 100% !important;
  animation: dietSkeletonShimmer 1.4s ease infinite;
}

.profile-skeleton-lines {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 0.55rem;
}

.skeleton-profile-name {
  width: 88px;
  height: 14px;
}

.skeleton-profile-meta {
  width: 145px;
  max-width: 80%;
  height: 11px;
}

.nutrition-skeleton {
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
  padding-top: 0.25rem;
}

.skeleton-nutrition-label {
  width: 65%;
  height: 12px;
}

.skeleton-kcal {
  width: 48%;
  height: 34px;
  margin: 0.25rem 0;
}

.skeleton-bar,
.skeleton-macro {
  width: 100%;
  height: 9px;
  border-radius: var(--radius-pill);
}

.skeleton-macro {
  margin-top: 0.3rem;
}

@media (prefers-reduced-motion: reduce) {
  .content-fade-in,
  .skeleton-block,
  .skeleton-avatar {
    animation: none;
  }
}
</style>
