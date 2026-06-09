import { api } from './userApi.js'

// 목록 (카테고리 필터 + 페이징). 조회는 비로그인도 가능하지만 인터셉터가 토큰 있으면 자동 첨부.
export function fetchPosts({ category, page = 1, size = 10 } = {}) {
  return api.get('/posts', { params: { category: category || undefined, page, size } })
}

export function fetchPost(postId) {
  return api.get(`/posts/${postId}`)
}

export function createPost(payload) {
  return api.post('/posts', payload)
}

export function updatePost(postId, payload) {
  return api.put(`/posts/${postId}`, payload)
}

export function deletePost(postId) {
  return api.delete(`/posts/${postId}`)
}

export function fetchComments(postId) {
  return api.get(`/posts/${postId}/comments`)
}

export function createComment(postId, content) {
  return api.post(`/posts/${postId}/comments`, { content })
}

export function deleteComment(postId, commentId) {
  return api.delete(`/posts/${postId}/comments/${commentId}`)
}
