import { request } from './http.js';

/**
 * 카테고리 목록 (DB 의 category 테이블, 메뉴 순서)
 *   → [{ name: '여행', mapEnabled: true }, { name: '취미', mapEnabled: false }, ...]
 *   mapEnabled = 지도 글쓰기 사용 (관리자가 카테고리 관리 화면에서 켜고 끔)
 *
 * /api/categories 가 없는 백엔드(study, 8081)를 위해 404 면 기본 목록을 사용합니다.
 */
const FALLBACK_CATEGORIES = [
  { name: '여행', mapEnabled: true },
  { name: '취미', mapEnabled: false },
  { name: '일상', mapEnabled: false },
];

export async function fetchCategories() {
  try {
    const list = await request('/api/categories');
    return list.map((c) => ({ name: c.name, mapEnabled: Boolean(c.mapEnabled) }));
  } catch (err) {
    if (err.status === 404) return FALLBACK_CATEGORIES;
    throw err;
  }
}
