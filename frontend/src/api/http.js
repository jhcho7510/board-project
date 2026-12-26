/**
 * 공통 fetch 래퍼
 *  - JSON 헤더 자동 설정
 *  - JWT 토큰이 저장돼 있으면 Authorization: Bearer 헤더 자동 첨부 (8081 study 백엔드용)
 *  - 에러 응답이면 서버의 {"message"} 를 담아 throw (err.status 로 상태코드 확인 가능)
 *  - 204 No Content 는 null 반환
 *
 * 세션 방식 백엔드(8080)는 쿠키(JSESSIONID)로 로그인을 유지하므로 토큰이 없고,
 * vite proxy 덕분에 같은 출처 요청이라 쿠키가 자동으로 함께 전송됩니다.
 */
const TOKEN_KEY = 'board-token';

export const tokenStore = {
  get: () => sessionStorage.getItem(TOKEN_KEY),
  set: (token) => sessionStorage.setItem(TOKEN_KEY, token),
  clear: () => sessionStorage.removeItem(TOKEN_KEY),
};

export async function request(url, options = {}) {
  const token = tokenStore.get();
  const res = await fetch(url, {
    credentials: 'same-origin',
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  });

  if (!res.ok) {
    let message = `요청 실패 (${res.status})`;
    try {
      const data = await res.json();
      if (data.message) message = data.message;
    } catch {
      /* JSON이 아니면 기본 메시지 사용 */
    }
    const error = new Error(message);
    error.status = res.status; // 401(로그인 필요), 403(권한 없음), 404(API 없음) 등 구분용
    throw error;
  }

  if (res.status === 204) return null;
  return res.json();
}
