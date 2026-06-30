<template>
  <div class="community-page">
    <div class="page-head">
      <div>
        <h1 class="page-title">커뮤니티</h1>
      </div>
      <button v-if="canWriteCurrentTab" type="button" class="btn-write" @click="goWrite">
        {{ selectedCategory === 'NOTICE' ? '공지 작성' : '문의 작성' }}
      </button>
    </div>

    <div class="category-tabs">
      <button
        type="button"
        class="tab"
        :class="{ active: selectedCategory === 'NOTICE' }"
        @click="selectCategory('NOTICE')"
      >공지사항</button>
      <button
        v-if="currentUser"
        type="button"
        class="tab"
        :class="{ active: selectedCategory === 'QNA' }"
        @click="selectCategory('QNA')"
      >{{ isAdmin ? '문의 관리' : '내 문의' }}</button>
    </div>



    <div v-if="error" class="status-msg error">{{ error }}</div>
    <div v-else-if="list.length === 0" class="status-msg">
      {{ selectedCategory === 'NOTICE' ? '등록된 공지사항이 없습니다.' : '등록된 문의글이 없습니다.' }}
    </div>

    <ul v-else class="post-list">
      <li
        v-for="item in list"
        :key="item.id"
        class="post-item"
        role="link"
        tabindex="0"
        @click="goDetail(item.id)"
        @keydown.enter="goDetail(item.id)"
        @keydown.space.prevent="goDetail(item.id)"
      >
        <div class="post-main">
          <span class="post-category">{{ categoryLabel(item.category) }}</span>
          <span class="post-title">{{ item.title }}</span>
        </div>
        <div class="post-meta">
          <span>{{ item.authorName }}</span>
          <span>댓글 {{ item.commentCount }}</span>
          <span>조회 {{ item.viewCount }}</span>
          <span>{{ formatDate(item.createdAt) }}</span>
        </div>
      </li>
    </ul>

    <div v-if="totalPages > 1" class="pagination">
      <button type="button" :disabled="listPage <= 1" @click="changePage(listPage - 1)">이전</button>
      <span class="page-info">{{ listPage }} / {{ totalPages }}</span>
      <button type="button" :disabled="listPage >= totalPages" @click="changePage(listPage + 1)">다음</button>
    </div>
  </div>
</template>

<script setup>
import { computed, inject, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { categoryLabel, useCommunity } from '../composables/useCommunity.js'
import { formatDate } from '../utils/formatDate.js'

const auth = inject('auth')
const route = useRoute()
const router = useRouter()
const { list, listPage, totalPages, error, loadPosts } = useCommunity()

const currentUser = computed(() => auth?.currentUser.value ?? null)
const isAdmin = computed(() => currentUser.value?.role === 'ADMIN')
const selectedCategory = ref(route.query.category === 'QNA' ? 'QNA' : 'NOTICE')
const currentUserId = computed(() => currentUser.value?.userId ?? null)

const canWriteCurrentTab = computed(() => {
  if (selectedCategory.value === 'NOTICE') {
    return isAdmin.value
  }
  return currentUserId.value !== null
})

onMounted(() => loadCurrentCategory(1))

function loadCurrentCategory(page = 1) {
  loadPosts(selectedCategory.value, currentUserId.value, page)
}

function selectCategory(category) {
  selectedCategory.value = category
  loadCurrentCategory(1)
}

function changePage(page) {
  loadCurrentCategory(page)
}

function goDetail(id) {
  router.push(`/community/${id}`)
}

function goWrite() {
  router.push({
    path: '/community/write',
    query: { category: selectedCategory.value },
  })
}
</script>

<style scoped>
.community-page { max-width: 760px; margin: 3rem auto; padding: 0 1.2rem; }

.page-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 1rem; margin-bottom: 1.5rem; }
.page-title { font-size: 1.6rem; font-weight: var(--font-weight-bold); color: var(--color-text); margin: 0; }
.btn-write {
  padding: 0.55rem 1.4rem;
  border: none; border-radius: var(--radius-md);
  background: var(--color-primary); color: var(--color-white);
  font-size: 0.95rem; font-weight: var(--font-weight-semibold); cursor: pointer;
}
.btn-write:hover { background: #256641; }

.category-tabs { display: flex; flex-wrap: wrap; gap: 0.5rem; margin-bottom: 0.8rem; }
.tab {
  padding: 0.45rem 1rem;
  border: 1px solid var(--color-border-green); border-radius: var(--radius-4xl);
  background: var(--color-white); color: var(--color-text-secondary);
  font-size: 0.88rem; cursor: pointer;
}
.tab.active { background: var(--color-primary); color: var(--color-white); border-color: var(--color-primary); }

.status-msg       { text-align: center; padding: 2rem 1rem; font-size: 0.95rem; color: var(--color-text-secondary); }
.status-msg.error { color: var(--color-danger); }

.post-list { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 0.7rem; }
.post-item {
  background: var(--color-white); border-radius: var(--radius-lg);
  padding: 1rem 1.2rem;
  box-shadow: 0 2px 8px rgba(47,125,81,.06);
  cursor: pointer;
}
.post-item:hover,
.post-item:focus-visible {
  outline: none;
  box-shadow: 0 4px 14px rgba(47,125,81,.12), 0 0 0 2px rgba(47,125,81,.18);
}

.post-main { display: flex; align-items: center; gap: 0.6rem; margin-bottom: 0.5rem; }
.post-category {
  flex-shrink: 0;
  padding: 0.12rem 0.55rem;
  border-radius: var(--radius-xs);
  background: var(--color-surface-green-pale); color: var(--color-primary);
  font-size: 0.75rem; font-weight: var(--font-weight-semibold);
}
.post-title { font-size: 1rem; font-weight: var(--font-weight-semibold); color: var(--color-text); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.post-meta { display: flex; flex-wrap: wrap; gap: 0.9rem; font-size: 0.8rem; color: #98a4a6; }

.pagination { display: flex; align-items: center; justify-content: center; gap: 1rem; margin-top: 1.5rem; }
.pagination button {
  padding: 0.4rem 1rem;
  border: 1px solid var(--color-border-green); border-radius: var(--radius-sm);
  background: var(--color-white); color: var(--color-primary); cursor: pointer;
}
.pagination button:disabled { color: #c2cdcb; cursor: default; }
.page-info { font-size: 0.9rem; color: var(--color-text-secondary); }
</style>
