import { ref } from 'vue'

import * as communityApi from '../api/communityApi.js'

// 카테고리 정의 — 백엔드 PostService.CATEGORIES 와 값 일치해야 함
export const CATEGORIES = [
  { value: 'DIET', label: '식단 공유' },
  { value: 'QUESTION', label: '질문' },
  { value: 'REVIEW', label: '후기' },
  { value: 'INFO', label: '정보공유' },
  { value: 'CHAT', label: '잡담' },
  { value: 'FEEDBACK', label: '오류/건의' },
]

export function categoryLabel(value) {
  return CATEGORIES.find((c) => c.value === value)?.label ?? value
}

// 모듈 레벨 싱글턴 — 목록/상세/댓글 상태 공유
const list = ref([])
const listPage = ref(1)
const totalPages = ref(0)
const totalCount = ref(0)
const post = ref(null)
const comments = ref([])
const loading = ref(false)
const error = ref(null)

export function useCommunity() {
  async function loadPosts(category, page = 1, size = 10) {
    loading.value = true
    error.value = null
    try {
      const res = await communityApi.fetchPosts({ category, page, size })
      list.value = res.data.items
      listPage.value = res.data.page
      totalPages.value = res.data.totalPages
      totalCount.value = res.data.totalCount
    } catch {
      error.value = '게시글 목록을 불러오지 못했습니다.'
    } finally {
      loading.value = false
    }
  }

  async function loadPost(postId) {
    loading.value = true
    error.value = null
    post.value = null
    try {
      const res = await communityApi.fetchPost(postId)
      post.value = res.data
    } catch {
      error.value = '게시글을 불러오지 못했습니다.'
    } finally {
      loading.value = false
    }
  }

  async function loadComments(postId) {
    try {
      const res = await communityApi.fetchComments(postId)
      comments.value = res.data
    } catch {
      comments.value = []
    }
  }

  // 작성 성공 시 생성된 글 id 반환, 실패 시 null
  async function submitPost(payload) {
    error.value = null
    try {
      const res = await communityApi.createPost(payload)
      return res.data.id
    } catch {
      error.value = '게시글 작성에 실패했습니다.'
      return null
    }
  }

  async function editPost(postId, payload) {
    error.value = null
    try {
      const res = await communityApi.updatePost(postId, payload)
      post.value = res.data
      return true
    } catch {
      error.value = '게시글 수정에 실패했습니다.'
      return false
    }
  }

  async function removePost(postId, userId) {
    error.value = null
    try {
      await communityApi.deletePost(postId, userId)
      return true
    } catch {
      error.value = '게시글 삭제에 실패했습니다.'
      return false
    }
  }

  async function submitComment(postId, userId, content) {
    error.value = null
    try {
      await communityApi.createComment(postId, userId, content)
      await loadComments(postId)
      return true
    } catch {
      error.value = '댓글 작성에 실패했습니다.'
      return false
    }
  }

  async function removeComment(postId, commentId, userId) {
    error.value = null
    try {
      await communityApi.deleteComment(postId, commentId, userId)
      await loadComments(postId)
      return true
    } catch {
      error.value = '댓글 삭제에 실패했습니다.'
      return false
    }
  }

  return {
    list,
    listPage,
    totalPages,
    totalCount,
    post,
    comments,
    loading,
    error,
    loadPosts,
    loadPost,
    loadComments,
    submitPost,
    editPost,
    removePost,
    submitComment,
    removeComment,
  }
}
