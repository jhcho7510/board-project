/**
 * 페이지네이션
 * props
 *  - page        : 현재 페이지 (0부터)
 *  - totalPages  : 전체 페이지 수
 *  - onChange(p) : 페이지 클릭 시 호출
 *  - blockSize   : 한 번에 보여줄 페이지 번호 개수 (기본 5)
 *
 * 예) blockSize=5, page=6(화면상 7) → [6 7 8 9 10] 표시
 */
export default function Pagination({ page, totalPages, onChange, blockSize = 5 }) {
  if (totalPages <= 1) return null;

  const currentBlock = Math.floor(page / blockSize);
  const start = currentBlock * blockSize;                       // 블록 시작 (0부터)
  const end = Math.min(start + blockSize, totalPages);          // 블록 끝 (미포함)

  const pages = [];
  for (let i = start; i < end; i++) pages.push(i);

  return (
    <nav className="pagination">
      <button disabled={page === 0} onClick={() => onChange(0)}>«</button>
      <button disabled={start === 0} onClick={() => onChange(start - 1)}>‹</button>

      {pages.map((p) => (
        <button
          key={p}
          className={p === page ? 'active' : ''}
          onClick={() => onChange(p)}
        >
          {p + 1}
        </button>
      ))}

      <button disabled={end >= totalPages} onClick={() => onChange(end)}>›</button>
      <button disabled={page === totalPages - 1} onClick={() => onChange(totalPages - 1)}>»</button>
    </nav>
  );
}
