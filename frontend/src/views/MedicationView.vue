<template>
  <div class="med-page">
    <p v-if="!userId" class="message error">로그인 후 이용할 수 있습니다.</p>

    <div v-else class="med-layout">
      <section class="med-main">
        <header class="search-header">
          <h1>약품 검색</h1>
          <form class="search-form" @submit.prevent="handleSearch">
            <span class="search-icon">⌕</span>
            <input v-model.trim="keyword" type="text" placeholder="약 이름을 입력하세요" />
            <button v-if="keyword" type="button" class="clear-search" aria-label="검색어 지우기"
              @click="clearKeyword">×</button>
            <button type="submit" class="search-submit">검색</button>
          </form>
        </header>

        <section class="record-frame">
          <div class="shortcut-grid">
            <section class="shortcut-section">
              <div class="section-head">
                <h2><span class="head-icon">
                    <AppIcon name="clock" :size="16" />
                  </span>최근 기록</h2>
              </div>
              <div v-if="loadingRecent" class="recent-row">
                <div class="recent-card skeleton-card">
                  <span class="sk-media"></span>
                  <span class="sk-line sk-strong"></span>
                  <span class="sk-line sk-sub"></span>
                  <span class="sk-line sk-em"></span>
                </div>
              </div>
              <div v-else-if="recentMedications.length" class="recent-row fade-in">
                <div v-for="med in recentMedications" :key="'recent-' + med.id" class="recent-card"
                  @click="select(med)">
                  <button type="button" class="recent-del" aria-label="삭제"
                    @click.stop="removeRecentMedication(med.id)">×</button>
                  <span class="med-thumb small">
                    <img v-if="med.itemImage" :src="med.itemImage" alt="" />
                    <template v-else>{{ medInitial(med.itemName) }}</template>
                  </span>
                  <strong>{{ med.itemName }}</strong>
                  <span>{{ med.entpName || '제조사 정보 없음' }}</span>
                  <em v-if="med.dosage">{{ med.dosage }}</em>
                </div>
              </div>
              <p v-else class="empty-state compact">최근 기록이 없습니다.</p>
            </section>

            <section class="shortcut-section favorite-section">
              <div class="section-head">
                <h2><span class="head-icon">
                    <AppIcon name="star" :size="16" />
                  </span>즐겨찾기</h2>
              </div>
              <div v-if="loadingMyMeds" class="favorite-grid">
                <span class="favorite-pill skeleton-pill" style="width: 110px"></span>
              </div>
              <div v-else-if="myMedications.length" class="favorite-grid fade-in">
                <span v-for="med in myMedications" :key="'freq-' + med.userMedicationId" class="favorite-pill">
                  <button type="button" class="favorite-main" @click="select(med)">{{ med.itemName }}</button>
                  <button type="button" class="favorite-del" aria-label="삭제"
                    @click="removeMyMedication(med.userMedicationId)">×</button>
                </span>
              </div>
              <p v-else class="empty-state compact">등록한 약이 없습니다.</p>
            </section>
          </div>

          <section class="results-panel">
            <div class="results-title">
              <h2>검색 결과 <span>({{ searchResult?.totalCount || 0 }})</span></h2>
            </div>
            <p v-if="searchError" class="message error">{{ searchError }}</p>

            <ul v-if="searchResult" class="result-list">
              <li v-for="item in searchItems" :key="item.itemSeq"
                :class="['result-item', { selected: selected && selected.itemSeq === item.itemSeq }]"
                @click="select(item)">
                <span class="med-thumb">
                  <img v-if="item.itemImage" :src="item.itemImage" alt="" />
                  <template v-else>{{ medInitial(item.itemName) }}</template>
                </span>
                <div class="result-info">
                  <div class="result-name-row">
                    <strong class="result-name">{{ item.itemName }}</strong>
                  </div>
                  <p class="result-meta">{{ item.entpName || '제조사 정보 없음' }}</p>
                </div>
                <p class="result-effect">{{ shortText(item.efcyQesitm) || '효능 정보가 없습니다.' }}</p>
                <div class="warning-chips">
                  <span v-if="plain(item.atpnWarnQesitm) || plain(item.atpnQesitm)" class="warn">주의</span>
                  <span v-if="plain(item.intrcQesitm)" class="info">상호작용</span>
                  <span v-if="!plain(item.atpnWarnQesitm) && !plain(item.atpnQesitm) && !plain(item.intrcQesitm)"
                    class="safe">정보확인</span>
                </div>
                <button type="button" class="icon-add" aria-label="선택" @click.stop="select(item)">
                  <AppIcon name="plus" :size="18" :stroke-width="2.5" />
                </button>
              </li>
              <li v-if="!searchItems.length" class="result-empty">검색 결과가 없습니다.</li>
            </ul>
            <p v-else class="empty-state">검색어를 입력하면 약품 목록이 여기에 표시됩니다.</p>

            <nav v-if="totalPages > 1" class="pagination">
              <button type="button" :disabled="page <= 1" @click="goPage(page - 1)">‹</button>
              <button v-for="p in pageNumbers" :key="p" type="button" :class="{ active: p === page }"
                @click="goPage(p)">
                {{ p }}
              </button>
              <button type="button" :disabled="page >= totalPages" @click="goPage(page + 1)">›</button>
            </nav>
          </section>
        </section>
      </section>

      <aside class="med-side">
        <section class="detail-panel">
          <div class="detail-panel-head">
            <h2>선택한 약품</h2>
            <button v-if="selected" type="button" :class="['fav-btn', { active: selectedMyMedication }]"
              :disabled="adding" @click="toggleMyMedication">
              {{ selectedMyMedication ? '★' : '☆' }} 자주 복용
            </button>
          </div>

          <template v-if="selected">
            <div class="selected-overview">
              <span class="med-thumb large">
                <img v-if="selected.itemImage" :src="selected.itemImage" alt="" />
                <template v-else>{{ medInitial(selected.itemName) }}</template>
              </span>
              <div>
                <strong class="detail-name">{{ selected.itemName }}</strong>
                <p>{{ selected.entpName || '제조사 정보 없음' }}</p>
              </div>
            </div>

            <div class="detail-sections">
              <article v-for="f in detailFields" :key="f.key" class="detail-item">
                <h3>
                  <span :class="['detail-icon', f.tone]">
                    <AppIcon :name="f.icon" :size="13" :stroke-width="2.5" />
                  </span>
                  {{ f.label }}
                </h3>
                <p>{{ plain(selected[f.key]) || '정보가 없습니다.' }}</p>
              </article>
            </div>

            <div class="direct-add">
              <div class="date-field">
                <span>추가 날짜</span>
                <AppDatePicker v-model="targetDate" max="9999-12-31" aria-label="복약 기록 추가 날짜 선택" />
              </div>
              <div class="direct-time-grid">
                <button v-for="t in DIRECT_TIMES" :key="t.value" type="button"
                  :class="['direct-time-option', { active: directTime === t.value }]" @click="directTime = t.value">
                  <span>{{ t.icon }}</span>{{ t.label }}
                </button>
              </div>
              <div class="direct-row">
                <input v-model.trim="directDosage" class="direct-input" type="text" placeholder="복용량 예: 1정" />
                <button type="button" class="direct-btn" :disabled="addingDirect" @click="addDirectMedication">＋
                  추가</button>
              </div>
              <label class="direct-memo">
                <span>메모</span>
                <input v-model.trim="directMemo" type="text" placeholder="예: 식후 30분, 두통 때문에 복용" />
              </label>
              <p v-if="directError" class="message error">{{ directError }}</p>
            </div>

            <div class="schedule-summary">
              <span class="side-label">정기 복용 등록</span>
              <p class="schedule-help">복용량, 기간, 반복 시간은 등록 창에서 작성합니다.</p>
            </div>

            <p v-if="addError" class="message error">{{ addError }}</p>
            <button type="button" class="register-btn" :disabled="adding" @click="openScheduleForSelected">
              ＋ 정기 복용 등록
            </button>
          </template>

          <p v-else class="empty-state side-empty">왼쪽에서 약품을 선택하세요.</p>
        </section>
      </aside>
    </div>

    <div v-if="scheduleModal.open" class="modal-backdrop" @click.self="closeScheduleModal">
      <section class="modal">
        <header class="modal-head">
          <div>
            <p class="eyebrow">SCHEDULE</p>
            <h2>{{ scheduleModal.title }}</h2>
            <span>{{ scheduleModal.medicationName }}</span>
          </div>
          <button type="button" class="close-btn" @click="closeScheduleModal" aria-label="닫기">×</button>
        </header>

        <div class="schedule-form">
          <div class="field">
            <span>시작일</span>
            <AppDatePicker v-model="scheduleForm.startDate" max="9999-12-31" aria-label="정기 복약 시작일 선택" />
          </div>
          <div class="field">
            <span>종료일</span>
            <AppDatePicker v-model="scheduleForm.endDate" max="9999-12-31" aria-label="정기 복약 종료일 선택" />
          </div>
          <label class="field">
            <span>복용 간격</span>
            <input v-model.number="scheduleForm.intervalDays" type="number" min="1" step="1" />
          </label>
          <label class="field">
            <span>복용량</span>
            <input v-model.trim="scheduleForm.dosage" type="text" placeholder="예: 1정" />
          </label>
          <label class="field wide">
            <span>메모</span>
            <input v-model.trim="scheduleForm.memo" type="text" placeholder="메모 선택" />
          </label>
          <div class="field wide">
            <span>복용 시간</span>
            <div class="time-chips">
              <button v-for="t in DOSE_TIMES" :key="t.value" type="button"
                :class="['time-chip', { active: scheduleForm.doseTimes.includes(t.value) }]"
                @click="toggleScheduleTime(t.value)">
                {{ t.label }}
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
import {
  deleteUserMedication,
  getMedicationDetail,
  getUserMedications,
  registerUserMedication,
  searchMedications,
  updateMedicationSchedule,
} from '../api/medicationApi.js'
import { addDietMedication, deleteRecentMedication, getRecentMedications, recordRecentMedication } from '../api/dietApi.js'

const DOSE_TIMES = [
  { value: 'MORNING', label: '아침' },
  { value: 'LUNCH', label: '점심' },
  { value: 'DINNER', label: '저녁' },
  { value: 'BEDTIME', label: '취침 전' },
]
const DIRECT_TIMES = [
  { value: 'morning', label: '아침', icon: '☼' },
  { value: 'lunch', label: '점심', icon: '☀' },
  { value: 'evening', label: '저녁', icon: '☾' },
  { value: 'bedtime', label: '취침 전', icon: '♧' },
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
const myMeds = ref([])
const recentMeds = ref([])
const loadingRecent = ref(true)
const loadingMyMeds = ref(true)

const adding = ref(false)
const savingSchedule = ref(false)
const searchError = ref('')
const listError = ref('')
const addError = ref('')
const scheduleError = ref('')
const addingDirect = ref(false)
const directTime = ref('morning')
const directDosage = ref('1정')
const directMemo = ref('')
const directError = ref('')

// 등록 성공 알림창
const notice = reactive({ open: false, title: '', message: '' })
function showNotice(title, message = '') {
  notice.title = title
  notice.message = message
  notice.open = true
}

const addForm = reactive({ dosage: '', memo: '' })
const scheduleModal = reactive({
  open: false,
  mode: 'create',
  userMedicationId: null,
  medication: null,
  title: '',
  medicationName: '',
})
const scheduleForm = reactive({
  startDate: today(),
  endDate: today(),
  intervalDays: 1,
  doseTimes: ['MORNING'],
  dosage: '',
  memo: '',
})

const searchItems = computed(() => searchResult.value?.items || [])
const myMedications = computed(() => (myMeds.value || []).filter((med) => med.favorite === true))
const recentMedications = computed(() => recentMeds.value || [])
const selectedMyMedication = computed(() => {
  if (!selected.value?.itemSeq) return null
  return myMedications.value.find((med) => String(med.itemSeq) === String(selected.value.itemSeq)) || null
})
const totalPages = computed(() => Math.max(1, Math.ceil((searchResult.value?.totalCount || 0) / pageSize)))
const pageNumbers = computed(() => {
  const start = Math.max(1, page.value - 2)
  const end = Math.min(totalPages.value, start + 4)
  const nums = []
  for (let i = start; i <= end; i += 1) nums.push(i)
  return nums
})

const detailFields = [
  { key: 'efcyQesitm', label: '효능', tone: 'green', icon: 'activity' },
  { key: 'useMethodQesitm', label: '복용 방법', tone: 'blue', icon: 'list' },
  { key: 'atpnQesitm', label: '주의사항', tone: 'red', icon: 'alert-triangle' },
  { key: 'intrcQesitm', label: '상호작용', tone: 'purple', icon: 'arrow-left-right' },
]

onMounted(() => {
  if (userId.value) { loadMyMedications(); loadRecentMedications() }
  else {
    loadingRecent.value = false
    loadingMyMeds.value = false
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
    const { data } = await searchMedications(keyword.value, page.value, pageSize)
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
  selected.value = item
  resetAddForm()
  try {
    const { data } = await getMedicationDetail(item.itemSeq)
    if (data) selected.value = data
  } catch {
    // 검색 결과만으로도 등록은 가능하게 둡니다.
  }
}

async function toggleMyMedication() {
  if (!userId.value || !selected.value) return
  adding.value = true
  addError.value = ''
  try {
    if (selectedMyMedication.value?.userMedicationId) {
      await deleteUserMedication(userId.value, selectedMyMedication.value.userMedicationId)
    } else {
      await registerUserMedication(userId.value, {
        medication: selected.value,
        dosage: addForm.dosage,
        memo: addForm.memo,
        favorite: true,
      })
      resetAddForm()
    }
    await loadMyMedications()
  } catch (error) {
    addError.value = extractError(error)
  } finally {
    adding.value = false
  }
}

async function addDirectMedication() {
  if (!userId.value || !selected.value) return
  addingDirect.value = true
  directError.value = ''
  try {
    await addDietMedication(userId.value, {
      date: targetDate.value,
      itemSeq: selected.value.itemSeq,
      time: directTime.value,
      dosage: directDosage.value,
      memo: directMemo.value,
    })
    showNotice('복약 기록에 추가했습니다', `${targetDate.value} 복약 기록에 추가했습니다.`)
    directDosage.value = '1정'
    directMemo.value = ''
    await loadRecentMedications()
  } catch (error) {
    directError.value = extractError(error)
  } finally {
    addingDirect.value = false
  }
}

async function loadMyMedications() {
  if (!userId.value) return
  listError.value = ''
  const started = Date.now()
  try {
    const { data } = await getUserMedications(userId.value)
    myMeds.value = data?.items || []
  } catch (error) {
    listError.value = extractError(error)
  } finally {
    if (loadingMyMeds.value) {
      await holdMinLoading(started)
      loadingMyMeds.value = false
    }
  }
}

async function removeMyMedication(userMedicationId) {
  if (!userId.value) return
  listError.value = ''
  try {
    await deleteUserMedication(userId.value, userMedicationId)
    await loadMyMedications()
  } catch (error) {
    listError.value = extractError(error)
  }
}

function openScheduleForSelected() {
  if (!selected.value) return
  scheduleModal.open = true
  scheduleModal.mode = 'create'
  scheduleModal.userMedicationId = null
  scheduleModal.medication = selected.value
  scheduleModal.title = '정기 복용 등록'
  scheduleModal.medicationName = selected.value.itemName
  fillScheduleForm({ dosage: addForm.dosage || '1정', memo: addForm.memo })
}

function closeScheduleModal() {
  scheduleModal.open = false
  scheduleError.value = ''
}

function fillScheduleForm(source = {}) {
  scheduleForm.startDate = source.startDate || today()
  scheduleForm.endDate = source.endDate || today()
  scheduleForm.intervalDays = source.intervalDays || 1
  scheduleForm.doseTimes = source.doseTimes?.length ? [...source.doseTimes] : ['MORNING']
  scheduleForm.dosage = source.dosage || ''
  scheduleForm.memo = source.memo || ''
}

function toggleScheduleTime(value) {
  const index = scheduleForm.doseTimes.indexOf(value)
  if (index === -1) scheduleForm.doseTimes.push(value)
  else scheduleForm.doseTimes.splice(index, 1)
}

async function saveSchedule() {
  if (!userId.value) return
  if (!scheduleForm.startDate || !scheduleForm.intervalDays || !scheduleForm.doseTimes.length) {
    scheduleError.value = '시작일, 복용 간격, 복용 시간을 입력하세요.'
    return
  }

  savingSchedule.value = true
  scheduleError.value = ''
  const payload = {
    startDate: scheduleForm.startDate,
    endDate: scheduleForm.endDate || null,
    intervalDays: Number(scheduleForm.intervalDays),
    doseTimes: [...scheduleForm.doseTimes],
    dosage: scheduleForm.dosage,
    memo: scheduleForm.memo,
  }

  const isCreate = scheduleModal.mode === 'create'
  try {
    if (isCreate) {
      await registerUserMedication(userId.value, {
        medication: scheduleModal.medication,
        ...payload,
      })
    } else {
      await updateMedicationSchedule(userId.value, scheduleModal.userMedicationId, payload)
    }
    // 정기 복용 등록도 최근기록에 남긴다(복용량 그대로).
    if (scheduleModal.medication?.itemSeq) {
      await recordRecentMedication(userId.value, {
        itemSeq: scheduleModal.medication.itemSeq,
        dosage: scheduleForm.dosage || '',
      })
    }
    await loadMyMedications()
    await loadRecentMedications()
    closeScheduleModal()
    showNotice(
      isCreate ? '정기 복용으로 등록했습니다' : '정기 복용을 수정했습니다',
      `${payload.startDate}부터 ${payload.intervalDays}일마다 복용으로 설정했습니다.`
    )
  } catch (error) {
    scheduleError.value = extractError(error)
  } finally {
    savingSchedule.value = false
  }
}

function resetAddForm() {
  addForm.dosage = ''
  addForm.memo = ''
}

function plain(text) {
  return (text || '').replace(/\s+/g, ' ').trim()
}

function shortText(text, max = 42) {
  const normalized = plain(text)
  if (!normalized) return ''
  return normalized.length > max ? normalized.slice(0, max) + '...' : normalized
}

function medInitial(name) {
  return (name || '약').trim().slice(0, 1)
}

// 최근 사용 약: DB(recent_medications)에서 조회.
async function loadRecentMedications() {
  if (!userId.value) return
  const started = Date.now()
  try {
    const { data } = await getRecentMedications(userId.value, 8)
    recentMeds.value = data || []
  } catch {
    recentMeds.value = []
  } finally {
    if (loadingRecent.value) {
      await holdMinLoading(started)
      loadingRecent.value = false
    }
  }
}

// 최근 기록에서 X — 서버에서 행 id 기준 영구 삭제. 낙관적으로 화면에서 먼저 제거.
async function removeRecentMedication(id) {
  if (!userId.value) return
  recentMeds.value = recentMeds.value.filter((item) => item.id !== id)
  try {
    await deleteRecentMedication(userId.value, id)
  } catch {
    await loadRecentMedications()
  }
}

function today() {
  const d = new Date()
  const offset = d.getTimezoneOffset() * 60000
  return new Date(d - offset).toISOString().slice(0, 10)
}

function validDate(value) {
  return typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value)
}

function extractError(error) {
  return error.response?.data?.message || error.response?.data?.error || error.message || 'API 호출에 실패했습니다.'
}
</script>

<style scoped>
.med-page {
  max-width: 1180px;
  margin: 1.4rem auto;
  padding: 0 1rem;
  color: var(--color-text);
  font-size: 0.86rem;
}





.search-form {
  display: flex;
  gap: 0.4rem;
}

.search-form input,
.field input {
  min-width: 0;
  padding: 0.55rem 0.7rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-7);
  font-size: 0.86rem;
}

.search-form input {
  flex: 1;
}

.btn,
.mini-btn,
.time-chip {
  border: none;
  border-radius: var(--radius-7);
  font-weight: var(--font-weight-bold);
  cursor: pointer;
}

.btn.primary {
  padding: 0.55rem 1rem;
  background: var(--color-primary);
  color: var(--color-white);
}

.btn.secondary {
  padding: 0.55rem 1rem;
  background: var(--color-surface-green);
  color: var(--color-primary);
}

.btn.block {
  width: 100%;
  padding: 0.65rem;
}

.btn+.btn {
  margin-top: 0.45rem;
}

.btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}






.data-table tr.selected {
  background: var(--color-surface-green);
}










.icon-add,
.icon-del {
  width: 1.7rem;
  height: 1.7rem;
  border: none;
  border-radius: var(--radius-7);
  background: var(--color-surface-green);
  color: var(--color-primary);
  font-size: 1rem;
  line-height: 1;
  cursor: pointer;
}






.pagination {
  display: flex;
  justify-content: center;
  gap: 0.25rem;
  margin-top: 0.8rem;
}

.pagination button {
  min-width: 1.8rem;
  height: 1.8rem;
  padding: 0 0.4rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-7);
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




.detail-image.placeholder {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: var(--color-primary);
  font-weight: var(--font-weight-extrabold);
}

.detail-name {
  display: block;
  font-size: 0.96rem;
  overflow-wrap: anywhere;
}


.detail-sections {
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
  margin-bottom: 1rem;
}

.detail-item h3 {
  display: flex;
  align-items: center;
  gap: 0.35rem;
  margin: 0 0 0.2rem;
  font-size: 0.83rem;
}


.dot.green {
  background: var(--color-primary);
}

.dot.blue {
  background: #2f6fb0;
}

.dot.red {
  background: #d9534f;
}

.dot.purple {
  background: #8e6fc4;
}

.detail-item p {
  margin: 0;
  color: #43514d;
  font-size: 0.8rem;
  line-height: 1.5;
  max-height: 4.5em;
  overflow-y: auto;
}


.field {
  display: flex;
  flex-direction: column;
  gap: 0.3rem;
}

.field>span {
  color: var(--color-text-green-muted);
  font-size: 0.78rem;
  font-weight: var(--font-weight-semibold);
}

.side-empty {
  padding: 2rem 0.5rem;
}

.modal-backdrop {
  position: fixed;
  inset: 0;
  z-index: 30;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1rem;
  background: rgb(22 31 26 / 46%);
}

.modal {
  width: min(560px, 100%);
  max-height: 86vh;
  overflow: auto;
  padding: 1rem;
  background: var(--color-white);
  border-radius: var(--radius-sm);
}

.modal-head {
  display: flex;
  justify-content: space-between;
  gap: 1rem;
  padding-bottom: 0.8rem;
  border-bottom: 1px solid var(--color-surface-mint);
}

.eyebrow {
  margin: 0 0 0.18rem;
  color: var(--color-primary);
  font-size: 0.72rem;
  font-weight: var(--font-weight-extrabold);
}

.modal-head h2 {
  margin: 0;
  font-size: 1.05rem;
}

.modal-head span {
  display: inline-block;
  margin-top: 0.25rem;
  color: var(--color-text-secondary);
}

.close-btn {
  width: 1.8rem;
  height: 1.8rem;
  border: none;
  border-radius: var(--radius-7);
  background: #f1f6f3;
  color: var(--color-primary);
  font-size: 1.1rem;
  cursor: pointer;
}

.schedule-form {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.7rem;
  margin-top: 0.9rem;
}

.field.wide {
  grid-column: 1 / -1;
}

.time-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
}

.time-chip {
  padding: 0.38rem 0.65rem;
  border: 1px solid var(--color-border);
  background: var(--color-white);
  color: var(--color-text-green-muted);
  font-size: 0.78rem;
}

.time-chip.active {
  border-color: var(--color-primary);
  background: var(--color-primary);
  color: var(--color-white);
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 0.45rem;
  margin-top: 1rem;
}

.message {
  margin: 0.6rem 0 0;
  font-size: 0.82rem;
  color: var(--color-text-soft);
}

.message.error {
  color: var(--color-danger);
}

@media (max-width: 900px) {

}

@media (max-width: 560px) {
  .schedule-form {
    grid-template-columns: 1fr;
  }
}

/* Medication quick-register redesign */
.med-page {
  max-width: 1380px;
  margin: 0 auto;
  padding: 1.7rem 1.8rem 1.9rem;
  color: var(--color-text-strong);
  font-size: 0.92rem;
}

.med-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 420px;
  gap: 1.7rem;
  align-items: stretch;
  height: calc(100vh - 66px - 3rem);
  overflow: hidden;
}

.med-main {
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
  gap: 0;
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
.detail-panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
}

.section-head {
  margin-bottom: 0.9rem;
}

.section-head h2,
.results-title h2,
.detail-panel-head h2 {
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
  max-height: 290px;
  overflow-y: auto;
  padding-right: 0.2rem;
}

.recent-card {
  position: relative;
  display: grid;
  gap: 0.18rem;
  min-width: 0;
  min-height: 142px;
  padding: 0.7rem;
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

.recent-card span:not(.med-thumb) {
  color: #68787f;
  font-size: 0.76rem;
}

.recent-card em {
  color: var(--color-text-strong);
  font-size: 0.76rem;
  font-style: normal;
  font-weight: var(--font-weight-extrabold);
  line-height: 1.35;
}

.med-thumb {
  display: inline-flex;
  box-sizing: border-box;
  position: relative;
  overflow: hidden;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 94px;
  height: auto;
  aspect-ratio: 2 / 1;
  border: 1px solid #dfe8e7;
  border-radius: var(--radius-sm);
  background:
    radial-gradient(circle at 35% 30%, rgb(0 143 138 / 18%), transparent 30%),
    linear-gradient(135deg, #f4fbfb 0%, #edf4f6 100%);
  color: var(--color-accent);
  font-size: 1.7rem;
  font-weight: var(--font-weight-black);
}

.med-thumb.small {
  width: 100%;
  height: auto;
  aspect-ratio: 2 / 1;
  margin-bottom: 0.2rem;
  font-size: 1.25rem;
}

.med-thumb.large {
  width: 160px;
  height: auto;
  aspect-ratio: 2 / 1;
  border: 0;
  border-radius: 0;
  background: none;
  font-size: 2.6rem;
  overflow: hidden;
}

.med-thumb.large img {
  display: block;
  object-fit: cover;
  border-radius: 0;
}

.med-thumb img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: contain;
  border-radius: inherit;
}

.favorite-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  align-content: start;
  gap: 0.6rem;
  max-height: 290px;
  overflow-y: auto;
  padding-right: 0.2rem;
}

/* 로딩 스켈레톤 + 페이드인 */
.fade-in {
  animation: medFadeIn 0.4s ease both;
}

@keyframes medFadeIn {
  from {
    opacity: 0;
    transform: translateY(8px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.skeleton-card {
  pointer-events: none;
}

.skeleton-card .sk-line,
.skeleton-card .sk-media,
.skeleton-pill {
  display: block;
  border-radius: var(--radius-xs);
  background: linear-gradient(90deg, var(--color-surface-neutral) 25%, var(--color-surface-subtle) 37%, var(--color-surface-neutral) 63%);
  background-size: 400% 100%;
  animation: medShimmer 1.4s ease infinite;
}

.skeleton-card .sk-media {
  width: 100%;
  aspect-ratio: 2 / 1;
  border-radius: var(--radius-sm);
}

.skeleton-card .sk-line { height: 10px; }
.sk-strong { width: 70%; height: 12px; }
.sk-sub { width: 52%; }
.sk-em { width: 38%; }

.skeleton-pill {
  height: 32px;
  border-radius: var(--radius-pill);
  pointer-events: none;
}

@keyframes medShimmer {
  0% {
    background-position: 100% 0;
  }

  100% {
    background-position: -100% 0;
  }
}

@media (prefers-reduced-motion: reduce) {
  .fade-in,
  .skeleton-card .sk-line,
  .skeleton-card .sk-media,
  .skeleton-pill {
    animation: none;
  }
}

.recent-row,
.favorite-grid,
.med-main,
.med-side {
  scrollbar-width: none;
  -ms-overflow-style: none;
}

.recent-row::-webkit-scrollbar,
.favorite-grid::-webkit-scrollbar,
.med-main::-webkit-scrollbar,
.med-side::-webkit-scrollbar {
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
  padding: 0.45rem 0.4rem 0.45rem 0.85rem;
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

.direct-add {
  margin-bottom: 1.2rem;
}


.date-field {
  display: block;
  margin: 0 0 0.7rem;
}

.date-field span {
  display: block;
  margin-bottom: 0.35rem;
  color: var(--color-text-cool);
  font-size: 0.8rem;
  font-weight: var(--font-weight-extrabold);
}

.date-field input {
  width: 100%;
  min-height: 42px;
  padding: 0 0.7rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-white);
  color: var(--color-ink-soft);
  font-size: 0.86rem;
  font-weight: var(--font-weight-bold);
  cursor: pointer;
}

.date-field input:focus {
  border-color: var(--color-accent);
  outline: none;
}

.direct-time-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 0.55rem;
  margin-bottom: 0.75rem;
}

.direct-time-option {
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

.direct-time-option span {
  color: var(--color-text-slate);
  font-size: 1.4rem;
}

.direct-time-option.active {
  border-color: var(--color-accent);
  background: var(--color-accent);
  color: var(--color-white);
  box-shadow: 0 10px 18px rgb(0 143 138 / 18%);
}

.direct-time-option.active span {
  color: var(--color-white);
}

.direct-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 0.5rem;
  margin-top: 0.1rem;
}

.direct-input,
.direct-memo input {
  min-width: 0;
  padding: 0.6rem 0.7rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background: var(--color-white);
  font-size: 0.86rem;
}

.direct-btn {
  flex-shrink: 0;
  padding: 0.6rem 1.1rem;
  border: 0;
  border-radius: var(--radius-md);
  background: var(--color-accent);
  color: var(--color-white);
  font-weight: var(--font-weight-extrabold);
  cursor: pointer;
}

.direct-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.direct-memo {
  display: block;
  margin-top: 0.65rem;
}

.direct-memo span {
  display: block;
  margin-bottom: 0.35rem;
  color: var(--color-text-cool);
  font-size: 0.8rem;
  font-weight: var(--font-weight-extrabold);
}

.direct-memo input {
  width: 100%;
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
  grid-template-columns: 104px minmax(170px, 1fr) minmax(210px, 280px) minmax(120px, 150px) 42px;
  gap: 0.9rem;
  align-items: center;
  min-height: 112px;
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

.result-info {
  min-width: 0;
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


.result-meta,
.result-effect {
  margin: 0.3rem 0 0;
  color: var(--color-text-cool);
  font-size: 0.82rem;
}

.result-effect {
  display: -webkit-box;
  margin: 0;
  line-height: 1.45;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.warning-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
}

.warning-chips span {
  padding: 0.28rem 0.55rem;
  border-radius: var(--radius-pill);
  font-size: 0.74rem;
  font-weight: var(--font-weight-extrabold);
}

.warning-chips .warn {
  background: #fff0ec;
  color: #d25b43;
}

.warning-chips .info {
  background: #eef4ff;
  color: #2f6fb0;
}

.warning-chips .safe {
  background: #eef8f3;
  color: var(--color-primary);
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

.med-side {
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

.detail-panel-head {
  margin-bottom: 1.2rem;
}

.selected-overview {
  display: grid;
  grid-template-columns: 160px minmax(0, 1fr);
  gap: 0.85rem;
  align-items: center;
  margin-bottom: 1.4rem;
}

.detail-name {
  display: block;
  color: #101820;
  font-size: 1.32rem;
  line-height: 1.28;
  overflow-wrap: anywhere;
}

.selected-overview p {
  margin: 0.65rem 0 0;
  color: var(--color-text-cool);
  line-height: 1.6;
}

.detail-sections {
  display: grid;
  gap: 0.65rem;
  margin-bottom: 1.35rem;
}

.detail-item {
  padding: 0.8rem 0.9rem;
  border: 1px solid var(--color-surface-cool);
  border-radius: var(--radius-sm);
  background: var(--color-white);
}

.detail-item h3 {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  margin: 0 0 0.4rem;
  color: var(--color-text-strong);
  font-size: 0.86rem;
}

.detail-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: var(--radius-round);
  color: var(--color-white);
  font-size: 0.76rem;
  font-weight: var(--font-weight-black);
}

.detail-icon.green {
  background: #1fa56d;
}

.detail-icon.blue {
  background: #2f6fb0;
}

.detail-icon.red {
  background: #e15d44;
}

.detail-icon.purple {
  background: #6d72c3;
}

.detail-item p {
  margin: 0;
  color: #43535b;
  font-size: 0.8rem;
  line-height: 1.55;
  max-height: 4.65em;
  overflow-y: auto;
}

.schedule-summary {
  margin-bottom: 1rem;
  padding-top: 1rem;
  border-top: 1px solid var(--color-surface-cool);
}

.schedule-help {
  margin: -0.2rem 0 0;
  color: #6d7a80;
  font-size: 0.82rem;
  line-height: 1.55;
}

.side-label,
.memo-field span {
  display: block;
  margin-bottom: 0.7rem;
  color: var(--color-ink);
  font-size: 0.95rem;
  font-weight: var(--font-weight-extrabold);
}





.register-btn {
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

.register-btn:disabled,
.search-submit:disabled {
  opacity: 0.55;
  cursor: not-allowed;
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

@media (max-width: 1180px) {

  .med-layout,
  .shortcut-grid {
    grid-template-columns: 1fr;
  }

  .med-layout {
    height: auto;
    overflow: visible;
  }

  .med-main,
  .med-side {
    overflow: visible;
  }

  .favorite-section {
    padding-left: 0;
    border-left: 0;
  }

  .med-side {
    position: static;
  }
}

@media (max-width: 860px) {
  .med-page {
    padding: 1rem;
  }

  .search-header {
    grid-template-columns: 1fr;
  }

  .quick-actions,
  .recent-row {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }


  .result-item {
    grid-template-columns: 76px minmax(0, 1fr) 42px;
  }

  .result-item .med-thumb {
    width: 68px;
    height: auto;
    aspect-ratio: 2 / 1;
  }

  .result-effect,
  .warning-chips {
    grid-column: 2 / 3;
  }

  .icon-add {
    grid-column: 3;
    grid-row: 1;
  }

  .selected-overview {
    grid-template-columns: 1fr;
  }

  .med-thumb.large {
    width: 100%;
    height: auto;
    aspect-ratio: 2 / 1;
  }

  .direct-time-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .direct-row {
    grid-template-columns: 1fr;
  }
}

/* Density pass: make quick sections feel like one surface */
.med-page {
  padding-top: 1.25rem;
}

.med-layout {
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
  max-height: 210px;
}

.recent-card {
  min-height: 118px;
  padding: 0.6rem;
  box-shadow: none;
}

.med-thumb.small {
  height: auto;
  aspect-ratio: 2 / 1;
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
.med-page {
  font-size: 0.95rem;
}

.med-layout {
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
.detail-panel-head h2 {
  font-size: 1rem;
}

.recent-card {
  min-height: 108px;
  padding: 0.55rem;
}

.recent-card strong {
  font-size: 0.9rem;
}

.recent-card span:not(.med-thumb) {
  font-size: 0.8rem;
}

.recent-card em {
  font-size: 0.8rem;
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
  grid-template-columns: 86px minmax(135px, 1fr) minmax(170px, 230px) minmax(96px, 124px) 40px;
  gap: 0.64rem;
  min-height: 94px;
  padding: 0.62rem 0.65rem;
}

.result-item .med-thumb {
  width: 74px;
  height: auto;
  aspect-ratio: 2 / 1;
}

.result-name {
  font-size: 1.02rem;
}

.result-meta,
.result-effect {
  font-size: 0.86rem;
}

.result-meta {
  margin-top: 0.22rem;
}

.result-effect {
  line-height: 1.42;
}

.warning-chips span {
  min-height: 24px;
  padding: 0 0.48rem;
  font-size: 0.76rem;
}

.icon-add {
  width: 2rem;
  height: 2rem;
}

.detail-panel {
  padding: 1rem;
}

.detail-panel-head {
  margin-bottom: 1rem;
}

.fav-btn {
  padding: 0.34rem 0.68rem;
  font-size: 0.82rem;
}

.selected-overview,
.direct-add,
.schedule-summary {
  margin-bottom: 1rem;
}


.selected-overview p,
.side-label,
.target-date,
.schedule-help,
.direct-input {
  font-size: 0.86rem;
}

.direct-time-option {
  min-height: 74px;
  font-size: 0.86rem;
}

.direct-row {
  gap: 0.42rem;
}

.direct-btn {
  padding: 0 0.65rem;
  font-size: 0.84rem;
}

.register-btn {
  min-height: 50px;
  font-size: 0.96rem;
}

@media (max-width: 1180px) {
  .med-layout {
    grid-template-columns: 1fr;
  }

  .favorite-section {
    padding-left: 0.72rem;
  }
}
</style>
