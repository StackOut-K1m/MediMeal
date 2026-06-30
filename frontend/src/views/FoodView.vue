<template>
  <div class="food-page">
    <p v-if="!userId" class="message error">로그인 후 이용할 수 있습니다.</p>

    <div v-else class="food-layout">
      <section class="food-main">
        <header class="search-header">
          <h1>식품 검색</h1>
          <form class="search-form" @submit.prevent="handleSearch">
            <span class="search-icon">⌕</span>
            <input v-model.trim="keyword" type="text" placeholder="식품명을 검색하세요" />
            <button v-if="keyword" type="button" class="clear-search" aria-label="검색어 지우기" @click="clearKeyword">×</button>
            <button type="submit" class="search-submit">검색</button>
          </form>
        </header>

        <section class="record-frame">
          <div class="shortcut-grid">
            <section class="shortcut-section">
              <div class="section-head">
                <h2><span class="head-icon"><AppIcon name="clock" :size="16" /></span>최근 기록</h2>
              </div>
              <div v-if="loadingRecent" class="recent-row">
                <div class="recent-card skeleton-card">
                  <span class="sk-line sk-strong"></span>
                  <span class="sk-line sk-sub"></span>
                  <span class="sk-line sk-em"></span>
                </div>
              </div>
              <div v-else-if="recentFoods.length" class="recent-row fade-in">
                <div
                  v-for="food in recentFoods"
                  :key="'recent-' + food.id"
                  class="recent-card"
                  @click="selectByFood(food)"
                >
                  <button type="button" class="recent-del" aria-label="삭제" @click.stop="removeRecentFood(food.id)">×</button>
                  <strong>{{ food.name }}</strong>
                  <span>{{ amountLabel(food.amount, food.amountUnit) }}</span>
                  <em>{{ num(recentCalories(food)) }} kcal</em>
                </div>
              </div>
              <p v-else class="empty-state compact">최근 기록이 없습니다.</p>
            </section>

            <section class="shortcut-section favorite-section">
              <div class="section-head">
                <h2><span class="head-icon"><AppIcon name="star" :size="16" /></span>즐겨찾기</h2>
              </div>
              <div v-if="loadingMyFoods" class="favorite-grid">
                <span class="favorite-pill skeleton-pill" style="width: 110px"></span>
              </div>
              <div v-else-if="myFoods.length" class="favorite-grid fade-in">
                <span v-for="food in myFoods" :key="'fav-' + food.userFoodId" class="favorite-pill">
                  <button type="button" class="favorite-main" @click="selectFavorite(food)">{{ food.name }}</button>
                  <button type="button" class="favorite-del" aria-label="즐겨찾기 삭제" @click="removeMyFood(food.userFoodId)">×</button>
                </span>
              </div>
              <p v-else class="empty-state compact">즐겨찾기한 음식이 없습니다.</p>
            </section>
          </div>

          <section class="results-panel">
            <div class="results-title">
              <h2>검색 결과 <span>({{ searchResult?.totalCount || 0 }})</span></h2>
            </div>
            <p v-if="searchError" class="message error">{{ searchError }}</p>

            <ul v-if="searchResult" class="result-list">
              <li
                v-for="item in searchItems"
                :key="item.foodId"
                :class="['result-item', { selected: selected && selected.foodId === item.foodId }]"
                @click="select(item)"
              >
                <div class="result-info">
                  <div class="result-name-row">
                    <strong class="result-name">{{ item.name }}</strong>
                  </div>
                  <p class="result-meta">{{ item.category || '식품' }} · {{ servingLabel(item) }}</p>
                </div>
                <div class="result-kcal">
                  <b>{{ num(perServing(item.calories, item.servingWeight)) }}</b>
                  <span>kcal</span>
                </div>
                <div class="macro-bars">
                  <span>탄 {{ num(macroValue(item, 'carbohydrate')) }}g<i><b :style="{ width: macroWidth(item, 'carbohydrate') }"></b></i></span>
                  <span>단 {{ num(macroValue(item, 'protein')) }}g<i><b :style="{ width: macroWidth(item, 'protein') }"></b></i></span>
                  <span>지 {{ num(macroValue(item, 'fat')) }}g<i><b :style="{ width: macroWidth(item, 'fat') }"></b></i></span>
                </div>
                <button type="button" class="icon-add" aria-label="선택" @click.stop="select(item)"><AppIcon name="plus" :size="18" :stroke-width="2.5" /></button>
              </li>
              <li v-if="!searchItems.length" class="result-empty">검색 결과가 없습니다.</li>
            </ul>
            <p v-else class="empty-state">검색어를 입력하면 식품 목록이 여기에 표시됩니다.</p>

            <nav v-if="totalPages > 1" class="pagination">
              <button type="button" :disabled="page <= 1" @click="goPage(page - 1)">‹</button>
              <button
                v-for="p in pageNumbers"
                :key="p"
                type="button"
                :class="{ active: p === page }"
                @click="goPage(p)"
              >{{ p }}</button>
              <button type="button" :disabled="page >= totalPages" @click="goPage(page + 1)">›</button>
            </nav>
          </section>
        </section>
      </section>

      <aside class="food-side">
        <section class="detail-panel">
          <div class="detail-head">
            <h2>선택한 식품</h2>
            <button
              v-if="selected"
              type="button"
              :class="['fav-btn', { active: selectedMyFood }]"
              :disabled="savingFood"
              @click="toggleMyFood"
            >
              {{ selectedMyFood ? '★' : '☆' }} 즐겨찾기
            </button>
          </div>

          <template v-if="selected">
            <div class="selected-overview">
              <div>
                <strong class="detail-name">{{ selected.name }}</strong>
                <p>{{ selected.category || '식품' }} · 1개 ({{ num(servingGrams) }}g) 당 {{ num(perServing(selected.nutrients?.calories, servingGrams)) }} kcal</p>
              </div>
            </div>

            <div class="quantity-block">
              <label>섭취량</label>
              <div class="amount-editor">
                <div class="unit-toggle" aria-label="섭취 단위">
                  <button type="button" :class="{ active: amountUnit === 'COUNT' }" @click="changeAmountUnit('COUNT')">개</button>
                  <button type="button" :class="{ active: amountUnit === 'GRAM' }" @click="changeAmountUnit('GRAM')">g</button>
                </div>
                <input v-model.number="amount" type="number" inputmode="decimal" min="0.1" step="any" aria-label="섭취량" />
                <span class="amount-conversion">{{ amountConversion }}</span>
              </div>
            </div>
            
            <div class="meal-picker">
              <div class="date-field">
                <span>추가 날짜</span>
                <AppDatePicker v-model="targetDate" max="9999-12-31" aria-label="식단 추가 날짜 선택" />
              </div>
              <div class="meal-grid">
                <button
                  v-for="meal in MEAL_TYPES"
                  :key="meal.value"
                  type="button"
                  :class="['meal-option', { active: mealType === meal.value }]"
                  @click="mealType = meal.value"
                >
                  <span>{{ meal.icon }}</span>{{ meal.label }}
                </button>
              </div>
            </div>

            <div class="nutri-box">
              <span class="side-label">영양 정보 <small>(선택한 수량 기준)</small></span>
              <ul class="nutri-list">
                <li v-for="row in nutritionRows" :key="row.key" :class="{ sodium: row.key === 'sodium' }">
                  <span>{{ row.label }}</span>
                  <b>{{ num(scaled(row.key)) }} {{ row.unit }}</b>
                </li>
              </ul>
            </div>

            <label class="food-memo-field">
              <span>식품 메모</span>
              <input v-model.trim="foodMemo" type="text" placeholder="예: 드레싱 제외, 반 공기만 먹음" />
            </label>

            <p v-if="addError" class="message error">{{ addError }}</p>
            <button type="button" class="add-diet-btn" :disabled="adding" @click="addToDiet">
              ＋ 식단에 추가
            </button>

            <p v-if="favError" class="message error">{{ favError }}</p>
            <p v-if="favSuccess" class="message success">{{ favSuccess }}</p>

            <div class="schedule-summary">
              <span class="side-label">정기 식품 등록</span>
              <p class="schedule-help">수량, 기간, 반복 끼니는 등록 창에서 작성합니다.</p>
            </div>
            <button type="button" class="register-btn" :disabled="savingSchedule" @click="openScheduleForSelected">
              ＋ 정기 식품 등록
            </button>
          </template>

          <p v-else class="empty-state side-empty">왼쪽에서 식품을 선택하세요.</p>
        </section>
      </aside>
    </div>

    <div v-if="scheduleModal.open" class="modal-backdrop" @click.self="closeScheduleModal">
      <section class="modal">
        <header class="modal-head">
          <div>
            <p class="eyebrow">SCHEDULE</p>
            <h2>정기 식품 등록</h2>
            <span>{{ scheduleModal.foodName }}</span>
          </div>
          <button type="button" class="close-btn" @click="closeScheduleModal" aria-label="닫기">×</button>
        </header>

        <div class="schedule-form">
          <div class="field">
            <span>시작일</span>
            <AppDatePicker v-model="scheduleForm.startDate" max="9999-12-31" aria-label="정기 식품 시작일 선택" />
          </div>
          <div class="field">
            <span>종료일</span>
            <AppDatePicker v-model="scheduleForm.endDate" max="9999-12-31" aria-label="정기 식품 종료일 선택" />
          </div>
          <label class="field">
            <span>반복 간격(일)</span>
            <input v-model.number="scheduleForm.intervalDays" type="number" min="1" step="1" />
          </label>
          <label class="field">
            <span>섭취량</span>
            <div class="schedule-amount">
              <div class="unit-toggle compact" aria-label="정기 식품 섭취 단위">
                <button type="button" :class="{ active: scheduleForm.amountUnit === 'COUNT' }" @click="changeScheduleUnit('COUNT')">개</button>
                <button type="button" :class="{ active: scheduleForm.amountUnit === 'GRAM' }" @click="changeScheduleUnit('GRAM')">g</button>
              </div>
              <input v-model.number="scheduleForm.amount" type="number" inputmode="decimal" min="0.1" step="any" aria-label="정기 식품 섭취량" />
            </div>
          </label>
          <label class="field wide">
            <span>메모</span>
            <input v-model.trim="scheduleForm.memo" type="text" placeholder="메모 선택" />
          </label>
          <div class="field wide">
            <span>끼니</span>
            <div class="time-chips">
              <button
                v-for="meal in MEAL_TYPES"
                :key="meal.value"
                type="button"
                :class="['time-chip', { active: scheduleForm.mealTimes.includes(meal.value) }]"
                @click="toggleScheduleMeal(meal.value)"
              >
                {{ meal.label }}
              </button>
            </div>
          </div>
        </div>

        <p v-if="scheduleError" class="message error">{{ scheduleError }}</p>
        <footer class="modal-actions">
          <button type="button" class="btn secondary" @click="closeScheduleModal">취소</button>
          <button type="button" class="btn primary" :disabled="savingSchedule" @click="saveSchedule">저장</button>
        </footer>
      </section>
    </div>

    <AlertModal :open="notice.open" :title="notice.title" :message="notice.message" @close="notice.open = false" />
  </div>
</template>

<script setup>
import { computed, inject, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'

import AppIcon from '../components/common/AppIcon.vue'
import AppDatePicker from '../components/common/AppDatePicker.vue'
import AlertModal from '../components/common/AlertModal.vue'
import { deleteUserFood, getFoodDetail, getUserFoods, registerUserFood, searchFoods } from '../api/foodApi.js'
import { addDietFood, deleteRecentFood, getRecentFoods, recordRecentFood } from '../api/dietApi.js'

const MEAL_TYPES = [
  { value: 'BREAKFAST', label: '아침', icon: '☼' },
  { value: 'LUNCH', label: '점심', icon: '☀' },
  { value: 'DINNER', label: '저녁', icon: '☾' },
  { value: 'SNACK', label: '간식', icon: '♧' },
]
const NUTRITION_ROWS = [
  { key: 'calories', label: '칼로리', unit: 'kcal' },
  { key: 'carbohydrate', label: '탄수화물', unit: 'g' },
  { key: 'protein', label: '단백질', unit: 'g' },
  { key: 'fat', label: '지방', unit: 'g' },
  { key: 'sodium', label: '나트륨', unit: 'mg' },
]

const auth = inject('auth')
const route = useRoute()
const userId = computed(() => auth?.currentUser.value?.userId || null)
const targetDate = ref(validDate(route.query.date) ? route.query.date : today())

const keyword = ref('')
const page = ref(1)
const pageSize = 10
const searchResult = ref(null)
const selected = ref(null)
const amount = ref(1)
const amountUnit = ref('COUNT')
const mealType = ref(validMealType(route.query.meal) ? route.query.meal : 'BREAKFAST')

const adding = ref(false)
const searchError = ref('')
const addError = ref('')

// 등록 성공 알림창
const notice = reactive({ open: false, title: '', message: '' })
function showNotice(title, message = '') {
  notice.title = title
  notice.message = message
  notice.open = true
}

const myFoodsRef = ref([])
const recentFoodsRef = ref([])
const loadingRecent = ref(true)
const loadingMyFoods = ref(true)
const foodMemo = ref('')
const savingFood = ref(false)
const listError = ref('')
const favError = ref('')
const favSuccess = ref('')

const savingSchedule = ref(false)
const scheduleError = ref('')
const scheduleModal = reactive({ open: false, foodName: '' })
const scheduleForm = reactive({
  startDate: today(),
  endDate: today(),
  intervalDays: 1,
  mealTimes: ['BREAKFAST'],
  amount: 1,
  amountUnit: 'COUNT',
  memo: '',
})

const searchItems = computed(() => searchResult.value?.items || [])
const myFoods = computed(() => (myFoodsRef.value || []).filter((food) => food.favorite === true))
const recentFoods = computed(() => recentFoodsRef.value || [])
const selectedMyFood = computed(() => {
  if (!selected.value?.foodId) return null
  return myFoods.value.find((food) => Number(food.foodId) === Number(selected.value.foodId)) || null
})
const servingGrams = computed(() => selected.value?.servingWeight || 100)
const selectedAmountGrams = computed(() => {
  const value = Number(amount.value) || 0
  return amountUnit.value === 'GRAM' ? value : value * servingGrams.value
})
const amountConversion = computed(() => amountUnit.value === 'GRAM'
  ? `1개 = ${num(servingGrams.value)}g`
  : `${num(selectedAmountGrams.value)}g`)
const nutritionRows = computed(() => NUTRITION_ROWS)
const totalPages = computed(() => Math.max(1, Math.ceil((searchResult.value?.totalCount || 0) / pageSize)))
const pageNumbers = computed(() => {
  const start = Math.max(1, page.value - 2)
  const end = Math.min(totalPages.value, start + 4)
  const nums = []
  for (let i = start; i <= end; i += 1) nums.push(i)
  return nums
})

onMounted(() => {
  if (userId.value) {
    loadMyFoods()
    loadRecentFoods()
  } else {
    loadingRecent.value = false
    loadingMyFoods.value = false
  }
})

// 스켈레톤이 너무 짧게 깜빡이지 않도록 최소 노출 시간을 보장한다.
const MIN_LOADING_MS = 100
function holdMinLoading(startedAt) {
  const remaining = MIN_LOADING_MS - (Date.now() - startedAt)
  return remaining > 0 ? new Promise((resolve) => setTimeout(resolve, remaining)) : Promise.resolve()
}

async function handleSearch() {
  if (!keyword.value) {
    searchError.value = '검색어를 입력하세요.'
    return
  }
  page.value = 1
  await runSearch()
}

function clearKeyword() {
  keyword.value = ''
}

async function runSearch() {
  searchError.value = ''
  try {
    const { data } = await searchFoods(keyword.value, page.value, pageSize)
    searchResult.value = data
  } catch (error) {
    searchError.value = extractError(error)
  }
}

function goPage(p) {
  if (p < 1 || p > totalPages.value || p === page.value) return
  page.value = p
  runSearch()
}

async function select(item) {
  addError.value = ''
  favError.value = ''
  favSuccess.value = ''
  foodMemo.value = ''
  amount.value = 1
  amountUnit.value = 'COUNT'
  selected.value = {
    foodId: item.foodId, name: item.name, servingUnit: item.servingUnit,
    servingWeight: item.servingWeight, category: item.category, source: item.source, nutrients: null,
  }
  try {
    const { data } = await getFoodDetail(item.foodId)
    selected.value = {
      foodId: data.foodId,
      name: data.name,
      category: data.category,
      servingUnit: data.servingUnit,
      servingWeight: data.servingWeight,
      source: data.source,
      nutrients: data.nutrients || {},
    }
  } catch (error) {
    addError.value = extractError(error)
  }
}

// 최근 기록은 마지막으로 등록한 입력값과 단위를 다시 채운다.
async function selectByFood(food) {
  await select({ foodId: food.foodId, name: food.name })
  applySavedAmount(food)
}

// 정기 식품에 저장된 입력값이 있으면 동일하게 복원한다.
async function selectFavorite(food) {
  await select(food)
  applySavedAmount(food)
}

// 영양값은 100g 기준 저장되므로 선택 단위를 g으로 환산해 계산한다.
function scaled(key) {
  const base = selected.value?.nutrients?.[key]
  if (base == null) return null
  return base * (selectedAmountGrams.value / 100)
}

// 검색 결과(100g 기준값)를 1인분으로 환산
function perServing(value, weight) {
  if (value == null) return null
  return value * ((weight || 100) / 100)
}

function macroValue(item, key) {
  return perServing(item?.[key], item?.servingWeight)
}

function macroWidth(item, key) {
  const value = Number(macroValue(item, key)) || 0
  const caps = { carbohydrate: 80, protein: 40, fat: 30 }
  return Math.min(100, Math.max(8, (value / (caps[key] || 50)) * 100)) + '%'
}

function servingLabel(item) {
  return item.servingWeight ? num(item.servingWeight) + 'g' : (item.servingUnit || '-')
}

function amountLabel(value, unit) {
  if (value == null) return '-'
  return `${num(value)}${unit === 'GRAM' ? 'g' : '개'}`
}

function recentCalories(food) {
  if (food?.calories == null || food?.amount == null) return null
  const grams = food.amountUnit === 'GRAM'
    ? Number(food.amount)
    : Number(food.amount) * (Number(food.servingWeight) || 100)
  return Number(food.calories) * (grams / 100)
}

function applySavedAmount(food) {
  if (Number(food?.amount) > 0) amount.value = Number(food.amount)
  if (food?.amountUnit === 'COUNT' || food?.amountUnit === 'GRAM') amountUnit.value = food.amountUnit
}

function changeAmountUnit(nextUnit) {
  if (nextUnit === amountUnit.value) return
  const grams = selectedAmountGrams.value
  amountUnit.value = nextUnit
  amount.value = nextUnit === 'GRAM' ? num(grams) : num(grams / servingGrams.value)
}

function changeScheduleUnit(nextUnit) {
  if (nextUnit === scheduleForm.amountUnit) return
  const current = Number(scheduleForm.amount) || 0
  const grams = scheduleForm.amountUnit === 'GRAM' ? current : current * servingGrams.value
  scheduleForm.amountUnit = nextUnit
  scheduleForm.amount = nextUnit === 'GRAM' ? num(grams) : num(grams / servingGrams.value)
}

async function addToDiet() {
  if (!userId.value || !selected.value) return
  adding.value = true
  addError.value = ''
  try {
    if (!(Number(amount.value) > 0)) throw new Error('섭취량은 0보다 크게 입력하세요.')
    await addDietFood(userId.value, {
      date: targetDate.value,
      foodId: selected.value.foodId,
      time: mealType.value,
      amount: Number(amount.value),
      amountUnit: amountUnit.value,
      memo: foodMemo.value,
    })
    showNotice('식단에 추가했습니다', `${targetDate.value} ${mealLabel(mealType.value)}에 ${amountLabel(amount.value, amountUnit.value)} 추가했습니다.`)
    foodMemo.value = ''
    await loadRecentFoods()
  } catch (error) {
    addError.value = extractError(error)
  } finally {
    adding.value = false
  }
}

function openScheduleForSelected() {
  if (!selected.value) return
  scheduleError.value = ''
  scheduleModal.foodName = selected.value.name
  scheduleForm.startDate = targetDate.value || today()
  scheduleForm.endDate = targetDate.value || today()
  scheduleForm.intervalDays = 1
  scheduleForm.mealTimes = [mealType.value]
  scheduleForm.amount = Number(amount.value) || 1
  scheduleForm.amountUnit = amountUnit.value
  scheduleForm.memo = foodMemo.value
  scheduleModal.open = true
}

function closeScheduleModal() {
  scheduleModal.open = false
  scheduleError.value = ''
}

function toggleScheduleMeal(value) {
  // 끼니는 하나만 선택 가능 — 다른 끼니를 고르면 기존 선택은 해제된다.
  scheduleForm.mealTimes = [value]
}

async function saveSchedule() {
  if (!userId.value || !selected.value) return
  if (!scheduleForm.startDate || !scheduleForm.intervalDays || !scheduleForm.mealTimes.length || !(Number(scheduleForm.amount) > 0)) {
    scheduleError.value = '시작일, 반복 간격, 끼니와 섭취량을 입력하세요.'
    return
  }

  savingSchedule.value = true
  scheduleError.value = ''
  try {
    await registerUserFood(userId.value, {
      foodId: selected.value.foodId,
      amount: Number(scheduleForm.amount),
      amountUnit: scheduleForm.amountUnit,
      memo: scheduleForm.memo,
      startDate: scheduleForm.startDate,
      endDate: scheduleForm.endDate || null,
      intervalDays: Number(scheduleForm.intervalDays),
      mealTimes: [...scheduleForm.mealTimes],
    })
    // 정기 식품 등록도 최근기록에 남긴다(수량/단위 그대로).
    await recordRecentFood(userId.value, {
      foodId: selected.value.foodId,
      amount: Number(scheduleForm.amount),
      amountUnit: scheduleForm.amountUnit,
    })
    await loadMyFoods()
    await loadRecentFoods()
    closeScheduleModal()
    showNotice('정기 식품으로 등록했습니다', `${scheduleForm.startDate}부터 ${scheduleForm.intervalDays}일마다 ${amountLabel(scheduleForm.amount, scheduleForm.amountUnit)}으로 등록했습니다.`)
  } catch (error) {
    scheduleError.value = extractError(error)
  } finally {
    savingSchedule.value = false
  }
}

async function toggleMyFood() {
  if (!userId.value || !selected.value) return
  savingFood.value = true
  favError.value = ''
  favSuccess.value = ''
  try {
    if (selectedMyFood.value?.userFoodId) {
      await deleteUserFood(userId.value, selectedMyFood.value.userFoodId)
      favSuccess.value = '즐겨찾기를 해제했습니다.'
    } else {
      await registerUserFood(userId.value, {
        foodId: selected.value.foodId,
        memo: '',
        favorite: true,
      })
      favSuccess.value = '즐겨찾기에 등록했습니다.'
    }
    await loadMyFoods()
  } catch (error) {
    favError.value = extractError(error)
  } finally {
    savingFood.value = false
  }
}

async function loadMyFoods() {
  if (!userId.value) return
  listError.value = ''
  const started = Date.now()
  try {
    const { data } = await getUserFoods(userId.value)
    myFoodsRef.value = data?.items || []
  } catch (error) {
    listError.value = extractError(error)
  } finally {
    if (loadingMyFoods.value) {
      await holdMinLoading(started)
      loadingMyFoods.value = false
    }
  }
}

async function loadRecentFoods() {
  if (!userId.value) return
  const started = Date.now()
  try {
    const { data } = await getRecentFoods(userId.value, 8)
    recentFoodsRef.value = data || []
  } catch {
    recentFoodsRef.value = []
  } finally {
    if (loadingRecent.value) {
      await holdMinLoading(started)
      loadingRecent.value = false
    }
  }
}

// 최근 기록에서 X — 서버(recent_foods)에서 행 id 기준 영구 삭제. 낙관적으로 화면에서 먼저 제거.
async function removeRecentFood(id) {
  if (!userId.value) return
  recentFoodsRef.value = recentFoodsRef.value.filter((food) => food.id !== id)
  try {
    await deleteRecentFood(userId.value, id)
  } catch {
    await loadRecentFoods()
  }
}

async function removeMyFood(userFoodId) {
  if (!userId.value) return
  listError.value = ''
  try {
    await deleteUserFood(userId.value, userFoodId)
    await loadMyFoods()
  } catch (error) {
    listError.value = extractError(error)
  }
}

function mealLabel(value) {
  return MEAL_TYPES.find((m) => m.value === value)?.label || value
}

function num(value) {
  if (value == null) return '-'
  return Math.round((Number(value) || 0) * 10) / 10
}

function today() {
  const d = new Date()
  const offset = d.getTimezoneOffset() * 60000
  return new Date(d - offset).toISOString().slice(0, 10)
}

function validDate(value) {
  return typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value)
}

function validMealType(value) {
  return MEAL_TYPES.some((meal) => meal.value === value)
}

function extractError(error) {
  return error.response?.data?.message || error.response?.data?.error || error.message || 'API 호출에 실패했습니다.'
}
</script>

<style scoped>
.food-page {
  max-width: 1180px;
  margin: 1.4rem auto;
  padding: 0 1.2rem;
  color: var(--color-text);
  font-size: 0.86rem;
}






/* 검색 폼 */
.search-form {
  display: flex;
  gap: 0.4rem;
}

.search-form input {
  flex: 1;
  min-width: 0;
  padding: 0.6rem 0.8rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: 0.88rem;
}

.btn {
  border: none;
  border-radius: var(--radius-md);
  font-weight: var(--font-weight-bold);
  cursor: pointer;
}

.btn.primary {
  padding: 0.6rem 1.1rem;
  background: var(--color-primary);
  color: var(--color-white);
}

.btn.block {
  width: 100%;
  padding: 0.7rem;
}

.btn.big {
  padding: 0.85rem;
  font-size: 0.96rem;
  margin-top: 0.2rem;
}

.btn.outline {
  background: var(--color-white);
  border: 1px solid var(--color-primary);
  color: var(--color-primary);
}

.btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* 칩 */









/* 검색 결과 리스트 */
.result-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.result-item {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  padding: 0.7rem 0.85rem;
  border: 1px solid var(--color-surface-cool-soft);
  border-radius: var(--radius-lg);
  cursor: pointer;
  transition: border-color 0.15s ease, background 0.15s ease;
}

.result-item:hover {
  background: #f6faf8;
}

.result-item.selected {
  border-color: var(--color-primary);
  background: var(--color-surface-green);
}

.result-info {
  flex: 1;
  min-width: 0;
}

.result-name-row {
  display: flex;
  align-items: center;
  gap: 0.45rem;
  margin-bottom: 0.25rem;
}

.result-name {
  font-weight: var(--font-weight-bold);
  overflow-wrap: anywhere;
}




.result-kcal {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  line-height: 1.1;
}

.result-kcal b {
  color: var(--color-primary);
  font-size: 1.15rem;
  font-variant-numeric: tabular-nums;
}

.result-kcal span {
  color: var(--color-text-soft);
  font-size: 0.7rem;
}

.icon-add {
  flex-shrink: 0;
  width: 2rem;
  height: 2rem;
  border: none;
  border-radius: var(--radius-9);
  background: var(--color-primary);
  color: var(--color-white);
  font-size: 1.05rem;
  line-height: 1;
  cursor: pointer;
}

.result-empty {
  list-style: none;
  padding: 1.4rem 0.5rem;
  color: var(--color-placeholder);
  text-align: center;
}

.pagination {
  display: flex;
  justify-content: center;
  gap: 0.25rem;
  margin-top: 0.9rem;
}

.pagination button {
  min-width: 1.8rem;
  height: 1.8rem;
  padding: 0 0.4rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: var(--color-white);
  color: var(--color-text-green-muted);
  font-size: 0.8rem;
  cursor: pointer;
}

.pagination button.active {
  border-color: var(--color-primary);
  background: var(--color-primary);
  color: var(--color-white);
}

.pagination button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

/* 우측 패널 */

.detail-name {
  display: block;
  font-size: 1.1rem;
  overflow-wrap: anywhere;
}



.field {
  display: flex;
  flex-direction: column;
  gap: 0.3rem;
  margin-bottom: 0.8rem;
}

.field > span {
  color: var(--color-text-green-muted);
  font-size: 0.78rem;
  font-weight: var(--font-weight-semibold);
}

.field input,
.select {
  padding: 0.6rem 0.7rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-size: 0.86rem;
  background: var(--color-white);
  color: var(--color-text);
}

.select {
  cursor: pointer;
}

.nutri-box {
  margin: 0.3rem 0 1rem;
  padding: 0.9rem 1rem;
  background: #f6f8f7;
  border-radius: var(--radius-lg);
}


.nutri-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.nutri-list li {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  padding: 0.32rem 0;
  border-bottom: 1px solid #eaefec;
  color: var(--color-text-green-muted);
  font-size: 0.84rem;
}

.nutri-list li:last-child {
  border-bottom: none;
}

.nutri-list li b {
  color: var(--color-text);
  font-variant-numeric: tabular-nums;
}

.nutri-list li.kcal-row {
  margin-bottom: 0.15rem;
  padding-bottom: 0.45rem;
}

.nutri-list li.kcal-row span {
  font-weight: var(--font-weight-bold);
  color: var(--color-text);
}

.nutri-list li.kcal-row b {
  color: var(--color-primary);
  font-size: 1.05rem;
}



.side-empty {
  padding: 2.5rem 0.5rem;
  color: var(--color-placeholder);
  text-align: center;
}

.message {
  margin: 0.5rem 0;
  font-size: 0.82rem;
  color: var(--color-text-soft);
}

.message.error {
  color: var(--color-danger);
}

.message.success {
  color: var(--color-primary);
}

@media (max-width: 900px) {

}

/* Food quick-log redesign */
.food-page {
  max-width: 1380px;
  margin: 0 auto;
  padding: 1.7rem 1.8rem 1.9rem;
  color: var(--color-text-strong);
  font-size: 0.92rem;
}

.food-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 420px;
  gap: 1.7rem;
  align-items: stretch;
  height: calc(100vh - 66px - 3rem);
  overflow: hidden;
}

.food-main {
  min-width: 0;
  min-height: 0;
  overflow-y: auto;
  padding-right: 0.5rem;
}

.search-header {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 0.85rem 0.75rem;
  align-items: end;
}

.search-header h1 {
  grid-column: 1 / -1;
  margin: 0;
  color: #121b24;
  font-size: 1.35rem;
  line-height: 1.2;
}

.search-form {
  position: relative;
  display: flex;
  align-items: center;
  min-height: 58px;
  border: 1.5px solid var(--color-accent);
  border-radius: var(--radius-sm);
  background: var(--color-white);
  box-shadow: 0 10px 22px rgb(0 130 124 / 8%);
}

.search-icon {
  width: 3.1rem;
  color: var(--color-placeholder-cool);
  font-size: 1.55rem;
  text-align: center;
}

.search-form input {
  flex: 1;
  min-width: 0;
  min-height: 54px;
  padding: 0;
  border: 0;
  border-radius: 0;
  box-shadow: none;
  color: #263039;
  font-size: 1rem;
}

.search-form input:focus {
  border: 0;
  box-shadow: none;
}

.clear-search,
.search-submit {
  border: 0;
  background: transparent;
  cursor: pointer;
}

.clear-search {
  width: 2.4rem;
  color: var(--color-placeholder-cool);
  font-size: 1.35rem;
}

.search-submit {
  height: 40px;
  margin-right: 0.5rem;
  padding: 0 1rem;
  border-radius: var(--radius-7);
  background: var(--color-accent);
  color: var(--color-white);
  font-weight: var(--font-weight-extrabold);
}





.shortcut-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 1.45rem;
  margin-top: 2.05rem;
  margin-bottom: 1.9rem;
}

.shortcut-section {
  min-width: 0;
}

.favorite-section {
  padding-left: 1.55rem;
  border-left: 1px solid var(--color-border-card-soft);
}

.section-head,
.results-title,
.detail-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
}

.fav-btn {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  gap: 0.25rem;
  padding: 0.34rem 0.75rem;
  border: 1px solid #e3c766;
  border-radius: var(--radius-pill);
  background: #fffdf4;
  color: #b07d12;
  font-size: 0.78rem;
  font-weight: var(--font-weight-extrabold);
  cursor: pointer;
}

.fav-btn:hover {
  background: #fff6da;
}

.fav-btn.active {
  border-color: #d5a91d;
  background: #fff3c7;
  color: #9b6b00;
}

.fav-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.section-head {
  margin-bottom: 0.9rem;
}

.section-head h2,
.results-title h2,
.detail-head h2 {
  display: flex;
  align-items: center;
  gap: 0.45rem;
  margin: 0;
  color: #131c25;
  font-size: 1.05rem;
  line-height: 1.2;
}

.head-icon {
  display: inline-flex;
  align-items: center;
  margin-right: 5px;
  color: var(--color-accent);
  vertical-align: -3px;
}


.recent-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0.55rem;
  max-height: 210px;
  overflow-y: auto;
  padding-right: 0.2rem;
}

/* 로딩 스켈레톤 + 페이드인 */
.fade-in {
  animation: foodFadeIn 0.4s ease both;
}

@keyframes foodFadeIn {
  from { opacity: 0; transform: translateY(8px); }
  to   { opacity: 1; transform: translateY(0); }
}

.skeleton-card {
  pointer-events: none;
}

.skeleton-card .sk-line,
.skeleton-pill {
  display: block;
  border-radius: var(--radius-xs);
  background: linear-gradient(90deg, var(--color-surface-neutral) 25%, var(--color-surface-subtle) 37%, var(--color-surface-neutral) 63%);
  background-size: 400% 100%;
  animation: skShimmer 1.4s ease infinite;
}

.skeleton-card .sk-line { height: 11px; }
.sk-strong { width: 70%; height: 13px; }
.sk-sub    { width: 50%; }
.sk-em     { width: 38%; }

.skeleton-pill {
  height: 30px;
  border-radius: var(--radius-pill);
}

@keyframes skShimmer {
  0%   { background-position: 100% 0; }
  100% { background-position: -100% 0; }
}

@media (prefers-reduced-motion: reduce) {
  .fade-in { animation: none; }
  .skeleton-card .sk-line,
  .skeleton-pill { animation: none; }
}

.recent-card {
  position: relative;
  display: grid;
  gap: 0.22rem;
  min-width: 0;
  min-height: 80px;
  padding: 0.75rem 1.7rem 0.75rem 0.8rem;
  border: 1px solid var(--color-border-muted);
  border-radius: var(--radius-sm);
  background: var(--color-white);
  color: #15212a;
  text-align: left;
  cursor: pointer;
  box-shadow: 0 10px 22px rgb(23 33 43 / 5%);
}

.recent-del {
  position: absolute;
  top: 0.35rem;
  right: 0.35rem;
  width: 1.45rem;
  height: 1.45rem;
  padding: 0;
  border: 0;
  border-radius: var(--radius-round);
  background: rgb(255 255 255 / 92%);
  color: var(--color-text-soft);
  font-size: 0.95rem;
  line-height: 1;
  cursor: pointer;
  box-shadow: var(--shadow-control);
  z-index: 2;
}

.recent-del:hover {
  background: var(--color-surface-danger);
  color: var(--color-danger);
}

.recent-card strong,
.favorite-main,
.result-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.recent-card strong {
  font-size: 0.84rem;
}

.recent-card span:not(.food-thumb) {
  color: #68787f;
  font-size: 0.76rem;
}

.recent-card em {
  color: var(--color-text-strong);
  font-size: 0.78rem;
  font-style: normal;
  font-weight: var(--font-weight-extrabold);
}


.food-thumb.small {
  width: 100%;
  height: 60px;
  margin-bottom: 0.2rem;
  font-size: 1.25rem;
}


.favorite-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  align-content: start;
  gap: 0.6rem;
  max-height: 210px;
  overflow-y: auto;
  padding-right: 0.2rem;
}

.recent-row,
.favorite-grid,
.food-main,
.food-side {
  scrollbar-width: none;
  -ms-overflow-style: none;
}

.recent-row::-webkit-scrollbar,
.favorite-grid::-webkit-scrollbar,
.food-main::-webkit-scrollbar,
.food-side::-webkit-scrollbar {
  display: none;
}

.favorite-pill {
  display: flex;
  align-items: center;
  width: 100%;
  border: 1px solid #dfe8ea;
  border-radius: var(--radius-pill);
  background: var(--color-white);
  box-shadow: var(--shadow-soft);
}

.favorite-main {
  flex: 1;
  min-width: 0;
  padding: 0.45rem 0.4rem 0.45rem 0.8rem;
  border: 0;
  background: transparent;
  color: #253139;
  font-weight: var(--font-weight-extrabold);
  text-align: left;
  cursor: pointer;
}


.favorite-del {
  flex-shrink: 0;
  width: 1.45rem;
  height: 1.45rem;
  margin: 0 0.35rem 0 0.1rem;
  padding: 0;
  border: 0;
  border-radius: var(--radius-round);
  background: rgb(255 255 255 / 92%);
  color: var(--color-text-soft);
  font-size: 0.95rem;
  line-height: 1;
  cursor: pointer;
  box-shadow: var(--shadow-control);
}

.favorite-del:hover {
  background: var(--color-surface-danger);
  color: var(--color-danger);
}

.results-panel {
  min-width: 0;
}

.results-title {
  margin-bottom: 0.75rem;
}

.results-title h2 span {
  color: var(--color-text-cool);
  font-size: 0.9rem;
  font-weight: var(--font-weight-bold);
}

.result-list {
  display: grid;
  gap: 0.8rem;
  margin: 0;
  padding: 0;
  list-style: none;
}

.result-item {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 78px minmax(168px, 208px) 44px;
  gap: 1rem;
  align-items: center;
  min-height: 78px;
  padding: 0.78rem 0.9rem;
  border: 1px solid var(--color-border-pale);
  border-radius: var(--radius-sm);
  background: var(--color-white);
  cursor: pointer;
  box-shadow: var(--shadow-card-strong);
  transition: border-color 0.15s ease, box-shadow 0.15s ease, background 0.15s ease;
}

.result-item:hover,
.result-item.selected {
  border-color: var(--color-accent);
  background: #f7fcfb;
  box-shadow: 0 14px 26px rgb(0 143 138 / 10%);
}

.result-name-row {
  display: flex;
  align-items: center;
  gap: 0.45rem;
  min-width: 0;
}

.result-name {
  display: block;
  min-width: 0;
  font-size: 1rem;
}


.result-meta {
  margin: 0.3rem 0 0;
  color: var(--color-text-cool);
  font-size: 0.82rem;
}

.result-kcal {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  color: var(--color-text-strong);
}

.result-kcal b {
  font-size: 1.45rem;
  line-height: 1;
  font-variant-numeric: tabular-nums;
}

.result-kcal span {
  margin-top: 0.15rem;
  color: #68787f;
  font-size: 0.78rem;
}

.macro-bars {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0.45rem;
  color: #46555c;
  font-size: 0.76rem;
}

.macro-bars span {
  min-width: 0;
}

.macro-bars i {
  display: block;
  height: 4px;
  margin-top: 0.35rem;
  overflow: hidden;
  border-radius: var(--radius-pill);
  background: #dfe6e8;
}

.macro-bars b {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: #00a1ad;
}

.macro-bars span:nth-child(2) b {
  background: #6dbec9;
}

.macro-bars span:nth-child(3) b {
  background: #f1b029;
}

.icon-add {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border: 1.5px solid var(--color-accent);
  border-radius: var(--radius-round);
  background: var(--color-white);
  color: var(--color-accent);
  font-size: 1.25rem;
  line-height: 1;
  cursor: pointer;
}

.result-item.selected .icon-add,
.icon-add:hover {
  background: var(--color-accent);
  color: var(--color-white);
}

.result-empty,
.empty-state {
  padding: 1.4rem;
  border: 1px solid var(--color-border-cool);
  border-radius: var(--radius-sm);
  color: #7a888e;
  background: var(--color-surface-soft);
  text-align: center;
}

.empty-state.compact {
  min-height: 82px;
  margin: 0;
  padding: 1rem;
}

.pagination {
  display: flex;
  justify-content: center;
  gap: 0.3rem;
  margin-top: 1.1rem;
}

.pagination button {
  min-width: 2rem;
  height: 2rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: var(--color-white);
  color: var(--color-text-slate);
  cursor: pointer;
}

.pagination button.active {
  border-color: var(--color-accent);
  background: var(--color-accent);
  color: var(--color-white);
}

.food-side {
  min-height: 0;
  overflow-y: auto;
  padding-right: 0.3rem;
}

.detail-panel {
  padding: 1.2rem;
  border: 1px solid var(--color-border-option);
  border-radius: var(--radius-sm);
  background: var(--color-white);
  box-shadow: 0 16px 34px rgb(23 33 43 / 6%);
}

.detail-head {
  margin-bottom: 1.2rem;
}

.selected-overview {
  margin-bottom: 1.4rem;
}

.detail-name {
  display: block;
  color: #101820;
  font-size: 1.45rem;
  line-height: 1.25;
  overflow-wrap: anywhere;
}

.selected-overview p {
  margin: 0.65rem 0 0;
  color: var(--color-text-cool);
  line-height: 1.6;
}

.quantity-block {
  margin-bottom: 1.55rem;
}

.quantity-block label,
.side-label,
.memo-field span {
  display: block;
  margin-bottom: 0.7rem;
  color: var(--color-ink);
  font-size: 0.95rem;
  font-weight: var(--font-weight-extrabold);
}

.quantity-block label span {
  color: #7d8b90;
  font-size: 0.78rem;
}

.amount-editor {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  gap: 0.65rem;
  align-items: center;
}

.amount-editor input {
  min-width: 0;
  min-height: 48px;
  padding: 0 0.8rem;
  border: 1.5px solid var(--color-accent);
  border-radius: var(--radius-sm);
  background: var(--color-white);
  color: var(--color-ink-soft);
  font-size: 1rem;
  font-weight: var(--font-weight-bold);
}

.amount-editor input:focus {
  outline: none;
  box-shadow: 0 0 0 3px rgba(0, 143, 138, 0.12);
}

.unit-toggle {
  display: inline-grid;
  grid-template-columns: repeat(2, 46px);
  overflow: hidden;
  border: 1px solid #cfdcda;
  border-radius: var(--radius-sm);
}

.unit-toggle button {
  min-height: 48px;
  border: 0;
  background: var(--color-white);
  color: #657278;
  font-weight: var(--font-weight-extrabold);
  cursor: pointer;
}

.unit-toggle button + button {
  border-left: 1px solid #dce7e5;
}

.unit-toggle button.active {
  background: var(--color-accent);
  color: var(--color-white);
}

.amount-conversion {
  grid-column: 2;
  color: #728087;
  font-size: 0.78rem;
}

.schedule-amount {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  gap: 0.45rem;
}

.unit-toggle.compact {
  grid-template-columns: repeat(2, 38px);
}

.unit-toggle.compact button {
  min-height: 44px;
}

.meal-picker {
  margin-bottom: 1.55rem;
}


.date-field {
  display: block;
  margin-bottom: 0.9rem;
}

.date-field span {
  display: block;
  margin-bottom: 0.5rem;
  color: var(--color-ink);
  font-size: 0.95rem;
  font-weight: var(--font-weight-extrabold);
}

.date-field input {
  width: 100%;
  min-height: 44px;
  padding: 0 0.7rem;
  border: 1px solid var(--color-border-cool-soft);
  border-radius: var(--radius-sm);
  background: var(--color-white);
  color: var(--color-ink-soft);
  font-size: 0.92rem;
  font-weight: var(--font-weight-bold);
  cursor: pointer;
}

.date-field input:focus {
  border-color: var(--color-accent);
  outline: none;
}

.meal-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 0.55rem;
}

.meal-option {
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 0.35rem;
  min-height: 82px;
  border: 1px solid #dfe7e9;
  border-radius: var(--radius-sm);
  background: var(--color-white);
  color: var(--color-text-slate);
  font-weight: var(--font-weight-extrabold);
  cursor: pointer;
}

.meal-option span {
  color: var(--color-text-slate);
  font-size: 1.4rem;
}

.meal-option.active {
  border-color: var(--color-accent);
  background: var(--color-accent);
  color: var(--color-white);
  box-shadow: 0 10px 18px rgb(0 143 138 / 18%);
}

.meal-option.active span {
  color: var(--color-white);
}

.nutri-box {
  margin: 0 0 1.55rem;
  padding: 0;
  background: transparent;
  border-radius: 0;
}

.side-label small {
  color: #8e9ba0;
  font-size: 0.75rem;
  font-weight: var(--font-weight-bold);
}

.nutri-list {
  margin: 0;
  padding: 0.7rem 1rem;
  border: 1px solid #e1e9eb;
  border-radius: var(--radius-sm);
  background: var(--color-white);
  list-style: none;
}

.nutri-list li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 40px;
  padding: 0.35rem 0;
  border-bottom: 1px solid var(--color-surface-cool);
  color: #4a5961;
}

.nutri-list li:last-child {
  border-bottom: 0;
}

.nutri-list b {
  color: var(--color-text-strong);
  font-variant-numeric: tabular-nums;
}

.nutri-list .sodium span,
.nutri-list .sodium b {
  color: #e84d72;
}

.add-diet-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  min-height: 58px;
  border: 0;
  border-radius: var(--radius-sm);
  background: linear-gradient(135deg, var(--color-accent) 0%, #00736f 100%);
  color: var(--color-white);
  font-size: 1.05rem;
  font-weight: var(--font-weight-black);
  cursor: pointer;
  box-shadow: 0 12px 22px rgb(0 143 138 / 18%);
}

.add-diet-btn:disabled,
.favorite-save:disabled,
.search-submit:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}



.food-memo-field {
  display: block;
  margin-bottom: 1rem;
}

.food-memo-field span {
  display: block;
  margin-bottom: 0.5rem;
  color: var(--color-ink);
  font-size: 0.95rem;
  font-weight: var(--font-weight-extrabold);
}

.food-memo-field input {
  width: 100%;
  min-height: 44px;
  border-color: var(--color-border-cool-soft);
}


.side-empty {
  margin: 0;
}

.message {
  margin: 0.65rem 0;
  font-size: 0.84rem;
}

.message.error {
  color: #c43d4d;
}

.message.success {
  color: var(--color-accent);
}

@media (max-width: 1180px) {
  .food-layout,
  .shortcut-grid {
    grid-template-columns: 1fr;
  }

  .food-layout {
    height: auto;
    overflow: visible;
  }

  .food-main,
  .food-side {
    overflow: visible;
  }

  .favorite-section {
    padding-left: 0;
    border-left: 0;
  }

  .food-side {
    position: static;
  }
}

@media (max-width: 860px) {
  .food-page {
    padding: 1rem;
  }

  .search-header {
    grid-template-columns: 1fr;
  }

  .quick-actions,
  .recent-row,
  .meal-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }



  .result-item {
    grid-template-columns: 76px minmax(0, 1fr) 42px;
  }

  .result-item .food-thumb {
    width: 68px;
    height: 58px;
  }

  .result-kcal,
  .macro-bars {
    grid-column: 2 / 3;
  }

  .icon-add {
    grid-column: 3;
    grid-row: 1;
  }

  .selected-overview {
    grid-template-columns: 1fr;
  }

}

/* Density pass: make quick sections feel like one surface */
.food-page {
  padding-top: 1.25rem;
}

.food-layout {
  gap: 1.15rem;
}

.shortcut-grid {
  gap: 0;
  margin-top: 1.15rem;
  margin-bottom: 1.25rem;
  overflow: hidden;
  border: 1px solid var(--color-border-card-soft);
  border-radius: var(--radius-sm);
  background: var(--color-white);
  box-shadow: var(--shadow-card);
}

.shortcut-section {
  padding: 0.85rem;
  background: var(--color-white);
}

.favorite-section {
  padding-left: 0.85rem;
  border-left: 1px solid var(--color-border-light);
}

.section-head {
  margin-bottom: 0.6rem;
}

.recent-row,
.favorite-grid {
  max-height: 154px;
}

.recent-card {
  min-height: 66px;
  padding: 0.6rem 1.55rem 0.6rem 0.7rem;
  box-shadow: none;
}

.favorite-pill {
  box-shadow: none;
}

.empty-state.compact {
  min-height: 48px;
  padding: 0.75rem;
  border-style: solid;
  background: var(--color-surface-soft);
}

.results-title {
  margin-bottom: 0.55rem;
}

.result-list {
  gap: 0.55rem;
}

.detail-panel {
  box-shadow: var(--shadow-card-strong);
}

@media (max-width: 1180px) {
  .shortcut-grid {
    gap: 0;
  }

  .favorite-section {
    border-left: 0;
    border-top: 1px solid var(--color-border-light);
  }
}

.record-frame {
  overflow: hidden;
  margin-top: 1.15rem;
  border: 1px solid var(--color-border-muted);
  border-radius: var(--radius-sm);
  background: var(--color-white);
  box-shadow: var(--shadow-card);
}

.record-frame .shortcut-grid {
  margin: 0;
  border: 0;
  border-radius: 0;
  box-shadow: none;
}

.record-frame .results-panel {
  padding: 0.9rem;
  border-top: 1px solid var(--color-surface-cool);
}

/* Typography density pass: match health-record readability without loose gutters */
.food-page {
  font-size: 0.95rem;
}

.food-layout {
  grid-template-columns: minmax(0, 1fr) 390px;
  gap: 0.9rem;
}

.search-header {
  gap: 0.65rem;
}

.search-header h1 {
  font-size: 1.38rem;
}

.search-form input {
  font-size: 0.95rem;
}

.record-frame {
  margin-top: 0.95rem;
}

.shortcut-section {
  padding: 0.72rem;
}

.favorite-section {
  padding-left: 0.72rem;
}

.section-head {
  margin-bottom: 0.52rem;
}

.section-head h2,
.results-title h2,
.detail-head h2 {
  font-size: 1rem;
}

.recent-card {
  min-height: 64px;
  padding: 0.55rem 1.45rem 0.55rem 0.64rem;
}

.recent-card strong {
  font-size: 0.9rem;
}

.recent-card span:not(.food-thumb) {
  font-size: 0.8rem;
}

.recent-card em {
  font-size: 0.82rem;
}

.favorite-main {
  padding: 0.42rem 0.35rem 0.42rem 0.72rem;
  font-size: 0.84rem;
}

.record-frame .results-panel {
  padding: 0.75rem;
}

.result-list {
  gap: 0.48rem;
}

.result-item {
  grid-template-columns: minmax(0, 1fr) 70px minmax(150px, 190px) 40px;
  gap: 0.68rem;
  min-height: 68px;
  padding: 0.58rem 0.65rem;
}

.result-name {
  font-size: 1.02rem;
}

.result-meta {
  margin-top: 0.22rem;
  font-size: 0.86rem;
}

.result-kcal b {
  font-size: 1.05rem;
}

.result-kcal span,
.macro-bars span {
  font-size: 0.78rem;
}

.icon-add {
  width: 2rem;
  height: 2rem;
}

.detail-panel {
  padding: 1rem;
}

.fav-btn {
  padding: 0.34rem 0.68rem;
  font-size: 0.82rem;
}

.selected-overview,
.serving-control,
.meal-picker,
.memo-box {
  margin-bottom: 1rem;
}

.detail-name {
  font-size: 1.08rem;
}

.selected-overview p,
.side-label,
.target-date,
.food-memo-field input {
  font-size: 0.86rem;
}

.nutri-list li {
  min-height: 34px;
  padding: 0.45rem 0.55rem;
  font-size: 0.86rem;
}

.add-diet-btn {
  min-height: 50px;
  font-size: 0.96rem;
}

@media (max-width: 1180px) {
  .food-layout {
    grid-template-columns: 1fr;
  }

  .favorite-section {
    padding-left: 0.72rem;
  }
}

/* 정기 식품 등록 */
.schedule-summary {
  margin: 1rem 0;
  padding-top: 1rem;
  border-top: 1px solid var(--color-surface-cool);
}

.schedule-help {
  margin: -0.2rem 0 0;
  color: #6d7a80;
  font-size: 0.84rem;
  line-height: 1.55;
}

.register-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  min-height: 50px;
  border: 1.5px solid var(--color-accent);
  border-radius: var(--radius-sm);
  background: var(--color-white);
  color: var(--color-accent);
  font-size: 0.96rem;
  font-weight: var(--font-weight-black);
  cursor: pointer;
}

.register-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.modal-backdrop {
  position: fixed;
  inset: 0;
  z-index: 30;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1rem;
  background: rgb(16 24 32 / 46%);
}

.modal {
  width: min(560px, 100%);
  max-height: 86vh;
  overflow: auto;
  padding: 1.1rem;
  background: var(--color-white);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-popover);
}

.modal-head {
  display: flex;
  justify-content: space-between;
  gap: 1rem;
  padding-bottom: 0.8rem;
  border-bottom: 1px solid var(--color-surface-cool);
}

.modal-head .eyebrow {
  margin: 0 0 0.18rem;
  color: var(--color-accent);
  font-size: 0.72rem;
  font-weight: var(--font-weight-extrabold);
  letter-spacing: 0.04em;
}

.modal-head h2 {
  margin: 0;
  font-size: 1.1rem;
  color: #131c25;
}

.modal-head span {
  display: inline-block;
  margin-top: 0.25rem;
  color: var(--color-text-secondary);
  font-size: 0.86rem;
}

.close-btn {
  flex-shrink: 0;
  width: 1.9rem;
  height: 1.9rem;
  border: 0;
  border-radius: var(--radius-sm);
  background: #f1f6f5;
  color: var(--color-accent);
  font-size: 1.15rem;
  line-height: 1;
  cursor: pointer;
}

.schedule-form {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.7rem;
  margin-top: 0.9rem;
}

.schedule-form .field {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
  margin-bottom: 0;
}

.schedule-form .field > span {
  color: var(--color-ink);
  font-size: 0.82rem;
  font-weight: var(--font-weight-extrabold);
}

.schedule-form .field.wide {
  grid-column: 1 / -1;
}

.schedule-form .field input,
.schedule-form .field select {
  width: 100%;
  min-height: 44px;
  padding: 0 0.7rem;
  border: 1px solid var(--color-border-cool-soft);
  border-radius: var(--radius-sm);
  background: var(--color-white);
  color: var(--color-ink-soft);
  font-size: 0.9rem;
}

.schedule-form .field select {
  cursor: pointer;
  appearance: none;
  -webkit-appearance: none;
  background-image: url("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='12' height='12' viewBox='0 0 12 12'><path d='M2 4l4 4 4-4' fill='none' stroke='%23667' stroke-width='1.6' stroke-linecap='round' stroke-linejoin='round'/></svg>");
  background-repeat: no-repeat;
  background-position: right 0.7rem center;
  padding-right: 1.9rem;
}

.schedule-form .field input:focus,
.schedule-form .field select:focus {
  border-color: var(--color-accent);
  outline: none;
}

.time-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
}

.time-chip {
  padding: 0.4rem 0.8rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-pill);
  background: var(--color-white);
  color: var(--color-text-green-muted);
  font-size: 0.82rem;
  font-weight: var(--font-weight-extrabold);
  cursor: pointer;
}

.time-chip.active {
  border-color: var(--color-accent);
  background: var(--color-accent);
  color: var(--color-white);
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 0.5rem;
  margin-top: 1.1rem;
}

.modal-actions .btn {
  min-height: 44px;
  padding: 0 1.2rem;
  border: 0;
  border-radius: var(--radius-sm);
  font-size: 0.9rem;
  font-weight: var(--font-weight-extrabold);
  cursor: pointer;
}

.modal-actions .btn.secondary {
  background: #eef6f4;
  color: var(--color-accent);
}

.modal-actions .btn.primary {
  background: linear-gradient(135deg, var(--color-accent) 0%, #00736f 100%);
  color: var(--color-white);
}

.modal-actions .btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

@media (max-width: 560px) {
  .schedule-form {
    grid-template-columns: 1fr;
  }
}
</style>
