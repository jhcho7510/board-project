import { Link, useLocation } from 'react-router-dom';
import useCategories from '../hooks/useCategories.js';

/**
 * 상단 카테고리 메뉴: 전체 + DB 의 카테고리들 (GET /api/categories, 메뉴 순서)
 *
 * 선택한 카테고리는 URL 쿼리(/posts?category=여행)에 저장됩니다.
 * → 새로고침·뒤로가기·링크 공유를 해도 같은 카테고리가 유지됩니다.
 * 메뉴를 누르면 검색어와 페이지는 초기화됩니다.
 */
export default function CategoryMenu() {
  const location = useLocation();
  const { categories } = useCategories(); // 불러오는 동안은 '전체'만 표시
  const onList = location.pathname === '/posts';
  const current = onList ? new URLSearchParams(location.search).get('category') ?? '' : null;

  const items = [{ label: '전체', value: '' }, ...categories.map((c) => ({ label: c, value: c }))];

  return (
    <nav className="category-menu" aria-label="카테고리">
      {items.map(({ label, value }) => {
        const active = current === value; // 목록 화면이 아니면(current === null) 아무것도 선택 안 됨
        const to = value ? `/posts?category=${encodeURIComponent(value)}` : '/posts';
        return (
          <Link key={label} to={to} className={active ? 'active' : ''} aria-current={active ? 'page' : undefined}>
            {label}
          </Link>
        );
      })}
    </nav>
  );
}
