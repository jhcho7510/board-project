import { useEffect, useState } from 'react';
import {
  createCategory,
  deleteCategory,
  fetchAdminCategories,
  reorderCategories,
  updateCategory,
} from '../api/adminApi.js';
import { refreshCategories } from '../hooks/useCategories.js';

/**
 * 카테고리 관리 화면 (관리자 전용 — App.jsx 에서 <RequireAuth admin> 으로 보호, 서버도 ROLE_ADMIN 검사)
 *
 *  - 추가      : 이름 입력 → 맨 뒤에 추가
 *  - 이름 수정 : [수정] → 입력란에서 고치고 [저장]  (기존 글은 그대로 새 이름으로 보임)
 *  - 순서 변경 : ↑ ↓ 버튼 → 상단 메뉴 순서
 *  - 지도      : 체크하면 그 카테고리의 글쓰기가 지도 글쓰기(장소 검색·마커)로 바뀜
 *  - 삭제      : 글이 없는 카테고리만 가능
 *
 * 변경할 때마다 refreshCategories() 로 상단 메뉴·검색창·글쓰기 선택지도 바로 갱신합니다.
 */
export default function CategoryAdmin() {
  const [items, setItems] = useState([]); // [{ id, name, sortOrder, postCount }]
  const [loading, setLoading] = useState(true);
  const [newName, setNewName] = useState('');
  const [newMap, setNewMap] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [editingName, setEditingName] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  useEffect(() => {
    fetchAdminCategories()
      .then(setItems)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  }, []);

  /** 서버 작업 공통 처리: 중복 클릭 방지 + 메시지 + 메뉴 갱신 */
  const run = async (action, successMessage) => {
    setBusy(true);
    setError('');
    setNotice('');
    try {
      await action();
      setItems(await fetchAdminCategories());
      await refreshCategories();
      setNotice(successMessage);
      return true;
    } catch (e) {
      setError(e.message); // 예: "이미 있는 카테고리입니다", "글이 18개 있는 카테고리는 삭제할 수 없습니다..."
      return false;
    } finally {
      setBusy(false);
    }
  };

  const handleAdd = async (e) => {
    e.preventDefault();
    const name = newName.trim();
    if (!name) {
      setError('카테고리 이름을 입력하세요.');
      return;
    }
    if (await run(() => createCategory(name, newMap), `'${name}' 카테고리를 추가했습니다.`)) {
      setNewName('');
      setNewMap(false);
    }
  };

  const startEdit = (item) => {
    setEditingId(item.id);
    setEditingName(item.name);
    setError('');
  };

  const handleSave = async (item) => {
    const name = editingName.trim();
    if (!name) {
      setError('카테고리 이름을 입력하세요.');
      return;
    }
    if (name === item.name) {
      setEditingId(null);
      return;
    }
    const ok = await run(
      () => updateCategory(item.id, { name, sortOrder: item.sortOrder }),
      `'${item.name}' → '${name}' 으로 변경했습니다.`
    );
    if (ok) setEditingId(null);
  };

  const toggleMap = (item) => {
    const mapEnabled = !item.mapEnabled;
    run(
      () => updateCategory(item.id, { name: item.name, sortOrder: item.sortOrder, mapEnabled }),
      `'${item.name}' 지도 글쓰기를 ${mapEnabled ? '켰습니다' : '껐습니다'}.`
    );
  };

  const handleDelete = async (item) => {
    if (!window.confirm(`'${item.name}' 카테고리를 삭제할까요?`)) return;
    await run(() => deleteCategory(item.id), `'${item.name}' 카테고리를 삭제했습니다.`);
  };

  /** index 위치의 항목을 위(-1) 또는 아래(+1)로 한 칸 이동 */
  const move = (index, direction) => {
    const target = index + direction;
    if (target < 0 || target >= items.length) return;
    const ids = items.map((c) => c.id);
    [ids[index], ids[target]] = [ids[target], ids[index]];
    run(() => reorderCategories(ids), '순서를 변경했습니다.');
  };

  if (loading) return <p>불러오는 중...</p>;

  return (
    <section className="admin-panel">
      <h2>카테고리 관리</h2>
      <p className="summary">상단 메뉴에 표시되는 카테고리입니다. 순서대로 메뉴에 나타납니다.</p>

      {error && <p className="error" role="alert">{error}</p>}
      {notice && <p className="success">{notice}</p>}

      <form className="admin-add" onSubmit={handleAdd}>
        <input
          placeholder="새 카테고리 이름 (20자 이하)"
          value={newName}
          maxLength={20}
          onChange={(e) => setNewName(e.target.value)}
        />
        <label className="admin-check">
          <input type="checkbox" checked={newMap} onChange={(e) => setNewMap(e.target.checked)} />
          지도 글쓰기
        </label>
        <button type="submit" className="btn btn-primary" disabled={busy}>추가</button>
      </form>

      <table className="post-table admin-table">
        <thead>
          <tr>
            <th style={{ width: 70 }}>순서</th>
            <th>이름</th>
            <th style={{ width: 80 }}>글 수</th>
            <th style={{ width: 70 }}>지도</th>
            <th style={{ width: 110 }}>순서 변경</th>
            <th style={{ width: 160 }}>관리</th>
          </tr>
        </thead>
        <tbody>
          {items.length === 0 ? (
            <tr>
              <td colSpan={6} className="empty">카테고리가 없습니다. 위에서 추가하세요.</td>
            </tr>
          ) : (
            items.map((item, index) => (
              <tr key={item.id}>
                <td>{index + 1}</td>
                <td className="title">
                  {editingId === item.id ? (
                    <input
                      className="admin-edit-input"
                      value={editingName}
                      maxLength={20}
                      autoFocus
                      onChange={(e) => setEditingName(e.target.value)}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter') handleSave(item);
                        if (e.key === 'Escape') setEditingId(null);
                      }}
                    />
                  ) : (
                    item.name
                  )}
                </td>
                <td>{item.postCount}</td>
                <td>
                  <input
                    type="checkbox"
                    checked={item.mapEnabled}
                    onChange={() => toggleMap(item)}
                    disabled={busy}
                    aria-label={`${item.name} 지도 글쓰기`}
                  />
                </td>
                <td>
                  <div className="admin-actions">
                    <button className="btn btn-light btn-sm" onClick={() => move(index, -1)} disabled={busy || index === 0} aria-label="위로">↑</button>
                    <button className="btn btn-light btn-sm" onClick={() => move(index, 1)} disabled={busy || index === items.length - 1} aria-label="아래로">↓</button>
                  </div>
                </td>
                <td>
                  <div className="admin-actions">
                    {editingId === item.id ? (
                      <>
                        <button className="btn btn-primary btn-sm" onClick={() => handleSave(item)} disabled={busy}>저장</button>
                        <button className="btn btn-light btn-sm" onClick={() => setEditingId(null)}>취소</button>
                      </>
                    ) : (
                      <>
                        <button className="btn btn-sm" onClick={() => startEdit(item)} disabled={busy}>수정</button>
                        <button
                          className="btn btn-danger btn-sm"
                          onClick={() => handleDelete(item)}
                          disabled={busy || item.postCount > 0}
                          title={item.postCount > 0 ? '글이 있는 카테고리는 삭제할 수 없습니다' : undefined}
                        >
                          삭제
                        </button>
                      </>
                    )}
                  </div>
                </td>
              </tr>
            ))
          )}
        </tbody>
      </table>
      <p className="hint admin-hint">
        글이 있는 카테고리는 삭제할 수 없습니다. 글을 다른 카테고리로 옮긴 뒤 삭제하세요.<br />
        <strong>지도</strong>를 체크한 카테고리는 글쓰기 화면에서 장소를 검색해 지도에 표시할 수 있습니다. 꺼도 이미 저장된 장소는 지워지지 않습니다.
      </p>
    </section>
  );
}
