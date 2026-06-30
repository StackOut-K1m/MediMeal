<template>
  <div class="detail-page">
    <div v-if="error && !post" class="status-msg error">{{ error }}</div>

    <template v-else-if="post">
      <div class="post-card">
        <span class="post-category">{{ categoryLabel(post.category) }}</span>
        <h1 class="post-title">{{ post.title }}</h1>
        <div class="post-meta">
          <span>{{ post.authorName }}</span>
          <span>조회 {{ post.viewCount }}</span>
          <span>{{ formatDate(post.createdAt) }}</span>
        </div>

        <div class="post-content">{{ post.content }}</div>

        <div v-if="canManagePost" class="owner-actions">
          <button type="button" class="btn-text" @click="goEdit">수정</button>
          <button type="button" class="btn-text danger" @click="onDeletePost">삭제</button>
        </div>
      </div>

      <section v-if="isQna" class="comment-section">
        <h2 class="comment-title">댓글 {{ comments.length }}</h2>

        <ul v-if="comments.length" class="comment-list">
          <li v-for="c in comments" :key="c.id" class="comment-item">
            <div class="comment-head">
              <span class="comment-author">{{ c.authorName }}</span>
              <span class="comment-date">{{ formatDate(c.createdAt) }}</span>
            </div>
            <p class="comment-content">{{ c.content }}</p>
            <button
              v-if="isMyComment(c) || isAdmin"
              type="button"
              class="btn-text danger small"
              @click="onDeleteComment(c.id)"
            >삭제</button>
          </li>
        </ul>
        <p v-else class="status-msg">아직 댓글이 없습니다.</p>

        <div v-if="isLoggedIn" class="comment-form">
          <textarea v-model="newComment" rows="3" placeholder="문의에 대한 추가 설명이나 답변을 남겨 주세요." maxlength="1000"></textarea>
          <button type="button" class="btn-submit" :disabled="!newComment.trim()" @click="onSubmitComment">등록</button>
        </div>
      </section>

      <div class="bottom-actions">
        <button type="button" class="btn-list" @click="goList">목록</button>
      </div>
    </template>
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
const { post, comments, error, loadPost, loadComments, removePost, submitComment, removeComment } = useCommunity()

const postId = Number(route.params.id)
const newComment = ref('')

const currentUserId = computed(() => auth?.currentUser.value?.userId ?? null)
const isLoggedIn = computed(() => currentUserId.value !== null)
const isAdmin = computed(() => auth?.currentUser.value?.role === 'ADMIN')
const isOwner = computed(() => post.value && currentUserId.value === post.value.userId)
const canManagePost = computed(() => isAdmin.value || isOwner.value)
const isQna = computed(() => post.value?.category === 'QNA')

function isMyComment(comment) {
  return currentUserId.value !== null && currentUserId.value === comment.userId
}

onMounted(async () => {
  await loadPost(postId, currentUserId.value)
  if (post.value?.category === 'QNA') {
    await loadComments(postId, currentUserId.value)
  }
})

function goList() {
  router.push({
    path: '/community',
    query: { category: post.value?.category === 'QNA' ? 'QNA' : 'NOTICE' },
  })
}

function goEdit() {
  router.push(`/community/${postId}/edit`)
}

async function onDeletePost() {
  if (!confirm('이 게시글을 삭제할까요?')) return
  const ok = await removePost(postId, currentUserId.value)
  if (ok) goList()
}

async function onSubmitComment() {
  const content = newComment.value.trim()
  if (!content) return
  const ok = await submitComment(postId, currentUserId.value, content)
  if (ok) newComment.value = ''
}

async function onDeleteComment(commentId) {
  if (!confirm('이 댓글을 삭제할까요?')) return
  await removeComment(postId, commentId, currentUserId.value)
}
</script>

<style scoped>
.detail-page { max-width: 720px; margin: 3rem auto; padding: 0 1.2rem; }

.status-msg       { text-align: center; padding: 1.5rem 1rem; font-size: 0.95rem; color: var(--color-text-secondary); }
.status-msg.error { color: var(--color-danger); }

.post-card {
  background: var(--color-white); border-radius: var(--radius-xl);
  padding: 1.6rem;
  box-shadow: 0 2px 12px rgba(47,125,81,.08);
}
.post-category {
  display: inline-block;
  padding: 0.15rem 0.6rem;
  border-radius: var(--radius-xs);
  background: var(--color-surface-green-pale); color: var(--color-primary);
  font-size: 0.78rem; font-weight: var(--font-weight-semibold);
}
.post-title { font-size: 1.4rem; font-weight: var(--font-weight-bold); color: var(--color-text); margin: 0.7rem 0 0.5rem; }
.post-meta { display: flex; gap: 0.9rem; font-size: 0.82rem; color: #98a4a6; margin-bottom: 1.2rem; }
.post-content { font-size: 1rem; line-height: 1.7; color: #2c3a3d; white-space: pre-wrap; word-break: break-word; }

.owner-actions { display: flex; gap: 0.8rem; justify-content: flex-end; margin-top: 1.5rem; }
.btn-text { border: none; background: none; cursor: pointer; font-size: 0.88rem; color: var(--color-text-secondary); }
.btn-text.danger { color: var(--color-danger); }
.btn-text.small { font-size: 0.8rem; padding: 0; }

.comment-section {
  background: var(--color-white); border-radius: var(--radius-xl);
  padding: 1.4rem 1.6rem;
  box-shadow: 0 2px 8px rgba(47,125,81,.06);
  margin-top: 1.2rem;
}
.comment-title { font-size: 1rem; font-weight: var(--font-weight-bold); color: var(--color-text); margin: 0 0 1rem; }

.comment-list { list-style: none; margin: 0 0 1.2rem; padding: 0; display: flex; flex-direction: column; gap: 1rem; }
.comment-item { border-bottom: 1px solid var(--color-surface-cool-soft); padding-bottom: 0.8rem; }
.comment-head { display: flex; gap: 0.7rem; align-items: center; margin-bottom: 0.3rem; }
.comment-author { font-weight: var(--font-weight-semibold); font-size: 0.9rem; color: var(--color-text); }
.comment-date { font-size: 0.78rem; color: #98a4a6; }
.comment-content { font-size: 0.92rem; color: #2c3a3d; margin: 0 0 0.3rem; white-space: pre-wrap; word-break: break-word; }

.comment-form { display: flex; gap: 0.6rem; align-items: flex-end; }
.comment-form textarea {
  flex: 1; resize: vertical;
  padding: 0.6rem 0.8rem;
  border: 1px solid var(--color-border-green); border-radius: var(--radius-sm);
  font-size: 0.92rem; font-family: inherit;
}
.btn-submit {
  padding: 0.6rem 1.2rem;
  border: none; border-radius: var(--radius-sm);
  background: var(--color-primary); color: var(--color-white);
  font-size: 0.9rem; font-weight: var(--font-weight-semibold); cursor: pointer; flex-shrink: 0;
}
.btn-submit:disabled { background: #b9cdc1; cursor: default; }

.bottom-actions { display: flex; justify-content: center; margin-top: 1.5rem; }
.btn-list {
  padding: 0.6rem 2rem;
  border: 1px solid var(--color-border-green); border-radius: var(--radius-md);
  background: var(--color-white); color: var(--color-primary);
  font-size: 0.95rem; font-weight: var(--font-weight-semibold); cursor: pointer;
}
</style>
