<template>
  <div class="diet-page">
    <header class="page-header">
      <h1>식단 기록</h1>
      <div class="date-nav">
        <button type="button" class="nav-arrow" @click="shiftDate(-1)" aria-label="이전 날">‹</button>
        <label class="date-field">
          <span class="date-label">{{ dateLabel }}</span>
          <input v-model="date" type="date" @change="loadDiet" />
        </label>
        <button type="button" class="nav-arrow" @click="shiftDate(1)" aria-label="다음 날">›</button>
      </div>
    </header>

    <p v-if="!userId" class="message error">로그인 후 이용할 수 있습니다.</p>

    <template v-else>
      <!-- 추가 도구 -->
      <section class="card add-card">
        <form class="search-row" @submit.prevent="handleSearch">
          <input v-model.trim="keyword" type="text" placeholder="음식 검색 (예: 현미밥)" />
          <button type="submit" class="btn primary" :disabled="loadingSearch">검색</button>
        </form>

        <div class="picker-row">
          <div class="chips" role="group" aria-label="끼니 선택">
            <button
              v-for="meal in MEAL_TYPES"
              :key="meal.value"
              type="button"
              :class="['chip', { active: mealType === meal.value }]"
              @click="mealType = meal.value"
            >{{ meal.label }}</button>
          </div>
          <div class="stepper" aria-label="수량">
            <button type="button" @click="decQty" :disabled="quantity <= 0.5">−</button>
            <span class="qty">{{ formatNumber(quantity) }}</span>
            <button type="button" @click="incQty">+</button>
          </div>
        </div>

        <p v-if="searchError" class="message error">{{ searchError }}</p>
        <p v-if="addError" class="message error">{{ addError }}</p>

        <ul v-if="searchItems.length" class="search-list">
          <li v-for="item in searchItems" :key="item.foodId" class="search-item">
            <div class="info">
              <span class="name">{{ item.name }}</span>
              <span class="meta">{{ formatNumber(item.calories) }} kcal · 1회</span>
            </div>
            <button type="button" class="btn add" @click="addFood(item)">＋ 추가</button>
          </li>
        </ul>
        <p v-else-if="searchResult" class="message">검색 결과가 없습니다.</p>
      </section>

      <!-- 하루 합계 -->
      <section class="totals">
        <div class="stat"><b>{{ formatNumber(totals.calories) }}</b><span>kcal</span></div>
        <div class="stat"><b>{{ formatNumber(totals.carbohydrate) }}</b><span>탄수화물 g</span></div>
        <div class="stat"><b>{{ formatNumber(totals.protein) }}</b><span>단백질 g</span></div>
        <div class="stat"><b>{{ formatNumber(totals.fat) }}</b><span>지방 g</span></div>
      </section>

      <!-- 끼니별 목록 -->
      <p v-if="listError" class="message error">{{ listError }}</p>
      <section class="meal-grid">
        <article v-for="meal in MEAL_TYPES" :key="meal.value" class="meal-card">
          <header class="meal-head">
            <span class="meal-name">{{ meal.label }}</span>
            <span class="meal-kcal" v-if="foodsByMeal[meal.value].length">{{ formatNumber(mealCalories(meal.value)) }} kcal</span>
          </header>
          <ul v-if="foodsByMeal[meal.value].length" class="food-list">
            <li v-for="entry in foodsByMeal[meal.value]" :key="entry.data.entryId" class="food-item">
              <span class="name">{{ entry.data.name }}</span>
              <span class="qty-badge">×{{ formatNumber(entry.data.quantity) }}</span>
              <span class="kcal">{{ formatNumber(entryCalories(entry)) }}</span>
              <button type="button" class="del" @click="removeFood(entry.data.entryId)" aria-label="삭제">×</button>
            </li>
          </ul>
          <p v-else class="empty">기록 없음</p>
        </article>
      </section>
    </template>
  </div>
</template>

<script setup>
import { computed, inject, onMounted, ref } from 'vue'

import { addDietFood, deleteDietFood, getDiet, searchFoods } from '../api/dietApi.js'

const MEAL_TYPES = [
  { value: 'BREAKFAST', label: '아침' },
  { value: 'LUNCH', label: '점심' },
  { value: 'DINNER', label: '저녁' },
  { value: 'SNACK', label: '간식' },
]
const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토']

const auth = inject('auth')

const date = ref(today())
const keyword = ref('')
const mealType = ref('BREAKFAST')
const quantity = ref(1)

const searchResult = ref(null)
const diet = ref(null)

const loadingSearch = ref(false)
const searchError = ref('')
const addError = ref('')
const listError = ref('')

const userId = computed(() => auth?.currentUser.value?.userId || null)
const searchItems = computed(() => searchResult.value?.items || [])
const consumedFoods = computed(() => diet.value?.consumedFoods || [])

const dateLabel = computed(() => {
  const d = new Date(date.value + 'T00:00:00')
  return `${date.value.slice(5)} (${WEEKDAYS[d.getDay()]})`
})

const foodsByMeal = computed(() => {
  const groups = { BREAKFAST: [], LUNCH: [], DINNER: [], SNACK: [] }
  for (const entry of consumedFoods.value) {
    if (groups[entry.time]) {
      groups[entry.time].push(entry)
    }
  }
  return groups
})

const totals = computed(() => {
  const result = { calories: 0, carbohydrate: 0, protein: 0, fat: 0 }
  for (const entry of consumedFoods.value) {
    const amount = entry.data?.quantity || 1
    const nutrients = entry.data?.nutrients || {}
    result.calories += (nutrients.calories || 0) * amount
    result.carbohydrate += (nutrients.carbohydrate || 0) * amount
    result.protein += (nutrients.protein || 0) * amount
    result.fat += (nutrients.fat || 0) * amount
  }
  return result
})

onMounted(() => {
  if (userId.value) {
    loadDiet()
  }
})

async function handleSearch() {
  if (!keyword.value) {
    searchError.value = '검색어를 입력하세요.'
    return
  }

  loadingSearch.value = true
  searchError.value = ''
  try {
    const { data } = await searchFoods(keyword.value)
    searchResult.value = data
  } catch (error) {
    searchError.value = extractError(error)
  } finally {
    loadingSearch.value = false
  }
}

async function loadDiet() {
  if (!userId.value) return

  listError.value = ''
  try {
    const { data } = await getDiet(userId.value, date.value)
    diet.value = data
  } catch (error) {
    listError.value = extractError(error)
  }
}

async function addFood(item) {
  if (!userId.value) return

  addError.value = ''
  try {
    await addDietFood(userId.value, {
      date: date.value,
      foodId: item.foodId,
      time: mealType.value,
      quantity: Number(quantity.value) || 1,
    })
    await loadDiet()
  } catch (error) {
    addError.value = extractError(error)
  }
}

async function removeFood(entryId) {
  if (!userId.value) return

  listError.value = ''
  try {
    await deleteDietFood(userId.value, entryId, date.value)
    await loadDiet()
  } catch (error) {
    listError.value = extractError(error)
  }
}

function shiftDate(delta) {
  const d = new Date(date.value + 'T00:00:00')
  d.setDate(d.getDate() + delta)
  date.value = toYmd(d)
  loadDiet()
}

function incQty() {
  quantity.value = Math.round((Number(quantity.value) + 0.5) * 10) / 10
}

function decQty() {
  if (quantity.value > 0.5) {
    quantity.value = Math.round((Number(quantity.value) - 0.5) * 10) / 10
  }
}

function mealCalories(meal) {
  return foodsByMeal.value[meal].reduce((sum, entry) => sum + entryCalories(entry), 0)
}

function entryCalories(entry) {
  return (entry.data?.nutrients?.calories || 0) * (entry.data?.quantity || 1)
}

function formatNumber(value) {
  return Math.round((Number(value) || 0) * 10) / 10
}

function toYmd(d) {
  const offset = d.getTimezoneOffset() * 60000
  return new Date(d - offset).toISOString().slice(0, 10)
}

function today() {
  return toYmd(new Date())
}

function extractError(error) {
  return error.response?.data?.message || error.response?.data?.error || error.message || 'API 호출에 실패했습니다.'
}
</script>

<style scoped>
.diet-page {
  max-width: 680px;
  margin: 1.4rem auto;
  padding: 0 0.9rem;
  color: #253033;
  font-size: 0.86rem;
}

/* 헤더 */
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.8rem;
  margin-bottom: 0.9rem;
}

.page-header h1 {
  margin: 0;
  font-size: 1.2rem;
}

.date-nav {
  display: flex;
  align-items: center;
  gap: 0.3rem;
}

.nav-arrow {
  width: 1.8rem;
  height: 1.8rem;
  padding: 0;
  border: 1px solid #d6e1db;
  border-radius: 7px;
  background: #fff;
  color: #2f7d51;
  font-size: 1.1rem;
  line-height: 1;
  cursor: pointer;
}

.nav-arrow:hover {
  background: #eef6f1;
}

.date-field {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 6.2rem;
  height: 1.8rem;
  padding: 0 0.5rem;
  border: 1px solid #d6e1db;
  border-radius: 7px;
  background: #fff;
  font-weight: 700;
  color: #2f7d51;
  cursor: pointer;
}

.date-label {
  pointer-events: none;
}

/* 날짜 input은 보이지 않게 덮어 클릭 시 네이티브 달력만 띄움 */
.date-field input {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  margin: 0;
  padding: 0;
  border: 0;
  opacity: 0;
  cursor: pointer;
}

/* 카드 공통 */
.card {
  padding: 0.8rem;
  background: #fff;
  border: 1px solid #e4ece7;
  border-radius: 10px;
}

/* 추가 도구 */
.search-row {
  display: flex;
  gap: 0.4rem;
}

input[type='text'] {
  flex: 1;
  min-width: 0;
  padding: 0.5rem 0.6rem;
  border: 1px solid #d6e1db;
  border-radius: 7px;
  font-size: 0.86rem;
}

.btn {
  border: none;
  border-radius: 7px;
  font-weight: 700;
  cursor: pointer;
}

.btn.primary {
  padding: 0.5rem 0.9rem;
  background: #2f7d51;
  color: #fff;
}

.btn:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

.picker-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.6rem;
  margin-top: 0.6rem;
}

.chips {
  display: flex;
  gap: 0.3rem;
}

.chip {
  padding: 0.35rem 0.7rem;
  border: 1px solid #d6e1db;
  border-radius: 999px;
  background: #fff;
  color: #5a6b66;
  font-size: 0.82rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.12s;
}

.chip.active {
  background: #2f7d51;
  border-color: #2f7d51;
  color: #fff;
}

.stepper {
  display: flex;
  align-items: center;
  gap: 0.1rem;
  border: 1px solid #d6e1db;
  border-radius: 7px;
  overflow: hidden;
}

.stepper button {
  width: 1.7rem;
  height: 1.7rem;
  border: none;
  background: #f1f6f3;
  color: #2f7d51;
  font-size: 1rem;
  line-height: 1;
  cursor: pointer;
}

.stepper button:disabled {
  color: #b9c4bf;
  cursor: not-allowed;
}

.stepper .qty {
  min-width: 2rem;
  text-align: center;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.search-list {
  margin: 0.6rem 0 0;
  padding: 0;
  list-style: none;
  max-height: 230px;
  overflow-y: auto;
}

.search-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.6rem;
  padding: 0.45rem 0.2rem;
  border-bottom: 1px solid #f0f4f2;
}

.search-item .info {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.search-item .name {
  font-weight: 600;
  overflow-wrap: anywhere;
}

.search-item .meta {
  color: #8a9893;
  font-size: 0.76rem;
}

.btn.add {
  flex-shrink: 0;
  padding: 0.35rem 0.6rem;
  background: #eef6f1;
  color: #2f7d51;
  font-size: 0.8rem;
}

/* 하루 합계 */
.totals {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 0.5rem;
  margin: 0.7rem 0;
}

.stat {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.1rem;
  padding: 0.55rem 0.3rem;
  background: #f6f8f7;
  border-radius: 8px;
}

.stat b {
  font-size: 1.02rem;
  color: #2f7d51;
  font-variant-numeric: tabular-nums;
}

.stat span {
  color: #8a9893;
  font-size: 0.72rem;
}

/* 끼니별 그리드 */
.meal-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.6rem;
}

.meal-card {
  padding: 0.6rem 0.7rem;
  background: #fff;
  border: 1px solid #e4ece7;
  border-radius: 10px;
}

.meal-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 0.35rem;
  padding-bottom: 0.3rem;
  border-bottom: 1px solid #eef3f0;
}

.meal-name {
  font-weight: 700;
  font-size: 0.9rem;
}

.meal-kcal {
  color: #2f7d51;
  font-size: 0.76rem;
  font-weight: 700;
}

.food-list {
  margin: 0;
  padding: 0;
  list-style: none;
}

.food-item {
  display: flex;
  align-items: center;
  gap: 0.4rem;
  padding: 0.28rem 0;
}

.food-item .name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.food-item .qty-badge {
  color: #8a9893;
  font-size: 0.76rem;
}

.food-item .kcal {
  color: #5a6b66;
  font-size: 0.76rem;
  font-variant-numeric: tabular-nums;
}

.del {
  width: 1.2rem;
  height: 1.2rem;
  padding: 0;
  border: none;
  border-radius: 5px;
  background: transparent;
  color: #c0392b;
  font-size: 1rem;
  line-height: 1;
  cursor: pointer;
}

.del:hover {
  background: #fdecea;
}

.empty {
  margin: 0.3rem 0;
  color: #b3bfba;
  font-size: 0.78rem;
}

.message {
  margin: 0.6rem 0 0;
  color: #8a9893;
  font-size: 0.82rem;
}

.message.error {
  color: #c0392b;
}

@media (max-width: 520px) {
  .picker-row {
    flex-direction: column;
    align-items: stretch;
  }

  .chips {
    justify-content: space-between;
  }

  .meal-grid {
    grid-template-columns: 1fr;
  }
}
</style>
