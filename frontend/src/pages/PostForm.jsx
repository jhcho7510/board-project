import { useEffect, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { createPost, fetchPost, updatePost } from '../api/postApi.js';
import { isOwner, useAuth } from '../context/AuthContext.jsx';
import useCategories from '../hooks/useCategories.js';

const DEFAULT_CATEGORY = '일상'; // 목록에서 카테고리를 고르지 않고 글쓰기에 들어왔을 때 기본값

/**
 * 등록 / 수정 겸용 폼
 *  - /posts/new       → id 없음 → 등록 모드
 *  - /posts/:id/edit  → id 있음 → 수정 모드 (기존 데이터 불러와서 채움)
 *  - 작성자는 입력받지 않고 로그인한 사용자로 서버가 정합니다.
 *  - RequireAuth 로 감싸져 있으므로 여기서 user 는 항상 존재합니다.
 */
export default function PostForm() {
  const { id } = useParams();
  const isEdit = Boolean(id);
  const navigate = useNavigate();
  const location = useLocation();
  const { user, logout } = useAuth();

  // 제어 컴포넌트: 입력값을 state 하나(객체)로 관리
  const { categories, mapCategories } = useCategories(); // DB 의 카테고리 목록

  // 목록에서 보던 카테고리가 있으면 기본값으로 (없으면 일상)
  const [form, setForm] = useState({
    title: '',
    content: '',
    category: location.state?.category || DEFAULT_CATEGORY,
  });
  const [writer, setWriter] = useState(user.nickname); // 화면 표시용
  const [notOwner, setNotOwner] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!isEdit) return;
    fetchPost(id)
      .then((post) => {
        // 남의 글 수정 화면에 URL 로 직접 들어온 경우 (서버도 403 으로 막음)
        if (!isOwner(post, user)) {
          setNotOwner(true);
          setError('본인이 작성한 글만 수정할 수 있습니다.');
        }
        setForm({ title: post.title, content: post.content, category: post.category ?? DEFAULT_CATEGORY });
        setWriter(post.writer);
      })
      .catch((e) => setError(e.message));
  }, [id, isEdit, user]);

  // 등록 모드: 카테고리 목록이 도착했는데 기본값이 목록에 없으면(예: '일상'을 DB 에서 지움) 첫 번째로
  useEffect(() => {
    if (isEdit || categories.length === 0) return;
    setForm((prev) =>
      categories.includes(prev.category) ? prev : { ...prev, category: categories[0] }
    );
  }, [categories, isEdit]);

  // name 속성을 키로 사용해 하나의 핸들러로 모든 input 처리
  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({ ...prev, [name]: value }));
  };

  const validate = () => {
    if (!form.title.trim()) return '제목을 입력하세요.';
    if (!form.content.trim()) return '내용을 입력하세요.';
    return '';
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const msg = validate();
    if (msg) {
      setError(msg);
      return;
    }

    setSubmitting(true);
    setError('');
    try {
      // writer: 세션 백엔드(8080)는 무시하고 로그인 정보를 쓰지만, JWT 백엔드(8081)는 필수값이라 함께 전송
      const payload = { ...form, writer };
      const saved = isEdit ? await updatePost(id, payload) : await createPost(payload);
      navigate(`/posts/${saved.id}`, { replace: true, state: location.state });
    } catch (e) {
      if (e.status === 401) {
        // 세션 만료: 로그아웃 처리 → RequireAuth 가 로그인 페이지로 보내고, 로그인 후 이 화면으로 복귀
        alert('로그인이 만료되었습니다. 다시 로그인해 주세요.');
        await logout();
        return;
      }
      setError(e.message); // 서버 검증 메시지 / 403 메시지 표시
    } finally {
      setSubmitting(false);
    }
  };

  // 지도 연동 카테고리를 고르면 지도 글쓰기로 이동 (입력하던 제목·내용은 가져감)
  const isMapCategory = mapCategories.includes(form.category);
  const goTravelForm = () => {
    navigate(isEdit ? `/travel/${id}/edit` : '/travel/new', {
      replace: true,
      state: { ...location.state, category: form.category, draft: { title: form.title, content: form.content } },
    });
  };

  return (
    <form className="post-form" onSubmit={handleSubmit}>
      <h2>{isEdit ? '게시글 수정' : '게시글 등록'}</h2>

      {error && <p className="error">{error}</p>}

      <label>
        카테고리
        <select name="category" value={form.category} onChange={handleChange}>
          {categories.map((c) => (
            <option key={c} value={c}>{c}</option>
          ))}
          {/* 수정 중인 글의 카테고리가 목록에 없을 때도 현재 값은 보이도록 */}
          {form.category && !categories.includes(form.category) && (
            <option value={form.category}>{form.category}</option>
          )}
        </select>
      </label>

      {isMapCategory && (
        <div className="map-notice">
          <span>📍 <strong>{form.category}</strong> 글은 지도에 장소를 표시할 수 있어요.</span>
          <button type="button" className="btn btn-primary btn-sm" onClick={goTravelForm}>지도 글쓰기로 이동</button>
        </div>
      )}

      <label>
        제목
        <input name="title" value={form.title} onChange={handleChange} maxLength={200} />
      </label>

      <label>
        작성자
        {/* 로그인한 사용자의 닉네임으로 자동 지정 (변경 불가) */}
        <input value={writer} disabled />
      </label>

      <label>
        내용
        <textarea name="content" rows={12} value={form.content} onChange={handleChange} />
      </label>

      <div className="actions">
        <button type="button" className="btn btn-light" onClick={() => navigate(-1)}>
          취소
        </button>
        <button type="submit" className="btn btn-primary" disabled={submitting || notOwner}>
          {submitting ? '저장 중...' : isEdit ? '수정' : '등록'}
        </button>
      </div>
    </form>
  );
}
