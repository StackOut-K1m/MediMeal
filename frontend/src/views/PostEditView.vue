<template>
  <div class="edit-page">
    <h1 class="page-title">{{ isEdit ? '게시글 수정' : pageTitle }}</h1>

    <form class="edit-form" @submit.prevent="onSubmit">
      <div class="field">
        <label>카테고리</label>
        <select v-model="form.category" :disabled="isEdit || categoryOptions.length === 1">
          <option v-for="cat in categoryOptions" :key="cat.value" :value="cat.value">{{ cat.label }}</option>
        </select>
      </div>

      <div class="field">
        <label>제목</label>
        <input v-model="form.title" type="text" maxlength="200" placeholder="제목을 입력해 주세요." />
      </div>

      <div class="field">
        <label>내용</label>
        <textarea
          v-model="form.content"
          rows="12"
          :placeholder="form.category === 'NOTICE' ? '공지사항 내용을 입력해 주세요.' : '문의 내용을 자세히 적어 주세요.'"
        ></textarea>
      </div>

      <p v-if="error" class="status-msg error">{{ error }}</p>

      <div class="actions">
        <button type="button" class="btn-cancel" @click="onCancel">취소</button>
        <button type="submit" class="btn-save" :disabled="!canSubmit">{{ isEdit ? '수정' : '등록' }}</button>
      </div>
    </form>
  </div>
</template>

<script setup>
import { computed, inject, onMounted, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { CATEGORIES, useCommunity } from '../composables/useCommunity.js'

const route = useRoute()
const router = useRouter()
const auth = inject('auth')
const { post, error, loadPost, submitPost, editPost } = useCommunity()

const postId = route.params.id ? Number(route.params.id) : null
const isEdit = computed(() => postId !== null)
const isAdmin = computed(() => auth?.currentUser.value?.role === 'ADMIN')
const requestedCategory = computed(() => route.query.category === 'NOTICE' ? 'NOTICE' : 'QNA')

const categoryOptions = computed(() => {
  if (isAdmin.value) {
    return CATEGORIES
  }
  return CATEGORIES.filter((item) => item.value === 'QNA')
})

const pageTitle = computed(() => form.category === 'NOTICE' ? '공지사항 작성' : '문의글 작성')

const form = reactive({
  category: 'QNA',
  title: '',
  content: '',
})

const canSubmit = computed(() => form.title.trim() && form.content.trim())

onMounted(async () => {
  if (isEdit.value) {
    await loadPost(postId, auth?.currentUser.value?.userId ?? null)
    if (post.value) {
      form.category = post.value.category
      form.title = post.value.title
      form.content = post.value.content
    }
    return
  }

  if (requestedCategory.value === 'NOTICE' && isAdmin.value) {
    form.category = 'NOTICE'
  } else {
    form.category = 'QNA'
  }
})

async function onSubmit() {
  if (!canSubmit.value) return
  const userId = auth?.currentUser.value?.userId
  if (!userId) {
    router.push('/login')
    return
  }
  const payload = {
    userId,
    category: form.category,
    title: form.title.trim(),
    content: form.content.trim(),
  }

  if (isEdit.value) {
    const ok = await editPost(postId, payload)
    if (ok) router.push(`/community/${postId}`)
  } else {
    const newId = await submitPost(payload)
    if (newId) router.push(`/community/${newId}`)
  }
}

function onCancel() {
  if (isEdit.value) {
    router.push(`/community/${postId}`)
    return
  }
  router.push({
    path: '/community',
    query: { category: form.category },
  })
}
</script>

<style scoped>
.edit-page { max-width: 720px; margin: 3rem auto; padding: 0 1.2rem; }
.page-title { font-size: 1.5rem; font-weight: var(--font-weight-bold); color: var(--color-text); margin-bottom: 1.5rem; }

.edit-form {
  background: var(--color-white); border-radius: var(--radius-xl);
  padding: 1.6rem;
  box-shadow: 0 2px 12px rgba(47,125,81,.08);
  display: flex; flex-direction: column; gap: 1.1rem;
}

.field { display: flex; flex-direction: column; gap: 0.4rem; }
.field label { font-size: 0.85rem; font-weight: var(--font-weight-semibold); color: var(--color-primary); }
.field input, .field select, .field textarea {
  padding: 0.6rem 0.8rem;
  border: 1px solid var(--color-border-green); border-radius: var(--radius-sm);
  font-size: 0.95rem; font-family: inherit;
}
.field textarea { resize: vertical; line-height: 1.6; }

.status-msg.error { color: var(--color-danger); font-size: 0.88rem; margin: 0; }

.actions { display: flex; justify-content: flex-end; gap: 0.8rem; }
.btn-cancel {
  padding: 0.6rem 1.6rem;
  border: 1px solid var(--color-border-green); border-radius: var(--radius-md);
  background: var(--color-white); color: var(--color-text-secondary);
  font-size: 0.95rem; font-weight: var(--font-weight-semibold); cursor: pointer;
}
.btn-save {
  padding: 0.6rem 1.8rem;
  border: none; border-radius: var(--radius-md);
  background: var(--color-primary); color: var(--color-white);
  font-size: 0.95rem; font-weight: var(--font-weight-semibold); cursor: pointer;
}
.btn-save:disabled { background: #b9cdc1; cursor: default; }
</style>
