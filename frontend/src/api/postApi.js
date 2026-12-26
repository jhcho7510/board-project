/**
 * 게시글 REST API 호출 모음 (공통 요청 함수는 http.js)
 * vite.config.js 의 proxy 덕분에 '/api/...' 로만 호출하면 됩니다.
 */
import { request } from './http.js';

const BASE_URL = '/api/posts';

/** 목록: page는 0부터 */
export function fetchPosts({ page = 0, size = 10, category = '', searchType = 'all', keyword = '' }) {
  const params = new URLSearchParams({ page, size, searchType });
  if (category) params.append('category', category);
  if (keyword) params.append('keyword', keyword);
  return request(`${BASE_URL}?${params.toString()}`);
}

export function fetchPost(id) {
  return request(`${BASE_URL}/${id}`);
}

export function createPost(post) {
  return request(BASE_URL, { method: 'POST', body: JSON.stringify(post) });
}

export function updatePost(id, post) {
  return request(`${BASE_URL}/${id}`, { method: 'PUT', body: JSON.stringify(post) });
}

export function deletePost(id) {
  return request(`${BASE_URL}/${id}`, { method: 'DELETE' });
}
