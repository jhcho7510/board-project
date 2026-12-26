import { request, tokenStore } from './http.js';

/**
 * 인증 API — 두 종류의 백엔드를 모두 지원합니다. (vite.config.js 의 proxy 대상에 따라 자동 선택)
 *
 *              board-project 백엔드 (8080)         study 백엔드 (8081)
 *  인증 방식    세션 쿠키                           JWT 토큰 (Authorization: Bearer)
 *  회원가입     POST /api/auth/signup               POST /api/auth/register
 *  로그인 응답  { id, username, nickname }          { token, username }
 *  내 정보      GET  /api/auth/me                   없음 → 브라우저에 저장한 사용자 정보 사용
 *  로그아웃     POST /api/auth/logout               없음 → 토큰만 삭제
 *
 * 화면(컴포넌트)은 어느 백엔드인지 몰라도 되도록, 여기서 응답을 { id, username, nickname } 으로 맞춥니다.
 */
const BASE_URL = '/api/auth';
const USER_KEY = 'board-user';

const userStore = {
  get: () => {
    try {
      return JSON.parse(sessionStorage.getItem(USER_KEY) ?? 'null');
    } catch {
      return null;
    }
  },
  set: (user) => sessionStorage.setItem(USER_KEY, JSON.stringify(user)),
  clear: () => sessionStorage.removeItem(USER_KEY),
};

/** 서버 응답 → 화면용 사용자 { id, username, nickname, role } */
function toUser(data) {
  return {
    id: data.id ?? null,                       // JWT 백엔드는 id 를 주지 않음
    username: data.username,
    nickname: data.nickname ?? data.username,  // JWT 백엔드는 닉네임이 없어 아이디로 표시
    role: data.role ?? 'USER',                 // USER | ADMIN (JWT 백엔드는 권한 정보가 없어 USER)
  };
}

/** 회원가입: { username, password, nickname } */
export async function signup(form) {
  try {
    return await request(`${BASE_URL}/signup`, { method: 'POST', body: JSON.stringify(form) });
  } catch (err) {
    // /signup 이 없는 백엔드(study, 8081) → /register 로 재시도 (닉네임 개념이 없어 아이디·비밀번호만 전송)
    if (err.status !== 404) throw err;
    const { username, password } = form;
    return request(`${BASE_URL}/register`, { method: 'POST', body: JSON.stringify({ username, password }) });
  }
}

/** 로그인: 세션 백엔드는 쿠키를, JWT 백엔드는 응답의 token 을 저장 */
export async function login(username, password) {
  tokenStore.clear(); // 이전 토큰이 남아 있으면 로그인 요청에 섞이지 않도록
  const data = await request(`${BASE_URL}/login`, {
    method: 'POST',
    body: JSON.stringify({ username, password }),
  });
  const user = toUser(data);
  if (data.token) {
    tokenStore.set(data.token);
    userStore.set(user); // 새로고침 시 복원용 (JWT 백엔드에는 /me 가 없음)
  }
  return user;
}

export async function logout() {
  if (tokenStore.get()) {
    // JWT: 서버에 세션이 없으므로 브라우저의 토큰만 지우면 로그아웃
    tokenStore.clear();
    userStore.clear();
    return null;
  }
  return request(`${BASE_URL}/logout`, { method: 'POST' });
}

/** 현재 로그인 사용자 (비로그인이면 null) */
export async function fetchMe() {
  if (tokenStore.get()) {
    // JWT 백엔드: 저장해 둔 사용자 정보 사용. 토큰이 만료됐다면 다음 API 요청에서 401 이 나고 로그아웃 처리됨
    return userStore.get();
  }
  try {
    const me = await request(`${BASE_URL}/me`);
    return me ? toUser(me) : null;
  } catch (err) {
    if (err.status === 404 || err.status === 401) return null; // /me 가 없는 백엔드 + 비로그인
    throw err;
  }
}
