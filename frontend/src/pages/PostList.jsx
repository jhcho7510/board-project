import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { fetchPosts } from '../api/postApi.js';
import SearchBar from '../components/SearchBar.jsx';
import Pagination from '../components/Pagination.jsx';
import useCategories from '../hooks/useCategories.js';

const PAGE_SIZE = 10;

/**
 * 목록 페이지
 * 카테고리·검색 조건·페이지 번호를 URL 쿼리스트링(?category=여행&page=0&searchType=title&keyword=..)에 저장합니다.
 * → 새로고침/뒤로가기를 해도 상태가 유지됩니다.
 */
export default function PostList() {
  const [searchParams, setSearchParams] = useSearchParams();
  const page = Number(searchParams.get('page') ?? 0);
  // 카테고리 이름을 그대로 서버에 전달 (DB 에 없는 이름이면 서버가 0건을 돌려줌)
  const category = searchParams.get('category') ?? '';
  const searchType = searchParams.get('searchType') ?? 'all';
  const keyword = searchParams.get('keyword') ?? '';

  const { mapCategories } = useCategories();
  // 지도 연동 카테고리(예: 여행)를 보고 있으면 글쓰기 버튼이 지도 글쓰기 화면으로
  const writePath = mapCategories.includes(category) ? '/travel/new' : '/posts/new';

  const [data, setData] = useState(null);   // PageResponse
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  // page / category / searchType / keyword 가 바뀔 때마다 서버에서 다시 조회
  useEffect(() => {
    setLoading(true);
    setError('');
    fetchPosts({ page, size: PAGE_SIZE, category, searchType, keyword })
      .then(setData)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  }, [page, category, searchType, keyword]);

  const handleSearch = (type, kw, cat) => {
    // 검색하면 첫 페이지부터. 검색창에서 고른 카테고리로 URL 을 바꿈 → 상단 메뉴도 같이 바뀜
    const params = { page: 0 };
    if (cat) params.category = cat;
    if (kw) {
      params.searchType = type;
      params.keyword = kw;
    }
    setSearchParams(params);
  };

  const handlePageChange = (p) => {
    const params = { page: p };
    if (category) params.category = category;
    if (keyword) {
      params.searchType = searchType;
      params.keyword = keyword;
    }
    setSearchParams(params);
  };

  // 목록 번호: 전체 개수 기준 역순 번호 (최신 글이 가장 큰 번호)
  const rowNumber = (index) => data.totalElements - (data.page * data.size) - index;

  return (
    <section>
      <div className="toolbar">
        <SearchBar
          initialCategory={category}
          initialType={searchType}
          initialKeyword={keyword}
          onSearch={handleSearch}
        />
        {/* 보고 있던 카테고리를 글쓰기 화면의 기본값으로 전달 */}
        <Link to={writePath} state={{ category }} className="btn btn-primary">
          {writePath === '/travel/new' ? '📍 여행 글쓰기' : '글쓰기'}
        </Link>
      </div>

      {error && <p className="error">{error}</p>}
      {loading && !data && <p>불러오는 중...</p>}

      {data && (
        <>
          <p className="summary">
            {category && <><strong>{category}</strong> · </>}
            총 <strong>{data.totalElements}</strong>건
            {keyword && <> · “{keyword}” 검색 결과</>}
          </p>

          <table className="post-table">
            <thead>
              <tr>
                <th style={{ width: 70 }}>번호</th>
                <th style={{ width: 70 }}>분류</th>
                <th>제목</th>
                <th style={{ width: 110 }}>작성자</th>
                <th style={{ width: 120 }}>작성일</th>
                <th style={{ width: 70 }}>조회</th>
              </tr>
            </thead>
            <tbody>
              {data.content.length === 0 ? (
                <tr>
                  <td colSpan={6} className="empty">게시글이 없습니다.</td>
                </tr>
              ) : (
                data.content.map((post, idx) => (
                  <tr key={post.id}>
                    <td>{rowNumber(idx)}</td>
                    <td><span className="category-badge">{post.category}</span></td>
                    <td className="title">
                      {/* 상세에서 목록으로 돌아올 때 검색조건 유지를 위해 state로 전달 */}
                      <Link to={`/posts/${post.id}`} state={{ from: searchParams.toString() }}>
                        {post.title}
                      </Link>
                      {post.places?.length > 0 && (
                        <span className="place-count" title={`장소 ${post.places.length}곳`}>📍{post.places.length}</span>
                      )}
                    </td>
                    <td>{post.writer}</td>
                    <td>{post.createdAt?.slice(0, 10)}</td>
                    <td>{post.viewCount}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>

          <Pagination page={data.page} totalPages={data.totalPages} onChange={handlePageChange} />
        </>
      )}
    </section>
  );
}
