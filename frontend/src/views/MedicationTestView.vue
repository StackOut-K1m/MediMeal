<template>
  <div class="medication-page">
    <header class="page-header">
      <div>
        <p class="eyebrow">Medication API</p>
        <h1>약물 API 테스트</h1>
      </div>
      <button class="ghost-button" type="button" :disabled="!userId || loadingList" @click="loadUserMedications">
        내 약 목록 새로고침
      </button>
    </header>

    <section class="panel">
      <h2>약품 검색</h2>
      <form class="search-form" @submit.prevent="handleSearch">
        <input v-model.trim="keyword" type="text" placeholder="예: 타이레놀" />
        <button type="submit" :disabled="loadingSearch">검색</button>
      </form>
      <p v-if="searchError" class="message error">{{ searchError }}</p>

      <div v-if="searchResult" class="result-meta">
        총 {{ searchResult.totalCount }}건 / page {{ searchResult.page }} / size {{ searchResult.size }}
      </div>

      <ul class="result-list">
        <li v-for="item in searchItems" :key="item.itemSeq" class="result-item">
          <div>
            <strong>{{ item.itemName }}</strong>
            <span>{{ item.entpName || '-' }}</span>
            <small>itemSeq: {{ item.itemSeq }}</small>
          </div>
          <div class="item-actions">
            <button type="button" @click="loadDetail(item.itemSeq)">상세</button>
            <button type="button" :disabled="!userId" @click="registerMedication(item)">등록</button>
          </div>
        </li>
      </ul>
    </section>

    <section class="panel">
      <h2>상세 응답</h2>
      <p v-if="detailError" class="message error">{{ detailError }}</p>
      <pre v-if="detail" class="json-box">{{ detail }}</pre>
      <p v-else class="message">검색 결과에서 상세 버튼을 눌러 응답을 확인하세요.</p>
    </section>

    <section class="panel">
      <h2>내 약 목록</h2>
      <p v-if="!userId" class="message error">로그인된 userId가 없어 사용자 약 등록/조회는 비활성화됩니다.</p>
      <p v-if="listError" class="message error">{{ listError }}</p>
      <ul class="result-list">
        <li v-for="item in userMedications" :key="item.userMedicationId" class="result-item">
          <div>
            <strong>{{ item.itemName }}</strong>
            <span>{{ item.entpName || '-' }}</span>
            <small>userMedicationId: {{ item.userMedicationId }} / itemSeq: {{ item.itemSeq }}</small>
          </div>
          <button type="button" @click="removeMedication(item.userMedicationId)">삭제</button>
        </li>
      </ul>
      <p v-if="userId && !userMedications.length" class="message">등록된 약이 없습니다.</p>
    </section>
  </div>
</template>

<script setup>
import { computed, inject, onMounted, ref } from 'vue'

import {
  deleteUserMedication,
  getMedicationDetail,
  getUserMedications,
  registerUserMedication,
  searchMedications,
} from '../api/medicationApi.js'

const auth = inject('auth')

const keyword = ref('')
const searchResult = ref(null)
const detail = ref('')
const userMedications = ref([])

const loadingSearch = ref(false)
const loadingList = ref(false)
const searchError = ref('')
const detailError = ref('')
const listError = ref('')

const userId = computed(() => auth?.currentUser.value?.userId || null)
const searchItems = computed(() => searchResult.value?.items || [])

onMounted(() => {
  if (userId.value) {
    loadUserMedications()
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
    const { data } = await searchMedications(keyword.value)
    searchResult.value = data
  } catch (error) {
    searchError.value = extractError(error)
  } finally {
    loadingSearch.value = false
  }
}

async function loadDetail(itemSeq) {
  detailError.value = ''
  detail.value = ''
  try {
    const { data } = await getMedicationDetail(itemSeq)
    detail.value = JSON.stringify(data, null, 2)
  } catch (error) {
    detailError.value = extractError(error)
  }
}

async function registerMedication(item) {
  if (!userId.value) return

  listError.value = ''
  try {
    await registerUserMedication(userId.value, item)
    await loadUserMedications()
  } catch (error) {
    listError.value = extractError(error)
  }
}

async function loadUserMedications() {
  if (!userId.value) return

  loadingList.value = true
  listError.value = ''
  try {
    const { data } = await getUserMedications(userId.value)
    userMedications.value = data.items || []
  } catch (error) {
    listError.value = extractError(error)
  } finally {
    loadingList.value = false
  }
}

async function removeMedication(userMedicationId) {
  if (!userId.value) return

  listError.value = ''
  try {
    await deleteUserMedication(userId.value, userMedicationId)
    await loadUserMedications()
  } catch (error) {
    listError.value = extractError(error)
  }
}

function extractError(error) {
  return error.response?.data?.message || error.response?.data?.error || error.message || 'API 호출에 실패했습니다.'
}
</script>

<style scoped>
.medication-page {
  max-width: 960px;
  margin: 2.5rem auto;
  padding: 0 1.2rem;
  color: #253033;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 1rem;
}

.eyebrow {
  margin: 0 0 0.25rem;
  color: #2f7d51;
  font-size: 0.78rem;
  font-weight: 700;
  text-transform: uppercase;
}

h1,
h2 {
  margin: 0;
}

h1 {
  font-size: 1.7rem;
}

h2 {
  margin-bottom: 1rem;
  font-size: 1.05rem;
}

.panel {
  margin-top: 1rem;
  padding: 1.2rem;
  background: #fff;
  border: 1px solid #e4ece7;
  border-radius: 8px;
}

.search-form {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 0.5rem;
}

input {
  min-width: 0;
  padding: 0.7rem 0.8rem;
  border: 1px solid #d6e1db;
  border-radius: 8px;
  font-size: 0.95rem;
}

button {
  padding: 0.65rem 1rem;
  border: none;
  border-radius: 8px;
  background: #2f7d51;
  color: #fff;
  font-weight: 700;
  cursor: pointer;
}

button:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

.ghost-button {
  background: #eef6f1;
  color: #2f7d51;
}

.result-meta,
.message {
  margin: 0.9rem 0 0;
  color: #6b7a7d;
  font-size: 0.9rem;
}

.message.error {
  color: #c0392b;
}

.result-list {
  display: flex;
  flex-direction: column;
  gap: 0.65rem;
  margin: 1rem 0 0;
  padding: 0;
  list-style: none;
}

.result-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 0.9rem;
  border: 1px solid #edf2ef;
  border-radius: 8px;
}

.result-item div {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 0.2rem;
}

.result-item strong,
.result-item span,
.result-item small {
  overflow-wrap: anywhere;
}

.result-item span,
.result-item small {
  color: #6b7a7d;
}

.item-actions {
  flex-direction: row !important;
  flex-shrink: 0;
}

.json-box {
  max-height: 360px;
  margin: 0;
  padding: 1rem;
  overflow: auto;
  background: #f6f8f7;
  border-radius: 8px;
  font-size: 0.85rem;
  white-space: pre-wrap;
}

@media (max-width: 640px) {
  .page-header,
  .result-item {
    align-items: stretch;
    flex-direction: column;
  }

  .search-form {
    grid-template-columns: 1fr;
  }

  .item-actions {
    flex-direction: column !important;
  }
}
</style>
