<template>
  <div class="community-page">
    <div class="page-head">
      <h1 class="page-title">건강 커뮤니티</h1>
      <button class="btn-write" @click="goWrite">글쓰기</button>
    </div>

    <!-- 카테고리 탭 -->
    <div class="category-tabs">
      <button
        class="tab"
        :class="{ active: selectedCategory === null }"
        @click="selectCategory(null)"
      >전체</button>
      <button
        v-for="cat in CATEGORIES"
        :key="cat.value"
        class="tab"
        :class="{ active: selectedCategory === cat.value }"
        @click="selectCategory(cat.value)"
      >{{ cat.label }}</button>
    </div>

    <div v-if="loading" class="status-msg">불러오는 중...</div>
    <div v-else-if="error" class="status-msg error">{{ error }}</div>
    <div v-else-if="list.length === 0" class="status-msg">아직 게시글이 없습니다.</div>

    <ul v-else class="post-list">
      <li v-for="item in list" :key="item.id" class="post-item" @click="goDetail(item.id)">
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

    <!-- 페이징 -->
    <div v-if="totalPages > 1" class="pagination">
      <button :disabled="listPage <= 1" @click="changePage(listPage - 1)">이전</button>
      <span class="page-info">{{ listPage }} / {{ totalPages }}</span>
      <button :disabled="listPage >= totalPages" @click="changePage(listPage + 1)">다음</button>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

import { CATEGORIES, categoryLabel, useCommunity } from '../composables/useCommunity.js'
import { formatDate } from '../utils/formatDate.js'

const router = useRouter()
const { list, listPage, totalPages, loading, error, loadPosts } = useCommunity()

const selectedCategory = ref(null)

onMounted(() => loadPosts(selectedCategory.value, 1))

function selectCategory(category) {
  selectedCategory.value = category
  loadPosts(category, 1)
}

function changePage(page) {
  loadPosts(selectedCategory.value, page)
}

function goDetail(id) {
  router.push(`/community/${id}`)
}

function goWrite() {
  router.push('/community/write')
}
</script>

<style scoped>
.community-page { max-width: 720px; margin: 3rem auto; padding: 0 1.2rem; }

.page-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 1.5rem; }
.page-title { font-size: 1.6rem; font-weight: 700; color: #253033; margin: 0; }

.btn-write {
  padding: 0.55rem 1.4rem;
  border: none; border-radius: 10px;
  background: #2f7d51; color: #fff;
  font-size: 0.95rem; font-weight: 600; cursor: pointer;
}
.btn-write:hover { background: #256641; }

.category-tabs { display: flex; flex-wrap: wrap; gap: 0.5rem; margin-bottom: 1.2rem; }
.tab {
  padding: 0.4rem 1rem;
  border: 1px solid #d6e3da; border-radius: 20px;
  background: #fff; color: #6b7a7d;
  font-size: 0.88rem; cursor: pointer;
}
.tab.active { background: #2f7d51; color: #fff; border-color: #2f7d51; }

.status-msg       { text-align: center; padding: 2rem 1rem; font-size: 0.95rem; color: #6b7a7d; }
.status-msg.error { color: #c0392b; }

.post-list { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 0.7rem; }
.post-item {
  background: #fff; border-radius: 12px;
  padding: 1rem 1.2rem;
  box-shadow: 0 2px 8px rgba(47,125,81,.06);
  cursor: pointer;
}
.post-item:hover { box-shadow: 0 4px 14px rgba(47,125,81,.12); }

.post-main { display: flex; align-items: center; gap: 0.6rem; margin-bottom: 0.5rem; }
.post-category {
  flex-shrink: 0;
  padding: 0.12rem 0.55rem;
  border-radius: 6px;
  background: #eaf5ee; color: #2f7d51;
  font-size: 0.75rem; font-weight: 600;
}
.post-title { font-size: 1rem; font-weight: 600; color: #253033; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.post-meta { display: flex; gap: 0.9rem; font-size: 0.8rem; color: #98a4a6; }

.pagination { display: flex; align-items: center; justify-content: center; gap: 1rem; margin-top: 1.5rem; }
.pagination button {
  padding: 0.4rem 1rem;
  border: 1px solid #d6e3da; border-radius: 8px;
  background: #fff; color: #2f7d51; cursor: pointer;
}
.pagination button:disabled { color: #c2cdcb; cursor: default; }
.page-info { font-size: 0.9rem; color: #6b7a7d; }
</style>
