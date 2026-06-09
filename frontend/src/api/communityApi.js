import { api } from './userApi.js'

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

export function deletePost(postId, userId) {
  return api.delete(`/posts/${postId}`, { params: { userId } })
}

export function fetchComments(postId) {
  return api.get(`/posts/${postId}/comments`)
}

export function createComment(postId, userId, content) {
  return api.post(`/posts/${postId}/comments`, { userId, content })
}

export function deleteComment(postId, commentId, userId) {
  return api.delete(`/posts/${postId}/comments/${commentId}`, { params: { userId } })
}
