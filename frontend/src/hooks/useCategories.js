import { useEffect, useMemo, useState } from 'react';
import { fetchCategories } from '../api/categoryApi.js';

/**
 * 카테고리 목록을 불러오는 커스텀 훅
 *   const { categories, mapCategories, loading, error } = useCategories();
 *     categories    : 이름 목록 ['여행', '취미', '일상']  (메뉴 순서)
 *     mapCategories : 지도 글쓰기를 쓰는 카테고리 이름 ['여행']
 *
 * 상단 메뉴·목록·글쓰기 폼이 모두 쓰므로, 한 번 받아온 결과를 모듈 변수에 저장해
 * 같은 페이지 안에서는 서버에 한 번만 요청합니다. (새로고침하면 다시 받아옴)
 *
 * 관리 화면에서 카테고리를 바꾸면 refreshCategories() 를 호출 → 이 훅을 쓰는 모든 컴포넌트가 새 목록으로 갱신됩니다.
 */
let cache = null;            // 받아온 목록 [{ name, mapEnabled }]
let pending = null;          // 요청 중인 Promise (여러 컴포넌트가 동시에 불러도 요청은 1번)
const listeners = new Set(); // 목록이 바뀌면 알려 줄 컴포넌트들의 setState

function load() {
  if (!pending) {
    pending = fetchCategories()
      .then((list) => {
        cache = list;
        listeners.forEach((notify) => notify(list));
        return list;
      })
      .catch((err) => {
        pending = null; // 실패하면 다음에 다시 시도할 수 있게
        throw err;
      });
  }
  return pending;
}

/** 캐시를 버리고 서버에서 다시 받아와 모든 사용처에 반영 (카테고리 관리 후 호출) */
export function refreshCategories() {
  pending = null;
  return load();
}

export default function useCategories() {
  const [items, setCategories] = useState(cache ?? []);
  const [loading, setLoading] = useState(cache === null);
  const [error, setError] = useState('');

  useEffect(() => {
    let ignore = false;
    const notify = (list) => !ignore && setCategories(list);
    listeners.add(notify);

    if (!cache) {
      load()
        .catch((err) => !ignore && setError(err.message))
        .finally(() => !ignore && setLoading(false));
    }
    return () => {
      ignore = true;
      listeners.delete(notify);
    };
  }, []);

  const categories = useMemo(() => items.map((c) => c.name), [items]);
  const mapCategories = useMemo(() => items.filter((c) => c.mapEnabled).map((c) => c.name), [items]);
  return { categories, mapCategories, loading, error };
}
