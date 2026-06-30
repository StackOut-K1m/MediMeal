import { ref } from 'vue'

import * as communityApi from '../api/communityApi.js'

export const CATEGORIES = [
  { value: 'NOTICE', label: '공지사항' },
  { value: 'QNA', label: '1:1 문의' },
]

export function categoryLabel(value) {
  return CATEGORIES.find((c) => c.value === value)?.label ?? value
}

const list = ref([])
const listPage = ref(1)
const totalPages = ref(0)
const totalCount = ref(0)
const post = ref(null)
const comments = ref([])
const error = ref(null)

// 목록과 상세 상태를 모듈 레벨에서 공유하므로 화면 이동 뒤에도 마지막 조회 결과가 유지된다.
export function useCommunity() {
  async function loadPosts(category, userId, page = 1, size = 10) {
    error.value = null
    try {
      const res = await communityApi.fetchPosts({ category, userId, page, size })
      list.value = res.data.items
      listPage.value = res.data.page
      totalPages.value = res.data.totalPages
      totalCount.value = res.data.totalCount
    } catch {
      error.value = '게시글 목록을 불러오지 못했습니다.'
    }
  }

  async function loadPost(postId, userId) {
    error.value = null
    post.value = null
    try {
      const res = await communityApi.fetchPost(postId, userId)
      post.value = res.data
    } catch {
      error.value = '게시글을 불러오지 못했습니다.'
    }
  }

  async function loadComments(postId, userId) {
    try {
      const res = await communityApi.fetchComments(postId, userId)
      comments.value = res.data
    } catch {
      comments.value = []
    }
  }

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
      await loadComments(postId, userId)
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
      await loadComments(postId, userId)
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
