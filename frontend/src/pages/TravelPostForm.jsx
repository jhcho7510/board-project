import { useCallback, useEffect, useRef, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { createPost, fetchPost, updatePost } from '../api/postApi.js';
import { reverseGeocode, searchPlaces } from '../api/geocodeApi.js';
import { isOwner, useAuth } from '../context/AuthContext.jsx';
import useCategories from '../hooks/useCategories.js';
import TravelMap from '../components/TravelMap.jsx';

const MAX_PLACES = 20; // 서버 제한과 같음

let nextKey = 1; // 목록 렌더링용 key (장소에는 id 가 없으므로)
const withKey = (place) => ({ ...place, key: nextKey++ });

/**
 * 여행(지도 연동) 글쓰기 / 수정
 *  - /travel/new        등록
 *  - /travel/:id/edit   수정
 *
 * 일반 글쓰기(PostForm)에 "장소" 입력이 더해진 화면입니다.
 *  - 장소 검색 → 결과를 누르면 장소 추가
 *  - 지도를 클릭 → 그 위치를 장소로 추가 (이름·주소는 자동으로 채움, 직접 고칠 수 있음)
 *  - 마커 드래그로 위치 조정, ↑ ↓ 로 방문 순서 변경
 * 저장할 때 장소 목록을 places 로 함께 보내면 서버가 post_place 테이블에 순서대로 저장합니다.
 */
export default function TravelPostForm() {
  const { id } = useParams();
  const isEdit = Boolean(id);
  const navigate = useNavigate();
  const location = useLocation();
  const { user, logout } = useAuth();
  const { mapCategories, loading: categoriesLoading } = useCategories();

  // 일반 글쓰기에서 "지도 글쓰기로 이동"을 누르면 입력하던 제목·내용을 가져옴
  const draft = location.state?.draft;
  const [form, setForm] = useState({
    title: draft?.title ?? '',
    content: draft?.content ?? '',
    category: location.state?.category ?? '',
  });
  const [places, setPlaces] = useState([]); // [{ key, name, address, latitude, longitude }]
  const [writer, setWriter] = useState(user.nickname);
  const [focus, setFocus] = useState(null);

  const [query, setQuery] = useState('');
  const [results, setResults] = useState(null); // null = 아직 검색 안 함
  const [resultProvider, setResultProvider] = useState(''); // 검색한 곳: '네이버' | 'OpenStreetMap'
  const [searching, setSearching] = useState(false);

  const [loaded, setLoaded] = useState(!isEdit);
  const [notOwner, setNotOwner] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  // 수정 모드: 기존 글 + 장소 불러오기
  useEffect(() => {
    if (!isEdit) return;
    fetchPost(id)
      .then((post) => {
        if (!isOwner(post, user)) {
          setNotOwner(true);
          setError('본인이 작성한 글만 수정할 수 있습니다.');
        }
        setForm({
          title: draft?.title ?? post.title,
          content: draft?.content ?? post.content,
          category: location.state?.category ?? post.category,
        });
        setPlaces((post.places ?? []).map(withKey));
        setWriter(post.writer);
        setLoaded(true);
      })
      .catch((e) => setError(e.message));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id, isEdit, user]);

  // 카테고리: 지도 연동 카테고리 중에서만 고름. 값이 없거나 목록에 없으면 첫 번째로
  useEffect(() => {
    if (!loaded || mapCategories.length === 0) return;
    setForm((prev) => (mapCategories.includes(prev.category) ? prev : { ...prev, category: mapCategories[0] }));
  }, [mapCategories, loaded]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({ ...prev, [name]: value }));
  };

  // ===== 장소 =====

  const updatePlace = (key, patch) =>
    setPlaces((prev) => prev.map((p) => (p.key === key ? { ...p, ...patch } : p)));

  const removePlace = (key) => setPlaces((prev) => prev.filter((p) => p.key !== key));

  const movePlace = (index, direction) => {
    setPlaces((prev) => {
      const target = index + direction;
      if (target < 0 || target >= prev.length) return prev;
      const next = [...prev];
      [next[index], next[target]] = [next[target], next[index]];
      return next;
    });
  };

  const handleSearch = async (e) => {
    e?.preventDefault();
    const q = query.trim();
    if (!q) return;
    setSearching(true);
    setError('');
    try {
      const { provider, results: found } = await searchPlaces(q);
      setResults(found);
      setResultProvider(provider);
    } catch (err) {
      setError(err.message);
    } finally {
      setSearching(false);
    }
  };

  const pickResult = (r) => {
    if (places.length >= MAX_PLACES) {
      setError(`장소는 ${MAX_PLACES}개까지 등록할 수 있습니다.`);
      return;
    }
    setPlaces((prev) => [...prev, withKey(r)]);
    setFocus({ lat: r.latitude, lng: r.longitude, key: Date.now() });
    setResults(null);
    setQuery('');
  };

  // 지도 클릭: 일단 "새 장소"로 추가하고, 주소 조회가 끝나면 이름·주소를 채움
  // (그사이 사용자가 이름을 고쳤다면 이름은 덮어쓰지 않음)
  const placesRef = useRef(places);
  placesRef.current = places;
  const handleMapClick = useCallback(async (lat, lng) => {
    if (placesRef.current.length >= MAX_PLACES) {
      setError(`장소는 ${MAX_PLACES}개까지 등록할 수 있습니다.`);
      return;
    }
    const tempName = `새 장소 ${placesRef.current.length + 1}`;
    const place = withKey({
      name: tempName,
      address: '주소 확인 중...',
      latitude: Number(lat.toFixed(6)),
      longitude: Number(lng.toFixed(6)),
    });
    setPlaces((prev) => [...prev, place]);
    try {
      const info = await reverseGeocode(lat, lng);
      setPlaces((prev) => prev.map((p) => (p.key !== place.key ? p : {
        ...p,
        name: p.name === tempName && info?.name ? info.name : p.name,
        address: info?.address ?? '',
      })));
    } catch {
      setPlaces((prev) => prev.map((p) => (p.key === place.key ? { ...p, address: '' } : p)));
    }
  }, []);

  const handleMarkerMove = useCallback((index, lat, lng) => {
    setPlaces((prev) => prev.map((p, i) => (i === index
      ? { ...p, latitude: Number(lat.toFixed(6)), longitude: Number(lng.toFixed(6)) }
      : p)));
  }, []);

  // ===== 저장 =====

  const validate = () => {
    if (!form.title.trim()) return '제목을 입력하세요.';
    if (!form.content.trim()) return '내용을 입력하세요.';
    if (places.some((p) => !p.name.trim())) return '장소 이름을 입력하세요.';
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
      const payload = {
        ...form,
        writer, // JWT 백엔드(8081) 호환용 — 세션 백엔드는 무시
        places: places.map(({ name, address, latitude, longitude }) => ({
          name: name.trim(),
          address: address === '주소 확인 중...' ? '' : address,
          latitude,
          longitude,
        })),
      };
      const saved = isEdit ? await updatePost(id, payload) : await createPost(payload);
      navigate(`/posts/${saved.id}`, { replace: true, state: { from: location.state?.from } });
    } catch (err) {
      if (err.status === 401) {
        alert('로그인이 만료되었습니다. 다시 로그인해 주세요.');
        await logout();
        return;
      }
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  if (!loaded && !error) return <p>불러오는 중...</p>;

  if (!categoriesLoading && mapCategories.length === 0) {
    return (
      <section className="post-form">
        <h2>여행 글쓰기</h2>
        <p className="error">지도 글쓰기를 사용하는 카테고리가 없습니다. 관리자에게 문의하세요.</p>
      </section>
    );
  }

  return (
    <form className="post-form travel-form" onSubmit={handleSubmit}>
      <h2>📍 {isEdit ? '여행 글 수정' : '여행 글쓰기'}</h2>

      {error && <p className="error" role="alert">{error}</p>}

      <div className="travel-form-row">
        <label>
          카테고리
          <select name="category" value={form.category} onChange={handleChange} disabled={mapCategories.length < 2}>
            {mapCategories.map((c) => <option key={c} value={c}>{c}</option>)}
          </select>
        </label>
        <label>
          작성자
          <input value={writer} disabled />
        </label>
      </div>

      <label>
        제목
        <input name="title" value={form.title} onChange={handleChange} maxLength={200} placeholder="예) 1박 2일 서울 궁궐 투어" />
      </label>

      {/* ===== 장소 ===== */}
      <fieldset className="travel-places">
        <legend>장소 <small>{places.length} / {MAX_PLACES}</small></legend>

        <div className="place-search">
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            // form 안의 input 이라 엔터가 글 저장이 되지 않게 검색으로 처리
            onKeyDown={(e) => { if (e.key === 'Enter') handleSearch(e); }}
            placeholder="장소 검색 (예: 경복궁, 해운대 해수욕장)"
            aria-label="장소 검색"
          />
          <button type="button" className="btn" onClick={handleSearch} disabled={searching || !query.trim()}>
            {searching ? '검색 중...' : '검색'}
          </button>
        </div>

        {results && (
          <ul className="place-results">
            {results.length === 0 && <li className="empty">검색 결과가 없습니다. 지도를 직접 클릭해서 추가할 수도 있어요.</li>}
            {results.map((r, i) => (
              <li key={`${r.latitude},${r.longitude},${i}`}>
                <button type="button" onClick={() => pickResult(r)}>
                  <strong>{r.name}</strong>
                  {r.category && <em className="place-category">{r.category}</em>}
                  <span>{r.address}</span>
                </button>
              </li>
            ))}
            <li className="place-results-close">
              <small>{resultProvider} 검색</small>
              <button type="button" className="btn btn-light btn-sm" onClick={() => setResults(null)}>닫기</button>
            </li>
          </ul>
        )}

        <TravelMap
          places={places}
          editable
          onMapClick={handleMapClick}
          onMarkerMove={handleMarkerMove}
          focus={focus}
          height={400}
        />
        <p className="hint travel-hint">지도를 클릭하면 장소가 추가됩니다 · 마커를 끌어서 위치를 옮길 수 있어요 · 번호 순서대로 경로가 그려집니다</p>

        {places.length > 0 && (
          <ol className="place-list">
            {places.map((p, i) => (
              <li key={p.key}>
                <button
                  type="button"
                  className="place-no"
                  title="지도에서 보기"
                  onClick={() => setFocus({ lat: p.latitude, lng: p.longitude, key: Date.now() })}
                >
                  {i + 1}
                </button>
                <div className="place-fields">
                  <input
                    value={p.name}
                    maxLength={100}
                    onChange={(e) => updatePlace(p.key, { name: e.target.value })}
                    aria-label={`${i + 1}번 장소 이름`}
                  />
                  <span className="place-address">{p.address || `${p.latitude}, ${p.longitude}`}</span>
                </div>
                <div className="admin-actions">
                  <button type="button" className="btn btn-light btn-sm" onClick={() => movePlace(i, -1)} disabled={i === 0} aria-label="위로">↑</button>
                  <button type="button" className="btn btn-light btn-sm" onClick={() => movePlace(i, 1)} disabled={i === places.length - 1} aria-label="아래로">↓</button>
                  <button type="button" className="btn btn-danger btn-sm" onClick={() => removePlace(p.key)} aria-label="삭제">✕</button>
                </div>
              </li>
            ))}
          </ol>
        )}
      </fieldset>

      <label>
        내용
        <textarea name="content" rows={10} value={form.content} onChange={handleChange} placeholder="여행 이야기를 들려주세요" />
      </label>

      <div className="actions">
        <button type="button" className="btn btn-light" onClick={() => navigate(-1)}>취소</button>
        <button type="submit" className="btn btn-primary" disabled={submitting || notOwner}>
          {submitting ? '저장 중...' : isEdit ? '수정' : '등록'}
        </button>
      </div>
    </form>
  );
}
