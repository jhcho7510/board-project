import { request } from './http.js';

/**
 * 카테고리 관리 API (관리자 전용 — 일반 회원은 403)
 * 응답 항목: { id, name, sortOrder, mapEnabled, postCount }
 */
const BASE_URL = '/api/admin/categories';

export function fetchAdminCategories() {
  return request(BASE_URL);
}

export function createCategory(name, mapEnabled = false) {
  return request(BASE_URL, { method: 'POST', body: JSON.stringify({ name, mapEnabled }) });
}

/** mapEnabled 를 생략하면 서버가 기존 값을 유지 */
export function updateCategory(id, { name, sortOrder, mapEnabled }) {
  return request(`${BASE_URL}/${id}`, { method: 'PUT', body: JSON.stringify({ name, sortOrder, mapEnabled }) });
}

export function deleteCategory(id) {
  return request(`${BASE_URL}/${id}`, { method: 'DELETE' });
}

/** ids 순서대로 메뉴 순서를 1, 2, 3... 으로 저장 → 변경된 전체 목록 반환 */
export function reorderCategories(ids) {
  return request(`${BASE_URL}/order`, { method: 'PUT', body: JSON.stringify({ ids }) });
}
