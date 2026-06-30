// 한국인 영양소 섭취기준(KDRIs 2020) 기반 하루 영양 추천 계산.
// 백엔드 NutritionGoalService.computeAuto 와 동일한 로직을 미러링한다 (profile/edit 실시간 미리보기용).
// - 에너지: KDRIs 성인 에너지필요추정량(EER) 추정식 + 신체활동계수(PA)
// - 다량영양소: 에너지적정비율(AMDR, 탄 55~65% / 단 7~20% / 지 15~30%)
// - 건강 목표: 감량 -500kcal / 증량 +350kcal

const DEFAULT_CALORIES = 2000
const DEFAULT_SODIUM = 1500 // 나트륨 목표 기본값(KDRIs 충분섭취량 AI, 19~64세)
const DEFAULT_AGE = 30
const MIN_CALORIES = 1000
const DIET_DELTA = -500
const MUSCLE_DELTA = 350

function resolveAge(birthDate) {
  if (!birthDate || typeof birthDate !== 'string') return DEFAULT_AGE
  const parsed = new Date(birthDate.slice(0, 10))
  if (Number.isNaN(parsed.getTime())) return DEFAULT_AGE
  const now = new Date()
  let age = now.getFullYear() - parsed.getFullYear()
  const m = now.getMonth() - parsed.getMonth()
  if (m < 0 || (m === 0 && now.getDate() < parsed.getDate())) age -= 1
  return age > 0 ? age : DEFAULT_AGE
}

function activityCoefficient(gender, activityLevel) {
  const female = String(gender).toUpperCase() === 'FEMALE'
  switch (String(activityLevel || '').toUpperCase()) {
    case 'LOW': return 1.0                       // 비활동적
    case 'HIGH': return female ? 1.27 : 1.25     // 활동적
    case 'VERY_HIGH': return female ? 1.45 : 1.48 // 매우 활동적
    default: return female ? 1.12 : 1.11         // 저활동적 (보통/미설정)
  }
}

function applyGoal(eer, goal) {
  let calories = eer
  if (String(goal).toUpperCase() === 'DIET') calories = eer + DIET_DELTA
  else if (String(goal).toUpperCase() === 'MUSCLE') calories = eer + MUSCLE_DELTA
  return Math.max(MIN_CALORIES, calories)
}

function proteinPerKg(goal) {
  if (String(goal).toUpperCase() === 'DIET') return 1.2
  if (String(goal).toUpperCase() === 'MUSCLE') return 1.6
  return 1.0
}

const clamp = (v, lo, hi) => Math.max(lo, Math.min(hi, v))
const round = (v) => Math.round(v)

// KDRIs 나트륨 충분섭취량(AI) — 나이가 많을수록 낮다.
function sodiumTarget(age) {
  if (age >= 75) return 1100 // 75세 이상
  if (age >= 65) return 1300 // 65~74세
  return DEFAULT_SODIUM       // 19~64세 1500
}

function macroSplit(calories, weight, goal, age) {
  let proteinKcal = weight && weight > 0 ? proteinPerKg(goal) * weight * 4 : calories * 0.15
  proteinKcal = clamp(proteinKcal, calories * 0.07, calories * 0.20)

  let fatKcal = calories * 0.25
  let carbKcal = calories - proteinKcal - fatKcal
  const carbMin = calories * 0.55
  const carbMax = calories * 0.65
  if (carbKcal < carbMin) { fatKcal -= (carbMin - carbKcal); carbKcal = carbMin }
  else if (carbKcal > carbMax) { fatKcal += (carbKcal - carbMax); carbKcal = carbMax }

  return {
    calories: round(calories),
    carbohydrate: round(carbKcal / 4),
    protein: round(proteinKcal / 4),
    fat: round(fatKcal / 9),
    sodium: sodiumTarget(age),
  }
}

// profile: { height, weight, birthDate, gender, activityLevel, healthGoal }
// 반환: { calories, carbohydrate, protein, fat, sodium, hasBody }
export function computeNutritionGoal(profile = {}) {
  const height = Number(profile.height)
  const weight = Number(profile.weight)
  const goal = profile.healthGoal
  const age = resolveAge(profile.birthDate)

  if (!height || !weight || height <= 0 || weight <= 0) {
    return { ...macroSplit(applyGoal(DEFAULT_CALORIES, goal), null, goal, age), hasBody: false }
  }

  const heightM = height / 100
  const pa = activityCoefficient(profile.gender, profile.activityLevel)
  const eer = String(profile.gender).toUpperCase() === 'FEMALE'
    ? 354 - 6.91 * age + pa * (9.36 * weight + 726 * heightM)
    : 662 - 9.53 * age + pa * (15.91 * weight + 539.6 * heightM)

  return { ...macroSplit(applyGoal(eer, goal), weight, goal, age), hasBody: true }
}
