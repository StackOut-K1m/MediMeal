<template>
  <div class="dashboard-page">
    <div v-if="loading" class="dashboard-loading" aria-label="대시보드 불러오는 중">
      <div class="skeleton sk-title"></div>
      <div class="summary-grid">
        <div v-for="i in 4" :key="i" class="skeleton sk-summary"></div>
      </div>
      <div class="dashboard-grid">
        <div class="skeleton sk-card span-7"></div>
        <div class="skeleton sk-card span-5"></div>
        <div class="skeleton sk-card span-12 short"></div>
      </div>
    </div>

    <div v-else-if="error" class="dashboard-error">
      <span class="error-icon">!</span>
      <h2>대시보드를 불러오지 못했어요</h2>
      <p>{{ error }}</p>
      <button type="button" @click="loadDashboard">다시 시도</button>
    </div>

    <template v-else-if="dashboard">
      <header class="dashboard-heading content-enter">
        <div>
          <h1>{{ dashboard.userName }}님, 오늘도 건강한 하루를 시작해 볼까요? </h1>
          <p>{{ longDate(dashboard.date) }}</p>
        </div>
      </header>

      <section class="summary-grid content-enter">
        <article class="summary-card">
          <div class="summary-top"><span class="summary-icon green"><AppIcon name="utensils" :size="17" /></span><b>{{ mealPercent }}%</b></div>
          <span>오늘 식단 기록</span>
          <strong>{{ dashboard.summary.mealCount }} <small>/ {{ dashboard.summary.mealGoal }}끼</small></strong>
          <i><b :style="{ width: mealPercent + '%' }"></b></i>
          <p>{{ dashboard.summary.mealCount ? '기록한 끼니를 잘 이어가고 있어요' : '아직 기록한 끼니가 없어요' }}</p>
        </article>
        <article class="summary-card">
          <div class="summary-top"><span class="summary-icon purple"><AppIcon name="pill" :size="17" /></span><b class="purple-text">{{ medicationPercent }}%</b></div>
          <span>복약 완료율</span>
          <strong>{{ medicationPercent }}<small>%</small></strong>
          <i><b class="purple-bar" :style="{ width: medicationPercent + '%' }"></b></i>
          <p>{{ dashboard.summary.medicationCompleted }} / {{ dashboard.summary.medicationTotal }}개 완료</p>
        </article>
        <article class="summary-card">
          <div class="summary-top"><span class="summary-icon orange">↗</span><b class="orange-text">{{ caloriePercent }}%</b></div>
          <span>섭취 칼로리</span>
          <strong>{{ number(dashboard.summary.calories) }}<small>kcal</small></strong>
          <i><b class="orange-bar" :style="{ width: caloriePercent + '%' }"></b></i>
          <p>{{ calorieRemainText }}</p>
        </article>
        <article class="summary-card">
          <div class="summary-top"><span class="summary-icon gold">★</span></div>
          <span>연속 기록</span>
          <strong>{{ dashboard.summary.streak }}<small>일</small></strong>
          <p>{{ dashboard.summary.streak ? '꾸준한 기록이 변화를 만들어요' : '오늘 첫 기록을 시작해 보세요' }}</p>
        </article>
      </section>

      <section class="dash-card advice-card content-enter">
        <div class="advice-icon"><AppIcon name="bot" :size="20" /></div>
        <div class="advice-content">
          <header><h2>AI 식단 관리 조언</h2><span>{{ adviceStatus }}</span><p>프로필·영양 목표·최근 7일 식단을 바탕으로 분석해요.</p></header>
          <div v-if="dashboard.advice.available" class="insight"><strong>{{ dashboard.advice.headline }}</strong><div><span v-for="evidence in dashboard.advice.evidence" :key="evidence">{{ evidence }}</span></div></div>
          <div v-else class="insight"><strong>{{ dashboard.advice.headline }}</strong></div>
          <p v-if="dashboard.advice.generatedAt" class="advice-meta">마지막 분석 {{ formatGeneratedAt(dashboard.advice.generatedAt) }}<template v-if="dashboard.advice.stale"> · 식단 또는 프로필이 변경되었어요.</template></p>
          <h3>{{ dashboard.advice.available ? '오늘 시도해볼 수 있는 방법' : '분석을 시작하려면' }}</h3>
          <ol><li v-for="action in dashboard.advice.actions" :key="action">{{ action }}</li></ol>
          <div class="advice-buttons">
            <button v-if="!dashboard.advice.available || dashboard.advice.stale" type="button" class="ask-ai" :disabled="!dashboard.advice.canGenerate || generatingAdvice" @click="requestAiAdvice"><AppIcon name="bot" :size="15" /> {{ adviceButtonLabel }}</button>
            <button v-if="dashboard.advice.available" type="button" class="ask-ai secondary" @click="openChat"><AppIcon name="bot" :size="15" /> AI에게 자세히 물어보기</button>
          </div>
          <p v-if="adviceError" class="advice-error">{{ adviceError }}</p>
          <p class="disclaimer">ⓘ {{ dashboard.advice.disclaimer }}</p>
        </div>
      </section>

      <div class="dashboard-grid">
        <section class="dash-card weight-card span-7 content-enter">
          <header class="card-header between">
            <div><h2>체중 변화 추이</h2><p>{{ weightSubtitle }}</p></div>
            <div class="period-tabs">
              <button v-for="period in [7, 30, 90]" :key="period" type="button" :class="{ active: weightPeriod === period }" @click="weightPeriod = period">{{ period }}일</button>
            </div>
          </header>
          <template v-if="dashboard.weight.current != null">
            <div class="weight-stats">
              <div><span>현재 체중</span><strong>{{ decimal(dashboard.weight.current) }}<small>kg</small></strong></div>
              <div><span>목표 체중</span><strong class="green-text">{{ dashboard.weight.target == null ? '-' : decimal(dashboard.weight.target) }}<small v-if="dashboard.weight.target != null">kg</small></strong></div>
              <div><span>지난주 대비</span><strong :class="dashboard.weight.weeklyChange > 0 ? 'danger-text' : 'green-text'">{{ signed(dashboard.weight.weeklyChange) }}<small v-if="dashboard.weight.weeklyChange != null">kg</small></strong></div>
            </div>
            <div v-if="weightCoordinates.length" class="line-chart">
              <svg viewBox="0 0 640 190" role="img" aria-label="체중 변화 그래프">
                <line v-for="y in [35, 80, 125, 170]" :key="y" x1="30" x2="620" :y1="y" :y2="y" class="chart-grid" />
                <line v-if="weightTargetY != null" x1="30" x2="620" :y1="weightTargetY" :y2="weightTargetY" class="target-line" />
                <polyline :points="weightPolyline" class="weight-line" />
                <g v-for="point in weightCoordinates" :key="point.date">
                  <circle :cx="point.x" :cy="point.y" r="4" class="weight-dot"><title>{{ shortDate(point.date) }} · {{ point.weight }}kg</title></circle>
                  <text v-if="showWeightValues" :x="point.x" :y="point.y - 9" text-anchor="middle" class="weight-value">{{ decimal(point.weight) }}kg</text>
                  <text :x="point.x" y="187" text-anchor="middle">{{ chartDate(point.date) }}</text>
                </g>
              </svg>
            </div>
            <div v-else class="card-empty compact"><p>체중을 한 번 더 기록하면 변화 그래프가 만들어져요.</p><RouterLink to="/profile/edit">체중 기록하기</RouterLink></div>
          </template>
          <div v-else class="card-empty"><span class="empty-icon"><AppIcon name="scale" :size="22" /></span><h3>체중 기록이 없어요</h3><p>프로필에서 첫 체중을 기록해 변화를 확인해 보세요.</p><RouterLink to="/profile/edit">체중 기록하기</RouterLink></div>
        </section>

        <section class="dash-card routine-card span-5 content-enter">
          <header class="card-header"><h2>내 건강 루틴 변화</h2><p>항목을 선택하면 최근 7일 변화를 볼 수 있어요.</p></header>
          <div class="metric-tabs">
            <button v-for="metric in routineMetrics" :key="metric.key" type="button" :class="{ active: routineMetric === metric.key }" :style="routineMetric === metric.key ? { background: metric.color } : {}" @click="routineMetric = metric.key">{{ metric.short }}</button>
          </div>
          <div class="bar-chart">
            <div v-for="point in routineBars" :key="point.date" class="bar-column">
              <div class="bar-track">
                <span v-if="selectedRoutine.mode === 'target'" class="target-mark" :style="{ bottom: routineTargetLineBottom + '%' }"></span>
                <div class="bar-stack">
                  <i v-if="point.overHeight" class="bar-over" :style="{ height: point.overHeight + '%' }"><span>{{ decimal(point.value) }}</span></i>
                  <i class="bar-fill" :style="{ height: point.baseHeight + '%', background: selectedRoutine.color }"><span v-if="point.value != null && !point.overHeight">{{ decimal(point.value) }}</span></i>
                </div>
              </div>
              <small>{{ chartDate(point.date) }}</small>
            </div>
          </div>
          <div class="chart-footer">
            <span>7일 평균 <strong>{{ routineAverage }} {{ selectedRoutine.unit }}</strong></span>
            <span>{{ routineTargetText.label }} <strong>{{ routineTargetText.value }}</strong></span>
          </div>
        </section>

        <section class="dash-card comparison-card span-12 content-enter">
          <header class="card-header between">
            <div><h2>비슷한 사용자 그룹과 비교</h2><p>{{ dashboard.peerComparison.groupLabel }} · 표본 {{ dashboard.peerComparison.sampleSize.toLocaleString() }}명 · 익명 통계</p></div>
            <span class="reference-badge">ⓘ 건강 진단이 아닌 참고용</span>
          </header>
          <div v-if="dashboard.peerComparison.available" class="comparison-grid">
            <article v-for="metric in dashboard.peerComparison.metrics" :key="metric.key" class="comparison-item">
              <div><strong>{{ metric.label }}<small v-if="metric.key === 'nutrition'" class="achieve-frac"> ({{ decimal(metric.mine) }}/100)</small></strong><span>{{ metric.unit }}</span></div>
              <div class="compare-row"><em>{{ decimal(metric.mine) }}%</em><i><b :style="{ width: barWidth(metric.mine) }"></b></i><small>나</small></div>
              <div class="compare-row"><em>{{ decimal(metric.group) }}%</em><i><b class="group" :style="{ width: barWidth(metric.group) }"></b></i><small>평균</small></div>
              <p v-if="metric.lowerIsBetter">이 항목은 낮을수록 목표에 가까워요.</p>
            </article>
          </div>
          <div v-else class="comparison-empty"><span>비교 가능한 익명 사용자가 아직 충분하지 않아요.</span><p>동일 연령대·성별 표본이 5명 이상 모이면 안전하게 비교 결과를 제공합니다.</p></div>
          <p class="comparison-note">이 비교는 건강 진단이 아닌 참고용 통계입니다. 개인에 따라 적절한 수치가 다를 수 있으므로 의료적 판단은 전문가와 상담하세요.</p>
        </section>

        <section class="dash-card meals-card span-5 content-enter">
          <header class="card-header between"><div><h2>어제 먹은 음식</h2><p>{{ longDate(dashboard.yesterdayMeals.date) }}</p></div><RouterLink to="/diet">자세히 ›</RouterLink></header>
          <template v-if="yesterdayHasFood">
            <div class="nutrition-strip">
              <div><span>총 섭취</span><strong>{{ number(dashboard.yesterdayMeals.calories) }}<small>kcal</small></strong></div>
              <div><span>목표 대비</span><strong :class="yesterdayCaloriePercent > 110 ? 'orange-text' : 'green-text'">{{ yesterdayCaloriePercent }}%</strong></div>
              <div><span>단백질</span><strong>{{ number(dashboard.yesterdayMeals.protein) }}g <small>/{{ number(dashboard.yesterdayMeals.proteinGoal) }}g</small></strong></div>
              <div><span>나트륨</span><strong :class="dashboard.yesterdayMeals.sodium > dashboard.yesterdayMeals.sodiumGoal ? 'orange-text' : ''">{{ number(dashboard.yesterdayMeals.sodium) }}mg</strong></div>
            </div>
            <div class="meal-list">
              <article v-for="meal in dashboard.yesterdayMeals.meals" :key="meal.key">
                <button type="button" @click="expandedMeal = expandedMeal === meal.key ? '' : meal.key"><span>{{ mealEmoji[meal.key] }} {{ meal.label }}</span><b>{{ number(meal.calories) }} kcal {{ expandedMeal === meal.key ? '⌃' : '⌄' }}</b></button>
                <div v-if="expandedMeal === meal.key" class="meal-items">
                  <p v-if="!meal.items.length">기록 없음</p>
                  <div v-for="item in meal.items" :key="item.name + item.amount"><span><strong>{{ item.name }}</strong><small>{{ item.amount }}</small></span><em>{{ number(item.calories) }} kcal</em></div>
                </div>
              </article>
            </div>
          </template>
          <div v-else class="card-empty"><span class="empty-icon"><AppIcon name="utensils" :size="22" /></span><h3>어제 식단 기록이 없어요</h3><p>식단을 기록하면 영양 요약을 확인할 수 있어요.</p><RouterLink to="/foods">식단 기록하기</RouterLink></div>
        </section>

        <section class="dash-card medication-card span-7 content-enter">
          <header class="card-header between"><div><h2>오늘의 복약 알림</h2><p>{{ medicationSummary }}</p></div></header>
          <template v-if="dashboard.medication.total">
            <div class="med-progress"><span>오늘 복약 완료율</span><strong>{{ medicationPercent }}%</strong><i><b :style="{ width: medicationPercent + '%' }"></b></i></div>
            <div class="med-list">
              <article v-for="item in dashboard.medication.items" :key="item.id">
                <button type="button" class="med-check" :class="{ done: item.taken }" :aria-label="`${item.name} ${item.taken ? '복약 완료 취소' : '복약 완료'}`" :aria-pressed="item.taken" :disabled="savingMedication === item.id" @click="toggleMedication(item)">{{ item.taken ? '✓' : '' }}</button>
                <div><strong :class="{ doneText: item.taken }">{{ item.name }}</strong><small>{{ item.dosage }} · {{ item.time }}</small></div>
                <button v-if="!item.taken" type="button" class="complete-btn" :disabled="savingMedication === item.id" @click="toggleMedication(item)">완료</button>
              </article>
            </div>
          </template>
          <div v-else class="card-empty"><span class="empty-icon"><AppIcon name="pill" :size="22" /></span><h3>오늘 예정된 복약이 없어요</h3><p>복약 스케줄을 추가하면 여기에서 확인할 수 있어요.</p><RouterLink to="/medications">복약 추가하기</RouterLink></div>
        </section>

      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import AppIcon from '../common/AppIcon.vue'
import { generateDashboardAdvice, getDashboard } from '../../api/dashboardApi.js'
import { updateDietMedication, updateScheduledMedicationStatus } from '../../api/dietApi.js'
import { currentUser } from '../../composables/useAuth.js'

const dashboard = ref(null)
const loading = ref(true)
const error = ref('')
const weightPeriod = ref(7)
const routineMetric = ref('nutritionAchievement')
const expandedMeal = ref('')
const savingMedication = ref('')
const generatingAdvice = ref(false)
const adviceError = ref('')

// mode: 'rate'(0~100% 자체가 값, 100%가 최대) | 'target'(목표 대비 %, 초과분은 별도 표시) | 'streak'(7일=100%)
const routineMetrics = [
  { key: 'nutritionAchievement', short: '달성률', unit: '%', color: 'var(--color-primary-dashboard)', mode: 'rate' },
  { key: 'calories', short: '칼로리', unit: 'kcal', color: 'var(--color-warning)', mode: 'target', goalKey: 'calories' },
  { key: 'protein', short: '단백질', unit: 'g', color: 'var(--color-chart-blue)', mode: 'target', goalKey: 'protein' },
  { key: 'sodium', short: '나트륨', unit: 'mg', color: 'var(--color-chart-amber)', mode: 'target', goalKey: 'sodium' },
  { key: 'medicationCompletion', short: '복약률', unit: '%', color: 'var(--color-purple)', mode: 'rate' },
  { key: 'streak', short: '연속', unit: '일', color: 'var(--color-chart-pink)', mode: 'streak' },
]
// 목표 대비 차트에서 막대 트랙 상단이 나타내는 최대 비율(%). 100% 목표선 위로 초과분을 보여줄 여유.
const TARGET_SCALE = 150
const STREAK_TARGET = 7
const mealEmoji = { BREAKFAST: '🌅', LUNCH: '☀️', DINNER: '🌙', SNACK: '🍎' }

onMounted(loadDashboard)

async function loadDashboard() {
  const userId = currentUser.value?.userId
  if (!userId) return
  loading.value = true
  error.value = ''
  try {
    const { data } = await getDashboard(userId, todayString())
    dashboard.value = data
  } catch (requestError) {
    error.value = requestError.response?.data?.message || requestError.message || 'API 호출에 실패했습니다.'
  } finally {
    loading.value = false
  }
}

const mealPercent = computed(() => percent(dashboard.value?.summary.mealCount, dashboard.value?.summary.mealGoal))
const medicationPercent = computed(() => percent(dashboard.value?.medication.completed, dashboard.value?.medication.total))
const caloriePercent = computed(() => Math.min(100, percent(dashboard.value?.summary.calories, dashboard.value?.summary.calorieGoal)))
const calorieRemainText = computed(() => {
  const remain = (dashboard.value?.summary.calorieGoal || 0) - (dashboard.value?.summary.calories || 0)
  return remain >= 0 ? `${number(remain)} kcal 남음` : `${number(Math.abs(remain))} kcal 초과`
})
const weightSubtitle = computed(() => {
  const weight = dashboard.value?.weight
  if (weight?.target == null) return '프로필에서 목표 체중을 설정할 수 있어요.'
  const remain = (weight.current || 0) - weight.target
  return remain > 0 ? `목표까지 ${decimal(remain)}kg 남았어요.` : '목표 체중 범위에 도달했어요.'
})
const filteredWeightPoints = computed(() => {
  const cutoff = new Date(`${dashboard.value.date}T00:00:00`)
  cutoff.setDate(cutoff.getDate() - weightPeriod.value + 1)
  return (dashboard.value?.weight.points || []).filter((point) => new Date(`${point.date}T00:00:00`) >= cutoff)
})
// SVG 좌표계(가로 30~620, 세로 35~170)에 실제 체중 범위를 선형 변환한다.
const weightScale = computed(() => {
  const values = filteredWeightPoints.value.map((point) => Number(point.weight))
  if (dashboard.value?.weight.target != null) values.push(Number(dashboard.value.weight.target))
  const min = values.length ? Math.min(...values) - 0.5 : 0
  const max = values.length ? Math.max(...values) + 0.5 : 1
  return { min, max: max === min ? min + 1 : max }
})
const weightCoordinates = computed(() => filteredWeightPoints.value.map((point, index, list) => ({
  ...point,
  x: list.length === 1 ? 325 : 30 + (index / (list.length - 1)) * 590,
  y: 170 - ((point.weight - weightScale.value.min) / (weightScale.value.max - weightScale.value.min)) * 135,
})))
// 점이 많으면 값 라벨이 겹치므로, 10개 이하일 때만 점 위에 kg 값을 표시한다.
const showWeightValues = computed(() => weightCoordinates.value.length > 0 && weightCoordinates.value.length <= 10)
const weightPolyline = computed(() => weightCoordinates.value.map((point) => `${point.x},${point.y}`).join(' '))
const weightTargetY = computed(() => dashboard.value?.weight.target == null ? null : 170 - ((dashboard.value.weight.target - weightScale.value.min) / (weightScale.value.max - weightScale.value.min)) * 135)
const selectedRoutine = computed(() => routineMetrics.find((item) => item.key === routineMetric.value) || routineMetrics[0])
// 선택한 지표의 기준값(=막대 100% 지점). target: 영양 목표, rate: 100%, streak: 7일
const routineReference = computed(() => {
  const metric = selectedRoutine.value
  if (metric.mode === 'target') return Number(dashboard.value?.goals?.[metric.goalKey]) || 0
  if (metric.mode === 'streak') return STREAK_TARGET
  return 100
})
// 막대 트랙 상단이 나타내는 비율(%). target만 초과분 표시를 위해 100% 위로 여유를 둔다.
const routineScale = computed(() => (selectedRoutine.value.mode === 'target' ? TARGET_SCALE : 100))
// 100% 목표선의 트랙 내 위치(아래에서부터 %).
const routineTargetLineBottom = computed(() => (100 / routineScale.value) * 100)
const routineBars = computed(() => {
  const points = dashboard.value?.routine || []
  const reference = routineReference.value
  const scale = routineScale.value
  return points.map((point) => {
    const raw = point[routineMetric.value]
    if (raw == null) return { date: point.date, value: null, baseHeight: 0, overHeight: 0 }
    const value = Number(raw)
    const pct = reference ? (value / reference) * 100 : 0
    // 트랙 높이(%) 기준: 0~100%는 기본 색, 100% 초과분은 초과 색으로 위에 쌓는다.
    const baseHeight = (Math.min(pct, 100) / scale) * 100
    const overHeight = pct > 100 ? ((Math.min(pct, scale) - 100) / scale) * 100 : 0
    return { date: point.date, value, baseHeight: Math.max(value > 0 ? 3 : 0, baseHeight), overHeight }
  })
})
const routineValues = computed(() => routineBars.value.map((p) => p.value).filter((v) => v != null).map(Number).filter(Number.isFinite))
const routineAverage = computed(() => routineValues.value.length
  ? decimal(routineValues.value.reduce((sum, value) => sum + value, 0) / routineValues.value.length) : '-')
// 하단에 보여줄 "기준 수치"(먹어야 하는 양 / 100% / 7일)와 라벨
const routineTargetText = computed(() => {
  const metric = selectedRoutine.value
  if (metric.mode === 'target') return { label: '하루 목표', value: routineReference.value ? `${number(routineReference.value)} ${metric.unit}` : '-' }
  if (metric.mode === 'streak') return { label: '기준', value: `${STREAK_TARGET}일` }
  return { label: '기준', value: '100%' }
})
const yesterdayHasFood = computed(() => dashboard.value?.yesterdayMeals.meals.some((meal) => meal.items.length))
const yesterdayCaloriePercent = computed(() => percent(dashboard.value?.yesterdayMeals.calories, dashboard.value?.yesterdayMeals.calorieGoal))
const medicationSummary = computed(() => dashboard.value?.medication.total ? `${dashboard.value.medication.completed} / ${dashboard.value.medication.total}개 완료` : '')
const adviceStatus = computed(() => {
  if (dashboard.value?.advice.stale) return '업데이트 필요'
  return dashboard.value?.advice.available ? '저장된 분석' : '분석 전'
})
const adviceButtonLabel = computed(() => {
  if (generatingAdvice.value) return 'AI가 분석하고 있어요...'
  if (!dashboard.value?.advice.canGenerate) return '식단 기록 후 분석 가능'
  return dashboard.value?.advice.stale ? '변경된 정보로 다시 분석' : 'AI 식단 분석 시작'
})

async function requestAiAdvice() {
  if (!dashboard.value?.advice.canGenerate || generatingAdvice.value) return
  generatingAdvice.value = true
  adviceError.value = ''
  try {
    const { data } = await generateDashboardAdvice(currentUser.value.userId, dashboard.value.date)
    dashboard.value.advice = data
  } catch (requestError) {
    adviceError.value = requestError.response?.data?.message || requestError.response?.data || requestError.message || 'AI 식단 분석을 만들지 못했습니다.'
  } finally {
    generatingAdvice.value = false
  }
}

async function toggleMedication(item) {
  if (savingMedication.value) return
  const next = !item.taken
  savingMedication.value = item.id
  // 먼저 화면을 갱신하고, 저장 실패 시 원래 값으로 되돌리는 낙관적 업데이트다.
  item.taken = next
  recalculateMedication()
  try {
    if (item.scheduled) {
      const userMedicationId = Number(item.id.replace('scheduled-', ''))
      await updateScheduledMedicationStatus(currentUser.value.userId, { date: dashboard.value.date, userMedicationId, taken: next })
    } else {
      const entryId = item.id.replace('direct-', '')
      await updateDietMedication(currentUser.value.userId, entryId, { date: dashboard.value.date, taken: next })
    }
  } catch (requestError) {
    item.taken = !next
    recalculateMedication()
    error.value = requestError.response?.data?.message || '복약 상태를 저장하지 못했습니다.'
  } finally {
    savingMedication.value = ''
  }
}

function recalculateMedication() {
  dashboard.value.medication.completed = dashboard.value.medication.items.filter((item) => item.taken).length
  dashboard.value.summary.medicationCompleted = dashboard.value.medication.completed
}

function openChat() { window.dispatchEvent(new CustomEvent('medimeal:open-chat')) }
function percent(value, target) { return target ? Math.round((Number(value) || 0) / Number(target) * 100) : 0 }
function barWidth(value) { return `${Math.min(100, Math.max(3, Number(value) || 0))}%` }
function number(value) { return Math.round(Number(value) || 0).toLocaleString('ko-KR') }
function decimal(value) { return value == null ? '-' : (Math.round(Number(value) * 10) / 10).toLocaleString('ko-KR') }
function signed(value) { return value == null ? '-' : `${value > 0 ? '+' : ''}${decimal(value)}` }
function todayString() { const now = new Date(); return new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 10) }
function longDate(value) { return new Date(`${value}T00:00:00`).toLocaleDateString('ko-KR', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' }) }
function shortDate(value) { return new Date(`${value}T00:00:00`).toLocaleDateString('ko-KR', { month: 'short', day: 'numeric' }) }
function chartDate(value) { return value?.slice(5).replace('-', '/') || '' }
function formatGeneratedAt(value) { return new Date(value).toLocaleString('ko-KR', { month: 'long', day: 'numeric', hour: '2-digit', minute: '2-digit' }) }
</script>

<style scoped>
.dashboard-page{width:min(100%,1160px);margin: 0 auto;padding: var(--space-14) var(--space-11) var(--space-36);color:#1a3828}.dashboard-heading{margin-bottom: var(--space-10)}.dashboard-heading h1{margin: 0;font-size: clamp(1.15rem,2vw,1.45rem);font-weight: var(--font-weight-extrabold)}.dashboard-heading p,.card-header p{margin: .3rem 0 0;color:var(--color-text-muted);font-size: .82rem}.summary-grid{display:grid;grid-template-columns:repeat(4,1fr);gap: 13px}.summary-card,.dash-card{border:1px solid rgba(45,138,94,.13);border-radius: var(--radius-15);background:var(--color-white);box-shadow: 0 3px 12px rgb(32 70 50 / 5%)}.summary-card{padding: 17px}.summary-top{display:flex;align-items:center;justify-content:space-between;margin-bottom: var(--space-5)}.summary-top>b{color:var(--color-primary-dashboard);font-size: .75rem}.summary-icon{display:grid;place-items:center;width:34px;height:34px;border-radius: var(--radius-11);font-weight: var(--font-weight-extrabold)}.summary-icon.green{color:var(--color-primary-dashboard);background:#eaf6ef}.summary-icon.purple{color:var(--color-purple);background:#f0ebff}.summary-icon.orange{color:var(--color-warning);background:#fff0eb}.summary-icon.gold{color:#d79512;background:#fff7df}.summary-card>span{display:block;color:var(--color-text-muted);font-size: .76rem}.summary-card>strong{display:block;margin-top: 5px;font-size: 1.4rem;font-variant-numeric:tabular-nums}.summary-card strong small{margin-left: 3px;color:var(--color-text-muted);font-size: .72rem;font-weight: var(--font-weight-semibold)}.summary-card>i,.med-progress>i{display:block;height:6px;margin-top: var(--space-5);overflow:hidden;border-radius: var(--radius-pill-compact);background:var(--color-surface-green-muted)}.summary-card>i b,.med-progress>i b{display:block;height:100%;border-radius: inherit;background:var(--color-primary-dashboard);transition: width .5s ease}.summary-card p{margin: var(--space-3) 0 0;color:var(--color-text-muted);font-size: .7rem}.purple-text{color:var(--color-purple)!important}.orange-text{color:#e36f4d!important}.purple-bar{background:var(--color-purple)!important}.orange-bar{background:var(--color-warning)!important}.green-text{color:var(--color-primary-dashboard)!important}.danger-text{color:var(--color-danger-soft)!important}.card-empty a{display:inline-flex;align-items:center;gap: var(--space-3);padding: 9px 15px;border-radius: var(--radius-11);font-size: .82rem;font-weight:750;text-decoration:none}.card-empty a{background:var(--color-primary-dashboard);color:var(--color-white)}.dashboard-grid{display:grid;grid-template-columns:repeat(12,minmax(0,1fr));gap: var(--space-8)}.span-12{grid-column:span 12}.span-7{grid-column:span 7}.span-5{grid-column:span 5}.dash-card{padding: 21px}.card-header{margin-bottom: 17px}.card-header.between{display:flex;align-items:flex-start;justify-content:space-between;gap: var(--space-6)}.card-header h2{margin: 0;font-size: .94rem;font-weight: var(--font-weight-extrabold)}.period-tabs{display:flex;padding: 3px;border-radius: var(--radius-md);background:var(--color-surface-green-muted)}.period-tabs button,.metric-tabs button{border:0;background:transparent;color:var(--color-text-muted);cursor:pointer}.period-tabs button{padding: 5px 9px;border-radius: var(--radius-sm);font-size: .72rem}.period-tabs button.active{background:var(--color-white);color:var(--color-primary-dashboard);box-shadow: 0 2px 8px rgb(0 0 0 / 7%)}.weight-stats{display:flex;gap: 0;margin-bottom: var(--space-4)}.weight-stats>div{padding: 0 var(--space-9);border-left:1px solid #e5eee8}.weight-stats>div:first-child{padding-left: 0;border:0}.weight-stats span{display:block;color:var(--color-text-muted);font-size: .67rem}.weight-stats strong{font-size: 1.18rem}.weight-stats small{margin-left: 3px;color:var(--color-text-muted);font-size: .65rem}.line-chart{height:205px}.line-chart svg{width:100%;height:100%;overflow:visible}.chart-grid{stroke:rgba(45,138,94,.1);stroke-dasharray:3 4}.target-line{stroke:#9dc8b2;stroke-dasharray:6 4}.weight-line{fill:none;stroke:var(--color-primary-dashboard);stroke-width:3;stroke-linecap:round;stroke-linejoin:round}.weight-dot{fill:var(--color-primary-dashboard);stroke:var(--color-white);stroke-width:2}.line-chart text{fill:var(--color-text-muted);font-size: 9px}.line-chart text.weight-value{fill:#1f6e47;font-size: 9.5px;font-weight: var(--font-weight-bold)}.metric-tabs{display:flex;flex-wrap:wrap;gap: 5px}.metric-tabs button{padding: 5px var(--space-4);border:1px solid #dfe9e3;border-radius: var(--radius-sm);font-size: .68rem}.metric-tabs button.active{border-color:transparent;color:var(--color-white)}.bar-chart{display:flex;align-items:flex-end;gap: var(--space-4);height:185px;padding-top: 15px}.bar-column{display:flex;flex:1;height:100%;flex-direction:column;align-items:center}.bar-track{position:relative;width:100%;height:150px;border-radius: var(--radius-7) var(--radius-7) 2px 2px;background:#f2f7f4}.bar-stack{position:absolute;inset:0;display:flex;flex-direction:column;justify-content:flex-end}.bar-track i{position:relative;width:100%;transition: height .35s ease}.bar-fill{border-radius: var(--radius-7) var(--radius-7) 2px 2px}.bar-over{border-radius: var(--radius-7) var(--radius-7) 0 0;background:#e2574d}.target-mark{position:absolute;left:0;right:0;z-index:2;border-top:1px dashed #c0892f;pointer-events:none}.target-mark::after{content:'목표';position:absolute;right:1px;top:-11px;color:#bf842c;font-size: .52rem;font-weight: var(--font-weight-bold)}.bar-track i span{position:absolute;top:-15px;left:50%;color:#536b5f;font-size: .58rem;font-style:normal;white-space:nowrap;transform:translateX(-50%)}.bar-column small{margin-top: 7px;color:var(--color-text-muted);font-size: .62rem}.chart-footer{display:flex;justify-content:space-between;padding-top: 11px;border-top:1px solid var(--color-border-dashboard);color:var(--color-text-muted);font-size: .72rem}.chart-footer strong{color:#1a3828}.comparison-card{margin-top: 0}.reference-badge{padding: var(--space-3) 9px;border-radius: var(--radius-pill-compact);background:var(--color-surface-green-muted);color:var(--color-text-muted);font-size: .66rem}.comparison-grid{display:grid;grid-template-columns:repeat(2,1fr);gap: 19px 34px}.comparison-item>div:first-child{display:flex;justify-content:space-between;font-size: .74rem}.comparison-item>div:first-child span{color:var(--color-text-muted)}.achieve-frac{color:var(--color-primary-dashboard);font-size: .66rem;font-weight: var(--font-weight-bold)}.compare-row{display:flex;align-items:center;gap: var(--space-4);margin-top: 7px}.compare-row em{width:42px;color:var(--color-text-muted);font-size: .67rem;font-style:normal;text-align:right}.compare-row i{flex:1;height:18px;overflow:hidden;border-radius: var(--radius-pill-compact);background:var(--color-surface-green-muted)}.compare-row i b{display:block;height:100%;border-radius: inherit;background:var(--color-primary-dashboard)}.compare-row i b.group{background:#9dc8b2}.compare-row small{width:28px;color:var(--color-text-muted);font-size: .65rem}.comparison-item p{margin: var(--space-2) 0 0 50px;color:#9a7a36;font-size: .61rem}.comparison-note{margin: var(--space-9) 0 0;padding-top: 13px;border-top:1px solid var(--color-border-dashboard);color:var(--color-text-muted);font-size: .65rem}.comparison-empty{padding: var(--space-12);border-radius: var(--radius-lg);background:#f3f7f4;text-align:center}.comparison-empty span{font-weight:750}.comparison-empty p{margin: 5px 0 0;color:var(--color-text-muted);font-size: .75rem}.meals-card,.medication-card{margin-top: 0}.card-header a{color:var(--color-primary-dashboard);font-size: .72rem;font-weight: var(--font-weight-bold);text-decoration:none}.nutrition-strip{display:grid;grid-template-columns:repeat(4,1fr);gap: var(--space-4);padding: 13px;border-radius: var(--radius-lg);background:var(--color-surface-green-pale)}.nutrition-strip span{display:block;color:var(--color-text-muted);font-size: .62rem}.nutrition-strip strong{font-size: .82rem}.nutrition-strip small{color:var(--color-text-muted);font-size: .58rem}.meal-list{display:flex;flex-direction:column;gap: var(--space-3);margin-top: 13px}.meal-list article{overflow:hidden;border:1px solid #e2ebe5;border-radius: var(--radius-md)}.meal-list article>button{display:flex;width:100%;justify-content:space-between;padding: var(--space-5) var(--space-6);border:0;background:var(--color-white);color:#1a3828;cursor:pointer}.meal-list button span,.meal-list button b{font-size: .72rem}.meal-list button b{color:var(--color-text-muted)}.meal-items{padding: 9px var(--space-6);border-top:1px solid var(--color-border-dashboard);background:var(--color-surface-soft)}.meal-items>div{display:flex;align-items:center;justify-content:space-between;margin: 7px 0}.meal-items span{display:flex;flex-direction:column}.meal-items strong{font-size: .72rem}.meal-items small,.meal-items em,.meal-items p{color:var(--color-text-muted);font-size: .64rem;font-style:normal}.med-progress{display:grid;grid-template-columns:1fr auto;gap: 5px;color:var(--color-text-muted);font-size: .7rem}.med-progress>i{grid-column:1/-1;margin-top: 0}.med-list{margin-top: 13px}.med-list article{display:flex;align-items:center;gap: var(--space-5);padding: 9px;border-radius: var(--radius-md)}.med-check{display:grid;place-items:center;width:22px;height:22px;border:2px solid #d4e1d9;border-radius: var(--radius-round);background:var(--color-white);color:var(--color-white);cursor:pointer}.med-check.done{border-color:var(--color-primary-dashboard);background:var(--color-primary-dashboard)}.med-list article>div{display:flex;min-width:0;flex:1;flex-direction:column}.med-list article strong{font-size: .76rem}.med-list article strong.doneText{color:var(--color-text-dim);text-decoration:line-through}.med-list article small{color:var(--color-text-muted);font-size: .64rem}.complete-btn{padding: var(--space-3) 9px;border:0;border-radius: var(--radius-sm);background:var(--color-warning);color:var(--color-white);font-size: .66rem;cursor:pointer}.advice-card{display:flex;gap: 13px;margin: var(--space-8) 0;background:linear-gradient(140deg,#eef8f2,var(--color-white) 55%);border-color:rgba(45,138,94,.2)}.advice-icon{display:grid;place-items:center;width:40px;height:40px;flex:0 0 40px;border-radius: var(--radius-lg);background:var(--color-primary-dashboard);color:var(--color-white)}.advice-content{min-width:0;flex:1}.advice-content header{display:flex;align-items:center;flex-wrap:wrap;gap: 7px}.advice-content header h2{margin: 0;font-size: .94rem}.advice-content header span{padding: 3px 7px;border-radius: var(--radius-pill-compact);background:#dcefe4;color:var(--color-primary-dashboard);font-size: .65rem}.advice-content header p{width:100%;margin: 0;color:var(--color-text-muted);font-size: .72rem}.insight{margin-top: var(--space-7);padding: var(--space-7);border:1px solid rgba(45,138,94,.15);border-radius: var(--radius-11);background:var(--color-white)}.insight strong{font-size: .84rem}.insight div{display:flex;flex-wrap:wrap;gap: 5px;margin-top: 9px}.insight span{padding: var(--space-2) 7px;border-radius: var(--radius-7);background:var(--color-surface-green-muted);color:var(--color-text-muted);font-size: .64rem}.advice-content h3{margin: 13px 0 7px;color:var(--color-text-muted);font-size: .7rem}.advice-content ol{display:flex;flex-direction:column;gap: 7px;margin: 0;padding-left: var(--space-11)}.advice-content li{padding-left: 3px;font-size: .76rem}.advice-content li::marker{color:var(--color-primary-dashboard);font-weight: var(--font-weight-extrabold)}.ask-ai{display:inline-flex;align-items:center;gap: 5px;margin-top: var(--space-7);padding: var(--space-4) var(--space-6);border:0;border-radius: var(--radius-md);background:var(--color-primary-dashboard);color:var(--color-white);font-size: .7rem;font-weight: var(--font-weight-bold);cursor:pointer}.disclaimer{margin: var(--space-6) 0 0;color:var(--color-text-muted);font-size: .63rem}.card-empty{display:flex;min-height:210px;align-items:center;justify-content:center;flex-direction:column;text-align:center}.card-empty.compact{min-height:150px}.empty-icon{display:grid;place-items:center;width:45px;height:45px;border-radius: var(--radius-xl);background:var(--color-surface-green-muted);color:var(--color-text-muted)}.card-empty h3{margin: var(--space-5) 0 0;font-size: .84rem}.card-empty p{margin: 5px 0 var(--space-6);color:var(--color-text-muted);font-size: .72rem}.dashboard-error{max-width:480px;margin: 80px auto;padding: var(--space-16);border-radius: var(--radius-2xl);background:var(--color-white);text-align:center}.error-icon{display:grid;place-items:center;width:44px;height:44px;margin: 0 auto;border-radius: var(--radius-round);background:#fff0ed;color:var(--color-danger-soft);font-weight: var(--font-weight-black)}.dashboard-error h2{font-size: 1rem}.dashboard-error p{color:var(--color-text-muted);font-size: .8rem}.dashboard-error button{padding: var(--space-4) var(--space-7);border:0;border-radius: var(--radius-9);background:var(--color-primary-dashboard);color:var(--color-white)}.dashboard-loading{display:flex;flex-direction:column;gap: var(--space-9)}.skeleton{border-radius: var(--radius-xl);background:linear-gradient(90deg,#e8efeb 25%,#f5f8f6 37%,#e8efeb 63%);background-size:400% 100%;animation: shimmer 1.4s ease infinite}.sk-title{width:45%;height:48px}.sk-summary{height:145px}.sk-card{height:330px}.sk-card.short{height:240px}.content-enter{animation: contentIn .4s ease both}@keyframes shimmer{to{background-position:-100% 0}}@keyframes contentIn{from{opacity:0;transform:translateY(8px)}to{opacity:1;transform:none}}
.summary-card,.dash-card{transition: border-color .22s ease,box-shadow .22s ease,transform .22s ease}
@media(hover:hover){.summary-card:hover,.dash-card:hover{border-color:rgba(45,138,94,.3);box-shadow: 0 16px 36px rgb(32 70 50 / 11%)}.summary-card:hover{transform:translateY(-4px)}.dash-card:hover{animation-fill-mode:none;transform:translateY(-3px)}}
.summary-card>i b,.med-progress>i b,.compare-row i b{transform-origin:left center;animation: gaugeFillX .75s cubic-bezier(.22,.8,.3,1) both}.bar-track i{transform-origin:center bottom;animation: gaugeFillY .7s cubic-bezier(.22,.8,.3,1) both}.compare-row i b,.bar-track i{transition: width .45s ease,height .45s ease}@keyframes gaugeFillX{from{transform:scaleX(0)}to{transform:scaleX(1)}}@keyframes gaugeFillY{from{transform:scaleY(0)}to{transform:scaleY(1)}}
.advice-meta{margin: var(--space-4) 0 0;color:var(--color-text-muted);font-size: .64rem}.advice-buttons{display:flex;flex-wrap:wrap;gap: var(--space-4)}.ask-ai.secondary{border:1px solid #cfe4d7;background:var(--color-white);color:var(--color-primary-dashboard)}.ask-ai:disabled{cursor:not-allowed;opacity:.55}.advice-error{margin: 9px 0 0;color:#c64738;font-size: .7rem}
@media(max-width:980px){.summary-grid{grid-template-columns:repeat(2,1fr)}.span-7,.span-5{grid-column:span 12}.comparison-grid{grid-template-columns:1fr}}
@media(max-width:620px){.dashboard-page{padding: var(--space-10) var(--space-6) 60px}.summary-grid{grid-template-columns:1fr 1fr;gap: var(--space-4)}.summary-card{padding: 13px}.dashboard-grid{gap: var(--space-5)}.dash-card{padding: var(--space-8)}.card-header.between{flex-direction:column}.weight-stats>div{padding: 0 9px}.nutrition-strip{grid-template-columns:repeat(2,1fr)}.advice-card{flex-direction:column}.reference-badge{align-self:flex-start}}
@media(prefers-reduced-motion:reduce){.skeleton,.content-enter,.summary-card>i b,.med-progress>i b,.compare-row i b,.bar-track i{animation: none}.summary-card,.dash-card,.compare-row i b,.bar-track i{transition: none}.summary-card:hover,.dash-card:hover{transform:none}}
</style>
