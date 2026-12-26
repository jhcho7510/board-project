import { useEffect, useState } from 'react';
import useCategories from '../hooks/useCategories.js';

/**
 * 검색 바: [카테고리] [검색 대상] [검색어] [검색]
 * props
 *  - initialCategory, initialType, initialKeyword : URL에서 읽어온 현재 검색 조건
 *  - onSearch(type, keyword, category)              : 검색 버튼 클릭 시 부모에게 전달
 *
 * 카테고리는 상단 메뉴와 같은 URL 값(?category=)을 쓰므로 둘은 항상 같은 카테고리를 가리킵니다.
 */
export default function SearchBar({ initialCategory = '', initialType = 'all', initialKeyword = '', onSearch }) {
  const { categories } = useCategories(); // DB 의 카테고리 목록
  const [category, setCategory] = useState(initialCategory);
  const [searchType, setSearchType] = useState(initialType);
  const [keyword, setKeyword] = useState(initialKeyword);

  // 뒤로가기·상단 메뉴 클릭 등으로 URL이 바뀌면 입력값도 맞춰줌
  useEffect(() => {
    setCategory(initialCategory);
    setSearchType(initialType);
    setKeyword(initialKeyword);
  }, [initialCategory, initialType, initialKeyword]);

  const handleSubmit = (e) => {
    e.preventDefault(); // form 기본 동작(새로고침) 막기
    onSearch(searchType, keyword.trim(), category);
  };

  // 초기화: 카테고리·검색어 모두 지우고 전체 목록으로
  const handleReset = () => {
    setCategory('');
    setSearchType('all');
    setKeyword('');
    onSearch('all', '', '');
  };

  return (
    <form className="search-bar" onSubmit={handleSubmit}>
      <select value={category} onChange={(e) => setCategory(e.target.value)} aria-label="카테고리">
        <option value="">전체 카테고리</option>
        {categories.map((c) => (
          <option key={c} value={c}>{c}</option>
        ))}
        {/* URL 의 카테고리가 목록에 아직 없을 때(불러오는 중 등)도 현재 값이 보이도록 */}
        {category && !categories.includes(category) && <option value={category}>{category}</option>}
      </select>
      <select value={searchType} onChange={(e) => setSearchType(e.target.value)} aria-label="검색 대상">
        <option value="all">전체</option>
        <option value="title">제목</option>
        <option value="content">내용</option>
        <option value="writer">작성자</option>
      </select>
      <input
        type="text"
        placeholder="검색어를 입력하세요"
        value={keyword}
        onChange={(e) => setKeyword(e.target.value)}
      />
      <button type="submit" className="btn">검색</button>
      {(initialKeyword || initialCategory) && (
        <button type="button" className="btn btn-light" onClick={handleReset}>
          초기화
        </button>
      )}
    </form>
  );
}
