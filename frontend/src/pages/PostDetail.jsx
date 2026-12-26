import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { deletePost, fetchPost } from '../api/postApi.js';
import { isOwner as checkOwner, useAuth } from '../context/AuthContext.jsx';
import useCategories from '../hooks/useCategories.js';
import TravelMap from '../components/TravelMap.jsx';

/**
 * 상세 페이지 (작성자 본인·관리자에게만 수정/삭제 버튼 표시)
 * 여행 글처럼 장소가 있으면 지도와 방문 순서 목록을 함께 보여 줍니다.
 */
export default function PostDetail() {
  const { id } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const listQuery = location.state?.from ?? ''; // 목록에서 넘겨준 검색/페이지 조건
  const { user } = useAuth();
  const { mapCategories } = useCategories();

  const [post, setPost] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    fetchPost(id)
      .then(setPost)
      .catch((e) => setError(e.message));
  }, [id]);

  const handleDelete = async () => {
    if (!window.confirm('정말 삭제하시겠습니까?')) return;
    try {
      await deletePost(id);
      alert('삭제되었습니다.');
      navigate(`/posts${listQuery ? `?${listQuery}` : ''}`);
    } catch (e) {
      alert(e.message);
    }
  };

  if (error) return <p className="error">{error}</p>;
  if (!post) return <p>불러오는 중...</p>;

  const isOwner = checkOwner(post, user);
  const places = post.places ?? [];
  // 지도 연동 카테고리의 글은 지도 글쓰기 화면에서 수정
  const editPath = mapCategories.includes(post.category) ? `/travel/${post.id}/edit` : `/posts/${post.id}/edit`;

  return (
    <article className="detail">
      <h2>
        {post.category && <span className="category-badge">{post.category}</span>} {post.title}
      </h2>
      <div className="meta">
        <span>작성자: {post.writer}</span>
        <span>작성일: {post.createdAt?.replace('T', ' ').slice(0, 16)}</span>
        {post.updatedAt && post.updatedAt !== post.createdAt && (
          <span>수정일: {post.updatedAt.replace('T', ' ').slice(0, 16)}</span>
        )}
        <span>조회수: {post.viewCount}</span>
      </div>

      {places.length > 0 && (
        <section className="detail-places" aria-label="여행 장소">
          <TravelMap places={places} height={360} />
          <ol className="place-list place-list-readonly">
            {places.map((p, i) => (
              <li key={p.seq ?? i}>
                <span className="place-no">{i + 1}</span>
                <div className="place-fields">
                  <strong>{p.name}</strong>
                  {p.address && <span className="place-address">{p.address}</span>}
                </div>
                <a
                  className="btn btn-light btn-sm"
                  href={`https://www.openstreetmap.org/?mlat=${p.latitude}&mlon=${p.longitude}#map=17/${p.latitude}/${p.longitude}`}
                  target="_blank"
                  rel="noreferrer"
                >
                  큰 지도
                </a>
              </li>
            ))}
          </ol>
        </section>
      )}

      {/* white-space: pre-wrap 으로 줄바꿈 표시 (index.css) */}
      <div className="content">{post.content}</div>

      <div className="actions">
        <Link to={`/posts${listQuery ? `?${listQuery}` : ''}`} className="btn btn-light">목록</Link>
        {isOwner && (
          <>
            <Link to={editPath} state={{ from: listQuery }} className="btn">수정</Link>
            <button className="btn btn-danger" onClick={handleDelete}>삭제</button>
          </>
        )}
      </div>
    </article>
  );
}
